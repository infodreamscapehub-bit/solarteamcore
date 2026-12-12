package ro.solarstudios.flowcity.egk.jobs.electrician.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class ElectricianHUD {
    private static int lastDeliveredCount = -1;
    private static int lastTotalTasks = -1;
    private static String cachedCargoText = "Sarcini: 0 / 0";
    private static String lastDestName = "INIT_UNLIKELY_VALUE";
    private static String cachedInfoText = "INFO: Fara comanda";
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        String currentDestName;
        if (!ClientAccess.electricianOnDuty) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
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
        String titleStr = "Dispecerat Electrician";
        if (ClientAccess.electricianDeliveredCount != lastDeliveredCount || ClientAccess.electricianTotalTasks != lastTotalTasks) {
            lastDeliveredCount = ClientAccess.electricianDeliveredCount;
            lastTotalTasks = ClientAccess.electricianTotalTasks;
            cachedCargoText = "Sarcini: " + lastDeliveredCount + " / " + lastTotalTasks;
        }
        if (!(currentDestName = ClientAccess.electricianDestName).equals(lastDestName)) {
            lastDestName = currentDestName;
            if (currentDestName.isEmpty()) {
                cachedInfoText = "INFO: Fara comanda";
            } else {
                Object shortName = currentDestName;
                if (((String)shortName).length() > 15) {
                    shortName = ((String)shortName).substring(0, 12) + "...";
                }
                cachedInfoText = "Locatie: " + (String)shortName;
            }
        }
        String infoText = cachedInfoText;
        String cargoText = cachedCargoText;
        int boxW = 160;
        int boxH = 42;
        int posX = (int)(virtualWidth - (float)boxW - 8.0f);
        int posY = (int)(virtualHeight * 0.185f);
        int bgColor = -803332572;
        int outlineColor = -73429;
        int textColor = -1;
        RenderUtils.drawGlassPanel(graphics, posX, posY, boxW, boxH, bgColor, outlineColor);
        int titleX = posX + (boxW - mc.font.width(titleStr)) / 2;
        graphics.drawString(mc.font, titleStr, titleX, posY + 5, outlineColor, false);
        int cargoX = posX + (boxW - mc.font.width(cargoText)) / 2;
        graphics.drawString(mc.font, cargoText, cargoX, posY + 16, textColor, false);
        graphics.drawString(mc.font, infoText, posX + 10, posY + 28, -2039584, false);
        graphics.pose().popPose();
    };
}
