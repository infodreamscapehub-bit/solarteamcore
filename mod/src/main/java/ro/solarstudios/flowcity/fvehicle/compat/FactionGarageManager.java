package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.Collections;
import java.util.List;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class FactionGarageManager {
    private FactionGarageManager() {}
    public static List<VehicleData> getFactionVehicles(String faction) { return Collections.emptyList(); }
    public static void save() {}
    public static void enrollVehicle(net.minecraft.world.entity.Entity e, net.minecraft.resources.ResourceLocation type, String faction, String label) {}
    public static boolean removeFactionVehicle(String faction, java.util.UUID id) { return false; }
}
