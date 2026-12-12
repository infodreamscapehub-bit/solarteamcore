package ro.solarstudios.flowcity.fvehicle.flowcars;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.client.init.ModBlockEntityRenderers;

/** Client: modelele (caroserie + girofaruri) si randarea masinilor FlowCity pe fVehicle. */
@Mod.EventBusSubscriber(modid="fvehicle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FlowCarsClient {
    private FlowCarsClient() {}

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional e) {
        for (FlowCars.Spec s : FlowCars.all()) {
            e.register(FlowCarRenderer.bodyModel(s.id));
            if (s.lights) {
                e.register(new ResourceLocation("fvehicle", "vehicle/flow/" + s.id + "_lights_a"));
                e.register(new ResourceLocation("fvehicle", "vehicle/flow/" + s.id + "_lights_b"));
            }
        }
        for (String id : SportBodies.IDS) e.register(SportBodies.location(id));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (FlowCars.Spec s : FlowCars.all()) {
            ModBlockEntityRenderers.registerVehicleRenderer(e, s.type.get(), props -> new FlowCarRenderer(s, props));
        }
    }
}
