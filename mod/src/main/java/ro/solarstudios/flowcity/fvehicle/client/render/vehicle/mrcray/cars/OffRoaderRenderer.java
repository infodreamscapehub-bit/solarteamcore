package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.mrcray.cars;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.cars.OffRoaderEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;

public class OffRoaderRenderer
extends AbstractLandVehicleRenderer<OffRoaderEntity> {
    public OffRoaderRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    protected void render(@Nullable OffRoaderEntity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        boolean renderedGeo = false;
        if (vehicle != null) {
            double translateX = this.getGeoTranslateX();
            double translateY = this.getGeoTranslateY();
            double translateZ = this.getGeoTranslateZ();
            float scale = this.getGeoScale();
            if (GeoDebugValues.DEBUG_MODE) {
                GeoDebugValues.sync(vehicle.getUUID(), this.getGeoTranslateX(), this.getGeoTranslateY(), this.getGeoTranslateZ(), this.getGeoScale());
                if (GeoDebugValues.isTarget(vehicle.getUUID())) {
                    translateX = GeoDebugValues.x;
                    translateY = GeoDebugValues.y;
                    translateZ = GeoDebugValues.z;
                    scale = GeoDebugValues.scale;
                }
            }
            matrixStack.pushPose();
            matrixStack.translate(translateX, translateY, translateZ);
            matrixStack.scale(scale, scale, scale);
            renderedGeo = this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY);
            matrixStack.popPose();
        }
        if (!renderedGeo) {
            this.renderDamagedPart(vehicle, SpecialModels.OFF_ROADER_BODY.getModel(), matrixStack, renderTypeBuffer, light);
        }
        matrixStack.pushPose();
        matrixStack.translate(-0.3125, 0.35, 0.2);
        matrixStack.mulPose(Axis.XP.rotationDegrees(-45.0f));
        matrixStack.translate(0.0, -0.02, 0.0);
        matrixStack.scale(0.75f, 0.75f, 0.75f);
        if (vehicle != null) {
            float wheelAngle = vehicle.prevWheelAngle + (vehicle.wheelAngle - vehicle.prevWheelAngle) * partialTicks;
            float wheelAngleNormal = wheelAngle / 45.0f;
            float turnRotation = wheelAngleNormal * 25.0f;
            matrixStack.mulPose(Axis.YP.rotationDegrees(turnRotation));
        }
        RenderUtil.renderColoredModel(SpecialModels.GO_KART_STEERING_WHEEL.getModel(), ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, -1, light, OverlayTexture.NO_OVERLAY);
        matrixStack.popPose();
    }

    @Override
    public void applyPlayerModel(OffRoaderEntity entity, Player player, PlayerModel model, float partialTicks) {
        int index = entity.getSeatTracker().getSeatIndex(player.getUUID());
        if (index < 2) {
            model.rightLeg.xRot = (float)Math.toRadians(-80.0);
            model.rightLeg.yRot = (float)Math.toRadians(15.0);
            model.leftLeg.xRot = (float)Math.toRadians(-80.0);
            model.leftLeg.yRot = (float)Math.toRadians(-15.0);
            if (index == 1) {
                model.leftArm.xRot = (float)Math.toRadians(-75.0);
                model.leftArm.yRot = (float)Math.toRadians(-25.0);
                model.leftArm.zRot = 0.0f;
            }
        } else if (index == 3) {
            model.rightLeg.xRot = (float)Math.toRadians(-90.0);
            model.rightLeg.yRot = (float)Math.toRadians(15.0);
            model.leftLeg.xRot = (float)Math.toRadians(-90.0);
            model.leftLeg.yRot = (float)Math.toRadians(-15.0);
            model.rightArm.xRot = (float)Math.toRadians(-75.0);
            model.rightArm.yRot = (float)Math.toRadians(110.0);
            model.rightArm.zRot = (float)Math.toRadians(0.0);
            model.leftArm.xRot = (float)Math.toRadians(-105.0);
            model.leftArm.yRot = (float)Math.toRadians(-20.0);
            model.leftArm.zRot = 0.0f;
        } else {
            model.rightLeg.xRot = (float)Math.toRadians(0.0);
            model.rightLeg.yRot = (float)Math.toRadians(0.0);
            model.leftLeg.xRot = (float)Math.toRadians(0.0);
            model.leftLeg.yRot = (float)Math.toRadians(0.0);
            model.rightArm.xRot = (float)Math.toRadians(-10.0);
            model.rightArm.zRot = (float)Math.toRadians(25.0);
            model.leftArm.xRot = (float)Math.toRadians(-80.0);
            model.leftArm.zRot = 0.0f;
            model.leftLeg.xRot = (float)Math.toRadians(-20.0);
            model.rightLeg.xRot = (float)Math.toRadians(20.0);
        }
        if (entity.getControllingPassenger() == player) {
            float wheelAngle = entity.prevRenderWheelAngle + (entity.renderWheelAngle - entity.prevRenderWheelAngle) * partialTicks;
            float wheelAngleNormal = wheelAngle / 45.0f;
            float turnRotation = wheelAngleNormal * 6.0f;
            model.rightArm.xRot = (float)Math.toRadians(-65.0f - turnRotation);
            model.rightArm.yRot = (float)Math.toRadians(-7.0);
            model.leftArm.xRot = (float)Math.toRadians(-65.0f + turnRotation);
            model.leftArm.yRot = (float)Math.toRadians(7.0);
        }
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createTransformListForPart((ISpecialModel)SpecialModels.OFF_ROADER_BODY, (HashMap<EntityRayTracer.RayTracePart, List<EntityRayTracer.MatrixTransformation>>)parts, (List<EntityRayTracer.MatrixTransformation>)transforms, new EntityRayTracer.MatrixTransformation[0]);
            EntityRayTracer.createSteeringWheelTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.OFF_ROADER.get()), SpecialModels.GO_KART_STEERING_WHEEL, parts, transforms);
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.OFF_ROADER.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.OFF_ROADER.get()), parts, transforms);
        };
    }

    @Override
    public double getGeoTranslateX() {
        return 0.0;
    }

    @Override
    public double getGeoTranslateY() {
        return -0.5;
    }

    @Override
    public double getGeoTranslateZ() {
        return 0.0;
    }

    @Override
    public float getGeoScale() {
        return 1.0f;
    }
}
