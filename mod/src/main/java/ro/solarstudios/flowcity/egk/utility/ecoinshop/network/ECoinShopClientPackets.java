package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.ECoinShopAdminScreen;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.ECoinShopClient;

@OnlyIn(value=Dist.CLIENT)
public final class ECoinShopClientPackets {
    private ECoinShopClientPackets() {
    }

    public static void snapshot(ECoinShopModels.Snapshot snapshot, boolean admin) {
        ECoinShopClient.snapshot(snapshot, admin);
    }

    public static void purchaseResult(ECoinShopModels.PurchaseResult result) {
        ECoinShopClient.purchaseResult(result);
    }

    public static void message(String message, boolean success) {
        ECoinShopClient.message(message, success);
    }

    public static void dashboard(ECoinShopModels.Dashboard dashboard) {
        ECoinShopClient.dashboard(dashboard);
    }

    public static void sendAdminPurchases(List<ECoinShopModels.PurchaseSummary> purchases, int page, int totalPages) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ECoinShopAdminScreen) {
            ECoinShopAdminScreen admin = (ECoinShopAdminScreen)screen;
            admin.updatePurchases(purchases, page, totalPages);
        }
    }
}
