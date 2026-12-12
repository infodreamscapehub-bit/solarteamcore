package ro.solarstudios.flowcity.egk.jobs.pizzachef.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike.DirtBikeEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike.MopedEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PizzaChefVehicleManager {
    private static final Map<UUID, UUID> playerMopeds = new ConcurrentHashMap<UUID, UUID>();

    public static void spawnMoped(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getPizzaChefProgress(playerUuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            ServerLevel currentLevel = targetPlayer.serverLevel();
            PizzaChefVehicleManager.despawnMopedEntity(playerUuid, currentLevel);
            JobDatabase.PizzaChefStationData spawnStation = PizzaChefVehicleManager.getSpawnLocation(currentLevel);
            if (spawnStation == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de spawn vehicul nu a fost configurata de admin!", true), targetPlayer);
                return;
            }
            if (!PizzaChefVehicleManager.isLocationFree(currentLevel, spawnStation.x, spawnStation.y, spawnStation.z)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de spawn este blocata de un alt vehicul!", true), targetPlayer);
                return;
            }
            try {
                MotorcycleEntity vehicle;
                boolean hasEngineUpgrade;
                int jobLevel = progress.level;
                Item wheelItem;
                hasEngineUpgrade = progress.upgradeEngine >= 1;
                if (jobLevel < 5) {
                    Item engineItem;
                    MopedEntity moped = (MopedEntity)((EntityType)ModEntities.MOPED.get()).create((Level)currentLevel);
                    if (moped == null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la crearea mopedului!", true), targetPlayer);
                        return;
                    }
                    wheelItem = (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.WHEEL_ORIGINAL.get();
                    Item item = engineItem = hasEngineUpgrade ? (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.DIAMOND_LARGE_ENGINE.get() : (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.IRON_LARGE_ENGINE.get();
                    if (hasEngineUpgrade) {
                        wheelItem = (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.WHEEL_ORIGINAL_STAGE_3.get();
                    } else if (jobLevel >= 3) {
                        wheelItem = (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.WHEEL_ORIGINAL_STAGE_2.get();
                    }
                    moped.setWheelStack(new ItemStack((ItemLike)wheelItem));
                    moped.setEngineStack(new ItemStack((ItemLike)engineItem));
                    moped.setFuelCapacity(15000.0f);
                    moped.setCurrentFuel(15000.0f);
                    vehicle = moped;
                } else {
                    DirtBikeEntity bike = (DirtBikeEntity)((EntityType)ModEntities.DIRT_BIKE.get()).create((Level)currentLevel);
                    if (bike == null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la crearea dirtbike-ului!", true), targetPlayer);
                        return;
                    }
                    wheelItem = hasEngineUpgrade ? (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.RACING_WHEEL.get() : (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.WHEEL_ORIGINAL_STAGE_3.get();
                    Item engineItem = hasEngineUpgrade ? (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.NETHERITE_LARGE_ENGINE.get() : (Item)ro.solarstudios.flowcity.fvehicle.init.ModItems.GOLD_LARGE_ENGINE.get();
                    bike.setWheelStack(new ItemStack((ItemLike)wheelItem));
                    bike.setEngineStack(new ItemStack((ItemLike)engineItem));
                    bike.setFuelCapacity(20000.0f);
                    bike.setCurrentFuel(20000.0f);
                    vehicle = bike;
                }
                if (vehicle instanceof VehicleEntity) {
                    VehicleEntity ve = vehicle;
                    ve.setColor(progress.upgradeNeon >= 1 ? 65535 : 9056286);
                }
                vehicle.moveTo(spawnStation.x, spawnStation.y, spawnStation.z, spawnStation.yaw, 0.0f);
                vehicle.setYRot(spawnStation.yaw);
                if (vehicle instanceof MotorcycleEntity) {
                    ((MotorcycleEntity)vehicle).setYRot(spawnStation.yaw);
                    ((MotorcycleEntity)vehicle).setYBodyRot(spawnStation.yaw);
                    ((MotorcycleEntity)vehicle).setYHeadRot(spawnStation.yaw);
                }
                vehicle.getPersistentData().putString("egk_owner_uuid", playerUuid.toString());
                vehicle.getPersistentData().putBoolean("IsJobVehicle", true);
                vehicle.getPersistentData().putBoolean("IsPizzaMoped", true);
                vehicle.setCustomName((Component)Component.literal((String)("Vehicul Pizza - " + targetPlayer.getName().getString())));
                vehicle.setCustomNameVisible(true);
                playerMopeds.put(playerUuid, vehicle.getUUID());
                boolean success = currentLevel.addFreshEntity((Entity)vehicle);
                if (!success) {
                    playerMopeds.remove(playerUuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Minecraft a respins spawnarea vehiculului!", true), targetPlayer);
                    return;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Mopedul tau a fost spawnat! Urca si livreaza pizza.", false), targetPlayer);
                PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(playerUuid);
                if (route != null && route.makingStage == 5) {
                    if (!route.isLoaded) {
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Moped", vehicle.getX(), vehicle.getY(), vehicle.getZ(), true), targetPlayer);
                    } else {
                        if (route.currentDestinationName.isEmpty()) {
                            PizzaChefRouteManager.selectNextDestination(route);
                        }
                        if (!route.currentDestinationName.isEmpty()) {
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare Pizza", route.destX, route.destY, route.destZ, true), targetPlayer);
                        }
                    }
                }
                PizzaChefRouteManager.syncPizzaChefData(targetPlayer);
            }
            catch (Exception e) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Exceptie spawn: " + e.getMessage(), true), targetPlayer);
                EJobs.LOGGER.error("Exception in PizzaChef spawnVehicle", (Throwable)e);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to fetch pizzachef progress for spawn", throwable);
            return null;
        });
    }

    public static boolean despawnMoped(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        Entity moped = null;
        UUID mopedUuid = playerMopeds.get(playerUuid);
        if (mopedUuid != null) {
            moped = level.getEntity(mopedUuid);
        }
        if (moped == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit niciun vehicul spawned de despawnat!", true), player);
            return false;
        }
        boolean nearDespawn = false;
        for (JobDatabase.PizzaChefStationData station : PizzaChefRouteManager.getStations()) {
            double dz;
            double dy;
            double dx;
            if (!station.type.equalsIgnoreCase("despawn") || !station.world.equals(level.dimension().location().toString()) || !((dx = player.getX() - station.x) * dx + (dy = player.getY() - station.y) * dy + (dz = player.getZ() - station.z) * dz <= 64.0)) continue;
            nearDespawn = true;
            break;
        }
        if (!nearDespawn && !player.hasPermissions(2)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa o statie de returnare (despawn)!", true), player);
            return false;
        }
        moped.discard();
        playerMopeds.remove(playerUuid);
        ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul tau a fost returnat cu succes.", false), player);
        PizzaChefRouteManager.syncPizzaChefData(player);
        return true;
    }

    public static void despawnMopedEntity(UUID playerUuid, ServerLevel level) {
        UUID mopedUuid = playerMopeds.remove(playerUuid);
        if (mopedUuid != null) {
            Entity ent = level.getEntity(mopedUuid);
            if (ent == null && level.getServer() != null) {
                ServerLevel sl;
                Iterator iterator = level.getServer().getAllLevels().iterator();
                while (iterator.hasNext() && (ent = (sl = (ServerLevel)iterator.next()).getEntity(mopedUuid)) == null) {
                }
            }
            if (ent != null) {
                MopedEntity moped;
                if (ent instanceof MopedEntity && (moped = (MopedEntity)ent).hasPizzaBag()) {
                    int quality = moped.getPersistentData().getInt("pizza_quality");
                    String pName = moped.getPersistentData().getString("pizza_name");
                    ItemStack bagStack = new ItemStack((ItemLike)ModItems.PIZZA_BAG.get());
                    CompoundTag tag = bagStack.getOrCreateTag();
                    tag.putString("pizza_name", pName);
                    tag.putInt("pizza_quality", quality);
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerUuid);
                    if (player != null && !player.isRemoved()) {
                        if (!player.getInventory().add(bagStack)) {
                            player.spawnAtLocation(bagStack);
                        }
                    } else {
                        ent.spawnAtLocation(bagStack);
                    }
                }
                ent.discard();
            }
        }
    }

    public static boolean isLocationFree(ServerLevel level, double x, double y, double z) {
        AABB aabb = new AABB(x - 1.5, y - 0.5, z - 1.5, x + 1.5, y + 1.5, z + 1.5);
        return level.getEntitiesOfClass(Entity.class, aabb, e -> e.getPersistentData().getBoolean("IsJobVehicle")).isEmpty();
    }

    public static JobDatabase.PizzaChefStationData getSpawnLocation(ServerLevel level) {
        String currentWorld = level.dimension().location().toString();
        JobDatabase.PizzaChefStationData fallback = null;
        for (JobDatabase.PizzaChefStationData station : PizzaChefRouteManager.getStations()) {
            if (!station.type.equalsIgnoreCase("spawn") || !station.world.equalsIgnoreCase(currentWorld)) continue;
            if (PizzaChefVehicleManager.isLocationFree(level, station.x, station.y, station.z)) {
                return station;
            }
            if (fallback != null) continue;
            fallback = station;
        }
        return fallback;
    }

    public static boolean hasSpawnedMoped(UUID playerUuid) {
        return playerMopeds.containsKey(playerUuid);
    }

    public static UUID getMopedUuid(UUID playerUuid) {
        return playerMopeds.get(playerUuid);
    }

    public static boolean isVehicleTracked(UUID mopedUuid) {
        return playerMopeds.containsValue(mopedUuid);
    }

    public static void clearActiveVehicles() {
        playerMopeds.clear();
    }
}
