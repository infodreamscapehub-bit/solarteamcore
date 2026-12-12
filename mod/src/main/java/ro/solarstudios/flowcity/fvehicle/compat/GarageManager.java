package ro.solarstudios.flowcity.fvehicle.compat;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class GarageManager {
    private GarageManager() {}
    /** Garajele FlowCity scot masina din lume direct (fara intarziere). */
    public static boolean isVehiclePendingDespawn(Entity e) { return false; }
    public static void syncFactionGarages(ServerPlayer p) {}
    public static void spawnVehicle(ServerPlayer p, UUID owner, UUID garageId, String faction) {}
    public static void storeVehicle(ServerPlayer p, UUID owner, UUID garageId, String faction) {}
    public static void toggleVehicleLock(UUID owner, UUID garageId, String faction, ServerPlayer p) {}
    public static void toggleTrunkLock(UUID owner, UUID garageId, String faction, ServerPlayer p) {}
    /** Factiunile FlowCity nu sunt legate aici: doar OP sau permisiunea flowcity.vehicle.faction.<nume>. */
    public static boolean hasFactionAccess(ServerPlayer p, String faction) {
        return p.hasPermissions(2) || ro.solarstudios.flowcity.fvehicle.compat.Perms.hasRawPermission(p, "flowcity.vehicle.faction." + faction.toLowerCase(java.util.Locale.ROOT));
    }
    public static void executeWithGarage(MinecraftServer server, UUID owner, Consumer<Garage> action) {}
    public static boolean checkPermission(ServerPlayer p, String perm) {
        return p.hasPermissions(2) || ro.solarstudios.flowcity.fvehicle.compat.Perms.hasRawPermission(p, perm);
    }
    public static boolean isSeatInTrunk(VehicleEntity v, int seat) { return false; }
    /** Setat de FlowCityCore: salveaza masina in garajul FlowCity dupa tuning (fVehicle merge si fara el). */
    public static volatile java.util.function.Consumer<Entity> TUNING_SAVER;

    public static void saveVehicleTuning(ServerPlayer p, Entity e) { if (TUNING_SAVER != null) TUNING_SAVER.accept(e); }

    public static final class Garage {
        public VehicleData getVehicle(UUID id) { return null; }
    }
}
