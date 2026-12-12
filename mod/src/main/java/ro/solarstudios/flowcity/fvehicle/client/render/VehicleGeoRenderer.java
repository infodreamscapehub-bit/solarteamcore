package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.render.VehicleGeoModel;
import ro.solarstudios.flowcity.fvehicle.client.render.VehiclePolyMeshModelFactory;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.GeckoLib;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class VehicleGeoRenderer<T extends VehicleEntity>
implements GeoRenderer<T> {
    private static final Set<ResourceLocation> LOGGED_ERRORS;
    private final VehicleGeoModel<T> model = new VehicleGeoModel();
    private T animatable;

    public VehicleGeoModel<T> getGeoModel() {
        return this.model;
    }

    public T getAnimatable() {
        return this.animatable;
    }

    public ResourceLocation getTextureLocation(T animatable) {
        return this.model.getTextureResource(animatable);
    }

    public void setManualResources(@Nullable ResourceLocation model, @Nullable ResourceLocation bodyTexture, @Nullable ResourceLocation animation) {
        this.model.setManualResources(model, bodyTexture, animation);
    }

    public boolean hasBakedModel(@Nullable ResourceLocation modelResource) {
        if (modelResource != null && GeckoLib.hasInitialized) {
            return GeckoLibCache.getBakedModels().containsKey(modelResource);
        }
        return false;
    }

    public boolean render(T animatable, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        return this.render(animatable, poseStack, bufferSource, packedLight, packedOverlay, null, null, null);
    }

    public boolean render(T animatable, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay, @Nullable ResourceLocation modelOverride, @Nullable ResourceLocation textureOverride, @Nullable Integer colorOverride) {
        try {
            this.animatable = animatable;
            ResourceLocation modelResource = modelOverride != null ? modelOverride : this.model.getModelResource(animatable);
            BakedGeoModel bakedModel = this.model.getBakedModel(modelResource);
            if (bakedModel == null) {
                if (LOGGED_ERRORS.add(modelResource)) {
                    eVehicle.LOGGER.error("GeckoLib Model null for: " + String.valueOf(modelResource));
                }
                return false;
            }
            ResourceLocation texture = textureOverride != null ? textureOverride : this.getTextureLocation(animatable);
            RenderType renderType = this.getRenderType(animatable, texture, bufferSource, 0.0f);
            VertexConsumer buffer = bufferSource.getBuffer(renderType);
            int color = colorOverride != null ? colorOverride : (animatable != null ? ((VehicleEntity)(animatable)).getColor() : -1);
            float red = (float)(color >> 16 & 0xFF) / 255.0f;
            float green = (float)(color >> 8 & 0xFF) / 255.0f;
            float blue = (float)(color & 0xFF) / 255.0f;
            if (color == -1) {
                red = 1.0f;
                green = 1.0f;
                blue = 1.0f;
            }
            this.actuallyRender(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, false, 0.0f, packedLight, packedOverlay, red, green, blue, 1.0f);
            return true;
        }
        catch (Exception e) {
            ResourceLocation typeId;
            ResourceLocation resourceLocation = typeId = animatable != null ? ForgeRegistries.ENTITY_TYPES.getKey(animatable.getType()) : modelOverride;
            if (typeId != null && LOGGED_ERRORS.add(typeId)) {
                String desc = animatable != null ? animatable.getType().getDescriptionId() : String.valueOf(typeId);
                eVehicle.LOGGER.error("Critical fail rendering GeckoLib model for " + desc, (Throwable)e);
            }
            return false;
        }
    }

    public void actuallyRender(PoseStack poseStack, T animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull((ResourceLocation)texture);
    }

    public void fireCompileRenderLayersEvent() {
    }

    public boolean addRenderLayer(GeoRenderLayer<T> renderLayer) {
        return false;
    }

    public void updateAnimatedTextureFrame(T animatable) {
    }

    public boolean firePreRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
        return true;
    }

    public void firePostRenderEvent(PoseStack poseStack, BakedGeoModel model, MultiBufferSource bufferSource, float partialTick, int packedLight) {
    }

    public long getInstanceId(T animatable) {
        return animatable.getId();
    }

    static {
        VehiclePolyMeshModelFactory.ensureRegistered();
        LOGGED_ERRORS = ConcurrentHashMap.newKeySet();
    }
}
