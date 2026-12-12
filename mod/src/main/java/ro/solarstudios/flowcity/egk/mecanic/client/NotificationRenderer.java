package ro.solarstudios.flowcity.egk.mecanic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class NotificationRenderer {
    private static String currentMessage = null;
    private static int displayTicks = 0;
    private static boolean isErrorMessage = false;
    private static String lastProcessedMessage = null;
    private static String cachedDisplayStr = null;
    private static int cachedTextWidth = 0;

    public static void showNotification(String message, boolean isError) {
        currentMessage = message;
        displayTicks = 100;
        isErrorMessage = isError;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && displayTicks > 0 && --displayTicks == 0) {
            currentMessage = null;
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        if (currentMessage == null || displayTicks <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics guiGraphics = event.getGuiGraphics();
        Font font = mc.font;
        double currentScale = mc.getWindow().getGuiScale();
        if (currentScale <= 0.0) {
            currentScale = 1.0;
        }
        double targetScale = Math.max(1.0, (double)mc.getWindow().getHeight() / 540.0);
        float scaleFactor = (float)(targetScale / currentScale);
        float virtualWidth = (float)((double)mc.getWindow().getWidth() / targetScale);
        float virtualHeight = (float)((double)mc.getWindow().getHeight() / targetScale);
        int textWidth = font.width(currentMessage);
        int boxW = Math.max(240, textWidth + 30);
        int boxH = 26;
        int boxX = (int)((virtualWidth - (float)boxW) / 2.0f);
        int boxY = 15;
        float partialTick = event.getPartialTick();
        float age = (float)(100 - displayTicks) + partialTick;
        float scale = 1.0f;
        int alpha = 255;
        float p;
        if (age <= 15.0f) {
            p = age / 15.0f;
            float ts = p - 1.0f;
            scale = 1.0f + 2.70158f * ts * ts * ts + 1.70158f * ts * ts;
            alpha = (int)(Math.min(1.0f, p * 2.0f) * 255.0f);
        } else if (age > 85.0f) {
            p = (age - 85.0f) / 15.0f;
            p = Math.min(1.0f, Math.max(0.0f, p));
            scale = (1.0f - p) * (1.0f + 2.0f * p);
            alpha = (int)(Math.min(1.0f, (1.0f - p) * 2.0f) * 255.0f);
        }
        alpha = Math.max(0, Math.min(255, alpha));
        scale = Math.max(0.0f, scale);
        int bgAlpha = (int)((float)alpha / 255.0f * 204.0f);
        int borderAlpha = alpha;
        int textAlpha = alpha;
        int bgColor = (isErrorMessage ? 8330525 : 417606) | bgAlpha << 24;
        int borderColor = (isErrorMessage ? 0xEF4444 : 1096065) | borderAlpha << 24;
        int textColor = 0xF3F4F6 | textAlpha << 24;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleFactor, scaleFactor, 1.0f);
        float centerX = (float)boxX + (float)boxW / 2.0f;
        float centerY = (float)boxY + (float)boxH / 2.0f;
        guiGraphics.pose().translate(centerX, centerY, 0.0f);
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.pose().translate(-centerX, -centerY, 0.0f);
        guiGraphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, bgColor);
        guiGraphics.renderOutline(boxX, boxY, boxW, boxH, borderColor);
        if (!currentMessage.equals(lastProcessedMessage)) {
            lastProcessedMessage = currentMessage;
            cachedDisplayStr = currentMessage;
            cachedTextWidth = font.width(currentMessage);
        }
        int textX = boxX + (boxW - cachedTextWidth) / 2;
        int textY = boxY + (boxH - 9) / 2;
        guiGraphics.drawString(font, cachedDisplayStr, textX, textY, textColor, false);
        guiGraphics.pose().popPose();
    }
}
