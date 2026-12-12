package ro.solarstudios.flowcity.egk.jobs.tirist.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane.CamionTransport_1_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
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
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class TiristVehicleManager {
    private static final Map<UUID, UUID> playerTrucks = new ConcurrentHashMap<UUID, UUID>();

    public static void spawnTruck(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getTiristProgress(playerUuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            ServerLevel currentLevel = targetPlayer.serverLevel();
            TiristVehicleManager.despawnTruckEntity(playerUuid, currentLevel);
            JobDatabase.TiristStationData spawnStation = TiristVehicleManager.getSpawnLocation(currentLevel);
            if (spawnStation == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de spawn pentru camioane nu a fost configurata!", true), targetPlayer);
                return;
            }
            try {
                int jobLevel = progress.level;
                String vehicleType = EconomyConfig.getTiristVehicleTypeForLevel(jobLevel);
                String vehicleNbt = EconomyConfig.getTiristVehicleNbtForLevel(jobLevel);
                EntityType type = EntityType.byString((String)vehicleType).orElse(null);
                if (type == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Tipul de vehicul " + vehicleType + " nu exista!", true), targetPlayer);
                    return;
                }
                Entity spawnedEntity = type.create((Level)currentLevel);
                if (spawnedEntity == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Nu s-a putut instantia entitatea camionului!", true), targetPlayer);
                    return;
                }
                boolean loadedNbt = false;
                if (vehicleNbt != null && !vehicleNbt.isEmpty()) {
                    try {
                        CompoundTag tag = TagParser.parseTag((String)vehicleNbt);
                        tag.remove("Pos");
                        tag.remove("Rotation");
                        tag.remove("Motion");
                        tag.remove("UUID");
                        spawnedEntity.load(tag);
                        loadedNbt = true;
                    }
                    catch (Exception e) {
                        EJobs.LOGGER.error("Failed to parse saved vehicle NBT for level " + jobLevel, (Throwable)e);
                    }
                }
                if (spawnedEntity instanceof CamionTransport_1_Entity) {
                    CamionTransport_1_Entity truck = (CamionTransport_1_Entity)spawnedEntity;
                    truck.setFuelCapacity(25000.0f);
                    truck.setCurrentFuel(25000.0f);
                    if (!loadedNbt) {
                        int engineStage = EconomyConfig.getTiristEngineStageForLevel(jobLevel);
                        int wheelStage = EconomyConfig.getTiristWheelStageForLevel(jobLevel);
                        Item wheelItem = wheelStage == 2 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get() : (wheelStage == 3 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get() : (Item)ModItems.WHEEL_ORIGINAL.get());
                        Item engineItem = engineStage == 2 ? (Item)ModItems.GOLD_LARGE_ENGINE.get() : (Item)ModItems.IRON_LARGE_ENGINE.get();
                        truck.setWheelStack(new ItemStack((ItemLike)wheelItem));
                        truck.setEngineStack(new ItemStack((ItemLike)engineItem));
                    }
                    truck.setContainerType(0);
                }
                spawnedEntity.moveTo(spawnStation.x, spawnStation.y, spawnStation.z, spawnStation.yaw, 0.0f);
                spawnedEntity.setYRot(spawnStation.yaw);
                if (spawnedEntity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity pv = (PoweredVehicleEntity)spawnedEntity;
                    pv.setYBodyRot(spawnStation.yaw);
                    pv.setYHeadRot(spawnStation.yaw);
                }
                spawnedEntity.getPersistentData().putString("egk_owner_uuid", playerUuid.toString());
                spawnedEntity.getPersistentData().putBoolean("IsJobVehicle", true);
                spawnedEntity.getPersistentData().putBoolean("IsTiristTruck", true);
                spawnedEntity.setCustomName((Component)Component.literal((String)("Camion Transport - " + targetPlayer.getName().getString())));
                spawnedEntity.setCustomNameVisible(true);
                playerTrucks.put(playerUuid, spawnedEntity.getUUID());
                boolean success = currentLevel.addFreshEntity(spawnedEntity);
                if (!success) {
                    playerTrucks.remove(playerUuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Jocul a respins adaugarea camionului in lume!", true), targetPlayer);
                    return;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul de transport a fost spawnat! Urca in el.", false), targetPlayer);
                JobDatabase.TiristStationData loadStation = TiristRouteManager.findFreeLoadStation(currentLevel);
                TiristRouteManager.TiristRoute route = TiristRouteManager.getActiveRoute(playerUuid);
                if (route != null && loadStation != null) {
                    route.currentDestinationName = "Parcare Incarcare (" + loadStation.name + ")";
                    route.destX = loadStation.x;
                    route.destY = loadStation.y;
                    route.destZ = loadStation.z;
                    route.radius = 8.0;
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Incarcare", loadStation.x, loadStation.y, loadStation.z, true), targetPlayer);
                }
                TiristRouteManager.syncTiristData(targetPlayer);
            }
            catch (Exception e) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Exceptie la spawnare camion: " + e.getMessage(), true), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to get tirist progress for spawning truck: " + String.valueOf(playerUuid), throwable);
            return null;
        });
    }

    public static boolean despawnTruck(ServerPlayer player) {
        double dz;
        double dy;
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        JobDatabase.TiristStationData despawnStation = TiristRouteManager.getStation("DESPAWN");
        if (despawnStation == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Zona de despawn pentru camioane nu a fost configurata!", true), player);
            return false;
        }
        Entity truck = null;
        UUID truckUuid = playerTrucks.get(playerUuid);
        if (truckUuid != null) {
            truck = level.getEntity(truckUuid);
        }
        if (truck == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai niciun camion spawnat pe harta!", true), player);
            return false;
        }
        double dx = truck.getX() - despawnStation.x;
        double distSq = dx * dx + (dy = truck.getY() - despawnStation.y) * dy + (dz = truck.getZ() - despawnStation.z) * dz;
        if (distSq > 64.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Camionul trebuie sa fie parcat in zona de despawn!", true), player);
            return false;
        }
        truck.discard();
        playerTrucks.remove(playerUuid);
        ModNetwork.sendToPlayer(new PacketShowNotification("Camionul a fost returnat cu succes!", false), player);
        TiristRouteManager.syncTiristData(player);
        return true;
    }

    public static void despawnTruckEntity(UUID playerUuid, ServerLevel level) {
        Entity e;
        UUID truckUuid = playerTrucks.remove(playerUuid);
        if (truckUuid != null && (e = level.getEntity(truckUuid)) != null) {
            e.discard();
        }
    }

    private static boolean isLocationFree(ServerLevel level, double x, double y, double z) {
        AABB aabb = new AABB(x - 2.0, y - 1.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);
        List entities = level.getEntitiesOfClass(Entity.class, aabb, e -> e.getPersistentData().getBoolean("IsJobVehicle"));
        return entities.isEmpty();
    }

    private static JobDatabase.TiristStationData getSpawnLocation(ServerLevel level) {
        ArrayList<JobDatabase.TiristStationData> spawnStations = new ArrayList<JobDatabase.TiristStationData>();
        String worldName = level.dimension().location().toString();
        for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
            if (!s.type.equalsIgnoreCase("SPAWN") || !s.world.equals(worldName)) continue;
            spawnStations.add(s);
        }
        if (spawnStations.isEmpty()) {
            return null;
        }
        for (JobDatabase.TiristStationData s : spawnStations) {
            if (!TiristVehicleManager.isLocationFree(level, s.x, s.y, s.z)) continue;
            return s;
        }
        return (JobDatabase.TiristStationData)spawnStations.get(0);
    }

    public static boolean hasSpawnedTruck(UUID playerUuid) {
        return playerTrucks.containsKey(playerUuid);
    }

    public static Entity getSpawnedTruck(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        UUID truckUuid = playerTrucks.get(playerUuid);
        if (truckUuid != null) {
            return level.getEntity(truckUuid);
        }
        return null;
    }

    public static boolean isTruckTracked(UUID truckUuid) {
        return playerTrucks.containsValue(truckUuid);
    }

    public static void clearActiveVehicles() {
        playerTrucks.clear();
    }
}
