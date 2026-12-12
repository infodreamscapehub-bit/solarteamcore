package ro.solarstudios.flowcity.egk.jobs.pescar.logic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSyncPescarStats;

public class PescarRouteManager {
    private static final Map<UUID, Boolean> onDutyPlayers = new ConcurrentHashMap<UUID, Boolean>();
    private static final Map<UUID, JobDatabase.PescarDropData> pendingCatches = new ConcurrentHashMap<UUID, JobDatabase.PescarDropData>();
    private static final Map<UUID, Long> pendingCatchTimestamps = new ConcurrentHashMap<UUID, Long>();
    private static final long CATCH_TIMEOUT_MS = 45000L;

    public static void init() {
        PescarRouteManager.clearActiveRoutes();
    }

    public static boolean isOnDuty(UUID uuid) {
        return onDutyPlayers.getOrDefault(uuid, false);
    }

    public static boolean startDuty(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (PescarRouteManager.isOnDuty(uuid)) {
            return false;
        }
        onDutyPlayers.put(uuid, true);
        PescarRouteManager.syncPescarData(player);
        return true;
    }

    public static void endDuty(UUID uuid) {
        onDutyPlayers.remove(uuid);
        PescarRouteManager.clearPendingCatch(uuid);
    }

    public static void setPendingCatch(UUID uuid, JobDatabase.PescarDropData drop) {
        pendingCatches.put(uuid, drop);
        pendingCatchTimestamps.put(uuid, System.currentTimeMillis());
    }

    public static JobDatabase.PescarDropData getPendingCatch(UUID uuid) {
        JobDatabase.PescarDropData drop = pendingCatches.get(uuid);
        if (drop == null) {
            return null;
        }
        Long timestamp = pendingCatchTimestamps.get(uuid);
        if (timestamp != null && System.currentTimeMillis() - timestamp > 45000L) {
            pendingCatches.remove(uuid);
            pendingCatchTimestamps.remove(uuid);
            return null;
        }
        return drop;
    }

    public static void clearPendingCatch(UUID uuid) {
        pendingCatches.remove(uuid);
        pendingCatchTimestamps.remove(uuid);
    }

    public static void syncPescarData(ServerPlayer player) {
        UUID uuid = player.getUUID();
        ((CompletableFuture)JobDatabase.getPescarProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
            boolean active = PescarRouteManager.isOnDuty(uuid);
            int maxXP = EconomyConfig.getPescarXpRequiredForLevel(progress.level);
            double moneyPerFish = EconomyConfig.getPescarMoneyPerFish();
            int xpPerFish = EconomyConfig.getPescarXpPerFish();
            double moneyBonus = EconomyConfig.getPescarMoneyBonusForLevel(progress.level);
            int boost = JobBoostHelper.getBoostPercent(player, "pescar");
            ModNetwork.sendToPlayer(new PacketSyncPescarStats(progress.level, progress.xp, progress.unpaidFish, progress.unpaidMoney, progress.unpaidXp, active, progress.totalMoney, maxXP, moneyPerFish, xpPerFish, moneyBonus, boost), player);
        }))).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to sync pescar progress for player " + player.getName().getString(), ex);
            return null;
        });
    }

    public static void clearActiveRoutes() {
        onDutyPlayers.clear();
        pendingCatches.clear();
        pendingCatchTimestamps.clear();
    }
}
