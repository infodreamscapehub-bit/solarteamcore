package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.FertilizerTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.SeederTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncVehicleStates;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class FarmerVehicleManager {
    private static final Map<UUID, UUID> playerTractors = new ConcurrentHashMap<UUID, UUID>();
    private static final Map<UUID, List<UUID>> playerMachineries = new ConcurrentHashMap<UUID, List<UUID>>();
    private static final Set<UUID> warnedOutsidePlayers = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> lastNotificationTimes = new HashMap<String, Long>();

    public static boolean markWarnedOutside(UUID uuid) {
        return warnedOutsidePlayers.add(uuid);
    }

    public static void clearWarnedOutside(UUID uuid) {
        warnedOutsidePlayers.remove(uuid);
    }

    private static boolean isLocationFree(ServerLevel level, double x, double y, double z) {
        AABB aabb = new AABB(x - 2.0, y - 1.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);
        List entities = level.getEntitiesOfClass(Entity.class, aabb, e -> {
            if (e == null || !e.isAlive() || e.isRemoved()) {
                return false;
            }
            return e instanceof VehicleEntity || e.getPersistentData().getBoolean("IsJobVehicle") || e.getPersistentData().getBoolean("IsFarmerMachinery");
        });
        return entities.isEmpty();
    }

    private static SpawnResult getSpawnLocation(ServerLevel level, String stationType, Vec3 playerPos) {
        ArrayList<FarmerLandManager.Station> stations = new ArrayList<FarmerLandManager.Station>();
        String worldName = level.dimension().location().toString();
        for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
            if (!s.type.equalsIgnoreCase(stationType) || !s.world.equals(worldName)) continue;
            stations.add(s);
        }
        if (stations.isEmpty()) {
            String displayType = stationType;
            if (stationType.equals("SPAWN_TRACTOR")) {
                displayType = "Tractor";
            } else if (stationType.equals("SPAWN_PLANT")) {
                displayType = "Semanatoare";
            } else if (stationType.equals("SPAWN_HARVEST")) {
                displayType = "Culegator";
            } else if (stationType.equals("SPAWN_FERT")) {
                displayType = "Fertilizator";
            }
            return new SpawnResult(false, "\u00a7c[Farmer] Nu exista nicio locatie de spawn setata pentru " + displayType + " in aceasta lume!", null);
        }
        FarmerLandManager.Station nearestFreeStation = null;
        double minDistanceSq = Double.MAX_VALUE;
        for (FarmerLandManager.Station s : stations) {
            double distSq;
            if (!FarmerVehicleManager.isLocationFree(level, s.x, s.y, s.z)) continue;
            if (playerPos != null) {
                double dx = s.x - playerPos.x;
                double dy = s.y - playerPos.y;
                double dz = s.z - playerPos.z;
                distSq = dx * dx + dy * dy + dz * dz;
            } else {
                distSq = 0.0;
            }
            if (!(distSq < minDistanceSq)) continue;
            minDistanceSq = distSq;
            nearestFreeStation = s;
        }
        if (nearestFreeStation != null) {
            return new SpawnResult(true, null, nearestFreeStation);
        }
        return new SpawnResult(false, "\u00a7c[Farmer] Toate locatiile de spawn sunt ocupate de alte vehicule!", null);
    }

    public static void syncVehicleStatesToPlayer(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        boolean hasTractor = FarmerVehicleManager.hasActiveTractor(uuid);
        boolean hasSeederPlant = FarmerVehicleManager.hasActiveMachinery(uuid, level, "SEEDER", "PLANT");
        boolean hasSeederHarvest = FarmerVehicleManager.hasActiveMachinery(uuid, level, "SEEDER", "HARVEST");
        boolean hasFertilizer = FarmerVehicleManager.hasActiveMachinery(uuid, level, "FERTILIZER", "");
        ModNetwork.sendToPlayer(new PacketSyncVehicleStates(hasTractor, hasSeederPlant, hasSeederHarvest, hasFertilizer), player);
    }

    public static void spawnTractor(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getProgress(playerUuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            ServerLevel currentLevel = targetPlayer.serverLevel();
            FarmerVehicleManager.despawnTractor(playerUuid, currentLevel);
            SpawnResult sr = FarmerVehicleManager.getSpawnLocation(currentLevel, "SPAWN_TRACTOR", targetPlayer.position());
            if (!sr.success) {
                targetPlayer.sendSystemMessage((Component)Component.literal((String)sr.errorMessage));
                FarmerVehicleManager.syncVehicleStatesToPlayer(targetPlayer);
                return;
            }
            try {
                int jobLevel = progress.level;
                String vehicleType = EconomyConfig.getFarmerVehicleTypeForLevel(jobLevel);
                String vehicleNbt = EconomyConfig.getFarmerVehicleNbtForLevel(jobLevel);
                EntityType type = EntityType.byString((String)vehicleType).orElse(null);
                if (type == null) {
                    targetPlayer.sendSystemMessage((Component)Component.literal((String)("Eroare: Tipul de vehicul " + vehicleType + " nu exista!")));
                    FarmerVehicleManager.syncVehicleStatesToPlayer(targetPlayer);
                    return;
                }
                Entity spawnedEntity = type.create((Level)currentLevel);
                if (spawnedEntity == null) {
                    targetPlayer.sendSystemMessage((Component)Component.literal((String)("Eroare: Nu s-a putut crea entitatea " + vehicleType + "!")));
                    FarmerVehicleManager.syncVehicleStatesToPlayer(targetPlayer);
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
                    poweredVehicle.setFuelCapacity(15000.0f);
                    poweredVehicle.setCurrentFuel(15000.0f);
                    if (!loadedNbt) {
                        int engineStage = EconomyConfig.getFarmerEngineStageForLevel(jobLevel);
                        int wheelStage = EconomyConfig.getFarmerWheelStageForLevel(jobLevel);
                        Item wheelItem = wheelStage == 2 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get() : (wheelStage == 3 ? (Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get() : (Item)ModItems.WHEEL_ORIGINAL.get());
                        Item engineItem = engineStage == 2 ? (Item)ModItems.GOLD_LARGE_ENGINE.get() : (Item)ModItems.IRON_LARGE_ENGINE.get();
                        poweredVehicle.setWheelStack(new ItemStack((ItemLike)wheelItem));
                        poweredVehicle.setEngineStack(new ItemStack((ItemLike)engineItem));
                    }
                }
                spawnedEntity.setPos(sr.station.x, sr.station.y, sr.station.z);
                spawnedEntity.setYRot(sr.station.yaw);
                if (spawnedEntity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity pv = (PoweredVehicleEntity)spawnedEntity;
                    pv.setYBodyRot(sr.station.yaw);
                    pv.setYHeadRot(sr.station.yaw);
                }
                spawnedEntity.getPersistentData().putString("egk_owner_uuid", playerUuid.toString());
                spawnedEntity.getPersistentData().putString("egk_owner_name", targetPlayer.getName().getString());
                spawnedEntity.getPersistentData().putBoolean("IsJobVehicle", true);
                spawnedEntity.getPersistentData().putBoolean("IsFarmerMachinery", true);
                Object displayName = vehicleType.contains(":") ? vehicleType.split(":")[1] : vehicleType;
                displayName = ((String)displayName).substring(0, 1).toUpperCase() + ((String)displayName).substring(1);
                spawnedEntity.setCustomName((Component)Component.literal((String)((String)displayName + " - " + targetPlayer.getName().getString())));
                spawnedEntity.setCustomNameVisible(true);
                playerTractors.put(playerUuid, spawnedEntity.getUUID());
                currentLevel.addFreshEntity(spawnedEntity);
            }
            catch (Exception e) {
                targetPlayer.sendSystemMessage((Component)Component.literal((String)("Exceptie la spawnare: " + e.getMessage())));
                EJobs.LOGGER.error("Exception occurred while spawning farmer vehicle", (Throwable)e);
            }
            FarmerVehicleManager.syncVehicleStatesToPlayer(targetPlayer);
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to get progress for spawning tractor: " + String.valueOf(playerUuid), throwable);
            return null;
        });
    }

    public static boolean hasAnyActiveMachinery(UUID playerUuid, ServerLevel level) {
        String uuidStr = playerUuid.toString();
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof SeederTrailerEntity) && !(e instanceof FertilizerTrailerEntity) || !e.isAlive() || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            return true;
        }
        return false;
    }

    public static void spawnMachinery(ServerPlayer player, String type, String mode) {
        FertilizerTrailerEntity fertilizer;
        ServerLevel level;
        UUID playerUuid = player.getUUID();
        if (FarmerVehicleManager.hasAnyActiveMachinery(playerUuid, level = player.serverLevel())) {
            player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Ai deja un utilaj activ! Trebuie sa il despawnezi pe cel vechi mai intai."));
            FarmerVehicleManager.syncVehicleStatesToPlayer(player);
            return;
        }
        String spawnType = "";
        if (type.equalsIgnoreCase("SEEDER")) {
            spawnType = mode.equalsIgnoreCase("HARVEST") ? "SPAWN_HARVEST" : "SPAWN_PLANT";
        } else if (type.equalsIgnoreCase("FERTILIZER")) {
            spawnType = "SPAWN_FERT";
        }
        SpawnResult sr = FarmerVehicleManager.getSpawnLocation(level, spawnType, player.position());
        if (!sr.success) {
            player.sendSystemMessage((Component)Component.literal((String)sr.errorMessage));
            FarmerVehicleManager.syncVehicleStatesToPlayer(player);
            return;
        }
        List machineries = playerMachineries.computeIfAbsent(playerUuid, k -> new CopyOnWriteArrayList());
        TrailerEntity machinery = null;
        if (type.equalsIgnoreCase("SEEDER")) {
            SeederTrailerEntity seeder = (SeederTrailerEntity)((EntityType)ModEntities.SEEDER.get()).create((Level)level);
            if (seeder != null) {
                if (mode.equalsIgnoreCase("HARVEST")) {
                    seeder.setColor(0xB22222);
                    seeder.getPersistentData().putString("SeederMode", "HARVEST");
                    seeder.setCustomName((Component)Component.literal((String)("Culegator - " + player.getName().getString())));
                } else {
                    seeder.setColor(3050327);
                    seeder.getPersistentData().putString("SeederMode", "PLANT");
                    seeder.setCustomName((Component)Component.literal((String)("Semanatoare - " + player.getName().getString())));
                }
                machinery = seeder;
            }
        } else if (type.equalsIgnoreCase("FERTILIZER") && (fertilizer = (FertilizerTrailerEntity)((EntityType)ModEntities.FERTILIZER.get()).create((Level)level)) != null) {
            fertilizer.setColor(14329120);
            fertilizer.setCustomName((Component)Component.literal((String)("Fertilizator - " + player.getName().getString())));
            machinery = fertilizer;
        }
        if (machinery != null) {
            machinery.setPos(sr.station.x, sr.station.y, sr.station.z);
            machinery.setYRot(sr.station.yaw);
            machinery.getPersistentData().putString("egk_owner_uuid", playerUuid.toString());
            machinery.getPersistentData().putString("egk_owner_name", player.getName().getString());
            machinery.getPersistentData().putBoolean("IsJobVehicle", true);
            machinery.getPersistentData().putBoolean("IsFarmerMachinery", true);
            machinery.setCustomNameVisible(true);
            machineries.add(machinery.getUUID());
            level.addFreshEntity((Entity)machinery);
        }
        FarmerVehicleManager.syncVehicleStatesToPlayer(player);
    }

    public static void despawnTractor(UUID playerUuid, ServerLevel level) {
        playerTractors.remove(playerUuid);
        String uuidStr = playerUuid.toString();
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof VehicleEntity) || !e.getPersistentData().contains("IsFarmerMachinery") || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            e.discard();
        }
    }

    public static void despawnAllMachinery(UUID playerUuid, ServerLevel level) {
        playerMachineries.remove(playerUuid);
        String uuidStr = playerUuid.toString();
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof SeederTrailerEntity) && !(e instanceof FertilizerTrailerEntity) || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            e.discard();
        }
    }

    public static void despawnMachinery(UUID playerUuid, ServerLevel level, String type, String mode) {
        List<UUID> list = playerMachineries.get(playerUuid);
        String uuidStr = playerUuid.toString();
        for (Entity e : level.getAllEntities()) {
            boolean matches = false;
            if (type.equalsIgnoreCase("SEEDER") && e instanceof SeederTrailerEntity) {
                String eMode = e.getPersistentData().getString("SeederMode");
                if (mode.equalsIgnoreCase(eMode)) {
                    matches = true;
                }
            } else if (type.equalsIgnoreCase("FERTILIZER") && e instanceof FertilizerTrailerEntity) {
                matches = true;
            }
            if (!matches || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            if (list != null) {
                list.remove(e.getUUID());
            }
            e.discard();
        }
        if (list != null && list.isEmpty()) {
            playerMachineries.remove(playerUuid);
        }
    }

    public static boolean hasActiveMachinery(UUID playerUuid, ServerLevel level, String type, String mode) {
        String uuidStr = playerUuid.toString();
        for (Entity e : level.getAllEntities()) {
            boolean matches = false;
            if (type.equalsIgnoreCase("SEEDER") && e instanceof SeederTrailerEntity) {
                String eMode = e.getPersistentData().getString("SeederMode");
                if (mode.equalsIgnoreCase(eMode)) {
                    matches = true;
                }
            } else if (type.equalsIgnoreCase("FERTILIZER") && e instanceof FertilizerTrailerEntity) {
                matches = true;
            }
            if (!matches || !e.isAlive() || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            return true;
        }
        return false;
    }

    public static void despawnAll(UUID playerUuid, ServerLevel level) {
        FarmerVehicleManager.despawnTractor(playerUuid, level);
        FarmerVehicleManager.despawnAllMachinery(playerUuid, level);
    }

    private static void despawnEntity(UUID uuid, ServerLevel level) {
        Entity entity = level.getEntity(uuid);
        if (entity != null) {
            entity.discard();
        } else {
            for (Entity e : level.getAllEntities()) {
                if (!e.getUUID().equals(uuid)) continue;
                e.discard();
                break;
            }
        }
    }

    public static void validateEntities(MinecraftServer server) {
        playerTractors.entrySet().removeIf(entry -> {
            Entity e = FarmerVehicleManager.getEntityAnywhere(server, (UUID)entry.getValue());
            return e != null && (e.isRemoved() || !e.isAlive());
        });
        for (List<UUID> list : playerMachineries.values()) {
            list.removeIf(uuid -> {
                Entity e = FarmerVehicleManager.getEntityAnywhere(server, uuid);
                return e != null && (e.isRemoved() || !e.isAlive());
            });
        }
        playerMachineries.entrySet().removeIf(entry -> ((List)entry.getValue()).isEmpty());
    }

    private static Entity getEntityAnywhere(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(uuid);
            if (e == null) continue;
            return e;
        }
        return null;
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            FarmerVehicleManager.despawnAll(player.getUUID(), (ServerLevel)player.level());
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (entity.getPersistentData().getBoolean("IsFarmerMachinery")) {
            UUID entityUuid = entity.getUUID();
            boolean isActive = false;
            if (playerTractors.containsValue(entityUuid)) {
                isActive = true;
            }
            if (!isActive) {
                for (List<UUID> list : playerMachineries.values()) {
                    if (!list.contains(entityUuid)) continue;
                    isActive = true;
                    break;
                }
            }
            if (!isActive) {
                event.setCanceled(true);
                entity.discard();
            }
        }
    }

    public static boolean isOwner(Player player, Entity entity) {
        if (!entity.getPersistentData().contains("egk_owner_uuid")) {
            return false;
        }
        return entity.getPersistentData().getString("egk_owner_uuid").equals(player.getUUID().toString());
    }

    public static int getActiveMachineryCount(UUID playerUuid) {
        List<UUID> list = playerMachineries.get(playerUuid);
        return list == null ? 0 : list.size();
    }

    public static boolean hasActiveTractor(UUID playerUuid) {
        return playerTractors.containsKey(playerUuid);
    }

    public static void refillFertilizer(ServerPlayer player, FarmerLandManager.Station station, float fillPercentage) {
        ServerLevel level;
        UUID playerUuid = player.getUUID();
        FertilizerTrailerEntity fertilizer = FarmerVehicleManager.findMachinery(playerUuid, level = player.serverLevel(), FertilizerTrailerEntity.class, null);
        if (fertilizer == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio masina de fertilizat proprie activata!", true), player);
            return;
        }
        double dx = Math.abs(fertilizer.getX() - station.x);
        double dy = Math.abs(fertilizer.getY() - station.y);
        double dz = Math.abs(fertilizer.getZ() - station.z);
        if (dx > 3.0 || dy > 3.0 || dz > 3.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Masina de fertilizat trebuie sa fie in zona statiei!", true), player);
            return;
        }
        if (!FarmerVehicleManager.isTractorNearby(playerUuid, level, fertilizer)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Tractorul tau trebuie sa fie langa utilaj (max 4 blocuri) pentru a-l incarca!", true), player);
            return;
        }
        StorageInventory inv = fertilizer.getInventory();
        if (inv != null) {
            int targetCount;
            boolean hasDifferentItems = false;
            for (int i = 0; i < inv.getContainerSize(); ++i) {
                ItemStack stack = inv.getItem(i);
                if (stack.isEmpty() || stack.getItem() == Items.BONE_MEAL) continue;
                hasDifferentItems = true;
                break;
            }
            if (hasDifferentItems) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul contine alte iteme! Trebuie sa fie gol.", true), player);
                return;
            }
            ItemStack boneMealStack = new ItemStack((ItemLike)Items.BONE_MEAL);
            int maxStack = boneMealStack.getMaxStackSize();
            int totalCapacity = inv.getContainerSize() * maxStack;
            int remaining = targetCount = (int)((float)totalCapacity * fillPercentage);
            for (int i = 0; i < inv.getContainerSize(); ++i) {
                ItemStack current = inv.getItem(i);
                int currentCount = current.isEmpty() ? 0 : current.getCount();
                int space = maxStack - currentCount;
                int toAdd = Math.min(space, remaining);
                if (toAdd > 0) {
                    inv.setItem(i, new ItemStack((ItemLike)Items.BONE_MEAL, currentCount + toAdd));
                    remaining -= toAdd;
                }
                if (remaining <= 0) break;
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul de fertilizat a fost incarcat cu " + targetCount + " Bone Meal!", false), player);
        } else {
            ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul nu are inventar!", true), player);
        }
    }

    public static void unloadHarvester(ServerPlayer player, FarmerLandManager.Station station, float fillPercentage) {
        int totalUnits;
        ServerLevel level;
        UUID playerUuid = player.getUUID();
        SeederTrailerEntity harvester = FarmerVehicleManager.findMachinery(playerUuid, level = player.serverLevel(), SeederTrailerEntity.class, "HARVEST");
        if (harvester == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio masina de cules proprie activata!", true), player);
            return;
        }
        double dx = Math.abs(harvester.getX() - station.x);
        double dy = Math.abs(harvester.getY() - station.y);
        double dz = Math.abs(harvester.getZ() - station.z);
        if (dx > 3.0 || dy > 3.0 || dz > 3.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Culegatorul trebuie sa fie in zona punctului de descarcare!", true), player);
            return;
        }
        if (!FarmerVehicleManager.isTractorNearby(playerUuid, level, harvester)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Tractorul tau trebuie sa fie langa utilaj (max 4 blocuri) pentru a-l descarca!", true), player);
            return;
        }
        StorageInventory inv = harvester.getInventory();
        if (inv == null || inv.isEmpty()) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Culegatorul este gol!", true), player);
            return;
        }
        int totalItemsInInv = 0;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            totalItemsInInv += inv.getItem(i).getCount();
        }
        if (totalItemsInInv == 0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Culegatorul este gol!", true), player);
            return;
        }
        int targetToRemove = (int)((float)totalItemsInInv * fillPercentage);
        if (targetToRemove <= 0 && fillPercentage > 0.0f) {
            targetToRemove = 1;
        }
        int remainingToRemove = targetToRemove;
        int cropsCount = 0;
        int seedsCount = 0;
        double moneyEarned = 0.0;
        double xpEarned = 0.0;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            int toRemove;
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && (toRemove = Math.min(stack.getCount(), remainingToRemove)) > 0) {
                String itemKey = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
                double price = EconomyConfig.getUnitPrice(itemKey);
                double itemXp = EconomyConfig.getUnitXp(itemKey);
                moneyEarned += (double)toRemove * price;
                xpEarned += (double)toRemove * itemXp;
                if (stack.getItem() == Items.WHEAT_SEEDS) {
                    seedsCount += toRemove;
                } else {
                    cropsCount += toRemove;
                }
                stack.shrink(toRemove);
                remainingToRemove -= toRemove;
            }
            if (remainingToRemove <= 0) break;
        }
        if ((totalUnits = cropsCount + seedsCount / 4) > 0 || seedsCount > 0) {
            if (moneyEarned > 0.0 || xpEarned > 0.0) {
                FarmerTeamManager.addTeamWork(playerUuid, 0, 0, 0, moneyEarned, xpEarned);
            }
            BattlepassManager.onJobAction(player, "farmer", "SILO", "silo", 0, totalUnits > 0 ? totalUnits : 1);
            BattlepassManager.onJobAction(player, "farmer", "SILO", "wheat", 0, totalUnits > 0 ? totalUnits : 1);
            BattlepassManager.onJobAction(player, "farmer", "UNLOAD", "silo", 0, totalUnits > 0 ? totalUnits : 1);
            BattlepassManager.onJobAction(player, "custom", "SILO", "silo", 0, totalUnits > 0 ? totalUnits : 1);
            ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Ai descarcat %d recolta si %d seminte (%d unitati) in siloz!", cropsCount, seedsCount, totalUnits), false), player);
        } else {
            ModNetwork.sendToPlayer(new PacketShowNotification("Niciun item nu a putut fi descarcat!", true), player);
        }
    }

    public static void refillFertilizerCommand(ServerPlayer player) {
        ServerLevel level;
        UUID playerUuid = player.getUUID();
        FertilizerTrailerEntity fertilizer = FarmerVehicleManager.findMachinery(playerUuid, level = player.serverLevel(), FertilizerTrailerEntity.class, null);
        if (fertilizer == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio masina de fertilizat proprie activata!", true), player);
            return;
        }
        StorageInventory inv = fertilizer.getInventory();
        if (inv != null) {
            boolean hasDifferentItems = false;
            for (int i = 0; i < inv.getContainerSize(); ++i) {
                ItemStack stack = inv.getItem(i);
                if (stack.isEmpty() || stack.getItem() == Items.BONE_MEAL) continue;
                hasDifferentItems = true;
                break;
            }
            if (hasDifferentItems) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul contine alte iteme! Trebuie sa fie gol.", true), player);
                return;
            }
            ItemStack boneMealStack = new ItemStack((ItemLike)Items.BONE_MEAL);
            int maxStack = boneMealStack.getMaxStackSize();
            for (int i = 0; i < inv.getContainerSize(); ++i) {
                inv.setItem(i, new ItemStack((ItemLike)Items.BONE_MEAL, maxStack));
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul de fertilizat a fost incarcat cu Bone Meal!", false), player);
        } else {
            ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul nu are inventar!", true), player);
        }
    }

    public static void unloadHarvesterCommand(ServerPlayer player) {
        ServerLevel level;
        UUID playerUuid = player.getUUID();
        SeederTrailerEntity harvester = FarmerVehicleManager.findMachinery(playerUuid, level = player.serverLevel(), SeederTrailerEntity.class, "HARVEST");
        if (harvester == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio masina de cules proprie activata!", true), player);
            return;
        }
        StorageInventory inv = harvester.getInventory();
        if (inv == null || inv.isEmpty()) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Culegatorul este gol!", true), player);
            return;
        }
        int itemsTransferred = 0;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            int countBefore = stack.getCount();
            if (player.getInventory().add(stack)) {
                inv.setItem(i, ItemStack.EMPTY);
                itemsTransferred += countBefore;
                continue;
            }
            int countAfter = stack.getCount();
            itemsTransferred += countBefore - countAfter;
            inv.setItem(i, stack);
        }
        if (itemsTransferred > 0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai descarcat " + itemsTransferred + " iteme in inventar!", false), player);
        } else {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-au putut descarca iteme! Inventarul tau este plin.", true), player);
        }
    }

    public static boolean isTractorNearby(UUID playerUuid, ServerLevel level, Entity machinery) {
        String uuidStr = playerUuid.toString();
        Entity tractor = null;
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof VehicleEntity) || !e.getPersistentData().contains("IsFarmerMachinery") || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            tractor = e;
            break;
        }
        if (tractor == null) {
            return false;
        }
        double distSqr = machinery.distanceToSqr(tractor);
        return distSqr <= 16.0;
    }

    public static <T extends Entity> T findMachinery(UUID playerUuid, ServerLevel level, Class<T> clazz, String mode) {
        String eMode;
        String uuidStr = playerUuid.toString();
        EJobs.LOGGER.info("[eJobs] findMachinery: Searching for player={}, clazz={}, mode={}", uuidStr, clazz.getSimpleName(), mode);
        List<UUID> machIds = playerMachineries.get(playerUuid);
        if (machIds != null) {
            EJobs.LOGGER.info("[eJobs] In-memory list exists with {} entities", machIds.size());
            for (UUID uuid : machIds) {
                Entity e = level.getEntity(uuid);
                if (e != null) {
                    EJobs.LOGGER.info("[eJobs] Checking in-memory entity: id={}, class={}, persistentData={}", e.getId(), e.getClass().getSimpleName(), e.getPersistentData().toString());
                    if (!clazz.isInstance(e)) continue;
                    if (mode != null) {
                        eMode = e.getPersistentData().getString("SeederMode");
                        if (!mode.equals(eMode)) continue;
                        EJobs.LOGGER.info("[eJobs] In-memory match found!");
                        return (T)((Entity)clazz.cast(e));
                    }
                    EJobs.LOGGER.info("[eJobs] In-memory match found (no mode check)!");
                    return (T)((Entity)clazz.cast(e));
                }
                EJobs.LOGGER.warn("[eJobs] In-memory UUID {} returned null from level", uuid);
            }
        } else {
            EJobs.LOGGER.info("[eJobs] No in-memory list found for player");
        }
        EJobs.LOGGER.info("[eJobs] Scanning all level entities...");
        for (Entity e : level.getAllEntities()) {
            String ownerStr;
            if (!clazz.isInstance(e)) continue;
            EJobs.LOGGER.info("[eJobs] Level entity candidate: id={}, class={}, persistentData={}", e.getId(), e.getClass().getSimpleName(), e.getPersistentData().toString());
            if (!e.getPersistentData().contains("egk_owner_uuid") || !(ownerStr = e.getPersistentData().getString("egk_owner_uuid")).equals(uuidStr)) continue;
            if (mode != null) {
                eMode = e.getPersistentData().getString("SeederMode");
                if (!mode.equals(eMode)) continue;
                EJobs.LOGGER.info("[eJobs] Fallback level match found!");
                return (T)((Entity)clazz.cast(e));
            }
            EJobs.LOGGER.info("[eJobs] Fallback level match found (no mode check)!");
            return (T)((Entity)clazz.cast(e));
        }
        EJobs.LOGGER.warn("[eJobs] No matching entity found for player");
        return null;
    }

    public static boolean checkAndDespawnTractor(ServerPlayer player) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        String uuidStr = playerUuid.toString();
        Entity found = null;
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof VehicleEntity) || !e.getPersistentData().contains("IsFarmerMachinery") || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            found = e;
            break;
        }
        if (found != null) {
            BlockPos pos;
            String world = found.level().dimension().location().toString();
            FarmerLandManager.Station despawnStation = FarmerLandManager.getNearestStation("DESPAWN", world, pos = found.blockPosition(), 6.0);
            if (despawnStation == null) {
                return false;
            }
            found.discard();
            playerTractors.remove(playerUuid);
        }
        return true;
    }

    public static boolean checkAndDespawnMachinery(ServerPlayer player, String type, String mode) {
        UUID playerUuid = player.getUUID();
        ServerLevel level = player.serverLevel();
        String uuidStr = playerUuid.toString();
        Entity found = null;
        for (Entity e : level.getAllEntities()) {
            boolean matches = false;
            if (type.equalsIgnoreCase("SEEDER") && e instanceof SeederTrailerEntity) {
                String eMode = e.getPersistentData().getString("SeederMode");
                if (mode.equalsIgnoreCase(eMode)) {
                    matches = true;
                }
            } else if (type.equalsIgnoreCase("FERTILIZER") && e instanceof FertilizerTrailerEntity) {
                matches = true;
            }
            if (!matches || !e.getPersistentData().contains("egk_owner_uuid") || !uuidStr.equals(e.getPersistentData().getString("egk_owner_uuid"))) continue;
            found = e;
            break;
        }
        if (found != null) {
            BlockPos pos;
            String world = found.level().dimension().location().toString();
            FarmerLandManager.Station despawnStation = FarmerLandManager.getNearestStation("DESPAWN", world, pos = found.blockPosition(), 6.0);
            if (despawnStation == null) {
                return false;
            }
            List<UUID> list = playerMachineries.get(playerUuid);
            if (list != null) {
                list.remove(found.getUUID());
                if (list.isEmpty()) {
                    playerMachineries.remove(playerUuid);
                }
            }
            found.discard();
        }
        return true;
    }

    public static void sendRateLimitedNotification(ServerPlayer player, String message, boolean warning, int cooldownTicks) {
        String key;
        long lastTime;
        if (player == null) {
            return;
        }
        long currentTime = player.level().getGameTime();
        if (currentTime - (lastTime = lastNotificationTimes.getOrDefault(key = player.getUUID().toString() + "_" + message, 0L).longValue()) >= (long)cooldownTicks) {
            lastNotificationTimes.put(key, currentTime);
            ModNetwork.sendToPlayer(new PacketShowNotification(message, warning), player);
        }
    }

    public static void clearPlayerNotificationTimes(UUID playerUuid) {
        String prefix = playerUuid.toString() + "_";
        lastNotificationTimes.keySet().removeIf(key -> key.startsWith(prefix));
    }

    public static void clearActiveVehicles() {
        playerTractors.clear();
        playerMachineries.clear();
        warnedOutsidePlayers.clear();
        lastNotificationTimes.clear();
    }

    public static class SpawnResult {
        public final boolean success;
        public final String errorMessage;
        public final FarmerLandManager.Station station;

        public SpawnResult(boolean success, String errorMessage, FarmerLandManager.Station station) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.station = station;
        }
    }
}
