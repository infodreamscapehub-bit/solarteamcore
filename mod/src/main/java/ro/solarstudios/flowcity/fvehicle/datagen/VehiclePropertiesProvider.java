package ro.solarstudios.flowcity.fvehicle.datagen;

import ro.solarstudios.flowcity.fvehicle.datagen.VehiclePropertiesGen;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class VehiclePropertiesProvider
implements DataProvider {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Gson GSON = new GsonBuilder().registerTypeAdapter(VehicleProperties.class, new VehicleProperties.Serializer()).create();
    private static volatile Map<ResourceLocation, VehicleProperties> IN_CODE_DEFAULTS = null;
    private final PackOutput.PathProvider pathProvider;
    private final Map<ResourceLocation, VehicleProperties> vehiclePropertiesMap = new HashMap<ResourceLocation, VehicleProperties>();
    private Map<ResourceLocation, VehicleProperties> runtimeTargetMap = null;

    protected VehiclePropertiesProvider() {
        this.pathProvider = null;
    }

    protected VehiclePropertiesProvider(PackOutput generator) {
        this.pathProvider = generator != null ? generator.createPathProvider(PackOutput.Target.RESOURCE_PACK, "vehicles") : null;
    }

    protected final void add(EntityType<? extends VehicleEntity> type, VehicleProperties.Builder builder) {
        ResourceLocation key;
        if (type != null && (key = ForgeRegistries.ENTITY_TYPES.getKey(type)) != null) {
            this.add(key, builder);
        }
    }

    protected final void add(ResourceLocation id, VehicleProperties.Builder builder) {
        if (id != null && builder != null) {
            this.vehiclePropertiesMap.put(id, builder.build(false));
            if (this.runtimeTargetMap != null) {
                this.runtimeTargetMap.put(id, builder.build(true));
            }
        }
    }

    public synchronized void populateRuntimeDefaults(Map<ResourceLocation, VehicleProperties> targetMap) {
        this.runtimeTargetMap = targetMap;
        this.vehiclePropertiesMap.clear();
        this.registerProperties();
        this.runtimeTargetMap = null;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @Nullable
    public static VehicleProperties getInCodeDefault(ResourceLocation id) {
        if (id == null) {
            return null;
        }
        if (IN_CODE_DEFAULTS != null) return IN_CODE_DEFAULTS.get(id);
        Class<VehiclePropertiesProvider> clazz = VehiclePropertiesProvider.class;
        synchronized (VehiclePropertiesProvider.class) {
            if (IN_CODE_DEFAULTS != null) return IN_CODE_DEFAULTS.get(id);
            HashMap<ResourceLocation, VehicleProperties> map = new HashMap<ResourceLocation, VehicleProperties>();
            try {
                VehiclePropertiesGen gen = new VehiclePropertiesGen();
                gen.populateRuntimeDefaults(map);
                LOGGER.info("Successfully loaded {} in-code default vehicle properties", map.size());
            }
            catch (Throwable t) {
                LOGGER.error("Failed to load in-code default vehicle properties", t);
            }
            IN_CODE_DEFAULTS = map;
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return IN_CODE_DEFAULTS.get(id);
        }
    }

    protected abstract void registerProperties();

    public CompletableFuture<?> run(CachedOutput cache) {
        this.vehiclePropertiesMap.clear();
        this.registerProperties();
        ArrayList futures = new ArrayList();
        this.vehiclePropertiesMap.forEach((id, properties) -> futures.add(DataProvider.saveStable((CachedOutput)cache, (JsonElement)GSON.toJsonTree(properties), (Path)this.pathProvider.json(id))));
        return CompletableFuture.allOf((CompletableFuture[])futures.toArray(CompletableFuture[]::new));
    }

    @Nonnull
    public String getName() {
        return "VehicleProperties";
    }
}
