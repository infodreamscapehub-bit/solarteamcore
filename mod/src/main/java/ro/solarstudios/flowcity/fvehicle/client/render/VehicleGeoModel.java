package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.util.VehicleAssetHelper;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.model.GeoModel;

public class VehicleGeoModel<T extends VehicleEntity>
extends GeoModel<T> {
    private static final List<VehicleGeoModel<?>> INSTANCES = new ArrayList();
    private ResourceLocation manualModel = null;
    private ResourceLocation manualTexture = null;
    private ResourceLocation manualAnimation = null;
    private final Map<String, ResourceLocation> modelCache = new HashMap<String, ResourceLocation>();
    private final Map<String, ResourceLocation> textureCache = new HashMap<String, ResourceLocation>();
    private final Map<String, ResourceLocation> animationCache = new HashMap<String, ResourceLocation>();

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public VehicleGeoModel() {
        List<VehicleGeoModel<?>> list = INSTANCES;
        synchronized (list) {
            INSTANCES.add(this);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void clearAllCaches() {
        List<VehicleGeoModel<?>> list = INSTANCES;
        synchronized (list) {
            Iterator<VehicleGeoModel<?>> iterator = INSTANCES.iterator();
            while (iterator.hasNext()) {
                VehicleGeoModel<?> model = iterator.next();
                model.modelCache.clear();
                model.textureCache.clear();
                model.animationCache.clear();
            }
            return;
        }
    }

    public void setManualResources(@Nullable ResourceLocation model, @Nullable ResourceLocation texture, @Nullable ResourceLocation animation) {
        this.manualModel = model;
        this.manualTexture = texture;
        this.manualAnimation = animation;
    }

    private String getAutoPrefix(T animatable) {
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(animatable.getType());
        return VehicleAssetHelper.getPathPrefix(entityId.getPath());
    }

    public ResourceLocation getModelResource(T animatable) {
        if (this.manualModel != null) {
            return this.manualModel;
        }
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(animatable.getType());
        if (entityId == null) {
            return new ResourceLocation("fvehicle", "geo/empty.geo.json");
        }
        String cacheKey = entityId.toString();
        return this.modelCache.computeIfAbsent(cacheKey, key -> {
            String prefix = this.getAutoPrefix(animatable);
            return new ResourceLocation(entityId.getNamespace(), "geo/" + prefix + entityId.getPath() + "_body.geo.json");
        });
    }

    public ResourceLocation getTextureResource(T animatable) {
        if (this.manualTexture != null) {
            return this.manualTexture;
        }
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(animatable.getType());
        if (entityId == null) {
            return new ResourceLocation("fvehicle", "textures/entity/empty.png");
        }
        String cacheKey = entityId.toString();
        return this.textureCache.computeIfAbsent(cacheKey, key -> {
            String prefix = this.getAutoPrefix(animatable);
            return new ResourceLocation(entityId.getNamespace(), "textures/entity/" + prefix + entityId.getPath() + "_body.png");
        });
    }

    public ResourceLocation getAnimationResource(T animatable) {
        if (this.manualAnimation != null) {
            return this.manualAnimation;
        }
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(animatable.getType());
        if (entityId == null) {
            return new ResourceLocation("fvehicle", "animations/empty.animation.json");
        }
        String cacheKey = entityId.toString();
        return this.animationCache.computeIfAbsent(cacheKey, key -> {
            String prefix = this.getAutoPrefix(animatable);
            return new ResourceLocation(entityId.getNamespace(), "animations/" + prefix + entityId.getPath() + "_body.animation.json");
        });
    }
}
