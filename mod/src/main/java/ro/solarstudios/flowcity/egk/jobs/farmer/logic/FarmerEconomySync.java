package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncEconomy;

public class FarmerEconomySync {
    public static void syncEconomy(ServerPlayer player) {
        ModNetwork.sendToPlayer(new PacketSyncEconomy(EconomyConfig.getPlantingPrice(), EconomyConfig.getFertilizingPrice(), EconomyConfig.getAllPrices(), EconomyConfig.getPlantingXp(), EconomyConfig.getFertilizingXp(), EconomyConfig.getPlantingXpUnit(), EconomyConfig.getFertilizingXpUnit(), EconomyConfig.getAllXpValues(), EconomyConfig.getFarmerLevelConfigs(), EconomyConfig.getAllCropUnits(), EconomyConfig.getAllXpUnits()), player);
    }

    public static void syncEconomyToAll() {
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) {
            FarmerEconomySync.syncEconomy(player);
        }
    }
}
