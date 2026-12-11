package ro.solarstudios.flowcity.maps.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class DsRenderUtils {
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
        String substr = font.plainSubstrByWidth(text, avail);
        return substr + ellipsis;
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
            int interpolatedColor = DsRenderUtils.interpolateColor(colorStart, colorEnd, t);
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
            DsRenderUtils.drawHorizontalGradient(graphics, x, y, activeWidth, height, barColorStart, barColorEnd);
            graphics.fill(x, y, x + activeWidth, y + 1, 0x60FFFFFF);
        }
    }

    public static void drawCenteredString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color) {
        DsRenderUtils.drawCenteredString(graphics, font, text, centerX, y, color, 360);
    }

    public static void drawCenteredString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color, int maxPixelWidth) {
        String trimmed = DsRenderUtils.trimToWidth(font, text, maxPixelWidth);
        graphics.drawString(font, trimmed, centerX - font.width(trimmed) / 2, y, color, true);
    }

    public static void drawScaledString(GuiGraphics graphics, Font font, String text, int x, int y, int color, float scale, boolean shadow) {
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0f);
        float inv = 1.0f / scale;
        int tx = Math.round((float)x * inv);
        int ty = Math.round((float)y * inv);
        graphics.drawString(font, text, tx, ty, color, shadow);
        graphics.pose().popPose();
    }

    public static void drawCenteredScaledString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color, float scale) {
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0f);
        float inv = 1.0f / scale;
        int textW = font.width(text);
        int tx = Math.round((float)centerX * inv) - textW / 2;
        int ty = Math.round((float)y * inv);
        graphics.drawString(font, text, tx, ty, color, true);
        graphics.pose().popPose();
    }

    public static void drawBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor) {
        DsRenderUtils.drawBadge(graphics, font, label, x, y, badgeColor, textColor, 320);
    }

    public static void drawBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor, int maxPixelWidth) {
        String trimmedLabel = DsRenderUtils.trimToWidth(font, label, maxPixelWidth);
        int textWidth = font.width(trimmedLabel);
        int paddingH = 4;
        int height = 11;
        int totalWidth = textWidth + paddingH * 2;
        graphics.fill(x, y, x + totalWidth, y + height, badgeColor);
        graphics.renderOutline(x, y, totalWidth, height, 0x40FFFFFF);
        graphics.drawString(font, trimmedLabel, x + paddingH, y + 2, textColor, false);
    }

    public static void drawRoundBadge(GuiGraphics g, Font font, String label, int x, int y, int badgeBg, int textColor) {
        int w = 18;
        int h = 9;
        g.fill(x + 1, y, x + w - 1, y + h, badgeBg);
        g.fill(x, y + 1, x + w, y + h - 1, badgeBg);
        g.fill(x + 1, y, x + w - 1, y + 1, textColor);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, textColor);
        g.fill(x, y + 1, x + 1, y + h - 1, textColor);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, textColor);
        DsRenderUtils.drawCenteredScaledString(g, font, label, x + w / 2, y + 2, textColor, 0.6f);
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
}

