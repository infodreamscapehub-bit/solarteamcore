package ro.solarstudios.flowcity.egk.utility.medical;

import java.lang.invoke.LambdaMetafactory;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalDispatch;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;

@Mod.EventBusSubscriber(modid="flowcitycore")
public final class MedicalHospital {
    private static final String RECOVERY = "eutility.HospitalRecovery";
    static final int RECOVERY_TICKS = 1200;

    public static boolean recovering(ServerPlayer patient) {
        return patient.getPersistentData().contains(RECOVERY, 10);
    }

    static boolean availableBed(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD && (Boolean)state.getValue(BedBlock.OCCUPIED) == false;
    }

    private static boolean ready(ServerPlayer medic, StretcherEntity cart, ServerPlayer patient) {
        return cart.getFirstPassenger() == patient && !MedicalHospital.recovering(patient) && DownedManager.isDowned((Player)patient) && patient.getPersistentData().getBoolean("eutility.is_stabilized") && MedicalTransport.canTransport(medic) && !medic.isPassenger() && medic.level() == cart.level() && medic.distanceToSqr((Entity)cart) <= 9.0 && medic.hasLineOfSight((Entity)patient) && cart.medic() < 0 && cart.dockingVehicle() < 0 && (cart.handle() == null || medic.getUUID().equals(cart.handle()));
    }

    private static BlockPos foot(BlockPos head, BlockState state) {
        return head.relative(((Direction)state.getValue(BedBlock.FACING)).getOpposite());
    }

