package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ClientDownedState {
    private ClientDownedState() {}
    public static boolean isDowned(UUID u) { return u != null && MedicalHooks.clientDowned.test(u); }
}
