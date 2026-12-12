package ro.solarstudios.flowcity.cars;

import net.minecraftforge.fml.ModList;

/** Vehiculele FlowCity: fVehicle, inclus in FlowCityCore (spatiul "fvehicle"). Inainte era modul MrCrayfish, optional. */
public final class CarsCompat {
    private CarsCompat() {}

    public static final String MOD = "fvehicle";

    public static boolean loaded() {
        return true;
    }
}
