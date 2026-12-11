package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;

public class ModernButton
extends AbstractButton {
    private final OnPressHandler onPressHandler;
    private int accentColor = -12877066;
    private float hoverAnimation = 0.0f;
    private Integer customNormalBg = null;
    private Integer customHoverBg = null;
    private Float customTextScale = null;

    public ModernButton(int x, int y, int width, int height, Component message, OnPressHandler onPressHandler) {
        super(x, y, width, height, message);
        this.onPressHandler = onPressHandler;
    }

    public ModernButton(int x, int y, int width, int height, Component message, OnPressHandler onPressHandler, int normalColor, int hoverColor) {
        super(x, y, width, height, message);
        this.onPressHandler = onPressHandler;
        this.customNormalBg = normalColor;
        this.customHoverBg = hoverColor;
    }

    public ModernButton withAccentColor(int color) {
        this.accentColor = color;
        return this;
    }

    public ModernButton withTextScale(float scale) {
        this.customTextScale = Float.valueOf(scale);
        return this;
    }

    public void onPress() {
        if (this.onPressHandler != null) {
            this.onPressHandler.onPress(this);
        }
    }

    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float scaleW;
        boolean hovered = this.isHoveredOrFocused();
        float target = hovered ? 1.0f : 0.0f;
        this.hoverAnimation += (target - this.hoverAnimation) * 0.2f * (partialTick * 2.0f);
        this.hoverAnimation = Math.max(0.0f, Math.min(1.0f, this.hoverAnimation));
        int x = this.getX();
        int y = this.getY();
        int w = this.width;
        int h = this.height;
        int baseBg = this.customNormalBg != null ? this.customNormalBg : -1440866770;
        int hoverBg = this.customHoverBg != null ? this.customHoverBg : ShopRenderUtils.withAlpha(this.accentColor, 0.4f);
        int currentBg = ShopRenderUtils.interpolateColor(baseBg, hoverBg, this.hoverAnimation);
        int baseBorder = 0x33FFFFFF;
        int hoverBorder = this.accentColor;
        int currentBorder = ShopRenderUtils.interpolateColor(baseBorder, hoverBorder, this.hoverAnimation);
        ShopRenderUtils.drawGlassPanel(graphics, x, y, w, h, currentBg, currentBorder);
        if (h > 14 && this.hoverAnimation > 0.01f) {
            int glowH = Math.max(1, (int)(2.0f * this.hoverAnimation));
            int glowColor = ShopRenderUtils.withAlpha(this.accentColor, this.hoverAnimation * 0.8f);
            graphics.fill(x + 2, y + h - glowH - 1, x + w - 2, y + h - 1, glowColor);
        }
        Font font = Minecraft.getInstance().font;
        int textColor = hovered ? -1 : -2236963;
        String text = this.getMessage().getString();
        int maxTextW = w - 4;
        int textW = font.width(text);
        float f = scaleW = maxTextW > 0 && textW > maxTextW ? (float)maxTextW / (float)textW : 1.0f;
        float scaleH = h <= 10 ? 0.5f : (h <= 14 ? Math.max(0.55f, (float)(h - 3) / 8.0f) : 1.0f);
        float finalScale = Math.min(scaleW, scaleH);
        if (this.customTextScale != null) {
            finalScale = this.customTextScale.floatValue();
        }
        if (finalScale < 0.99f) {
            graphics.pose().pushPose();
            graphics.pose().scale(finalScale, finalScale, 1.0f);
            float inv = 1.0f / finalScale;
            int tx = Math.round(((float)x + (float)w / 2.0f) * inv);
            int ty = Math.round(((float)y + ((float)h - 8.0f * finalScale) / 2.0f) * inv);
            graphics.drawString(font, text, tx - textW / 2, ty, textColor, true);
            graphics.pose().popPose();
        } else {
            ShopRenderUtils.drawCenteredString(graphics, font, text, x + w / 2, y + (h - 8) / 2, textColor);
        }
    }

    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        this.defaultButtonNarrationText(narrationElementOutput);
    }

    public static interface OnPressHandler {
        public void onPress(ModernButton var1);
    }
}
