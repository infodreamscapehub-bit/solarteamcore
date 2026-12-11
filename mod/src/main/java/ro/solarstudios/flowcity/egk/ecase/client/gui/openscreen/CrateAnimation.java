package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public interface CrateAnimation {
    public void start(CratesScreen var1, Crate var2, CrateReward var3, double var4);

    public void tick(CratesScreen var1);

    public void render(GuiGraphics var1, CratesScreen var2, int var3, int var4, float var5, long var6, float var8);

    default public boolean mouseClicked(CratesScreen screen, double mouseX, double mouseY, int button) {
        return false;
    }
}
