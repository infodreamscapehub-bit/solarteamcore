package ro.solarstudios.flowcity.egk.utility.primarie.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.egk.utility.primarie.client.PrimarieScreen;

public class PrimarieClientHandlers {
    public static void openScreen(String configJson, String firmsJson, boolean isAdmin, List<Integer> allowedFirms) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            Screen patt371$temp = mc.screen;
            if (patt371$temp instanceof PrimarieScreen) {
                PrimarieScreen oldScreen = (PrimarieScreen)patt371$temp;
                oldScreen.updateAllowedFirms(allowedFirms);
                oldScreen.updateData(configJson, firmsJson);
            } else {
                mc.setScreen((Screen)new PrimarieScreen(configJson, firmsJson, isAdmin, allowedFirms));
            }
        });
    }
}
