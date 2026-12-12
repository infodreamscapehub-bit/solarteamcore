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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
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

public class MotorcyclePaddockStandModel
extends net.minecraft.client.model.Model {
    public static final ResourceLocation GEO_LOCATION = new ResourceLocation("fvehicle", "geo/item/motorcycle_paddock_stands.geo.json");
    public static final ResourceLocation TEXTURE_LOCATION = new ResourceLocation("fvehicle", "textures/entity/motorcycle_paddock_stands.png");
    public static final float MAX_LEVER_ANGLE_DEG = 34.0f;
    public static final float STAND_LIFT_BLOCKS = 0.115625f;
    private static MotorcyclePaddockStandModel instance;
    private final BakedGeoModel bakedModel;
    private final GeoBone rearStandCbr;
    private final GeoBone frontStandCbr;
    private final GeoBone rearStandZ900;
    private final GeoBone frontStandZ900;
    private final GeckoMeshRenderer meshRenderer = new GeckoMeshRenderer();
    private final DummyAnimatable dummyAnimatable = new DummyAnimatable();

    public MotorcyclePaddockStandModel() {
        super(RenderType::entityCutoutNoCull);
        this.bakedModel = MotorcyclePaddockStandModel.loadAndBakeGeoModel();
        this.rearStandCbr = this.requireBone("rear_stand_cbr");
        this.frontStandCbr = this.requireBone("front_stand_cbr");
        this.rearStandZ900 = this.requireBone("rear_stand_z900");
        this.frontStandZ900 = this.requireBone("front_stand_z900");
    }

    public static MotorcyclePaddockStandModel getInstance() {
        if (instance == null) {
            instance = new MotorcyclePaddockStandModel();
        }
        return instance;
    }

    private GeoBone requireBone(String name) {
        return (GeoBone)this.bakedModel.getBone(name).orElseThrow(() -> new IllegalStateException("Missing MotorcyclePaddockStand GeoBone: " + name));
    }

    private static BakedGeoModel loadAndBakeGeoModel() {
        VehiclePolyMeshModelFactory.ensureRegistered();
        try (InputStream stream = MotorcyclePaddockStandModel.openGeoStream();){
            if (stream == null) {
                throw new IllegalStateException("Missing paddock stand geo model resource: " + String.valueOf(GEO_LOCATION));
            }
            Model raw = (Model)JsonUtil.GEO_GSON.fromJson((Reader)new InputStreamReader(stream, StandardCharsets.UTF_8), Model.class);
            BakedModelFactory factory = BakedModelFactory.getForNamespace((String)"fvehicle");
            BakedGeoModel bakedGeoModel = factory.constructGeoModel(GeometryTree.fromModel((Model)raw));
            return bakedGeoModel;
        }
        catch (Exception e) {
            throw new IllegalStateException("Failed to bake MotorcyclePaddockStand GeckoLib model", e);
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
        return MotorcyclePaddockStandModel.class.getResourceAsStream("/assets/" + GEO_LOCATION.getNamespace() + "/" + GEO_LOCATION.getPath());
    }

    public BakedGeoModel getBakedModel() {
        return this.bakedModel;
    }

    public void renderStand(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, boolean isZ900, boolean isFront, float leverProgress, float slideZBlocks) {
        GeoBone bone = isZ900 ? (isFront ? this.frontStandZ900 : this.rearStandZ900) : (isFront ? this.frontStandCbr : this.rearStandCbr);
        float clampedLever = Mth.clamp((float)leverProgress, (float)0.0f, (float)1.0f);
        float tiltDeg = (isFront ? -34.0f : 34.0f) * clampedLever;
        bone.setRotX((float)Math.toRadians(tiltDeg));
        bone.setRotY(0.0f);
        bone.setRotZ(0.0f);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TEXTURE_LOCATION));
        poseStack.pushPose();
        if (Math.abs(slideZBlocks) > 1.0E-5f) {
            poseStack.translate(0.0, 0.0, (double)slideZBlocks);
        }
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, bone, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        bone.setRotX(0.0f);
    }

    public void renderItemPair(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        this.rearStandCbr.setRotX(0.0f);
        this.frontStandCbr.setRotX(0.0f);
        poseStack.pushPose();
        poseStack.translate(-0.34, 0.0, 1.05);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.rearStandCbr, buffer, packedLight, packedOverlay);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.34, 0.0, -1.05);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.frontStandCbr, buffer, packedLight, packedOverlay);
        poseStack.popPose();
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.renderItemPair(poseStack, buffer, packedLight, packedOverlay);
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
            return TEXTURE_LOCATION;
        }

        public ResourceLocation getAnimationResource(DummyAnimatable animatable) {
            return null;
        }
    }
}
