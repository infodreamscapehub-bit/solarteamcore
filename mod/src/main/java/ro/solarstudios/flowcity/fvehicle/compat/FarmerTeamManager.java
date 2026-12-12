package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import net.minecraft.core.BlockPos;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class FarmerTeamManager {
    private FarmerTeamManager() {}
    public static boolean hasAccessToLand(UUID u, String world, BlockPos pos) { return true; }
    public static void addTeamWork(UUID u, int a, int b, int c, double price, double xp) {}
}
