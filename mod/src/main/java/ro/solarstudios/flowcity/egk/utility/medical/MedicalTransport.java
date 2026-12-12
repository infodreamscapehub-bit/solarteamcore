package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalClaimBridge;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalDispatch;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalFleet;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalHospital;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_MedicalCarryTransition;

@Mod.EventBusSubscriber(modid="flowcitycore")
public final class MedicalTransport {
    static final String SUPPORT = "MedicalSupport";
    static final String OCCUPANT = "MedicalOccupant";
    static final String CART = "MedicalStretcherId";
    private static final AttributeModifier ARM_LOAD = new AttributeModifier(UUID.fromString("20be8995-ce18-4f26-a456-d48c312d3cd2"), "Carrying medical patient", -0.78, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final AttributeModifier WALL_DRAG = new AttributeModifier(UUID.fromString("52eb46d4-c32e-48f7-ab5e-cdf3b94cc78d"), "Stretcher against obstacle", -0.55, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static ServerPlayer moving;
    private static Entity destination;
    private static ServerPlayer detaching;
    static final int PICKUP_TICKS = 20;
    static final int PLACE_TICKS = 20;
    private static final AttributeModifier TRANSITION_LOCK;
    private static final Map<UUID, CarryTransition> CARRY_TRANSITIONS;

    public static boolean transferring(Entity p) {
        return p != null && (p == moving || p == detaching);
    }

    private static void detach(ServerPlayer p) {
        detaching = p;
        try {
            p.stopRiding();
        }
        finally {
            detaching = null;
        }
    }

    public static boolean authorized(Entity patient, Entity support) {
        return patient == moving && support == destination && moving != null;
    }

    public static boolean supported(Player p) {
        AmbulanceEntity van;
        if (p.getVehicle() instanceof StretcherEntity) {
            return true;
        }
        Entity entity = p.getVehicle();
        return entity instanceof AmbulanceEntity && ((van = (AmbulanceEntity)entity).getSeatTracker().getSeatIndex(p.getUUID()) == AmbulanceControl.STRETCHER.seatIndex() || p.getUUID().equals(MedicalTransport.uuid((Entity)van, OCCUPANT)));
    }

    static UUID uuid(Entity e, String key) {
        CompoundTag tag = e.getPersistentData();
        return tag.hasUUID(key) ? tag.getUUID(key) : null;
    }

    static boolean occupied(Entity e) {
        return MedicalTransport.uuid(e, OCCUPANT) != null || !e.getPassengers().isEmpty();
    }

    public static boolean storesPatient(AmbulanceEntity van) {
        return van.stretcherOut() || MedicalTransport.uuid((Entity)van, OCCUPANT) != null || !van.getSeatTracker().isSeatAvailable(AmbulanceControl.STRETCHER.seatIndex());
    }

    private static boolean mount(ServerPlayer patient, Entity to) {
        moving = patient;
        destination = to;
        try {
            if (!patient.startRiding(to, true)) {
                boolean bl = false;
                return bl;
            }
            if (to instanceof AmbulanceEntity) {
                AmbulanceEntity van = (AmbulanceEntity)to;
                van.getSeatTracker().setSeatIndex(AmbulanceControl.STRETCHER.seatIndex(), patient.getUUID());
            }
            boolean bl = true;
            return bl;
        }
        finally {
            moving = null;
            destination = null;
        }
    }

    static boolean attach(ServerPlayer p, Entity to) {
        Entity from = p.getVehicle();
        if (from == to) {
            return true;
        }
        UUID resident = MedicalTransport.uuid(to, OCCUPANT);
        if (resident != null && !resident.equals(p.getUUID())) {
            return false;
        }
        if (!MedicalTransport.mount(p, to)) {
            if (from != null && p.getVehicle() != from) {
                MedicalTransport.mount(p, from);
            }
            return false;
        }
        if (from != null && p.getUUID().equals(MedicalTransport.uuid(from, OCCUPANT))) {
            from.getPersistentData().remove(OCCUPANT);
        }
        to.getPersistentData().putUUID(OCCUPANT, p.getUUID());
        MedicalData data = MedicalData.get(p.server);
        data.fleet.move(MedicalTransport.uuid((Entity)p, SUPPORT), to.getUUID(), MedicalFleet.Berth.at(p.getUUID(), to));
        data.setDirty();
        p.getPersistentData().putUUID(SUPPORT, to.getUUID());
        return true;
    }

    private static void speed(Player player, AttributeModifier modifier, boolean active) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(modifier) == active) {
            return;
        }
        if (active) {
            speed.addTransientModifier(modifier);
        } else {
            speed.removeModifier(modifier);
        }
    }

    static void wallDrag(ServerPlayer player, boolean active) {
        MedicalTransport.speed((Player)player, WALL_DRAG, active);
    }

    public static boolean carryingPatient(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return player.getFirstPassenger() instanceof Player && speed != null && speed.hasModifier(ARM_LOAD);
    }

    public static boolean isInCarryTransition(Player medic, Player patient) {
        for (CarryTransition t : CARRY_TRANSITIONS.values()) {
            if (medic != null && (t.medicUuid.equals(medic.getUUID()) || t.patientUuid.equals(medic.getUUID()))) {
                return true;
            }
            if (patient == null || !t.medicUuid.equals(patient.getUUID()) && !t.patientUuid.equals(patient.getUUID())) continue;
            return true;
        }
        return false;
    }

    public static void clearAllTransitions() {
        CARRY_TRANSITIONS.clear();
    }

    public static void cancelTransitionFor(ServerPlayer player) {
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        for (CarryTransition t : List.copyOf(CARRY_TRANSITIONS.values())) {
            if (!t.medicUuid.equals(id) && !t.patientUuid.equals(id)) continue;
            MedicalTransport.cancelTransition(t, player.server);
        }
    }

