package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleMountClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleStandClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.model.MotorcycleKickstandModel;
import ro.solarstudios.flowcity.fvehicle.client.model.MotorcyclePaddockStandModel;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Kawasaki_z900_Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

public abstract class AbstractMotorcycleRenderer<T extends MotorcycleEntity>
extends AbstractLandVehicleRenderer<T> {
    public AbstractMotorcycleRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    public void setupTransformsAndRender(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        MotorcycleMountClientAnimator.BikeBodyVisuals mountVisuals;
        matrixStack.pushPose();
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        if (vehicle != null) {
            matrixStack.pushPose();
            float additionalYaw = ((MotorcycleEntity)vehicle).prevAdditionalYaw + (((MotorcycleEntity)vehicle).additionalYaw - ((MotorcycleEntity)vehicle).prevAdditionalYaw) * partialTicks;
            matrixStack.mulPose(Axis.YP.rotationDegrees(additionalYaw));
            this.renderWheelServiceHighlight(vehicle, matrixStack, renderTypeBuffer, partialTicks);
            matrixStack.popPose();
        }
        PartPosition bodyPosition = properties.getBodyPosition();
        matrixStack.mulPose(Axis.XP.rotationDegrees((float)bodyPosition.getRotX()));
        matrixStack.mulPose(Axis.YP.rotationDegrees((float)bodyPosition.getRotY()));
        matrixStack.mulPose(Axis.ZP.rotationDegrees((float)bodyPosition.getRotZ()));
        MotorcycleMountClientAnimator.BikeBodyVisuals bikeBodyVisuals = mountVisuals = vehicle != null ? MotorcycleMountClientAnimator.sampleBikeBodyVisuals(vehicle, partialTicks) : MotorcycleMountClientAnimator.BikeBodyVisuals.NONE;
        if (vehicle != null) {
            float additionalYaw = ((MotorcycleEntity)vehicle).prevAdditionalYaw + (((MotorcycleEntity)vehicle).additionalYaw - ((MotorcycleEntity)vehicle).prevAdditionalYaw) * partialTicks;
            matrixStack.mulPose(Axis.YP.rotationDegrees(additionalYaw));
            float maxSpeed = Math.max(1.0f, ((WheeledVehicleEntity)vehicle).getActualMaxSpeed());
            float currentSpeedNormal = Mth.clamp((float)(Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)vehicle).prevCurrentSpeed, (float)((MotorcycleEntity)vehicle).currentSpeed) / maxSpeed), (float)-1.0f, (float)1.0f);
            float turnAngleNormal = (((MotorcycleEntity)vehicle).prevTurnAngle + (((MotorcycleEntity)vehicle).turnAngle - ((MotorcycleEntity)vehicle).prevTurnAngle) * partialTicks) / 45.0f;
            matrixStack.mulPose(Axis.ZP.rotationDegrees(turnAngleNormal * currentSpeedNormal * -((MotorcycleEntity)vehicle).getMaxVisualLeanDegrees() - mountVisuals.leanLeftDeg()));
        }
        matrixStack.translate(bodyPosition.getX(), bodyPosition.getY(), bodyPosition.getZ());
        matrixStack.scale((float)bodyPosition.getScale(), (float)bodyPosition.getScale(), (float)bodyPosition.getScale());
        if (vehicle != null && ((MotorcycleEntity)vehicle).supportsPaddockStands()) {
            MotorcycleStandClientAnimator.StandVisualState standState = MotorcycleStandClientAnimator.sampleStandVisuals(vehicle, partialTicks);
            boolean isZ900 = vehicle instanceof Kawasaki_z900_Entity;
            if (standState.rearVisible()) {
                MotorcyclePaddockStandModel.getInstance().renderStand(matrixStack, renderTypeBuffer, light, isZ900, false, standState.rearLever(), standState.rearSlideZBlocks());
            }
            if (standState.frontVisible()) {
                MotorcyclePaddockStandModel.getInstance().renderStand(matrixStack, renderTypeBuffer, light, isZ900, true, standState.frontLever(), standState.frontSlideZBlocks());
            }
            float liftRear = standState.rearLift() * 0.115625f;
            float liftFront = standState.frontLift() * 0.115625f;
            if (liftRear > 1.0E-5f || liftFront > 1.0E-5f) {
                float frontZ = properties.getFrontAxelVec() != null ? (float)(properties.getFrontAxelVec().z * 0.0625) : 0.84375f;
                float rearZ = properties.getRearAxelVec() != null ? (float)(properties.getRearAxelVec().z * 0.0625) : -0.78125f;
                float wheelbase = Math.max(0.25f, frontZ - rearZ);
                float pitchDeg = (float)Math.toDegrees(Math.atan2(liftRear - liftFront, wheelbase));
                matrixStack.translate(0.0, (double)liftFront, (double)frontZ);
                matrixStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
                matrixStack.translate(0.0, 0.0, (double)(-frontZ));
            }
        }
        matrixStack.translate(0.0, 0.5, 0.0);
        matrixStack.translate(0.0, (double)properties.getAxleOffset() * 0.0625, 0.0);
        matrixStack.translate(0.0, (double)properties.getWheelOffset() * 0.0625, 0.0);
        if (vehicle != null && ((LandVehicleEntity)vehicle).canWheelie()) {
            if (properties.getRearAxelVec() == null) {
                return;
            }
            matrixStack.translate(0.0, -0.5, 0.0);
            matrixStack.translate(0.0, (double)(-properties.getAxleOffset()) * 0.0625, 0.0);
            matrixStack.translate(0.0, 0.0, properties.getRearAxelVec().z * 0.0625);
            float wheelieProgress = Mth.lerp((float)partialTicks, (float)((MotorcycleEntity)vehicle).prevWheelieCount, (float)((MotorcycleEntity)vehicle).wheelieCount) / 4.0f;
            wheelieProgress = (float)(1.0 - Math.pow(1.0 - (double)wheelieProgress, 2.0));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-30.0f * wheelieProgress));
            matrixStack.translate(0.0, 0.0, -properties.getRearAxelVec().z * 0.0625);
            matrixStack.translate(0.0, (double)properties.getAxleOffset() * 0.0625, 0.0);
            matrixStack.translate(0.0, 0.5, 0.0);
        }
        matrixStack.pushPose();
        this.applyDamagedWheelChassisSag(vehicle, properties, matrixStack);
        if (mountVisuals.suspensionDipBlocks() > 1.0E-5f) {
            matrixStack.translate(0.0, (double)(-mountVisuals.suspensionDipBlocks()), 0.0);
        }
        this.render(vehicle, matrixStack, renderTypeBuffer, partialTicks, light);
        if (vehicle != null && ((MotorcycleEntity)vehicle).supportsMountDismountAnimation()) {
            matrixStack.pushPose();
            matrixStack.translate(0.0, -0.5, 0.0);
            MotorcycleKickstandModel.getInstance().renderKickstand(matrixStack, renderTypeBuffer, light, vehicle instanceof Kawasaki_z900_Entity, mountVisuals.kickstandDeploy());
            matrixStack.popPose();
        }
        this.renderEngine(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderFuelPort(vehicle, matrixStack, renderTypeBuffer, light);
        this.renderKeyPort(vehicle, matrixStack, renderTypeBuffer, light);
        matrixStack.popPose();
        this.renderRoadWheels(vehicle, properties, matrixStack, renderTypeBuffer, partialTicks, light);
        this.renderSteeringDebug(matrixStack, properties, vehicle);
        matrixStack.popPose();
    }
}
