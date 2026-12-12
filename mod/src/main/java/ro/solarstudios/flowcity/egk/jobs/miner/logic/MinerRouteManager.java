package ro.solarstudios.flowcity.egk.jobs.miner.logic;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketSyncMinerStats;

public class MinerRouteManager {
    private static final Set<UUID> ACTIVE_WORKERS = Collections.newSetFromMap(new ConcurrentHashMap());

    public static void init() {
        MinerRouteManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        MinerZoneManager.reloadFromDatabase();
    }

    public static boolean startDuty(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (ACTIVE_WORKERS.contains(uuid)) {
            return false;
        }
        ACTIVE_WORKERS.add(uuid);
        MinerRouteManager.syncMinerData(player);
        return true;
    }

    public static void endDuty(UUID uuid) {
        ACTIVE_WORKERS.remove(uuid);
    }

    public static boolean isOnDuty(UUID uuid) {
        return ACTIVE_WORKERS.contains(uuid);
    }

    public static void clearActiveRoutes() {
        ACTIVE_WORKERS.clear();
    }

    public static JobDatabase.StationData getClosestStation(String type, String world, double x, double y, double z) {
        JobDatabase.StationData closest = null;
        double closestDistSq = Double.MAX_VALUE;
        for (MinerZoneManager.Station station : MinerZoneManager.getStations().values()) {
            double dz;
            double dy;
            double dx;
            double distSq;
            if (!station.type.equalsIgnoreCase(type) || !station.world.equalsIgnoreCase(world) || !((distSq = (dx = x - station.x) * dx + (dy = y - station.y) * dy + (dz = z - station.z) * dz) < closestDistSq)) continue;
            closest = new JobDatabase.StationData(station.name, station.type, station.world, station.x, station.y, station.z, station.yaw);
            closestDistSq = distSq;
        }
        return closest;
    }

    public static void syncMinerData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        MinecraftServer server = player.server;
        ((CompletableFuture)JobDatabase.getMinerProgress(uuid).thenAccept(progress -> server.execute(() -> {
            ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
            if (targetPlayer == null || targetPlayer.isRemoved()) {
                return;
            }
            boolean onDuty = MinerRouteManager.isOnDuty(uuid);
            int maxXP = EconomyConfig.getMinerLevelConfig((int)progress.level).xpRequired;
            double moneyPerOre = EconomyConfig.getMinerMoneyPerOre();
            int xpPerOre = EconomyConfig.getMinerXpPerOre();
            int boost = JobBoostHelper.getBoostPercent(targetPlayer, "miner");
            ModNetwork.sendToPlayer(new PacketSyncMinerStats(progress.level, progress.xp, maxXP, progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, moneyPerOre, xpPerOre, boost), targetPlayer);
        }))).exceptionally(throwable -> {
            EJobs.LOGGER.error("Failed to sync miner data for " + String.valueOf(uuid), throwable);
            return null;
        });
    }
}