    public static void syncTransitionToTracker(ServerPlayer trackedPlayer, ServerPlayer receiver) {
        if (trackedPlayer == null || receiver == null) {
            return;
        }
        UUID id = trackedPlayer.getUUID();
        for (CarryTransition t : CARRY_TRANSITIONS.values()) {
            if (!t.medicUuid.equals(id) && !t.patientUuid.equals(id)) continue;
            ModNetwork.sendToPlayer(new S2C_MedicalCarryTransition(t.phase, t.medicId, t.patientId, t.cartId, t.startTick, t.durationTicks), receiver);
            return;
        }
    }

    private static void broadcastTransition(ServerPlayer medic, CarryTransition t, boolean active) {
        S2C_MedicalCarryTransition packet;
        S2C_MedicalCarryTransition s2C_MedicalCarryTransition = packet = active ? new S2C_MedicalCarryTransition(t.phase, t.medicId, t.patientId, t.cartId, t.startTick, t.durationTicks) : new S2C_MedicalCarryTransition(S2C_MedicalCarryTransition.Phase.NONE, t.medicId, t.patientId, t.cartId, 0L, 1);
        if (medic != null && !medic.isRemoved()) {
            ModNetwork.sendToAllTracking(packet, (Entity)medic);
        } else {
            ModNetwork.sendToAllPlayers(packet);
        }
    }

    private static void cancelTransition(CarryTransition t, MinecraftServer server) {
        ServerPlayer medic;
        if (CARRY_TRANSITIONS.remove(t.medicUuid) == null) {
            return;
        }
        ServerPlayer serverPlayer = medic = server != null ? server.getPlayerList().getPlayer(t.medicUuid) : null;
        if (medic != null) {
            MedicalTransport.speed((Player)medic, TRANSITION_LOCK, false);
        }
        MedicalTransport.broadcastTransition(medic, t, false);
    }

    private static boolean canStartPickUp(ServerPlayer medic, ServerPlayer patient) {
        return !MedicalTransport.isInCarryTransition((Player)medic, (Player)patient) && !MedicalTransport.isLiftingToStretcher(medic, patient) && MedicalTransport.canTransport(medic) && !HandcuffManager.isHandcuffed((Player)medic) && medic.getMainHandItem().isEmpty() && medic.getOffhandItem().isEmpty() && !medic.isVehicle() && !medic.isPassenger() && medic != patient && patient.isAlive() && DownedManager.isDowned((Player)patient) && patient.level() == medic.level() && medic.distanceToSqr((Entity)patient) <= 6.25 && medic.hasLineOfSight((Entity)patient) && !patient.isPassenger() && !patient.isVehicle() && !patient.getPersistentData().hasUUID(SUPPORT) && !MedicalHospital.recovering(patient) && !DownedManager.isBeingHelped(patient.getId());
    }

    public static void interactDownedPatient(ServerPlayer medic, ServerPlayer patient) {
        if (medic == null || patient == null || medic == patient) {
            return;
        }
        if (!MedicalTransport.canTransport(medic) || HandcuffManager.isHandcuffed((Player)medic)) {
            return;
        }
        if (!medic.getMainHandItem().isEmpty() || !medic.getOffhandItem().isEmpty()) {
            return;
        }
        if (!patient.isAlive() || !DownedManager.isDowned((Player)patient)) {
            return;
        }
        if (MedicalTransport.isInCarryTransition((Player)medic, (Player)patient) || MedicalTransport.isLiftingToStretcher(medic, patient)) {
            return;
        }
        if (MedicalTransport.tryLiftToNearbyStretcher(medic, patient)) {
            return;
        }
        MedicalTransport.startPickUp(medic, patient);
    }

    static boolean tryLiftToNearbyStretcher(ServerPlayer medic, ServerPlayer patient) {
        if (medic == null || patient == null || medic.level() != patient.level()) {
            return false;
        }
        List candidates = medic.level().getEntitiesOfClass(StretcherEntity.class, patient.getBoundingBox().inflate(3.0), s -> s.distanceToSqr((Entity)patient) <= 4.0);
        if (candidates.isEmpty()) {
            return false;
        }
        candidates.sort(Comparator.comparingDouble(s -> s.distanceToSqr((Entity)patient)));
        for (StretcherEntity s2 : candidates) {
            if (!s2.startLift(medic, patient, true)) continue;
            return true;
        }
        return false;
    }

    static boolean isLiftingToStretcher(ServerPlayer medic, ServerPlayer patient) {
        ServerLevel level;
        Object object = medic != null ? medic.serverLevel() : (level = patient != null ? patient.serverLevel() : null);
        if (level == null) {
            return false;
        }
        int medicId = medic != null ? medic.getId() : Integer.MIN_VALUE;
        int patientId = patient != null ? patient.getId() : Integer.MIN_VALUE;
        AABB anchor = patient != null ? patient.getBoundingBox() : medic.getBoundingBox();
        return !level.getEntitiesOfClass(StretcherEntity.class, anchor.inflate(8.0), s -> s.medic() >= 0 && (s.medic() == medicId || s.patient() == patientId)).isEmpty();
    }

    public static void startPickUp(ServerPlayer medic, ServerPlayer patient) {
        if (!MedicalTransport.canStartPickUp(medic, patient)) {
            return;
        }
        for (StretcherEntity cart : medic.level().getEntitiesOfClass(StretcherEntity.class, medic.getBoundingBox().inflate(6.0), s -> medic.getUUID().equals(s.handle()))) {
            cart.brake();
        }
        long now = medic.level().getGameTime();
        CarryTransition t = new CarryTransition(S2C_MedicalCarryTransition.Phase.PICKUP, medic.getUUID(), patient.getUUID(), medic.getId(), patient.getId(), null, -1, now, 20, medic.position(), patient.position(), (ResourceKey<Level>)medic.level().dimension());
        CARRY_TRANSITIONS.put(medic.getUUID(), t);
        MedicalTransport.speed((Player)medic, TRANSITION_LOCK, true);
        medic.setSprinting(false);
        MedicalTransport.broadcastTransition(medic, t, true);
    }

