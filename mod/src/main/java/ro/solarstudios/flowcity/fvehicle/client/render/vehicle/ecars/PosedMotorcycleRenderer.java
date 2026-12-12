package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleMountClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractMotorcycleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.KawasakiZ900Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.MotorcycleMountKinematics;
import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.CasualLocomotionPlayerAnimator;

abstract class PosedMotorcycleRenderer<T extends MotorcycleEntity>
extends AbstractMotorcycleRenderer<T> {
    private final KawasakiZ900Kinematics.Posture posture;
    private static final Map<Player, RiderAnimState> RIDER_STATES = Collections.synchronizedMap(new WeakHashMap());

    protected PosedMotorcycleRenderer(Supplier<VehicleProperties> properties, KawasakiZ900Kinematics.Posture posture) {
        super(properties);
        this.posture = posture;
    }

    protected void renderForkWheel(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        Wheel frontWheel = ((VehicleProperties)this.vehiclePropertiesProperty.get(vehicle)).getFirstFrontWheel();
        if (frontWheel == null) {
            return;
        }
        matrixStack.pushPose();
        matrixStack.translate(0.0, -0.5, 0.0);
        matrixStack.translate((double)frontWheel.getOffsetX() / 16.0, (double)frontWheel.getOffsetY() / 16.0, (double)frontWheel.getOffsetZ() / 16.0);
        this.renderForkTire(vehicle, frontWheel, matrixStack, renderTypeBuffer, partialTicks, light, true);
        matrixStack.popPose();
    }

    @Override
    public void applyPlayerModel(T entity, Player player, PlayerModel<AbstractClientPlayer> model, float partialTicks) {
        MotorcycleMountKinematics.MountFrame mountFrame;
        KawasakiZ900Kinematics.RiderPose pose;
        AbstractClientPlayer clientPlayer;
        int seatIndex = ((VehicleEntity)(entity)).getSeatTracker().getSeatIndex(player.getUUID());
        if (seatIndex < 0) {
            return;
        }
        boolean isSlim = player instanceof AbstractClientPlayer && "slim".equals((clientPlayer = (AbstractClientPlayer)player).getModelName());
        float maxSpeed = Math.max(1.0f, ((WheeledVehicleEntity)entity).getActualMaxSpeed());
        float interpSpeed = Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevCurrentSpeed, (float)((MotorcycleEntity)entity).currentSpeed);
        float speedNormal = Mth.clamp((float)(interpSpeed / maxSpeed), (float)-1.0f, (float)1.0f);
        float turnAngleNormal = Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevTurnAngle, (float)((MotorcycleEntity)entity).turnAngle) / 45.0f;
        if (seatIndex == 0) {
            float wheelAngle = this.driverSteeringAngle(entity, partialTicks);
            boolean wheelieActive = ((LandVehicleEntity)entity).canWheelie() && Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevWheelieCount, (float)((MotorcycleEntity)entity).wheelieCount) > 0.05f;
            float footDownBlend = this.updateRiderFootDownBlend(entity, player, interpSpeed, wheelieActive, partialTicks);
            pose = KawasakiZ900Kinematics.evaluateDriverPose(isSlim, wheelAngle, speedNormal, turnAngleNormal, footDownBlend, this.posture);
        } else {
            boolean hasDriver = ((PoweredVehicleEntity)entity).getControllingPassenger() != null && ((PoweredVehicleEntity)entity).getControllingPassenger() != player;
            pose = KawasakiZ900Kinematics.evaluatePassengerPose(isSlim, hasDriver, speedNormal, turnAngleNormal, this.posture);
        }
        PosedMotorcycleRenderer.applyPoseToPlayerModel(model, pose);
        this.applyArms(entity, player, model, pose, seatIndex, isSlim, partialTicks);
        KawasakiZ900Kinematics.RiderPose finalTargetPose = this.captureTargetArmPose(model, pose, entity, player, seatIndex, isSlim, partialTicks);
        List<Seat> seats = ((VehicleEntity)(entity)).getProperties().getSeats();
        double seatLocalLeft = 0.0;
        double seatLocalUp = 0.4;
        double seatLocalFwd = -0.3;
        if (seatIndex >= 0 && seatIndex < seats.size()) {
            VehicleProperties props = ((VehicleEntity)(entity)).getProperties();
            Vec3 sv = seats.get(seatIndex).getPosition().add(0.0, (double)(props.getAxleOffset() + props.getWheelOffset()), 0.0).scale(props.getBodyPosition().getScale()).scale(0.0625);
            seatLocalLeft = -sv.x;
            seatLocalUp = sv.y + player.getMyRidingOffset();
            seatLocalFwd = sv.z;
        }
        if ((mountFrame = MotorcycleMountClientAnimator.sampleFrameForRider(entity, player, partialTicks, (float)seatLocalLeft, (float)seatLocalUp, (float)seatLocalFwd, isSlim, this.posture, finalTargetPose)) != null) {
            PosedMotorcycleRenderer.applyPoseToPlayerModel(model, mountFrame.riderPose());
            PosedMotorcycleRenderer.setArmRotation(model.rightArm, model.rightSleeve, mountFrame.riderPose().rightArmXRot(), mountFrame.riderPose().rightArmYRot(), mountFrame.riderPose().rightArmZRot(), mountFrame.riderPose().rightElbowBend());
            PosedMotorcycleRenderer.setArmRotation(model.leftArm, model.leftSleeve, mountFrame.riderPose().leftArmXRot(), mountFrame.riderPose().leftArmYRot(), mountFrame.riderPose().leftArmZRot(), mountFrame.riderPose().leftElbowBend());
        }
    }

    protected KawasakiZ900Kinematics.RiderPose captureTargetArmPose(PlayerModel<AbstractClientPlayer> model, KawasakiZ900Kinematics.RiderPose basePose, T entity, Player player, int seatIndex, boolean slim, float partialTicks) {
        return new KawasakiZ900Kinematics.RiderPose(basePose.bodyX(), basePose.bodyY(), basePose.bodyZ(), basePose.bodyXRot(), basePose.bodyYRot(), basePose.bodyZRot(), basePose.headX(), basePose.headY(), basePose.headZ(), basePose.headZRot(), basePose.rightArmX(), basePose.rightArmY(), basePose.rightArmZ(), model.rightArm.xRot, model.rightArm.yRot, model.rightArm.zRot, this.resolveAppliedElbowBend(model, entity, player, true, seatIndex, slim, partialTicks, basePose.rightElbowBend()), basePose.leftArmX(), basePose.leftArmY(), basePose.leftArmZ(), model.leftArm.xRot, model.leftArm.yRot, model.leftArm.zRot, this.resolveAppliedElbowBend(model, entity, player, false, seatIndex, slim, partialTicks, basePose.leftElbowBend()), basePose.rightLegX(), basePose.rightLegY(), basePose.rightLegZ(), basePose.rightLegXRot(), basePose.rightLegYRot(), basePose.rightLegZRot(), basePose.rightKneeBend(), basePose.leftLegX(), basePose.leftLegY(), basePose.leftLegZ(), basePose.leftLegXRot(), basePose.leftLegYRot(), basePose.leftLegZRot(), basePose.leftKneeBend());
    }

    protected float resolveAppliedElbowBend(PlayerModel<AbstractClientPlayer> model, T entity, Player player, boolean right, int seatIndex, boolean slim, float partialTicks, float defaultBend) {
        return defaultBend;
    }

    protected float driverSteeringAngle(T entity, float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevRenderWheelAngle, (float)((MotorcycleEntity)entity).renderWheelAngle);
    }

    protected void applyArms(T entity, Player player, PlayerModel<AbstractClientPlayer> model, KawasakiZ900Kinematics.RiderPose pose, int seatIndex, boolean slim, float partialTicks) {
        PosedMotorcycleRenderer.setArmRotation(model.rightArm, model.rightSleeve, pose.rightArmXRot(), pose.rightArmYRot(), pose.rightArmZRot(), pose.rightElbowBend());
        PosedMotorcycleRenderer.setArmRotation(model.leftArm, model.leftSleeve, pose.leftArmXRot(), pose.leftArmYRot(), pose.leftArmZRot(), pose.leftElbowBend());
    }

    protected static void setArmRotation(ModelPart arm, ModelPart sleeve, float pitch, float yaw, float roll, float elbow) {
        arm.setRotation(pitch, yaw, roll);
        sleeve.copyFrom(arm);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)arm, (float)0.0f, (float)elbow);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)sleeve, (float)0.0f, (float)elbow);
    }

    private float updateRiderFootDownBlend(T entity, Player player, float interpSpeed, boolean wheelieActive, float partialTicks) {
        RiderAnimState state = RIDER_STATES.computeIfAbsent(player, k -> new RiderAnimState());
        float frameAge = (float)((MotorcycleEntity)entity).tickCount + partialTicks;
        if (state.lastEntityId != entity.getId() || Float.isNaN(state.lastFrameAge)) {
            state.lastEntityId = entity.getId();
            state.lastFrameAge = frameAge;
            state.footDownBlend = !wheelieActive && Math.abs(interpSpeed) < 0.35f ? 1.0f : 0.0f;
            return state.footDownBlend;
        }
        float deltaTicks = frameAge - state.lastFrameAge;
        if (Math.abs(deltaTicks) < 1.0E-4f) {
            return state.footDownBlend;
        }
        state.lastFrameAge = frameAge;
        if (!(deltaTicks < 0.0f) && !(deltaTicks > 20.0f)) {
            state.footDownBlend = KawasakiZ900Kinematics.stepFootDownBlend(state.footDownBlend, interpSpeed, wheelieActive, deltaTicks * 0.05f);
            return state.footDownBlend;
        }
        state.footDownBlend = !wheelieActive && Math.abs(interpSpeed) < 0.35f ? 1.0f : 0.0f;
        return state.footDownBlend;
    }

    private static void applyPoseToPlayerModel(PlayerModel<AbstractClientPlayer> model, KawasakiZ900Kinematics.RiderPose pose) {
        model.body.x = pose.bodyX();
        model.body.y = pose.bodyY();
        model.body.z = pose.bodyZ();
        model.body.xRot = pose.bodyXRot();
        model.body.yRot = pose.bodyYRot();
        model.body.zRot = pose.bodyZRot();
        model.jacket.copyFrom(model.body);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.body, (float)0.0f, (float)0.0f);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.jacket, (float)0.0f, (float)0.0f);
        model.head.x = pose.headX();
        model.head.y = pose.headY();
        model.head.z = pose.headZ();
        model.head.zRot = pose.headZRot();
        model.hat.copyFrom(model.head);
        model.rightArm.x = pose.rightArmX();
        model.rightArm.y = pose.rightArmY();
        model.rightArm.z = pose.rightArmZ();
        model.leftArm.x = pose.leftArmX();
        model.leftArm.y = pose.leftArmY();
        model.leftArm.z = pose.leftArmZ();
        model.rightLeg.x = pose.rightLegX();
        model.rightLeg.y = pose.rightLegY();
        model.rightLeg.z = pose.rightLegZ();
        model.rightLeg.xRot = pose.rightLegXRot();
        model.rightLeg.yRot = pose.rightLegYRot();
        model.rightLeg.zRot = pose.rightLegZRot();
        model.rightPants.copyFrom(model.rightLeg);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightLeg, (float)0.0f, (float)pose.rightKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.rightPants, (float)0.0f, (float)pose.rightKneeBend());
        model.leftLeg.x = pose.leftLegX();
        model.leftLeg.y = pose.leftLegY();
        model.leftLeg.z = pose.leftLegZ();
        model.leftLeg.xRot = pose.leftLegXRot();
        model.leftLeg.yRot = pose.leftLegYRot();
        model.leftLeg.zRot = pose.leftLegZRot();
        model.leftPants.copyFrom(model.leftLeg);
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftLeg, (float)0.0f, (float)pose.leftKneeBend());
        CasualLocomotionPlayerAnimator.applyLimbBend((ModelPart)model.leftPants, (float)0.0f, (float)pose.leftKneeBend());
    }

    @Override
    public void applyPlayerRender(T entity, Player player, float partialTicks, PoseStack matrixStack) {
        int index = ((VehicleEntity)(entity)).getSeatTracker().getSeatIndex(player.getUUID());
        if (index != -1) {
            VehicleProperties properties = ((VehicleEntity)(entity)).getProperties();
            if (index >= properties.getSeats().size()) {
                return;
            }
            Seat seat = properties.getSeats().get(index);
            Vec3 seatVec = seat.getPosition().add(0.0, (double)(properties.getAxleOffset() + properties.getWheelOffset()), 0.0).scale(properties.getBodyPosition().getScale()).scale(0.0625);
            double scale = 1.0666666666666667;
            double offsetX = seatVec.x * scale;
            double offsetY = (seatVec.y + player.getMyRidingOffset()) * scale + 1.5;
            double offsetZ = -seatVec.z * scale;
            double seatLocalLeft = -seatVec.x;
            double seatLocalUp = seatVec.y + player.getMyRidingOffset();
            double seatLocalFwd = seatVec.z;
            MotorcycleMountClientAnimator.BikeBodyVisuals bikeVisuals = MotorcycleMountClientAnimator.sampleBikeBodyVisuals(entity, partialTicks);
            MotorcycleMountKinematics.MountFrame mountFrame = MotorcycleMountClientAnimator.sampleFrameForRider(entity, player, partialTicks, (float)seatLocalLeft, (float)seatLocalUp, (float)seatLocalFwd, false, this.posture, KawasakiZ900Kinematics.evaluateDriverPose(false, 0.0f, 0.0f, 0.0f, 1.0f, this.posture));
            float seatedFactor = mountFrame != null ? 1.0f - mountFrame.groundBlend() : 1.0f;
            matrixStack.translate(offsetX, offsetY, offsetZ);
            float maxSpeed = Math.max(1.0f, ((WheeledVehicleEntity)entity).getActualMaxSpeed());
            float currentSpeedNormal = Mth.clamp((float)(Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevCurrentSpeed, (float)((MotorcycleEntity)entity).currentSpeed) / maxSpeed), (float)-1.0f, (float)1.0f);
            float turnAngleNormal = Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)entity).prevTurnAngle, (float)((MotorcycleEntity)entity).turnAngle) / 45.0f;
            matrixStack.mulPose(Axis.ZP.rotationDegrees((turnAngleNormal * currentSpeedNormal * 20.0f + bikeVisuals.leanLeftDeg()) * seatedFactor));
            matrixStack.translate(-offsetX, -offsetY, -offsetZ);
            if (bikeVisuals.suspensionDipBlocks() > 1.0E-5f) {
                matrixStack.translate(0.0, (double)bikeVisuals.suspensionDipBlocks() * scale * (double)seatedFactor, 0.0);
            }
            if (mountFrame != null) {
                double deltaLeft = (double)mountFrame.localLeftBlocks() - seatLocalLeft;
                double deltaUp = (double)mountFrame.localUpBlocks() - seatLocalUp;
                double deltaFwd = (double)mountFrame.localFwdBlocks() - seatLocalFwd;
                matrixStack.translate(deltaLeft * scale, -deltaUp * scale - (double)mountFrame.arcLiftBlocks() * scale, -deltaFwd * scale);
                if (Math.abs(mountFrame.bodyYawDeg()) > 0.001f) {
                    matrixStack.mulPose(Axis.YP.rotationDegrees(mountFrame.bodyYawDeg()));
                }
            }
        }
    }

    private static final class RiderAnimState {
        float footDownBlend = 1.0f;
        float lastFrameAge = Float.NaN;
        int lastEntityId = -1;

        private RiderAnimState() {
        }
    }
}
