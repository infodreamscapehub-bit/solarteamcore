package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ClientHandcuffState {
    private ClientHandcuffState() {}
    public static boolean isCuffed(UUID u) { return false; }
}
