package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.core.BlockPos;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class FarmerLandManager {
    private FarmerLandManager() {}
    public static boolean isInsideAnyLand(String world, BlockPos pos) { return true; }
}
