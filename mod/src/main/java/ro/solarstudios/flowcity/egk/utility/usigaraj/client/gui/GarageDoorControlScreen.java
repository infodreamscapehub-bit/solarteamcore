package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.ClientPacketHandlers;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorTransferScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.ModernButton;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestRemoteMenuPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestShareGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundSetPinPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundToggleDoorPacket;

public class GarageDoorControlScreen
extends Screen {
    private final String doorId;
    private final boolean isOpen;
    private final boolean isOwner;
    private final String currentPin;
    private final boolean fromRemote;
    private boolean requestedRemote = false;
    private long openTime;
    private EditBox pinField;
    private ModernButton btnToggle;
    private ModernButton btnSavePin;
    private ModernButton btnShare;
    private ModernButton btnTransfer;
    private ModernButton btnBack;

    public GarageDoorControlScreen(String doorId, boolean isOpen, boolean isOwner, String currentPin) {
        this(doorId, isOpen, isOwner, currentPin, false);
    }

    public GarageDoorControlScreen(String doorId, boolean isOpen, boolean isOwner, String currentPin, boolean fromRemote) {
        super((Component)Component.literal((String)"Telecomanda eRemote"));
        this.doorId = doorId;
        this.isOpen = isOpen;
        this.isOwner = isOwner;
        this.currentPin = currentPin;
        this.fromRemote = fromRemote;
        this.openTime = System.currentTimeMillis();
    }

    protected void init() {
        this.openTime = System.currentTimeMillis();
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int cardY = this.height - cardH - 12;
        String toggleText = this.isOpen ? "Inchide Poarta" : "Deschide Poarta";
        int toggleColorNormal = this.isOpen ? -1441002220 : -1441982700;
        int toggleColorHover = this.isOpen ? -54689 : -16711779;
        this.btnToggle = new ModernButton(cardX + 6, cardY + 32, 103, 12, (Component)Component.literal((String)toggleText), button -> EgkNet.sendToServer(new ServerboundToggleDoorPacket(this.doorId, this.fromRemote)), toggleColorNormal, toggleColorHover).withTextScale(0.65f);
        this.addRenderableWidget((GuiEventListener)this.btnToggle);
        if (this.isOwner) {
            String existingText = this.pinField != null ? this.pinField.getValue() : this.currentPin;
            this.pinField = new EditBox(this.font, cardX + 8, cardY + 54, 54, 12, (Component)Component.literal((String)"PIN"));
            this.pinField.setMaxLength(4);
            this.pinField.setValue(existingText != null ? existingText : "");
            this.pinField.setBordered(false);
            this.pinField.setTextColor(-16711779);
            this.addWidget((GuiEventListener)this.pinField);
            this.btnSavePin = new ModernButton(cardX + 68, cardY + 54, 41, 12, (Component)Component.literal((String)"Set PIN"), button -> {
                String enteredPin = this.pinField.getValue();
                EgkNet.sendToServer(new ServerboundSetPinPacket(this.doorId, enteredPin));
            }).withAccentColor(-16715521).withTextScale(0.65f);
            this.addRenderableWidget((GuiEventListener)this.btnSavePin);
            this.btnShare = new ModernButton(cardX + 6, cardY + 76, 103, 12, (Component)Component.literal((String)"Partajare Chei"), button -> {
                this.requestedRemote = true;
                EgkNet.sendToServer(new ServerboundRequestShareGuiPacket(this.doorId, this.fromRemote));
                this.onClose();
            }).withAccentColor(-16715521).withTextScale(0.65f);
            this.addRenderableWidget((GuiEventListener)this.btnShare);
            this.btnTransfer = new ModernButton(cardX + 6, cardY + 98, 103, 12, (Component)Component.literal((String)"Transfer Prop."), button -> {
                this.requestedRemote = true;
                ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorTransferScreen(this.doorId, this.fromRemote));
            }).withAccentColor(-54689).withTextScale(0.65f);
            this.addRenderableWidget((GuiEventListener)this.btnTransfer);
        }
        this.btnBack = new ModernButton(cardX + 32, cardY + 128, 50, 9, (Component)Component.literal((String)"< Inapoi"), button -> {
            EgkNet.sendToServer(new ServerboundRequestRemoteMenuPacket());
            this.requestedRemote = true;
            this.onClose();
        }).withAccentColor(-16715521);
        this.addRenderableWidget((GuiEventListener)this.btnBack);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cardY;
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int currentCardY = cardY = this.height - cardH - 12;
        if (this.btnToggle != null) {
            this.btnToggle.setX(cardX + 6);
            this.btnToggle.setY(currentCardY + 32);
        }
        if (this.isOwner) {
            if (this.btnSavePin != null) {
                this.btnSavePin.setX(cardX + 68);
                this.btnSavePin.setY(currentCardY + 54);
            }
            if (this.btnShare != null) {
                this.btnShare.setX(cardX + 6);
                this.btnShare.setY(currentCardY + 76);
            }
            if (this.btnTransfer != null) {
                this.btnTransfer.setX(cardX + 6);
                this.btnTransfer.setY(currentCardY + 98);
            }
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
        RenderUtils.drawScaledString(g, this.font, "CONTROL GARAJ", cardX + 6, currentCardY + 16, -7035976, 0.65f, false);
        RenderUtils.drawScaledString(g, this.font, this.isOwner ? "(Proprietar)" : "(Autorizat)", cardX + 6, currentCardY + 22, -10193781, 0.6f, false);
        String badgeText = this.isOpen ? "ON" : "OFF";
        int badgeBg = this.isOpen ? 855703453 : 872360543;
        int badgeColor = this.isOpen ? -16711779 : -54689;
        RenderUtils.drawRoundBadge(g, this.font, badgeText, cardX + cardW - 27, currentCardY + 16, badgeBg, badgeColor);
        if (this.isOwner) {
            RenderUtils.drawScaledString(g, this.font, "Cod PIN (gol = liber)", cardX + 6, currentCardY + 48, -7820613, 0.6f, false);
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
        if (this.isOwner && this.pinField != null) {
            int glassX = cardX + 6;
            int glassY = currentCardY + 54;
            int glassW = 58;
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
        if (!handled && button == 0 && this.isOwner && this.pinField != null) {
            int cardY;
            int cardW = 115;
            int cardH = 150;
            int cardX = this.width - cardW - 42;
            int currentCardY = cardY = this.height - cardH - 12;
            if (mouseX >= (double)(cardX + 6) && mouseX <= (double)(cardX + 64) && mouseY >= (double)(currentCardY + 54) && mouseY <= (double)(currentCardY + 66)) {
                this.setFocused((GuiEventListener)this.pinField);
                this.pinField.setFocused(true);
                return true;
            }
        }
        return handled;
    }

    public void onClose() {
        if (this.fromRemote && !this.requestedRemote) {
            EgkNet.sendToServer(new ServerboundRequestRemoteMenuPacket());
        }
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
    }
}
