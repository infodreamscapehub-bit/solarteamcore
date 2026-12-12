package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.camioane;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane.CamionTransport_1_Entity;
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

public class CamionTransport_1_Renderer
extends AbstractLandVehicleRenderer<CamionTransport_1_Entity> {
    private static final ResourceLocation BODY_MODEL = new ResourceLocation("fvehicle", "geo/camioane/garbage_body.geo.json");
    private static final ResourceLocation BODY_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/camioane/garbage_body.png");
    private static final ResourceLocation ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/camioane/camion_transport_1_elements.geo.json");
    private static final ResourceLocation ELEMENTS_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/camioane/camion_transport_1_elements.png");
    private static final ResourceLocation CONTAINER_MODEL = new ResourceLocation("fvehicle", "geo/camioane/containere/container_model.geo.json");
    private static final ResourceLocation[] CONTAINER_TEXTURES = new ResourceLocation[]{null, new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_black_gray.png"), new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_blue_blue.png"), new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_gray_gray.png"), new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_green_green.png"), new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_mov_mov.png"), new ResourceLocation("fvehicle", "textures/entity/camioane/container/container_red_red.png")};

    public CamionTransport_1_Renderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    @Override
    protected void render(@Nullable CamionTransport_1_Entity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        if (vehicle != null) {
            ResourceLocation texture;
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
            int containerType = vehicle.getContainerType();
            if (containerType >= 1 && containerType < CONTAINER_TEXTURES.length && (texture = CONTAINER_TEXTURES[containerType]) != null) {
                this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, CONTAINER_MODEL, texture, -1);
            }
            matrixStack.popPose();
        }
        this.renderSteeringWheel(vehicle, SpecialModels.GO_KART_STEERING_WHEEL.getModel(), matrixStack, renderTypeBuffer, light, partialTicks);
    }

    @Override
    public void applyPlayerModel(CamionTransport_1_Entity entity, Player player, PlayerModel model, float partialTicks) {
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
        } else if (entity.getSeatTracker().getSeatIndex(player.getUUID()) % 2 == 0) {
            model.rightArm.xRot = (float)Math.toRadians(0.0);
            model.rightSleeve.xRot = (float)Math.toRadians(0.0);
            model.leftSleeve.xRot = (float)Math.toRadians(0.0);
            model.leftArm.xRot = (float)Math.toRadians(0.0);
        } else {
            model.rightArm.xRot = (float)Math.toRadians(0.0);
            model.rightSleeve.xRot = (float)Math.toRadians(0.0);
            model.leftSleeve.xRot = (float)Math.toRadians(0.0);
            model.leftArm.xRot = (float)Math.toRadians(0.0);
        }
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createSteeringWheelTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.CAMION_TRANSPORT_1.get()), SpecialModels.GO_KART_STEERING_WHEEL, parts, transforms);
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.CAMION_TRANSPORT_1.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.CAMION_TRANSPORT_1.get()), parts, transforms);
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
        return 1.6f;
    }

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY_MODEL;
    }

    @Override
    protected String jsonBodyId() {
        return "camion_transport_1";
    }
}
