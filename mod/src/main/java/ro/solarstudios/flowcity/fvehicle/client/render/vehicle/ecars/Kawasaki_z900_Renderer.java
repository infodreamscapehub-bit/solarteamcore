package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.KawasakiZ900Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.PosedMotorcycleRenderer;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Kawasaki_z900_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class Kawasaki_z900_Renderer
extends PosedMotorcycleRenderer<Kawasaki_z900_Entity> {
    public static final ResourceLocation BODY_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_body.geo.json");
    public static final ResourceLocation ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_elements.geo.json");
    public static final ResourceLocation LIGHTS_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_lights.geo.json");
    public static final ResourceLocation HANDLES_BODY_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_handles_body.geo.json");
    public static final ResourceLocation HANDLES_ELEMENTS_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_handles_elements.geo.json");
    public static final ResourceLocation HANDLES_LIGHTS_MODEL = new ResourceLocation("fvehicle", "geo/motociclete/kawasaki_z900_handles_lights.geo.json");
    public static final ResourceLocation BODY_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/motociclete/kawasaki_z900_body.png");
    public static final ResourceLocation ELEMENTS_TEXTURE = new ResourceLocation("fvehicle", "textures/entity/motociclete/kawasaki_z900_elements.png");
    private static final double STEERING_PIVOT_Z = 0.759375;
    private static final float FORK_RAKE_DEGREES = 21.0f;

    public Kawasaki_z900_Renderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties, KawasakiZ900Kinematics.Posture.STREET);
    }

    private int resolvePaintColor(@Nullable Kawasaki_z900_Entity vehicle) {
        if (vehicle != null) {
            return vehicle.getColor();
        }
        int previewColor = (Integer)this.colorProperty.get(null);
        return previewColor != -1 ? previewColor : 1741464;
    }

    @Override
    protected void render(@Nullable Kawasaki_z900_Entity vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float partialTicks, int light) {
        double translateX = this.getGeoTranslateX();
        double translateY = this.getGeoTranslateY();
        double translateZ = this.getGeoTranslateZ();
        float scale = this.getGeoScale();
        if (vehicle != null && GeoDebugValues.DEBUG_MODE) {
            GeoDebugValues.sync(vehicle.getUUID(), this.getGeoTranslateX(), this.getGeoTranslateY(), this.getGeoTranslateZ(), this.getGeoScale());
            if (GeoDebugValues.isTarget(vehicle.getUUID())) {
                translateX = GeoDebugValues.x;
                translateY = GeoDebugValues.y;
                translateZ = GeoDebugValues.z;
                scale = GeoDebugValues.scale;
            }
        }
        int paintColor = this.resolvePaintColor(vehicle);
        int emissiveLight = vehicle != null && vehicle.isEnginePowered() ? 0xF000F0 : light;
        matrixStack.pushPose();
        matrixStack.translate(translateX, translateY, translateZ);
        matrixStack.scale(scale, scale, scale);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, BODY_MODEL, BODY_TEXTURE, paintColor);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, ELEMENTS_MODEL, ELEMENTS_TEXTURE, -1);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, emissiveLight, OverlayTexture.NO_OVERLAY, LIGHTS_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        matrixStack.pushPose();
        matrixStack.translate(0.0, 0.0, 0.759375);
        matrixStack.mulPose(Axis.XP.rotationDegrees(-21.0f));
        if (vehicle != null) {
            float wheelAngle = vehicle.prevWheelAngle + (vehicle.wheelAngle - vehicle.prevWheelAngle) * partialTicks;
            float turnRotation = wheelAngle / 45.0f * 25.0f;
            matrixStack.mulPose(Axis.YP.rotationDegrees(turnRotation));
        }
        matrixStack.mulPose(Axis.XP.rotationDegrees(21.0f));
        matrixStack.translate(0.0, 0.0, -0.759375);
        matrixStack.pushPose();
        matrixStack.translate(translateX, translateY, translateZ);
        matrixStack.scale(scale, scale, scale);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, HANDLES_BODY_MODEL, BODY_TEXTURE, paintColor);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, light, OverlayTexture.NO_OVERLAY, HANDLES_ELEMENTS_MODEL, ELEMENTS_TEXTURE, -1);
        this.GEO_RENDERER.render(vehicle, matrixStack, renderTypeBuffer, emissiveLight, OverlayTexture.NO_OVERLAY, HANDLES_LIGHTS_MODEL, ELEMENTS_TEXTURE, -1);
        matrixStack.popPose();
        this.renderForkWheel(vehicle, matrixStack, renderTypeBuffer, partialTicks, light);
        matrixStack.popPose();
        this.renderTrunkHandle(vehicle, matrixStack, renderTypeBuffer, light);
    }

    @Override
    @Nullable
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.KAWASAKI_Z900.get()), SpecialModels.SMALL_FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.KAWASAKI_Z900.get()), parts, transforms);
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

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY_MODEL;
    }
}
