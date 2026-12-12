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

public class MotorcycleKickstandModel
extends net.minecraft.client.model.Model {
    public static final ResourceLocation GEO_LOCATION = new ResourceLocation("fvehicle", "geo/item/motorcycle_kickstand.geo.json");
    public static final ResourceLocation TEXTURE_LOCATION = new ResourceLocation("fvehicle", "textures/entity/motorcycle_kickstand.png");
    public static final float DEPLOY_ROT_X_DEG = -108.0f;
    public static final float DEPLOY_ROT_Y_DEG = 10.0f;
    public static final float DEPLOY_ROT_Z_DEG = 24.0f;
    private static MotorcycleKickstandModel instance;
    private final BakedGeoModel bakedModel;
    private final GeoBone mountCbr;
    private final GeoBone armCbr;
    private final GeoBone mountZ900;
    private final GeoBone armZ900;
    private final GeckoMeshRenderer meshRenderer = new GeckoMeshRenderer();
    private final DummyAnimatable dummyAnimatable = new DummyAnimatable();

    public MotorcycleKickstandModel() {
        super(RenderType::entityCutoutNoCull);
        this.bakedModel = MotorcycleKickstandModel.loadAndBakeGeoModel();
        this.mountCbr = this.requireBone("kickstand_mount_cbr");
        this.armCbr = this.requireBone("kickstand_arm_cbr");
        this.mountZ900 = this.requireBone("kickstand_mount_z900");
        this.armZ900 = this.requireBone("kickstand_arm_z900");
    }

    public static MotorcycleKickstandModel getInstance() {
        if (instance == null) {
            instance = new MotorcycleKickstandModel();
        }
        return instance;
    }

    public BakedGeoModel getBakedModel() {
        return this.bakedModel;
    }

    private GeoBone requireBone(String name) {
        return (GeoBone)this.bakedModel.getBone(name).orElseThrow(() -> new IllegalStateException("Missing MotorcycleKickstand GeoBone: " + name));
    }

    private static BakedGeoModel loadAndBakeGeoModel() {
        VehiclePolyMeshModelFactory.ensureRegistered();
        try (InputStream stream = MotorcycleKickstandModel.openGeoStream();){
            if (stream == null) {
                throw new IllegalStateException("Missing kickstand geo model resource: " + String.valueOf(GEO_LOCATION));
            }
            Model raw = (Model)JsonUtil.GEO_GSON.fromJson((Reader)new InputStreamReader(stream, StandardCharsets.UTF_8), Model.class);
            BakedModelFactory factory = BakedModelFactory.getForNamespace((String)"fvehicle");
            BakedGeoModel bakedGeoModel = factory.constructGeoModel(GeometryTree.fromModel((Model)raw));
            return bakedGeoModel;
        }
        catch (Exception e) {
            throw new IllegalStateException("Failed to bake MotorcycleKickstand GeckoLib model", e);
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
        return MotorcycleKickstandModel.class.getResourceAsStream("/assets/" + GEO_LOCATION.getNamespace() + "/" + GEO_LOCATION.getPath());
    }

    public void renderKickstand(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, boolean isZ900, float deployProgress) {
        GeoBone mountBone = isZ900 ? this.mountZ900 : this.mountCbr;
        GeoBone armBone = isZ900 ? this.armZ900 : this.armCbr;
        float deploy = Mth.clamp((float)deployProgress, (float)0.0f, (float)1.0f);
        armBone.setRotX((float)Math.toRadians(-108.0f * deploy));
        armBone.setRotY((float)Math.toRadians(10.0f * deploy));
        armBone.setRotZ((float)Math.toRadians(24.0f * deploy));
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TEXTURE_LOCATION));
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, mountBone, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        armBone.setRotX(0.0f);
        armBone.setRotY(0.0f);
        armBone.setRotZ(0.0f);
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.mountCbr, buffer, packedLight, packedOverlay);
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
