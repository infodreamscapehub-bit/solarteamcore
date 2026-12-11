package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.common.VehicleRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;


/** Inregistrarea entitatilor-vehicul FlowCity (in registrul nostru, ca sa nu depindem de al lui). */
public final class FcVehicles {
    private FcVehicles() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, VehiclesInit.NS);

    public static final RegistryObject<EntityType<LoganPdEntity>> LOGAN_PD = vehicle("loganpd", LoganPdEntity::new, 1.5F, 1.3F);

    public static final RegistryObject<EntityType<SasVanEntity>> SAS_VAN = vehicle("sasvan", SasVanEntity::new, 1.7F, 2.0F);

    public static final RegistryObject<EntityType<CityVehicleEntity>> AMBULANCE = vehicle("ambulance", CityVehicleEntity::new, 1.7F, 1.8F);
    public static final RegistryObject<EntityType<CityVehicleEntity>> POLICE_CAR = vehicle("police_car", CityVehicleEntity::new, 1.6F, 1.5F);
    public static final RegistryObject<EntityType<CityVehicleEntity>> TAXI = vehicle("taxi", CityVehicleEntity::new, 1.6F, 1.5F);
    public static final RegistryObject<EntityType<CityVehicleEntity>> CITY_SEDAN = vehicle("city_sedan", CityVehicleEntity::new, 1.6F, 1.5F);
    public static final RegistryObject<EntityType<CityVehicleEntity>> FIRE_TRUCK = vehicle("fire_truck", CityVehicleEntity::new, 1.8F, 2.1F);

    /** Masinile importate (RYL: tools/import_ryl.py, EGK: tools/import_egk.py): id -> tip de entitate, toate cu CityVehicleEntity. */
    public static final java.util.Map<String, RegistryObject<EntityType<CityVehicleEntity>>> RYL = new java.util.LinkedHashMap<>();

    static {
        for (RylCatalog.Entry e : RylCatalog.CARS) RYL.put(e.id, vehicle(e.id, CityVehicleEntity::new, e.width, e.height));
        for (RylCatalog.Entry e : EgkCatalog.CARS) RYL.put(e.id, vehicle(e.id, CityVehicleEntity::new, e.width, e.height));
    }

    private static <T extends com.mrcrayfish.vehicle.entity.VehicleEntity> RegistryObject<EntityType<T>> vehicle(
        String name, EntityType.EntityFactory<T> factory, float w, float h) {
        ResourceLocation id = new ResourceLocation(VehiclesInit.NS, name);
        RegistryObject<EntityType<T>> ro = ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC)
            .sized(w, h).setTrackingRange(256).setUpdateInterval(1).fireImmune().setShouldReceiveVelocityUpdates(true).build(id.toString()));
        // le spunem modului "vehicle" ca exista (proprietati, catalog); entitatea o ia din registrul nostru
        VehicleRegistry.registerVehicle(new VehicleRegistry.Entry<>(id, ro));
        return ro;
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
