package ro.solarstudios.flowcity.egk.jobs.gunoier.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class GunoierHUD {
    private static int lastLoadedBags = -1;
    private static int lastMaxBags = -1;
    private static String cachedCargoText = "Saci: 0 / 5";
    private static String lastDestName = "INIT_UNLIKELY_VALUE";
    private static String cachedInfoText = "Locatie: Fara comanda";
    private static long lastTime = 0L;
    private static float slideProgress = 0.0f;
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        String currentDestName;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (lastTime == 0L) {
            lastTime = now;
        }
        long dt = now - lastTime;
        lastTime = now;
        if (dt > 100L) {
            dt = 16L;
        }
        if (ClientAccess.gunoierOnDuty) {
            if (slideProgress < 1.0f) {
                slideProgress = Math.min(1.0f, slideProgress + (float)dt / 350.0f);
            }
        } else if (slideProgress > 0.0f) {
            slideProgress = Math.max(0.0f, slideProgress - (float)dt / 350.0f);
        }
        if (!ClientAccess.gunoierOnDuty && slideProgress <= 0.0f) {
            lastTime = 0L;
            return;
        }
        double currentScale = mc.getWindow().getGuiScale();
        if (currentScale <= 0.0) {
            currentScale = 1.0;
        }
        double targetScale = Math.max(1.0, (double)mc.getWindow().getHeight() / 540.0);
        float scaleFactor = (float)(targetScale / currentScale);
        float virtualWidth = (float)((double)mc.getWindow().getWidth() / targetScale);
        float virtualHeight = (float)((double)mc.getWindow().getHeight() / targetScale);
        graphics.pose().pushPose();
        graphics.pose().scale(scaleFactor, scaleFactor, 1.0f);
        if (ClientAccess.gunoierLoadedBags != lastLoadedBags || ClientAccess.gunoierMaxBags != lastMaxBags) {
            lastLoadedBags = ClientAccess.gunoierLoadedBags;
            lastMaxBags = ClientAccess.gunoierMaxBags;
            cachedCargoText = "Saci: " + lastLoadedBags + " / " + lastMaxBags;
        }
        if (!(currentDestName = ClientAccess.gunoierDestName).equals(lastDestName)) {
            lastDestName = currentDestName;
            if (currentDestName.isEmpty()) {
                cachedInfoText = "Locatie: Fara comanda";
            } else {
                Object shortName = currentDestName;
                if (((String)shortName).length() > 14) {
                    shortName = ((String)shortName).substring(0, 11) + "...";
                }
                cachedInfoText = "Locatie: " + (String)shortName;
            }
        }
        String infoText = cachedInfoText;
        String cargoText = cachedCargoText;
        int boxW = 160;
        int boxH = 42;
        int targetX = (int)(virtualWidth - (float)boxW - 8.0f);
        int posY = (int)(virtualHeight * 0.185f);
        float t = 1.0f - slideProgress;
        float ease = t * t * t;
        int posX = (int)((float)targetX + ease * (float)(boxW + 20));
        RenderUtils.drawGlassPanel(graphics, posX, posY, boxW, boxH, -586412265, -14800581);
        graphics.fill(posX, posY + 2, posX + 3, posY + boxH - 2, -15681151);
        boolean pulse = (int)((double)System.currentTimeMillis() / 400.0) % 2 == 0;
        int dotColor = pulse ? -15681151 : 1074837889;
        graphics.fill(posX + 10, posY + 8, posX + 14, posY + 12, dotColor);
        graphics.renderOutline(posX + 9, posY + 7, 6, 6, -2130706433);
        graphics.drawString(mc.font, "DISPECERAT GUNOIER", posX + 22, posY + 6, -1, true);
        graphics.drawString(mc.font, cargoText, posX + 10, posY + 18, -1906448, false);
        graphics.drawString(mc.font, infoText, posX + 10, posY + 30, -16337196, false);
        graphics.pose().popPose();
    };
}
