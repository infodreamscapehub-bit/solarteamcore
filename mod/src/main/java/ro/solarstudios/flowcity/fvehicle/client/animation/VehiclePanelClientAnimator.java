package ro.solarstudios.flowcity.fvehicle.client.animation;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleMountClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleStandClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.VehiclePanelGestureKinematics;
import ro.solarstudios.flowcity.fvehicle.common.entity.HeldVehicleDataHandler;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDacia1310V2Action;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_VehiclePanelGesturePacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;
import ro.solarstudios.flowcity.fvehicle.compat.ClientDownedState;
import ro.solarstudios.flowcity.fvehicle.compat.ClientHandcuffState;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.SupermanFlightPlayerAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.GrapplingHookPlayerAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.MedkitDefibClientAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.RadioData;
import ro.solarstudios.flowcity.fvehicle.compat.RadioPresentation;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE, value={Dist.CLIENT})
public final class VehiclePanelClientAnimator {
    private static final float ELBOW_BEND_EPSILON = 1.0E-4f;
    private static final Map<Integer, ActiveGesture> ACTIVE_BY_PLAYER = new ConcurrentHashMap<Integer, ActiveGesture>();
    private static final Map<Integer, Float> ACTIVE_RIGHT_ELBOWS = new ConcurrentHashMap<Integer, Float>();
    private static final Map<Integer, Float> ACTIVE_LEFT_ELBOWS = new ConcurrentHashMap<Integer, Float>();
    private static final Set<Integer> NEEDS_BEND_CLEANUP = ConcurrentHashMap.newKeySet();

    private VehiclePanelClientAnimator() {
    }

