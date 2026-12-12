package ro.solarstudios.flowcity.fvehicle.client.animation;

import ro.solarstudios.flowcity.fvehicle.client.render.TireRepairKitRenderer;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.item.TireRepairKitItem;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class TireRepairClientAnimator {
    private static final Set<TireRepairKitEntity> CLIENT_KITS = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap()));
    private static final Set<Integer> NEEDS_BEND_CLEANUP = ConcurrentHashMap.newKeySet();

    private TireRepairClientAnimator() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity;
        if (event.getLevel().isClientSide() && (entity = event.getEntity()) instanceof TireRepairKitEntity) {
            TireRepairKitEntity kit = (TireRepairKitEntity)entity;
            CLIENT_KITS.add(kit);
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        Entity entity;
        if (event.getLevel().isClientSide() && (entity = event.getEntity()) instanceof TireRepairKitEntity) {
            TireRepairKitEntity kit = (TireRepairKitEntity)entity;
            CLIENT_KITS.remove(kit);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            Set<TireRepairKitEntity> set = CLIENT_KITS;
            synchronized (set) {
                CLIENT_KITS.removeIf(kit -> kit.level() == event.getLevel());
            }
            NEEDS_BEND_CLEANUP.clear();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Set<TireRepairKitEntity> set = CLIENT_KITS;
        synchronized (set) {
            Iterator<TireRepairKitEntity> iterator = CLIENT_KITS.iterator();
            while (iterator.hasNext()) {
                Player actor;
                TireRepairKitEntity kit = iterator.next();
                if (!kit.isAlive() || !kit.isSettingUp() && !kit.isPickingUp() || (actor = kit.getCarrierPlayer()) == null || !actor.isAlive() || actor instanceof LocalPlayer) continue;
                TireRepairClientAnimator.steerPlayerTowardRepair(actor, kit);
            }
            return;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Nullable
    public static TireRepairKitEntity findActiveKit(@Nullable Player player) {
        if (player == null || player.level() == null || !player.level().isClientSide()) {
            return null;
        }
        Set<TireRepairKitEntity> set = CLIENT_KITS;
        synchronized (set) {
            TireRepairKitEntity kit;
            Iterator<TireRepairKitEntity> it = CLIENT_KITS.iterator();
            while (true) {
                if (!it.hasNext()) {
                    return null;
                }
                kit = it.next();
                if (!kit.isAlive() || kit.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (kit.level() == player.level() && (kit.isSetupBy(player) || kit.isPickupBy(player))) break;
            }
            return kit;
        }
    }

    public static boolean shouldHideHeldItem(@Nullable Player player, @Nullable ItemStack stack) {
        return stack != null && stack.getItem() instanceof TireRepairKitItem && TireRepairClientAnimator.findActiveKit(player) != null;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean isWheelChuckConnected(@Nullable WheeledVehicleEntity vehicle, int slot, float partialTick) {
        if (vehicle == null || slot < 0) {
            return false;
        }
        int vehicleId = vehicle.getId();
        Set<TireRepairKitEntity> set = CLIENT_KITS;
        synchronized (set) {
            TireRepairKitEntity kit;
            Iterator<TireRepairKitEntity> iterator = CLIENT_KITS.iterator();
            do {
                if (iterator.hasNext()) continue;
                return false;
            } while (!(kit = iterator.next()).isAlive() || kit.isRemoved() || kit.level() != vehicle.level() || kit.getTargetVehicleId() != vehicleId || kit.getTargetWheelIndex() != slot || !kit.isInflating() && (!kit.isSettingUp() || !(kit.getSetupProgress(partialTick) >= 0.86f)));
            return true;
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof LocalPlayer)) {
            return;
        }
        LocalPlayer player2 = (LocalPlayer)player;
        TireRepairKitEntity kit = TireRepairClientAnimator.findActiveKit((Player)player2);
        if (kit != null) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0f;
            input.leftImpulse = 0.0f;
            input.jumping = false;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            player2.setSprinting(false);
            Vec3 dm = player2.getDeltaMovement();
            player2.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
            TireRepairClientAnimator.steerPlayerTowardRepair((Player)player2, kit);
            return;
        }
    }

    private static void steerPlayerTowardRepair(Player player, TireRepairKitEntity kit) {
        double dz;
        double dx;
        Vec3 target = kit.position();
        if (kit.isSettingUp()) {
            WheeledVehicleEntity vehicle = kit.getTargetVehicle();
            int idx = kit.getTargetWheelIndex();
            if (vehicle != null && idx >= 0 && idx < vehicle.wheelCount()) {
                target = kit.position().lerp(TireRepairKitRenderer.getWheelValveWorldPos(vehicle, idx, 1.0f), 0.45);
            }
        }
        if ((dx = target.x - player.getX()) * dx + (dz = target.z - player.getZ()) * dz > 0.04) {
            float targetYaw = (float)(Mth.atan2((double)dz, (double)dx) * 57.29577951308232) - 90.0f;
            float delta = Mth.wrapDegrees((float)(targetYaw - player.yBodyRot));
            player.yBodyRot += Mth.clamp((float)(delta * 0.35f), (float)-14.0f, (float)14.0f);
        }
    }

    public static double getFirstPersonCameraDipBlocks(@Nullable Player player, float partialTick) {
        TireRepairKitEntity kit = TireRepairClientAnimator.findActiveKit(player);
        if (kit == null) {
            return 0.0;
        }
        if (kit.isSettingUp()) {
            float u = kit.getSetupProgress(partialTick);
            return 0.35 * (double)TireRepairClientAnimator.setupCrouchEnvelope(u);
        }
        if (kit.isPickingUp()) {
            float u = kit.getPickupProgress(partialTick);
            return 0.3 * (double)TireRepairClientAnimator.pickupCrouchEnvelope(u);
        }
        return 0.0;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float sideSign;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float pt = (float)event.getPartialTick();
        TireRepairKitEntity kit = TireRepairClientAnimator.findActiveKit((Player)player);
        if (kit == null) {
            return;
        }
        float basePitch = event.getPitch();
        float f = sideSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        if (kit.isSettingUp()) {
            float u = kit.getSetupProgress(pt);
            float crouch = TireRepairClientAnimator.setupCrouchEnvelope(u);
            float lidPulse = TireRepairClientAnimator.bellPulse(0.33f, 0.11f, u);
            float plugNudge = TireRepairClientAnimator.bellPulse(0.84f, 0.08f, u);
            float desiredPitch = TireRepairClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.35 * (double)crouch, pt, u);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.6f * crouch;
            event.setPitch(basePitch + assistDown + 0.85f * lidPulse + 1.45f * plugNudge);
            event.setRoll(event.getRoll() + sideSign * (0.75f * lidPulse - 0.9f * plugNudge));
        } else if (kit.isPickingUp()) {
            float u = kit.getPickupProgress(pt);
            float crouch = TireRepairClientAnimator.pickupCrouchEnvelope(u);
            float lidShutNudge = TireRepairClientAnimator.bellPulse(0.3f, 0.13f, u);
            float desiredPitch = TireRepairClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.3 * (double)crouch, pt, 0.0f);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.5f * crouch;
            event.setPitch(basePitch + assistDown + 0.95f * lidShutNudge);
            event.setRoll(event.getRoll() + sideSign * 0.65f * lidShutNudge);
        }
    }

    private static float computeDesiredFramingPitchDeg(Player player, TireRepairKitEntity kit, double crouchDip, float partialTick, float setupU) {
        Vec3 eye = player.getEyePosition(partialTick).subtract(0.0, crouchDip, 0.0);
        Vec3 focus = kit.getPosition(partialTick).add(0.0, 0.14, 0.0);
        if (kit.isSettingUp()) {
            WheeledVehicleEntity vehicle = kit.getTargetVehicle();
            int idx = kit.getTargetWheelIndex();
            if (vehicle != null && idx >= 0 && idx < vehicle.wheelCount()) {
                float plugFocusW = TireRepairClientAnimator.smootherStep(0.6f, 0.82f, setupU) * (1.0f - TireRepairClientAnimator.smootherStep(0.88f, 1.0f, setupU));
                focus = focus.lerp(TireRepairKitRenderer.getWheelValveWorldPos(vehicle, idx, partialTick), 0.55 * (double)plugFocusW);
            }
        }
        Vec3 delta = focus.subtract(eye);
        double horiz = Math.hypot(delta.x, delta.z);
        float targetPitch = (float)Math.toDegrees(Math.atan2(-delta.y, Math.max(0.25, horiz)));
        return Mth.clamp((float)(targetPitch - 13.0f), (float)10.0f, (float)30.0f);
    }

    public static boolean applyPlayerModelPose(Player player, PlayerModel<Player> model, float partialTicks) {
        PoseSample pose;
        AbstractClientPlayer acp;
        TireRepairKitEntity kit = TireRepairClientAnimator.findActiveKit(player);
        if (kit == null) {
            if (NEEDS_BEND_CLEANUP.remove(player.getId())) {
                TireRepairClientAnimator.resetBends(model);
            }
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        float effectivePt = mc != null ? Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f) : Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        boolean isSlim = player instanceof AbstractClientPlayer && "slim".equals((acp = (AbstractClientPlayer)player).getModelName());
        boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        NEEDS_BEND_CLEANUP.add(player.getId());
        if (kit.isSettingUp()) {
            float u = kit.getSetupProgress(effectivePt);
            float lateralAim = TireRepairClientAnimator.computeWheelLateralAim(player, kit);
            pose = TireRepairClientAnimator.computeSetupPose(u, rightMain, isSlim, lateralAim);
        } else {
            if (!kit.isPickingUp()) {
                return false;
            }
            float u = kit.getPickupProgress(effectivePt);
            pose = TireRepairClientAnimator.computePickupPose(u, rightMain, isSlim);
        }
        TireRepairClientAnimator.applySampleToModel(model, pose);
        return true;
    }

    public static PoseSample computeSetupPose(float rawU, boolean rightMain, boolean isSlim, float lateralAim) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float armPivotX = isSlim ? 4.5f : 5.0f;
        float crouch = TireRepairClientAnimator.setupCrouchEnvelope(u);
        float placeW = TireRepairClientAnimator.smootherStep(0.0f, 0.15f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.22f, 0.34f, u));
        float openW = TireRepairClientAnimator.smootherStep(0.2f, 0.31f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.42f, 0.54f, u));
        float grabW = TireRepairClientAnimator.smootherStep(0.42f, 0.53f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.64f, 0.75f, u));
        float plugW = TireRepairClientAnimator.smootherStep(0.63f, 0.75f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.82f, 1.0f, u));
        float lidFlipPulse = TireRepairClientAnimator.bellPulse(0.33f, 0.1f, u);
        float trayDipPulse = TireRepairClientAnimator.bellPulse(0.55f, 0.1f, u);
        float plugPushPulse = TireRepairClientAnimator.bellPulse(0.83f, 0.08f, u);
        float trailThigh = -0.9f * crouch;
        float trailKnee = 1.62f * crouch;
        float leadThigh = -0.82f * crouch;
        float leadKnee = 1.52f * crouch;
        float rightLegXRot = rightMain ? trailThigh : leadThigh;
        float rightKneeBend = rightMain ? trailKnee : leadKnee;
        float leftLegXRot = rightMain ? leadThigh : trailThigh;
        float leftKneeBend = rightMain ? leadKnee : trailKnee;
        float rightLegY = 24.0f - (6.0f * (float)Math.cos(rightLegXRot) + 6.0f * (float)Math.cos(rightLegXRot + rightKneeBend));
        float leftLegY = 24.0f - (6.0f * (float)Math.cos(leftLegXRot) + 6.0f * (float)Math.cos(leftLegXRot + leftKneeBend));
        float avgBootZ = 0.5f * (6.0f * (float)Math.sin(rightLegXRot) + 6.0f * (float)Math.sin(rightLegXRot + rightKneeBend) + (6.0f * (float)Math.sin(leftLegXRot) + 6.0f * (float)Math.sin(leftLegXRot + leftKneeBend)));
        float hipY = 0.5f * (rightLegY + leftLegY);
        float hipZ = -avgBootZ + 0.5f * crouch;
        float bodyXRot = 0.44f * crouch + 0.08f * placeW + 0.06f * grabW + 0.04f * plugPushPulse;
        float sideSign = rightMain ? 1.0f : -1.0f;
        float bodyYRot = sideSign * (0.04f * openW - 0.06f * grabW + 0.14f * plugW * -lateralAim);
        float bodyY = hipY - 12.0f * (float)Math.cos(bodyXRot);
        float bodyZ = hipZ - 12.0f * (float)Math.sin(bodyXRot);
        float shoulderY = bodyY + 2.0f * (float)Math.cos(bodyXRot);
        float shoulderZ = bodyZ + 2.0f * (float)Math.sin(bodyXRot);
        float primaryXRot = -0.96f * placeW - 1.08f * openW - 0.18f * lidFlipPulse - 0.88f * grabW - 0.18f * trayDipPulse - 1.18f * plugW - 0.1f * plugPushPulse;
        float primaryYRot = sideSign * (-0.28f * placeW - 0.12f * openW - 0.18f * grabW) + lateralAim * plugW;
        float primaryZRot = sideSign * (0.06f * placeW + 0.08f * openW + 0.06f * grabW + 0.04f * plugW);
        float primaryElbow = -0.34f * placeW - 0.44f * openW - 0.34f * lidFlipPulse - 0.72f * grabW - 0.22f * trayDipPulse - 0.24f * plugW + 0.08f * plugPushPulse;
        float supportXRot = -0.96f * placeW - 0.82f * openW - 0.72f * grabW - 0.48f * plugW;
        float supportYRot = sideSign * (0.28f * placeW + 0.18f * openW + 0.16f * grabW + 0.12f * plugW);
        float supportZRot = sideSign * (-0.06f * placeW - 0.08f * openW - 0.08f * grabW - 0.1f * plugW);
        float supportElbow = -0.34f * placeW - 0.46f * openW - 0.48f * grabW - 0.36f * plugW;
        float rightArmXRot = rightMain ? primaryXRot : supportXRot;
        float rightArmYRot = rightMain ? primaryYRot : supportYRot;
        float rightArmZRot = rightMain ? primaryZRot : supportZRot;
        float rightElbow = rightMain ? primaryElbow : supportElbow;
        float leftArmXRot = rightMain ? supportXRot : primaryXRot;
        float leftArmYRot = rightMain ? supportYRot : primaryYRot;
        float leftArmZRot = rightMain ? supportZRot : primaryZRot;
        float leftElbow = rightMain ? supportElbow : primaryElbow;
        return new PoseSample(bodyY, bodyZ, bodyXRot, bodyYRot, bodyY, bodyZ, 0.38f * crouch + 0.06f * grabW + 0.04f * plugPushPulse, sideSign * (0.05f * openW - 0.06f * grabW + 0.2f * plugW * lateralAim), -armPivotX, shoulderY, shoulderZ, rightArmXRot, rightArmYRot, rightArmZRot, rightElbow, armPivotX, shoulderY, shoulderZ, leftArmXRot, leftArmYRot, leftArmZRot, leftElbow, -1.9f - 0.2f * crouch, rightLegY, hipZ, rightLegXRot, 0.08f * crouch, 0.03f * crouch, rightKneeBend, 1.9f + 0.2f * crouch, leftLegY, hipZ, leftLegXRot, -0.08f * crouch, -0.03f * crouch, leftKneeBend);
    }

    public static PoseSample computePickupPose(float rawU, boolean rightMain, boolean isSlim) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float armPivotX = isSlim ? 4.5f : 5.0f;
        float crouch = TireRepairClientAnimator.pickupCrouchEnvelope(u);
        float reachCloseW = TireRepairClientAnimator.smootherStep(0.0f, 0.22f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.42f, 0.6f, u));
        float liftHoldW = TireRepairClientAnimator.smootherStep(0.4f, 0.62f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.8f, 1.0f, u));
        float lidShutPulse = TireRepairClientAnimator.bellPulse(0.32f, 0.14f, u);
        float rightLegXRot = -0.84f * crouch;
        float rightKneeBend = 1.54f * crouch;
        float leftLegXRot = -0.78f * crouch;
        float leftKneeBend = 1.46f * crouch;
        float rightLegY = 24.0f - (6.0f * (float)Math.cos(rightLegXRot) + 6.0f * (float)Math.cos(rightLegXRot + rightKneeBend));
        float leftLegY = 24.0f - (6.0f * (float)Math.cos(leftLegXRot) + 6.0f * (float)Math.cos(leftLegXRot + leftKneeBend));
        float avgBootZ = 0.5f * (6.0f * (float)Math.sin(rightLegXRot) + 6.0f * (float)Math.sin(rightLegXRot + rightKneeBend) + (6.0f * (float)Math.sin(leftLegXRot) + 6.0f * (float)Math.sin(leftLegXRot + leftKneeBend)));
        float hipY = 0.5f * (rightLegY + leftLegY);
        float hipZ = -avgBootZ + 0.48f * crouch;
        float bodyXRot = 0.42f * crouch + 0.06f * lidShutPulse;
        float bodyY = hipY - 12.0f * (float)Math.cos(bodyXRot);
        float bodyZ = hipZ - 12.0f * (float)Math.sin(bodyXRot);
        float shoulderY = bodyY + 2.0f * (float)Math.cos(bodyXRot);
        float shoulderZ = bodyZ + 2.0f * (float)Math.sin(bodyXRot);
        float sideSign = rightMain ? 1.0f : -1.0f;
        float primaryXRot = -1.05f * reachCloseW - 0.15f * lidShutPulse - 0.62f * liftHoldW;
        float primaryYRot = sideSign * (-0.18f * reachCloseW - 0.28f * liftHoldW);
        float primaryZRot = sideSign * (0.05f * (reachCloseW + liftHoldW));
        float primaryElbow = -0.42f * reachCloseW - 0.2f * lidShutPulse - 0.68f * liftHoldW;
        float supportXRot = -0.88f * reachCloseW - 0.62f * liftHoldW;
        float supportYRot = sideSign * (0.2f * reachCloseW + 0.28f * liftHoldW);
        float supportZRot = sideSign * (-0.05f * (reachCloseW + liftHoldW));
        float supportElbow = -0.38f * reachCloseW - 0.68f * liftHoldW;
        return new PoseSample(bodyY, bodyZ, bodyXRot, 0.0f, bodyY, bodyZ, 0.34f * crouch + 0.05f * lidShutPulse, 0.0f, -armPivotX, shoulderY, shoulderZ, rightMain ? primaryXRot : supportXRot, rightMain ? primaryYRot : supportYRot, rightMain ? primaryZRot : supportZRot, rightMain ? primaryElbow : supportElbow, armPivotX, shoulderY, shoulderZ, rightMain ? supportXRot : primaryXRot, rightMain ? supportYRot : primaryYRot, rightMain ? supportZRot : primaryZRot, rightMain ? supportElbow : primaryElbow, -1.9f - 0.18f * crouch, rightLegY, hipZ, rightLegXRot, 0.07f * crouch, 0.025f * crouch, rightKneeBend, 1.9f + 0.18f * crouch, leftLegY, hipZ, leftLegXRot, -0.07f * crouch, -0.025f * crouch, leftKneeBend);
    }

    private static void applySampleToModel(PlayerModel<Player> model, PoseSample p) {
        model.crouching = false;
        model.body.x = 0.0f;
        model.body.y = p.bodyY();
        model.body.z = p.bodyZ();
        model.body.xRot = p.bodyXRot();
        model.body.yRot = p.bodyYRot();
        model.body.zRot = 0.0f;
        model.head.x = 0.0f;
        model.head.y = p.headY();
        model.head.z = p.headZ();
        model.head.xRot = Mth.clamp((float)(model.head.xRot * 0.25f + p.headPitchAdd()), (float)-0.8f, (float)1.05f);
        model.head.yRot = Mth.clamp((float)(model.head.yRot * 0.3f + p.headYawAdd()), (float)-0.75f, (float)0.75f);
        model.head.zRot = 0.0f;
        model.rightArm.x = p.rightArmX();
        model.rightArm.y = p.rightArmY();
        model.rightArm.z = p.rightArmZ();
        model.rightArm.setRotation(p.rightArmXRot(), p.rightArmYRot(), p.rightArmZRot());
        model.leftArm.x = p.leftArmX();
        model.leftArm.y = p.leftArmY();
        model.leftArm.z = p.leftArmZ();
        model.leftArm.setRotation(p.leftArmXRot(), p.leftArmYRot(), p.leftArmZRot());
        model.rightLeg.x = p.rightLegX();
        model.rightLeg.y = p.rightLegY();
        model.rightLeg.z = p.rightLegZ();
        model.rightLeg.setRotation(p.rightLegXRot(), p.rightLegYRot(), p.rightLegZRot());
        model.leftLeg.x = p.leftLegX();
        model.leftLeg.y = p.leftLegY();
        model.leftLeg.z = p.leftLegZ();
        model.leftLeg.setRotation(p.leftLegXRot(), p.leftLegYRot(), p.leftLegZRot());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.jacket, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)p.rightElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightSleeve, (float)0.0f, (float)p.rightElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)p.leftElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftSleeve, (float)0.0f, (float)p.leftElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)p.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightPants, (float)0.0f, (float)p.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)p.leftKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftPants, (float)0.0f, (float)p.leftKneeBend());
    }

    private static void resetBends(PlayerModel<Player> model) {
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.jacket, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightSleeve, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftSleeve, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightPants, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftPants, (float)0.0f, (float)0.0f);
    }

    private static float computeWheelLateralAim(Player player, TireRepairKitEntity kit) {
        WheeledVehicleEntity vehicle = kit.getTargetVehicle();
        int idx = kit.getTargetWheelIndex();
        if (vehicle == null || idx < 0 || idx >= vehicle.wheelCount()) {
            return -0.1f;
        }
        Vec3 toWheel = TireRepairKitRenderer.getWheelValveWorldPos(vehicle, idx, 1.0f).subtract(player.position());
        double horizLen = Math.hypot(toWheel.x, toWheel.z);
        if (horizLen < 1.0E-4) {
            return -0.1f;
        }
        float bodyRad = player.yBodyRot * ((float)Math.PI / 180);
        Vec3 rightVec = new Vec3(-Math.cos(bodyRad), 0.0, -Math.sin(bodyRad));
        double sideDot = (toWheel.x * rightVec.x + toWheel.z * rightVec.z) / horizLen;
        return Mth.clamp((float)((float)(-sideDot * 0.45)), (float)-0.45f, (float)0.35f);
    }

    public static float computeFirstPersonWheelLateral(Player player, TireRepairKitEntity kit) {
        WheeledVehicleEntity vehicle = kit.getTargetVehicle();
        int idx = kit.getTargetWheelIndex();
        if (vehicle == null || idx < 0 || idx >= vehicle.wheelCount()) {
            return 0.0f;
        }
        Vec3 toWheel = TireRepairKitRenderer.getWheelValveWorldPos(vehicle, idx, 1.0f).subtract(player.position());
        double horizLen = Math.hypot(toWheel.x, toWheel.z);
        if (horizLen < 1.0E-4) {
            return 0.0f;
        }
        float yawRad = player.getYRot() * ((float)Math.PI / 180);
        Vec3 rightVec = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        double sideDot = (toWheel.x * rightVec.x + toWheel.z * rightVec.z) / horizLen;
        return Mth.clamp((float)((float)(sideDot * 0.25)), (float)-0.25f, (float)0.25f);
    }

    public static FirstPersonPoseSample computeFirstPersonSetupPose(float rawU, boolean rightMain, float wheelLateral) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        float enterMain = TireRepairClientAnimator.smootherStep(0.0f, 0.16f, u);
        float exitMain = TireRepairClientAnimator.smootherStep(0.8f, 1.0f, u);
        float mainActive = enterMain * (1.0f - exitMain);
        float toOpen = TireRepairClientAnimator.smootherStep(0.18f, 0.3f, u);
        float toGrab = TireRepairClientAnimator.smootherStep(0.4f, 0.54f, u);
        float toPlug = TireRepairClientAnimator.smootherStep(0.66f, 0.78f, u);
        float placeLower = TireRepairClientAnimator.smootherStep(0.04f, 0.22f, u);
        float lidFlipPulse = TireRepairClientAnimator.bellPulse(0.33f, 0.1f, u);
        float trayDipPulse = TireRepairClientAnimator.bellPulse(0.52f, 0.09f, u);
        float liftPlug = TireRepairClientAnimator.smootherStep(0.54f, 0.7f, u);
        float pushReach = TireRepairClientAnimator.smootherStep(0.7f, 0.84f, u);
        float plugPushPulse = TireRepairClientAnimator.bellPulse(0.84f, 0.08f, u);
        float x1 = side * 0.22f;
        float y1 = -0.32f - 0.1f * placeLower;
        float z1 = -0.6f - 0.14f * placeLower;
        float p1 = -44.0f - 12.0f * placeLower;
        float yaw1 = -side * 12.0f;
        float roll1 = side * 26.0f;
        float x2 = side * (0.16f + 0.03f * lidFlipPulse);
        float y2 = -0.36f + 0.06f * lidFlipPulse;
        float z2 = -0.74f;
        float p2 = -52.0f + 6.0f * lidFlipPulse;
        float yaw2 = -side * 16.0f;
        float roll2 = side * (22.0f + 14.0f * lidFlipPulse);
        float x3 = side * Mth.lerp((float)liftPlug, (float)0.13f, (float)0.14f);
        float y3 = Mth.lerp((float)liftPlug, (float)(-0.4f - 0.04f * trayDipPulse), (float)-0.24f);
        float z3 = Mth.lerp((float)liftPlug, (float)-0.76f, (float)-0.62f);
        float p3 = Mth.lerp((float)liftPlug, (float)-56.0f, (float)-40.0f);
        float yaw3 = -side * Mth.lerp((float)liftPlug, (float)14.0f, (float)18.0f);
        float roll3 = side * Mth.lerp((float)liftPlug, (float)24.0f, (float)30.0f);
        float x4 = side * 0.12f + wheelLateral * pushReach;
        float y4 = -0.25f - 0.06f * pushReach - 0.03f * plugPushPulse;
        float z4 = -0.64f - 0.14f * pushReach - 0.06f * plugPushPulse;
        float p4 = -42.0f - 14.0f * pushReach - 4.0f * plugPushPulse;
        float yaw4 = -side * 12.0f + wheelLateral * 40.0f * pushReach;
        float roll4 = side * (28.0f - 4.0f * pushReach);
        float workX = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)x1, (float)x2), (float)x3), (float)x4);
        float workY = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)y1, (float)y2), (float)y3), (float)y4);
        float workZ = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)z1, (float)z2), (float)z3), (float)z4);
        float workP = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)p1, (float)p2), (float)p3), (float)p4);
        float workYaw = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)yaw1, (float)yaw2), (float)yaw3), (float)yaw4);
        float workRoll = Mth.lerp((float)toPlug, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)roll1, (float)roll2), (float)roll3), (float)roll4);
        float restX = side * 0.38f;
        float restY = -0.68f;
        float restZ = -0.54f;
        float restP = -48.0f;
        float restYaw = -side * 10.0f;
        float restRoll = side * 32.0f;
        FirstPersonArmPose mainArm = new FirstPersonArmPose(mainActive > 0.005f, Mth.lerp((float)mainActive, (float)restX, (float)workX), Mth.lerp((float)mainActive, (float)restY, (float)workY), Mth.lerp((float)mainActive, (float)restZ, (float)workZ), Mth.lerp((float)mainActive, (float)restP, (float)workP), Mth.lerp((float)mainActive, (float)restYaw, (float)workYaw), Mth.lerp((float)mainActive, (float)restRoll, (float)workRoll));
        float suppActive = TireRepairClientAnimator.smootherStep(0.0f, 0.16f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.32f, 0.52f, u));
        float steadyShift = TireRepairClientAnimator.smootherStep(0.2f, 0.34f, u);
        float sx = oppSide * (0.22f + 0.03f * steadyShift);
        float sy = -0.34f - 0.1f * placeLower - 0.02f * steadyShift;
        float sz = -0.6f - 0.14f * placeLower + 0.04f * steadyShift;
        float sp = -44.0f - 12.0f * placeLower;
        float syaw = -oppSide * 12.0f;
        float sroll = oppSide * 26.0f;
        FirstPersonArmPose supportArm = new FirstPersonArmPose(suppActive > 0.005f, Mth.lerp((float)suppActive, (float)(oppSide * 0.38f), (float)sx), Mth.lerp((float)suppActive, (float)restY, (float)sy), Mth.lerp((float)suppActive, (float)restZ, (float)sz), Mth.lerp((float)suppActive, (float)restP, (float)sp), Mth.lerp((float)suppActive, (float)(-oppSide * 10.0f), (float)syaw), Mth.lerp((float)suppActive, (float)(oppSide * 32.0f), (float)sroll));
        return new FirstPersonPoseSample(mainArm, supportArm);
    }

    public static FirstPersonPoseSample computeFirstPersonPickupPose(float rawU, boolean rightMain) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        float mainActive = TireRepairClientAnimator.smootherStep(0.0f, 0.16f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.8f, 1.0f, u));
        float toLift = TireRepairClientAnimator.smootherStep(0.42f, 0.58f, u);
        float liftUp = TireRepairClientAnimator.smootherStep(0.5f, 0.86f, u);
        float lidShutPulse = TireRepairClientAnimator.bellPulse(0.3f, 0.13f, u);
        float x1 = side * 0.15f;
        float y1 = -0.36f - 0.04f * lidShutPulse;
        float z1 = -0.74f;
        float p1 = -52.0f - 6.0f * lidShutPulse;
        float yaw1 = -side * 15.0f;
        float roll1 = side * (24.0f - 6.0f * lidShutPulse);
        float x2 = side * 0.22f;
        float y2 = -0.42f + 0.14f * liftUp;
        float z2 = -0.74f + 0.14f * liftUp;
        float p2 = -54.0f + 12.0f * liftUp;
        float yaw2 = -side * 12.0f;
        float roll2 = side * 26.0f;
        float restX = side * 0.38f;
        float restY = -0.68f;
        float restZ = -0.54f;
        float restP = -48.0f;
        FirstPersonArmPose mainArm = new FirstPersonArmPose(mainActive > 0.005f, Mth.lerp((float)mainActive, (float)restX, (float)Mth.lerp((float)toLift, (float)x1, (float)x2)), Mth.lerp((float)mainActive, (float)restY, (float)Mth.lerp((float)toLift, (float)y1, (float)y2)), Mth.lerp((float)mainActive, (float)restZ, (float)Mth.lerp((float)toLift, (float)z1, (float)z2)), Mth.lerp((float)mainActive, (float)restP, (float)Mth.lerp((float)toLift, (float)p1, (float)p2)), Mth.lerp((float)mainActive, (float)(-side * 10.0f), (float)Mth.lerp((float)toLift, (float)yaw1, (float)yaw2)), Mth.lerp((float)mainActive, (float)(side * 32.0f), (float)Mth.lerp((float)toLift, (float)roll1, (float)roll2)));
        float suppActive = TireRepairClientAnimator.smootherStep(0.38f, 0.54f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.78f, 0.98f, u));
        float sx = oppSide * 0.22f;
        float sy = -0.42f + 0.14f * liftUp;
        float sz = -0.74f + 0.14f * liftUp;
        float sp = -54.0f + 12.0f * liftUp;
        FirstPersonArmPose supportArm = new FirstPersonArmPose(suppActive > 0.005f, Mth.lerp((float)suppActive, (float)(oppSide * 0.38f), (float)sx), Mth.lerp((float)suppActive, (float)restY, (float)sy), Mth.lerp((float)suppActive, (float)restZ, (float)sz), Mth.lerp((float)suppActive, (float)restP, (float)sp), Mth.lerp((float)suppActive, (float)(-oppSide * 10.0f), (float)(-oppSide * 12.0f)), Mth.lerp((float)suppActive, (float)(oppSide * 32.0f), (float)(oppSide * 26.0f)));
        return new FirstPersonPoseSample(mainArm, supportArm);
    }

    public static float setupCrouchEnvelope(float u) {
        return TireRepairClientAnimator.smootherStep(0.0f, 0.18f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.81f, 1.0f, u));
    }

    public static float pickupCrouchEnvelope(float u) {
        return TireRepairClientAnimator.smootherStep(0.0f, 0.26f, u) * (1.0f - TireRepairClientAnimator.smootherStep(0.72f, 1.0f, u));
    }

    public static float smootherStep(float edge0, float edge1, float x) {
        if (!(Math.abs(edge1 - edge0) < 1.0E-6f)) {
            float t = Mth.clamp((float)((x - edge0) / (edge1 - edge0)), (float)0.0f, (float)1.0f);
            return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
        }
        return x >= edge1 ? 1.0f : 0.0f;
    }

    public static float smooth01(float t) {
        float x = Mth.clamp((float)t, (float)0.0f, (float)1.0f);
        return x * x * (3.0f - 2.0f * x);
    }

    public static float bellPulse(float center, float halfWidth, float x) {
        float d = Math.abs(x - center) / Math.max(1.0E-5f, halfWidth);
        if (d >= 1.0f) {
            return 0.0f;
        }
        float c = 0.5f + 0.5f * Mth.cos((float)(d * (float)Math.PI));
        return c * c;
    }

    public record PoseSample(float bodyY, float bodyZ, float bodyXRot, float bodyYRot, float headY, float headZ, float headPitchAdd, float headYawAdd, float rightArmX, float rightArmY, float rightArmZ, float rightArmXRot, float rightArmYRot, float rightArmZRot, float rightElbowBend, float leftArmX, float leftArmY, float leftArmZ, float leftArmXRot, float leftArmYRot, float leftArmZRot, float leftElbowBend, float rightLegX, float rightLegY, float rightLegZ, float rightLegXRot, float rightLegYRot, float rightLegZRot, float rightKneeBend, float leftLegX, float leftLegY, float leftLegZ, float leftLegXRot, float leftLegYRot, float leftLegZRot, float leftKneeBend) {
    }

    public record FirstPersonArmPose(boolean visible, float wx, float wy, float wz, float pitchDeg, float yawDeg, float rollDeg) {
    }

    public record FirstPersonPoseSample(FirstPersonArmPose mainArm, FirstPersonArmPose supportArm) {
    }
}
