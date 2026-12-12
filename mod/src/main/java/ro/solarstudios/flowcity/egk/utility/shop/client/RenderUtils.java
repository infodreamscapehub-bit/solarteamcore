package ro.solarstudios.flowcity.egk.utility.shop.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class RenderUtils {
    public static String trimToWidth(Font font, String text, int maxPixelWidth) {
        if (text == null || font.width(text) <= maxPixelWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisW = font.width(ellipsis);
        int avail = maxPixelWidth - ellipsisW;
        if (avail <= 0) {
            return ellipsis;
        }
        return font.plainSubstrByWidth(text, avail) + ellipsis;
    }

    public static void drawGlassPanel(GuiGraphics graphics, int x, int y, int width, int height, int bgColor, int borderColor) {
        graphics.fill(x, y + 2, x + width, y + height - 2, bgColor);
        graphics.fill(x + 2, y, x + width - 2, y + 1, bgColor);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, bgColor);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, bgColor);
        graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, bgColor);
        graphics.fill(x + 2, y, x + width - 2, y + 1, 0x40FFFFFF);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, 0x20FFFFFF);
        graphics.fill(x + 2, y, x + width - 2, y + 1, borderColor);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, borderColor);
        graphics.fill(x, y + 2, x + 1, y + height - 2, borderColor);
        graphics.fill(x + width - 1, y + 2, x + width, y + height - 2, borderColor);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, borderColor);
        graphics.fill(x + width - 2, y + 1, x + width - 1, y + 2, borderColor);
        graphics.fill(x + 1, y + height - 2, x + 2, y + height - 1, borderColor);
        graphics.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, borderColor);
    }

    public static void drawGradientBox(GuiGraphics graphics, int x, int y, int width, int height, int colorTop, int colorBottom) {
        graphics.fillGradient(x, y, x + width, y + height, colorTop, colorBottom);
    }

    public static void drawHorizontalGradient(GuiGraphics graphics, int x, int y, int width, int height, int colorStart, int colorEnd) {
        int steps = Math.min(width, 64);
        float stepW = (float)width / (float)steps;
        for (int i = 0; i < steps; ++i) {
            float t = (float)i / (float)steps;
            int interpolatedColor = RenderUtils.interpolateColor(colorStart, colorEnd, t);
            int x1 = x + (int)((float)i * stepW);
            int x2 = x + (int)((float)(i + 1) * stepW);
            graphics.fill(x1, y, x2, y + height, interpolatedColor);
        }
    }

    public static void drawProgressBar(GuiGraphics graphics, int x, int y, int width, int height, float progress, int trackColor, int barColorStart, int barColorEnd) {
        progress = Math.max(0.0f, Math.min(1.0f, progress));
        graphics.fill(x, y, x + width, y + height, trackColor);
        graphics.renderOutline(x, y, width, height, 0x33FFFFFF);
        int activeWidth = (int)((float)width * progress);
        if (activeWidth > 0) {
            RenderUtils.drawHorizontalGradient(graphics, x, y, activeWidth, height, barColorStart, barColorEnd);
            graphics.fill(x, y, x + activeWidth, y + 1, 0x60FFFFFF);
        }
    }

    public static void drawCenteredString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color) {
        String trimmed = RenderUtils.trimToWidth(font, text, 180);
        graphics.drawString(font, trimmed, centerX - font.width(trimmed) / 2, y, color, true);
    }

    public static void drawBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor) {
        RenderUtils.drawBadge(graphics, font, label, x, y, badgeColor, textColor, -1);
    }

    public static void drawBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor, int maxPixelWidth) {
        if (label == null) {
            return;
        }
        String renderedLabel = maxPixelWidth > 0 ? RenderUtils.trimToWidth(font, label, maxPixelWidth) : label;
        int textWidth = font.width(renderedLabel);
        int paddingH = 4;
        int height = 11;
        int totalWidth = textWidth + paddingH * 2;
        graphics.fill(x, y, x + totalWidth, y + height, badgeColor);
        graphics.renderOutline(x, y, totalWidth, height, 0x40FFFFFF);
        graphics.drawString(font, renderedLabel, x + paddingH, y + 2, textColor, false);
    }

    public static int interpolateColor(int color1, int color2, float factor) {
        factor = Math.max(0.0f, Math.min(1.0f, factor));
        int a1 = color1 >> 24 & 0xFF;
        int r1 = color1 >> 16 & 0xFF;
        int g1 = color1 >> 8 & 0xFF;
        int b1 = color1 & 0xFF;
        int a2 = color2 >> 24 & 0xFF;
        int r2 = color2 >> 16 & 0xFF;
        int g2 = color2 >> 8 & 0xFF;
        int b2 = color2 & 0xFF;
        int a = (int)((float)a1 + (float)(a2 - a1) * factor);
        int r = (int)((float)r1 + (float)(r2 - r1) * factor);
        int g = (int)((float)g1 + (float)(g2 - g1) * factor);
        int b = (int)((float)b1 + (float)(b2 - b1) * factor);
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static int withAlpha(int color, float alpha) {
        int a = (int)(alpha * 255.0f) & 0xFF;
        return a << 24 | color & 0xFFFFFF;
    }

    public static void drawScaledString(GuiGraphics graphics, Font font, String text, int x, int y, int color, float scale, boolean dropShadow) {
        graphics.pose().pushPose();
        graphics.pose().translate((float)x, (float)y, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, text, 0, 0, color, dropShadow);
        graphics.pose().popPose();
    }

    public static void drawRoundBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor) {
        String trimmedLabel = RenderUtils.trimToWidth(font, label, 80);
        int textWidth = font.width(trimmedLabel);
        int paddingH = 4;
        int height = 11;
        int totalWidth = textWidth + paddingH * 2;
        graphics.fill(x + 1, y, x + totalWidth - 1, y + height, badgeColor);
        graphics.fill(x, y + 1, x + 1, y + height - 1, badgeColor);
        graphics.fill(x + totalWidth - 1, y + 1, x + totalWidth, y + height - 1, badgeColor);
        graphics.drawString(font, trimmedLabel, x + paddingH, y + 2, textColor, false);
    }

    public static void drawCenteredScaledString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color, float scale) {
        graphics.pose().pushPose();
        int width = font.width(text);
        float scaledWidth = (float)width * scale;
        graphics.pose().translate((float)centerX - scaledWidth / 2.0f, (float)y, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }
}
