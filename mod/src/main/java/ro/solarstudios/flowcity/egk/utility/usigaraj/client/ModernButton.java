package ro.solarstudios.flowcity.egk.utility.usigaraj.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class ModernButton
extends Button {
    private final int colorNormal;
    private final int colorHover;

    public ModernButton(int x, int y, int width, int height, Component message, Button.OnPress onPress) {
        this(x, y, width, height, message, onPress, 0x33000000, 0x66000000);
    }

    public ModernButton(int x, int y, int width, int height, Component message, Button.OnPress onPress, int colorNormal, int colorHover) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.colorNormal = colorNormal;
        this.colorHover = colorHover;
    }

    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int color = this.isHoveredOrFocused() ? this.colorHover : this.colorNormal;
        g.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, color);
        int borderColor = this.isHoveredOrFocused() ? -16711800 : 0x44FFFFFF;
        g.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + 1, borderColor);
        g.fill(this.getX(), this.getY() + this.height - 1, this.getX() + this.width, this.getY() + this.height, borderColor);
        g.fill(this.getX(), this.getY(), this.getX() + 1, this.getY() + this.height, borderColor);
        g.fill(this.getX() + this.width - 1, this.getY(), this.getX() + this.width, this.getY() + this.height, borderColor);
        Font font = Minecraft.getInstance().font;
        int textColor = this.isHoveredOrFocused() ? -1 : -2236963;
        g.drawCenteredString(font, this.getMessage(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, textColor);
    }
}
