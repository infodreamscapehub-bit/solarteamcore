package ro.solarstudios.flowcity.fvehicle.common;

import ro.solarstudios.flowcity.fvehicle.entity.IEngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;
import org.apache.commons.lang3.tuple.Pair;

public class VehicleRegistry {
    private static final Set<RegistryObject<EntityType<? extends VehicleEntity>>> REGISTERED_VEHICLES = new HashSet<RegistryObject<EntityType<? extends VehicleEntity>>>();
    private static final Map<ResourceLocation, IEngineType> ID_TO_ENGINE_TYPE = new HashMap<ResourceLocation, IEngineType>();
    private static final Map<Pair<IEngineType, IEngineTier>, EngineItem> PAIR_TO_ENGINE_ITEM = new HashMap<Pair<IEngineType, IEngineTier>, EngineItem>();

    public static synchronized void registerVehicleType(RegistryObject<EntityType<? extends VehicleEntity>> entityType) {
        REGISTERED_VEHICLES.add(entityType);
    }

    public static Set<RegistryObject<EntityType<? extends VehicleEntity>>> getRegisteredVehicleTypes() {
        return REGISTERED_VEHICLES;
    }

    public static synchronized void registerEngine(IEngineType type, IEngineTier tier, EngineItem item) {
        Pair pair = Pair.of(type, tier);
        if (PAIR_TO_ENGINE_ITEM.containsKey(pair)) {
            throw new IllegalArgumentException("The given engine type/tier pair is already registered!");
        }
        PAIR_TO_ENGINE_ITEM.put((Pair<IEngineType, IEngineTier>)pair, item);
        ID_TO_ENGINE_TYPE.put(type.getId(), type);
    }

    @Nullable
    public static IEngineType getEngineTypeFromId(ResourceLocation id) {
        return ID_TO_ENGINE_TYPE.get(id);
    }

    @Nullable
    public static EngineItem getEngineItem(IEngineType type, IEngineTier tier) {
        return PAIR_TO_ENGINE_ITEM.get(Pair.of(type, tier));
    }
}
