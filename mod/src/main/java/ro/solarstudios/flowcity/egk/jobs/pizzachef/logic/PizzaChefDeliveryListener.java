package ro.solarstudios.flowcity.egk.jobs.pizzachef.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike.MopedEntity;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PizzaChefDeliveryListener {
    private static final Set<UUID> warnedPlayers = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        UUID uuid = player.getUUID();
        if (!PizzaChefRouteManager.isOnDuty(uuid)) {
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer)player;
        PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
        if (route == null) {
            return;
        }
        ServerLevel level = serverPlayer.serverLevel();
        if (route.makingStage == 3 && route.ovenCooking && !route.ovenCookingDone) {
            long elapsedMs = System.currentTimeMillis() - route.ovenStartTime;
            float elapsedSec = (float)elapsedMs / 1000.0f;
            float targetTime = PizzaChefDeliveryListener.getTargetTimeForPizzaServer(route.activePizzaName);
            String oldState = route.bakedState;
            route.bakedState = elapsedSec < targetTime * 0.8f ? "raw" : (elapsedSec <= targetTime * 1.2f ? "perfect" : "burnt");
            if (!route.bakedState.equals(oldState)) {
                PizzaChefRouteManager.syncPizzaChefData(serverPlayer);
            }
            route.ovenFuel = 100;
            if (!route.ovenCookingDone && elapsedSec >= route.ovenSetTime) {
                route.ovenCookingDone = true;
                float targetTemp = PizzaChefDeliveryListener.getTargetTempForPizzaServer(route.activePizzaName);
                float tempDiff = Math.abs(route.ovenSetTemp - targetTemp);
                float timeDiff = Math.abs(route.ovenSetTime - targetTime);
                int rating = 5;
                if (tempDiff > 40.0f || timeDiff > 8.0f) {
                    rating = 1;
                } else if (tempDiff > 25.0f || timeDiff > 5.0f) {
                    rating = 3;
                } else if (tempDiff > 10.0f || timeDiff > 3.0f) {
                    rating = 4;
                }
                route.pizzaQuality = Math.min(route.pizzaQuality, rating);
                route.bakedState = elapsedSec < targetTime * 0.8f ? "raw" : (elapsedSec <= targetTime * 1.2f ? "perfect" : "burnt");
                ModNetwork.sendToPlayer(new PacketShowNotification("Pizza s-a copt! Deschide cuptorul pentru a o scoate.", false), serverPlayer);
                PizzaChefRouteManager.syncPizzaChefData(serverPlayer);
            }
        }
        if (player.tickCount % 20 == 0) {
            double dz;
            double dy;
            double dx;
            double distSq;
            UUID mopedUuid = PizzaChefVehicleManager.getMopedUuid(uuid);
            if (mopedUuid != null) {
                Entity ent = level.getEntity(mopedUuid);
                if (ent != null && ent.getPersistentData().getBoolean("IsPizzaMoped")) {
                    double cancelDistSq;
                    double distSq2 = player.distanceToSqr(ent);
                    boolean isDelivering = route.makingStage == 5;
                    double warnDistSq = isDelivering ? 900.0 : 3600.0;
                    cancelDistSq = isDelivering ? 2500.0 : 10000.0;
                    if (distSq2 > cancelDistSq) {
                        PizzaChefVehicleManager.despawnMopedEntity(uuid, level);
                        PizzaChefRouteManager.endRoute(uuid);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Tura de pizza chef a fost anulata pentru ca te-ai indepartat prea mult de moped!", true), serverPlayer);
                        PizzaChefRouteManager.syncPizzaChefData(serverPlayer);
                        warnedPlayers.remove(uuid);
                        return;
                    }
                    if (distSq2 > warnDistSq) {
                        if (!warnedPlayers.contains(uuid)) {
                            warnedPlayers.add(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai indepartat de moped! Intoarce-te, altfel tura va fi anulata (limita " + (isDelivering ? "50m" : "100m") + ")!", true), serverPlayer);
                        }
                    } else {
                        warnedPlayers.remove(uuid);
                    }
                }
            } else {
                route.mopedDespawnTimer = -1;
                warnedPlayers.remove(uuid);
            }
            if (route.makingStage == 5 && route.pizzaTemp > 0) {
                int coolInterval;
                coolInterval = route.upgradeThermal >= 1 ? 80 : 40;
                if (player.tickCount % coolInterval == 0) {
                    --route.pizzaTemp;
                }
            }
            if (route.makingStage == 5 && route.isLoaded && !route.currentDestinationName.isEmpty() && (distSq = (dx = player.getX() - route.destX) * dx + (dy = player.getY() - route.destY) * dy + (dz = player.getZ() - route.destZ) * dz) <= route.radius * route.radius) {
                ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (!held.is((Item)ModItems.PIZZA_BAG.get())) {
                    if (player.tickCount % 60 == 0) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa tii cutia de pizza in mana pentru a o livra clientului!", true), serverPlayer);
                    }
                    return;
                }
                int itemQuality = 5;
                if (held.getTag() != null) {
                    itemQuality = held.getTag().getInt("pizza_quality");
                }
                int finalQuality = itemQuality;
                held.shrink(1);
                route.isLoaded = false;
                route.makingStage = 0;
                route.destinationHistory.add(route.currentDestinationName);
                if (route.destinationHistory.size() > 5) {
                    route.destinationHistory.remove(0);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 0.8f);
                level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.5, 0.5, 0.5, 0.05);
                double baseMoney = EconomyConfig.getPizzaChefMoneyPerDelivery();
                String deliveredPizza = route.activePizzaName;
                if (EconomyConfig.getPizzaChefPizzaPrices().containsKey(deliveredPizza)) {
                    baseMoney = EconomyConfig.getPizzaChefPizzaPrices().get(deliveredPizza);
                }
                double baseXp = EconomyConfig.getPizzaChefXpPerDelivery();
                String pWorldName = serverPlayer.level().dimension().location().toString();
                JobDatabase.PizzaChefStationData startStation = PizzaChefRouteManager.getStation("dough", pWorldName);
                if (startStation == null) {
                    for (JobDatabase.PizzaChefStationData station : PizzaChefRouteManager.getStations()) {
                        if (!station.world.equalsIgnoreCase(pWorldName)) continue;
                        startStation = station;
                        break;
                    }
                }
                double distance = 0.0;
                double distanceMoney = 0.0;
                if (startStation != null) {
                    double deltaX = route.destX - startStation.x;
                    double deltaY = route.destY - startStation.y;
                    double deltaZ = route.destZ - startStation.z;
                    distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
                    distanceMoney = distance / 10.0 * EconomyConfig.getPizzaChefMoneyPer10Blocks();
                }
                double qualityMult = 1.0;
                if (EconomyConfig.getPizzaChefStarMultipliers().containsKey(finalQuality)) {
                    qualityMult = EconomyConfig.getPizzaChefStarMultipliers().get(finalQuality);
                } else {
                    switch (finalQuality) {
                        case 5: {
                            qualityMult = 1.5;
                            break;
                        }
                        case 4: {
                            qualityMult = 1.2;
                            break;
                        }
                        case 3: {
                            qualityMult = 1.0;
                            break;
                        }
                        case 2: {
                            qualityMult = 0.7;
                            break;
                        }
                        case 1: {
                            qualityMult = 0.4;
                        }
                    }
                }
                double tempMult = 1.0;
                if (route.pizzaTemp >= 80) {
                    tempMult = 1.2;
                } else if (route.pizzaTemp < 30) {
                    tempMult = 0.8;
                }
                double unboostedMoney = (baseMoney + distanceMoney) * qualityMult * tempMult;
                double finalMoney = JobBoostHelper.applyBoost(serverPlayer, "pizzachef", unboostedMoney);
                int finalXp = (int)Math.round(baseXp * qualityMult * tempMult);
                route.currentDestinationName = "";
                route.activePizzaName = "";
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", deliveredPizza, finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", "ejobs:pizza", finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", "ejobs:pizza_bag", finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", "pizza", finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", "pizza_bag", finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "pizzachef", "DELIVER", "all", finalQuality, 1);
                BattlepassManager.onJobAction(serverPlayer, "custom", "DELIVER", "ejobs:pizza", finalQuality, 1);
                MinecraftServer server = serverPlayer.server;
                double finalDistanceMoney = distanceMoney;
                double finalQualityMult = qualityMult;
                double finalTempMult = tempMult;
                ((CompletableFuture)JobDatabase.incrementPizzaChefStats(uuid, 1, finalMoney, finalXp).thenRun(() -> server.execute(() -> {
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                    if (targetPlayer == null) {
                        return;
                    }
                    String notificationMsg = finalDistanceMoney > 0.0 ? String.format("Pizza livrata! +%.2f Lei (+%.2f Lei distanta) si +%d XP (Calitate: %d stele, Temp: %d%%).", finalMoney, finalDistanceMoney * finalQualityMult * finalTempMult, finalXp, finalQuality, route.pizzaTemp) : String.format("Pizza livrata! +%.2f Lei si +%d XP (Calitate: %d stele, Temp: %d%%).", finalMoney, finalXp, finalQuality, route.pizzaTemp);
                    ModNetwork.sendToPlayer(new PacketShowNotification(notificationMsg, false), targetPlayer);
                    String gpsWorldName = targetPlayer.level().dimension().location().toString();
                    JobDatabase.PizzaChefStationData gpsDoughStation = PizzaChefRouteManager.getStation("dough", gpsWorldName);
                    if (gpsDoughStation != null) {
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Pizzerie", gpsDoughStation.x, gpsDoughStation.y, gpsDoughStation.z, true), targetPlayer);
                    } else {
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                    }
                    PizzaChefRouteManager.syncPizzaChefData(targetPlayer);
                }))).exceptionally(throwable -> {
                    EJobs.LOGGER.error("Failed to increment pizzachef stats for " + String.valueOf(uuid), throwable);
                    server.execute(() -> {
                        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer != null && !targetPlayer.isRemoved()) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la salvarea progresului in baza de date!", true), targetPlayer);
                        }
                    });
                    return null;
                });
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            UUID uuid = player.getUUID();
            PizzaChefVehicleManager.despawnMopedEntity(uuid, serverPlayer.serverLevel());
            PizzaChefRouteManager.endRoute(uuid);
            warnedPlayers.remove(uuid);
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
        if (entity.getPersistentData().getBoolean("IsPizzaMoped") && !(isActive = PizzaChefVehicleManager.isVehicleTracked(entityUuid = entity.getUUID()))) {
            event.setCanceled(true);
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getEntityBeingMounted() != null && event.getEntityMounting() instanceof Player) {
            String ownerUuidStr;
            Entity vehicle = event.getEntityBeingMounted();
            Player player = (Player)event.getEntityMounting();
            if (vehicle.getPersistentData().getBoolean("IsPizzaMoped") && vehicle.getPersistentData().contains("egk_owner_uuid") && !(ownerUuidStr = vehicle.getPersistentData().getString("egk_owner_uuid")).equals(player.getUUID().toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (!player.level().isClientSide && player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce mopedul de job al altui jucator!", true), serverPlayer);
                }
            }
        }
    }

    private static float getTargetTempForPizzaServer(String pizzaName) {
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            return 350.0f;
        }
        if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            return 380.0f;
        }
        if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            return 400.0f;
        }
        return 420.0f;
    }

    private static float getTargetTimeForPizzaServer(String pizzaName) {
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            return 15.0f;
        }
        if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            return 20.0f;
        }
        if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            return 25.0f;
        }
        return 30.0f;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack held;
        String ownerUuidStr;
        MopedEntity moped;
        Entity target = event.getTarget();
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (target instanceof MopedEntity && (moped = (MopedEntity)target).getPersistentData().getBoolean("IsPizzaMoped") && (ownerUuidStr = moped.getPersistentData().getString("egk_owner_uuid")).equals(player.getUUID().toString()) && (held = player.getItemInHand(InteractionHand.MAIN_HAND)).is((Item)ModItems.PIZZA_BAG.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (moped.hasPizzaBag()) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Mopedul are deja o cutie de pizza!", true), (ServerPlayer)player);
                return;
            }
            CompoundTag tag = held.getTag();
            int quality = tag != null ? tag.getInt("pizza_quality") : 5;
            String pName = tag != null ? tag.getString("pizza_name") : "";
            moped.setPizzaBag(true);
            moped.getPersistentData().putInt("pizza_quality", quality);
            moped.getPersistentData().putString("pizza_name", pName);
            held.shrink(1);
            PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(player.getUUID());
            if (route != null) {
                route.isLoaded = true;
                if (route.currentDestinationName.isEmpty()) {
                    PizzaChefRouteManager.selectNextDestination(route);
                }
                PizzaChefRouteManager.syncPizzaChefData((ServerPlayer)player);
                if (!route.currentDestinationName.isEmpty()) {
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare Pizza", route.destX, route.destY, route.destZ, true), (ServerPlayer)player);
                }
            }
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 1.0f, 1.0f);
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai pus pizza pe moped! Mergi la destinatie.", false), (ServerPlayer)player);
        }
    }

    @SubscribeEvent
    public static void onEntityAttack(AttackEntityEvent event) {
        String ownerUuidStr;
        MopedEntity moped;
        Entity target = event.getTarget();
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (target instanceof MopedEntity && (moped = (MopedEntity)target).getPersistentData().getBoolean("IsPizzaMoped") && (ownerUuidStr = moped.getPersistentData().getString("egk_owner_uuid")).equals(player.getUUID().toString()) && moped.hasPizzaBag()) {
            double dz;
            double dy;
            event.setCanceled(true);
            PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(player.getUUID());
            if (route == null) {
                return;
            }
            double dx = target.getX() - route.destX;
            double distSq = dx * dx + (dy = target.getY() - route.destY) * dy + (dz = target.getZ() - route.destZ) * dz;
            if (distSq > 100.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti destul de aproape de client pentru a lua cutia (maxim 10m)!", true), (ServerPlayer)player);
                return;
            }
            moped.setPizzaBag(false);
            int quality = moped.getPersistentData().getInt("pizza_quality");
            String pName = moped.getPersistentData().getString("pizza_name");
            ItemStack bagStack = new ItemStack((ItemLike)ModItems.PIZZA_BAG.get());
            CompoundTag tag = bagStack.getOrCreateTag();
            tag.putString("pizza_name", pName);
            tag.putInt("pizza_quality", quality);
            tag.putBoolean("IsJobItem", true);
            if (!player.getInventory().add(bagStack)) {
                player.spawnAtLocation(bagStack);
            }
            player.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.PLAYERS, 1.0f, 1.0f);
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai luat cutia de pizza de pe moped. Livreaz-o clientului!", false), (ServerPlayer)player);
            PizzaChefRouteManager.syncPizzaChefData((ServerPlayer)player);
        }
    }
}
