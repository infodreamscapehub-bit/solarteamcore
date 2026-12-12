package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class FarmerStatSyncManager {
    private static final Map<UUID, PendingStats> pendingStats = new ConcurrentHashMap<UUID, PendingStats>();

    public static void incrementStats(UUID playerUuid, int planted, int fertilized, int harvested, double money, double xp) {
        pendingStats.compute(playerUuid, (uuid, stats) -> {
            if (stats == null) {
                stats = new PendingStats();
            }
            stats.planted += planted;
            stats.fertilized += fertilized;
            stats.harvested += harvested;
            stats.money += money;
            stats.xp += xp;
            return stats;
        });
    }

    public static void syncAllToDatabase() {
        for (UUID uuid : new ArrayList<UUID>(pendingStats.keySet())) {
            FarmerStatSyncManager.syncPlayerToDatabase(uuid);
        }
    }

    public static CompletableFuture<Void> syncPlayerToDatabase(UUID playerUuid) {
        PendingStats stats = pendingStats.remove(playerUuid);
        if (stats != null && (stats.planted > 0 || stats.fertilized > 0 || stats.harvested > 0 || stats.money > 0.0 || stats.xp > 0.0)) {
            int xpInt = (int)stats.xp;
            return JobDatabase.incrementUnpaidStats(playerUuid, stats.planted, stats.fertilized, stats.harvested, stats.money, xpInt);
        }
        return CompletableFuture.completedFuture(null);
    }

    public static void clearPendingStats(UUID playerUuid) {
        pendingStats.remove(playerUuid);
    }

    public static void flushAllPendingStats() {
        ArrayList<CompletableFuture<Void>> futures = new ArrayList<CompletableFuture<Void>>();
        for (UUID uuid : new ArrayList<UUID>(pendingStats.keySet())) {
            PendingStats stats = pendingStats.remove(uuid);
            if (stats == null || stats.planted <= 0 && stats.fertilized <= 0 && stats.harvested <= 0 && !(stats.money > 0.0) && !(stats.xp > 0.0)) continue;
            int xpInt = (int)stats.xp;
            futures.add(JobDatabase.incrementUnpaidStats(uuid, stats.planted, stats.fertilized, stats.harvested, stats.money, xpInt));
        }
        if (!futures.isEmpty()) {
            try {
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            }
            catch (Exception e) {
                EJobs.LOGGER.error("Failed to flush pending stats to database synchronously", (Throwable)e);
            }
        }
    }

    public static class PendingStats {
        public int planted;
        public int fertilized;
        public int harvested;
        public double money;
        public double xp;
    }
}
