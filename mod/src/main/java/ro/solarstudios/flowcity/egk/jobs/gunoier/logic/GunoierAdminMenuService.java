package ro.solarstudios.flowcity.egk.jobs.gunoier.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketOpenGunoierAdminGui;

public final class GunoierAdminMenuService {
    private GunoierAdminMenuService() {
    }

    public static void openFor(ServerPlayer requester) {
        MinecraftServer server = requester.server;
        UUID playerId = requester.getUUID();
        ((CompletableFuture)JobDatabase.loadGunoierStations().thenCombine(JobDatabase.loadGunoierDestinations(), GunoierAdminData::new)).whenComplete((data, error) -> server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || !player.hasPermissions(2)) {
                return;
            }
            if (error != null) {
                EJobs.LOGGER.error("Failed to load Gunoier admin data", error);
                ModNetwork.sendToPlayer(new PacketShowNotification("Datele panoului Gunoier nu au putut fi incarcate.", true), player);
                return;
            }
            ArrayList<EconomyConfig.GunoierLevelConfig> levelConfigs = new ArrayList<EconomyConfig.GunoierLevelConfig>();
            for (int l = 1; l <= 10; ++l) {
                levelConfigs.add(EconomyConfig.getGunoierLevelConfig(l));
            }
            ModNetwork.sendToPlayer(new PacketOpenGunoierAdminGui(data.stations, data.destinations, EconomyConfig.getGunoierMoneyPerDelivery(), EconomyConfig.getGunoierMoneyPer10Blocks(), EconomyConfig.getGunoierDumpsiteRadius(), EconomyConfig.getGunoierXpPerDelivery(), levelConfigs), player);
        }));
    }

    private static final class GunoierAdminData {
        private final List<JobDatabase.GunoierStationData> stations;
        private final List<JobDatabase.GunoierDestinationData> destinations;

        private GunoierAdminData(List<JobDatabase.GunoierStationData> stations, List<JobDatabase.GunoierDestinationData> destinations) {
            this.stations = stations;
            this.destinations = destinations;
        }
    }
}
