package ro.solarstudios.flowcity.egk.utility.medical.client;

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

public class MedkitDefibModel
extends net.minecraft.client.model.Model {
    public static final ResourceLocation GEO_LOCATION = new ResourceLocation("eutility", "geo/entity/medkit_defib.geo.json");
    private static final ResourceLocation[] TIER_TEXTURES = new ResourceLocation[]{new ResourceLocation("eutility", "textures/entity/medkit_defib_1.png"), new ResourceLocation("eutility", "textures/entity/medkit_defib_2.png"), new ResourceLocation("eutility", "textures/entity/medkit_defib_3.png"), new ResourceLocation("eutility", "textures/entity/medkit_defib_4.png")};
    public static final Vec3 LEAD_RED_PORT_LOCAL = new Vec3(-0.09625, 0.06, 0.11125);
    public static final Vec3 LEAD_CYAN_PORT_LOCAL = new Vec3(-0.035, 0.06, 0.11125);
    public static final Vec3 DOCKED_PAD_RED_LOCAL = new Vec3(0.105, 0.0675, 0.0);
    public static final Vec3 DOCKED_PAD_CYAN_LOCAL = new Vec3(0.03625, 0.0675, 0.0);
    private static final float MAX_LID_OPEN_RAD = (float)Math.toRadians(108.0);
    private final BakedGeoModel bakedModel;
    private final GeoBone chassis;
    private final GeoBone lid;
    private final GeoBone ekgIdle;
    private final GeoBone ekgActive;
    private final GeoBone ekgShock;
    private final GeoBone coiledCables;
    private final GeoBone dockedPads;
    private final GeoBone suctionPadRed;
    private final GeoBone suctionPadBlue;
    private final GeckoMeshRenderer meshRenderer = new GeckoMeshRenderer();
    private final DummyAnimatable dummyAnimatable = new DummyAnimatable();

    public MedkitDefibModel() {
        super(RenderType::entityCutoutNoCull);
        this.bakedModel = MedkitDefibModel.loadAndBakeGeoModel();
        this.chassis = this.requireBone("chassis");
        this.lid = this.requireBone("lid");
        this.ekgIdle = this.requireBone("ekg_idle");
        this.ekgActive = this.requireBone("ekg_active");
        this.ekgShock = this.requireBone("ekg_shock");
        this.coiledCables = this.requireBone("coiled_cables");
        this.dockedPads = this.requireBone("docked_pads");
        this.suctionPadRed = this.requireBone("suction_pad_red");
        this.suctionPadBlue = this.requireBone("suction_pad_blue");
    }

    public static ResourceLocation getTextureForTier(int tier) {
        return TIER_TEXTURES[Mth.clamp((int)(tier - 1), (int)0, (int)(TIER_TEXTURES.length - 1))];
    }

    private GeoBone requireBone(String name) {
        return (GeoBone)this.bakedModel.getBone(name).orElseThrow(() -> new IllegalStateException("Missing required MedkitDefib GeoBone: " + name));
    }

    private static BakedGeoModel loadAndBakeGeoModel() {
        BakedGeoModel bakedGeoModel;
        block9: {
            VehiclePolyMeshModelFactory.ensureRegistered((String)"eutility");
            InputStream stream = MedkitDefibModel.openGeoStream();
            try {
                if (stream == null) {
                    throw new IllegalStateException("Missing MedkitDefib geo model resource: " + String.valueOf(GEO_LOCATION));
                }
                Model raw = (Model)JsonUtil.GEO_GSON.fromJson((Reader)new InputStreamReader(stream, StandardCharsets.UTF_8), Model.class);
                BakedModelFactory factory = BakedModelFactory.getForNamespace((String)"eutility");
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
                    throw new IllegalStateException("Failed to bake MedkitDefib GeckoLib model", e);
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
        return MedkitDefibModel.class.getResourceAsStream("/assets/" + GEO_LOCATION.getNamespace() + "/" + GEO_LOCATION.getPath());
    }

    public BakedGeoModel getBakedModel() {
        return this.bakedModel;
    }

    public void renderKit(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float lidProgress, boolean active, boolean shockFlash, boolean cablesDetached) {
        float lidT = Mth.clamp((float)lidProgress, (float)0.0f, (float)1.0f);
        this.lid.setRotX(-MAX_LID_OPEN_RAD * lidT);
        this.ekgIdle.setHidden(active || shockFlash);
        this.ekgActive.setHidden(!active || shockFlash);
        this.ekgShock.setHidden(!shockFlash);
        this.coiledCables.setHidden(cablesDetached);
        this.dockedPads.setHidden(cablesDetached);
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, this.chassis, buffer, packedLight, packedOverlay);
    }

    public void renderSuctionPad(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, boolean redPad) {
        GeoBone bone = redPad ? this.suctionPadRed : this.suctionPadBlue;
        this.meshRenderer.renderSubtree(poseStack, this.dummyAnimatable, bone, buffer, packedLight, packedOverlay);
    }

    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.renderKit(poseStack, buffer, packedLight, packedOverlay, 0.0f, false, false, false);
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
            return TIER_TEXTURES[3];
        }

        public ResourceLocation getAnimationResource(DummyAnimatable animatable) {
            return GEO_LOCATION;
        }
    }
}
