package ro.solarstudios.flowcity.egk.jobs.pizzachef.logic;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketSyncPizzaChefRoute;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketSyncPizzaChefStations;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketSyncPizzaChefStats;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PizzaChefRouteManager {
    private static final Map<UUID, PizzaChefRoute> ACTIVE_ROUTES = new ConcurrentHashMap<UUID, PizzaChefRoute>();
    private static final List<JobDatabase.PizzaChefDestinationData> DESTINATIONS = new CopyOnWriteArrayList<JobDatabase.PizzaChefDestinationData>();
    private static final List<JobDatabase.PizzaChefStationData> STATIONS = new CopyOnWriteArrayList<JobDatabase.PizzaChefStationData>();

    public static void init() {
        PizzaChefRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadPizzaChefDestinations().thenAccept(list -> {
            List<JobDatabase.PizzaChefDestinationData> list2 = DESTINATIONS;
            synchronized (list2) {
                DESTINATIONS.clear();
                DESTINATIONS.addAll((Collection<JobDatabase.PizzaChefDestinationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " pizzachef destinations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load pizzachef destinations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadPizzaChefStations().thenAccept(list -> {
            List<JobDatabase.PizzaChefStationData> list2 = STATIONS;
            synchronized (list2) {
                STATIONS.clear();
                STATIONS.addAll((Collection<JobDatabase.PizzaChefStationData>)list);
            }
            EJobs.LOGGER.info("Loaded " + list.size() + " pizzachef stations.");
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(() -> ModNetwork.sendToAll(new PacketSyncPizzaChefStations((List<JobDatabase.PizzaChefStationData>)list)));
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load pizzachef stations", ex);
            return null;
        });
    }

    public static List<JobDatabase.PizzaChefStationData> getStations() {
        return STATIONS;
    }

    public static JobDatabase.PizzaChefStationData getStation(String type) {
        for (JobDatabase.PizzaChefStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.PizzaChefStationData getStation(String type, String world) {
        for (JobDatabase.PizzaChefStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world)) continue;
            return station;
        }
        return PizzaChefRouteManager.getStation(type);
    }

    public static JobDatabase.PizzaChefStationData getClosestStation(String type, String world, double x, double y, double z) {
        JobDatabase.PizzaChefStationData closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (JobDatabase.PizzaChefStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            double distSq;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((distSq = (dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz) < closestDistSq)) continue;
            closest = station;
            closestDistSq = distSq;
        }
        return closest != null ? closest : PizzaChefRouteManager.getStation(type, world);
    }

    public static boolean isAtStation(String type, String world, double x, double y, double z, double maxDistanceSq) {
        for (JobDatabase.PizzaChefStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz <= maxDistanceSq)) continue;
            return true;
        }
        return false;
    }

    public static boolean startRoute(ServerPlayer player, JobDatabase.PizzaChefProgress progress) {
        UUID uuid = player.getUUID();
        if (ACTIVE_ROUTES.containsKey(uuid)) {
            return false;
        }
        PizzaChefRoute route = new PizzaChefRoute(uuid);
        route.upgradeEngine = progress.upgradeEngine;
        route.upgradeThermal = progress.upgradeThermal;
        route.upgradeNeon = progress.upgradeNeon;
        ACTIVE_ROUTES.put(uuid, route);
        return true;
    }

    public static void endRoute(UUID uuid) {
        ServerPlayer player;
        ACTIVE_ROUTES.remove(uuid);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && (player = server.getPlayerList().getPlayer(uuid)) != null) {
            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
            for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty() || !stack.is((Item)ModItems.PIZZA.get()) && !stack.is((Item)ModItems.PIZZA_BAG.get()) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
    }

    public static PizzaChefRoute getActiveRoute(UUID uuid) {
        return ACTIVE_ROUTES.get(uuid);
    }

    public static Collection<PizzaChefRoute> getActiveRoutes() {
        return ACTIVE_ROUTES.values();
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_ROUTES.containsKey(uuid);
    }

    public static List<JobDatabase.PizzaChefDestinationData> getDestinations() {
        return DESTINATIONS;
    }

    public static void selectNextDestination(PizzaChefRoute route) {
        if (DESTINATIONS.isEmpty()) {
            route.currentDestinationName = "";
            return;
        }
        ArrayList<JobDatabase.PizzaChefDestinationData> available = new ArrayList<JobDatabase.PizzaChefDestinationData>();
        for (JobDatabase.PizzaChefDestinationData dest : DESTINATIONS) {
            if (route.destinationHistory.contains(dest.name)) continue;
            available.add(dest);
        }
        if (available.isEmpty()) {
            available.addAll(DESTINATIONS);
        }
        Random rand = new Random();
        JobDatabase.PizzaChefDestinationData selected = (JobDatabase.PizzaChefDestinationData)available.get(rand.nextInt(available.size()));
        route.currentDestinationName = selected.name;
        route.destX = selected.x;
        route.destY = selected.y;
        route.destZ = selected.z;
        route.radius = selected.radius;
        route.destinationHistory.add(selected.name);
        if (route.destinationHistory.size() > 5) {
            route.destinationHistory.remove(0);
        }
    }

    public static void syncPizzaChefData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = PizzaChefRouteManager.isOnDuty(uuid);
            boolean hasVehicle = PizzaChefVehicleManager.hasSpawnedMoped(uuid);
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "pizzachef");
            ModNetwork.sendToPlayer(new PacketSyncPizzaChefStats(progress.level, progress.xp, progress.deliveredPizzas, progress.unpaidMoney, progress.unpaidXp, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered, progress.stockDough, progress.stockSauce, progress.stockCheese, progress.stockToppings, progress.upgradeEngine, progress.upgradeThermal, progress.upgradeNeon, boost), targetPlayer);
            ModNetwork.sendToPlayer(new PacketSyncPizzaChefStations(PizzaChefRouteManager.getStations()), targetPlayer);
            PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
            if (onDuty && route != null) {
                ModNetwork.sendToPlayer(new PacketSyncPizzaChefRoute(route.currentDestinationName, route.destX, route.destY, route.destZ, route.radius, route.isLoaded, route.deliveredCount, route.activePizzaName, route.makingStage, route.pizzaQuality, route.pizzaTemp, route.ovenFuel, route.ovenCooking, route.ovenSetTemp, route.ovenSetTime, route.ovenStartTime, route.ovenCookingDone, route.pizzaSize, route.bakedState), targetPlayer);
            } else {
                ModNetwork.sendToPlayer(new PacketSyncPizzaChefRoute("", 0.0, 0.0, 0.0, 0.0, false, 0, "", 0, 5, 100, 100, false, 150.0f, 10.0f, 0L, false, 90, "raw"), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync pizza chef data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        ACTIVE_ROUTES.clear();
        DESTINATIONS.clear();
        STATIONS.clear();
    }

    public static class PizzaChefRoute {
        public final UUID playerUuid;
        public String currentDestinationName = "";
        public double destX;
        public double destY;
        public double destZ;
        public double radius;
        public boolean isLoaded = false;
        public int deliveredCount = 0;
        public final List<String> destinationHistory = new ArrayList<String>();
        public String activePizzaName = "";
        public int makingStage = 0;
        public int pizzaQuality = 5;
        public int pizzaTemp = 100;
        public int ovenFuel = 100;
        public boolean ovenCooking = false;
        public float ovenSetTemp = 150.0f;
        public float ovenSetTime = 10.0f;
        public long ovenStartTime = 0L;
        public boolean ovenCookingDone = false;
        public int upgradeEngine = 0;
        public int upgradeThermal = 0;
        public int upgradeNeon = 0;
        public int exitTick = 0;
        public int mopedDespawnTimer = -1;
        public long stageStartTime = 0L;
        public int pizzaSize = 90;
        public String bakedState = "raw";

        public PizzaChefRoute(UUID playerUuid) {
            this.playerUuid = playerUuid;
        }
    }
}
