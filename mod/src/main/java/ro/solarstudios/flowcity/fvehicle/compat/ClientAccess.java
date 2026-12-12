package ro.solarstudios.flowcity.fvehicle.compat;

/** Terenul revendicat de fermier (EGK); in FlowCity nu exista, deci remorcile lucreaza oriunde. */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class ClientAccess {
    private ClientAccess() {}
    public static String claimedLandName = null;
    public static String claimedLandWorld = null;
    public static int claimedLandX1, claimedLandX2, claimedLandY1, claimedLandY2, claimedLandZ1, claimedLandZ2;
}