    private static boolean usable(ServerPlayer medic, StretcherEntity cart, ServerPlayer patient, BlockPos head, BlockState state) {
        ServerLevel level = medic.serverLevel();
        if (!MedicalHospital.availableBed(state)) {
            return false;
        }
        BlockPos foot = MedicalHospital.foot(head, state);
        if (!level.hasChunkAt(foot)) {
            return false;
        }
        BlockState other = level.getBlockState(foot);
        if (!other.is(state.getBlock()) || other.getValue(BedBlock.PART) != BedPart.FOOT || other.getValue(BedBlock.FACING) != state.getValue(BedBlock.FACING) || !HospitalManager.admitsBed(level.dimension().location().toString(), head, foot)) {
            return false;
        }
        Vec3 near = Vec3.atCenterOf((Vec3i)(cart.position().distanceToSqr(Vec3.atCenterOf((Vec3i)head)) <= cart.position().distanceToSqr(Vec3.atCenterOf((Vec3i)foot)) ? head : foot));
        if (cart.position().distanceToSqr(near) > 7.0 || medic.position().distanceToSqr(near) > 12.0 || Math.abs(cart.getY() - (double)head.getY()) > 1.25) {
            return false;
        }
        for (BlockPos pos : new BlockPos[]{head, foot}) {
            BlockPos above = pos.above();
            if (level.getBlockState(above).getCollisionShape((BlockGetter)level, above).isEmpty()) continue;
            return false;
        }
        if (level.clip(new ClipContext(cart.position().add(0.0, 1.05, 0.0), near.add(0.0, 0.55, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)cart)).getType() != HitResult.Type.MISS) {
            return false;
        }
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(head).minmax(new AABB(foot)).expandTowards(0.0, 1.0, 0.0), p -> p != patient && p != medic).isEmpty();
    }

    private static BlockPos nearest(ServerPlayer medic, StretcherEntity cart, ServerPlayer patient) {
        if (!MedicalHospital.ready(medic, cart, patient)) {
            return null;
        }
        ServerLevel level = medic.serverLevel();
        BlockPos center = cart.blockPosition();
        BlockPos best = null;
        double distance = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed((BlockPos)center.offset(-4, -1, -4), (BlockPos)center.offset(4, 1, 4))) {
            double d;
            BlockState state;
            if (!level.hasChunkAt(pos) || !MedicalHospital.availableBed(state = level.getBlockState(pos)) || !((d = Math.min(cart.position().distanceToSqr(Vec3.atCenterOf((Vec3i)pos)), cart.position().distanceToSqr(Vec3.atCenterOf((Vec3i)MedicalHospital.foot(pos, state))))) < distance) || !MedicalHospital.usable(medic, cart, patient, pos, state)) continue;
            best = pos.immutable();
            distance = d;
        }
        return best;
    }

    public static void clickPatient(ServerPlayer medic, ServerPlayer patient, StretcherEntity cart) {
        BlockPos head = MedicalHospital.nearest(medic, cart, patient);
        if (head == null) {
            medic.displayClientMessage((Component)Component.literal((String)"Internarea necesita un pacient stabilizat, drept de transport si un pat liber in zona spitalului."), true);
            return;
        }
        MedicalHospital.admit(medic, patient, cart, head);
    }

    static void view(ServerPlayer medic, StretcherEntity cart, MedicalPackets.View view) {
        Entity entity = cart.getFirstPassenger();
        if (!(entity instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer patient = (ServerPlayer)entity;
        BlockPos head = MedicalHospital.nearest(medic, cart, patient);
        if (head != null) {
            view.button("handover/" + cart.getId() + "/" + head.asLong() + "/" + String.valueOf(patient.getUUID()), "Preda la pat " + head.toShortString());
        }
    }

    static void handover(ServerPlayer medic, String[] parts) {
        ServerPlayer patient;
        StretcherEntity cart;
        if (parts.length != 4) {
            throw new IllegalArgumentException();
        }
        BlockPos head = BlockPos.of((long)Long.parseLong(parts[2]));
        Entity entity = medic.level().getEntity(Integer.parseInt(parts[1]));
        if (!(entity instanceof StretcherEntity && (entity = (cart = (StretcherEntity)entity).getFirstPassenger()) instanceof ServerPlayer && (patient = (ServerPlayer)entity).getUUID().equals(UUID.fromString(parts[3])) && MedicalHospital.ready(medic, cart, patient) && medic.level().hasChunkAt(head) && MedicalHospital.usable(medic, cart, patient, head, medic.level().getBlockState(head)))) {
            throw new IllegalArgumentException();
        }
        MedicalHospital.admit(medic, patient, cart, head);
    }

    private static void admit(ServerPlayer medic, ServerPlayer patient, StretcherEntity cart, BlockPos head) {
        cart.brake();
        MedicalTransport.record(medic, patient, "Internare la pat " + head.toShortString());
        DownedManager.clearDownedState(patient);
        CompoundTag state = new CompoundTag();
        state.putLong("Head", head.asLong());
        state.putString("Dimension", patient.level().dimension().location().toString());
        state.putInt("Remaining", 1200);
        patient.getPersistentData().put(RECOVERY, (Tag)state);
        MedicalHospital.lieDown(patient, head);
        medic.displayClientMessage((Component)Component.literal((String)"Pacient internat pentru 60 de secunde."), true);
    }

    private static void lieDown(ServerPlayer patient, BlockPos head) {
        patient.teleportTo((double)head.getX() + 0.5, (double)head.getY() + 0.6, (double)head.getZ() + 0.5);
        patient.startSleeping(head);
    }

    /*
     * Unable to fully structure code
     */
    @SubscribeEvent
    public static void recover(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !((var2_1 = event.player) instanceof ServerPlayer) || !MedicalHospital.recovering(p = (ServerPlayer)var2_1)) {
            return;
        }
        state = p.getPersistentData().getCompound("eutility.HospitalRecovery");
        head = BlockPos.of((long)state.getLong("Head"));
        sameLevel = p.level().dimension().location().toString().equals(state.getString("Dimension"));
        nearby = sameLevel != false && head.distToCenterSqr((Position)p.position()) <= 16.0 && p.level().hasChunkAt(head) != false;
        bed = nearby != false ? p.level().getBlockState(head) : null;
        v0 = valid = bed != null && bed.getBlock() instanceof BedBlock != false && bed.getValue(BedBlock.PART) == BedPart.HEAD;
        if (!p.isSleeping()) ** GOTO lbl-1000
        if (p.getSleepingPos().filter((Predicate<BlockPos>)LambdaMetafactory.metafactory(null, null, null, (Ljava/lang/Object;)Z, equals(java.lang.Object ), (Lnet/minecraft/core/BlockPos;)Z)((BlockPos)head)).isPresent()) {
            v1 = true;
        } else lbl-1000:
        // 2 sources

        {
            v1 = inAssignedBed = false;
        }
        if (p.isDeadOrDying() || DownedManager.isDowned((Player)p) || !valid || !inAssignedBed && (p.isSleeping() || !MedicalHospital.availableBed(bed))) {
            p.getPersistentData().remove("eutility.HospitalRecovery");
            if (p.isSleeping()) {
                p.stopSleepInBed(true, true);
            }
            if (p.isAlive() && !DownedManager.isDowned((Player)p)) {
                DownedManager.down(p);
                DownedManager.stabilize(p, 90);
                p.sendSystemMessage((Component)Component.literal((String)"Internare intrerupta. Ai nevoie de un pat liber."));
            }
            return;
        }
        if (!inAssignedBed) {
            MedicalHospital.lieDown(p, head);
        }
        if ((remaining = state.getInt("Remaining")) % 20 == 0) {
            p.displayClientMessage((Component)Component.literal((String)("Recuperare: " + remaining / 20 + " s")), true);
        }
        if (remaining > 1) {
            state.putInt("Remaining", remaining - 1);
            return;
        }
        p.getPersistentData().remove("eutility.HospitalRecovery");
        p.stopSleepInBed(true, true);
        p.setHealth(p.getMaxHealth());
        MedicalDispatch.outcome(p, "Recuperat la spital");
        p.displayClientMessage((Component)Component.literal((String)"Recuperare completa. Esti externat."), false);
    }

    @SubscribeEvent
    public static void deferHealing(LivingHealEvent event) {
        ServerPlayer patient;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && MedicalHospital.recovering(patient = (ServerPlayer)livingEntity)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerPlayer p;
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer && MedicalHospital.recovering(p = (ServerPlayer)player) && p.isSleeping())) {
            return;
        }
        CompoundTag state = p.getPersistentData().getCompound(RECOVERY);
        p.getPersistentData().remove(RECOVERY);
        p.stopSleepInBed(true, true);
        p.getPersistentData().put(RECOVERY, (Tag)state);
    }
}
