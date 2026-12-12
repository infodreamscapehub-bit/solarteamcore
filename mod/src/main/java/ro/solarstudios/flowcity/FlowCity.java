package ro.solarstudios.flowcity;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.client.ClientInit;
import ro.solarstudios.flowcity.net.Bridge;

/**
 * FlowCityCore - SolarStudios (Forge 1.20.1). Modul pentru serverul FlowCity (Arclight/Mohist 1.20.1).
 * Trebuie pus si pe server (Arclight), altfel clientul pierde itemele din registry. Pachetele ajung la pluginul
 * Bukkit pe canalul flowcity:bridge.
 */
@Mod(FlowCity.MODID)
public class FlowCity {
    public static final String MODID = "flowcitycore";

    public FlowCity() {
        ro.solarstudios.flowcity.content.ModContent.register();
        // harta + GPS (portata din modul EGK)
        ro.solarstudios.flowcity.maps.EMaps.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        // sisteme portate din EGK core (usi de garaj, ...)
        ro.solarstudios.flowcity.egk.EgkInit.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        // fVehicle: modul de vehicule al FlowCity (din eVehicle / MrCrayfish Vehicle, GPL v3)
        ro.solarstudios.flowcity.fvehicle.eVehicle.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        // vehiculele (fostul addon FlowCityVehicles): doar cu modul "vehicle" instalat
        if (net.minecraftforge.fml.ModList.get().isLoaded("vehicle")) {
            ro.solarstudios.flowcity.vehicles.VehiclesInit.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        }
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, ro.solarstudios.flowcity.gear.TacConfig.SPEC, "flowcity-vests.toml");
        ro.solarstudios.flowcity.cars.CarsNet.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ro.solarstudios.flowcity.cars.CarsServer.Events());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ro.solarstudios.flowcity.cars.FuelPumps.PumpEvents());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ro.solarstudios.flowcity.cars.Chargers.ChargerEvents());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ro.solarstudios.flowcity.gates.GatesServer.GateEvents());
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> Bridge::init);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientInit::register);
    }
}
