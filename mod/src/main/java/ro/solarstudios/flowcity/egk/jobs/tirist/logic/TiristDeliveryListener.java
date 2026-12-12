package ro.solarstudios.flowcity.egk.jobs.tirist.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane.CamionTransport_1_Entity;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class TiristDeliveryListener {
    private static final Set<UUID> distanceWarnedPlayers = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        block14: {
            ServerLevel level;
            CamionTransport_1_Entity truck;
            TiristRouteManager.TiristRoute route;
            ServerPlayer serverPlayer;
            block16: {
                double r;
                double dz;
                double dy;
                double dx;
                UUID uuid;
                block15: {
                    double r2;
                    double dz2;
                    double distSq;
                    if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
                        return;
                    }
                    Player player = event.player;
                    uuid = player.getUUID();
                    if (player.tickCount % 20 != 0 || !TiristRouteManager.isOnDuty(uuid)) break block14;
                    serverPlayer = (ServerPlayer)player;
                    route = TiristRouteManager.getActiveRoute(uuid);
                    if (route == null) {
                        return;
                    }
                    Entity truckEntity = TiristVehicleManager.getSpawnedTruck(serverPlayer);
                    if (truckEntity != null) {
                        double distSq2 = player.distanceToSqr(truckEntity);
                        double warnDistSq = 900.0;
                        double cancelDistSq = 2500.0;
                        if (distSq2 > cancelDistSq) {
                            TiristVehicleManager.despawnTruckEntity(uuid, serverPlayer.serverLevel());
                            TiristRouteManager.endRoute(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Tura de tirist a fost anulata deoarece te-ai indepartat prea mult de camion!", true), serverPlayer);
                            TiristRouteManager.syncTiristData(serverPlayer);
                            distanceWarnedPlayers.remove(uuid);
                            return;
                        }
                        if (distSq2 > warnDistSq) {
                            if (!distanceWarnedPlayers.contains(uuid)) {
                                distanceWarnedPlayers.add(uuid);
                                ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai indepartat de camion! Intoarce-te, altfel tura va fi anulata si camionul sters (limita 50m)!", true), serverPlayer);
                            }
                        } else {
                            distanceWarnedPlayers.remove(uuid);
                        }
                    } else {
                        distanceWarnedPlayers.remove(uuid);
                    }
                    Entity entity = player.getVehicle();
                    if (!(entity instanceof CamionTransport_1_Entity)) break block14;
                    truck = (CamionTransport_1_Entity)entity;
                    level = serverPlayer.serverLevel();
                    if (!route.isLoaded) break block15;
                    if (route.currentDestinationName.isEmpty() || route.currentDestinationName.startsWith("Parcare") || route.currentDestinationName.equals("Depozit (Incarcare)") || !((distSq = (dx = truck.getX() - route.destX) * dx + (dy = truck.getY() - route.destY) * dy + (dz2 = truck.getZ() - route.destZ) * dz2) <= (r2 = route.radius) * r2)) break block14;
                    route.isLoaded = false;
                    ++route.deliveredContainers;
                    route.eligibleForReturnReward = true;
                    BattlepassManager.onJobAction(serverPlayer, "tirist", "DELIVER", "container", 0, 1);
                    truck.setContainerType(0);
                    if (!route.currentDestinationName.isEmpty()) {
                        route.destinationHistory.add(route.currentDestinationName);
                        if (route.destinationHistory.size() > 5) {
                            route.destinationHistory.remove(0);
                        }
                    }
                    level.playSound(null, truck.getX(), truck.getY(), truck.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 0.8f);
                    level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, truck.getX(), truck.getY() + 1.5, truck.getZ(), 25, 0.5, 0.5, 0.5, 0.05);
                    double moneyRate = EconomyConfig.getTiristMoneyPerDelivery();
                    double xpRate = EconomyConfig.getTiristXpPerDelivery();
                    double distance = route.routeDistance;
                    double basePay = distance / 100.0 * moneyRate;
                    double pay = JobBoostHelper.applyBoost(serverPlayer, "tirist", basePay);
                    int xp = (int)Math.round(distance / 100.0 * xpRate);
                    route.lastDeliveryPay = pay;
                    MinecraftServer server = serverPlayer.server;
                    ((CompletableFuture)JobDatabase.incrementTiristStats(uuid, 1, pay, xp).thenRun(() -> server.execute(() -> {
                        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer == null) {
                            return;
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Container livrat! Ai primit %.2f Lei si %d XP (Distanta: %.0fm). Intoarce-te la depozit pentru bonus.", pay, xp, distance), false), targetPlayer);
                        JobDatabase.TiristStationData warehouseStation = TiristRouteManager.getStation("WAREHOUSE");
                        if (warehouseStation != null) {
                            route.currentDestinationName = "Depozit (Incarcare)";
                            route.destX = warehouseStation.x;
                            route.destY = warehouseStation.y;
                            route.destZ = warehouseStation.z;
                            route.radius = 8.0;
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Depozit", warehouseStation.x, warehouseStation.y, warehouseStation.z, true), targetPlayer);
                        } else {
                            route.currentDestinationName = "";
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                        }
                        TiristRouteManager.syncTiristData(targetPlayer);
                    }))).exceptionally(throwable -> {
                        EJobs.LOGGER.error("Failed to increment stats for tirist: " + String.valueOf(uuid), throwable);
                        return null;
                    });
                    break block14;
                }
                if (!route.currentDestinationName.equals("Depozit (Incarcare)")) break block16;
                dx = truck.getX() - route.destX;
                double distSq = dx * dx + (dy = truck.getY() - route.destY) * dy + (dz = truck.getZ() - route.destZ) * dz;
                if (!(distSq <= (r = route.radius) * r)) break block14;
                if (route.eligibleForReturnReward) {
                    route.eligibleForReturnReward = false;
                    double returnBonus = route.lastDeliveryPay * 0.25;
                    route.lastDeliveryPay = 0.0;
                    MinecraftServer server = serverPlayer.server;
                    ((CompletableFuture)JobDatabase.incrementTiristStats(uuid, 0, returnBonus, 0).thenRun(() -> server.execute(() -> {
                        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer == null) {
                            return;
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Bonus: +%.2f Lei pentru returnarea camionului la depozit!", returnBonus), false), targetPlayer);
                        route.currentDestinationName = "";
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                        TiristRouteManager.syncTiristData(targetPlayer);
                    }))).exceptionally(throwable -> {
                        EJobs.LOGGER.error("Failed to increment return stats for tirist: " + String.valueOf(uuid), throwable);
                        return null;
                    });
                } else {
                    route.currentDestinationName = "";
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), serverPlayer);
                    TiristRouteManager.syncTiristData(serverPlayer);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai ajuns la depozit. Vorbeste cu NPC-ul pentru incarcare.", false), serverPlayer);
                }
                break block14;
            }
            if (route.currentDestinationName.isEmpty() || route.currentDestinationName.startsWith("Parcare")) {
                String worldName = level.dimension().location().toString();
                for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
                    JobDatabase.TiristStationData warehouseStation;
                    if (!s.type.equalsIgnoreCase("LOAD") || !s.world.equals(worldName)) continue;
                    double dx = truck.getX() - s.x;
                    double dy = truck.getY() - s.y;
                    double dz = truck.getZ() - s.z;
                    if (!(dx * dx + dz * dz <= 64.0) || !(Math.abs(dy) <= 4.0) || (warehouseStation = TiristRouteManager.getStation("WAREHOUSE")) == null) continue;
                    route.currentDestinationName = "Depozit (Incarcare)";
                    route.destX = warehouseStation.x;
                    route.destY = warehouseStation.y;
                    route.destZ = warehouseStation.z;
                    route.radius = 8.0;
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Depozit", warehouseStation.x, warehouseStation.y, warehouseStation.z, true), serverPlayer);
                    TiristRouteManager.syncTiristData(serverPlayer);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Camion parcat! Mergi la depozit pentru incarcare.", false), serverPlayer);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            UUID uuid = player.getUUID();
            TiristVehicleManager.despawnTruckEntity(uuid, serverPlayer.serverLevel());
            TiristRouteManager.endRoute(uuid);
            distanceWarnedPlayers.remove(uuid);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        UUID entityUuid;
        boolean isActive;
        Entity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (entity.getPersistentData().getBoolean("IsTiristTruck") && !(isActive = TiristVehicleManager.isTruckTracked(entityUuid = entity.getUUID()))) {
            event.setCanceled(true);
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getEntityBeingMounted() instanceof CamionTransport_1_Entity && event.getEntityMounting() instanceof Player) {
            String ownerUuidStr;
            Entity vehicle = event.getEntityBeingMounted();
            Player player = (Player)event.getEntityMounting();
            if (vehicle.getPersistentData().getBoolean("IsTiristTruck") && vehicle.getPersistentData().contains("egk_owner_uuid") && !(ownerUuidStr = vehicle.getPersistentData().getString("egk_owner_uuid")).equals(player.getUUID().toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (!player.level().isClientSide && player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce camionul de job al altui jucator!", true), serverPlayer);
                }
            }
        }
    }
}
