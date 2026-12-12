package ro.solarstudios.flowcity.egk.utility.medical.client;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitBackAnchor;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalScreen;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitConvulsionState;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class MedkitDefibClientAnimator {
    private static final Set<MedkitDefibEntity> CLIENT_KITS = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap()));
    private static final Set<Integer> NEEDS_BEND_CLEANUP = ConcurrentHashMap.newKeySet();

    private MedkitDefibClientAnimator() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void clear() {
        Set<MedkitDefibEntity> set = CLIENT_KITS;
        synchronized (set) {
            CLIENT_KITS.clear();
        }
        NEEDS_BEND_CLEANUP.clear();
        MedkitConvulsionState.clear();
    }

    public static void handleShockEffect(int defibEntityId, int patientEntityId, int shockSeq, boolean hit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(defibEntityId);
        if (entity instanceof MedkitDefibEntity) {
            MedkitDefibEntity defib = (MedkitDefibEntity)entity;
            defib.triggerClientShockPulse(shockSeq, hit);
        }
        if ((entity = mc.level.getEntity(patientEntityId)) instanceof Player) {
            Player patient = (Player)entity;
            MedkitConvulsionState.trigger(patient.getUUID(), hit);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity;
        if (event.getLevel().isClientSide() && (entity = event.getEntity()) instanceof MedkitDefibEntity) {
            MedkitDefibEntity kit = (MedkitDefibEntity)entity;
            CLIENT_KITS.add(kit);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && kit.isSettingUp() && kit.getMedicEntityId() == mc.player.getId() && mc.screen instanceof MedicalScreen) {
                mc.setScreen(null);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        Entity entity;
        if (event.getLevel().isClientSide() && (entity = event.getEntity()) instanceof MedkitDefibEntity) {
            MedkitDefibEntity kit = (MedkitDefibEntity)entity;
            CLIENT_KITS.remove(kit);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            Set<MedkitDefibEntity> set = CLIENT_KITS;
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
        Set<MedkitDefibEntity> set = CLIENT_KITS;
        synchronized (set) {
            for (MedkitDefibEntity kit : CLIENT_KITS) {
                Player medic;
                if (!kit.isAlive() || kit.isIdle() || (medic = kit.getMedicPlayer()) == null || !medic.isAlive() || medic instanceof LocalPlayer) continue;
                MedkitDefibClientAnimator.steerMedicTowardTreatment(medic, kit);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Nullable
    public static MedkitDefibEntity findActiveKit(@Nullable Player player) {
        if (player == null || player.level() == null || !player.level().isClientSide()) {
            return null;
        }
        Set<MedkitDefibEntity> set = CLIENT_KITS;
        synchronized (set) {
            Iterator<MedkitDefibEntity> it = CLIENT_KITS.iterator();
            while (it.hasNext()) {
                MedkitDefibEntity kit = it.next();
                if (!kit.isAlive() || kit.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (kit.level() != player.level() || !kit.isActorInState(player)) continue;
                return kit;
            }
        }
        return null;
    }

    public static boolean shouldHideHeldItem(@Nullable Player player, @Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || MedkitDefibClientAnimator.findActiveKit(player) == null) {
            return false;
        }
        Item item = stack.getItem();
        return item == ModItems.M_MEDKIT1.get() || item == ModItems.M_MEDKIT2.get() || item == ModItems.M_MEDKIT3.get() || item == ModItems.M_MEDKIT4.get();
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof LocalPlayer)) {
            return;
        }
        LocalPlayer player2 = (LocalPlayer)player;
        MedkitDefibEntity kit = MedkitDefibClientAnimator.findActiveKit((Player)player2);
        if (kit == null) {
            return;
        }
        Input input = event.getInput();
        input.forwardImpulse = 0.0f;
        input.leftImpulse = 0.0f;
        input.jumping = false;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        if (!kit.isSettingUp()) {
            input.shiftKeyDown = false;
        }
        player2.setSprinting(false);
        Vec3 dm = player2.getDeltaMovement();
        player2.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
        MedkitDefibClientAnimator.steerMedicTowardTreatment((Player)player2, kit);
    }

    private static void steerMedicTowardTreatment(Player medic, MedkitDefibEntity kit) {
        double dz;
        double dx;
        Vec3 target = kit.position();
        Player patient = kit.getPatientPlayer();
        if (patient != null && (kit.isSettingUp() || kit.isMinigameActive() || kit.isDetaching())) {
            Vec3 torso = MedkitBackAnchor.computeWorldPads(patient, 1.0f, 1.0f, 0.0f, 0.0f).torsoCenter();
            target = kit.position().lerp(torso, 0.62);
        }
        if ((dx = target.x - medic.getX()) * dx + (dz = target.z - medic.getZ()) * dz > 0.03) {
            float targetYaw = (float)(Mth.atan2((double)dz, (double)dx) * 57.29577951308232) - 90.0f;
            float delta = Mth.wrapDegrees((float)(targetYaw - medic.yBodyRot));
            medic.yBodyRot += Mth.clamp((float)(delta * 0.35f), (float)-14.0f, (float)14.0f);
        }
    }

    public static double getFirstPersonCameraDipBlocks(@Nullable Player player, float partialTick) {
        MedkitDefibEntity kit = MedkitDefibClientAnimator.findActiveKit(player);
        if (kit == null) {
            return 0.0;
        }
        if (kit.isSettingUp()) {
            float u = kit.getSetupProgress(partialTick);
            return 0.36 * (double)TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.18f, (float)u);
        }
        if (kit.isMinigameActive()) {
            return 0.36;
        }
        if (kit.isDetaching()) {
            float u = kit.getDetachProgress(partialTick);
            return 0.36 * (double)(1.0f - TireRepairClientAnimator.smootherStep((float)0.15f, (float)0.95f, (float)u));
        }
        if (kit.isPickingUp()) {
            float u = kit.getPickupProgress(partialTick);
            return 0.3 * (double)TireRepairClientAnimator.pickupCrouchEnvelope((float)u);
        }
        return 0.0;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float sideSign;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options == null) {
            return;
        }
        MedkitConvulsionState.ConvulsionSample patientShock = MedkitConvulsionState.sample(player.getUUID());
        if (patientShock.active()) {
            event.setPitch(event.getPitch() + patientShock.tremorWave() * 1.45f);
            event.setRoll(event.getRoll() + patientShock.rollDeg() * 0.85f);
        }
        if (!mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float pt = (float)event.getPartialTick();
        MedkitDefibEntity kit = MedkitDefibClientAnimator.findActiveKit((Player)player);
        if (kit == null) {
            return;
        }
        float basePitch = event.getPitch();
        sideSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        if (kit.isSettingUp()) {
            float u = kit.getSetupProgress(pt);
            float crouch = TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.18f, (float)u);
            float lidPulse = TireRepairClientAnimator.bellPulse((float)0.28f, (float)0.1f, (float)u);
            float padPress = TireRepairClientAnimator.bellPulse((float)0.86f, (float)0.09f, (float)u);
            float desiredPitch = MedkitDefibClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.36 * (double)crouch, pt, u);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.65f * crouch;
            event.setPitch(basePitch + assistDown + 0.8f * lidPulse + 1.35f * padPress);
            event.setRoll(event.getRoll() + sideSign * (0.65f * lidPulse - 0.7f * padPress));
        } else if (kit.isMinigameActive()) {
            float shockU = kit.getClientShockProgress(pt);
            float shockPulse = shockU >= 0.0f ? (float)Math.sin((double)shockU * Math.PI) * (1.0f - shockU) : 0.0f;
            float desiredPitch = MedkitDefibClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.36, pt, 1.0f);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.65f;
            event.setPitch(basePitch + assistDown + 0.85f * shockPulse);
            event.setRoll(event.getRoll() + sideSign * 0.55f * shockPulse);
        } else if (kit.isDetaching()) {
            float u = kit.getDetachProgress(pt);
            float crouch = 1.0f - TireRepairClientAnimator.smootherStep((float)0.15f, (float)0.95f, (float)u);
            float desiredPitch = MedkitDefibClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.36 * (double)crouch, pt, 1.0f - u);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.55f * crouch;
            event.setPitch(basePitch + assistDown);
        } else if (kit.isPickingUp()) {
            float u = kit.getPickupProgress(pt);
            float crouch = TireRepairClientAnimator.pickupCrouchEnvelope((float)u);
            float lidShut = TireRepairClientAnimator.bellPulse((float)0.3f, (float)0.13f, (float)u);
            float desiredPitch = MedkitDefibClientAnimator.computeDesiredFramingPitchDeg((Player)player, kit, 0.3 * (double)crouch, pt, 0.0f);
            float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.5f * crouch;
            event.setPitch(basePitch + assistDown + 0.85f * lidShut);
        }
    }

    private static float computeDesiredFramingPitchDeg(Player medic, MedkitDefibEntity kit, double crouchDip, float partialTick, float focusToPatientW) {
        Vec3 eye = medic.getEyePosition(partialTick).subtract(0.0, crouchDip, 0.0);
        Vec3 focus = kit.getPosition(partialTick).add(0.0, 0.14, 0.0);
        Player patient = kit.getPatientPlayer();
        if (patient != null) {
            Vec3 torso = MedkitBackAnchor.computeWorldPads(patient, partialTick, 1.0f, 0.0f, 0.0f).torsoCenter();
            float w = Mth.clamp((float)(0.45f + 0.25f * focusToPatientW), (float)0.0f, (float)0.7f);
            focus = focus.lerp(torso, (double)w);
        }
        Vec3 delta = focus.subtract(eye);
        double horiz = Math.hypot(delta.x, delta.z);
        float targetPitch = (float)Math.toDegrees(Math.atan2(-delta.y, Math.max(0.25, horiz)));
        return Mth.clamp((float)(targetPitch - 11.0f), (float)12.0f, (float)34.0f);
    }

    public static boolean applyPlayerModelPose(Player player, PlayerModel<Player> model, float partialTicks) {
        TireRepairClientAnimator.PoseSample pose;
        AbstractClientPlayer acp;
        MedkitDefibEntity kit = MedkitDefibClientAnimator.findActiveKit(player);
        if (kit == null) {
            if (NEEDS_BEND_CLEANUP.remove(player.getId())) {
                MedkitDefibClientAnimator.resetBends(model);
            }
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        float effectivePt = mc != null ? Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f) : Mth.clamp((float)partialTicks, (float)0.0f, (float)1.0f);
        boolean isSlim = player instanceof AbstractClientPlayer && "slim".equals((acp = (AbstractClientPlayer)player).getModelName());
        boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        NEEDS_BEND_CLEANUP.add(player.getId());
        if (kit.isSettingUp()) {
            pose = MedkitDefibClientAnimator.computeSetupPose(kit.getSetupProgress(effectivePt), rightMain, isSlim);
        } else if (kit.isMinigameActive()) {
            float shockU = kit.getClientShockProgress(effectivePt);
            float shockPulse = shockU >= 0.0f ? (float)Math.sin((double)shockU * Math.PI) * (1.0f - shockU) : 0.0f;
            pose = MedkitDefibClientAnimator.computeMinigameHoldPose(rightMain, isSlim, shockPulse);
        } else if (kit.isDetaching()) {
            pose = MedkitDefibClientAnimator.computeDetachPose(kit.getDetachProgress(effectivePt), rightMain, isSlim);
        } else if (kit.isPickingUp()) {
            pose = TireRepairClientAnimator.computePickupPose((float)kit.getPickupProgress(effectivePt), (boolean)rightMain, (boolean)isSlim);
        } else {
            return false;
        }
        MedkitDefibClientAnimator.applySampleToModel(model, pose);
        return true;
    }

    public static TireRepairClientAnimator.PoseSample computeSetupPose(float rawU, boolean rightMain, boolean isSlim) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float crouch = TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.18f, (float)u);
        float placeW = TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.15f, (float)u) * (1.0f - TireRepairClientAnimator.smootherStep((float)0.2f, (float)0.3f, (float)u));
        float openW = TireRepairClientAnimator.smootherStep((float)0.18f, (float)0.28f, (float)u) * (1.0f - TireRepairClientAnimator.smootherStep((float)0.36f, (float)0.48f, (float)u));
        float grabW = TireRepairClientAnimator.smootherStep((float)0.36f, (float)0.46f, (float)u) * (1.0f - TireRepairClientAnimator.smootherStep((float)0.56f, (float)0.68f, (float)u));
        float attachW = TireRepairClientAnimator.smootherStep((float)0.56f, (float)0.68f, (float)u) * (1.0f - TireRepairClientAnimator.smootherStep((float)0.88f, (float)1.0f, (float)u));
        float settleHoldW = TireRepairClientAnimator.smootherStep((float)0.84f, (float)1.0f, (float)u);
        float lidFlipPulse = TireRepairClientAnimator.bellPulse((float)0.28f, (float)0.1f, (float)u);
        float trayDipPulse = TireRepairClientAnimator.bellPulse((float)0.47f, (float)0.1f, (float)u);
        float padPressPulse = TireRepairClientAnimator.bellPulse((float)0.86f, (float)0.09f, (float)u);
        float bodyLeanAdd = 0.07f * placeW + 0.06f * grabW + 0.08f * attachW + 0.04f * padPressPulse;
        float mainX = -0.94f * placeW - 1.06f * openW - 0.16f * lidFlipPulse - 0.88f * grabW - 0.16f * trayDipPulse - 1.12f * attachW - 0.1f * padPressPulse - 0.56f * settleHoldW;
        float suppX = -0.94f * placeW - 0.78f * openW - 0.86f * grabW - 0.14f * trayDipPulse - 1.08f * attachW - 0.1f * padPressPulse - 0.52f * settleHoldW;
        float mainY = -0.22f * placeW - 0.1f * openW - 0.12f * grabW - 0.14f * attachW - 0.16f * settleHoldW;
        float suppY = 0.22f * placeW + 0.16f * openW + 0.12f * grabW + 0.14f * attachW + 0.16f * settleHoldW;
        float mainElbow = -0.34f * placeW - 0.46f * openW - 0.3f * lidFlipPulse - 0.7f * grabW - 0.28f * attachW + 0.08f * padPressPulse - 0.78f * settleHoldW;
        float suppElbow = -0.34f * placeW - 0.42f * openW - 0.68f * grabW - 0.3f * attachW + 0.08f * padPressPulse - 0.78f * settleHoldW;
        return MedkitDefibClientAnimator.buildKneelingPose(crouch, bodyLeanAdd, 0.38f * crouch + 0.06f * attachW, rightMain, isSlim, mainX, mainY, mainElbow, suppX, suppY, suppElbow);
    }

    public static TireRepairClientAnimator.PoseSample computeMinigameHoldPose(boolean rightMain, boolean isSlim, float shockPulse) {
        return MedkitDefibClientAnimator.buildKneelingPose(1.0f, 0.04f * shockPulse, 0.38f + 0.04f * shockPulse, rightMain, isSlim, -0.56f - 0.18f * shockPulse, -0.16f, -0.78f + 0.14f * shockPulse, -0.52f - 0.1f * shockPulse, 0.16f, -0.78f + 0.08f * shockPulse);
    }

    public static TireRepairClientAnimator.PoseSample computeDetachPose(float rawU, boolean rightMain, boolean isSlim) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float crouch = 1.0f - TireRepairClientAnimator.smootherStep((float)0.15f, (float)0.95f, (float)u);
        float holdFade = 1.0f - TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.75f, (float)u);
        return MedkitDefibClientAnimator.buildKneelingPose(crouch, 0.0f, 0.38f * crouch, rightMain, isSlim, -0.56f * holdFade, -0.16f * holdFade, -0.78f * holdFade, -0.52f * holdFade, 0.16f * holdFade, -0.78f * holdFade);
    }

    private static TireRepairClientAnimator.PoseSample buildKneelingPose(float crouch, float bodyLeanAdd, float headPitchAdd, boolean rightMain, boolean isSlim, float mainXRot, float mainYRot, float mainElbow, float suppXRot, float suppYRot, float suppElbow) {
        float armPivotX = isSlim ? 4.5f : 5.0f;
        float sideSign = rightMain ? 1.0f : -1.0f;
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
        float bodyXRot = 0.44f * crouch + bodyLeanAdd;
        float bodyY = hipY - 12.0f * (float)Math.cos(bodyXRot);
        float bodyZ = hipZ - 12.0f * (float)Math.sin(bodyXRot);
        float shoulderY = bodyY + 2.0f * (float)Math.cos(bodyXRot);
        float shoulderZ = bodyZ + 2.0f * (float)Math.sin(bodyXRot);
        return new TireRepairClientAnimator.PoseSample(bodyY, bodyZ, bodyXRot, 0.0f, bodyY, bodyZ, headPitchAdd, 0.0f, -armPivotX, shoulderY, shoulderZ, rightMain ? mainXRot : suppXRot, rightMain ? sideSign * mainYRot : sideSign * suppYRot, rightMain ? 0.05f * crouch : -0.05f * crouch, rightMain ? mainElbow : suppElbow, armPivotX, shoulderY, shoulderZ, rightMain ? suppXRot : mainXRot, rightMain ? sideSign * suppYRot : sideSign * mainYRot, rightMain ? -0.05f * crouch : 0.05f * crouch, rightMain ? suppElbow : mainElbow, -1.9f - 0.2f * crouch, rightLegY, hipZ, rightLegXRot, 0.08f * crouch, 0.03f * crouch, rightKneeBend, 1.9f + 0.2f * crouch, leftLegY, hipZ, leftLegXRot, -0.08f * crouch, -0.03f * crouch, leftKneeBend);
    }

    public static TireRepairClientAnimator.FirstPersonPoseSample computeFirstPersonSetupPose(float rawU, boolean rightMain) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        float enterMain = TireRepairClientAnimator.smootherStep((float)0.0f, (float)0.14f, (float)u);
        float toOpen = TireRepairClientAnimator.smootherStep((float)0.18f, (float)0.28f, (float)u);
        float toGrab = TireRepairClientAnimator.smootherStep((float)0.36f, (float)0.48f, (float)u);
        float toAttach = TireRepairClientAnimator.smootherStep((float)0.58f, (float)0.72f, (float)u);
        float toHold = TireRepairClientAnimator.smootherStep((float)0.86f, (float)1.0f, (float)u);
        float placeLower = TireRepairClientAnimator.smootherStep((float)0.04f, (float)0.2f, (float)u);
        float lidFlipPulse = TireRepairClientAnimator.bellPulse((float)0.28f, (float)0.09f, (float)u);
        float trayDipPulse = TireRepairClientAnimator.bellPulse((float)0.48f, (float)0.09f, (float)u);
        float padPressPulse = TireRepairClientAnimator.bellPulse((float)0.84f, (float)0.08f, (float)u);
        float x1 = side * 0.22f;
        float y1 = -0.32f - 0.1f * placeLower;
        float z1 = -0.6f - 0.14f * placeLower;
        float p1 = -44.0f - 12.0f * placeLower;
        float x2 = side * (0.16f + 0.02f * lidFlipPulse);
        float y2 = -0.36f + 0.07f * lidFlipPulse;
        float z2 = -0.74f;
        float p2 = -52.0f + 6.0f * lidFlipPulse;
        float x3 = side * 0.18f;
        float y3 = -0.38f - 0.04f * trayDipPulse + 0.12f * TireRepairClientAnimator.smootherStep((float)0.48f, (float)0.62f, (float)u);
        float z3 = -0.72f + 0.08f * TireRepairClientAnimator.smootherStep((float)0.48f, (float)0.62f, (float)u);
        float p3 = -52.0f + 10.0f * TireRepairClientAnimator.smootherStep((float)0.48f, (float)0.62f, (float)u);
        float reach = TireRepairClientAnimator.smootherStep((float)0.66f, (float)0.84f, (float)u);
        float x4 = side * 0.15f;
        float y4 = -0.26f - 0.07f * reach - 0.03f * padPressPulse;
        float z4 = -0.66f - 0.14f * reach - 0.06f * padPressPulse;
        float p4 = -44.0f - 12.0f * reach - 4.0f * padPressPulse;
        float x5 = side * 0.27f;
        float y5 = -0.49f;
        float z5 = -0.6f;
        float p5 = -54.0f;
        float wx = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)x1, (float)x2), (float)x3), (float)x4), (float)x5);
        float wy = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)y1, (float)y2), (float)y3), (float)y4), (float)y5);
        float wz = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)z1, (float)z2), (float)z3), (float)z4), (float)z5);
        float wp = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)Mth.lerp((float)toOpen, (float)p1, (float)p2), (float)p3), (float)p4), (float)p5);
        float restX = side * 0.38f;
        float restY = -0.68f;
        float restZ = -0.54f;
        float restP = -48.0f;
        TireRepairClientAnimator.FirstPersonArmPose mainArm = new TireRepairClientAnimator.FirstPersonArmPose(enterMain > 0.005f, Mth.lerp((float)enterMain, (float)restX, (float)wx), Mth.lerp((float)enterMain, (float)restY, (float)wy), Mth.lerp((float)enterMain, (float)restZ, (float)wz), Mth.lerp((float)enterMain, (float)restP, (float)wp), -side * 12.0f, side * 28.0f);
        float suppX = oppSide * Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)0.22f, (float)0.18f), (float)0.15f), (float)0.28f);
        float suppY = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)(-0.34f - 0.1f * placeLower), (float)y3), (float)y4), (float)-0.5f);
        float suppZ = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)(-0.6f - 0.14f * placeLower), (float)z3), (float)z4), (float)-0.6f);
        float suppP = Mth.lerp((float)toHold, (float)Mth.lerp((float)toAttach, (float)Mth.lerp((float)toGrab, (float)(-44.0f - 12.0f * placeLower), (float)p3), (float)p4), (float)-54.0f);
        TireRepairClientAnimator.FirstPersonArmPose supportArm = new TireRepairClientAnimator.FirstPersonArmPose(enterMain > 0.005f, Mth.lerp((float)enterMain, (float)(oppSide * 0.38f), (float)suppX), Mth.lerp((float)enterMain, (float)restY, (float)suppY), Mth.lerp((float)enterMain, (float)restZ, (float)suppZ), Mth.lerp((float)enterMain, (float)restP, (float)suppP), -oppSide * 12.0f, oppSide * 28.0f);
        return new TireRepairClientAnimator.FirstPersonPoseSample(mainArm, supportArm);
    }

    public static TireRepairClientAnimator.FirstPersonPoseSample computeFirstPersonMinigamePose(boolean rightMain, float shockPulse) {
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        TireRepairClientAnimator.FirstPersonArmPose mainArm = new TireRepairClientAnimator.FirstPersonArmPose(true, side * 0.27f, -0.49f + 0.05f * shockPulse, -0.6f - 0.06f * shockPulse, -54.0f + 6.0f * shockPulse, -side * 12.0f, side * 28.0f);
        TireRepairClientAnimator.FirstPersonArmPose supportArm = new TireRepairClientAnimator.FirstPersonArmPose(true, oppSide * 0.28f, -0.5f, -0.6f, -54.0f, -oppSide * 12.0f, oppSide * 28.0f);
        return new TireRepairClientAnimator.FirstPersonPoseSample(mainArm, supportArm);
    }

    public static TireRepairClientAnimator.FirstPersonPoseSample computeFirstPersonDetachPose(float rawU, boolean rightMain) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        float exit = TireRepairClientAnimator.smootherStep((float)0.1f, (float)0.9f, (float)u);
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        TireRepairClientAnimator.FirstPersonArmPose mainArm = new TireRepairClientAnimator.FirstPersonArmPose(exit < 0.98f, Mth.lerp((float)exit, (float)(side * 0.27f), (float)(side * 0.38f)), Mth.lerp((float)exit, (float)-0.49f, (float)-0.68f), Mth.lerp((float)exit, (float)-0.6f, (float)-0.54f), Mth.lerp((float)exit, (float)-54.0f, (float)-48.0f), -side * 12.0f, side * 28.0f);
        TireRepairClientAnimator.FirstPersonArmPose supportArm = new TireRepairClientAnimator.FirstPersonArmPose(exit < 0.98f, Mth.lerp((float)exit, (float)(oppSide * 0.28f), (float)(oppSide * 0.38f)), Mth.lerp((float)exit, (float)-0.5f, (float)-0.68f), Mth.lerp((float)exit, (float)-0.6f, (float)-0.54f), Mth.lerp((float)exit, (float)-54.0f, (float)-48.0f), -oppSide * 12.0f, oppSide * 28.0f);
        return new TireRepairClientAnimator.FirstPersonPoseSample(mainArm, supportArm);
    }

    private static void applySampleToModel(PlayerModel<Player> model, TireRepairClientAnimator.PoseSample p) {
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
        CasualLocomotionPlayerAnimator.applyLimbBend(model.body, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.jacket, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightArm, 0.0f, p.rightElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightSleeve, 0.0f, p.rightElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftArm, 0.0f, p.leftElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftSleeve, 0.0f, p.leftElbowBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightLeg, 0.0f, p.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightPants, 0.0f, p.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftLeg, 0.0f, p.leftKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftPants, 0.0f, p.leftKneeBend());
    }

    private static void resetBends(PlayerModel<Player> model) {
        CasualLocomotionPlayerAnimator.applyLimbBend(model.body, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.jacket, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightArm, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightSleeve, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftArm, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftSleeve, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightLeg, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.rightPants, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftLeg, 0.0f, 0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend(model.leftPants, 0.0f, 0.0f);
    }
}
