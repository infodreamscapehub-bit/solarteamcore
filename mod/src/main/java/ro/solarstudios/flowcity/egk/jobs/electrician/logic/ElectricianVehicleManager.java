package ro.solarstudios.flowcity.egk.jobs.electrician.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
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
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class ElectricianVehicleManager {
    private static final Map<UUID, UUID> playerVans = new ConcurrentHashMap<UUID, UUID>();

    public static void spawnVehicle(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getElectricianProgress(playerUuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            ServerLevel currentLevel = targetPlayer.serverLevel();
            ElectricianVehicleManager.despawnVehicleEntity(playerUuid, currentLevel);
            JobDatabase.ElectricianStationData spawnStation = ElectricianVehicleManager.getSpawnLocation(currentLevel);
            if (spawnStation == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de spawn nu a fost configurata de admin!", true), targetPlayer);
                return;
            }
            try {
                int jobLevel = progress.level;
                String vehicleType = EconomyConfig.getElectricianVehicleTypeForLevel(jobLevel);
                String vehicleNbt = EconomyConfig.getElectricianVehicleNbtForLevel(jobLevel);
                EntityType type = EntityType.byString((String)vehicleType).orElse(null);
                if (type == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Tipul de vehicul " + vehicleType + " nu exista!", true), targetPlayer);
                    EJobs.LOGGER.error("EntityType byString is null for " + vehicleType);
                    return;
                }
                Entity truck = type.create((Level)currentLevel);
                if (truck == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Nu s-a putut crea entitatea " + vehicleType + "!", true), targetPlayer);
                    EJobs.LOGGER.error("Failed to create entity for " + vehicleType);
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
                        truck.load(tag);
                        loadedNbt = true;
                    }
                    catch (Exception e) {
                        EJobs.LOGGER.error("Failed to parse saved vehicle NBT for level " + jobLevel, (Throwable)e);
                    }
                }
                if (truck instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity poweredVehicle = (PoweredVehicleEntity)truck;
                    poweredVehicle.setFuelCapacity(25000.0f);
                    poweredVehicle.setCurrentFuel(25000.0f);
                    if (!loadedNbt) {
                        int engineStage = EconomyConfig.getElectricianEngineStageForLevel(jobLevel);
                        int wheelStage = EconomyConfig.getElectricianWheelStageForLevel(jobLevel);
                        Item wheelItem = wheelStage == 2 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get() : (wheelStage == 3 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get() : (Item)ModItems.WHEEL_ORIGINAL.get());
                        Item engineItem = engineStage == 2 ? (Item)ModItems.GOLD_LARGE_ENGINE.get() : (Item)ModItems.IRON_LARGE_ENGINE.get();
                        poweredVehicle.setWheelStack(new ItemStack((ItemLike)wheelItem));
                        poweredVehicle.setEngineStack(new ItemStack((ItemLike)engineItem));
                    }
                }
                truck.moveTo(spawnStation.x, spawnStation.y, spawnStation.z, spawnStation.yaw, 0.0f);
                truck.setYRot(spawnStation.yaw);
                truck.setYBodyRot(spawnStation.yaw);
                truck.setYHeadRot(spawnStation.yaw);
                truck.getPersistentData().putString("egk_owner_uuid", playerUuid.toString());
                truck.getPersistentData().putBoolean("IsJobVehicle", true);
                truck.getPersistentData().putBoolean("IsElectricianVan", true);
                truck.setCustomName((Component)Component.literal((String)("Duba Electrician - " + targetPlayer.getName().getString())));
                truck.setCustomNameVisible(true);
                playerVans.put(playerUuid, truck.getUUID());
                boolean success = currentLevel.addFreshEntity(truck);
                if (!success) {
                    playerVans.remove(playerUuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Adaugarea dubei in lume a esuat!", true), targetPlayer);
                    return;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Masina de electrician a fost spawnata! Deschide portbagajul cu click-stang pentru scule.", false), targetPlayer);
                ElectricianRouteManager.syncElectricianData(targetPlayer);
            }
            catch (Exception e) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Exceptie la spawnare: " + e.getMessage(), true), targetPlayer);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to get electrician progress for spawning vehicle: " + String.valueOf(playerUuid), throwable);
            return null;
        });
    }

    public static boolean despawnVehicle(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        Entity van = null;
        UUID vanUuid = playerVans.get(playerUuid);
        if (vanUuid != null) {
            van = level.getEntity(vanUuid);
        }
        if (van == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio duba de electrician spawnata pe harta!", true), player);
            return false;
        }
        boolean isAtDespawnStation = ElectricianRouteManager.isAtStation("DESPAWN", level.dimension().location().toString(), van.getX(), van.getY(), van.getZ(), 64.0);
        if (!isAtDespawnStation) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Duba trebuie sa fie parcata in zona de returnare (despawn)!", true), player);
            return false;
        }
        van.discard();
        playerVans.remove(playerUuid);
        ModNetwork.sendToPlayer(new PacketShowNotification("Duba de electrician a fost returnata cu succes!", false), player);
        ElectricianRouteManager.syncElectricianData(player);
        return true;
    }

    public static void despawnVehicleEntity(UUID playerUuid, ServerLevel level) {
        Entity e;
        UUID vanUuid = playerVans.remove(playerUuid);
        if (vanUuid != null && (e = level.getEntity(vanUuid)) != null) {
            e.discard();
        }
    }

    private static boolean isLocationFree(ServerLevel level, double x, double y, double z) {
        AABB aabb = new AABB(x - 2.0, y - 1.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);
        List entities = level.getEntitiesOfClass(Entity.class, aabb, e -> e.getPersistentData().getBoolean("IsJobVehicle"));
        return entities.isEmpty();
    }

    private static JobDatabase.ElectricianStationData getSpawnLocation(ServerLevel level) {
        ArrayList<JobDatabase.ElectricianStationData> spawnStations = new ArrayList<JobDatabase.ElectricianStationData>();
        String worldName = level.dimension().location().toString();
        for (JobDatabase.ElectricianStationData s : ElectricianRouteManager.getStations()) {
            if (!s.type.equalsIgnoreCase("SPAWN") || !s.world.equals(worldName)) continue;
            spawnStations.add(s);
        }
        if (spawnStations.isEmpty()) {
            return null;
        }
        for (JobDatabase.ElectricianStationData s : spawnStations) {
            if (!ElectricianVehicleManager.isLocationFree(level, s.x, s.y, s.z)) continue;
            return s;
        }
        return (JobDatabase.ElectricianStationData)spawnStations.get(0);
    }

    public static boolean hasSpawnedVehicle(UUID playerUuid) {
        return playerVans.containsKey(playerUuid);
    }

    public static Entity getSpawnedVehicle(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        UUID vanUuid = playerVans.get(playerUuid);
        if (vanUuid != null) {
            return level.getEntity(vanUuid);
        }
        return null;
    }

    public static boolean isVehicleTracked(UUID vanUuid) {
        return playerVans.containsValue(vanUuid);
    }

    public static void clearActiveVehicles() {
        playerVans.clear();
    }
}