    public static void handleGesturePacket(S2C_VehiclePanelGesturePacket packet) {
        float elapsed;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || packet == null) {
            return;
        }
        float sub = Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f);
        long gameTime = level.getGameTime();
        ActiveGesture existing = ACTIVE_BY_PLAYER.get(packet.playerEntityId());
        if (existing != null && !packet.exitPush() && existing.vehicleEntityId() == packet.vehicleEntityId() && existing.gestureType() == packet.gestureType() && existing.opening() == packet.opening() && existing.seatedInside() == packet.seatedInside() && (elapsed = VehiclePanelClientAnimator.computeElapsedTicks((Level)level, existing, sub)) >= 0.0f && elapsed <= 6.5f) {
            ACTIVE_BY_PLAYER.put(packet.playerEntityId(), new ActiveGesture(existing.playerEntityId(), existing.vehicleEntityId(), existing.gestureType(), existing.opening(), false, existing.seatedInside(), packet.localTargetX(), packet.localTargetY(), packet.localTargetZ(), existing.startGameTime(), existing.startSubTick(), existing.durationTicks(), existing.chosenHand(), existing.useTwoHands()));
            return;
        }
        VehiclePanelClientAnimator.startGesture((Level)level, packet.playerEntityId(), packet.vehicleEntityId(), packet.gestureType(), packet.opening(), packet.exitPush(), packet.seatedInside(), packet.localTargetX(), packet.localTargetY(), packet.localTargetZ(), gameTime, sub);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean tryStartArticulatedGesture(@Nullable Player player, ArticulatedVehicleEntity vehicle, @Nullable MessageDacia1310V2Action.Action action, boolean ridingThis) {
        Vec3 localTarget;
        boolean nextOpen;
        VehiclePanelGestureType type;
        if (player == null) return false;
        if (action == null) return false;
        Level level = player.level();
        if (!(level instanceof ClientLevel)) return false;
        ClientLevel level2 = (ClientLevel)level;
        ArticulatedVehicleSpec spec = vehicle.getArticulatedSpec();
        switch (action) {
            case TOGGLE_DOOR_FL: 
            case TOGGLE_DOOR_FR: 
            case TOGGLE_DOOR_RL: 
            case TOGGLE_DOOR_RR: {
                int doorIdx = action.ordinal() - MessageDacia1310V2Action.Action.TOGGLE_DOOR_FL.ordinal();
                ArticulatedVehicleSpec.DoorSpec doorSpec = spec.door(doorIdx);
                if (doorSpec == null) {
                    return false;
                }
                type = VehiclePanelGestureType.DOOR_SWING;
                nextOpen = !vehicle.isDoorOpen(doorIdx);
                localTarget = VehiclePanelGestureType.resolveArticulatedDoorTarget(spec, doorSpec, nextOpen, ridingThis);
                break;
            }
            case TOGGLE_HOOD: {
                if (!spec.hasHood()) return false;
                if (spec.hood() == null) {
                    return false;
                }
                type = VehiclePanelGestureType.HOOD;
                nextOpen = !vehicle.isHoodOpen();
                localTarget = ridingThis && spec.interiorHoodReleaseBox() != null ? spec.interiorHoodReleaseBox().getCenter() : VehiclePanelGestureType.resolveArticulatedPanelTarget(spec, spec.hood(), nextOpen);
                break;
            }
            case TOGGLE_TRUNK_LID: {
                if (ridingThis) return false;
                if (!spec.hasTrunkPanel()) return false;
                if (spec.trunk() == null) return false;
                if (!vehicle.hasTrunk()) {
                    return false;
                }
                type = VehiclePanelGestureType.TRUNK;
                nextOpen = !vehicle.isTrunkOpen();
                localTarget = VehiclePanelGestureType.resolveArticulatedPanelTarget(spec, spec.trunk(), nextOpen);
                break;
            }
            default: {
                return false;
            }
        }
        Minecraft mc = Minecraft.getInstance();
        float sub = Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f);
        VehiclePanelClientAnimator.startGesture((Level)level2, player.getId(), vehicle.getId(), type, nextOpen, false, ridingThis, (float)localTarget.x, (float)localTarget.y, (float)localTarget.z, level2.getGameTime(), sub);
        return true;
    }

    public static boolean tryStartAmbulanceGesture(@Nullable Player player, AmbulanceEntity vehicle, @Nullable AmbulanceControl part, boolean nextEnabled) {
        boolean bl;
        ClientLevel level;
        block3: {
            block1: {
                block2: {
                    block0: {
                        Level level2;
                        if (player == null || part == null || !part.isPanel() || !((level2 = player.level()) instanceof ClientLevel)) break block0;
                        level = (ClientLevel)level2;
                        if (player.getVehicle() != vehicle) break block1;
                        break block2;
                    }
                    return false;
                }
                bl = true;
                break block3;
            }
            bl = false;
        }
        boolean seatedInside = bl;
        VehiclePanelGestureType type = VehiclePanelGestureType.forAmbulanceControl(part);
        Vec3 localTarget = VehiclePanelGestureType.resolveAmbulancePanelTarget(part, part.entityBox(vehicle), nextEnabled);
        Minecraft mc = Minecraft.getInstance();
        float sub = Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f);
        VehiclePanelClientAnimator.startGesture((Level)level, player.getId(), vehicle.getId(), type, nextEnabled, false, seatedInside, (float)localTarget.x, (float)localTarget.y, (float)localTarget.z, level.getGameTime(), sub);
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private static void startGesture(Level level, int playerEntityId, int vehicleEntityId, VehiclePanelGestureType type, boolean opening, boolean exitPush, boolean seatedInside, float localX, float localY, float localZ, long gameTime, float subTick) {
        Entity playerEntity = level.getEntity(playerEntityId);
        Entity vehEntity = level.getEntity(vehicleEntityId);
        if (!(playerEntity instanceof Player)) return;
        Player player = (Player)playerEntity;
        if (!(vehEntity instanceof VehicleEntity)) return;
        VehicleEntity vehicle = (VehicleEntity)vehEntity;
        ArmChoice armChoice = VehiclePanelClientAnimator.resolveArmChoice(player, vehicle, type, exitPush, seatedInside, localX, localY, localZ);
        int duration = type.defaultDurationTicks(opening, exitPush, seatedInside);
        ActiveGesture session = new ActiveGesture(playerEntityId, vehicleEntityId, type, opening, exitPush, seatedInside, localX, localY, localZ, gameTime, subTick, duration, armChoice.hand(), armChoice.useTwoHands());
        if (!VehiclePanelClientAnimator.canPose(player, session)) {
            return;
        }
        ACTIVE_BY_PLAYER.put(playerEntityId, session);
        NEEDS_BEND_CLEANUP.add(playerEntityId);
    }

    private static ArmChoice resolveArmChoice(Player player, VehicleEntity vehicle, VehiclePanelGestureType type, boolean exitPush, boolean seatedInside, float lx, float ly, float lz) {
        float sideDot;
        if (seatedInside) {
            sideDot = lx > 0.05f ? -1.0f : (lx < -0.05f ? 1.0f : 0.0f);
        } else {
            Vec3 worldTarget = VehiclePanelClientAnimator.localToWorld(vehicle, lx, ly, lz, 1.0f);
            sideDot = VehiclePanelClientAnimator.computeSideDot(player, worldTarget, 1.0f);
        }
        HumanoidArm preferredArm = Math.abs(sideDot) > 0.08f ? (sideDot > 0.0f ? HumanoidArm.RIGHT : HumanoidArm.LEFT) : player.getMainArm();
        InteractionHand preferredHand = preferredArm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        InteractionHand oppositeHand = preferredHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack prefStack = player.getItemInHand(preferredHand);
        ItemStack oppStack = player.getItemInHand(oppositeHand);
        InteractionHand chosenHand = preferredHand;
        if (!seatedInside && !prefStack.isEmpty()) {
            if (oppStack.isEmpty()) {
                chosenHand = oppositeHand;
            } else if (CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)prefStack) && !CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)oppStack)) {
                chosenHand = oppositeHand;
            }
        } else if (seatedInside && CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)prefStack) && oppStack.isEmpty()) {
            chosenHand = oppositeHand;
        }
        InteractionHand supportHand = chosenHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        boolean useTwoHands = !seatedInside && !exitPush && type.prefersTwoHands() && player.getItemInHand(supportHand).isEmpty();
        return new ArmChoice(chosenHand, useTwoHands);
    }

    private static Vec3 localToWorld(VehicleEntity vehicle, float lx, float ly, float lz, float partialTick) {
        float vehYawDeg = Mth.lerp((float)partialTick, (float)vehicle.yRotO, (float)vehicle.getYRot());
        Vec3 local = new Vec3((double)lx, (double)ly, (double)lz).yRot(-vehYawDeg * ((float)Math.PI / 180));
        return vehicle.position().add(local);
    }

    private static float computeSideDot(Player player, Vec3 targetWorld, float partialTick) {
        Vec3 toTarget = targetWorld.subtract(player.position());
        double horizLen = Math.hypot(toTarget.x, toTarget.z);
        if (horizLen < 1.0E-4) {
            return 0.0f;
        }
        float yawDeg = Mth.lerp((float)partialTick, (float)player.yRotO, (float)player.getYRot());
        float yawRad = yawDeg * ((float)Math.PI / 180);
        double rightX = -Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);
        return Mth.clamp((float)((float)((toTarget.x * rightX + toTarget.z * rightZ) / horizLen)), (float)-1.0f, (float)1.0f);
    }

    private static float computeHeightDelta(Player player, Vec3 targetWorld) {
        double shoulderY = player.getY() + (player.isCrouching() ? 1.12 : 1.38);
        return Mth.clamp((float)((float)(targetWorld.y - shoulderY)), (float)-0.85f, (float)0.65f);
    }

    @Nullable
    public static ActiveGesture getActive(@Nullable Player player, float partialTick) {
        if (player == null || player.level() == null) {
            return null;
        }
        ActiveGesture session = ACTIVE_BY_PLAYER.get(player.getId());
        if (session == null) {
            return null;
        }
        if (!VehiclePanelClientAnimator.canPose(player, session)) {
            VehiclePanelClientAnimator.removeSession(player.getId());
            return null;
        }
        float elapsed = VehiclePanelClientAnimator.computeElapsedTicks(player.level(), session, partialTick);
        if (elapsed >= (float)session.durationTicks()) {
            VehiclePanelClientAnimator.removeSession(player.getId());
            return null;
        }
        return session;
    }

    public static boolean isAnimatingPlayer(@Nullable Player player) {
        if (player == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        float pt = mc != null ? Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f) : 0.0f;
        return VehiclePanelClientAnimator.getActive(player, pt) != null;
    }

    private static float computeElapsedTicks(Level level, ActiveGesture session, float partialTick) {
        float sub = Mth.clamp((float)partialTick, (float)0.0f, (float)1.0f);
        float elapsed = (float)(level.getGameTime() - session.startGameTime()) + (sub - session.startSubTick());
        return Math.max(0.0f, elapsed);
    }

    private static boolean canPose(@Nullable Player player, @Nullable ActiveGesture session) {
        if (player == null || !player.isAlive() || player.isDeadOrDying() || player.isSpectator() || player.isSleeping() || player.isInvisible() || player.isSwimming() || player.isVisuallySwimming() || player.isFallFlying()) {
            return false;
        }
        if (ClientDownedState.isDowned((UUID)player.getUUID()) || ClientHandcuffState.isCuffed((UUID)player.getUUID()) || CementCarryManager.hasCementBag((Player)player) || !player.getPassengers().isEmpty() || GrapplingHookPlayerAnimator.isAnimatingRopePose((Player)player) || SupermanFlightPlayerAnimator.isControllingPlayer((Player)player) || TireRepairClientAnimator.findActiveKit(player) != null || MotorcycleStandClientAnimator.findActiveForPlayer(player) != null || MotorcycleMountClientAnimator.isPlayerInputLocked(player) || MedkitDefibClientAnimator.findActiveKit((Player)player) != null || HeldVehicleDataHandler.isHoldingVehicle(player)) {
            return false;
        }
        if (session != null) {
            Entity riding = player.getVehicle();
            if (session.seatedInside()) {
                return riding != null && riding.getId() == session.vehicleEntityId();
            }
            if (riding != null) {
                return false;
            }
        }
        return true;
    }

    private static void removeSession(int entityId) {
        ACTIVE_BY_PLAYER.remove(entityId);
        ACTIVE_RIGHT_ELBOWS.remove(entityId);
        ACTIVE_LEFT_ELBOWS.remove(entityId);
    }

    public static void clearAll() {
        ACTIVE_BY_PLAYER.clear();
        ACTIVE_RIGHT_ELBOWS.clear();
        ACTIVE_LEFT_ELBOWS.clear();
        NEEDS_BEND_CLEANUP.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            VehiclePanelClientAnimator.clearAll();
            return;
        }
        Iterator<Map.Entry<Integer, ActiveGesture>> iterator = ACTIVE_BY_PLAYER.entrySet().iterator();
        while (iterator.hasNext()) {
            Player player;
            Entity entity;
            Map.Entry<Integer, ActiveGesture> entry = iterator.next();
            int entityId = entry.getKey();
            ActiveGesture session = entry.getValue();
            float elapsed = VehiclePanelClientAnimator.computeElapsedTicks((Level)level, session, 0.0f);
            if (!(elapsed >= (float)session.durationTicks()) && (entity = level.getEntity(entityId)) instanceof Player && VehiclePanelClientAnimator.canPose(player = (Player)entity, session) && level.getEntity(session.vehicleEntityId()) instanceof VehicleEntity) continue;
            VehiclePanelClientAnimator.removeSession(entityId);
        }
        return;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            VehiclePanelClientAnimator.clearAll();
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VehiclePanelClientAnimator.clearAll();
    }

    public static boolean applyPlayerModelPose(@Nullable Player player, @Nullable PlayerModel<Player> model, float partialTick) {
        float leftWeight;
        if (player == null || model == null || player.level() == null) {
            return false;
        }
        int entityId = player.getId();
        ActiveGesture session = VehiclePanelClientAnimator.getActive(player, partialTick);
        if (session == null) {
            ACTIVE_RIGHT_ELBOWS.remove(entityId);
            ACTIVE_LEFT_ELBOWS.remove(entityId);
            if (NEEDS_BEND_CLEANUP.remove(entityId) && player.getVehicle() == null && !CasualLocomotionPlayerAnimator.isHoldingWeapon((Player)player)) {
                float rBase = CasualLocomotionPlayerAnimator.getActiveArmElbowBend((LivingEntity)player, (HumanoidArm)HumanoidArm.RIGHT);
                float lBase = CasualLocomotionPlayerAnimator.getActiveArmElbowBend((LivingEntity)player, (HumanoidArm)HumanoidArm.LEFT);
                CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)rBase);
                CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightSleeve, (float)0.0f, (float)rBase);
                CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)lBase);
                CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftSleeve, (float)0.0f, (float)lBase);
            }
            return false;
        }
        Entity lBase = player.level().getEntity(session.vehicleEntityId());
        if (!(lBase instanceof VehicleEntity)) {
            VehiclePanelClientAnimator.removeSession(entityId);
            return false;
        }
        VehicleEntity vehicle = (VehicleEntity)lBase;
        NEEDS_BEND_CLEANUP.add(entityId);
        float pt = Mth.clamp((float)partialTick, (float)0.0f, (float)1.0f);
        float elapsed = VehiclePanelClientAnimator.computeElapsedTicks(player.level(), session, pt);
        float u = Mth.clamp((float)(elapsed / Math.max(1.0f, (float)session.durationTicks())), (float)0.0f, (float)1.0f);
        Vec3 targetWorld = VehiclePanelClientAnimator.localToWorld(vehicle, session.localTargetX(), session.localTargetY(), session.localTargetZ(), pt);
        float sideDot = session.seatedInside() ? (session.localTargetX() > 0.05f ? -0.65f : (session.localTargetX() < -0.05f ? 0.65f : 0.0f)) : VehiclePanelClientAnimator.computeSideDot(player, targetWorld, pt);
        float heightDelta = VehiclePanelClientAnimator.computeHeightDelta(player, targetWorld);
        boolean rightPrimary = session.chosenHand() == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
        VehiclePanelGestureKinematics.ThirdPersonPoseSample sample = VehiclePanelGestureKinematics.computeThirdPersonPose(session.gestureType(), session.opening(), session.exitPush(), session.seatedInside(), rightPrimary, session.useTwoHands(), u, sideDot, heightDelta);
        float rightWeight = rightPrimary ? sample.primaryArmWeight() : sample.supportArmWeight();
        float f = leftWeight = rightPrimary ? sample.supportArmWeight() : sample.primaryArmWeight();
        if (CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)VehiclePanelClientAnimator.getArmStack(player, HumanoidArm.RIGHT))) {
            rightWeight = 0.0f;
        }
        if (CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)VehiclePanelClientAnimator.getArmStack(player, HumanoidArm.LEFT))) {
            leftWeight = 0.0f;
        }
        if (rightWeight <= 0.005f && leftWeight <= 0.005f) {
            ACTIVE_RIGHT_ELBOWS.remove(entityId);
            ACTIVE_LEFT_ELBOWS.remove(entityId);
            return false;
        }
        if (sample.torsoWeight() > 0.005f) {
            model.body.xRot = Mth.clamp((float)(model.body.xRot + sample.torsoPitchAddRad() * sample.torsoWeight()), (float)-0.35f, (float)0.55f);
            model.body.yRot = Mth.clamp((float)(model.body.yRot + sample.torsoYawAddRad() * sample.torsoWeight()), (float)-0.55f, (float)0.55f);
            model.head.xRot = Mth.clamp((float)(model.head.xRot + sample.headPitchAddRad()), (float)-1.05f, (float)1.05f);
            model.head.yRot = Mth.clamp((float)(model.head.yRot + sample.headYawAddRad()), (float)-1.1f, (float)1.1f);
        }
        if (rightWeight > 0.005f) {
            model.rightArm.xRot = Mth.lerp((float)rightWeight, (float)model.rightArm.xRot, (float)sample.rightArmXRot());
            model.rightArm.yRot = Mth.lerp((float)rightWeight, (float)model.rightArm.yRot, (float)sample.rightArmYRot());
            model.rightArm.zRot = Mth.lerp((float)rightWeight, (float)model.rightArm.zRot, (float)sample.rightArmZRot());
            float baseRight = session.seatedInside() ? model.rightArm.xRot * 0.35f : CasualLocomotionPlayerAnimator.getActiveArmElbowBend((LivingEntity)player, (HumanoidArm)HumanoidArm.RIGHT);
            float rBend = Mth.lerp((float)rightWeight, (float)baseRight, (float)sample.rightElbowBend());
            CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)rBend);
            CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightSleeve, (float)0.0f, (float)rBend);
            ACTIVE_RIGHT_ELBOWS.put(entityId, Float.valueOf(rBend));
        } else {
            ACTIVE_RIGHT_ELBOWS.remove(entityId);
        }
        if (leftWeight > 0.005f) {
            model.leftArm.xRot = Mth.lerp((float)leftWeight, (float)model.leftArm.xRot, (float)sample.leftArmXRot());
            model.leftArm.yRot = Mth.lerp((float)leftWeight, (float)model.leftArm.yRot, (float)sample.leftArmYRot());
            model.leftArm.zRot = Mth.lerp((float)leftWeight, (float)model.leftArm.zRot, (float)sample.leftArmZRot());
            float baseLeft = session.seatedInside() ? model.leftArm.xRot * 0.35f : CasualLocomotionPlayerAnimator.getActiveArmElbowBend((LivingEntity)player, (HumanoidArm)HumanoidArm.LEFT);
            float lBend = Mth.lerp((float)leftWeight, (float)baseLeft, (float)sample.leftElbowBend());
            CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)lBend);
            CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftSleeve, (float)0.0f, (float)lBend);
            ACTIVE_LEFT_ELBOWS.put(entityId, Float.valueOf(lBend));
        } else {
            ACTIVE_LEFT_ELBOWS.remove(entityId);
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        return true;
    }

    private static ItemStack getArmStack(Player player, HumanoidArm arm) {
        return arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem();
    }

    public static float heldElbowBend(@Nullable Player player, @Nullable ItemStack stack, @Nullable HumanoidArm arm) {
        Float bend;
        if (player == null || arm == null || stack == null || stack.isEmpty() || CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)stack)) {
            return 0.0f;
        }
        if (VehiclePanelClientAnimator.getActive(player, 0.0f) == null) {
            return 0.0f;
        }
        Float f = bend = arm == HumanoidArm.RIGHT ? ACTIVE_RIGHT_ELBOWS.get(player.getId()) : ACTIVE_LEFT_ELBOWS.get(player.getId());
        if (bend != null && !(Math.abs(bend.floatValue()) <= 1.0E-4f)) {
            return bend.floatValue();
        }
        return 0.0f;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float f;
        Vec3 targetWorld;
        float u;
        ActiveGesture session;
        LocalPlayer player;
        block4: {
            float pt;
            block2: {
                block3: {
                    block1: {
                        Entity entity;
                        Minecraft mc = Minecraft.getInstance();
                        player = mc.player;
                        if (player == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
                            return;
                        }
                        pt = Mth.clamp((float)((float)event.getPartialTick()), (float)0.0f, (float)1.0f);
                        session = VehiclePanelClientAnimator.getActive((Player)player, pt);
                        if (session == null || !((entity = player.level().getEntity(session.vehicleEntityId())) instanceof VehicleEntity)) break block1;
                        VehicleEntity vehicle = (VehicleEntity)entity;
                        float elapsed = VehiclePanelClientAnimator.computeElapsedTicks(player.level(), session, pt);
                        u = Mth.clamp((float)(elapsed / Math.max(1.0f, (float)session.durationTicks())), (float)0.0f, (float)1.0f);
                        targetWorld = VehiclePanelClientAnimator.localToWorld(vehicle, session.localTargetX(), session.localTargetY(), session.localTargetZ(), pt);
                        if (!session.seatedInside()) break block2;
                        break block3;
                    }
                    return;
                }
                f = session.localTargetX() > 0.05f ? -0.65f : (session.localTargetX() < -0.05f ? 0.65f : 0.0f);
                break block4;
            }
            f = VehiclePanelClientAnimator.computeSideDot((Player)player, targetWorld, pt);
        }
        float sideDot = f;
        float heightDelta = VehiclePanelClientAnimator.computeHeightDelta((Player)player, targetWorld);
        boolean rightPrimary = session.chosenHand() == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
        VehiclePanelGestureKinematics.FirstPersonPoseSample fp = VehiclePanelGestureKinematics.computeFirstPersonPose(session.gestureType(), session.opening(), session.exitPush(), session.seatedInside(), rightPrimary, session.useTwoHands(), u, sideDot, heightDelta);
        event.setPitch(event.getPitch() + fp.cameraPitchNudgeDeg());
        event.setRoll(event.getRoll() + fp.cameraRollNudgeDeg());
    }

    public static double getFirstPersonCameraDipBlocks(@Nullable Player player, float partialTick) {
        boolean bl;
        float heightDelta;
        float sideDot;
        float u;
        ActiveGesture session;
        block4: {
            block2: {
                block3: {
                    block1: {
                        Entity entity;
                        if (player == null || player.level() == null) {
                            return 0.0;
                        }
                        float pt = Mth.clamp((float)partialTick, (float)0.0f, (float)1.0f);
                        session = VehiclePanelClientAnimator.getActive(player, pt);
                        if (session == null || session.seatedInside() || !((entity = player.level().getEntity(session.vehicleEntityId())) instanceof VehicleEntity)) break block1;
                        VehicleEntity vehicle = (VehicleEntity)entity;
                        float elapsed = VehiclePanelClientAnimator.computeElapsedTicks(player.level(), session, pt);
                        u = Mth.clamp((float)(elapsed / Math.max(1.0f, (float)session.durationTicks())), (float)0.0f, (float)1.0f);
                        Vec3 targetWorld = VehiclePanelClientAnimator.localToWorld(vehicle, session.localTargetX(), session.localTargetY(), session.localTargetZ(), pt);
                        sideDot = VehiclePanelClientAnimator.computeSideDot(player, targetWorld, pt);
                        heightDelta = VehiclePanelClientAnimator.computeHeightDelta(player, targetWorld);
                        if (session.chosenHand() != InteractionHand.MAIN_HAND) break block2;
                        break block3;
                    }
                    return 0.0;
                }
                bl = true;
                break block4;
            }
            bl = false;
        }
        boolean rightPrimary = bl == (player.getMainArm() == HumanoidArm.RIGHT);
        return VehiclePanelGestureKinematics.computeFirstPersonPose(session.gestureType(), session.opening(), session.exitPush(), false, rightPrimary, session.useTwoHands(), u, sideDot, heightDelta).cameraDipBlocks();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent(priority=EventPriority.NORMAL)
    public static void onRenderHand(RenderHandEvent event) {
        VehiclePanelGestureKinematics.FirstPersonArmTransform transform;
        InteractionHand oppHand;
        VehicleEntity vehicle;
        ActiveGesture session;
        float pt;
        LocalPlayer player;
        block12: {
            InteractionHand interactionHand;
            block10: {
                block11: {
                    block9: {
                        Entity entity;
                        Minecraft mc = Minecraft.getInstance();
                        player = mc.player;
                        if (player == null || player.isSpectator() || player.isSleeping() || player.isInvisible()) {
                            return;
                        }
                        if (TireRepairClientAnimator.findActiveKit((Player)player) != null || MotorcycleStandClientAnimator.findActiveForPlayer((Player)player) != null || MotorcycleMountClientAnimator.isPlayerInputLocked((Player)player) || MedkitDefibClientAnimator.findActiveKit((Player)player) != null) {
                            return;
                        }
                        pt = Mth.clamp((float)event.getPartialTick(), (float)0.0f, (float)1.0f);
                        session = VehiclePanelClientAnimator.getActive((Player)player, pt);
                        if (session == null || !((entity = player.level().getEntity(session.vehicleEntityId())) instanceof VehicleEntity)) break block9;
                        vehicle = (VehicleEntity)entity;
                        if (session.chosenHand() != InteractionHand.MAIN_HAND) break block10;
                        break block11;
                    }
                    return;
                }
                interactionHand = InteractionHand.OFF_HAND;
                break block12;
            }
            interactionHand = oppHand = InteractionHand.MAIN_HAND;
        }
        if (!(event.getHand() == session.chosenHand() || session.useTwoHands() && event.getHand() == oppHand)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (CasualLocomotionPlayerAnimator.isWeaponStack((ItemStack)stack) || RadioData.isRadio((ItemStack)stack)) {
            return;
        }
        float elapsed = VehiclePanelClientAnimator.computeElapsedTicks(player.level(), session, pt);
        float u = Mth.clamp((float)(elapsed / Math.max(1.0f, (float)session.durationTicks())), (float)0.0f, (float)1.0f);
        Vec3 targetWorld = VehiclePanelClientAnimator.localToWorld(vehicle, session.localTargetX(), session.localTargetY(), session.localTargetZ(), pt);
        float sideDot = session.seatedInside() ? (session.localTargetX() > 0.05f ? -0.65f : (session.localTargetX() < -0.05f ? 0.65f : 0.0f)) : VehiclePanelClientAnimator.computeSideDot((Player)player, targetWorld, pt);
        float heightDelta = VehiclePanelClientAnimator.computeHeightDelta((Player)player, targetWorld);
        boolean rightPrimary = session.chosenHand() == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
        VehiclePanelGestureKinematics.FirstPersonPoseSample fp = VehiclePanelGestureKinematics.computeFirstPersonPose(session.gestureType(), session.opening(), session.exitPush(), session.seatedInside(), rightPrimary, session.useTwoHands(), u, sideDot, heightDelta);
        boolean isPrimaryHand = event.getHand() == session.chosenHand();
        VehiclePanelGestureKinematics.FirstPersonArmTransform firstPersonArmTransform = transform = isPrimaryHand ? fp.primaryArm() : fp.supportArm();
        if (!transform.visible()) {
            return;
        }
        boolean rightArm = isPrimaryHand ? rightPrimary : !rightPrimary;
        event.setCanceled(true);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        try {
            pose.translate(transform.wx(), transform.wy(), transform.wz());
            pose.mulPose(Axis.YP.rotationDegrees(transform.yawDeg()));
            pose.mulPose(Axis.ZP.rotationDegrees(transform.rollDeg()));
            pose.mulPose(Axis.XP.rotationDegrees(transform.pitchDeg()));
            RadioPresentation.arm((PoseStack)pose, (MultiBufferSource)buffer, (AbstractClientPlayer)player, (boolean)rightArm, (float)0.0f, (int)light);
        }
        finally {
            pose.popPose();
        }
    }

    public record ActiveGesture(int playerEntityId, int vehicleEntityId, VehiclePanelGestureType gestureType, boolean opening, boolean exitPush, boolean seatedInside, float localTargetX, float localTargetY, float localTargetZ, long startGameTime, float startSubTick, int durationTicks, InteractionHand chosenHand, boolean useTwoHands) {
    }

    private record ArmChoice(InteractionHand hand, boolean useTwoHands) {
    }
}
