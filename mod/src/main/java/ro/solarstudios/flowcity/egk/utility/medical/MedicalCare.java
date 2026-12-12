package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_OpenMedicalMinigame;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncInteractionState;

@Mod.EventBusSubscriber(modid="flowcitycore")
public final class MedicalCare {
    private static final ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.DoubleValue severeHit = builder.defineInRange("criticalDamage", 18.0, 1.0, 10000.0);
    private static final ForgeConfigSpec.DoubleValue surplus = builder.defineInRange("criticalOverkill", 6.0, 0.0, 1000.0);
    private static final ForgeConfigSpec.IntValue respawnWithMedics = builder.defineInRange("respawnMinutesWithMedics", 13, 1, 60);
    private static final ForgeConfigSpec.IntValue respawnWithoutMedics = builder.defineInRange("respawnMinutesWithoutMedics", 5, 1, 60);
    private static final ForgeConfigSpec.IntValue earlyRespawnWindow = builder.defineInRange("earlyRespawnWindowMinutes", 2, 0, 30);
    public static final ForgeConfigSpec CONFIG = builder.build();
    public static final String CONSCIOUS = "MedicalConscious";
    public static final String START = "MedicalFallTick";
    public static final int DEFAULT_MEDICS_MINUTES = 13;
    public static final int DEFAULT_NO_MEDICS_MINUTES = 5;
    public static final int DEFAULT_EARLY_WINDOW_MINUTES = 2;
    private static final Map<Integer, Treatment> treatments = new HashMap<Integer, Treatment>();
    public static final double TREATMENT_REACH_SQ = 4.0;

    public static int respawnMinutesWithMedics() {
        return CONFIG.isLoaded() ? (Integer)respawnWithMedics.get() : 13;
    }

    public static int respawnMinutesWithoutMedics() {
        return CONFIG.isLoaded() ? (Integer)respawnWithoutMedics.get() : 5;
    }

    public static int earlyRespawnWindowMinutes() {
        return CONFIG.isLoaded() ? (Integer)earlyRespawnWindow.get() : 2;
    }

    public static void setRespawnTimings(int withMedicsMinutes, int withoutMedicsMinutes, int earlyWindowMinutes) {
        if (withMedicsMinutes < 1 || withMedicsMinutes > 60 || withoutMedicsMinutes < 1 || withoutMedicsMinutes > 60 || earlyWindowMinutes < 0 || earlyWindowMinutes > 30) {
            throw new IllegalArgumentException("Invalid medical respawn timings");
        }
        respawnWithMedics.set(withMedicsMinutes);
        respawnWithoutMedics.set(withoutMedicsMinutes);
        earlyRespawnWindow.set(earlyWindowMinutes);
        if (CONFIG.isLoaded()) {
            CONFIG.save();
        }
    }

    public static int computeBleedoutSeconds(boolean medicsAvailable, int withMedicsMin, int withoutMedicsMin) {
        return Math.max(1, medicsAvailable ? withMedicsMin : withoutMedicsMin) * 60;
    }

    public static int computeEarlyRespawnThresholdSeconds(int totalSeconds, int earlyWindowMin) {
        if (earlyWindowMin <= 0) {
            return -1;
        }
        int maxWindow = Math.max(0, totalSeconds - 30);
        int effective = Math.min(earlyWindowMin * 60, maxWindow);
        return effective <= 0 ? -1 : effective;
    }

    public static int downedBleedoutSeconds(boolean medicsAvailable) {
        return MedicalCare.computeBleedoutSeconds(medicsAvailable, MedicalCare.respawnMinutesWithMedics(), MedicalCare.respawnMinutesWithoutMedics());
    }

    public static int earlyRespawnThresholdSeconds(int totalSeconds) {
        return MedicalCare.computeEarlyRespawnThresholdSeconds(totalSeconds, MedicalCare.earlyRespawnWindowMinutes());
    }

    static String thresholds() {
        return String.valueOf(severeHit.get()) + " " + String.valueOf(surplus.get());
    }

    static double[] parseThresholds(String input) {
        String[] values = input.strip().split("\\s+");
        if (values.length != 2) {
            throw new IllegalArgumentException();
        }
        double hit = Double.parseDouble(values[0]);
        double overkill = Double.parseDouble(values[1]);
        if (!Double.isFinite(hit) || !Double.isFinite(overkill) || hit < 1.0 || hit > 10000.0 || overkill < 0.0 || overkill > 1000.0) {
            throw new IllegalArgumentException();
        }
        return new double[]{hit, overkill};
    }

    static void setThresholds(String input) {
        double[] thresholds = MedicalCare.parseThresholds(input);
        severeHit.set(thresholds[0]);
        surplus.set(thresholds[1]);
        CONFIG.save();
    }

