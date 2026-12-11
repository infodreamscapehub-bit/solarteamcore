package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.ModernButton;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundVerifyPinPacket;

public class GarageDoorPinScreen
extends Screen {
    private final String doorId;
    private EditBox pinField;
    private ModernButton btnSubmit;
    private ModernButton btnBack;
    private String errorMessage = null;
    private long openTime;

    public GarageDoorPinScreen(String doorId) {
        super((Component)Component.literal((String)"Telecomanda eRemote"));
        this.doorId = doorId;
        this.openTime = System.currentTimeMillis();
    }

    protected void init() {
        this.openTime = System.currentTimeMillis();
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int cardY = this.height - cardH - 12;
        String existingText = this.pinField != null ? this.pinField.getValue() : "";
        this.pinField = new EditBox(this.font, cardX + 17, cardY + 50, 81, 12, (Component)Component.literal((String)"PIN"));
        this.pinField.setMaxLength(4);
        this.pinField.setValue(existingText);
        this.pinField.setBordered(false);
        this.pinField.setTextColor(-16711779);
        this.addWidget((GuiEventListener)this.pinField);
        this.setInitialFocus((GuiEventListener)this.pinField);
        this.btnSubmit = new ModernButton(cardX + 15, cardY + 70, 85, 12, (Component)Component.literal((String)"Verifica PIN"), button -> this.submitPin()).withAccentColor(-16711779).withTextScale(0.65f);
        this.addRenderableWidget((GuiEventListener)this.btnSubmit);
        this.btnBack = new ModernButton(cardX + 32, cardY + 128, 50, 9, (Component)Component.literal((String)"< Inapoi"), button -> this.onClose()).withAccentColor(-16715521);
        this.addRenderableWidget((GuiEventListener)this.btnBack);
    }

    private void submitPin() {
        String enteredPin = this.pinField.getValue();
        if (enteredPin.isEmpty()) {
            this.errorMessage = "Introdu PIN!";
            return;
        }
        EgkNet.sendToServer(new ServerboundVerifyPinPacket(this.doorId, enteredPin));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            this.submitPin();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cardY;
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int currentCardY = cardY = this.height - cardH - 12;
        if (this.btnSubmit != null) {
            this.btnSubmit.setX(cardX + 15);
            this.btnSubmit.setY(currentCardY + 70);
        }
        if (this.btnBack != null) {
            this.btnBack.setX(cardX + 32);
            this.btnBack.setY(currentCardY + 128);
        }
        g.fill(0, 0, this.width, this.height, 0x20000000);
        RenderUtils.drawGlassPanel(g, cardX, currentCardY, cardW, cardH, -301331180, -14735043);
        g.fill(cardX + 25, currentCardY + 2, cardX + cardW - 25, currentCardY + 4, -15459285);
        g.fill(cardX + 2, currentCardY + 13, cardX + cardW - 2, currentCardY + 14, -16715521);
        g.fill(cardX + 6, currentCardY + 5, cardX + 9, currentCardY + 8, -16711779);
        RenderUtils.drawScaledString(g, this.font, "eRemote", cardX + 12, currentCardY + 3, -16715521, 0.75f, false);
        RenderUtils.drawScaledString(g, this.font, "ACCES SECURIZAT", cardX + 6, currentCardY + 16, -7035976, 0.65f, false);
        RenderUtils.drawScaledString(g, this.font, "Introdu codul PIN:", cardX + 15, currentCardY + 38, -7820613, 0.6f, false);
        if (this.errorMessage != null) {
            RenderUtils.drawCenteredScaledString(g, this.font, this.errorMessage, cardX + cardW / 2, currentCardY + 95, -54689, 0.65f);
        }
        int lineY = currentCardY + 124;
        g.fill(cardX + 12, lineY, cardX + cardW - 12, lineY + 1, 0x4000F0FF);
        g.fill(cardX + 32, lineY, cardX + cardW - 32, lineY + 1, -16715521);
        int spkY = currentCardY + 143;
        int spkCenterX = cardX + cardW / 2;
        g.fill(spkCenterX - 6, spkY, spkCenterX - 4, spkY + 1, -14735043);
        g.fill(spkCenterX - 1, spkY, spkCenterX + 1, spkY + 1, -14735043);
        g.fill(spkCenterX + 4, spkY, spkCenterX + 6, spkY + 1, -14735043);
        super.render(g, mouseX, mouseY, partialTick);
        if (this.pinField != null) {
            int glassX = cardX + 15;
            int glassY = currentCardY + 48;
            int glassW = 85;
            int glassH = 12;
            boolean isFocused = this.pinField.isFocused();
            int borderColor = isFocused ? -16711779 : 0x5500F0FF;
            RenderUtils.drawGlassPanel(g, glassX, glassY, glassW, glassH, -2012276950, borderColor);
            String text = this.pinField.getValue();
            boolean showHint = text.isEmpty() && !isFocused;
            String displayText = showHint ? "PIN" : text;
            float scale = 0.65f;
            int textW = this.font.width(displayText);
            int visualTextW = (int)((float)textW * scale);
            int centerX = glassX + glassW / 2;
            int textX = centerX - visualTextW / 2;
            int textY = glassY + 4;
            int textColor = showHint ? -11180425 : -16711779;
            RenderUtils.drawScaledString(g, this.font, displayText, textX, textY, textColor, scale, false);
            if (isFocused && System.currentTimeMillis() % 1000L < 500L) {
                int cursorX = showHint ? centerX : textX + visualTextW + 1;
                g.fill(cursorX, textY, cursorX + (int)(4.0f * scale), textY + (int)(8.0f * scale), -16711779);
            }
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (!handled && button == 0 && this.pinField != null) {
            int cardY;
            int cardW = 115;
            int cardH = 150;
            int cardX = this.width - cardW - 42;
            int currentCardY = cardY = this.height - cardH - 12;
            if (mouseX >= (double)(cardX + 15) && mouseX <= (double)(cardX + 100) && mouseY >= (double)(currentCardY + 48) && mouseY <= (double)(currentCardY + 60)) {
                this.setFocused((GuiEventListener)this.pinField);
                this.pinField.setFocused(true);
                return true;
            }
        }
        return handled;
    }

    public boolean isPauseScreen() {
        return false;
    }
}
