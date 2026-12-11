package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import java.time.LocalTime;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;

public class GarageGuiHelper {
    private static String cachedTimeStr = "";
    private static int lastMinute = -1;

    public static void drawModernBackground(Screen screen, GuiGraphics g, int mouseX, int mouseY, int cardX, int cardY, int cardW, int cardH, String title, String subtitle) {
        g.fill(0, 0, screen.width, screen.height, 0x45000000);
        ShopRenderUtils.drawGlassPanel(g, cardX, cardY, cardW, cardH, -301133285, -16711800);
        g.fill(cardX + 2, cardY + 2, cardX + cardW - 2, cardY + 24, -15459285);
        g.fill(cardX + 2, cardY + 23, cardX + cardW - 2, cardY + 24, -16711800);
        Font font = screen.getMinecraft().font;
        g.drawString(font, title, cardX + 8, cardY + 7, -16711800, false);
        if (subtitle != null && !subtitle.isEmpty()) {
            g.drawString(font, subtitle, cardX + cardW - font.width(subtitle) - 8, cardY + 8, -7820613, false);
        }
        int footerY = cardY + cardH - 16;
        g.fill(cardX + 6, footerY, cardX + cardW - 6, footerY + 1, 0x11FFFFFF);
        LocalTime time = LocalTime.now();
        if (time.getMinute() != lastMinute) {
            lastMinute = time.getMinute();
            cachedTimeStr = String.format(Locale.US, "%02d:%02d", time.getHour(), time.getMinute());
        }
        g.drawString(font, "EGK OS", cardX + 8, footerY + 4, -12298906, false);
        g.drawString(font, cachedTimeStr, cardX + cardW - font.width(cachedTimeStr) - 8, footerY + 4, -12298906, false);
    }
}
