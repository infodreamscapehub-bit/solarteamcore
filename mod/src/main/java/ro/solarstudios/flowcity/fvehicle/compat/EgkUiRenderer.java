package ro.solarstudios.flowcity.fvehicle.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Desene simple de interfata (panouri rotunjite, text scalat). */
/** Inlocuitor pentru o clasa EGK de care depindea eVehicle; in FlowCity nu face nimic (sau face varianta simpla). */
public final class EgkUiRenderer {
    private EgkUiRenderer() {}
    public static void drawShadow(GuiGraphics g, int x, int y, int w, int h) {
        for (int i = 1; i <= 4; i++) g.fill(x - i, y - i + 2, x + w + i, y + h + i + 2, (0x10 - i * 3 << 24));
    }
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int r, int bg, int border) {
        g.fill(x + 1, y, x + w - 1, y + h, bg);
        g.fill(x, y + 1, x + 1, y + h - 1, bg);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, bg);
        g.fill(x + 1, y, x + w - 1, y + 1, border);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        g.fill(x, y + 1, x + 1, y + h - 1, border);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }
    public static void drawTopHighlight(GuiGraphics g, int x, int y, int w, int h) {
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h, 0x18FFFFFF, 0x00FFFFFF);
    }
    public static void drawPill(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
        drawPanel(g, x, y, w, h, h / 2, bg, border);
    }
    public static void drawScaledText(GuiGraphics g, Font font, String text, float x, float y, int color, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }
    public static String trimToWidth(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }
    public static int interpolateColor(int a, int b, float t) {
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
    }
}
