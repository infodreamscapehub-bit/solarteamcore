package ro.solarstudios.flowcity.egk.mecanic.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;

public class MechanicManager {
    private static volatile List<MecanicDatabase.MechanicZone> ZONES_CACHE = new CopyOnWriteArrayList<MecanicDatabase.MechanicZone>();
    private static long lastMechanicLogoutTime = 0L;

    /** Ultima operatie pe zone (incarcare/adaugare/stergere); lista pentru admin se trimite dupa ea. */
    private static volatile java.util.concurrent.CompletableFuture<?> LAST_OP = java.util.concurrent.CompletableFuture.completedFuture(null);

    public static java.util.concurrent.CompletableFuture<Void> loadZones() {
        java.util.concurrent.CompletableFuture<Void> f = MecanicDatabase.getAllZones().thenAccept(zones -> {
            ZONES_CACHE = new CopyOnWriteArrayList<MecanicDatabase.MechanicZone>((Collection<MecanicDatabase.MechanicZone>)zones);
            EMecanic.LOGGER.info("[Mecanic] S-au incarcat {} zone de mecanic.", (Object)ZONES_CACHE.size());
        });
        LAST_OP = f;
        return f;
    }

    public static void clearCache() {
        ZONES_CACHE = new CopyOnWriteArrayList<MecanicDatabase.MechanicZone>();
        lastMechanicLogoutTime = 0L;
    }

    public static void createZone(String name, String world, double x, double y, double z, double radius) {
        LAST_OP = MecanicDatabase.addZone(name, world, x, y, z, radius).thenCompose(success -> success.booleanValue() ? MechanicManager.loadZones() : java.util.concurrent.CompletableFuture.completedFuture(null));
    }

    public static void deleteZone(String name) {
        LAST_OP = MecanicDatabase.removeZone(name).thenCompose(success -> success.booleanValue() ? MechanicManager.loadZones() : java.util.concurrent.CompletableFuture.completedFuture(null));
    }

    /** Ruleaza pe firul serverului dupa ce s-a terminat ultima operatie pe zone. */
    public static void afterZonesChanged(Runnable r) {
        net.minecraft.server.MinecraftServer srv = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        LAST_OP.whenComplete((v, err) -> {
            if (srv != null) srv.execute(r);
        });
    }

    public static List<MecanicDatabase.MechanicZone> getZones() {
        return ZONES_CACHE;
    }

    public static boolean isInMechanicZone(Player player) {
        String worldName = player.level().dimension().location().toString();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        for (MecanicDatabase.MechanicZone zone : ZONES_CACHE) {
            double distanceSq;
            if (!zone.world().equals(worldName) || !((distanceSq = Math.pow(zone.x() - px, 2.0) + Math.pow(zone.y() - py, 2.0) + Math.pow(zone.z() - pz, 2.0)) <= Math.pow(zone.radius(), 2.0))) continue;
            return true;
        }
        return false;
    }

    public static boolean isVehicleInMechanicZone(PoweredVehicleEntity vehicle) {
        String worldName = vehicle.level().dimension().location().toString();
        double vx = vehicle.getX();
        double vy = vehicle.getY();
        double vz = vehicle.getZ();
        for (MecanicDatabase.MechanicZone zone : ZONES_CACHE) {
            double distanceSq;
            if (!zone.world().equals(worldName) || !((distanceSq = Math.pow(zone.x() - vx, 2.0) + Math.pow(zone.y() - vy, 2.0) + Math.pow(zone.z() - vz, 2.0)) <= Math.pow(zone.radius(), 2.0))) continue;
            return true;
        }
        return false;
    }

    public static boolean isVehicleOwner(Player player, PoweredVehicleEntity vehicle) {
        if (player.hasPermissions(2)) {
            return true;
        }
        if (player instanceof ServerPlayer sp && ro.solarstudios.flowcity.cars.CarsServer.ownsGarageCar(sp, vehicle)) {
            return true;
        }
        if (vehicle.getPersistentData().contains("GarageOwner")) {
            UUID ownerUUID = vehicle.getPersistentData().getUUID("GarageOwner");
            if (player.getUUID().equals(ownerUUID)) {
                return true;
            }
        }
        if (vehicle.getPersistentData().contains("FactionOwner")) {
            ServerPlayer serverPlayer;
            String factionName = vehicle.getPersistentData().getString("FactionOwner");
            if (player instanceof ServerPlayer && (PermissionHelper.hasGangAccess(serverPlayer = (ServerPlayer)player, factionName) || factionName.equalsIgnoreCase("police") && PermissionHelper.hasAnyPolicePermission(serverPlayer) || factionName.equalsIgnoreCase("mafie") && PermissionHelper.hasAnyMafiaPermission(serverPlayer))) {
                return true;
            }
        }
        return vehicle.isOwner(player);
    }

    public static PoweredVehicleEntity getNearbyVehicle(Player player) {
        if (player.getVehicle() instanceof PoweredVehicleEntity) {
            return (PoweredVehicleEntity)player.getVehicle();
        }
        double radius = 6.0;
        AABB box = player.getBoundingBox().inflate(radius);
        List<Entity> entities = player.level().getEntities((Entity)player, box);
        PoweredVehicleEntity closestVehicle = null;
        double minDistance = Double.MAX_VALUE;
        for (Entity entity : entities) {
            double dist;
            if (!(entity instanceof PoweredVehicleEntity) || !((dist = player.distanceToSqr(entity)) < minDistance)) continue;
            minDistance = dist;
            closestVehicle = (PoweredVehicleEntity)entity;
        }
        return closestVehicle;
    }

    public static PoweredVehicleEntity getVehicleInMechanicZone(Player player) {
        String worldName = player.level().dimension().location().toString();
        PoweredVehicleEntity closestVehicle = null;
        double minDistance = Double.MAX_VALUE;
        for (MecanicDatabase.MechanicZone zone : ZONES_CACHE) {
            if (!zone.world().equals(worldName)) continue;
            double r = zone.radius();
            AABB box = new AABB(zone.x() - r, zone.y() - r, zone.z() - r, zone.x() + r, zone.y() + r, zone.z() + r);
            List<PoweredVehicleEntity> vehicles = player.level().getEntitiesOfClass(PoweredVehicleEntity.class, box);
            for (PoweredVehicleEntity vehicle : vehicles) {
                double distToPlayer;
                double distToZoneSq = Math.pow(zone.x() - vehicle.getX(), 2.0) + Math.pow(zone.y() - vehicle.getY(), 2.0) + Math.pow(zone.z() - vehicle.getZ(), 2.0);
                if (!(distToZoneSq <= Math.pow(r, 2.0)) || !MechanicManager.isVehicleOwner(player, vehicle) || !((distToPlayer = player.distanceToSqr((Entity)vehicle)) < minDistance)) continue;
                minDistance = distToPlayer;
                closestVehicle = vehicle;
            }
        }
        return closestVehicle;
    }

    public static void setLastMechanicLogoutTime(long time) {
        lastMechanicLogoutTime = time;
    }

    public static long getLastMechanicLogoutTime() {
        return lastMechanicLogoutTime;
    }
}
