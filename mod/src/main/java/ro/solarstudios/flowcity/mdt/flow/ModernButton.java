package ro.solarstudios.flowcity.mdt.flow;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.mdt.flow.CyberRenderHelper;

public class ModernButton
extends Button {
    private int normalBg;
    private int hoverBg;
    private int borderCol;
    private boolean selected = false;
    private ResourceLocation icon = null;
    private float fontScale = 1.0f;
    private float hoverAnimation = 0.0f;
    private long lastRenderTime = 0L;

    public ModernButton(int x, int y, int width, int height, Component message, Button.OnPress onPress) {
        this(x, y, width, height, message, onPress, 0x5FFFFFF, 0xDFFFFFF, 0x1AFFFFFF);
    }

    public ModernButton(int x, int y, int width, int height, Component message, Button.OnPress onPress, int normalBg, int hoverBg, int borderCol) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.borderCol = borderCol;
    }

    public ModernButton setIcon(ResourceLocation icon) {
        this.icon = icon;
        return this;
    }

    public ResourceLocation getIcon() {
        return this.icon;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return this.selected;
    }

    public ModernButton setFontScale(float scale) {
        this.fontScale = scale;
        return this;
    }

    public void setColors(int normalBg, int hoverBg, int borderCol) {
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.borderCol = borderCol;
    }

    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        int textCol;
        int border;
        int targetHoverBg;
        int baseBg;
        float target;
        if (!this.visible) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        boolean hovered = this.isHoveredOrFocused();
        long now = Util.getMillis();
        if (this.lastRenderTime == 0L) {
            this.lastRenderTime = now;
        }
        float delta = (float)(now - this.lastRenderTime) / 1000.0f;
        this.lastRenderTime = now;
        float f = target = hovered || this.selected ? 1.0f : 0.0f;
        if (delta > 0.0f) {
            this.hoverAnimation += (target - this.hoverAnimation) * Math.min(1.0f, 6.0f * delta);
        }
        this.hoverAnimation = Math.max(0.0f, Math.min(1.0f, this.hoverAnimation));
        int x = this.getX();
        int y = this.getY();
        int w = this.width;
        int h = this.height;
        if (this.selected) {
            baseBg = 1060864758;
            targetHoverBg = 1597735670;
            border = -12877066;
            textCol = -7092739;
        } else if (this.normalBg == 0x5FFFFFF && this.borderCol == 0x1AFFFFFF) {
            baseBg = 202315562;
            targetHoverBg = 859538166;
            border = 573784405;
            textCol = -7035976;
        } else {
            baseBg = this.normalBg;
            targetHoverBg = this.hoverBg;
            border = this.borderCol;
            textCol = -1906448;
        }
        if (!this.active) {
            baseBg = 0xAFFFFFF;
            border = 0xDFFFFFF;
            textCol = -12102295;
        }
        int currentBg = CyberRenderHelper.interpolateColor(baseBg, targetHoverBg, this.hoverAnimation);
        int currentBorder = hovered || this.selected ? CyberRenderHelper.interpolateColor(border, -12877066, this.hoverAnimation) : border;
        CyberRenderHelper.drawGlassPanel(g, x, y, w, h, currentBg, currentBorder);
        if (this.hoverAnimation > 0.01f && this.active) {
            int glowH = Math.max(1, (int)(2.0f * this.hoverAnimation));
            int glowColor = CyberRenderHelper.withAlpha(-12877066, this.hoverAnimation * 0.85f);
            g.fill(x + 2, y + h - glowH - 1, x + w - 2, y + h - 1, glowColor);
        }
        String labelStr = this.getMessage().getString();
        if (this.icon != null) {
            RenderSystem.enableBlend();
            g.blit(this.icon, x + 6, y + (h - 12) / 2, 0.0f, 0.0f, 12, 12, 12, 12);
            RenderSystem.disableBlend();
            String trimmedText = CyberRenderHelper.trimToWidth(font, labelStr, (int)((float)(w - 24) / this.fontScale));
            if (this.fontScale != 1.0f) {
                g.pose().pushPose();
                g.pose().translate((float)(x + 22), (float)y + ((float)h - 8.0f * this.fontScale) / 2.0f, 0.0f);
                g.pose().scale(this.fontScale, this.fontScale, 1.0f);
                g.drawString(font, trimmedText, 0, 0, textCol, false);
                g.pose().popPose();
            } else {
                g.drawString(font, trimmedText, x + 22, y + (h - 8) / 2, textCol, false);
            }
        } else if (labelStr.equals("X")) {
            g.pose().pushPose();
            g.pose().translate((float)x + (float)w / 2.0f, (float)y + (float)h / 2.0f, 0.0f);
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(45.0f));
            g.fill(-1, -3, 1, 3, textCol);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(-45.0f));
            g.fill(-1, -3, 1, 3, textCol);
            g.pose().popPose();
            g.pose().popPose();
        } else {
            String trimmedText = CyberRenderHelper.trimToWidth(font, labelStr, (int)((float)(w - 6) / this.fontScale));
            if (this.fontScale != 1.0f) {
                CyberRenderHelper.drawCenteredScaledString(g, font, trimmedText, x + w / 2, (int)((float)y + ((float)h - 8.0f * this.fontScale) / 2.0f), textCol, this.fontScale);
            } else {
                g.drawCenteredString(font, trimmedText, x + w / 2, y + (h - 8) / 2, textCol);
            }
        }
    }
}
