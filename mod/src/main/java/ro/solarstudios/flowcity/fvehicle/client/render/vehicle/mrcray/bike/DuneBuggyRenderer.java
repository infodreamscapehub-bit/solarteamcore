package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.mrcray.bike;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike.DuneBuggyEntity;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

public class DuneBuggyRenderer
extends AbstractLandVehicleRenderer<DuneBuggyEntity> {
    public DuneBuggyRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    protected void render(@Nullable DuneBuggyEntity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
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
            this.renderDamagedPart(vehicle, SpecialModels.DUNE_BUGGY_BODY.getModel(), matrixStack, renderTypeBuffer, light);
        }
        matrixStack.pushPose();
        matrixStack.translate(0.0, 0.0, 0.1953125);
        matrixStack.mulPose(Axis.XP.rotationDegrees(-22.5f));
        if (vehicle != null) {
            float wheelAngle = Mth.lerp((float)partialTicks, (float)vehicle.prevWheelAngle, (float)vehicle.wheelAngle);
            float wheelAngleNormal = wheelAngle / 45.0f;
            float turnRotation = wheelAngleNormal * 15.0f;
            matrixStack.mulPose(Axis.YP.rotationDegrees(turnRotation));
        }
        matrixStack.mulPose(Axis.XP.rotationDegrees(22.5f));
        matrixStack.translate(0.0, 0.0, -0.2);
        this.renderDamagedPart(vehicle, SpecialModels.DUNE_BUGGY_HANDLES.getModel(), matrixStack, renderTypeBuffer, light);
        VehicleProperties properties = (VehicleProperties)this.vehiclePropertiesProperty.get(vehicle);
        Wheel wheel = properties.getFirstFrontWheel();
        if (wheel != null) {
            matrixStack.pushPose();
            matrixStack.translate(0.0, -0.355, 0.33);
            this.renderForkTire(vehicle, wheel, matrixStack, renderTypeBuffer, partialTicks, light, true);
            matrixStack.popPose();
        }
        matrixStack.popPose();
    }

    @Override
    public void applyPlayerModel(DuneBuggyEntity entity, Player player, PlayerModel model, float partialTicks) {
        float wheelAngle = entity.prevRenderWheelAngle + (entity.renderWheelAngle - entity.prevRenderWheelAngle) * partialTicks;
        float wheelAngleNormal = wheelAngle / 45.0f;
        float turnRotation = wheelAngleNormal * 8.0f;
        model.rightArm.xRot = (float)Math.toRadians(-50.0f - turnRotation);
        model.leftArm.xRot = (float)Math.toRadians(-50.0f + turnRotation);
        model.rightLeg.xRot = (float)Math.toRadians(-65.0);
        model.rightLeg.yRot = (float)Math.toRadians(30.0);
        model.leftLeg.xRot = (float)Math.toRadians(-65.0);
        model.leftLeg.yRot = (float)Math.toRadians(-30.0);
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (entityRayTracer, transforms, parts) -> {
            EntityRayTracer.createTransformListForPart((ISpecialModel)SpecialModels.DUNE_BUGGY_BODY, (HashMap<EntityRayTracer.RayTracePart, List<EntityRayTracer.MatrixTransformation>>)parts, (List<EntityRayTracer.MatrixTransformation>)transforms, new EntityRayTracer.MatrixTransformation[0]);
            EntityRayTracer.createTransformListForPart((ISpecialModel)SpecialModels.DUNE_BUGGY_HANDLES, (HashMap<EntityRayTracer.RayTracePart, List<EntityRayTracer.MatrixTransformation>>)parts, (List<EntityRayTracer.MatrixTransformation>)transforms, EntityRayTracer.MatrixTransformation.createTranslation(0.0f, 0.0f, -0.0046875f));
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.DUNE_BUGGY.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
        };
    }

    @Override
    public double getGeoTranslateX() {
        return 0.0;
    }

    @Override
    public double getGeoTranslateY() {
        return -0.376;
    }

    @Override
    public double getGeoTranslateZ() {
        return -0.188;
    }

    @Override
    public float getGeoScale() {
        return 1.0f;
    }
}
