package ro.solarstudios.flowcity.egk.utility.ecoinshop.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.ECoinShopAdminScreen;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.ECoinShopScreen;

public final class ECoinShopClient {
    private ECoinShopClient() {
    }

    public static void snapshot(ECoinShopModels.Snapshot snapshot, boolean admin) {
        Minecraft mc = Minecraft.getInstance();
        if (admin) {
            Screen screen = mc.screen;
            if (screen instanceof ECoinShopAdminScreen) {
                ECoinShopAdminScreen screen2 = (ECoinShopAdminScreen)screen;
                screen2.update(snapshot);
            } else {
                mc.setScreen((Screen)new ECoinShopAdminScreen(snapshot));
            }
        } else {
            Screen screen = mc.screen;
            if (screen instanceof ECoinShopScreen) {
                ECoinShopScreen screen3 = (ECoinShopScreen)screen;
                screen3.update(snapshot);
            } else {
                mc.setScreen((Screen)new ECoinShopScreen(snapshot));
            }
        }
    }

    public static void purchaseResult(ECoinShopModels.PurchaseResult result) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ECoinShopScreen) {
            ECoinShopScreen screen2 = (ECoinShopScreen)screen;
            screen2.purchaseResult(result);
        }
    }

    public static void message(String message, boolean success) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ECoinShopScreen) {
            ECoinShopScreen screen2 = (ECoinShopScreen)screen;
            screen2.message(message, success);
        } else {
            screen = Minecraft.getInstance().screen;
            if (screen instanceof ECoinShopAdminScreen) {
                ECoinShopAdminScreen screen3 = (ECoinShopAdminScreen)screen;
                screen3.message(message, success);
            }
        }
    }

    public static void dashboard(ECoinShopModels.Dashboard dashboard) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ECoinShopAdminScreen) {
            ECoinShopAdminScreen screen2 = (ECoinShopAdminScreen)screen;
            screen2.updateDashboard(dashboard);
        }
    }
}
