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
        return new ComponentModel(new ResourceLocation(FlowCityVehicles.MODID, path));
    }

    public static final ComponentModel LOGAN_BODY = model("vehicle/loganpd/body");
    public static final ComponentModel LOGAN_LIGHTS_A = model("vehicle/loganpd/lights_a");
    public static final ComponentModel LOGAN_LIGHTS_B = model("vehicle/loganpd/lights_b");
    public static final ComponentModel LOGAN_HEADLIGHTS = model("vehicle/loganpd/headlights");

    public static final ComponentModel SAS_BODY = model("vehicle/sasvan/body");
    public static final ComponentModel SAS_LIGHTS_A = model("vehicle/sasvan/lights_a");
    public static final ComponentModel SAS_LIGHTS_B = model("vehicle/sasvan/lights_b");
    public static final ComponentModel SAS_HEADLIGHTS = model("vehicle/sasvan/headlights");

    public static final ComponentModel AMB_BODY = model("vehicle/ambulanta/body");
    public static final ComponentModel AMB_LIGHTS_A = model("vehicle/ambulanta/lights_a");
    public static final ComponentModel AMB_LIGHTS_B = model("vehicle/ambulanta/lights_b");
    public static final ComponentModel AMB_HEADLIGHTS = model("vehicle/ambulanta/headlights");

    public static void register(IEventBus bus) {
        bus.addListener(FcVehiclesClient::onModels);
        bus.addListener(FcVehiclesClient::onRenderers);
    }

    private static void onModels(ModelEvent.RegisterAdditional e) {
        for (ComponentModel m : new ComponentModel[] {LOGAN_BODY, LOGAN_LIGHTS_A, LOGAN_LIGHTS_B, LOGAN_HEADLIGHTS,
            SAS_BODY, SAS_LIGHTS_A, SAS_LIGHTS_B, SAS_HEADLIGHTS,
            AMB_BODY, AMB_LIGHTS_A, AMB_LIGHTS_B, AMB_HEADLIGHTS}) e.register(m.getModelLocation());
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.LOGAN_PD.get(), LoganPdRenderer::new);
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.SAS_VAN.get(), SasVanRenderer::new);
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.AMBULANTA.get(), AmbulantaRenderer::new);
    }
}
