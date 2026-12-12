package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class MedicalTransport {
    private MedicalTransport() {}
    public static boolean atRear(ServerPlayer p, AmbulanceEntity a) { return MedicalHooks.atRear.test(p, a); }
    public static boolean tryExtractFromWorld(ServerPlayer p, AmbulanceEntity a) { return MedicalHooks.extract.test(p, a); }
    public static boolean tryDockFromVehicle(ServerPlayer p, AmbulanceEntity a) { return MedicalHooks.dock.test(p, a); }
}
