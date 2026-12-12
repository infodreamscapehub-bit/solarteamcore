package ro.solarstudios.flowcity.fvehicle.flowcars;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.util.VehicleUtil;

/**
 * Masinile FlowCity pe fVehicle: cele RYL si cele din pachetul FlowCity (fostul addon pe MrCrayfish).
 * Masinile EGK vechi (Duster, Logan, Golf 3, ...) exista deja ca vehicule fVehicle native.
 * Modele: assets/fvehicle/models/vehicle/flow/<id>.json, proprietati: assets/fvehicle/vehicles/<id>.json.
 */
public final class FlowCars {
    private FlowCars() {}

    /** Datele unei masini: putere (aproximativ ca la MrCrayfish), rezervor, sirena, girofaruri separate. */
    public static final class Spec {
        public final String id;
        public final float power;
        public final float tank;
        public final boolean siren;
        public final boolean lights;
        public RegistryObject<EntityType<FlowCarEntity>> type;

        Spec(String id, float power, float tank, boolean siren, boolean lights) {
            this.id = id;
            this.power = power;
            this.tank = tank;
            this.siren = siren;
            this.lights = lights;
        }
    }

    private static final List<Spec> ALL = new ArrayList<>();
    private static final Map<String, Spec> BY_ID = new HashMap<>();

    private static void car(String id, float width, float height, float power, float tank, boolean siren, boolean lights) {
        Spec s = new Spec(id, power, tank, siren, lights);
        s.type = VehicleUtil.createEntityType(ModEntities.REGISTER, id, FlowCarEntity::new, width, height);
        ALL.add(s);
        BY_ID.put(id, s);
    }

    static {
        car("supramk4", 1.84F, 1.28F, 24.0F, 20000.0F, false, false);
        car("rs7", 1.58F, 1.31F, 21.0F, 22000.0F, false, false);
        car("w140", 1.7F, 1.28F, 16.0F, 25000.0F, false, false);
        car("sclass", 1.66F, 1.27F, 16.0F, 25000.0F, false, false);
        car("bmwe36", 1.72F, 1.3F, 16.0F, 25000.0F, false, false);
        car("bmwm2", 1.83F, 1.35F, 21.0F, 22000.0F, false, false);
        car("bmwm2pd", 1.81F, 1.41F, 19.0F, 25000.0F, true, false);
        car("challenger", 1.87F, 1.13F, 21.0F, 22000.0F, false, false);
        car("dacia1310", 1.65F, 1.3F, 11.0F, 20000.0F, false, false);
        car("golf", 1.77F, 1.52F, 16.0F, 25000.0F, false, false);
        car("gtrr34", 1.83F, 1.21F, 21.0F, 22000.0F, false, false);
        car("nissan_gtr", 1.58F, 1.25F, 21.0F, 22000.0F, false, false);
        car("silvia", 1.77F, 1.3F, 21.0F, 22000.0F, false, false);
        car("lexuspd", 1.68F, 1.42F, 19.0F, 25000.0F, true, false);
        car("loganpd_r", 1.61F, 1.5F, 19.0F, 25000.0F, true, false);
        car("taxi_r", 1.77F, 1.35F, 16.0F, 25000.0F, false, false);
        car("mrbean", 1.6F, 1.37F, 11.0F, 20000.0F, false, false);
        car("trawk", 1.74F, 1.58F, 18.0F, 30000.0F, false, false);
        car("riot", 1.7F, 1.61F, 12.0F, 35000.0F, true, false);
        car("police", 1.56F, 1.48F, 19.0F, 25000.0F, true, false);
        car("sport", 1.69F, 1.4F, 24.0F, 20000.0F, false, false);
        car("mysterymachine", 2.02F, 1.88F, 12.0F, 35000.0F, false, false);
        car("roaderd", 2.27F, 2.51F, 15.0F, 30000.0F, false, false);
        car("roaderp", 2.27F, 2.51F, 15.0F, 30000.0F, false, false);
        car("roaders", 2.27F, 2.51F, 15.0F, 30000.0F, false, false);
        car("loganpd", 1.5F, 1.3F, 17.0F, 20000.0F, true, true);
        car("sasvan", 1.7F, 2.0F, 14.0F, 30000.0F, true, true);
        car("ambulance", 1.85F, 2.1F, 14.0F, 32000.0F, true, true);
        car("police_car", 1.6F, 1.5F, 17.0F, 20000.0F, true, false);
        car("taxi", 1.6F, 1.5F, 13.0F, 20000.0F, false, false);
        car("city_sedan", 1.6F, 1.5F, 14.0F, 20000.0F, false, false);
        car("fire_truck", 1.8F, 2.1F, 11.0F, 40000.0F, true, false);
    }

    /** Incarca clasa (si inregistrarile) inainte de inregistrarea entitatilor fVehicle. */
    public static void init() {}

    public static List<Spec> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static Spec get(String id) {
        return BY_ID.get(id);
    }
}
