package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.entity.Entity;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ModNetwork {
    private ModNetwork() {}
    public static void sendToAllTracking(Object msg, Entity e) {}
}
