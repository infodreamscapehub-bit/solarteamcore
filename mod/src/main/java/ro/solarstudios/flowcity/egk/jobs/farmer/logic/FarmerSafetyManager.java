package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZoneManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;

public class FarmerSafetyManager {
    private static final Map<UUID, Integer> warningTimers = new HashMap<UUID, Integer>();

    public static void tickSafety(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean hasMachinery;
            UUID playerUuid = player.getUUID();
            boolean hasTractor = FarmerVehicleManager.hasActiveTractor(playerUuid);
            hasMachinery = FarmerVehicleManager.getActiveMachineryCount(playerUuid) > 0;
            if (hasTractor || hasMachinery) {
                double safetyDist;
                BlockPos pos;
                String world = player.level().dimension().location().toString();
                boolean safe = FarmerSafetyZoneManager.isNearAnySafetyZone(world, pos = player.blockPosition(), safetyDist = EconomyConfig.getSafetyDistance());
                if (!safe) {
                    int count = warningTimers.getOrDefault(playerUuid, 20);
                    if (--count <= 0) {
                        FarmerStatSyncManager.syncPlayerToDatabase(playerUuid);
                        FarmerVehicleManager.despawnAll(playerUuid, player.serverLevel());
                        player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Timpul a expirat! Utilajele au fost despawnate. Sumele acumulate au fost salvate pentru decontare la ghiseul NPC."));
                        FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                        warningTimers.remove(playerUuid);
                        continue;
                    }
                    warningTimers.put(playerUuid, count);
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7c[Farmer] Ai parasit zona de siguranta! Intoarce-te in " + count + " secunde sau utilajele vor fi despawnate!")), true);
                    continue;
                }
                if (!warningTimers.containsKey(playerUuid)) continue;
                warningTimers.remove(playerUuid);
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Farmer] Te-ai intors in zona de siguranta. Jobul continua normal."));
                continue;
            }
            warningTimers.remove(playerUuid);
        }
        FarmerTeamManager.checkAllTeamsLeases(server);
    }

    public static void handlePlayerLogout(UUID playerUuid) {
        warningTimers.remove(playerUuid);
        FarmerStatSyncManager.syncPlayerToDatabase(playerUuid);
    }

    public static void clearAll() {
        warningTimers.clear();
    }
}
