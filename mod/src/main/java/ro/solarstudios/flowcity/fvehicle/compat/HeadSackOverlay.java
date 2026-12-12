package ro.solarstudios.flowcity.fvehicle.compat;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class HeadSackOverlay {
    private HeadSackOverlay() {}
    public static boolean visionRestricted() { return false; }
}