    static void startPlaceOnStretcher(ServerPlayer medic, StretcherEntity cart) {
        ServerPlayer patient;
        block6: {
            block5: {
                if (MedicalTransport.isInCarryTransition((Player)medic, null)) {
                    return;
                }
                Entity entity = medic.getFirstPassenger();
                if (!(entity instanceof ServerPlayer)) break block5;
                patient = (ServerPlayer)entity;
                if (MedicalTransport.carryingPatient((Player)medic) && DownedManager.isDowned((Player)patient) && MedicalTransport.canTransport(medic) && !HandcuffManager.isHandcuffed((Player)medic) && medic.level() == cart.level() && !(medic.distanceToSqr((Entity)cart) > 9.0) && medic.hasLineOfSight((Entity)cart)) break block6;
            }
            return;
        }
        if (MedicalTransport.occupied(cart) || cart.medic() >= 0 || cart.dockingVehicle() >= 0 || cart.handle() != null) {
            medic.displayClientMessage((Component)Component.literal((String)"Targa trebuie sa fie libera si oprita."), true);
            return;
        }
        long now = medic.level().getGameTime();
        CarryTransition t = new CarryTransition(S2C_MedicalCarryTransition.Phase.PLACE, medic.getUUID(), patient.getUUID(), medic.getId(), patient.getId(), cart.getUUID(), cart.getId(), now, 20, medic.position(), cart.position(), (ResourceKey<Level>)medic.level().dimension());
        CARRY_TRANSITIONS.put(medic.getUUID(), t);
        MedicalTransport.speed((Player)medic, TRANSITION_LOCK, true);
        medic.setSprinting(false);
        MedicalTransport.broadcastTransition(medic, t, true);
    }

    public static void tickCarryTransitions(MinecraftServer server) {
        if (server == null || CARRY_TRANSITIONS.isEmpty()) {
            return;
        }
        for (CarryTransition t : List.copyOf(CARRY_TRANSITIONS.values())) {
            StretcherEntity cart;
            Entity entity;
            ServerPlayer medic = server.getPlayerList().getPlayer(t.medicUuid);
            ServerPlayer patient = server.getPlayerList().getPlayer(t.patientUuid);
            if (medic == null || patient == null || !medic.level().dimension().equals(t.dimension) || medic.isShiftKeyDown() || !MedicalTransport.canTransport(medic) || HandcuffManager.isHandcuffed((Player)medic) || !patient.isAlive() || !DownedManager.isDowned((Player)patient) || medic.position().distanceToSqr(t.medicStart) > 0.25) {
                MedicalTransport.cancelTransition(t, server);
                continue;
            }
            if (t.phase == S2C_MedicalCarryTransition.Phase.PICKUP) {
                if (!medic.getMainHandItem().isEmpty() || !medic.getOffhandItem().isEmpty() || medic.isVehicle() || medic.isPassenger() || patient.level() != medic.level() || medic.distanceToSqr((Entity)patient) > 6.25 || patient.isPassenger() || patient.isVehicle() || patient.getPersistentData().hasUUID(SUPPORT) || MedicalHospital.recovering(patient) || DownedManager.isBeingHelped(patient.getId()) || patient.position().distanceToSqr(t.targetStart) > 0.25) {
                    MedicalTransport.cancelTransition(t, server);
                    continue;
                }
                if (medic.level().getGameTime() - t.startTick < (long)t.durationTicks) continue;
                CARRY_TRANSITIONS.remove(t.medicUuid);
                MedicalTransport.speed((Player)medic, TRANSITION_LOCK, false);
                MedicalTransport.broadcastTransition(medic, t, false);
                MedicalTransport.pickUp(medic, patient);
                continue;
            }
            if (t.phase != S2C_MedicalCarryTransition.Phase.PLACE) continue;
            if (medic.getFirstPassenger() != patient || !MedicalTransport.carryingPatient((Player)medic) || !((entity = medic.serverLevel().getEntity(t.cartUuid)) instanceof StretcherEntity) || !(cart = (StretcherEntity)entity).isAlive() || cart.isRemoved() || MedicalTransport.occupied(cart) || cart.medic() >= 0 || cart.dockingVehicle() >= 0 || cart.handle() != null || cart.position().distanceToSqr(t.targetStart) > 0.16 || medic.distanceToSqr((Entity)cart) > 9.0) {
                MedicalTransport.cancelTransition(t, server);
                continue;
            }
            if (medic.level().getGameTime() - t.startTick < (long)t.durationTicks) continue;
            CARRY_TRANSITIONS.remove(t.medicUuid);
            MedicalTransport.speed((Player)medic, TRANSITION_LOCK, false);
            MedicalTransport.broadcastTransition(medic, t, false);
            MedicalTransport.placeFromArms(medic, cart);
        }
    }

    public static void pickUp(ServerPlayer medic, ServerPlayer patient) {
        if (!MedicalTransport.canStartPickUp(medic, patient) || !MedicalTransport.mount(patient, (Entity)medic)) {
            return;
        }
        for (StretcherEntity cart : medic.level().getEntitiesOfClass(StretcherEntity.class, medic.getBoundingBox().inflate(6.0), s -> medic.getUUID().equals(s.handle()))) {
            cart.brake();
        }
        MedicalTransport.speed((Player)medic, ARM_LOAD, true);
        medic.setSprinting(false);
        medic.displayClientMessage((Component)Component.literal((String)"Pacient in brate. Click dreapta pe targa pentru asezare. Shift pentru coborare."), true);
    }

