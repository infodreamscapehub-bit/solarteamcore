package ro.solarstudios.flowcity.egk.jobs.gunoier.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModSounds;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketSyncGunoierRoute;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketSyncGunoierStats;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class GunoierRouteManager {
    private static final Map<UUID, GunoierRoute> ACTIVE_ROUTES = new ConcurrentHashMap<UUID, GunoierRoute>();
    private static volatile List<JobDatabase.GunoierDestinationData> DESTINATIONS = new ArrayList<JobDatabase.GunoierDestinationData>();
    private static volatile List<JobDatabase.GunoierStationData> STATIONS = new ArrayList<JobDatabase.GunoierStationData>();

    public static void init() {
        GunoierRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadGunoierDestinations().thenAccept(list -> {
            DESTINATIONS = new ArrayList<JobDatabase.GunoierDestinationData>((Collection<JobDatabase.GunoierDestinationData>)list);
            EJobs.LOGGER.info("Loaded " + list.size() + " gunoier destinations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load gunoier destinations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadGunoierStations().thenAccept(list -> {
            STATIONS = new ArrayList<JobDatabase.GunoierStationData>((Collection<JobDatabase.GunoierStationData>)list);
            EJobs.LOGGER.info("Loaded " + list.size() + " gunoier stations.");
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load gunoier stations", ex);
            return null;
        });
    }

    public static List<JobDatabase.GunoierStationData> getStations() {
        return STATIONS;
    }

    public static JobDatabase.GunoierStationData getStation(String type) {
        for (JobDatabase.GunoierStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type)) continue;
            return station;
        }
        return null;
    }

    public static JobDatabase.GunoierStationData getStation(String type, String name) {
        for (JobDatabase.GunoierStationData station : STATIONS) {
            if (!station.type.equalsIgnoreCase(type) || !station.name.equalsIgnoreCase(name)) continue;
            return station;
        }
        return null;
    }

    public static boolean isAtStation(String type, String world, double x, double y, double z, double radiusSq) {
        for (JobDatabase.GunoierStationData station : STATIONS) {
            double dz;
            double dy;
            double dx;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equals(world) || !((dx = station.x - x) * dx + (dy = station.y - y) * dy + (dz = station.z - z) * dz <= radiusSq)) continue;
            return true;
        }
        return false;
    }

    public static boolean startRoute(ServerPlayer player, int level) {
        UUID uuid = player.getUUID();
        if (ACTIVE_ROUTES.containsKey(uuid)) {
            return false;
        }
        GunoierRoute route = new GunoierRoute(uuid, level);
        route.lastX = player.getX();
        route.lastY = player.getY();
        route.lastZ = player.getZ();
        ACTIVE_ROUTES.put(uuid, route);
        GunoierRouteManager.selectNextDestination(route, player);
        return true;
    }

    public static void endRoute(UUID uuid) {
        ServerPlayer player;
        ACTIVE_ROUTES.remove(uuid);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && (player = server.getPlayerList().getPlayer(uuid)) != null) {
            for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty() || !stack.is((Item)ModItems.GARBAGE_BAG_EMPTY.get()) && !stack.is((Item)ModItems.GARBAGE_BAG_FULL.get()) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
        }
    }

    public static GunoierRoute getActiveRoute(UUID uuid) {
        return ACTIVE_ROUTES.get(uuid);
    }

    public static Collection<GunoierRoute> getActiveRoutes() {
        return ACTIVE_ROUTES.values();
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_ROUTES.containsKey(uuid);
    }

    public static List<JobDatabase.GunoierDestinationData> getDestinations() {
        return DESTINATIONS;
    }

    public static void selectNextDestination(GunoierRoute route, ServerPlayer player) {
        JobDatabase.GunoierStationData dumpsite;
        if (route.loadedBags >= EconomyConfig.getGunoierMaxBagsForLevel(route.level) && (dumpsite = GunoierRouteManager.getStation("DUMPSITE")) != null) {
            route.currentDestinationName = "Rampa de gunoi";
            route.destX = dumpsite.x;
            route.destY = dumpsite.y;
            route.destZ = dumpsite.z;
            route.radius = EconomyConfig.getGunoierDumpsiteRadius();
            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(route.currentDestinationName, route.destX, route.destY, route.destZ, true), player);
            return;
        }
        if (DESTINATIONS.isEmpty()) {
            route.currentDestinationName = "";
            return;
        }
        ArrayList<JobDatabase.GunoierDestinationData> available = new ArrayList<JobDatabase.GunoierDestinationData>();
        for (JobDatabase.GunoierDestinationData dest : DESTINATIONS) {
            if (route.destinationHistory.contains(dest.name)) continue;
            available.add(dest);
        }
        if (available.isEmpty()) {
            available.addAll(DESTINATIONS);
        }
        Random rand = new Random();
        JobDatabase.GunoierDestinationData selected = (JobDatabase.GunoierDestinationData)available.get(rand.nextInt(available.size()));
        route.currentDestinationName = selected.name;
        route.destX = selected.x;
        route.destY = selected.y;
        route.destZ = selected.z;
        route.radius = selected.radius;
        route.destinationHistory.add(selected.name);
        if (route.destinationHistory.size() > 5) {
            route.destinationHistory.remove(0);
        }
        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(route.currentDestinationName, route.destX, route.destY, route.destZ, true), player);
    }

    public static void handleRequestAction(ServerPlayer player, String action) {
        UUID uuid = player.getUUID();
        boolean onDuty = GunoierRouteManager.isOnDuty(uuid);
        GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
        if (action.equals("START")) {
            if (onDuty) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Esti deja de serviciu!", true), player);
                return;
            }
            JobDatabase.getActiveJob(uuid).thenCombine(JobDatabase.getGunoierProgress(uuid), (activeJob, progress) -> {
                player.server.execute(() -> {
                    if (!"gunoier".equalsIgnoreCase((String)activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Gunoier!", true), player);
                        return;
                    }
                    if (GunoierRouteManager.startRoute(player, progress.level)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai inceput tura de gunoier!", false), player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la pornirea turei!", true), player);
                    }
                    GunoierRouteManager.syncGunoierData(player);
                });
                return null;
            });
        } else if (action.equals("STOP")) {
            if (!onDuty) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                return;
            }
            GunoierVehicleManager.despawnVehicleEntity(uuid, player.serverLevel());
            GunoierRouteManager.endRoute(uuid);
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai terminat tura de gunoier!", false), player);
            GunoierRouteManager.syncGunoierData(player);
        } else if (action.equals("SPAWN")) {
            if (!onDuty) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa incepi tura mai intai!", true), player);
                return;
            }
            GunoierVehicleManager.spawnVehicle(player);
        } else if (action.equals("DESPAWN")) {
            if (!onDuty) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                return;
            }
            GunoierVehicleManager.despawnVehicle(player);
        } else if (action.equals("GET_EMPTY_BAG")) {
            double distToContainerSq;
            if (!onDuty || route == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                return;
            }
            boolean hasBag = false;
            for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.isEmpty() || !s.is((Item)ModItems.GARBAGE_BAG_EMPTY.get()) && !s.is((Item)ModItems.GARBAGE_BAG_FULL.get())) continue;
                hasBag = true;
                break;
            }
            if (hasBag) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja un sac in inventar!", true), player);
                return;
            }
            if ("Rampa de gunoi".equals(route.currentDestinationName)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti lua saci la rampa de gunoi!", true), player);
                return;
            }
            Entity truck = GunoierVehicleManager.getSpawnedVehicle(player);
            if (truck == null || player.distanceToSqr(truck) > 36.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa camionul tau de gunoi!", true), player);
                return;
            }
            if (!route.currentDestinationName.isEmpty() && !route.currentDestinationName.equals("Rampa de gunoi") && (distToContainerSq = player.distanceToSqr(route.destX, route.destY, route.destZ)) > 225.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Parcheaza camionul la cel mult 15 blocuri de ghena!", true), player);
                return;
            }
            ItemStack emptyBag = new ItemStack((ItemLike)ModItems.GARBAGE_BAG_EMPTY.get());
            emptyBag.getOrCreateTag().putBoolean("IsJobItem", true);
            if (player.getInventory().add(emptyBag)) {
                route.isHoldingEmptyBag = true;
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai luat un sac gol. Mergi la ghena!", false), player);
            } else {
                ModNetwork.sendToPlayer(new PacketShowNotification("Inventarul tau este plin!", true), player);
            }
            GunoierRouteManager.syncGunoierData(player);
        } else if (action.equals("TIE_BAG")) {
            if (!onDuty || route == null) {
                return;
            }
            ItemStack held = player.getMainHandItem();
            if (held.isEmpty() || !held.is((Item)ModItems.GARBAGE_BAG_EMPTY.get())) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa tii sacul de gunoi gol in mana!", true), player);
                return;
            }
            double distSq = player.distanceToSqr(route.destX, route.destY, route.destZ);
            if (distSq > route.radius * route.radius * 2.5) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de ghena!", true), player);
                return;
            }
            ItemStack fullBag = new ItemStack((ItemLike)ModItems.GARBAGE_BAG_FULL.get());
            fullBag.getOrCreateTag().putBoolean("IsJobItem", true);
            if (player.level().isNight()) {
                fullBag.getOrCreateTag().putBoolean("IsNightBag", true);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, fullBag);
            route.isHoldingEmptyBag = false;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.GARBAGEBIN_CLOSE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai colectat gunoiul! Du sacul la camion.", false), player);
            GunoierRouteManager.syncGunoierData(player);
        } else if (action.equals("COMPRESS")) {
            double dz;
            double dy;
            double dx;
            double dist;
            double distToContainerSq;
            if (!onDuty || route == null) {
                return;
            }
            Entity truck = GunoierVehicleManager.getSpawnedVehicle(player);
            if (truck == null || player.distanceToSqr(truck) > 36.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa camionul de gunoi!", true), player);
                return;
            }
            if (!route.currentDestinationName.isEmpty() && !route.currentDestinationName.equals("Rampa de gunoi") && (distToContainerSq = player.distanceToSqr(route.destX, route.destY, route.destZ)) > 225.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul trebuie sa fie la cel mult 15 blocuri de ghena!", true), player);
                return;
            }
            int bagSlot = -1;
            for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.isEmpty() || !s.is((Item)ModItems.GARBAGE_BAG_FULL.get())) continue;
                bagSlot = i;
                break;
            }
            if (bagSlot == -1) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai niciun sac de gunoi plin in inventar!", true), player);
                return;
            }
            int maxBags = EconomyConfig.getGunoierMaxBagsForLevel(route.level);
            if (route.loadedBags >= maxBags) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul este deja plin! Mergi si descarca-l la Rampa de Gunoi.", true), player);
                return;
            }
            ItemStack bagStack = player.getInventory().getItem(bagSlot);
            boolean isNightBag = bagStack.hasTag() && bagStack.getTag().getBoolean("IsNightBag");
            bagStack.shrink(1);
            ++route.loadedBags;
            ++route.deliveredBags;
            if (isNightBag) {
                ++route.loadedNightBags;
            }
            BattlepassManager.onJobAction(player, "gunoier", "COLLECT", "ejobs:garbage_bag_full", 0, 1);
            BattlepassManager.onJobAction(player, "gunoier", "COLLECT", "garbage_bag", 0, 1);
            BattlepassManager.onJobAction(player, "gunoier", "COLLECT", "sac", 0, 1);
            BattlepassManager.onJobAction(player, "custom", "COLLECT", "ejobs:garbage_bag_full", 0, 1);
            if ((route.lastX != 0.0 || route.lastY != 0.0 || route.lastZ != 0.0) && (dist = Math.sqrt((dx = route.destX - route.lastX) * dx + (dy = route.destY - route.lastY) * dy + (dz = route.destZ - route.lastZ) * dz)) > 0.0 && dist < 10000.0) {
                route.routeDistance += dist;
            }
            route.lastX = route.destX;
            route.lastY = route.destY;
            route.lastZ = route.destZ;
            truck.getPersistentData().putInt("GunoierBagsCount", route.loadedBags);
            int maxBagsCurrent = EconomyConfig.getGunoierMaxBagsForLevel(route.level);
            ModNetwork.sendToPlayer(new PacketShowNotification("Sac compresat! Grad incarcare camion: " + route.loadedBags + "/" + maxBagsCurrent, false), player);
            player.playNotifySound(SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0f, 1.0f);
            GunoierRouteManager.selectNextDestination(route, player);
            GunoierRouteManager.syncGunoierData(player);
        } else if (action.equals("UNLOAD_TRUCK")) {
            double dz;
            double dy;
            double dx;
            double dist;
            if (!onDuty || route == null) {
                return;
            }
            Entity truck = GunoierVehicleManager.getSpawnedVehicle(player);
            if (truck == null || player.distanceToSqr(truck) > 64.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul tau de gunoi trebuie sa fie aproape!", true), player);
                return;
            }
            String world = player.level().dimension().location().toString();
            double rVal = EconomyConfig.getGunoierDumpsiteRadius();
            boolean atDumpsite = GunoierRouteManager.isAtStation("DUMPSITE", world, truck.getX(), truck.getY(), truck.getZ(), rVal * rVal);
            if (!atDumpsite) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa parchezi camionul la Rampa de Gunoi!", true), player);
                return;
            }
            if (route.loadedBags == 0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul este gol!", true), player);
                return;
            }
            if ((route.lastX != 0.0 || route.lastY != 0.0 || route.lastZ != 0.0) && (dist = Math.sqrt((dx = truck.getX() - route.lastX) * dx + (dy = truck.getY() - route.lastY) * dy + (dz = truck.getZ() - route.lastZ) * dz)) > 0.0 && dist < 10000.0) {
                route.routeDistance += dist;
            }
            route.lastX = truck.getX();
            route.lastY = truck.getY();
            route.lastZ = truck.getZ();
            double moneyPerBag = EconomyConfig.getGunoierMoneyPerDelivery() + EconomyConfig.getGunoierMoneyBonusForLevel(route.level);
            int xpPerBag = EconomyConfig.getGunoierXpPerDelivery();
            int unloadedCount = route.loadedBags;
            int unloadedNightCount = route.loadedNightBags;
            double basePay = (double)(unloadedCount - unloadedNightCount) * moneyPerBag + (double)unloadedNightCount * moneyPerBag * 1.1;
            double distanceMoney = route.routeDistance / 10.0 * EconomyConfig.getGunoierMoneyPer10Blocks();
            double unboostedPay = basePay + distanceMoney;
            double pay = JobBoostHelper.applyBoost(player, "gunoier", unboostedPay);
            int xp = unloadedCount * xpPerBag;
            route.loadedBags = 0;
            route.loadedNightBags = 0;
            route.routeDistance = 0.0;
            truck.getPersistentData().putInt("GunoierBagsCount", 0);
            JobDatabase.incrementGunoierStats(uuid, unloadedCount, unloadedNightCount, pay, xp).thenRun(() -> player.server.execute(() -> {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camion golit! +" + EconomyConfig.formatMoney(pay) + " Lei (din care " + EconomyConfig.formatMoney(distanceMoney) + " Lei distanta), +" + xp + " XP", false), player);
                player.playNotifySound(SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 1.0f, 1.0f);
                BattlepassManager.onJobAction(player, "gunoier", "UNLOAD", "dumpsite", 0, 1);
                BattlepassManager.onJobAction(player, "gunoier", "UNLOAD", "ejobs:garbage_bag_full", 0, unloadedCount > 0 ? unloadedCount : 1);
                BattlepassManager.onJobAction(player, "custom", "UNLOAD", "dumpsite", 0, 1);
                GunoierRouteManager.selectNextDestination(route, player);
                GunoierRouteManager.syncGunoierData(player);
            }));
        }
    }

    public static void syncGunoierData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getGunoierProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = GunoierRouteManager.isOnDuty(uuid);
            boolean hasTruck = GunoierVehicleManager.hasSpawnedVehicle(uuid);
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "gunoier");
            int maxXP = EconomyConfig.getGunoierXpRequiredForLevel(progress.level);
            ModNetwork.sendToPlayer(new PacketSyncGunoierStats(progress.level, progress.xp, maxXP, progress.deliveredBags, progress.unpaidMoney, progress.unpaidXp, onDuty, hasTruck, progress.totalMoney, progress.unpaidDelivered, progress.unpaidNightDelivered, boost), targetPlayer);
            if (onDuty) {
                GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
                if (route != null) {
                    route.level = progress.level;
                    int currentMax = EconomyConfig.getGunoierMaxBagsForLevel(route.level);
                    boolean atDumpsite = "Rampa de gunoi".equals(route.currentDestinationName);
                    if (atDumpsite && route.loadedBags < currentMax) {
                        GunoierRouteManager.selectNextDestination(route, targetPlayer);
                    } else if (!atDumpsite && route.loadedBags >= currentMax) {
                        GunoierRouteManager.selectNextDestination(route, targetPlayer);
                    }
                    ModNetwork.sendToPlayer(new PacketSyncGunoierRoute(route.currentDestinationName, route.destX, route.destY, route.destZ, route.radius, route.isLoaded, route.deliveredBags, route.loadedBags, currentMax), targetPlayer);
                }
            } else {
                ModNetwork.sendToPlayer(new PacketSyncGunoierRoute("", 0.0, 0.0, 0.0, 0.0, false, 0, 0, EconomyConfig.getGunoierMaxBagsForLevel(progress.level)), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync gunoier data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        ACTIVE_ROUTES.clear();
        DESTINATIONS = new ArrayList<JobDatabase.GunoierDestinationData>();
        STATIONS = new ArrayList<JobDatabase.GunoierStationData>();
    }

    public static class GunoierRoute {
        public final UUID playerUuid;
        public int level;
        public String currentDestinationName = "";
        public double destX;
        public double destY;
        public double destZ;
        public double radius;
        public boolean isLoaded = false;
        public int deliveredBags = 0;
        public int loadedBags = 0;
        public int loadedNightBags = 0;
        public final List<String> destinationHistory = new ArrayList<String>();
        public boolean eligibleForReturnReward = false;
        public double routeDistance = 0.0;
        public double lastDeliveryPay = 0.0;
        public double lastX;
        public double lastY;
        public double lastZ;
        public boolean isHoldingEmptyBag = false;

        public GunoierRoute(UUID playerUuid, int level) {
            this.playerUuid = playerUuid;
            this.level = level;
        }
    }
}