    public static boolean conscious(Player p) {
        return p.getPersistentData().getBoolean(CONSCIOUS);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        ServerPlayer p;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && !DownedManager.isDowned((Player)(p = (ServerPlayer)livingEntity))) {
            DamageSource source = event.getSource();
            float hit = event.getAmount();
            boolean critical = source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.FELL_OUT_OF_WORLD) || (double)hit >= (Double)severeHit.get() || (double)(hit - p.getHealth()) >= (Double)surplus.get();
            p.getPersistentData().putBoolean(CONSCIOUS, hit >= p.getHealth() && !critical);
            p.getPersistentData().putLong("MedicalHitTick", p.level().getGameTime());
        }
    }

    public static void holdCritical(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (MedicalCare.conscious((Player)p) || p.isPassenger()) {
            data.remove("MedicalAnchorX");
            return;
        }
        if (!data.contains("MedicalAnchorX") || !p.level().dimension().location().toString().equals(data.getString("MedicalAnchorWorld"))) {
            data.putDouble("MedicalAnchorX", p.getX());
            data.putDouble("MedicalAnchorZ", p.getZ());
            data.putString("MedicalAnchorWorld", p.level().dimension().location().toString());
        }
        double x = data.getDouble("MedicalAnchorX");
        double z = data.getDouble("MedicalAnchorZ");
        if (Math.abs(x - p.getX()) > 0.04 || Math.abs(z - p.getZ()) > 0.04) {
            p.connection.teleport(x, p.getY(), z, p.getYRot(), p.getXRot());
        }
        p.setDeltaMovement(0.0, p.getDeltaMovement().y, 0.0);
    }

    static Mode mode(boolean revive, boolean medkit, boolean duty, int onlineMedics, boolean conscious) {
        if (!revive) {
            return Mode.BANDAGE;
        }
        if (duty && conscious) {
            return Mode.MEDIC;
        }
        if (medkit && onlineMedics == 0) {
            return Mode.CIVIL;
        }
        return null;
    }

    static boolean careSeats(int helper, int patient) {
        return helper == AmbulanceControl.ATTENDANT.seatIndex() && patient == AmbulanceControl.STRETCHER.seatIndex();
    }

    public static boolean besideStretcher(Player helper, LivingEntity patient) {
        AmbulanceEntity van;
        block3: {
            block2: {
                Entity entity = helper.getVehicle();
                if (!(entity instanceof AmbulanceEntity)) break block2;
                van = (AmbulanceEntity)entity;
                if (patient.getVehicle() == van) break block3;
            }
            return false;
        }
        return MedicalCare.careSeats(van.getSeatTracker().getSeatIndex(helper.getUUID()), van.getSeatTracker().getSeatIndex(patient.getUUID()));
    }

    public static boolean withinReach(ServerPlayer helper, ServerPlayer patient) {
        return MedicalCare.withinReach(helper, patient, 4.0);
    }

    private static boolean withinReach(ServerPlayer helper, ServerPlayer patient, double maxDistSq) {
        if (patient.getVehicle() instanceof AmbulanceEntity) {
            return helper.isPassenger() && MedicalCare.besideStretcher((Player)helper, (LivingEntity)patient) && MedicalService.working(helper, MedicalRoster.Right.TREAT);
        }
        return helper.distanceToSqr((Entity)patient) <= maxDistSq;
    }

    public static boolean hasItemPermission(ServerPlayer player, MedicalConfigManager.MedicalItemConfig config) {
        return MedicalCare.hasItemPermission(player, config, MedicalService.working(player, MedicalRoster.Right.TREAT));
    }

    static boolean hasItemPermission(ServerPlayer player, MedicalConfigManager.MedicalItemConfig config, boolean medicOnDuty) {
        if (config == null) {
            return false;
        }
        if (!config.requiresPermission) {
            return true;
        }
        if (medicOnDuty && "eutility.medkit".equals(config.permissionNode)) {
            return true;
        }
        return PermissionHelper.hasRawPermission(player, config.permissionNode);
    }

    static Mode eligible(ServerPlayer helper, ServerPlayer patient, ItemStack stack) {
        return MedicalCare.eligibleWithReach(helper, patient, stack, 4.0);
    }

    private static Mode eligibleWithReach(ServerPlayer helper, ServerPlayer patient, ItemStack stack, double maxDistSq) {
        if (!helper.isAlive() || helper.isSpectator() || HandcuffManager.isHandcuffed((Player)helper) || DownedManager.isDowned((Player)helper) || !DownedManager.isDowned((Player)patient) || patient.level() != helper.level() || !MedicalCare.withinReach(helper, patient, maxDistSq)) {
            return null;
        }
        MedicalConfigManager.MedicalItemConfig config = MedicalConfigManager.getConfig(stack);
        if (config == null) {
            return null;
        }
        boolean duty = MedicalService.working(helper, MedicalRoster.Right.TREAT);
        int onlineMedics = MedicalService.onlineMedics(helper.server);
        Mode mode = MedicalCare.mode(config.canRevive, MedicalCare.isMedkit(stack), duty, onlineMedics, MedicalCare.conscious((Player)patient));
        if (mode == Mode.BANDAGE && !MedicalCare.hasItemPermission(helper, config, false)) {
            return null;
        }
        if (mode == Mode.MEDIC && !MedicalCare.hasItemPermission(helper, config, true)) {
            return null;
        }
        return mode;
    }

    public static String rejectionMessage(ServerPlayer helper, ServerPlayer patient, ItemStack stack, boolean isMedkit) {
        if (!isMedkit) {
            return "Nu poti bandaja pacientul acum.";
        }
        if (DownedManager.isBeingHelped(patient.getId())) {
            return "Cineva acorda deja primul ajutor!";
        }
        if (DownedManager.isHelping(helper.getUUID()) || MedkitDefibEntity.findActiveForActor((Player)helper) != null) {
            return "Acordezi deja un tratament medical!";
        }
        if (MedicalTransport.isInCarryTransition((Player)helper, (Player)patient)) {
            return "Pacientul este in curs de ridicare!";
        }
        if (MedicalService.working(helper, MedicalRoster.Right.TREAT)) {
            if (!MedicalCare.conscious((Player)patient)) {
                return "Pacientul este in stare critica! Stabilizeaza-l cu un bandaj si transporta-l la spital.";
            }
            return "Nu poti folosi trusa medicala acum.";
        }
        if (MedicalService.hasTreatmentRank(helper)) {
            return "Esti in afara turei! Intra in tura din tableta pentru a folosi trusa medicala.";
        }
        if (MedicalService.onlineMedics(helper.server) > 0) {
            return "Sunt medici online! Poti doar sa bandajezi si sa suni la 112.";
        }
        return "Nu poti folosi trusa medicala acum.";
    }

    public static long begin(ServerPlayer medic, ServerPlayer patient, InteractionHand hand) {
        return MedicalCare.reserve(medic, patient, medic.getItemInHand(hand), hand, -1);
    }

    private static long reserve(ServerPlayer medic, ServerPlayer patient, ItemStack held, InteractionHand hand, int slot) {
        MedkitDefibEntity defib;
        int tier;
        Mode mode = MedicalCare.eligible(medic, patient, held);
        if (mode == null || DownedManager.isBeingHelped(patient.getId()) || DownedManager.isHelping(medic.getUUID()) || MedicalTransport.isInCarryTransition((Player)medic, (Player)patient) || MedkitDefibEntity.findActiveForActor((Player)medic) != null) {
            return 0L;
        }
        long token = RandomSource.create().nextLong() | 1L;
        Item reservedItem = held.getItem();
        int defibEntityId = -1;
        if (mode != Mode.BANDAGE && !patient.isPassenger() && !medic.isPassenger() && (tier = MedicalCare.medkitTier(held)) > 0 && (defib = MedkitDefibEntity.startSequence(medic, patient, held, tier, token)) != null) {
            defibEntityId = defib.getId();
        }
        treatments.put(patient.getId(), new Treatment(token, patient.getUUID(), reservedItem, hand, slot, mode, MedicalService.roster((ServerPlayer)medic).dutyRevision, patient.getPersistentData().getLong(START), defibEntityId));
        DownedManager.startHelpInteraction(patient.getId(), medic.getUUID());
        return token;
    }

    public static boolean isMedkit(ItemStack stack) {
        return MedicalCare.medkitTier(stack) > 0;
    }

    private static int medkitTier(ItemStack stack) {
        String s = MedicalCare.supply(stack);
        if (!s.startsWith("m_medkit")) {
            return 0;
        }
        return Character.digit(s.charAt(s.length() - 1), 10);
    }

    public static boolean hasActiveDefib(int patientId) {
        Treatment t = treatments.get(patientId);
        return t != null && t.defibEntityId > 0;
    }

    @Nullable
    public static MedkitDefibEntity activeDefib(ServerPlayer helper, int patientId) {
        MedkitDefibEntity defib;
        Treatment t = treatments.get(patientId);
        if (t == null || t.defibEntityId <= 0) {
            return null;
        }
        Entity entity = helper.serverLevel().getEntity(t.defibEntityId);
        return entity instanceof MedkitDefibEntity ? (defib = (MedkitDefibEntity)entity) : null;
    }

    public static ItemStack held(ServerPlayer helper, ServerPlayer patient, long token) {
        Treatment t = treatments.get(patient.getId());
        if (t == null || t.token != token || !t.patient.equals(patient.getUUID()) || t.episode != patient.getPersistentData().getLong(START)) {
            return ItemStack.EMPTY;
        }
        if (t.hand == null && (!MedicalService.working(helper, MedicalRoster.Right.TREAT) || t.defibEntityId <= 0 && !helper.hasLineOfSight((Entity)patient))) {
            return ItemStack.EMPTY;
        }
        if (t.defibEntityId > 0) {
            MedkitDefibEntity defib;
            Entity entity = helper.serverLevel().getEntity(t.defibEntityId);
            if (!(entity instanceof MedkitDefibEntity) || !(defib = (MedkitDefibEntity)entity).isMinigameActiveFor((Player)helper, (Player)patient)) {
                return ItemStack.EMPTY;
            }
            ItemStack escrowedStack = new ItemStack((ItemLike)t.item);
            if (MedicalCare.eligibleWithReach(helper, patient, escrowedStack, 6.25) != t.mode || t.mode == Mode.CIVIL && MedicalService.roster((ServerPlayer)helper).dutyRevision != t.shift) {
                return ItemStack.EMPTY;
            }
            return escrowedStack;
        }
        ItemStack stack = t.stack(helper.getInventory());
        if (stack.isEmpty() || MedicalCare.eligible(helper, patient, stack) != t.mode || t.mode == Mode.CIVIL && MedicalService.roster((ServerPlayer)helper).dutyRevision != t.shift) {
            return ItemStack.EMPTY;
        }
        return stack;
    }

    private static String supply(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !"egk".equals(key.getNamespace())) {
            return "";
        }
        String path = key.getPath();
        return path.matches("m_(bandage[1-5]|medkit[1-4])") ? path : "";
    }

    static void treatmentButtons(ServerPlayer p, ServerPlayer patient, MedicalPackets.View view) {
        if (!MedicalCare.withinReach(p, patient) || DownedManager.isBeingHelped(patient.getId())) {
            return;
        }
        HashSet<Item> shown = new HashSet<Item>();
        Inventory inventory = p.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); ++slot) {
            String supply;
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !shown.add(stack.getItem()) || (supply = MedicalCare.supply(stack)).isEmpty() || MedicalCare.eligible(p, patient, stack) == null) continue;
            String label = supply.startsWith("m_medkit") ? "Foloseste trusa " : "Aplica bandaj ";
            view.button("aid/" + String.valueOf(patient.getUUID()) + "/" + slot + "/" + supply, label + supply.charAt(supply.length() - 1));
        }
    }

    static void startFromTablet(ServerPlayer p, String key, UUID examined) {
        ServerPlayer patient;
        Entity entity;
        String[] parts = key.split("/");
        int slot = Integer.parseInt(parts[2]);
        Inventory inventory = p.getInventory();
        if (!(MedicalService.working(p, MedicalRoster.Right.TREAT) && slot >= 0 && slot < inventory.getContainerSize() && UUID.fromString(parts[1]).equals(examined) && (entity = p.serverLevel().getEntity(examined)) instanceof ServerPlayer && p.hasLineOfSight((Entity)(patient = (ServerPlayer)entity)))) {
            throw new IllegalArgumentException();
        }
        ItemStack stack = inventory.getItem(slot);
        String supply = MedicalCare.supply(stack);
        if (supply.isEmpty() || !supply.equals(parts[3])) {
            throw new IllegalArgumentException();
        }
        long token = MedicalCare.reserve(p, patient, stack, null, slot);
        if (token == 0L) {
            throw new IllegalArgumentException();
        }
        int tier = Character.digit(supply.charAt(supply.length() - 1), 10);
        if (MedicalCare.hasActiveDefib(patient.getId())) {
            MedicalService.closeAfterTreatmentStart(p);
        } else {
            ModNetwork.sendToPlayer(new S2C_OpenMedicalMinigame(patient.getId(), supply.startsWith("m_medkit"), tier, token), p);
        }
        ModNetwork.sendToPlayer(new S2C_SyncInteractionState(true), patient);
    }

    public static boolean matches(int victim, long token) {
        Treatment treatment = treatments.get(victim);
        return treatment != null && treatment.token == token;
    }

    public static void clear(int id) {
        treatments.remove(id);
    }

    public static void clearAll() {
        treatments.clear();
    }

    static enum Mode {
        BANDAGE,
        CIVIL,
        MEDIC;

    }

    record Treatment(long token, UUID patient, Item item, InteractionHand hand, int slot, Mode mode, long shift, long episode, int defibEntityId) {
        Treatment(long token, UUID patient, Item item, InteractionHand hand, int slot, Mode mode, long shift, long episode) {
            this(token, patient, item, hand, slot, mode, shift, episode, -1);
        }

        ItemStack stack(Inventory inventory) {
            int source = this.hand == null ? this.slot : (this.hand == InteractionHand.MAIN_HAND ? inventory.selected : 40);
            ItemStack stack = inventory.getItem(source);
            return stack.is(this.item) ? stack : ItemStack.EMPTY;
        }
    }
}
