package ro.solarstudios.flowcity.fvehicle.compat;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MedicalRoster {
    private MedicalRoster() {}
    public enum Right { TREAT, TRANSPORT, ADMIN, MANAGE, DISPATCH }
}
