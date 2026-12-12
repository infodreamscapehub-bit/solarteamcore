package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarReelTensionScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarSliderPrecisionScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarTimingCircleScreen;

public class PescarMinigameScreen
extends Screen {
    private final int minigameType;
    private final String catchItemId;
    private final int catchQty;

    public PescarMinigameScreen(int minigameType, String itemId, int count) {
        super((Component)Component.literal((String)"Minigoc Pescuit Router"));
        this.minigameType = minigameType;
        this.catchItemId = itemId;
        this.catchQty = count;
    }

    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        switch (this.minigameType) {
            case 1: {
                mc.setScreen((Screen)new PescarReelTensionScreen(this.catchItemId, this.catchQty));
                break;
            }
            case 2: {
                mc.setScreen((Screen)new PescarSliderPrecisionScreen(this.catchItemId, this.catchQty));
                break;
            }
            case 3: {
                mc.setScreen((Screen)new PescarTimingCircleScreen(this.catchItemId, this.catchQty));
                break;
            }
            default: {
                mc.setScreen((Screen)new PescarReelTensionScreen(this.catchItemId, this.catchQty));
            }
        }
    }

    public boolean isPauseScreen() {
        return false;
    }
}
