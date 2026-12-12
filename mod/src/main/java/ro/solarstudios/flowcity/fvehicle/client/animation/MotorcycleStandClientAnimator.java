package ro.solarstudios.flowcity.fvehicle.client.animation;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.model.MotorcyclePaddockStandModel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Kawasaki_z900_Entity;
import ro.solarstudios.flowcity.fvehicle.item.MotorcycleStandSetItem;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_MotorcycleStandAnimPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE, value={Dist.CLIENT})
public final class MotorcycleStandClientAnimator {
    private static final float MAX_SLIDE_BLOCKS = 0.34f;
    private static final Map<Integer, ActiveSequence> ACTIVE_BY_VEHICLE = new ConcurrentHashMap<Integer, ActiveSequence>();
    private static final Map<Integer, ActiveSequence> ACTIVE_BY_ACTOR = new ConcurrentHashMap<Integer, ActiveSequence>();
    private static final Set<Integer> NEEDS_BEND_CLEANUP = ConcurrentHashMap.newKeySet();

    private MotorcycleStandClientAnimator() {
    }

    public static void handleAnimPacket(S2C_MotorcycleStandAnimPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || packet == null) {
            return;
        }
        if (packet.mode() != 0 && packet.durationTicks() > 0) {
            float sub = Mth.clamp((float)mc.getFrameTime(), (float)0.0f, (float)1.0f);
            ActiveSequence seq = new ActiveSequence(packet.actorEntityId(), packet.vehicleEntityId(), packet.mode(), packet.sideSign(), level.getGameTime(), sub, packet.durationTicks());
            ACTIVE_BY_VEHICLE.put(packet.vehicleEntityId(), seq);
            ACTIVE_BY_ACTOR.put(packet.actorEntityId(), seq);
            return;
        }
        MotorcycleStandClientAnimator.removeByVehicle(packet.vehicleEntityId());
        MotorcycleStandClientAnimator.removeByActor(packet.actorEntityId());
    }

    private static void removeByVehicle(int vehicleId) {
        ActiveSequence prev = ACTIVE_BY_VEHICLE.remove(vehicleId);
        if (prev != null) {
            ACTIVE_BY_ACTOR.remove(prev.actorEntityId(), prev);
        }
    }

    private static void removeByActor(int actorId) {
        ActiveSequence prev = ACTIVE_BY_ACTOR.remove(actorId);
        if (prev != null) {
            ACTIVE_BY_VEHICLE.remove(prev.vehicleEntityId(), prev);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            ACTIVE_BY_VEHICLE.clear();
            ACTIVE_BY_ACTOR.clear();
            return;
        }
        long gameTime = level.getGameTime();
        Iterator<Map.Entry<Integer, ActiveSequence>> it = ACTIVE_BY_VEHICLE.entrySet().iterator();
        while (it.hasNext()) {
            ActiveSequence seq = it.next().getValue();
            float elapsed = (float)(gameTime - seq.startGameTime()) - seq.startSubTick();
            if (!(elapsed > (float)seq.durationTicks() + 6.0f) && level.getEntity(seq.vehicleEntityId()) != null) continue;
            it.remove();
            ACTIVE_BY_ACTOR.remove(seq.actorEntityId(), seq);
        }
        return;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ACTIVE_BY_VEHICLE.clear();
            ACTIVE_BY_ACTOR.clear();
            NEEDS_BEND_CLEANUP.clear();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE_BY_VEHICLE.clear();
        ACTIVE_BY_ACTOR.clear();
        NEEDS_BEND_CLEANUP.clear();
    }

    @Nullable
    public static ActiveSequence findActiveForPlayer(@Nullable Player player) {
        if (player == null) {
            return null;
        }
        ActiveSequence seq = ACTIVE_BY_ACTOR.get(player.getId());
        if (seq == null) {
            return null;
        }
        Level level = player.level();
        if (!(level instanceof ClientLevel)) {
            return null;
        }
        ClientLevel level2 = (ClientLevel)level;
        float elapsed = MotorcycleStandClientAnimator.computeElapsedTicks(level2, seq, Minecraft.getInstance().getFrameTime());
        if (!(elapsed < 0.0f) && !(elapsed > (float)seq.durationTicks() + 2.0f)) {
            return seq;
        }
        return null;
    }

    public static float getProgress(ActiveSequence seq, ClientLevel level, float partialTick) {
        float elapsed = MotorcycleStandClientAnimator.computeElapsedTicks(level, seq, partialTick);
        return Mth.clamp((float)(elapsed / Math.max(1.0f, (float)seq.durationTicks())), (float)0.0f, (float)1.0f);
    }

    private static float computeElapsedTicks(ClientLevel level, ActiveSequence seq, float partialTick) {
        return (float)(level.getGameTime() - seq.startGameTime()) + partialTick - seq.startSubTick();
    }

    public static StandVisualState sampleStandVisuals(@Nullable MotorcycleEntity vehicle, float partialTick) {
        Level level;
        if (vehicle == null) {
            return StandVisualState.NONE;
        }
        ActiveSequence seq = ACTIVE_BY_VEHICLE.get(vehicle.getId());
        if (seq != null && (level = vehicle.level()) instanceof ClientLevel) {
            ClientLevel level2 = (ClientLevel)level;
            float u = MotorcycleStandClientAnimator.getProgress(seq, level2, partialTick);
            if (seq.mode() == 1) {
                boolean rearVis = u >= 0.14f;
                float rearSlide = rearVis ? -0.34f * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.14f, 0.25f, u)) : 0.0f;
                float rearLever = 1.0f - MotorcycleStandClientAnimator.smootherStep(0.28f, 0.43f, u);
                float rearLift = MotorcycleStandClientAnimator.smootherStep(0.29f, 0.43f, u);
                boolean frontVis = u >= 0.64f;
                float frontSlide = frontVis ? 0.34f * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.64f, 0.74f, u)) : 0.0f;
                float frontLever = 1.0f - MotorcycleStandClientAnimator.smootherStep(0.76f, 0.91f, u);
                float frontLift = MotorcycleStandClientAnimator.smootherStep(0.77f, 0.91f, u);
                return new StandVisualState(rearVis, rearLever, rearSlide, rearLift, frontVis, frontLever, frontSlide, frontLift);
            }
            if (seq.mode() == 2) {
                boolean frontVis = u <= 0.4f;
                float frontLever = MotorcycleStandClientAnimator.smootherStep(0.14f, 0.28f, u);
                float frontLift = 1.0f - MotorcycleStandClientAnimator.smootherStep(0.14f, 0.27f, u);
                float frontSlide = 0.34f * MotorcycleStandClientAnimator.smootherStep(0.28f, 0.4f, u);
                boolean rearVis = u <= 0.9f;
                float rearLever = MotorcycleStandClientAnimator.smootherStep(0.64f, 0.79f, u);
                float rearLift = 1.0f - MotorcycleStandClientAnimator.smootherStep(0.64f, 0.78f, u);
                float rearSlide = -0.34f * MotorcycleStandClientAnimator.smootherStep(0.79f, 0.9f, u);
                return new StandVisualState(rearVis, rearLever, rearSlide, rearLift, frontVis, frontLever, frontSlide, frontLift);
            }
        }
        return vehicle.isOnPaddockStands() ? StandVisualState.STATIC_ON_STANDS : StandVisualState.NONE;
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Entity entity;
        ClientLevel level;
        Level level2;
        Player player = event.getEntity();
        if (!(player instanceof LocalPlayer)) {
            return;
        }
        LocalPlayer player2 = (LocalPlayer)player;
        ActiveSequence seq = MotorcycleStandClientAnimator.findActiveForPlayer((Player)player2);
        if (seq != null && (level2 = player2.level()) instanceof ClientLevel) {
            level = (ClientLevel)level2;
            entity = level.getEntity(seq.vehicleEntityId());
            if (!(entity instanceof MotorcycleEntity)) {
                return;
            }
        } else {
            return;
        }
        MotorcycleEntity bike = (MotorcycleEntity)entity;
        Input input = event.getInput();
        input.forwardImpulse = 0.0f;
        input.leftImpulse = 0.0f;
        input.jumping = false;
        input.shiftKeyDown = false;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        player2.setSprinting(false);
        float u = MotorcycleStandClientAnimator.getProgress(seq, level, Minecraft.getInstance().getFrameTime());
        Vec3 targetPos = MotorcycleStandClientAnimator.computeActorTargetWorldPos(bike, seq, u);
        Vec3 diff = targetPos.subtract(player2.position());
        double horizDist = Math.hypot(diff.x, diff.z);
        double dmY = player2.getDeltaMovement().y;
        if (horizDist > 0.025) {
            double speed = Math.min(0.16, horizDist * 0.42);
            player2.setDeltaMovement(diff.x / horizDist * speed, Math.min(0.0, dmY), diff.z / horizDist * speed);
        } else {
            player2.setDeltaMovement(0.0, Math.min(0.0, dmY), 0.0);
        }
        Vec3 lookTarget = MotorcycleStandClientAnimator.computeActorFocusWorldPos(bike, seq, u);
        double dx = lookTarget.x - player2.getX();
        double dz = lookTarget.z - player2.getZ();
        if (dx * dx + dz * dz > 0.01) {
            float targetYaw = (float)(Mth.atan2((double)dz, (double)dx) * 57.29577951308232) - 90.0f;
            float deltaBody = Mth.wrapDegrees((float)(targetYaw - player2.yBodyRot));
            player2.yBodyRot += Mth.clamp((float)(deltaBody * 0.35f), (float)-16.0f, (float)16.0f);
            float deltaHead = Mth.wrapDegrees((float)(targetYaw - player2.getYRot()));
            if (Math.abs(deltaHead) > 40.0f) {
                player2.setYRot(player2.getYRot() + Mth.clamp((float)(deltaHead * 0.22f), (float)-10.0f, (float)10.0f));
            }
        }
    }

    private static Vec3 computeActorTargetWorldPos(MotorcycleEntity bike, ActiveSequence seq, float u) {
        float walk = 0.0f;
        double localZ;
        if (seq.mode() == 1) {
            walk = MotorcycleStandClientAnimator.smootherStep(0.44f, 0.64f, u);
            localZ = Mth.lerp((double)walk, (double)-1.05, (double)1.08);
        } else {
            walk = MotorcycleStandClientAnimator.smootherStep(0.42f, 0.64f, u);
            localZ = Mth.lerp((double)walk, (double)1.08, (double)-1.05);
        }
        double localX = (double)seq.sideSign() * 0.68;
        return MotorcycleStandClientAnimator.bikeLocalToWorld(bike, localX, 0.0, localZ);
    }

    private static Vec3 computeActorFocusWorldPos(MotorcycleEntity bike, ActiveSequence seq, float u) {
        double focusZ;
        if (seq.mode() == 1) {
            float walk = MotorcycleStandClientAnimator.smootherStep(0.44f, 0.64f, u);
            focusZ = Mth.lerp((double)walk, (double)-0.82, (double)0.88);
        } else {
            float walk = MotorcycleStandClientAnimator.smootherStep(0.42f, 0.64f, u);
            focusZ = Mth.lerp((double)walk, (double)0.88, (double)-0.82);
        }
        return MotorcycleStandClientAnimator.bikeLocalToWorld(bike, 0.0, 0.25, focusZ);
    }

    private static Vec3 bikeLocalToWorld(MotorcycleEntity bike, double localLeftX, double localY, double localFwdZ) {
        double yawRad = Math.toRadians(bike.getYRot());
        double sinY = Math.sin(yawRad);
        double cosY = Math.cos(yawRad);
        double wx = bike.getX() - sinY * localFwdZ + cosY * localLeftX;
        double wz = bike.getZ() + cosY * localFwdZ + sinY * localLeftX;
        return new Vec3(wx, bike.getY() + localY, wz);
    }

    public static double getFirstPersonCameraDipBlocks(@Nullable Player player, float partialTick) {
        Level level;
        ActiveSequence seq = MotorcycleStandClientAnimator.findActiveForPlayer(player);
        if (seq != null && (level = player.level()) instanceof ClientLevel) {
            ClientLevel level2 = (ClientLevel)level;
            float u = MotorcycleStandClientAnimator.getProgress(seq, level2, partialTick);
            return 0.36 * (double)MotorcycleStandClientAnimator.computeCrouchEnvelope(seq.mode(), u);
        }
        return 0.0;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Entity entity;
        ClientLevel level;
        Level level2;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float pt = (float)event.getPartialTick();
        ActiveSequence seq = MotorcycleStandClientAnimator.findActiveForPlayer((Player)player);
        if (seq != null && (level2 = player.level()) instanceof ClientLevel) {
            level = (ClientLevel)level2;
            entity = level.getEntity(seq.vehicleEntityId());
            if (!(entity instanceof MotorcycleEntity)) {
                return;
            }
        } else {
            return;
        }
        MotorcycleEntity bike = (MotorcycleEntity)entity;
        float u = MotorcycleStandClientAnimator.getProgress(seq, level, pt);
        float crouch = MotorcycleStandClientAnimator.computeCrouchEnvelope(seq.mode(), u);
        float leverPulse = MotorcycleStandClientAnimator.bellPulse(0.35f, 0.09f, u) + MotorcycleStandClientAnimator.bellPulse(0.83f, 0.09f, u);
        if (seq.mode() == 2) {
            leverPulse = MotorcycleStandClientAnimator.bellPulse(0.21f, 0.09f, u) + MotorcycleStandClientAnimator.bellPulse(0.72f, 0.09f, u);
        }
        Vec3 eye = player.getEyePosition(pt).subtract(0.0, 0.36 * (double)crouch, 0.0);
        Vec3 focus = MotorcycleStandClientAnimator.computeActorFocusWorldPos(bike, seq, u);
        Vec3 delta = focus.subtract(eye);
        double horiz = Math.hypot(delta.x, delta.z);
        float desiredPitch = Mth.clamp((float)((float)Math.toDegrees(Math.atan2(-delta.y, Math.max(0.25, horiz))) - 10.0f), (float)8.0f, (float)34.0f);
        float basePitch = event.getPitch();
        float assistDown = Math.max(0.0f, desiredPitch - basePitch) * 0.58f * crouch;
        float sideSign = player.getMainArm() == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        event.setPitch(basePitch + assistDown + 1.4f * leverPulse);
        event.setRoll(event.getRoll() + sideSign * 1.1f * leverPulse);
    }

    public static float computeCrouchEnvelope(byte mode, float u) {
        if (mode == 1) {
            float rearCrouch = MotorcycleStandClientAnimator.smootherStep(0.14f, 0.24f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.38f, 0.46f, u));
            float frontCrouch = MotorcycleStandClientAnimator.smootherStep(0.62f, 0.72f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.88f, 0.98f, u));
            return Math.max(rearCrouch, frontCrouch);
        }
        float frontCrouch = MotorcycleStandClientAnimator.smootherStep(0.12f, 0.22f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.34f, 0.42f, u));
        float rearCrouch = MotorcycleStandClientAnimator.smootherStep(0.62f, 0.72f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.88f, 0.98f, u));
        return Math.max(frontCrouch, rearCrouch);
    }

    public static float computeWalkEnvelope(byte mode, float u) {
        if (mode == 1) {
            float initialStep = MotorcycleStandClientAnimator.smootherStep(0.0f, 0.05f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.1f, 0.16f, u));
            float midWalk = MotorcycleStandClientAnimator.smootherStep(0.43f, 0.49f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.59f, 0.65f, u));
            return Math.max(initialStep, midWalk);
        }
        float initialStep = MotorcycleStandClientAnimator.smootherStep(0.0f, 0.05f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.1f, 0.16f, u));
        float midWalk = MotorcycleStandClientAnimator.smootherStep(0.41f, 0.47f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.59f, 0.65f, u));
        return Math.max(initialStep, midWalk);
    }

    public static boolean shouldHideHeldItem(@Nullable Player player, @Nullable ItemStack stack) {
        ActiveSequence seq = MotorcycleStandClientAnimator.findActiveForPlayer(player);
        if (seq != null && stack != null && !stack.isEmpty()) {
            return stack.getItem() instanceof MotorcycleStandSetItem;
        }
        return false;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static void renderCarriedStandLayer(Player player, PlayerModel<?> model, PoseStack poseStack, MultiBufferSource buffers, int light) {
        ActiveSequence seq = MotorcycleStandClientAnimator.findActiveForPlayer(player);
        if (seq == null) return;
        Level level = player.level();
        if (!(level instanceof ClientLevel)) return;
        ClientLevel level2 = (ClientLevel)level;
        float u = MotorcycleStandClientAnimator.getProgress(seq, level2, Minecraft.getInstance().getFrameTime());
        if (!(seq.mode() == 1 && (u <= 0.16f || u >= 0.42f && u <= 0.68f))) {
            if (seq.mode() != 2) return;
            if (!(u >= 0.38f) || !(u <= 0.68f)) {
                if (!(u >= 0.88f)) return;
            }
        }
        boolean bl = true;
        boolean carryingStand = bl;
        if (!carryingStand) {
            return;
        }
        HumanoidArm arm = player.getMainArm();
        boolean isZ900 = level2.getEntity(seq.vehicleEntityId()) instanceof Kawasaki_z900_Entity;
        boolean showFrontStand = seq.mode() == 1 && u >= 0.42f || seq.mode() == 2 && u <= 0.68f;
        poseStack.pushPose();
        model.translateToHand(arm, poseStack);
        poseStack.translate(arm == HumanoidArm.RIGHT ? -0.04 : 0.04, 0.56, -0.1);
        poseStack.mulPose(Axis.XP.rotationDegrees(-78.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
        poseStack.scale(0.42f, 0.42f, 0.42f);
        poseStack.translate(0.0, -0.2, showFrontStand ? -0.96 : 0.9);
        MotorcyclePaddockStandModel.getInstance().renderStand(poseStack, buffers, light, isZ900, showFrontStand, 0.0f, 0.0f);
        poseStack.popPose();
    }

    public static boolean applyPlayerModelPose(Player player, PlayerModel<?> model, float partialTick) {
        float leverPush;
        float walk;
        float crouch;
        float u;
        ActiveSequence seq;
        block4: {
            block2: {
                block3: {
                    block1: {
                        Level level;
                        seq = MotorcycleStandClientAnimator.findActiveForPlayer(player);
                        if (seq == null || !((level = player.level()) instanceof ClientLevel)) break block1;
                        ClientLevel level2 = (ClientLevel)level;
                        u = MotorcycleStandClientAnimator.getProgress(seq, level2, partialTick);
                        crouch = MotorcycleStandClientAnimator.computeCrouchEnvelope(seq.mode(), u);
                        walk = MotorcycleStandClientAnimator.computeWalkEnvelope(seq.mode(), u);
                        if (seq.mode() != 1) break block2;
                        break block3;
                    }
                    if (NEEDS_BEND_CLEANUP.remove(player.getId())) {
                        MotorcycleStandClientAnimator.resetModelBends(model);
                    }
                    return false;
                }
                float rearPush = MotorcycleStandClientAnimator.smootherStep(0.28f, 0.43f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.43f, 0.48f, u));
                float frontPush = MotorcycleStandClientAnimator.smootherStep(0.76f, 0.91f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.91f, 0.97f, u));
                leverPush = Math.max(rearPush, frontPush);
                break block4;
            }
            float frontPull = MotorcycleStandClientAnimator.smootherStep(0.14f, 0.28f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.28f, 0.36f, u));
            float rearPull = MotorcycleStandClientAnimator.smootherStep(0.64f, 0.79f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.79f, 0.88f, u));
            leverPush = Math.max(frontPull, rearPull);
        }
        float bodyY = crouch * 4.4f;
        float bodyZ = crouch * -1.4f;
        float bodyXRot = crouch * 0.42f;
        model.body.x = 0.0f;
        model.body.y = bodyY;
        model.body.z = bodyZ;
        model.body.xRot = bodyXRot;
        model.body.yRot = 0.0f;
        model.body.zRot = 0.0f;
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        model.head.x = 0.0f;
        model.head.y = bodyY;
        model.head.z = bodyZ;
        model.head.xRot = crouch * 0.32f;
        model.head.yRot = (float)(-seq.sideSign()) * crouch * 0.22f;
        model.head.zRot = 0.0f;
        float stride = walk * Mth.sin((float)(u * 38.0f)) * 0.58f;
        float rightHipX = -crouch * 0.92f + stride;
        float leftHipX = -crouch * 0.72f - stride;
        float kneeBend = crouch * 1.18f + walk * 0.22f;
        model.rightLeg.setPos(-1.9f, 12.0f + bodyY, bodyZ + crouch * 0.5f);
        model.rightLeg.setRotation(rightHipX, 0.0f, 0.06f * crouch);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)kneeBend);
        model.leftLeg.setPos(1.9f, 12.0f + bodyY, bodyZ + crouch * 0.5f);
        model.leftLeg.setRotation(leftHipX, 0.0f, -0.06f * crouch);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)(kneeBend * 0.92f));
        boolean carrying = seq.mode() == 1 && u >= 0.42f && u <= 0.68f || seq.mode() == 2 && u >= 0.38f && u <= 0.68f;
        float reachArmX = -crouch * (0.95f - 0.35f * leverPush) - (carrying ? 0.55f : 0.0f);
        float elbowBend = -crouch * (0.55f - 0.35f * leverPush) - (carrying ? 0.45f : 0.0f);
        float rightZ = crouch * 0.14f;
        float leftZ = -crouch * 0.14f;
        model.rightArm.setPos(-5.0f, 2.0f + bodyY, bodyZ);
        model.rightArm.setRotation(reachArmX, -crouch * 0.16f, rightZ);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)elbowBend);
        float leftReach = carrying ? -0.15f * walk : reachArmX;
        float leftElbow = carrying ? 0.0f : elbowBend;
        model.leftArm.setPos(5.0f, 2.0f + bodyY, bodyZ);
        model.leftArm.setRotation(leftReach, crouch * 0.16f, leftZ);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)leftElbow);
        NEEDS_BEND_CLEANUP.add(player.getId());
        return true;
    }

    private static void resetModelBends(PlayerModel<?> model) {
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightArm, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftArm, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)0.0f);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
        model.jacket.copyFrom(model.body);
    }

    public static TireRepairClientAnimator.FirstPersonPoseSample computeFirstPersonPose(ActiveSequence seq, float u, boolean rightMain) {
        return MotorcycleStandClientAnimator.computeFirstPersonPose(seq.mode(), u, rightMain);
    }

    public static TireRepairClientAnimator.FirstPersonPoseSample computeFirstPersonPose(byte mode, float rawU, boolean rightMain) {
        float u = Mth.clamp((float)rawU, (float)0.0f, (float)1.0f);
        boolean installing = mode == 1;
        float crouch = MotorcycleStandClientAnimator.computeCrouchEnvelope(mode, u);
        float walk = MotorcycleStandClientAnimator.computeWalkEnvelope(mode, u);
        float leverPulse = installing ? Math.max(MotorcycleStandClientAnimator.bellPulse(0.35f, 0.1f, u), MotorcycleStandClientAnimator.bellPulse(0.83f, 0.1f, u)) : Math.max(MotorcycleStandClientAnimator.bellPulse(0.21f, 0.1f, u), MotorcycleStandClientAnimator.bellPulse(0.72f, 0.1f, u));
        float walkBob = walk * Mth.sin((float)(u * 36.0f)) * 0.02f;
        float side = rightMain ? 1.0f : -1.0f;
        float oppSide = -side;
        float mainActive = MotorcycleStandClientAnimator.smootherStep(0.0f, 0.12f, u) * (1.0f - MotorcycleStandClientAnimator.smootherStep(0.86f, 1.0f, u));
        float suppActive = crouch;
        float restX = side * 0.38f;
        float restY = -0.68f;
        float restZ = -0.66f;
        float restPitch = -48.0f;
        float restYaw = -side * 10.0f;
        float restRoll = side * 30.0f;
        float carryX = side * 0.24f;
        float carryY = -0.38f + walkBob;
        float carryZ = -0.68f;
        float carryPitch = -44.0f;
        float carryYaw = -side * 12.0f;
        float carryRoll = side * 26.0f;
        float pulseDeltaY = installing ? -0.08f * leverPulse : 0.06f * leverPulse;
        float pulseDeltaZ = installing ? -0.04f * leverPulse : 0.03f * leverPulse;
        float pulseDeltaPitch = installing ? 6.0f * leverPulse : -4.0f * leverPulse;
        float crouchX = side * 0.2f;
        float crouchY = -0.38f + pulseDeltaY;
        float crouchZ = -0.74f + pulseDeltaZ;
        float crouchPitch = -48.0f + pulseDeltaPitch;
        float crouchYaw = -side * 13.0f;
        float crouchRoll = side * 25.0f;
        float workX = Mth.lerp((float)crouch, (float)carryX, (float)crouchX);
        float workY = Mth.lerp((float)crouch, (float)carryY, (float)crouchY);
        float workZ = Mth.lerp((float)crouch, (float)carryZ, (float)crouchZ);
        float workPitch = Mth.lerp((float)crouch, (float)carryPitch, (float)crouchPitch);
        float workYaw = Mth.lerp((float)crouch, (float)carryYaw, (float)crouchYaw);
        float workRoll = Mth.lerp((float)crouch, (float)carryRoll, (float)crouchRoll);
        TireRepairClientAnimator.FirstPersonArmPose mainArm = new TireRepairClientAnimator.FirstPersonArmPose(mainActive > 0.005f, Mth.lerp((float)mainActive, (float)restX, (float)workX), Mth.lerp((float)mainActive, (float)restY, (float)workY), Mth.lerp((float)mainActive, (float)restZ, (float)workZ), Mth.lerp((float)mainActive, (float)restPitch, (float)workPitch), Mth.lerp((float)mainActive, (float)restYaw, (float)workYaw), Mth.lerp((float)mainActive, (float)restRoll, (float)workRoll));
        TireRepairClientAnimator.FirstPersonArmPose supportArm = new TireRepairClientAnimator.FirstPersonArmPose(suppActive > 0.005f, Mth.lerp((float)suppActive, (float)(oppSide * 0.38f), (float)(oppSide * 0.21f)), Mth.lerp((float)suppActive, (float)restY, (float)(crouchY - 0.01f)), Mth.lerp((float)suppActive, (float)restZ, (float)(crouchZ - 0.02f)), Mth.lerp((float)suppActive, (float)restPitch, (float)(crouchPitch - 2.0f)), Mth.lerp((float)suppActive, (float)(-oppSide * 10.0f), (float)(-oppSide * 13.0f)), Mth.lerp((float)suppActive, (float)(oppSide * 30.0f), (float)(oppSide * 25.0f)));
        return new TireRepairClientAnimator.FirstPersonPoseSample(mainArm, supportArm);
    }

    public static float smootherStep(float edge0, float edge1, float x) {
        if (!(edge1 <= edge0)) {
            float t = Mth.clamp((float)((x - edge0) / (edge1 - edge0)), (float)0.0f, (float)1.0f);
            return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
        }
        return x >= edge1 ? 1.0f : 0.0f;
    }

    public static float bellPulse(float center, float halfWidth, float x) {
        float dist = Math.abs(x - center);
        if (dist >= halfWidth) {
            return 0.0f;
        }
        float t = 1.0f - dist / halfWidth;
        return t * t * (3.0f - 2.0f * t);
    }

    public record ActiveSequence(int actorEntityId, int vehicleEntityId, byte mode, int sideSign, long startGameTime, float startSubTick, int durationTicks) {
    }

    public record StandVisualState(boolean rearVisible, float rearLever, float rearSlideZBlocks, float rearLift, boolean frontVisible, float frontLever, float frontSlideZBlocks, float frontLift) {
        public static final StandVisualState NONE = new StandVisualState(false, 0.0f, 0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);
        public static final StandVisualState STATIC_ON_STANDS = new StandVisualState(true, 0.0f, 0.0f, 1.0f, true, 0.0f, 0.0f, 1.0f);
    }
}
