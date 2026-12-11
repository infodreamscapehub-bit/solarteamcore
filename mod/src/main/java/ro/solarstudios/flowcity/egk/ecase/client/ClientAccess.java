package ro.solarstudios.flowcity.egk.ecase.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ClientAccess {
    public static final List<Crate> SYNCED_CRATES = new ArrayList<Crate>();
    public static final List<SavedItem> SYNCED_SAVED_ITEMS = new ArrayList<SavedItem>();

    public static void openCratesGui(List<Crate> crates, String preselectedCrateId) {
        SYNCED_CRATES.clear();
        SYNCED_CRATES.addAll(crates);
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof CrateAdminScreen) {
            CrateAdminScreen adminScreen = (CrateAdminScreen)screen;
            adminScreen.refreshCrates();
        } else {
            Minecraft.getInstance().setScreen((Screen)new CratesScreen(preselectedCrateId));
        }
    }

    public static void handleCrateRollResult(String crateId, int winnerRewardId) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof CratesScreen) {
            CratesScreen screen2 = (CratesScreen)screen;
            screen2.startRollAnimation(crateId, winnerRewardId);
        }
    }

    public static void openCrateAdminGui(List<Crate> crates, List<SavedItem> savedItems) {
        SYNCED_CRATES.clear();
        SYNCED_CRATES.addAll(crates);
        SYNCED_SAVED_ITEMS.clear();
        SYNCED_SAVED_ITEMS.addAll(savedItems);
        Minecraft.getInstance().setScreen((Screen)new CrateAdminScreen());
    }

    public static void handleSyncSavedItems(List<SavedItem> savedItems) {
        SYNCED_SAVED_ITEMS.clear();
        SYNCED_SAVED_ITEMS.addAll(savedItems);
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof CrateAdminScreen) {
            CrateAdminScreen screen2 = (CrateAdminScreen)screen;
            screen2.refreshSavedItems();
        }
    }
}
