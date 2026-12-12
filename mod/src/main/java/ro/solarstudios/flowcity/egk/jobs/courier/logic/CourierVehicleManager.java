package ro.solarstudios.flowcity.egk.jobs.courier.logic;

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
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class CourierVehicleManager {
    private static final Map<UUID, UUID> playerVans = new ConcurrentHashMap<UUID, UUID>();

    public static void spawnVan(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getCourierProgress(playerUuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            ServerLevel currentLevel = targetPlayer.serverLevel();
            CourierVehicleManager.despawnVanEntity(playerUuid, currentLevel);
            JobDatabase.CourierStationData spawnStation = CourierVehicleManager.getSpawnLocation(currentLevel);
            if (spawnStation == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Zona de spawn nu a fost configurata de admin!", true), targetPlayer);
                return;
            }
            try {
                int jobLevel = progress.level;
                String vehicleType = EconomyConfig.getCourierVehicleTypeForLevel(jobLevel);
                String vehicleNbt = EconomyConfig.getCourierVehicleNbtForLevel(jobLevel);
                EntityType type = EntityType.byString((String)vehicleType).orElse(null);
                if (type == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Tipul de vehicul " + vehicleType + " nu exista!", true), targetPlayer);
                    EJobs.LOGGER.error("EntityType byString is null for " + vehicleType);
                    return;
                }
                Entity spawnedEntity = type.create((Level)currentLevel);
                if (spawnedEntity == null) {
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
                        spawnedEntity.load(tag);
                        loadedNbt = true;
                    }
                    catch (Exception e) {
                        EJobs.LOGGER.error("Failed to parse saved vehicle NBT for level " + jobLevel, (Throwable)e);
                    }
                }
                if (spawnedEntity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity poweredVehicle = (PoweredVehicleEntity)spawnedEntity;
                    poweredVehicle.setFuelCapacity(25000.0f);
                    poweredVehicle.setCurrentFuel(25000.0f);
                    if (!loadedNbt) {
                        int engineStage = EconomyConfig.getCourierEngineStageForLevel(jobLevel);
                        int wheelStage = EconomyConfig.getCourierWheelStageForLevel(jobLevel);
                        Item wheelItem = wheelStage == 2 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get() : (wheelStage == 3 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get() : (Item)ModItems.WHEEL_ORIGINAL.get());
                        Item engineItem = engineStage == 2 ? (Item)ModItems.GOLD_LARGE_ENGINE.get() : (Item)ModItems.IRON_LARGE_ENGINE.get();
                        poweredVehicle.setWheelStack(new ItemStack((ItemLike)wheelItem));
                        poweredVehicle.setEngineStack(new ItemStack((ItemLike)engineItem));
                    }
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
                spawnedEntity.getPersistentData().putBoolean("IsCourierVan", true);
                Object displayName = vehicleType.contains(":") ? vehicleType.split(":")[1] : vehicleType;
                displayName = ((String)displayName).substring(0, 1).toUpperCase() + ((String)displayName).substring(1);
                spawnedEntity.setCustomName((Component)Component.literal((String)("Vehicul " + (String)displayName + " - " + targetPlayer.getName().getString())));
                spawnedEntity.setCustomNameVisible(true);
                playerVans.put(playerUuid, spawnedEntity.getUUID());
                boolean success = currentLevel.addFreshEntity(spawnedEntity);
                if (!success) {
                    playerVans.remove(playerUuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Eroare: Minecraft a respins adaugarea vehiculului in lume!", true), targetPlayer);
                    EJobs.LOGGER.error("ServerLevel.addFreshEntity returned false for courier vehicle: " + vehicleType);
                    return;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul " + (String)displayName + " a fost spawnat! Urca in el.", false), targetPlayer);
                CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(playerUuid);
                if (route != null) {
                    route.currentDestinationName = "Duba";
                    route.destX = spawnStation.x;
                    route.destY = spawnStation.y;
                    route.destZ = spawnStation.z;
                    route.radius = 8.0;
                    route.packagesRemainingAtCurrentDest = 0;
                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Duba", spawnStation.x, spawnStation.y, spawnStation.z, true), targetPlayer);
                }
                CourierRouteManager.syncCourierData(targetPlayer);
            }
            catch (Exception e) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Exceptie la spawnare: " + e.getMessage(), true), targetPlayer);
                EJobs.LOGGER.error("Exception occurred while spawning courier vehicle", (Throwable)e);
            }
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to get courier progress for spawning van: " + String.valueOf(playerUuid), throwable);
            return null;
        });
    }

    public static boolean despawnVan(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        Entity van = null;
        UUID vanUuid = playerVans.get(playerUuid);
        if (vanUuid != null) {
            van = level.getEntity(vanUuid);
        }
        if (van == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio duba spawnata pe harta!", true), player);
            return false;
        }
        boolean isAtDespawnStation = CourierRouteManager.isAtStation("DESPAWN", level.dimension().location().toString(), van.getX(), van.getY(), van.getZ(), 64.0);
        if (!isAtDespawnStation) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Duba trebuie sa fie parcata in zona de despawn!", true), player);
            return false;
        }
        van.discard();
        playerVans.remove(playerUuid);
        ModNetwork.sendToPlayer(new PacketShowNotification("Duba a fost parcata si returnata cu succes!", false), player);
        CourierRouteManager.syncCourierData(player);
        return true;
    }

    public static void despawnVanEntity(UUID playerUuid, ServerLevel level) {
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

    private static JobDatabase.CourierStationData getSpawnLocation(ServerLevel level) {
        ArrayList<JobDatabase.CourierStationData> spawnStations = new ArrayList<JobDatabase.CourierStationData>();
        String worldName = level.dimension().location().toString();
        for (JobDatabase.CourierStationData s : CourierRouteManager.getStations()) {
            if (!s.type.equalsIgnoreCase("SPAWN") || !s.world.equals(worldName)) continue;
            spawnStations.add(s);
        }
        if (spawnStations.isEmpty()) {
            return null;
        }
        for (JobDatabase.CourierStationData s : spawnStations) {
            if (!CourierVehicleManager.isLocationFree(level, s.x, s.y, s.z)) continue;
            return s;
        }
        return (JobDatabase.CourierStationData)spawnStations.get(0);
    }

    public static boolean hasSpawnedVan(UUID playerUuid) {
        return playerVans.containsKey(playerUuid);
    }

    public static Entity getSpawnedVan(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        UUID vanUuid = playerVans.get(playerUuid);
        if (vanUuid != null) {
            return level.getEntity(vanUuid);
        }
        return null;
    }

    public static boolean isVanTracked(UUID vanUuid) {
        return playerVans.containsValue(vanUuid);
    }
}
