package ro.solarstudios.flowcity.maps.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.maps.ui.DsRenderUtils;

public class ModernEditBox
extends EditBox {
    private int accentColor = -429290;
    private int bgColor = -1441656818;
    private int borderNormalColor = -12767712;
    private float focusAnimation = 0.0f;
    private Component placeholder = null;
    private final int xOffset = 6;
    private final int yOffset;
    private final int outerHeight;

    public ModernEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x + 6, y + (height - 9) / 2, width - 12, 9, message);
        this.yOffset = (height - 9) / 2;
        this.outerHeight = height;
        this.placeholder = message;
        this.setBordered(false);
        this.setTextColor(-1);
    }

    public int getOuterX() {
        return this.getX() - 6;
    }

    public int getOuterY() {
        return this.getY() - this.yOffset;
    }

    public int getOuterW() {
        return this.width + 12;
    }

    public int getOuterH() {
        return this.outerHeight;
    }

    public ModernEditBox withAccentColor(int color) {
        this.accentColor = color;
        return this;
    }

    public ModernEditBox withBgColor(int color) {
        this.bgColor = color;
        return this;
    }

    public ModernEditBox withBorderNormalColor(int color) {
        this.borderNormalColor = color;
        return this;
    }

    public ModernEditBox withPlaceholder(Component placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean clickedOuter;
        if (!this.visible || !this.active) {
            return false;
        }
        int ox = this.getOuterX();
        int oy = this.getOuterY();
        int ow = this.getOuterW();
        int oh = this.getOuterH();
        boolean bl = clickedOuter = mouseX >= (double)ox && mouseX <= (double)(ox + ow) && mouseY >= (double)oy && mouseY <= (double)(oy + oh);
        if (clickedOuter) {
            this.setFocused(true);
            double innerMouseX = Math.max((double)this.getX(), Math.min((double)(this.getX() + this.width - 1), mouseX));
            double innerMouseY = Math.max((double)this.getY(), Math.min((double)(this.getY() + this.height - 1), mouseY));
            return super.mouseClicked(innerMouseX, innerMouseY, button);
        }
        this.setFocused(false);
        return false;
    }

    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean focused = this.isFocused();
        float target = focused ? 1.0f : 0.0f;
        this.focusAnimation += (target - this.focusAnimation) * 0.2f;
        this.focusAnimation = Math.max(0.0f, Math.min(1.0f, this.focusAnimation));
        int currentBorderColor = DsRenderUtils.interpolateColor(this.borderNormalColor, this.accentColor, this.focusAnimation);
        DsRenderUtils.drawGlassPanel(graphics, this.getOuterX(), this.getOuterY(), this.getOuterW(), this.getOuterH(), this.bgColor, currentBorderColor);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (this.getValue().isEmpty() && !focused && this.placeholder != null) {
            Font font = Minecraft.getInstance().font;
            DsRenderUtils.drawScaledString(graphics, font, this.placeholder.getString(), this.getX(), this.getY(), -11180425, 0.85f, false);
        }
    }
}

