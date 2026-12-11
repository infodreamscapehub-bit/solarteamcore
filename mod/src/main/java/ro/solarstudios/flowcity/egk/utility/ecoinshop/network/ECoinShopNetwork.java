package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRateLimiter;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopVehicleService;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinDashboard;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinSnapshot;
import ro.solarstudios.flowcity.egk.utility.id.IdStorage;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public final class ECoinShopNetwork {
    private ECoinShopNetwork() {
    }

    public static void sendSnapshot(ServerPlayer player, int page, boolean admin) {
        if (!ECoinShopRateLimiter.allow(player.getUUID(), ECoinShopRateLimiter.Action.REFRESH)) {
            return;
        }
        Integer id = IdStorage.getId(player.getUUID());
        int queryPage = admin ? -99 : page;
        ECoinShopRepository.snapshot(player.getUUID(), id == null ? -1 : id, queryPage, ECoinShopVehicleService.isGarageFull(player)).whenComplete((snapshot, error) -> player.server.execute(() -> {
            if (error != null) {
                EgkNet.sendToPlayer(new S2C_ECoinMessage("Nu am putut incarca magazinul.", false), player);
            } else {
                EgkNet.sendToPlayer(new S2C_ECoinSnapshot((ECoinShopModels.Snapshot)snapshot, admin), player);
                if (admin) {
                    ECoinShopRepository.dashboard().whenComplete((dashboard, dashboardError) -> player.server.execute(() -> {
                        if (dashboardError == null) {
                            EgkNet.sendToPlayer(new S2C_ECoinDashboard((ECoinShopModels.Dashboard)dashboard), player);
                        }
                    }));
                }
            }
        }));
    }
}
