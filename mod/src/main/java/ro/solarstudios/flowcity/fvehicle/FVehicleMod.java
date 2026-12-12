package ro.solarstudios.flowcity.fvehicle;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** fVehicle: modul de vehicule FlowCity (din eVehicle / MrCrayfish Vehicle, GPL v3), separat de FlowCityCore. */
@Mod("fvehicle")
public final class FVehicleMod {
    public FVehicleMod() {
        eVehicle.init(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
