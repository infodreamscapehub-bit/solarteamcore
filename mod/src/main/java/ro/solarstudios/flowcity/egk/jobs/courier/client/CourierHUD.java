package ro.solarstudios.flowcity.egk.jobs.courier.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class CourierHUD {
    private static int lastDistanceInt = -1;
    private static String cachedGpsText = "GPS: -";
    private static int lastCargoPackages = -1;
    private static int lastMaxPackages = -1;
    private static String cachedCargoText = "Colete: 0 / 3";
    private static String lastDestName = "INIT_UNLIKELY_VALUE";
    private static String cachedInfoText = "INFO: Fara destinatie";
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        boolean activeGps;
        String currentDestName;
        if (!ClientAccess.courierOnDuty) {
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
        String titleStr = "Serviciu Curierat";
        if (ClientAccess.courierLoadedPackages != lastCargoPackages || ClientAccess.courierMaxPackages != lastMaxPackages) {
            lastCargoPackages = ClientAccess.courierLoadedPackages;
            lastMaxPackages = ClientAccess.courierMaxPackages;
            cachedCargoText = "Colete: " + lastCargoPackages + " / " + lastMaxPackages;
        }
        if (!(currentDestName = ClientAccess.courierDestName).equals(lastDestName)) {
            lastDestName = currentDestName;
            if (currentDestName.isEmpty()) {
                cachedInfoText = "INFO: Fara destinatie";
            } else {
                Object shortName = currentDestName;
                if (((String)shortName).length() > 15) {
                    shortName = ((String)shortName).substring(0, 12) + "...";
                }
                cachedInfoText = "INFO: " + (String)shortName;
            }
        }
        String infoText = cachedInfoText;
        String cargoText = cachedCargoText;
        String gpsText = "";
        boolean drawArrow = false;
        float arrowAngle = 0.0f;
        activeGps = !ClientAccess.courierDestName.isEmpty();
        if (activeGps) {
            double dx = ClientAccess.courierDestX - mc.player.getX();
            double dz = ClientAccess.courierDestZ - mc.player.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            double angleRad = Math.atan2(dz, dx) - Math.toRadians((double)mc.player.getYRot() - 270.0);
            double angleDegrees = Math.toDegrees(angleRad);
            int distInt = (int)distance;
            if (distInt != lastDistanceInt) {
                lastDistanceInt = distInt;
                cachedGpsText = "GPS: " + distInt + "m";
            }
            gpsText = cachedGpsText;
            drawArrow = true;
            arrowAngle = (float)angleDegrees;
        } else {
            lastDistanceInt = -1;
            gpsText = cachedGpsText = "GPS: -";
            drawArrow = false;
        }
        int boxW = 160;
        int boxH = 42;
        int posX = (int)(virtualWidth - (float)boxW - 8.0f);
        int posY = (int)(virtualHeight * 0.185f);
        int bgColor = -803332572;
        int outlineColor = -23296;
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