    static void placeFromArms(ServerPlayer medic, StretcherEntity cart) {
        ServerPlayer patient;
        block6: {
            block5: {
                Entity entity = medic.getFirstPassenger();
                if (!(entity instanceof ServerPlayer)) break block5;
                patient = (ServerPlayer)entity;
                if (MedicalTransport.carryingPatient((Player)medic) && DownedManager.isDowned((Player)patient) && MedicalTransport.canTransport(medic) && !HandcuffManager.isHandcuffed((Player)medic) && medic.level() == cart.level() && !(medic.distanceToSqr((Entity)cart) > 9.0) && medic.hasLineOfSight((Entity)cart)) break block6;
            }
            return;
        }
        if (MedicalTransport.occupied(cart) || cart.medic() >= 0 || cart.dockingVehicle() >= 0 || cart.handle() != null) {
            medic.displayClientMessage((Component)Component.literal((String)"Targa trebuie sa fie libera si oprita."), true);
            return;
        }
        if (MedicalTransport.attach(patient, cart)) {
            MedicalTransport.speed((Player)medic, ARM_LOAD, false);
            cart.positionRider((Entity)patient);
            MedicalTransport.record(medic, patient, "Asezare pe targa");
        }
    }

    public static void tickCarrier(ServerPlayer medic) {
        AttributeInstance movement = medic.getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement == null || !movement.hasModifier(ARM_LOAD)) {
            return;
        }
        Entity entity = medic.getFirstPassenger();
        if (!(entity instanceof ServerPlayer)) {
            MedicalTransport.speed((Player)medic, ARM_LOAD, false);
        } else {
            ServerPlayer patient = (ServerPlayer)entity;
            if (medic.isShiftKeyDown() || !MedicalTransport.canTransport(medic) || HandcuffManager.isHandcuffed((Player)medic) || !DownedManager.isDowned((Player)patient) || !patient.isAlive()) {
                MedicalTransport.cancelTransitionFor(medic);
                MedicalTransport.lowerPatient(medic, patient);
            } else {
                medic.setSprinting(false);
            }
        }
    }

    private static void lowerPatient(ServerPlayer medic, ServerPlayer patient) {
        MedicalTransport.cancelTransitionFor(medic);
        MedicalTransport.detach(patient);
        patient.teleportTo(medic.getX(), medic.getY(), medic.getZ());
        MedicalTransport.speed((Player)medic, ARM_LOAD, false);
    }

    public static void release(ServerPlayer patient) {
        ServerPlayer medic;
        MedicalTransport.cancelTransitionFor(patient);
        Entity entity = patient.getVehicle();
        if (entity instanceof ServerPlayer && MedicalTransport.carryingPatient((Player)(medic = (ServerPlayer)entity))) {
            MedicalTransport.lowerPatient(medic, patient);
        }
        Entity support = patient.getVehicle();
        UUID id = MedicalTransport.uuid((Entity)patient, SUPPORT);
        if (support == null && id != null) {
            support = patient.serverLevel().getEntity(id);
        }
        if (support != null && (support instanceof StretcherEntity || support instanceof AmbulanceEntity && MedicalTransport.supported((Player)patient))) {
            if (patient.getUUID().equals(MedicalTransport.uuid(support, OCCUPANT))) {
                support.getPersistentData().remove(OCCUPANT);
            }
            if (patient.getVehicle() == support) {
                MedicalTransport.detach(patient);
            }
        }
        if (id != null) {
            MedicalData data = MedicalData.get(patient.server);
            data.fleet.berths.remove(id);
            data.setDirty();
        }
        patient.getPersistentData().remove(SUPPORT);
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ServerPlayer p;
        Player medic;
        Player player = e.getEntity();
        if (player instanceof ServerPlayer) {
            Entity entity;
            ServerPlayer leaving = (ServerPlayer)player;
            MedicalTransport.cancelTransitionFor(leaving);
            MedicalTransport.speed((Player)leaving, TRANSITION_LOCK, false);
            if (MedicalTransport.carryingPatient((Player)leaving) && (entity = leaving.getFirstPassenger()) instanceof ServerPlayer) {
                ServerPlayer patient = (ServerPlayer)entity;
                MedicalTransport.lowerPatient(leaving, patient);
            }
            if ((entity = leaving.getVehicle()) instanceof ServerPlayer && MedicalTransport.carryingPatient(medic = (ServerPlayer)entity)) {
                MedicalTransport.lowerPatient((ServerPlayer)medic, leaving);
            }
        }
        if ((medic = e.getEntity()) instanceof ServerPlayer && MedicalTransport.supported((Player)(p = (ServerPlayer)medic))) {
            Entity support = p.getVehicle();
            p.getPersistentData().putUUID(SUPPORT, support.getUUID());
            support.getPersistentData().putUUID(OCCUPANT, p.getUUID());
            MedicalData data = MedicalData.get(p.server);
            data.fleet.berths.put(support.getUUID(), MedicalFleet.Berth.at(p.getUUID(), support));
            data.setDirty();
            MedicalTransport.detach(p);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void ordinaryDismount(EntityMountEvent event) {
        ServerPlayer p;
        Entity entity;
        if (!event.isDismounting() || !((entity = event.getEntityMounting()) instanceof ServerPlayer) || MedicalTransport.transferring((Entity)(p = (ServerPlayer)entity)) || DownedManager.isDowned((Player)p)) {
            return;
        }
        Entity support = event.getEntityBeingMounted();
        if (support == null || !support.getUUID().equals(MedicalTransport.uuid((Entity)p, SUPPORT))) {
            return;
        }
        p.getPersistentData().remove(SUPPORT);
        if (p.getUUID().equals(MedicalTransport.uuid(support, OCCUPANT))) {
            support.getPersistentData().remove(OCCUPANT);
        }
        MedicalData data = MedicalData.get(p.server);
        data.fleet.berths.remove(support.getUUID());
        data.setDirty();
    }

    public static void restore(ServerPlayer p) {
        AmbulanceEntity v;
        UUID id = MedicalTransport.uuid((Entity)p, SUPPORT);
        if (p.isPassenger()) {
            if (MedicalTransport.supported((Player)p) && (id == null || !id.equals(p.getVehicle().getUUID()))) {
                Entity actual = p.getVehicle();
                p.getPersistentData().putUUID(SUPPORT, actual.getUUID());
                actual.getPersistentData().putUUID(OCCUPANT, p.getUUID());
                MedicalData data = MedicalData.get(p.server);
                data.fleet.move(id, actual.getUUID(), MedicalFleet.Berth.at(p.getUUID(), actual));
                data.setDirty();
            }
            return;
        }
        if (id == null) {
            return;
        }
        MedicalData data = MedicalData.get(p.server);
        MedicalFleet.Berth berth = data.fleet.berths.get(id);
        Entity to = p.serverLevel().getEntity(id);
        if (to == null && berth != null && berth.patient().equals(p.getUUID())) {
            to = MedicalFleet.find(p.server, berth, id);
        }
        if (to == null || !DownedManager.isDowned((Player)p) || !p.getUUID().equals(MedicalTransport.uuid(to, OCCUPANT))) {
            if (to == null && berth != null && p.tickCount < 100) {
                return;
            }
            p.getPersistentData().remove(SUPPORT);
            if (berth != null && berth.patient().equals(p.getUUID())) {
                data.fleet.berths.remove(id);
                data.setDirty();
            }
            return;
        }
        if (to instanceof StretcherEntity || to instanceof AmbulanceEntity && (v = (AmbulanceEntity)to).getSeatTracker().isSeatAvailable(AmbulanceControl.STRETCHER.seatIndex())) {
            if (to.level() != p.level()) {
                p.teleportTo((ServerLevel)to.level(), to.getX(), to.getY(), to.getZ(), to.getYRot(), 0.0f);
            }
            MedicalTransport.attach(p, to);
        }
    }

    @SubscribeEvent
    public static void removed(EntityLeaveLevelEvent e) {
        StretcherEntity cart = null;
        ServerPlayer p;
        AmbulanceEntity van;
        ServerLevel level;
        Entity entity;
        block19: {
            block18: {
                entity = e.getEntity();
                Level level2 = e.getLevel();
                if (!(level2 instanceof ServerLevel)) break block18;
                level = (ServerLevel)level2;
                if (entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) break block19;
            }
            return;
        }
        if (!(entity instanceof StretcherEntity) && !(entity instanceof AmbulanceEntity)) {
            return;
        }
        MedicalData data = MedicalData.get(level.getServer());
        data.fleet.berths.remove(entity.getUUID());
        if (entity instanceof AmbulanceEntity) {
            data.fleet.deployed.remove(entity.getUUID());
        } else if (entity instanceof StretcherEntity) {
            StretcherEntity s = (StretcherEntity)entity;
            if (s.ambulance != null) {
                data.fleet.deployed.remove(s.ambulance, s.getUUID());
            }
        }
        data.setDirty();
        if (entity instanceof AmbulanceEntity && (van = (AmbulanceEntity)entity).stretcherOut()) {
            Entity entity2;
            cart = MedicalTransport.uuid((Entity)van, CART);
            if (cart != null && (entity2 = level.getEntity(cart)) instanceof StretcherEntity) {
                StretcherEntity s = (StretcherEntity)entity2;
                s.discard();
            }
        } else if (entity instanceof StretcherEntity) {
            cart = (StretcherEntity)entity;
            if (cart.ambulance != null && (cart = level.getEntity(cart.ambulance)) instanceof AmbulanceEntity) {
                AmbulanceEntity van2 = (AmbulanceEntity)cart;
                if (cart.getUUID().equals(MedicalTransport.uuid((Entity)van2, CART))) {
                    van2.setStretcherOut(false);
                }
            }
        }
        if (!(entity instanceof StretcherEntity) && !(entity instanceof AmbulanceEntity)) {
            return;
        }
        UUID id = MedicalTransport.uuid(entity, OCCUPANT);
        ServerPlayer serverPlayer = p = id == null ? null : level.getServer().getPlayerList().getPlayer(id);
        if (p != null && entity.getUUID().equals(MedicalTransport.uuid((Entity)p, SUPPORT))) {
            MedicalTransport.release(p);
            for (BlockPos.MutableBlockPos pos : BlockPos.spiralAround((BlockPos)entity.blockPosition(), (int)3, (Direction)Direction.EAST, (Direction)Direction.SOUTH)) {
                Vec3 safe = Vec3.atBottomCenterOf((Vec3i)pos);
                if (!level.noCollision((Entity)p, p.getBoundingBox().move(safe.subtract(p.position()))) || level.getBlockState(pos.below()).getCollisionShape((BlockGetter)level, pos.below()).isEmpty()) continue;
                p.getPersistentData().remove("MedicalAnchorX");
                p.teleportTo(safe.x, safe.y, safe.z);
                break;
            }
        }
    }

    public static boolean canTransport(ServerPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator() && !DownedManager.isDowned((Player)p) && (p.hasPermissions(2) || p.server != null && MedicalService.working(p, MedicalRoster.Right.TRANSPORT));
    }

    static Vec3 rear(AmbulanceEntity van) {
        return van.position().add(new Vec3(0.0, 0.05, -3.85).yRot(-van.getYRot() * ((float)Math.PI / 180)));
    }

    static Vec3 deck(AmbulanceEntity van) {
        return van.position().add(new Vec3(0.09, 0.38, -1.35).yRot(-van.getYRot() * ((float)Math.PI / 180)));
    }

    static boolean inRearDockZone(AmbulanceEntity van, Vec3 point) {
        Vec3 local = point.subtract(van.position()).yRot(van.getYRot() * ((float)Math.PI / 180));
        if (local.z > -3.85) {
            return local.z <= -0.9 && Math.abs(local.x) <= 1.25 && Math.abs(local.y) <= 1.5;
        }
        return point.distanceToSqr(MedicalTransport.rear(van)) < 5.0;
    }

    static String rearFailure(ServerPlayer p, AmbulanceEntity van) {
        if (p == null || van == null || p.level() != van.level() || !van.isAlive() || van.isRemoved()) {
            return "Ambulanta nu este disponibila.";
        }
        if (!MedicalTransport.canTransport(p)) {
            return "Trebuie sa fii medic in tura (Transport) sau admin.";
        }
        if (p.isPassenger()) {
            return "Coboara din vehicul pentru a manevra targa.";
        }
        if (van.isAdminLocked() || GarageManager.isVehiclePendingDespawn((Entity)van) || !van.hasVehicleLockAccess(p)) {
            return "Nu ai acces la aceasta ambulanta.";
        }
        if ((double)Math.abs(van.getSpeed()) >= 0.05 || van.getDeltaMovement().horizontalDistanceSqr() >= 0.0025) {
            return "Opreste ambulanta complet mai intai.";
        }
        if (p.position().distanceToSqr(MedicalTransport.rear(van)) >= 9.0) {
            return "Apropie-te de spatele ambulantei pentru a manevra targa.";
        }
        Vec3 handle = MedicalTransport.rear(van).add(0.0, 1.0, 0.0);
        if (p.level().clip(new ClipContext(p.getEyePosition(), handle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)p)).getType() != HitResult.Type.MISS) {
            return "Exista un obstacol intre tine si spatele ambulantei.";
        }
        return null;
    }

    public static boolean atRear(ServerPlayer p, AmbulanceEntity van) {
        return MedicalTransport.rearFailure(p, van) == null;
    }

    static String readyFailure(ServerPlayer p, AmbulanceEntity van) {
        String rearError = MedicalTransport.rearFailure(p, van);
        if (rearError != null) {
            return rearError;
        }
        if (!van.active(AmbulanceControl.REAR_LEFT) || !van.active(AmbulanceControl.REAR_RIGHT)) {
            return "Deschide ambele usi din spate pentru a manevra targa.";
        }
        return null;
    }

    private static boolean ready(ServerPlayer p, AmbulanceEntity van) {
        return MedicalTransport.readyFailure(p, van) == null;
    }

    private static StretcherEntity cart(AmbulanceEntity van) {
        StretcherEntity stretcher;
        Entity entity;
        UUID id = MedicalTransport.uuid((Entity)van, CART);
        return id != null && (entity = ((ServerLevel)van.level()).getEntity(id)) instanceof StretcherEntity ? (stretcher = (StretcherEntity)entity) : null;
    }

    static void view(ServerPlayer p, MedicalPackets.View v) {
        if (v.page != MedicalPackets.Page.SHIFT || !MedicalTransport.canTransport(p) || p.isPassenger()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        for (AmbulanceEntity van2 : level.getEntitiesOfClass(AmbulanceEntity.class, p.getBoundingBox().inflate(7.0), van -> MedicalTransport.atRear(p, van))) {
            boolean open = van2.active(AmbulanceControl.REAR_LEFT) && van2.active(AmbulanceControl.REAR_RIGHT);
            v.button((open ? "doorsClose/" : "doorsOpen/") + String.valueOf(van2.getUUID()), open ? "Inchide usile din spate" : "Deschide usile din spate");
            if (!open) continue;
            StretcherEntity s = MedicalTransport.cart(van2);
            if (!van2.stretcherOut()) {
                v.button("extract/" + String.valueOf(van2.getUUID()), "Scoate targa");
                continue;
            }
            if (s == null || s.dockingVehicle() >= 0 || !MedicalTransport.canDock(p, van2, s)) continue;
            v.button("load/" + String.valueOf(van2.getUUID()), "Incarca targa");
        }
        for (StretcherEntity s : level.getEntitiesOfClass(StretcherEntity.class, p.getBoundingBox().inflate(3.0))) {
            if (s.canHandle(p, true)) {
                v.button("pull/" + String.valueOf(s.getUUID()), "Apuca manerul targii");
            }
            if (s.canHandle(p, false)) {
                v.button("brake/" + String.valueOf(s.getUUID()), "Franeaza targa");
            }
            if (s.dockingVehicle() >= 0 || s.medic() >= 0 || s.handle() != null) continue;
            for (ServerPlayer victim2 : level.getEntitiesOfClass(ServerPlayer.class, s.getBoundingBox().inflate(2.0), victim -> s.canLift(p, (ServerPlayer)victim))) {
                v.button("lift/" + s.getId() + "/" + String.valueOf(victim2.getUUID()), "Pune pe targa: " + victim2.getScoreboardName());
            }
            MedicalHospital.view(p, s, v);
        }
    }

    static void action(ServerPlayer p, String key) {
        AmbulanceEntity van;
        ServerLevel level;
        String[] parts;
        block11: {
            block13: {
                block12: {
                    ServerPlayer v;
                    parts = key.split("/");
                    level = p.serverLevel();
                    if (parts[0].equals("pull") || parts[0].equals("brake")) {
                        StretcherEntity cart;
                        Entity entity = level.getEntity(UUID.fromString(parts[1]));
                        if (!(entity instanceof StretcherEntity) || !(cart = (StretcherEntity)entity).setHandle(p, parts[0].equals("pull"))) {
                            throw new IllegalArgumentException();
                        }
                        return;
                    }
                    if (parts[0].equals("doorsOpen") || parts[0].equals("doorsClose")) {
                        AmbulanceEntity van2;
                        Entity entity = level.getEntity(UUID.fromString(parts[1]));
                        if (!(entity instanceof AmbulanceEntity) || !(van2 = (AmbulanceEntity)entity).setMedicalRearDoors(p, parts[0].equals("doorsOpen"))) {
                            throw new IllegalArgumentException();
                        }
                        return;
                    }
                    if (parts[0].equals("handover")) {
                        MedicalHospital.handover(p, parts);
                        return;
                    }
                    if (!parts[0].equals("lift")) break block11;
                    Entity entity = level.getEntity(Integer.parseInt(parts[1]));
                    if (!(entity instanceof StretcherEntity)) break block12;
                    StretcherEntity s = (StretcherEntity)entity;
                    entity = level.getEntity(UUID.fromString(parts[2]));
                    if (entity instanceof ServerPlayer && s.startLift(p, v = (ServerPlayer)entity)) break block13;
                }
                throw new IllegalArgumentException();
            }
            return;
        }
        Entity entity = level.getEntity(UUID.fromString(parts[1]));
        if (!(entity instanceof AmbulanceEntity) || !MedicalTransport.ready(p, van = (AmbulanceEntity)entity)) {
            throw new IllegalArgumentException();
        }
        if (parts[0].equals("extract")) {
            MedicalTransport.extract(p, van);
        } else {
            MedicalTransport.load(p, van);
        }
    }

    static AABB footprint(Vec3 base, float yaw) {
        double sin = Math.abs(Math.sin(Math.toRadians(yaw)));
        double cos = Math.abs(Math.cos(Math.toRadians(yaw)));
        double x = 0.34 * cos + 1.18 * sin;
        double z = 1.18 * cos + 0.34 * sin;
        return new AABB(base.x - x, base.y + 0.01, base.z - z, base.x + x, base.y + 0.79, base.z + z);
    }

    public static void tryExtractFromWorld(ServerPlayer p, AmbulanceEntity van) {
        String error = MedicalTransport.readyFailure(p, van);
        if (error != null) {
            p.displayClientMessage((Component)Component.literal((String)error).withStyle(ChatFormatting.RED), true);
            return;
        }
        try {
            MedicalTransport.extract(p, van);
            van.level().playSound(null, van.getX(), van.getY(), van.getZ(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.45f, 1.15f);
            p.displayClientMessage((Component)Component.literal((String)"Targa a fost scoasa din ambulanta.").withStyle(ChatFormatting.GREEN), true);
        }
        catch (IllegalArgumentException e) {
            String msg = e.getMessage();
            p.displayClientMessage((Component)Component.literal((String)(msg != null && !msg.isBlank() ? msg : "Targa nu poate fi scoasa aici.")).withStyle(ChatFormatting.RED), true);
        }
    }

    public static void tryDockFromWorld(ServerPlayer p, StretcherEntity s) {
        Entity entity;
        if (s.ambulance == null || !((entity = p.serverLevel().getEntity(s.ambulance)) instanceof AmbulanceEntity)) {
            p.displayClientMessage((Component)Component.literal((String)"Ambulanta acestei targi nu este in apropiere.").withStyle(ChatFormatting.RED), true);
            return;
        }
        AmbulanceEntity van = (AmbulanceEntity)entity;
        MedicalTransport.startDock(p, van, s);
    }

    public static void tryDockFromVehicle(ServerPlayer p, AmbulanceEntity van) {
        String error = MedicalTransport.readyFailure(p, van);
        if (error != null) {
            p.displayClientMessage((Component)Component.literal((String)error).withStyle(ChatFormatting.RED), true);
            return;
        }
        StretcherEntity s = MedicalTransport.cart(van);
        if (s == null) {
            p.displayClientMessage((Component)Component.literal((String)"Targa acestei ambulante nu este in apropiere.").withStyle(ChatFormatting.RED), true);
            return;
        }
        MedicalTransport.startDock(p, van, s);
    }

    private static void startDock(ServerPlayer p, AmbulanceEntity van, StretcherEntity s) {
        String error = MedicalTransport.dockFailure(p, van, s);
        if (error != null) {
            p.displayClientMessage((Component)Component.literal((String)error).withStyle(ChatFormatting.RED), true);
            return;
        }
        s.dock(p, van);
        p.displayClientMessage((Component)Component.literal((String)"Targa se incarca in ambulanta.").withStyle(ChatFormatting.GREEN), true);
    }

    private static Vec3 findClearExtractSpot(ServerLevel level, StretcherEntity s, ServerPlayer actor, AmbulanceEntity van) {
        Vec3 base = MedicalTransport.rear(van);
        for (double dy : new double[]{0.0, 0.25, 0.5}) {
            Vec3 candidate = base.add(0.0, dy, 0.0);
            AABB box = MedicalTransport.footprint(candidate, van.getYRot());
            if (level.getBlockCollisions((Entity)s, box).iterator().hasNext() || !level.getWorldBorder().isWithinBounds(box) || !level.getEntities((Entity)s, box, e -> e != actor && e != van && e.isPickable()).isEmpty()) continue;
            return candidate;
        }
        return null;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void extract(ServerPlayer p, AmbulanceEntity van) {
        boolean added;
        if (van.stretcherOut()) {
            throw new IllegalArgumentException("Targa este deja scoasa din ambulanta.");
        }
        ServerLevel level = p.serverLevel();
        StretcherEntity s = new StretcherEntity((EntityType)StretcherEntity.TYPE.get(), (Level)level);
        UUID cartId = MedicalTransport.uuid((Entity)van, CART);
        s.setUUID(cartId == null ? UUID.randomUUID() : cartId);
        s.ambulance = van.getUUID();
        Vec3 spot = MedicalTransport.findClearExtractSpot(level, s, p, van);
        if (spot == null) {
            throw new IllegalArgumentException("Spatiul din spatele ambulantei este blocat.");
        }
        s.moveTo(spot.x, spot.y, spot.z, van.getYRot(), 0.0f);
        Optional<Entity> seat = van.getPassengers().stream().filter(e -> van.getSeatTracker().getSeatIndex(e.getUUID()) == AmbulanceControl.STRETCHER.seatIndex()).findFirst();
        if (seat.isPresent() && !(seat.get() instanceof ServerPlayer) || seat.isEmpty() && MedicalTransport.uuid((Entity)van, OCCUPANT) != null) {
            throw new IllegalArgumentException("Targa din ambulanta are un ocupant invalid.");
        }
        MedicalClaimBridge.allowEntitySpawn(s.getUUID());
        try {
            added = level.addFreshEntity((Entity)s);
        }
        finally {
            MedicalClaimBridge.clearAllowedEntitySpawn(s.getUUID());
        }
        if (!added) {
            throw new IllegalArgumentException("Targa nu a putut fi plasata in lume.");
        }
        if (seat.isPresent() && !MedicalTransport.attach((ServerPlayer)seat.get(), s)) {
            s.discard();
            throw new IllegalArgumentException("Pacientul nu a putut fi transferat pe targa.");
        }
        MedicalData data = MedicalData.get(p.server);
        data.fleet.deployed.put(van.getUUID(), s.getUUID());
        data.setDirty();
        van.getPersistentData().putUUID(CART, s.getUUID());
        van.setStretcherOut(true);
    }

    private static void load(ServerPlayer p, AmbulanceEntity van) {
        StretcherEntity s = MedicalTransport.cart(van);
        if (s == null) {
            throw new IllegalArgumentException("Targa nu a fost gasita.");
        }
        String error = MedicalTransport.dockFailure(p, van, s);
        if (error != null) {
            throw new IllegalArgumentException(error);
        }
        s.dock(p, van);
    }

    static String dockFailure(ServerPlayer p, AmbulanceEntity van, StretcherEntity s) {
        return MedicalTransport.dockFailure(p, van, s, true);
    }

    static String dockFailure(ServerPlayer p, AmbulanceEntity van, StretcherEntity s, boolean starting) {
        String readyError = MedicalTransport.readyFailure(p, van);
        if (readyError != null) {
            return readyError;
        }
        if (!van.stretcherOut() || !s.getUUID().equals(MedicalTransport.uuid((Entity)van, CART))) {
            return "Aceasta targa nu apartine acestei ambulante.";
        }
        if (starting && s.dockingVehicle() >= 0) {
            return "Targa se incarca deja.";
        }
        if (!starting && s.dockingVehicle() != van.getId()) {
            return "Targa nu se mai incarca in aceasta ambulanta.";
        }
        if (s.medic() >= 0) {
            return "Finalizeaza ridicarea pacientului mai intai.";
        }
        if (!MedicalTransport.inRearDockZone(van, s.position())) {
            return "Apropie targa de spatele ambulantei.";
        }
        if (s.handle() != null && !s.handle().equals(p.getUUID())) {
            return "Altcineva tine manerul targii.";
        }
        if (!van.getSeatTracker().isSeatAvailable(AmbulanceControl.STRETCHER.seatIndex()) || MedicalTransport.uuid((Entity)van, OCCUPANT) != null) {
            return "Suportul targii din ambulanta este deja ocupat.";
        }
        if (MedicalTransport.occupied(s) && !(s.getFirstPassenger() instanceof ServerPlayer)) {
            return "Ocupant invalid pe targa.";
        }
        AABB corridor = MedicalTransport.footprint(s.position(), s.getYRot()).minmax(MedicalTransport.footprint(MedicalTransport.deck(van), van.getYRot()));
        if (p.level().getBlockCollisions((Entity)s, corridor).iterator().hasNext()) {
            return "Spatiul dintre targa si ambulanta este blocat.";
        }
        return null;
    }

    static boolean canDock(ServerPlayer p, AmbulanceEntity van, StretcherEntity s) {
        return MedicalTransport.dockFailure(p, van, s, true) == null;
    }

    static boolean canContinueDock(ServerPlayer p, AmbulanceEntity van, StretcherEntity s) {
        return MedicalTransport.dockFailure(p, van, s, false) == null;
    }

    static void finishDock(ServerPlayer p, AmbulanceEntity van, StretcherEntity s) {
        if (MedicalTransport.occupied(s)) {
            ServerPlayer patient;
            Entity entity = s.getFirstPassenger();
            if (!(entity instanceof ServerPlayer) || !MedicalTransport.attach(patient = (ServerPlayer)entity, (Entity)van)) {
                return;
            }
            MedicalTransport.record(p, patient, "Incarcat in ambulanta");
        }
        s.brake();
        van.setStretcherOut(false);
        van.level().playSound(null, van.getX(), van.getY(), van.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.45f, 1.15f);
        s.discard();
    }

    public static void record(ServerPlayer medic, ServerPlayer patient, String action) {
        MedicalDispatch d = MedicalDispatch.get(medic);
        MedicalDispatch.Case job = d.cases.values().stream().filter(c -> c.stage != MedicalDispatch.Stage.CLOSED && "In ingrijire".equals(c.patients.get(patient.getUUID()))).findFirst().orElseGet(() -> d.current(d.crew(medic.getUUID())));
        if (job == null) {
            job = new MedicalDispatch.Case();
            job.caller = medic.getUUID();
            job.name = patient.getScoreboardName();
            job.description = "Interventie la fata locului";
            job.dimension = patient.level().dimension().location().toString();
            job.x = patient.getBlockX();
            job.y = patient.getBlockY();
            job.z = patient.getBlockZ();
            job.created = System.currentTimeMillis();
            job.take(d.crew(medic.getUUID()));
            d.cases.put(job.id, job);
        } else if (job.stage == MedicalDispatch.Stage.OPEN && d.current(d.crew(medic.getUUID())) == null) {
            job.take(d.crew(medic.getUUID()));
        }
        job.patients.putIfAbsent(patient.getUUID(), "In ingrijire");
        job.names.put(patient.getUUID(), patient.getScoreboardName());
        job.note(medic.getScoreboardName(), action + " / " + patient.getScoreboardName());
        MedicalData.get(medic.server).setDirty();
    }

    static {
        TRANSITION_LOCK = new AttributeModifier(UUID.fromString("8e2f0a11-7d5c-414b-a132-0842c5c63a11"), "Medical carry transition", -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        CARRY_TRANSITIONS = new HashMap<UUID, CarryTransition>();
    }

    private record CarryTransition(S2C_MedicalCarryTransition.Phase phase, UUID medicUuid, UUID patientUuid, int medicId, int patientId, UUID cartUuid, int cartId, long startTick, int durationTicks, Vec3 medicStart, Vec3 targetStart, ResourceKey<Level> dimension) {
    }
}
