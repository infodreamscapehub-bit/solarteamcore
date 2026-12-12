package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.server.level.ServerPlayer;

/** Medicii FlowCity: OP sau permisiunea flowcity.vehicle.medic. */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MedicalService {
    private MedicalService() {}
    public static boolean working(ServerPlayer p, MedicalRoster.Right r) {
        return ro.solarstudios.flowcity.maps.util.PermissionHelper.hasRawPermission(p, "flowcity.vehicle.medic");
    }
}
