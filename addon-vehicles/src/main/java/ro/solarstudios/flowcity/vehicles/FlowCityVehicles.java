package ro.solarstudios.flowcity.vehicles;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Addon FlowCity Vehicles: vehicule originale (modele proprii) construite peste modul "vehicle" (MrCrayfish, GPL-3.0),
 * care e dependenta obligatorie. NU contine cod/asset-uri din el; il folosim prin API-ul lui public.
 */
@Mod(FlowCityVehicles.MODID)
public final class FlowCityVehicles {
    public static final String MODID = "flowcityvehicles";

    public FlowCityVehicles() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        FcVehicles.register(bus);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FcVehiclesClient.register(bus));
    }
}
