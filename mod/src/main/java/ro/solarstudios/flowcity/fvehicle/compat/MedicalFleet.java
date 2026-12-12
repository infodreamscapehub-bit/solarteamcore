package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.world.entity.Entity;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MedicalFleet {
    private MedicalFleet() {}
    public static void observe(Entity e) { MedicalHooks.fleetObserve.accept(e); }
}
