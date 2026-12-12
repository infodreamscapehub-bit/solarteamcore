package ro.solarstudios.flowcity.fvehicle.client.model;

import ro.solarstudios.flowcity.fvehicle.client.render.VehiclePolyMeshModelFactory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.JsonUtil;

public class TireRepairKitModel
extends net.minecraft.client.model.Model {
    public static final ResourceLocation GEO_LOCATION = new ResourceLocation("fvehicle", "geo/item/tire_repair_kit.geo.json");
    public static final ResourceLocation TEXTURE_ENTITY = new ResourceLocation("fvehicle", "textures/entity/tire_repair_kit.png");
    public static final ResourceLocation TEXTURE_ITEM = new ResourceLocation("fvehicle", "textures/item/tire_repair_kit.png");
    public static final float WORLD_SCALE = 0.0625f;
    public static final Vec3 HOSE_PORT_LOCAL = new Vec3(0.03375, 0.05875, 0.11375);
    public static final Vec3 DOCKED_PLUG_LOCAL = new Vec3(0.03375, 0.115625, 0.1025);
    private static final float MAX_DOOR_OPEN_RAD = (float)Math.toRadians(108.0);
    private static final float GAUGE_ZERO_DEG = 125.0f;
    private static final float GAUGE_SWEEP_DEG = -250.0f;
    private final BakedGeoModel bakedModel;
    private final GeoBone chassis;
    private final GeoBone compartmentDoor;
    private final GeoBone gaugeNeedle;
    private final GeoBone ledIdle;
    private final GeoBone ledActive;
    private final GeoBone coiledHose;
    private final GeoBone dockedPlug;
    private final GeoBone[] stripBones;
    private final GeoBone plug;
    private final GeoBone valve;
    private final GeoBone valveCap;
    private final GeckoMeshRenderer meshRenderer = new GeckoMeshRenderer();
    private final DummyAnimatable dummyAnimatable = new DummyAnimatable();

    public TireRepairKitModel() {
        super(RenderType::entityCutoutNoCull);
        this.bakedModel = TireRepairKitModel.loadAndBakeGeoModel();
        this.chassis = this.requireBone("chassis");
        this.compartmentDoor = this.requireBone("compartment_door");
        this.gaugeNeedle = this.requireBone("gauge_needle");
        this.ledIdle = this.requireBone("led_idle");
        this.ledActive = this.requireBone("led_active");
        this.coiledHose = this.requireBone("coiled_hose");
        this.dockedPlug = this.requireBone("docked_plug");
        this.stripBones = new GeoBone[]{this.requireBone("strip_1"), this.requireBone("strip_2"), this.requireBone("strip_3"), this.requireBone("strip_4")};
        this.plug = this.requireBone("plug");
        this.valve = this.requireBone("valve");
        this.valveCap = this.requireBone("valve_cap");
    }

    private GeoBone requireBone(String name) {
        return (GeoBone)this.bakedModel.getBone(name).orElseThrow(() -> new IllegalStateException("Missing required TireRepairKit GeoBone: " + name));
    }

    private static BakedGeoModel loadAndBakeGeoModel() {
        VehiclePolyMeshModelFactory.ensureRegistered();
        try (InputStream stream = TireRepairKitModel.openGeoStream();){
            if (stream == null) {
                throw new IllegalStateException("Missing TireRepairKit geo model resource: " + String.valueOf(GEO_LOCATION));
            }
            Model raw = (Model)JsonUtil.GEO_GSON.fromJson((Reader)new InputStreamReader(stream, StandardCharsets.UTF_8), Model.class);
            BakedModelFactory factory = BakedModelFactory.getForNamespace((String)"fvehicle");
            BakedGeoModel bakedGeoModel = factory.constructGeoModel(GeometryTree.fromModel((Model)raw));
            return bakedGeoModel;
        }
        catch (Exception e) {
            throw new IllegalStateException("Failed to bake TireRepairKit GeckoLib model", e);
        }
    }

    @Nullable
    private static InputStream openGeoStream() {
        try {
            Optional res;
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getResourceManager() != null && (res = mc.getResourceManager().getResource(GEO_LOCATION)).isPresent()) {
                return ((Resource)res.get()).open();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return TireRepairKitModel.class.getResourceAsStream("/assets/" + GEO_LOCATION.getNamespace() + "/" + GEO_LOCATION.getPath());
    }

    public BakedGeoModel getBakedModel() {
        return this.bakedModel;
    }

    public void renderCase(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float doorProgress) {
        this.renderCompressor(poseStack, buffer, packedLight, packedOverlay, doorProgress, 0.0f, false, false, 4, 0.0f);
    }

    public void renderCompressor(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float doorProgress, float inflateProgress, boolean inflating, boolean hoseDetached, int remainingUses, float animTicks) {
        float doorT = Mth.clamp((float)doorProgress, (float)0.0f, (float)1.0f);
        float infT = Mth.clamp((float)inflateProgress, (float)0.0f, (float)1.0f);
        this.compartmentDoor.setRotY(MAX_DOOR_OPEN_RAD * doorT);
        float needleDeg = 125.0f + -250.0f * infT;
        if (inflating) {
            needleDeg += Mth.sin((float)(animTicks * 1.9f)) * 2.5f;
        }
        this.gaugeNeedle.setRotZ((float)Math.toRadians(needleDeg));
        this.ledIdle.setHidden(inflating);
        this.ledActive.setHidden(!inflating);
        this.coiledHose.setHidden(hoseDetached);
        this.dockedPlug.setHidden(hoseDetached);
        int clampedUses = Mth.clamp((int)remainingUses, (int)0, (int)this.stripBones.length);
        int i = 0;
        while (true) {
            if (i >= this.stripBones.length) {
                this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.chassis, buffer, packedLight, packedOverlay);
                return;
            }
            this.stripBones[i].setHidden(clampedUses <= i);
            ++i;
        }
    }

    public void renderPlug(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.plug, buffer, packedLight, packedOverlay);
    }

    public void renderValve(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, boolean capVisible) {
        this.valveCap.setHidden(!capVisible);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.valve, buffer, packedLight, packedOverlay);
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.renderCase(poseStack, buffer, packedLight, packedOverlay, 0.0f);
    }

    private static final class GeckoMeshRenderer
    implements GeoRenderer<DummyAnimatable> {
        private final DummyGeoModel dummyModel = new DummyGeoModel();
        private DummyAnimatable animatable;

        private GeckoMeshRenderer() {
        }

        void renderSubtree(PoseStack poseStack, DummyAnimatable anim, GeoBone rootBone, VertexConsumer buffer, int packedLight, int packedOverlay) {
            this.animatable = anim;
            this.renderRecursively(poseStack, anim, rootBone, null, null, buffer, false, 0.0f, packedLight, packedOverlay, 1.0f, 1.0f, 1.0f, 1.0f);
        }

        public GeoModel<DummyAnimatable> getGeoModel() {
            return this.dummyModel;
        }

        public DummyAnimatable getAnimatable() {
            return this.animatable;
        }

        public List<GeoRenderLayer<DummyAnimatable>> getRenderLayers() {
            return List.of();
        }

        public void fireCompileRenderLayersEvent() {
        }

        public boolean firePreRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
            return true;
        }

        public void firePostRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
        }

        public void updateAnimatedTextureFrame(DummyAnimatable animatable) {
        }
    }

    private static final class DummyAnimatable
    implements GeoAnimatable {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache((GeoAnimatable)this);

        private DummyAnimatable() {
        }

        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return this.cache;
        }

        public double getTick(Object object) {
            return 0.0;
        }
    }

    private static final class DummyGeoModel
    extends GeoModel<DummyAnimatable> {
        private DummyGeoModel() {
        }

        public ResourceLocation getModelResource(DummyAnimatable animatable) {
            return GEO_LOCATION;
        }

        public ResourceLocation getTextureResource(DummyAnimatable animatable) {
            return TEXTURE_ENTITY;
        }

        public ResourceLocation getAnimationResource(DummyAnimatable animatable) {
            return GEO_LOCATION;
        }
    }
}
