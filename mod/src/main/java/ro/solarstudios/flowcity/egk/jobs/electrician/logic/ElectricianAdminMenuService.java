package ro.solarstudios.flowcity.egk.jobs.electrician.logic;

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
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenElectricianAdminGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public final class ElectricianAdminMenuService {
    private ElectricianAdminMenuService() {
    }

    public static void openFor(ServerPlayer requester) {
        if (requester == null || !requester.hasPermissions(2)) {
            return;
        }
        MinecraftServer server = requester.server;
        UUID playerId = requester.getUUID();
        ((CompletableFuture)JobDatabase.loadElectricianStations().thenCombine(JobDatabase.loadElectricianDestinations(), ElectricianAdminData::new)).whenComplete((data, error) -> server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || player.isRemoved()) {
                return;
            }
            if (error != null) {
                EJobs.LOGGER.error("Failed to load electrician admin data", error);
                ModNetwork.sendToPlayer(new PacketShowNotification("Eroare la incarcarea datelor electrician.", true), player);
                return;
            }
            ArrayList<EconomyConfig.ElectricianLevelConfig> levelConfigs = new ArrayList<EconomyConfig.ElectricianLevelConfig>();
            for (int i = 1; i <= 10; ++i) {
                levelConfigs.add(EconomyConfig.getElectricianLevelConfig(i));
            }
            ModNetwork.sendToPlayer(new PacketOpenElectricianAdminGui(data.stations, data.destinations, EconomyConfig.getElectricianMoneyPerDelivery(), EconomyConfig.getElectricianMoneyPer10Blocks(), EconomyConfig.getElectricianXpPerDelivery(), levelConfigs), player);
        }));
    }

    private static final class ElectricianAdminData {
        final List<JobDatabase.ElectricianStationData> stations;
        final List<JobDatabase.ElectricianDestinationData> destinations;

        ElectricianAdminData(List<JobDatabase.ElectricianStationData> stations, List<JobDatabase.ElectricianDestinationData> destinations) {
            this.stations = stations;
            this.destinations = destinations;
        }
    }
}
