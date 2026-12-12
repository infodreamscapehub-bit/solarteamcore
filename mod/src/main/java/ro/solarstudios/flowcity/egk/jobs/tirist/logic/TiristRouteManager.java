package ro.solarstudios.flowcity.egk.jobs.tirist.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketSyncTiristRoute;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketSyncTiristStats;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class TiristRouteManager {
    private static final Map<UUID, TiristRoute> ACTIVE_ROUTES = new ConcurrentHashMap<UUID, TiristRoute>();
    private static final List<JobDatabase.TiristDestinationData> DESTINATIONS = new CopyOnWriteArrayList<JobDatabase.TiristDestinationData>();
    private static final List<JobDatabase.TiristStationData> STATIONS = new CopyOnWriteArrayList<JobDatabase.TiristStationData>();

    public static void init() {
        TiristRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadTiristDestinations().thenAccept(list -> {
            List<JobDatabase.TiristDestinationData> list2 = DESTINATIONS;
            synchronized (list2) {
                DESTINATIONS.clear();
                DESTINATIONS.addAll((Collection<JobDatabase.TiristDestinationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " tirist destinations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load tirist destinations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadTiristStations().thenAccept(list -> {
            List<JobDatabase.TiristStationData> list2 = STATIONS;
            synchronized (list2) {
                STATIONS.clear();
                STATIONS.addAll((Collection<JobDatabase.TiristStationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " tirist stations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load tirist stations", ex);
            return null;
        });
    }

    public static List<JobDatabase.TiristStationData> getStations() {
        return STATIONS;
    }

    public static JobDatabase.TiristStationData getStation(String type) {
        for (JobDatabase.TiristStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.TiristStationData getStation(String type, String name) {
        for (JobDatabase.TiristStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type) || !station.name.equalsIgnoreCase(name)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.TiristStationData findFreeLoadStation(ServerLevel level) {
        ArrayList<JobDatabase.TiristStationData> loadStations = new ArrayList<JobDatabase.TiristStationData>();
        String worldName = level.dimension().location().toString();
        for (JobDatabase.TiristStationData s : STATIONS) {
            if (!s.type.equalsIgnoreCase("LOAD") || !s.world.equals(worldName)) continue;
            loadStations.add(s);
        }
        if (loadStations.isEmpty()) {
            return null;
        }
        for (JobDatabase.TiristStationData s : loadStations) {
            if (!TiristRouteManager.isLoadStationFree(level, s.x, s.y, s.z)) continue;
            return s;
        }
        return (JobDatabase.TiristStationData)loadStations.get(0);
    }

    private static boolean isLoadStationFree(ServerLevel level, double x, double y, double z) {
        AABB aabb = new AABB(x - 6.0, y - 3.0, z - 6.0, x + 6.0, y + 3.0, z + 6.0);
        List entities = level.getEntitiesOfClass(Entity.class, aabb, e -> e.getPersistentData().getBoolean("IsJobVehicle"));
        return entities.isEmpty();
    }

    public static boolean startRoute(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (ACTIVE_ROUTES.containsKey(uuid)) {
            return false;
        }
        TiristRoute route = new TiristRoute(uuid);
        ACTIVE_ROUTES.put(uuid, route);
        return true;
    }

    public static void endRoute(UUID uuid) {
        ServerPlayer player;
        ACTIVE_ROUTES.remove(uuid);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && (player = server.getPlayerList().getPlayer(uuid)) != null) {
            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
        }
    }

    public static TiristRoute getActiveRoute(UUID uuid) {
        return ACTIVE_ROUTES.get(uuid);
    }

    public static Collection<TiristRoute> getActiveRoutes() {
        return ACTIVE_ROUTES.values();
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_ROUTES.containsKey(uuid);
    }

    public static List<JobDatabase.TiristDestinationData> getDestinations() {
        return DESTINATIONS;
    }

    public static void selectNextDestination(TiristRoute route) {
        if (DESTINATIONS.isEmpty()) {
            route.currentDestinationName = "";
            return;
        }
        ArrayList<JobDatabase.TiristDestinationData> available = new ArrayList<JobDatabase.TiristDestinationData>();
        for (JobDatabase.TiristDestinationData dest : DESTINATIONS) {
            if (route.destinationHistory.contains(dest.name)) continue;
            available.add(dest);
        }
        if (available.isEmpty()) {
            available.addAll(DESTINATIONS);
        }
        Random rand = new Random();
        JobDatabase.TiristDestinationData selected = (JobDatabase.TiristDestinationData)available.get(rand.nextInt(available.size()));
        route.currentDestinationName = selected.name;
        route.destX = selected.x;
        route.destY = selected.y;
        route.destZ = selected.z;
        route.radius = selected.radius;
    }

    public static void syncTiristData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getTiristProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = TiristRouteManager.isOnDuty(uuid);
            boolean hasTruck = TiristVehicleManager.hasSpawnedTruck(uuid);
            int maxXP = EconomyConfig.getTiristXpRequiredForLevel(progress.level);
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "tirist");
            ModNetwork.sendToPlayer(new PacketSyncTiristStats(progress.level, progress.xp, maxXP, progress.deliveredContainers, progress.unpaidMoney, progress.unpaidXp, onDuty, hasTruck, progress.totalMoney, progress.unpaidDelivered, boost), targetPlayer);
            if (onDuty) {
                TiristRoute route = TiristRouteManager.getActiveRoute(uuid);
                if (route != null) {
                    ModNetwork.sendToPlayer(new PacketSyncTiristRoute(route.currentDestinationName, route.destX, route.destY, route.destZ, route.radius, route.isLoaded, route.deliveredContainers), targetPlayer);
                }
            } else {
                ModNetwork.sendToPlayer(new PacketSyncTiristRoute("", 0.0, 0.0, 0.0, 0.0, false, 0), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync tirist data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        ACTIVE_ROUTES.clear();
        DESTINATIONS.clear();
        STATIONS.clear();
    }

    public static class TiristRoute {
        public final UUID playerUuid;
        public String currentDestinationName = "";
        public double destX;
        public double destY;
        public double destZ;
        public double radius;
        public boolean isLoaded = false;
        public int deliveredContainers = 0;
        public final List<String> destinationHistory = new ArrayList<String>();
        public boolean eligibleForReturnReward = false;
        public double routeDistance = 0.0;
        public double lastDeliveryPay = 0.0;

        public TiristRoute(UUID playerUuid) {
            this.playerUuid = playerUuid;
        }
    }
}
