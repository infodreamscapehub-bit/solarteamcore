package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import net.minecraft.world.entity.Entity;

/** Inlocuitor pentru garajele EGK (egarages): in FlowCity masinile scoase sunt urmarite de garajul FlowCity. */
public final class ActiveVehicleTracker {
    private ActiveVehicleTracker() {}
    public static Entity getVehicle(UUID id) { return null; }
}
