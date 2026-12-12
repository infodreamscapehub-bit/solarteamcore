package ro.solarstudios.flowcity.egk.utility.shop.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class ModernButton
extends AbstractButton {
    private final OnPressHandler onPressHandler;
    private int accentColor = -12877066;
    private float hoverAnimation = 0.0f;

    public ModernButton(int x, int y, int width, int height, Component message, OnPressHandler onPressHandler) {
        super(x, y, width, height, message);
        this.onPressHandler = onPressHandler;
    }

    public ModernButton withAccentColor(int color) {
        this.accentColor = color;
        return this;
    }

    public void onPress() {
        if (this.onPressHandler != null) {
            this.onPressHandler.onPress(this);
        }
    }

    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = this.active && this.isHoveredOrFocused();
        float target = hovered ? 1.0f : 0.0f;
        this.hoverAnimation += (target - this.hoverAnimation) * 0.2f * (partialTick * 2.0f);
        this.hoverAnimation = Math.max(0.0f, Math.min(1.0f, this.hoverAnimation));
        int x = this.getX();
        int y = this.getY();
        int w = this.width;
        int h = this.height;
        int baseBg = this.active ? -1440866770 : 0x4414141E;
        int hoverBg = RenderUtils.withAlpha(this.accentColor, 0.4f);
        int currentBg = this.active ? RenderUtils.interpolateColor(baseBg, hoverBg, this.hoverAnimation) : baseBg;
        int baseBorder = this.active ? 0x33FFFFFF : 0x15FFFFFF;
        int hoverBorder = this.accentColor;
        int currentBorder = this.active ? RenderUtils.interpolateColor(baseBorder, hoverBorder, this.hoverAnimation) : baseBorder;
        RenderUtils.drawGlassPanel(graphics, x, y, w, h, currentBg, currentBorder);
        if (this.active && this.hoverAnimation > 0.01f) {
            int glowH = Math.max(1, (int)(2.0f * this.hoverAnimation));
            int glowColor = RenderUtils.withAlpha(this.accentColor, this.hoverAnimation * 0.8f);
            graphics.fill(x + 2, y + h - glowH - 1, x + w - 2, y + h - 1, glowColor);
        }
        Font font = Minecraft.getInstance().font;
        int textColor = !this.active ? -10066330 : (hovered ? -1 : -2236963);
        String text = this.getMessage().getString();
        int maxTextW = w - 4;
        int textW = font.width(text);
        if (textW > maxTextW && maxTextW > 0) {
            graphics.pose().pushPose();
            float textScale = (float)maxTextW / (float)textW;
            graphics.pose().scale(textScale, textScale, 1.0f);
            float inv = 1.0f / textScale;
            int tx = Math.round(((float)x + (float)w / 2.0f) * inv);
            int ty = Math.round(((float)y + ((float)h - 8.0f * textScale) / 2.0f) * inv);
            graphics.drawString(font, text, tx - textW / 2, ty, textColor, true);
            graphics.pose().popPose();
        } else {
            RenderUtils.drawCenteredString(graphics, font, text, x + w / 2, y + (h - 8) / 2, textColor);
        }
    }

    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        this.defaultButtonNarrationText(narrationElementOutput);
    }

    public static interface OnPressHandler {
        public void onPress(ModernButton var1);
    }
}
