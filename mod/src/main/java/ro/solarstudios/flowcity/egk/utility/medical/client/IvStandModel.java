package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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

public class IvStandModel
extends net.minecraft.client.model.Model {
    public static final ResourceLocation GEO_LOCATION = new ResourceLocation("egk", "geo/item/trepied_transfuzii.geo.json");
    public static final ResourceLocation TEXTURE_LOCATION = new ResourceLocation("egk", "textures/entity/trepied_transfuzii.png");
    private static final float BAG_HOOK_X = 0.234375f;
    private static final float BAG_HOOK_Y = 1.34375f;
    private static IvStandModel instance;
    private final BakedGeoModel bakedModel;
    private final GeoBone standBase;
    private final GeoBone standPole;
    private final GeoBone bloodFill;
    private final GeoBone bloodLabel;
    private final GeoBone bloodPouch;
    private final GeoBone dripFluid;
    private final GeoBone dripGlass;
    private final GeoBone ivTube;
    private final GeckoMeshRenderer meshRenderer = new GeckoMeshRenderer();
    private final DummyAnimatable dummyAnimatable = new DummyAnimatable();

    public IvStandModel() {
        super(RenderType::entityCutoutNoCull);
        this.bakedModel = IvStandModel.loadAndBakeGeoModel();
        this.standBase = this.requireBone("stand_base");
        this.standPole = this.requireBone("stand_pole");
        this.bloodFill = this.requireBone("blood_fill");
        this.bloodLabel = this.requireBone("blood_label");
        this.bloodPouch = this.requireBone("blood_pouch");
        this.dripFluid = this.requireBone("drip_fluid");
        this.dripGlass = this.requireBone("drip_glass");
        this.ivTube = this.requireBone("iv_tube");
    }

    public static IvStandModel getInstance() {
        if (instance == null) {
            instance = new IvStandModel();
        }
        return instance;
    }

    public BakedGeoModel getBakedModel() {
        return this.bakedModel;
    }

    private GeoBone requireBone(String name) {
        return (GeoBone)this.bakedModel.getBone(name).orElseThrow(() -> new IllegalStateException("Missing IvStand GeoBone: " + name));
    }

    private static BakedGeoModel loadAndBakeGeoModel() {
        BakedGeoModel bakedGeoModel;
        block9: {
            InputStream stream = IvStandModel.openGeoStream();
            try {
                if (stream == null) {
                    throw new IllegalStateException("Missing IV stand geo model resource: " + String.valueOf(GEO_LOCATION));
                }
                Model raw = (Model)JsonUtil.GEO_GSON.fromJson((Reader)new InputStreamReader(stream, StandardCharsets.UTF_8), Model.class);
                BakedModelFactory factory = BakedModelFactory.getForNamespace((String)"egk");
                bakedGeoModel = factory.constructGeoModel(GeometryTree.fromModel((Model)raw));
                if (stream == null) break block9;
            }
            catch (Throwable throwable) {
                try {
                    if (stream != null) {
                        try {
                            stream.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (Exception e) {
                    throw new IllegalStateException("Failed to bake IvStand GeckoLib model", e);
                }
            }
            try {
                stream.close();
            } catch (java.io.IOException ignored) {
            }
        }
        return bakedGeoModel;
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
        return IvStandModel.class.getResourceAsStream("/assets/" + GEO_LOCATION.getNamespace() + "/" + GEO_LOCATION.getPath());
    }

    public void renderStand(PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay, boolean hasBag, float fillRatio, float swayRad) {
        VertexConsumer cutoutVc = buffers.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TEXTURE_LOCATION));
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.standBase, cutoutVc, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.standPole, cutoutVc, packedLight, packedOverlay);
        if (!hasBag) {
            return;
        }
        float clampedFill = Mth.clamp((float)fillRatio, (float)0.0f, (float)1.0f);
        this.bloodFill.setScaleY(0.08f + 0.92f * clampedFill);
        poseStack.pushPose();
        if (Math.abs(swayRad) > 1.0E-4f) {
            poseStack.translate(0.234375f, 1.34375f, 0.0f);
            poseStack.mulPose(Axis.ZP.rotation(swayRad));
            poseStack.translate(-0.234375f, -1.34375f, 0.0f);
        }
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.bloodFill, cutoutVc, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.bloodLabel, cutoutVc, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.dripFluid, cutoutVc, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.ivTube, cutoutVc, packedLight, packedOverlay);
        VertexConsumer translucentVc = buffers.getBuffer(RenderType.entityTranslucent((ResourceLocation)TEXTURE_LOCATION));
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.bloodPouch, translucentVc, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.dripGlass, translucentVc, packedLight, packedOverlay);
        poseStack.popPose();
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.standBase, buffer, packedLight, packedOverlay);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.standPole, buffer, packedLight, packedOverlay);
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
