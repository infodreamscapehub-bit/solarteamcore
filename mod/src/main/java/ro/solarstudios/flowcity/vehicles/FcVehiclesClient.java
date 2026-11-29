package ro.solarstudios.flowcity.vehicles;

import com.mrcrayfish.vehicle.client.model.ComponentModel;
import com.mrcrayfish.vehicle.client.render.VehicleRenderRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import ro.solarstudios.flowcity.FlowCity;

/** Partea de client: modelele (ComponentModel) si randarea vehiculelor FlowCity. */
public final class FcVehiclesClient {
    private FcVehiclesClient() {}

    private static ComponentModel model(String path) {
        return new ComponentModel(new ResourceLocation(FlowCity.MODID, path));
    }

    public static final ComponentModel LOGAN_BODY = model("vehicle/loganpd/body");
    public static final ComponentModel LOGAN_LIGHTS_A = model("vehicle/loganpd/lights_a");
    public static final ComponentModel LOGAN_LIGHTS_B = model("vehicle/loganpd/lights_b");
    public static final ComponentModel LOGAN_HEADLIGHTS = model("vehicle/loganpd/headlights");

    public static void register(IEventBus bus) {
        bus.addListener(FcVehiclesClient::onModels);
        bus.addListener(FcVehiclesClient::onRenderers);
    }

    private static void onModels(ModelEvent.RegisterAdditional e) {
        for (ComponentModel m : new ComponentModel[] {LOGAN_BODY, LOGAN_LIGHTS_A, LOGAN_LIGHTS_B, LOGAN_HEADLIGHTS}) e.register(m.getModelLocation());
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        com.mrcrayfish.vehicle.util.VehicleUtil.registerVehicleRenderer(e, FcVehicles.LOGAN_PD.get(), LoganPdRenderer::new);
    }
}
