package ro.solarstudios.flowcity.egk.phone.client.app.pets;

import net.minecraft.client.gui.GuiGraphics;

/** Harta orasului din tableta medicala EGK: in FlowCity doar un fundal (harta e in GPS). */
public final class PetsMapRenderer {
    private PetsMapRenderer() {}
    public static void renderCityMapCrop(GuiGraphics g, int x, int y, int w, int h, double cx, double cz, double radius) {
        g.fill(x, y, x + w, y + h, 0xFF1B2230);
    }
}
