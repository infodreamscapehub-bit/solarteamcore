package ro.solarstudios.flowcity.egk.jobs.electrician.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketSyncElectricianRoute;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketSyncElectricianStats;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class ElectricianRouteManager {
    private static final Map<UUID, ElectricianRoute> ACTIVE_ROUTES = new ConcurrentHashMap<UUID, ElectricianRoute>();
    private static final List<JobDatabase.ElectricianDestinationData> DESTINATIONS = new CopyOnWriteArrayList<JobDatabase.ElectricianDestinationData>();
    private static final List<JobDatabase.ElectricianStationData> STATIONS = new CopyOnWriteArrayList<JobDatabase.ElectricianStationData>();

    public static void init() {
        ElectricianRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadElectricianDestinations().thenAccept(list -> {
            List<JobDatabase.ElectricianDestinationData> list2 = DESTINATIONS;
            synchronized (list2) {
                DESTINATIONS.clear();
                DESTINATIONS.addAll((Collection<JobDatabase.ElectricianDestinationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " electrician destinations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load electrician destinations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadElectricianStations().thenAccept(list -> {
            List<JobDatabase.ElectricianStationData> list2 = STATIONS;
            synchronized (list2) {
                STATIONS.clear();
                STATIONS.addAll((Collection<JobDatabase.ElectricianStationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " electrician stations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load electrician stations", ex);
            return null;
        });
    }

    public static List<JobDatabase.ElectricianStationData> getStations() {
        return STATIONS;
    }

    public static JobDatabase.ElectricianStationData getStation(String type) {
        for (JobDatabase.ElectricianStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.ElectricianStationData getStation(String type, String world) {
        for (JobDatabase.ElectricianStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world)) continue;
            return station;
        }
        return ElectricianRouteManager.getStation(type);
    }

    public static JobDatabase.ElectricianStationData getClosestStation(String type, String world, double x, double y, double z) {
        JobDatabase.ElectricianStationData closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (JobDatabase.ElectricianStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            double distSq;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((distSq = (dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz) < closestDistSq)) continue;
            closest = station;
            closestDistSq = distSq;
        }
        return closest != null ? closest : ElectricianRouteManager.getStation(type, world);
    }

    public static boolean isAtStation(String type, String world, double x, double y, double z, double maxDistanceSq) {
        for (JobDatabase.ElectricianStationData station : STATIONS) {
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
        ElectricianRoute route = new ElectricianRoute(uuid, player.getX(), player.getY(), player.getZ());
        ElectricianRouteManager.generateTasksForRoute(route, level);
        if (route.tasks.isEmpty()) {
            return false;
        }
        ACTIVE_ROUTES.put(uuid, route);
        return true;
    }

    private static void generateTasksForRoute(ElectricianRoute route, int level) {
        if (DESTINATIONS.isEmpty()) {
            return;
        }
        int taskCount = 5;
        if (level >= 3) {
            taskCount = 6;
        }
        if (level >= 4) {
            taskCount = 7;
        }
        if (level >= 5) {
            taskCount = 8;
        }
        taskCount = Math.min(taskCount, DESTINATIONS.size());
        ArrayList<JobDatabase.ElectricianDestinationData> shuffledDest = new ArrayList<JobDatabase.ElectricianDestinationData>(DESTINATIONS);
        Collections.shuffle(shuffledDest);
        ArrayList<String> unlockedMinigames = new ArrayList<String>();
        unlockedMinigames.add("wires");
        unlockedMinigames.add("cpu");
        unlockedMinigames.add("screen");
        unlockedMinigames.add("potentiometer");
        if (level >= 2) {
            unlockedMinigames.add("insulator");
            unlockedMinigames.add("winding");
        }
        if (level >= 3) {
            unlockedMinigames.add("balancer");
        }
        if (level >= 4) {
            unlockedMinigames.add("rotor");
        }
        if (level >= 5) {
            unlockedMinigames.add("gates");
            unlockedMinigames.add("grid");
        }
        Random rand = new Random();
        for (int i = 0; i < taskCount; ++i) {
            JobDatabase.ElectricianDestinationData dest = (JobDatabase.ElectricianDestinationData)shuffledDest.get(i);
            String minigame = (String)unlockedMinigames.get(rand.nextInt(unlockedMinigames.size()));
            route.tasks.add(new ElectricianTask(dest.name, minigame, dest.x, dest.y, dest.z, dest.radius));
        }
    }

    public static void endRoute(UUID uuid) {
        ACTIVE_ROUTES.remove(uuid);
    }

    public static boolean resetRoute(ServerPlayer player, int level) {
        UUID uuid = player.getUUID();
        ElectricianRoute route = ACTIVE_ROUTES.get(uuid);
        if (route == null) {
            return false;
        }
        route.tasks.clear();
        ElectricianRouteManager.generateTasksForRoute(route, level);
        route.activeTaskIndex = -1;
        route.deliveredCount = 0;
        return !route.tasks.isEmpty();
    }

    public static ElectricianRoute getActiveRoute(UUID uuid) {
        return ACTIVE_ROUTES.get(uuid);
    }

    public static Collection<ElectricianRoute> getActiveRoutes() {
        return ACTIVE_ROUTES.values();
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_ROUTES.containsKey(uuid);
    }

    public static List<JobDatabase.ElectricianDestinationData> getDestinations() {
        return DESTINATIONS;
    }

    public static void syncElectricianData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getElectricianProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = ElectricianRouteManager.isOnDuty(uuid);
            boolean hasVehicle = ElectricianVehicleManager.hasSpawnedVehicle(uuid);
            int maxXP = EconomyConfig.getElectricianLevelConfig((int)progress.level).xpRequired;
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "electrician");
            ModNetwork.sendToPlayer(new PacketSyncElectricianStats(progress.level, progress.xp, maxXP, progress.deliveredJobs, progress.unpaidMoney, progress.unpaidXp, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered, boost), targetPlayer);
            ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
            if (onDuty && route != null) {
                int bitmask = 0;
                for (int i = 0; i < route.tasks.size(); ++i) {
                    if (!route.tasks.get((int)i).completed) continue;
                    bitmask |= 1 << i;
                }
                ElectricianTask activeTask = route.getActiveTask();
                if (activeTask != null) {
                    ModNetwork.sendToPlayer(new PacketSyncElectricianRoute(activeTask.destinationName, activeTask.x, activeTask.y, activeTask.z, activeTask.radius, route.deliveredCount, route.tasks.size(), activeTask.minigameType, activeTask.completed, route.activeTaskIndex, bitmask), targetPlayer);
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(activeTask.destinationName, activeTask.x, activeTask.y, activeTask.z, true), targetPlayer);
                } else {
                    ModNetwork.sendToPlayer(new PacketSyncElectricianRoute("", 0.0, 0.0, 0.0, 0.0, route.deliveredCount, route.tasks.size(), "", false, -1, bitmask), targetPlayer);
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                }
            } else {
                ModNetwork.sendToPlayer(new PacketSyncElectricianRoute("", 0.0, 0.0, 0.0, 0.0, 0, 0, "", false, -1, 0), targetPlayer);
                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync electrician data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        ACTIVE_ROUTES.clear();
        DESTINATIONS.clear();
        STATIONS.clear();
    }

    public static class ElectricianRoute {
        public final UUID playerUuid;
        public final List<ElectricianTask> tasks = new ArrayList<ElectricianTask>();
        public int activeTaskIndex = -1;
        public int deliveredCount = 0;
        public double accumulatedPay = 0.0;
        public int accumulatedXp = 0;
        public double lastX;
        public double lastY;
        public double lastZ;

        public ElectricianRoute(UUID playerUuid, double startX, double startY, double startZ) {
            this.playerUuid = playerUuid;
            this.lastX = startX;
            this.lastY = startY;
            this.lastZ = startZ;
        }

        public ElectricianTask getActiveTask() {
            if (this.activeTaskIndex >= 0 && this.activeTaskIndex < this.tasks.size()) {
                return this.tasks.get(this.activeTaskIndex);
            }
            return null;
        }

        public boolean isAllTasksCompleted() {
            for (ElectricianTask task : this.tasks) {
                if (task.completed) continue;
                return false;
            }
            return !this.tasks.isEmpty();
        }
    }

    public static class ElectricianTask {
        public final String destinationName;
        public final String minigameType;
        public final double x;
        public final double y;
        public final double z;
        public final double radius;
        public boolean completed = false;

        public ElectricianTask(String destinationName, String minigameType, double x, double y, double z, double radius) {
            this.destinationName = destinationName;
            this.minigameType = minigameType;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
        }
    }
}
