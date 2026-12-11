package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.client.model.ComponentModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;


/** Partea de client: modelele (ComponentModel) si randarea vehiculelor FlowCity. */
public final class FcVehiclesClient {
    private FcVehiclesClient() {}

    private static ComponentModel model(String path) {
        return new ComponentModel(new ResourceLocation(VehiclesInit.NS, path));
    }

    public static final ComponentModel LOGAN_BODY = model("vehicle/loganpd/body");
    public static final ComponentModel LOGAN_LIGHTS_A = model("vehicle/loganpd/lights_a");
    public static final ComponentModel LOGAN_LIGHTS_B = model("vehicle/loganpd/lights_b");
    public static final ComponentModel LOGAN_HEADLIGHTS = model("vehicle/loganpd/headlights");

    public static final ComponentModel SAS_BODY = model("vehicle/sasvan/body");
    public static final ComponentModel SAS_LIGHTS_A = model("vehicle/sasvan/lights_a");
    public static final ComponentModel SAS_LIGHTS_B = model("vehicle/sasvan/lights_b");
    public static final ComponentModel SAS_HEADLIGHTS = model("vehicle/sasvan/headlights");

    public static final ComponentModel AMBULANCE_BODY = model("vehicle/ambulance/body");
    public static final ComponentModel POLICE_BODY = model("vehicle/police_car/body");
    public static final ComponentModel TAXI_BODY = model("vehicle/taxi/body");
    public static final ComponentModel SEDAN_BODY = model("vehicle/city_sedan/body");
    public static final ComponentModel FIRE_BODY = model("vehicle/fire_truck/body");

    /** Caroseriile masinilor RYL: un singur model unit (caroserie + usi + capota + portbagaj). */
    public static final java.util.Map<String, ComponentModel> RYL_BODIES = new java.util.LinkedHashMap<>();

    static {
        for (RylCatalog.Entry e : RylCatalog.CARS) RYL_BODIES.put(e.id, model("vehicle/ryl/" + e.id));
        for (RylCatalog.Entry e : EgkCatalog.CARS) RYL_BODIES.put(e.id, model("vehicle/egk/" + e.id));
    }

    public static void register(IEventBus bus) {
        bus.addListener(FcVehiclesClient::onModels);
        bus.addListener(FcVehiclesClient::onRenderers);
    }

    private static void onModels(ModelEvent.RegisterAdditional e) {
        for (ComponentModel m : new ComponentModel[] {LOGAN_BODY, LOGAN_LIGHTS_A, LOGAN_LIGHTS_B, LOGAN_HEADLIGHTS,
            SAS_BODY, SAS_LIGHTS_A, SAS_LIGHTS_B, SAS_HEADLIGHTS,
            AMBULANCE_BODY, POLICE_BODY, TAXI_BODY, SEDAN_BODY, FIRE_BODY}) e.register(m.getModelLocation());
        for (ComponentModel m : RYL_BODIES.values()) e.register(m.getModelLocation());
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.LOGAN_PD.get(), LoganPdRenderer::new);
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.SAS_VAN.get(), SasVanRenderer::new);
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.AMBULANCE.get(), t -> new CityVehicleRenderer(t, AMBULANCE_BODY));
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.POLICE_CAR.get(), t -> new CityVehicleRenderer(t, POLICE_BODY));
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.TAXI.get(), t -> new CityVehicleRenderer(t, TAXI_BODY));
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.CITY_SEDAN.get(), t -> new CityVehicleRenderer(t, SEDAN_BODY));
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.FIRE_TRUCK.get(), t -> new CityVehicleRenderer(t, FIRE_BODY));
        FcVehicles.RYL.forEach((id, type) -> {
            ComponentModel body = RYL_BODIES.get(id);
            com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, type.get(), t -> new CityVehicleRenderer(t, body));
        });
    }
}
