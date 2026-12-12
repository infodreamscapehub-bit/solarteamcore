package ro.solarstudios.flowcity.egk.jobs.courier.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketSyncCourierChests;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketSyncCourierRoute;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketSyncCourierStats;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class CourierRouteManager {
    private static final Map<UUID, CourierRoute> ACTIVE_ROUTES = new ConcurrentHashMap<UUID, CourierRoute>();
    private static final List<JobDatabase.CourierDestinationData> DESTINATIONS = new CopyOnWriteArrayList<JobDatabase.CourierDestinationData>();
    private static final List<JobDatabase.CourierChestData> DEPOT_CHESTS = new CopyOnWriteArrayList<JobDatabase.CourierChestData>();
    private static final List<JobDatabase.CourierStationData> STATIONS = new CopyOnWriteArrayList<JobDatabase.CourierStationData>();

    public static int getMaxPackagesForLevel(int level) {
        return EconomyConfig.getCourierMaxPackagesForLevel(level);
    }

    public static void init() {
        CourierRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadCourierDestinations().thenAccept(list -> {
            List<JobDatabase.CourierDestinationData> list2 = DESTINATIONS;
            synchronized (list2) {
                DESTINATIONS.clear();
                DESTINATIONS.addAll((Collection<JobDatabase.CourierDestinationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " courier destinations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load courier destinations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadCourierChests().thenAccept(list -> {
            List<JobDatabase.CourierChestData> list2 = DEPOT_CHESTS;
            synchronized (list2) {
                DEPOT_CHESTS.clear();
                DEPOT_CHESTS.addAll((Collection<JobDatabase.CourierChestData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " courier depot chests.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load courier chests", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadCourierStations().thenAccept(list -> {
            List<JobDatabase.CourierStationData> list2 = STATIONS;
            synchronized (list2) {
                STATIONS.clear();
                STATIONS.addAll((Collection<JobDatabase.CourierStationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " courier stations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load courier stations", ex);
            return null;
        });
    }

    public static List<JobDatabase.CourierStationData> getStations() {
        return STATIONS;
    }

    public static JobDatabase.CourierStationData getStation(String type) {
        for (JobDatabase.CourierStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.CourierStationData getStation(String type, String world) {
        for (JobDatabase.CourierStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world)) continue;
            return station;
        }
        return CourierRouteManager.getStation(type);
    }

    public static JobDatabase.CourierStationData getClosestStation(String type, String world, double x, double y, double z) {
        JobDatabase.CourierStationData closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (JobDatabase.CourierStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            double distSq;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((distSq = (dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz) < closestDistSq)) continue;
            closest = station;
            closestDistSq = distSq;
        }
        return closest != null ? closest : CourierRouteManager.getStation(type, world);
    }

    public static boolean isAtStation(String type, String world, double x, double y, double z, double maxDistanceSq) {
        for (JobDatabase.CourierStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz <= maxDistanceSq)) continue;
            return true;
        }
        return false;
    }

    public static boolean startRoute(ServerPlayer player, int level) {
        UUID uuid = player.getUUID();
        if (ACTIVE_ROUTES.containsKey(uuid)) {
            return false;
        }
        CourierRoute route = new CourierRoute(uuid, level);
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

    public static CourierRoute getActiveRoute(UUID uuid) {
        return ACTIVE_ROUTES.get(uuid);
    }

    public static Collection<CourierRoute> getActiveRoutes() {
        return ACTIVE_ROUTES.values();
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_ROUTES.containsKey(uuid);
    }

    public static List<JobDatabase.CourierDestinationData> getDestinations() {
        return DESTINATIONS;
    }

    public static List<JobDatabase.CourierChestData> getDepotChests() {
        return DEPOT_CHESTS;
    }

    public static boolean isDepotChest(BlockPos pos, String world) {
        for (JobDatabase.CourierChestData chest : DEPOT_CHESTS) {
            if (!chest.world.equals(world) || chest.x != pos.getX() || chest.y != pos.getY() || chest.z != pos.getZ()) continue;
            return true;
        }
        return false;
    }

    public static void selectNextDestination(CourierRoute route) {
        if (DESTINATIONS.isEmpty()) {
            route.currentDestinationName = "";
            return;
        }
        ArrayList<JobDatabase.CourierDestinationData> available = new ArrayList<JobDatabase.CourierDestinationData>();
        for (JobDatabase.CourierDestinationData dest : DESTINATIONS) {
            if (route.destinationHistory.contains(dest.name)) continue;
            available.add(dest);
        }
        if (available.isEmpty()) {
            available.addAll(DESTINATIONS);
        }
        Random rand = new Random();
        JobDatabase.CourierDestinationData selected = (JobDatabase.CourierDestinationData)available.get(rand.nextInt(available.size()));
        route.currentDestinationName = selected.name;
        route.destX = selected.x;
        route.destY = selected.y;
        route.destZ = selected.z;
        route.radius = selected.radius;
        route.destinationHistory.add(selected.name);
        if (route.destinationHistory.size() > 5) {
            route.destinationHistory.remove(0);
        }
        route.packagesRemainingAtCurrentDest = rand.nextDouble() < 0.2 && route.loadedPackages + route.validDeliveryPackageIds.size() >= 2 ? 2 : 1;
    }

    public static void syncCourierData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getCourierProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = CourierRouteManager.isOnDuty(uuid);
            boolean hasVan = CourierVehicleManager.hasSpawnedVan(uuid);
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "courier");
            int maxXP = EconomyConfig.getCourierXpRequiredForLevel(progress.level);
            ModNetwork.sendToPlayer(new PacketSyncCourierStats(progress.level, progress.xp, maxXP, progress.deliveredPackages, progress.unpaidMoney, progress.unpaidXp, onDuty, hasVan, progress.totalMoney, progress.unpaidDelivered, boost), targetPlayer);
            if (onDuty) {
                ArrayList<BlockPos> chestPositions = new ArrayList<BlockPos>();
                for (JobDatabase.CourierChestData chest : DEPOT_CHESTS) {
                    chestPositions.add(new BlockPos(chest.x, chest.y, chest.z));
                }
                CourierRoute route = CourierRouteManager.getActiveRoute(uuid);
                ArrayList<BlockPos> collectedList = new ArrayList<BlockPos>();
                if (route != null) {
                    collectedList.addAll(route.collectedChests);
                }
                ModNetwork.sendToPlayer(new PacketSyncCourierChests(chestPositions, collectedList), targetPlayer);
                if (route != null) {
                    ModNetwork.sendToPlayer(new PacketSyncCourierRoute(route.currentDestinationName, route.destX, route.destY, route.destZ, route.radius, route.loadedPackages, route.maxPackages, route.packagesRemainingAtCurrentDest, route.deliveredPackages), targetPlayer);
                }
            } else {
                ModNetwork.sendToPlayer(new PacketSyncCourierRoute("", 0.0, 0.0, 0.0, 0.0, 0, 3, 0, 0), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync courier data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        ACTIVE_ROUTES.clear();
        DESTINATIONS.clear();
        DEPOT_CHESTS.clear();
        STATIONS.clear();
    }

    public static class CourierRoute {
        public final UUID playerUuid;
        public final int level;
        public String currentDestinationName = "";
        public double destX;
        public double destY;
        public double destZ;
        public double radius;
        public int maxPackages = 3;
        public int loadedPackages = 0;
        public int deliveredPackages = 0;
        public int packagesRemainingAtCurrentDest = 0;
        public final List<String> destinationHistory = new ArrayList<String>();
        public final Set<String> validChestPackageIds = ConcurrentHashMap.newKeySet();
        public final Set<String> validVanPackageIds = ConcurrentHashMap.newKeySet();
        public final Set<String> validDeliveryPackageIds = ConcurrentHashMap.newKeySet();
        public final Set<BlockPos> collectedChests = ConcurrentHashMap.newKeySet();

        public CourierRoute(UUID playerUuid, int level) {
            this.playerUuid = playerUuid;
            this.level = level;
            this.maxPackages = CourierRouteManager.getMaxPackagesForLevel(level);
        }

        public boolean isFullyLoaded() {
            return this.loadedPackages >= this.maxPackages;
        }
    }
}
