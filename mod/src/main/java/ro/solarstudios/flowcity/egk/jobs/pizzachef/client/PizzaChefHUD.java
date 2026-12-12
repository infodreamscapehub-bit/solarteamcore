package ro.solarstudios.flowcity.egk.jobs.pizzachef.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class PizzaChefHUD {
    private static int lastDistanceInt = -1;
    private static int lastStage = -1;
    private static int lastQuality = -1;
    private static int lastTemp = -1;
    private static String lastPizzaName = "";
    private static String cachedStatusText = "Bucatarie: Alege comanda";
    private static String cachedDetailText = "Stare: Idle";
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        if (!ClientAccess.pizzaChefOnDuty) {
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
        String titleStr = "Pizza Chef & Delivery";
        int stage = ClientAccess.pizzaChefMakingStage;
        int quality = ClientAccess.pizzaChefQuality;
        int temp = ClientAccess.pizzaChefTemp;
        String pizzaName = ClientAccess.pizzaChefActivePizzaName;
        if (stage != lastStage || quality != lastQuality || temp != lastTemp || !pizzaName.equals(lastPizzaName)) {
            lastStage = stage;
            lastQuality = quality;
            lastTemp = temp;
            lastPizzaName = pizzaName;
            if (stage == 0) {
                cachedStatusText = "Bucatarie: Asteapta comanda";
                cachedDetailText = "Status: Inactiv";
            } else if (stage == 5) {
                cachedStatusText = String.format("%s (%d\u2605)", pizzaName, quality);
                cachedDetailText = "Calda: " + temp + "%";
            } else {
                String stageName = "";
                switch (stage) {
                    case 1: {
                        stageName = "Intinde aluatul";
                        break;
                    }
                    case 2: {
                        stageName = "Pune ingredientele";
                        break;
                    }
                    case 3: {
                        stageName = "Coace pizza";
                        break;
                    }
                    case 4: {
                        stageName = "Impacheteaza pizza";
                    }
                }
                cachedStatusText = String.format("%s (%d\u2605)", pizzaName, quality);
                cachedDetailText = "Etapa: " + stageName;
            }
        }
        String statusText = cachedStatusText;
        String detailText = cachedDetailText;
        int boxW = 160;
        int boxH = 42;
        int posX = (int)(virtualWidth - (float)boxW - 8.0f);
        int posY = (int)(virtualHeight * 0.185f);
        int bgColor = -803206138;
        int outlineColor = -678365;
        int textColor = -2320;
        RenderUtils.drawGlassPanel(graphics, posX, posY, boxW, boxH, bgColor, outlineColor);
        int titleX = posX + (boxW - mc.font.width(titleStr)) / 2;
        graphics.drawString(mc.font, titleStr, titleX, posY + 5, outlineColor, false);
        int statusX = posX + (boxW - mc.font.width(statusText)) / 2;
        graphics.drawString(mc.font, statusText, statusX, posY + 16, textColor, false);
        graphics.drawString(mc.font, detailText, posX + 10, posY + 28, -13144, false);
        graphics.pose().popPose();
    };
}
