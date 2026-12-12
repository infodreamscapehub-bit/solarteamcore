package ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractLandVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleGeoRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.WheelValveClientRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.AmbulanceKinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.Dacia1310V2Kinematics;
import ro.solarstudios.flowcity.fvehicle.client.render.vehicle.ecars.Dacia_1310_v2_Renderer;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.fvehicle.compat.IvStandModel;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public class AmbulanceRenderer
extends AbstractLandVehicleRenderer<AmbulanceEntity> {
    private static final ResourceLocation BODY = AmbulanceRenderer.model("body");
    private static final ResourceLocation ELEMENTS = AmbulanceRenderer.model("elements");
    private static final ResourceLocation GLASS = AmbulanceRenderer.model("glass");
    private static final ResourceLocation WHEEL = AmbulanceRenderer.model("wheel");
    private static final ResourceLocation WHEEL_FLAT = AmbulanceRenderer.model("wheel_flat");
    private static final ResourceLocation WHEEL_RIM = AmbulanceRenderer.model("wheel_rim");
    private static final float MODEL_WHEEL_SCALE = 1.4f;
    private static final ResourceLocation STRETCHER = AmbulanceRenderer.model("stretcher");
    private static final ResourceLocation CLINIC = AmbulanceRenderer.model("clinic");
    private static final ResourceLocation CLINIC_LAMPS = AmbulanceRenderer.model("clinic_lamps");
    private static final ResourceLocation HEADLIGHTS = AmbulanceRenderer.model("headlights");
    private static final ResourceLocation BLUE_A = AmbulanceRenderer.model("blue_a");
    private static final ResourceLocation BLUE_B = AmbulanceRenderer.model("blue_b");
    private static final ResourceLocation DASH_BEACONS = AmbulanceRenderer.model("dash_beacons");
    private static final ResourceLocation DASH_SIREN = AmbulanceRenderer.model("dash_siren");
    private static final ResourceLocation PAINT = new ResourceLocation("fvehicle", "textures/entity/medical/ambulanta_body.png");
    private static final ResourceLocation TRIM = new ResourceLocation("fvehicle", "textures/entity/medical/ambulanta_elements.png");
    private static final ResourceLocation BEACON_GLOW_TEXTURE = new ResourceLocation("eutility", "textures/misc/stage_light_spot.png");
    private static final ResourceLocation HEADLIGHT_BEAM_TEXTURE = new ResourceLocation("eutility", "textures/misc/stage_light_beam.png");
    private static final float BEACON_CYCLE_TICKS = 12.0f;
    private static final List<Panel> PANELS = List.of(new Panel(AmbulanceControl.CAB_LEFT, "cab_left", true), new Panel(AmbulanceControl.CAB_RIGHT, "cab_right", true), new Panel(AmbulanceControl.SLIDER, "slider", true), new Panel(AmbulanceControl.REAR_LEFT, "rear_left", true), new Panel(AmbulanceControl.REAR_RIGHT, "rear_right", true), new Panel(AmbulanceControl.HOOD, "hood", false));
    private static final List<DrawerPart> DRAWERS = Arrays.stream(AmbulanceControl.values()).filter(AmbulanceControl::isDrawer).map(DrawerPart::new).toList();
    private final ItemStack factorySteeringWheel = new ItemStack((ItemLike)ModItems.VOLAN_URBAN.get());
    private final VehicleGeoRenderer<AmbulanceEntity> windows = new VehicleGeoRenderer<AmbulanceEntity>(){

        @Override
        public RenderType getRenderType(AmbulanceEntity van, ResourceLocation texture, MultiBufferSource buffers, float t) {
            return Dacia_1310_v2_Renderer.getGlassRenderType(texture);
        }

        @Override
        public void actuallyRender(PoseStack pose, AmbulanceEntity van, BakedGeoModel baked, RenderType type, MultiBufferSource buffers, VertexConsumer vertices, boolean rerender, float t, int light, int overlay, float red, float green, float blue, float alpha) {
            super.actuallyRender(pose, van, baked, type, buffers, vertices, rerender, t, light, overlay, red, green, blue, 0.56f);
        }
    };

    private static ResourceLocation model(String part) {
        return new ResourceLocation("fvehicle", "geo/medical/ambulanta_" + part + ".geo.json");
    }

    public AmbulanceRenderer(Supplier<VehicleProperties> properties) {
        super(properties);
    }

    @Override
    protected void render(@Nullable AmbulanceEntity van, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        pose.pushPose();
        pose.translate(0.0, this.getGeoTranslateY(), 0.0);
        this.draw(van, pose, buffers, BODY, PAINT, light, -1);
        this.draw(van, pose, buffers, ELEMENTS, TRIM, light, -1);
        this.renderSteeringWheel(van, RenderUtil.getModel(this.factorySteeringWheel), pose, buffers, light, t);
        boolean headlights = van != null && van.active(AmbulanceControl.HEADLIGHTS);
        float lampIntensity = 0.0f;
        if (van != null) {
            float rearDoor = Math.max(van.progress(AmbulanceControl.REAR_LEFT, t), van.progress(AmbulanceControl.REAR_RIGHT, t));
            lampIntensity = headlights ? 1.0f : Math.max(rearDoor, van.progress(AmbulanceControl.SLIDER, t));
        }
        int clinicLight = AmbulanceRenderer.interiorLight(light, lampIntensity, 12);
        this.draw(van, pose, buffers, CLINIC, TRIM, clinicLight, -1);
        for (DrawerPart drawer : DRAWERS) {
            pose.pushPose();
            AmbulanceRenderer.transform(van, drawer.control(), t, pose);
            this.draw(van, pose, buffers, drawer.geoModel(), TRIM, clinicLight, -1);
            pose.popPose();
        }
        if (van == null || !van.stretcherOut()) {
            this.draw(van, pose, buffers, STRETCHER, TRIM, clinicLight, -1);
        }
        if (van != null && van.isIvStandInstalled()) {
            float fillRatio;
            pose.pushPose();
            pose.translate(-0.4125f, 0.103125f, -1.05f);
            pose.mulPose(Axis.YP.rotationDegrees(80.0f));
            boolean hasBag = van.isIvStandHasBag();
            float f = fillRatio = hasBag ? (float)van.getIvStandBloodTicks() / 3600.0f : 0.0f;
            float sway = van.isIvStandTransfusing() || van.isMoving() ? (float)Math.sin(((float)van.tickCount + t) * 0.14f) * (van.isMoving() ? 0.055f : 0.015f) : 0.0f;
            IvStandModel.getInstance().renderStand(pose, buffers, clinicLight, OverlayTexture.NO_OVERLAY, hasBag, fillRatio, sway);
            pose.popPose();
        }
        this.draw(van, pose, buffers, CLINIC_LAMPS, TRIM, AmbulanceRenderer.interiorLight(light, lampIntensity, 15), -1);
        this.draw(van, pose, buffers, HEADLIGHTS, TRIM, headlights ? 0xF000F0 : light, headlights ? -1 : 0xA6A6A6);
        boolean flashing = van != null && van.active(AmbulanceControl.BEACONS);
        boolean siren = van != null && van.getSiren();
        this.draw(van, pose, buffers, DASH_BEACONS, TRIM, flashing ? 0xF000F0 : light, flashing ? -1 : 0x9A9A9A);
        this.draw(van, pose, buffers, DASH_SIREN, TRIM, siren ? 0xF000F0 : light, siren ? -1 : 0x9A9A9A);
        float beaconPhase = van == null ? 0.0f : (float)(van.level().getGameTime() % 12L) + t;
        float leftBeacon = flashing ? AmbulanceRenderer.beaconPulse(beaconPhase) : 0.0f;
        float rightBeacon = flashing ? AmbulanceRenderer.beaconPulse(beaconPhase + 6.0f) : 0.0f;
        this.drawBeacon(van, pose, buffers, BLUE_A, leftBeacon > 0.15f, light);
        this.drawBeacon(van, pose, buffers, BLUE_B, rightBeacon > 0.15f, light);
        for (Panel panel : PANELS) {
            pose.pushPose();
            AmbulanceRenderer.transform(van, panel, t, pose);
            this.draw(van, pose, buffers, panel.skin(), panel.control() == AmbulanceControl.HOOD ? PAINT : TRIM, light, -1);
            pose.popPose();
        }
        this.windows.render(van, pose, buffers, light, OverlayTexture.NO_OVERLAY, GLASS, TRIM, -1);
        for (Panel panel : PANELS) {
            if (panel.glazing() == null) continue;
            pose.pushPose();
            AmbulanceRenderer.transform(van, panel, t, pose);
            this.windows.render(van, pose, buffers, light, OverlayTexture.NO_OVERLAY, panel.glazing(), TRIM, -1);
            pose.popPose();
        }
        if (headlights) {
            AmbulanceRenderer.renderHeadlightEffects(van, pose, buffers);
        }
        if (flashing && (leftBeacon > 0.02f || rightBeacon > 0.02f)) {
            AmbulanceRenderer.renderBeaconEffects(van, pose, buffers, leftBeacon, rightBeacon);
        }
        pose.popPose();
    }

    public static float beaconPulse(float phase) {
        float p = (phase % 12.0f + 12.0f) % 12.0f;
        if (p < 2.0f) {
            return 1.0f;
        }
        if (p < 2.6f) {
            return 0.15f;
        }
        if (p < 4.6f) {
            return 1.0f;
        }
        if (p < 5.8f) {
            return 1.0f - (p - 4.6f) / 1.2f;
        }
        return 0.0f;
    }

    private static void renderBeaconEffects(AmbulanceEntity van, PoseStack pose, MultiBufferSource buffers, float leftIntensity, float rightIntensity) {
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive((ResourceLocation)BEACON_GLOW_TEXTURE));
        Matrix4f mat = pose.last().pose();
        Matrix3f norm = pose.last().normal();
        boolean renderGroundWash = !(van.getVehicle() instanceof EntityJack);
        float yGround = -((float)((double)van.getProperties().getWheelOffset() / 16.0)) + 0.018f;
        AmbulanceRenderer.renderBeaconSideEffects(glow, mat, norm, 1.0f, leftIntensity, renderGroundWash, yGround);
        AmbulanceRenderer.renderBeaconSideEffects(glow, mat, norm, -1.0f, rightIntensity, renderGroundWash, yGround);
    }

    private static void renderBeaconSideEffects(VertexConsumer glow, Matrix4f mat, Matrix3f norm, float side, float intensity, boolean renderGroundWash, float yGround) {
        if (intensity <= 0.02f) {
            return;
        }
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Z, side * 5.82f / 16.0f, 1.978125f, 0.91375f, 0.48f, 0.34f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Y, side * 5.82f / 16.0f, 2.04875f, 0.765625f, 0.5f, 0.36f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Z, side * 5.82f / 16.0f, 1.98875f, 0.6425f, 0.48f, 0.34f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.X, side * 10.95f / 16.0f, 1.98125f, 0.774375f, 0.32f, 0.32f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Z, side * 11.1f / 16.0f, 2.040625f, -2.285f, 0.36f, 0.32f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.X, side * 12.42f / 16.0f, 2.040625f, -2.19375f, 0.32f, 0.34f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Y, side * 11.1f / 16.0f, 2.0925f, -2.19375f, 0.34f, 0.34f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Z, side * 11.1f / 16.0f, 2.040625f, -2.11f, 0.32f, 0.28f, intensity);
        AmbulanceRenderer.drawHalo(glow, mat, norm, AxisDirection.Z, side * 3.62f / 16.0f, 0.3875f, 2.405f, 0.34f, 0.28f, intensity);
        if (renderGroundWash) {
            AmbulanceRenderer.drawGroundPool(glow, mat, norm, side * 1.35f, yGround, 1.45f, 1.85f, 2.2f, intensity, 0.34f, 0.24f);
            AmbulanceRenderer.drawGroundPool(glow, mat, norm, side * 1.25f, yGround, -2.3f, 1.65f, 1.9f, intensity, 0.3f, 0.2f);
        }
    }

    private static void renderHeadlightEffects(AmbulanceEntity van, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive((ResourceLocation)BEACON_GLOW_TEXTURE));
        Matrix4f mat = pose.last().pose();
        Matrix3f norm = pose.last().normal();
        boolean renderGroundWash = !(van.getVehicle() instanceof EntityJack);
        float yGround = -((float)((double)van.getProperties().getWheelOffset() / 16.0)) + 0.018f;
        for (float side : new float[]{-1.0f, 1.0f}) {
            AmbulanceRenderer.drawTintedHalo(glow, mat, norm, AxisDirection.Z, side * 9.95f / 16.0f, 0.434375f, 2.334375f, 0.34f, 0.22f, 0.48f, 0.68f, 1.0f, 0.94f, 0.8f, 1.0f, 0.98f, 0.94f);
            AmbulanceRenderer.drawTintedHalo(glow, mat, norm, AxisDirection.Z, side * 10.6f / 16.0f, 0.041875f, 2.303125f, 0.22f, 0.14f, 0.38f, 0.56f, 1.0f, 0.9f, 0.72f, 1.0f, 0.96f, 0.88f);
            AmbulanceRenderer.drawTintedHalo(glow, mat, norm, AxisDirection.Z, side * 12.8f / 16.0f, 0.615625f, -2.378125f, 0.18f, 0.22f, 0.34f, 0.52f, 0.95f, 0.16f, 0.14f, 1.0f, 0.45f, 0.4f);
            if (!renderGroundWash) continue;
            AmbulanceRenderer.drawTintedGroundPool(glow, mat, norm, side * 0.72f, yGround, 4.6f, 1.35f, 2.4f, 0.26f, 0.16f, 1.0f, 0.95f, 0.84f, 1.0f, 0.98f, 0.94f);
        }
        if (renderGroundWash) {
            AmbulanceRenderer.drawTintedGroundPool(glow, mat, norm, 0.0f, yGround + 0.001f, 6.5f, 2.25f, 2.95f, 0.2f, 0.11f, 1.0f, 0.95f, 0.84f, 1.0f, 0.98f, 0.94f);
        }
        VertexConsumer beam = buffers.getBuffer(RenderType.entityTranslucentEmissive((ResourceLocation)HEADLIGHT_BEAM_TEXTURE));
        float[] fArray = new float[]{-1.0f, 1.0f};
        int n = fArray.length;
        int n2 = 0;
        while (n2 < n) {
            float side = fArray[n2];
            pose.pushPose();
            pose.translate(side * 9.95f / 16.0f, 0.434375f, 2.346875f);
            pose.mulPose(Axis.XP.rotationDegrees(7.5f));
            AmbulanceRenderer.renderHeadlightCone(beam, pose.last().pose(), pose.last().normal());
            pose.popPose();
            ++n2;
        }
        return;
    }

    private static void renderHeadlightCone(VertexConsumer beam, Matrix4f mat, Matrix3f norm) {
        float beamLength = 6.8f;
        float rNear = 0.15f;
        float rFar = 1.05f;
        float alphaNear = 0.2f;
        float alphaFar = 0.0f;
        float r = 1.0f;
        float g = 0.96f;
        float b = 0.86f;
        int segments = 8;
        int i = 0;
        while (true) {
            if (i >= segments) {
                float coreAlpha = 0.13f;
                AmbulanceRenderer.addDoubleGradientQuad(beam, mat, norm, -rNear, 0.0f, 0.0f, rNear, 0.0f, 0.0f, rFar, 0.0f, beamLength, -rFar, 0.0f, beamLength, r, g, b, coreAlpha, 0.0f, 0.0f, 1.0f, 0.0f);
                AmbulanceRenderer.addDoubleGradientQuad(beam, mat, norm, 0.0f, -rNear, 0.0f, 0.0f, rNear, 0.0f, 0.0f, rFar, beamLength, 0.0f, -rFar, beamLength, r, g, b, coreAlpha, 0.0f, 1.0f, 0.0f, 0.0f);
                return;
            }
            float a0 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            float a1 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            float x0N = (float)Math.cos(a0) * rNear;
            float y0N = (float)Math.sin(a0) * rNear;
            float x1N = (float)Math.cos(a1) * rNear;
            float y1N = (float)Math.sin(a1) * rNear;
            float x0F = (float)Math.cos(a0) * rFar;
            float y0F = (float)Math.sin(a0) * rFar;
            float x1F = (float)Math.cos(a1) * rFar;
            float y1F = (float)Math.sin(a1) * rFar;
            AmbulanceRenderer.addDoubleGradientQuad(beam, mat, norm, x0N, y0N, 0.0f, x1N, y1N, 0.0f, x1F, y1F, beamLength, x0F, y0F, beamLength, r, g, b, alphaNear, alphaFar, 0.0f, 1.0f, 0.0f);
            ++i;
        }
    }

    private static void drawHalo(VertexConsumer glow, Matrix4f mat, Matrix3f norm, AxisDirection axis, float cx, float cy, float cz, float ra, float rb, float intensity) {
        float outerAlpha = (axis == AxisDirection.Y ? 0.54f : 0.56f) * intensity;
        float coreAlpha = (axis == AxisDirection.Y ? 0.7f : 0.72f) * intensity;
        AmbulanceRenderer.drawTintedHalo(glow, mat, norm, axis, cx, cy, cz, ra, rb, outerAlpha, coreAlpha, 0.12f, 0.45f, 1.0f, 0.68f, 0.9f, 1.0f);
    }

    private static void drawTintedHalo(VertexConsumer glow, Matrix4f mat, Matrix3f norm, AxisDirection axis, float cx, float cy, float cz, float ra, float rb, float outerAlpha, float coreAlpha, float outR, float outG, float outB, float coreR, float coreG, float coreB) {
        AmbulanceRenderer.drawAxisQuad(glow, mat, norm, axis, cx, cy, cz, ra, rb, outR, outG, outB, outerAlpha);
        AmbulanceRenderer.drawAxisQuad(glow, mat, norm, axis, cx, cy, cz, ra * 0.46f, rb * 0.46f, coreR, coreG, coreB, coreAlpha);
    }

    private static void drawAxisQuad(VertexConsumer glow, Matrix4f mat, Matrix3f norm, AxisDirection axis, float cx, float cy, float cz, float ra, float rb, float r, float g, float b, float a) {
        switch (axis) {
            case Z: {
                AmbulanceRenderer.addDoubleQuad(glow, mat, norm, cx - ra, cy - rb, cz, cx + ra, cy - rb, cz, cx + ra, cy + rb, cz, cx - ra, cy + rb, cz, r, g, b, a, 0.0f, 0.0f, 1.0f);
                break;
            }
            case X: {
                AmbulanceRenderer.addDoubleQuad(glow, mat, norm, cx, cy - ra, cz - rb, cx, cy - ra, cz + rb, cx, cy + ra, cz + rb, cx, cy + ra, cz - rb, r, g, b, a, 1.0f, 0.0f, 0.0f);
                break;
            }
            case Y: {
                AmbulanceRenderer.addDoubleQuad(glow, mat, norm, cx - ra, cy, cz - rb, cx + ra, cy, cz - rb, cx + ra, cy, cz + rb, cx - ra, cy, cz + rb, r, g, b, a, 0.0f, 1.0f, 0.0f);
                break;
            }
        }
    }

    private static void drawGroundPool(VertexConsumer glow, Matrix4f mat, Matrix3f norm, float cx, float cy, float cz, float rx, float rz, float intensity, float outerAlpha, float innerAlpha) {
        AmbulanceRenderer.drawTintedGroundPool(glow, mat, norm, cx, cy, cz, rx, rz, outerAlpha * intensity, innerAlpha * intensity, 0.12f, 0.46f, 1.0f, 0.48f, 0.8f, 1.0f);
    }

    private static void drawTintedGroundPool(VertexConsumer glow, Matrix4f mat, Matrix3f norm, float cx, float cy, float cz, float rx, float rz, float outerAlpha, float innerAlpha, float outR, float outG, float outB, float inR, float inG, float inB) {
        AmbulanceRenderer.drawAxisQuad(glow, mat, norm, AxisDirection.Y, cx, cy, cz, rx, rz, outR, outG, outB, outerAlpha);
        AmbulanceRenderer.drawAxisQuad(glow, mat, norm, AxisDirection.Y, cx, cy + 0.002f, cz, rx * 0.48f, rz * 0.48f, inR, inG, inB, innerAlpha);
    }

    private static void addDoubleQuad(VertexConsumer consumer, Matrix4f mat, Matrix3f norm, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float a, float nx, float ny, float nz) {
        AmbulanceRenderer.addDoubleGradientQuad(consumer, mat, norm, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, a, a, nx, ny, nz);
    }

    private static void addDoubleGradientQuad(VertexConsumer consumer, Matrix4f mat, Matrix3f norm, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float aNear, float aFar, float nx, float ny, float nz) {
        AmbulanceRenderer.addGradientQuad(consumer, mat, norm, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, aNear, aFar, nx, ny, nz);
        AmbulanceRenderer.addGradientQuad(consumer, mat, norm, x4, y4, z4, x3, y3, z3, x2, y2, z2, x1, y1, z1, r, g, b, aFar, aNear, -nx, -ny, -nz);
    }

    private static void addGradientQuad(VertexConsumer consumer, Matrix4f mat, Matrix3f norm, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float aNear, float aFar, float nx, float ny, float nz) {
        consumer.vertex(mat, x1, y1, z1).color(r, g, b, aNear).uv(0.0f, 0.0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x2, y2, z2).color(r, g, b, aNear).uv(1.0f, 0.0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x3, y3, z3).color(r, g, b, aFar).uv(1.0f, 1.0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x4, y4, z4).color(r, g, b, aFar).uv(0.0f, 1.0f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(norm, nx, ny, nz).endVertex();
    }

    private static int interiorLight(int ambient, float intensity, int blockLevel) {
        return LightTexture.pack((int)Math.max(LightTexture.block((int)ambient), Math.round(intensity * (float)blockLevel)), (int)LightTexture.sky((int)ambient));
    }

    private static void transform(@Nullable AmbulanceEntity van, Panel panel, float t, PoseStack pose) {
        AmbulanceRenderer.transform(van, panel.control(), t, pose);
    }

    private static void transform(@Nullable AmbulanceEntity van, AmbulanceControl control, float t, PoseStack pose) {
        if (van == null) {
            return;
        }
        float progress = van.progress(control, t);
        if (progress == 0.0f) {
            return;
        }
        Matrix4f motion = control.motion(progress);
        pose.mulPoseMatrix(motion);
        pose.last().normal().mul((Matrix3fc)new Matrix3f((Matrix4fc)motion));
    }

    private void drawBeacon(AmbulanceEntity van, PoseStack pose, MultiBufferSource buffers, ResourceLocation pass, boolean lit, int light) {
        this.draw(van, pose, buffers, pass, TRIM, lit ? 0xF000F0 : light, lit ? -1 : 3431351);
    }

    private void draw(AmbulanceEntity van, PoseStack pose, MultiBufferSource buffers, ResourceLocation model, ResourceLocation texture, int light, int color) {
        this.GEO_RENDERER.render(van, pose, buffers, light, OverlayTexture.NO_OVERLAY, model, texture, color);
    }

    @Override
    protected int wheelSideOffset(Wheel wheel) {
        return -super.wheelSideOffset(wheel);
    }

    @Override
    protected void renderWheel(@Nullable AmbulanceEntity van, Wheel wheel, ItemStack stack, BakedModel baked, float t, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!stack.is((Item)ModItems.STANDARD_WHEEL.get())) {
            super.renderWheel(van, wheel, stack, baked, t, pose, buffers, light);
            return;
        }
        boolean left = wheel.getSide() == Wheel.Side.LEFT;
        double track = wheel.getOffsetX() + wheel.getWidth() * wheel.getScaleX() / 2.0f;
        pose.pushPose();
        pose.translate((left ? track : -track) / 16.0, (double)(wheel.getOffsetY() / 16.0f), (double)(wheel.getOffsetZ() / 16.0f));
        if (van != null && wheel.getPosition() == Wheel.Position.FRONT) {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp((float)t, (float)van.prevWheelAngle, (float)van.wheelAngle)));
        }
        this.renderAlloyWheel(van, wheel, 0, t, pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected boolean renderDamagedHub(@Nullable AmbulanceEntity van, Wheel wheel, PoseStack pose, MultiBufferSource buffers, float t, int light) {
        if (van == null) {
            return false;
        }
        int slot = van.getProperties().getWheels().indexOf(wheel);
        if (!van.getWheelStack(slot).is((Item)ModItems.STANDARD_WHEEL.get())) {
            return super.renderDamagedHub(van, wheel, pose, buffers, t, light);
        }
        int damage = van.getWheelDamageState(slot);
        if (damage == 0) {
            return false;
        }
        pose.pushPose();
        this.renderAlloyWheel(van, wheel, damage, t, pose, buffers, light);
        pose.popPose();
        return true;
    }

    private void renderAlloyWheel(@Nullable AmbulanceEntity van, Wheel wheel, int damage, float t, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean left;
        boolean bl = left = wheel.getSide() == Wheel.Side.LEFT;
        if (!left) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        float rimScaleX = wheel.getScaleX() / 1.4f;
        float rimScaleY = wheel.getScaleY() / 1.4f;
        float rimScaleZ = wheel.getScaleZ() / 1.4f;
        pose.scale(rimScaleX, rimScaleY, rimScaleZ);
        if (damage != 0) {
            pose.translate(0.0, -0.08671874999999996, 0.0);
            this.draw(van, pose, buffers, WHEEL_FLAT, TRIM, light, -1);
        }
        if (van != null && van.isMoving()) {
            pose.mulPose(Axis.XP.rotationDegrees((float)(left ? -1 : 1) * wheel.getWheelRotation(van, t)));
        }
        this.draw(van, pose, buffers, damage == 0 ? WHEEL : WHEEL_RIM, TRIM, light, -1);
        if (van != null && damage != 0) {
            int slot = van.getProperties().getWheels().indexOf(wheel);
            float bodyScale = (float)van.getProperties().getBodyPosition().getScale();
            WheelValveClientRenderer.renderInCurrentRimFrame(van, slot, WheelValveAnchor.RimProfile.AMBULANTA_ALLOY, 1, rimScaleX * bodyScale, rimScaleY * bodyScale, rimScaleZ * bodyScale, pose, buffers, light, t);
        }
    }

    @Override
    public void applyPlayerModel(AmbulanceEntity van, Player player, PlayerModel<AbstractClientPlayer> model, float t) {
        AbstractClientPlayer client;
        int seat = van.getSeatTracker().getSeatIndex(player.getUUID());
        if (seat < 0) {
            return;
        }
        boolean slim = player instanceof AbstractClientPlayer && "slim".equals((client = (AbstractClientPlayer)player).getModelName());
        float steering = Mth.lerp((float)t, (float)van.prevRenderWheelAngle, (float)van.renderWheelAngle);
        float speed = Mth.lerp((float)t, (float)van.prevCurrentSpeed, (float)van.currentSpeed) / Math.max(1.0f, van.getMaxSpeed());
        float turn = Mth.lerp((float)t, (float)van.prevTurnAngle, (float)van.turnAngle) / 45.0f;
        Dacia1310V2Kinematics.RiderPose pose = AmbulanceKinematics.pose(seat, slim, steering, speed, turn);
        if (seat == AmbulanceControl.STRETCHER.seatIndex()) {
            model.head.xRot = 0.0f;
            model.head.yRot = Mth.clamp((float)model.head.yRot, (float)-0.18f, (float)0.18f);
        } else if (seat == AmbulanceControl.ATTENDANT.seatIndex()) {
            model.head.xRot = Mth.clamp((float)model.head.xRot, (float)-0.1f, (float)0.45f);
            model.head.yRot = Mth.clamp((float)model.head.yRot, (float)-1.0f, (float)1.0f);
        }
        Dacia_1310_v2_Renderer.applyPoseToPlayerModel(model, pose);
    }

    @Override
    public void applyPlayerRender(AmbulanceEntity van, Player player, float t, PoseStack pose) {
        if (van.getSeatTracker().getSeatIndex(player.getUUID()) == AmbulanceControl.STRETCHER.seatIndex()) {
            pose.mulPose(Axis.XP.rotationDegrees(-90.0f));
        }
    }

    @Override
    public EntityRayTracer.IRayTraceTransforms getRayTraceTransforms() {
        return (tracer, transforms, parts) -> {
            EntityRayTracer.createFuelPartTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.AMBULANTA.get()), SpecialModels.FUEL_DOOR_CLOSED, parts, transforms);
            EntityRayTracer.createKeyPortTransforms((EntityType<? extends VehicleEntity>)((EntityType)ModEntities.AMBULANTA.get()), parts, transforms);
        };
    }

    @Override
    public ResourceLocation getGeoModelLocation() {
        return BODY;
    }

    @Override
    public double getGeoTranslateY() {
        return -0.5;
    }

    private record DrawerPart(AmbulanceControl control, ResourceLocation geoModel) {
        DrawerPart(AmbulanceControl control) {
            this(control, AmbulanceRenderer.model(control.drawerModelPart()));
        }
    }

    private record Panel(AmbulanceControl control, ResourceLocation skin, @Nullable ResourceLocation glazing) {
        Panel(AmbulanceControl control, String name, boolean window) {
            this(control, AmbulanceRenderer.model(name), window ? AmbulanceRenderer.model(name + "_glass") : null);
        }
    }

    private static enum AxisDirection {
        X,
        Y,
        Z;

    }

    @Override
    protected String jsonBodyId() {
        return "ambulanta";
    }
}
