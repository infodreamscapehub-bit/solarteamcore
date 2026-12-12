package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.client.gui.GuiGraphics;

/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class GarageUiHelper {
    private GarageUiHelper() {}
    public static void drawHorizontalGradient(GuiGraphics g, int x, int y, int w, int h, int c1, int c2) {
        g.fillGradient(x, y, x + w, y + h, c1 | 0xFF000000 & c1, c2);
    }
    public static void drawTrunkLockIcon(GuiGraphics g, int x, int y, int w, int h, boolean locked, boolean hovered) {
        int bg = hovered ? 0x55FFFFFF : 0x33FFFFFF;
        g.fill(x, y, x + w, y + h, bg);
        int c = locked ? 0xFFE05555 : 0xFF55E07A;
        int bx = x + w / 4, by = y + h / 2, bw = w / 2, bh = h / 2 - 2;
        g.fill(bx, by, bx + bw, by + bh, c);
        g.fill(bx + 2, by - h / 4, bx + 3, by, c);
        g.fill(bx + bw - 3, by - h / 4 + (locked ? 0 : 2), bx + bw - 2, by, c);
        g.fill(bx + 2, by - h / 4, bx + bw - 2, by - h / 4 + 1, c);
    }
    public static String formatPlate(String plate) { return plate == null ? "" : plate.toUpperCase(java.util.Locale.ROOT); }
}
