package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.mercedes;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.mercedes.Mercedes_AMG_6X6_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

public class Mercedes_AMG_6X6_Renderer
extends AbstractLandVehicleRenderer<Mercedes_AMG_6X6_Entity> {
    private static final ResourceLocation BODY_MODEL = new ResourceLocation("fvehicle", "geo/mercedes/mercedes_amg_6x6_body.geo.json");
    private static final ResourceLocation BODY_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/mercedes/mercedes_amg_6x6_body.png");
    private static final ResourceLocation ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/mercedes/mercedes_amg_6x6_elements.geo.json");
    private static final ResourceLocation ELEMENTS_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/mercedes/mercedes_amg_6x6_elements.png");

    public Mercedes_AMG_6X6_Renderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    protected void render(@Nullable Mercedes_AMG_6X6_Entity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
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
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, BODY_MODEL, BODY_TEXTURE, null);
            this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ELEMENTS_MODEL, ELEMENTS_TEXTURE, -1);
            matrixStack.popPose();
        }
        this.renderSteeringWheel(vehicle, SpecialModels.GO_KART_STEERING_WHEEL.getModel(), matrixStack, renderTypeBuffer, light, partialTicks);
    }

    @Override
    public void applyPlayerModel(Mercedes_AMG_6X6_Entity entity, Player player, PlayerModel model, float partialTicks) {
        int index = entity.getSeatTracker().getSeatIndex(player.getUUID());
        if (entity.getControllingPassenger() == player) {
            float wheelAngle = entity.prevRenderWheelAngle + (entity.renderWheelAngle - entity.prevRenderWheelAngle) * partialTicks;
            float wheelAngleNormal = wheelAngle / 45.0f;
            float turnRotation = wheelAngleNormal * 6.0f;
            model.rightArm.xRot = (float)Math.toRadians(-65.0f - turnRotation);
            model.rightArm.yRot = (float)Math.toRadians(-5.0);
            model.rightArm.zRot = 0.0f;
            model.leftArm.xRot = (float)Math.toRadians(-65.0f + turnRotation);
            model.leftArm.yRot = (float)Math.toRadians(5.0);
            model.leftArm.zRot = (float)Math.toRadians(0.0);
        } else if (index == 4) {
            model.rightLeg.xRot = (float)Math.toRadians(0.0);
            model.leftLeg.xRot = (float)Math.toRadians(0.0);
            model.rightLeg.yRot = (float)Math.toRadians(15.0);
            model.leftLeg.yRot = (float)Math.toRadians(-15.0);
            model.leftArm.xRot = (float)Math.toRadians(-105.0);
            model.leftArm.yRot = (float)Math.toRadians(-20.0);
            model.leftArm.zRot = 0.0f;
        } else if (index == 5) {
            model.rightLeg.xRot = (float)Math.toRadians(-80.0);
            model.leftLeg.xRot = (float)Math.toRadians(-80.0);
            model.leftArm.xRot = (float)Math.toRadians(-80.0);
            model.leftArm.yRot = (float)Math.toRadians(-25.0);
            model.leftArm.zRot = 0.0f;
        } else {
            model.rightArm.xRot = (float)Math.toRadians(0.0);
            model.leftArm.xRot = (float)Math.toRadians(0.0);
        }
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createSteeringWheelTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.MERCEDES_AMG_6X6.get()), SpecialModels.GO_KART_STEERING_WHEEL, parts, transforms);
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.MERCEDES_AMG_6X6.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.MERCEDES_AMG_6X6.get()), parts, transforms);
        };
    }

    @Override
    public double getGeoTranslateX() {
        return 0.0;
    }

    @Override
    public double getGeoTranslateY() {
        return -0.43;
    }

    @Override
    public double getGeoTranslateZ() {
        return 0.0;
    }

    @Override
    public float getGeoScale() {
        return 0.8f;
    }

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY_MODEL;
    }

    @Override
    protected String jsonBodyId() {
        return "mercedes_amg_6x6";
    }
}
