package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.ModernButton;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundShareKeyPacket;

public class GarageDoorShareScreen
extends Screen {
    private final String doorId;
    private final List<String> sharedPlayers;
    private final boolean fromRemote;
    private EditBox nameField;
    private ModernButton btnAdd;
    private ModernButton btnBack;
    private long openTime;

    public GarageDoorShareScreen(String doorId, List<String> sharedPlayers, boolean fromRemote) {
        super((Component)Component.literal((String)"Telecomanda eRemote"));
        this.doorId = doorId;
        this.sharedPlayers = sharedPlayers;
        this.fromRemote = fromRemote;
        this.openTime = System.currentTimeMillis();
    }

    protected void init() {
        this.openTime = System.currentTimeMillis();
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int cardY = this.height - cardH - 12;
        String existingText = this.nameField != null ? this.nameField.getValue() : "";
        this.nameField = new EditBox(this.font, cardX + 10, cardY + 36, 62, 12, (Component)Component.literal((String)"Nume"));
        this.nameField.setMaxLength(32);
        this.nameField.setValue(existingText);
        this.nameField.setBordered(false);
        this.nameField.setTextColor(-16711779);
        this.addWidget((GuiEventListener)this.nameField);
        this.btnAdd = new ModernButton(cardX + 76, cardY + 34, 33, 12, (Component)Component.literal((String)"Ofera"), button -> {
            String name = this.nameField.getValue().trim();
            if (!name.isEmpty()) {
                EgkNet.sendToServer(new ServerboundShareKeyPacket(this.doorId, name, true, this.fromRemote));
            }
        }).withAccentColor(-16711779).withTextScale(0.65f);
        this.addRenderableWidget((GuiEventListener)this.btnAdd);
        this.btnBack = new ModernButton(cardX + 32, cardY + 128, 50, 9, (Component)Component.literal((String)"< Inapoi"), button -> {
            EgkNet.sendToServer(new ServerboundRequestControlGuiPacket(this.doorId, this.fromRemote));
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
        if (this.nameField != null) {
            this.nameField.setX(cardX + 10);
            this.nameField.setY(currentCardY + 36);
        }
        if (this.btnAdd != null) {
            this.btnAdd.setX(cardX + 76);
            this.btnAdd.setY(currentCardY + 34);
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
        RenderUtils.drawScaledString(g, this.font, "PARTAJARE", cardX + 6, currentCardY + 16, -7035976, 0.65f, false);
        RenderUtils.drawScaledString(g, this.font, "Ofera cheie", cardX + 6, currentCardY + 28, -7820613, 0.6f, false);
        RenderUtils.drawScaledString(g, this.font, "Autorizati (" + this.sharedPlayers.size() + "):", cardX + 6, currentCardY + 54, -7820613, 0.6f, false);
        int listY = currentCardY + 62;
        if (this.sharedPlayers.isEmpty()) {
            RenderUtils.drawScaledString(g, this.font, "Nimeni inca.", cardX + 6, listY + 6, -11180425, 0.6f, false);
        } else {
            int maxDisplay = Math.min(this.sharedPlayers.size(), 4);
            for (int i = 0; i < maxDisplay; ++i) {
                String name = this.sharedPlayers.get(i);
                int itemY = listY + i * 14;
                RenderUtils.drawScaledString(g, this.font, "> " + name, cardX + 6, itemY + 4, -1, 0.6f, false);
                int removeBtnX = cardX + 95;
                int removeBtnY = itemY + 2;
                boolean isHovered = mouseX >= removeBtnX && mouseX <= removeBtnX + 10 && mouseY >= removeBtnY && mouseY <= removeBtnY + 10;
                int btnColor = isHovered ? -1426118049 : 1442785887;
                int txtColor = isHovered ? -1 : -54689;
                g.fill(removeBtnX, removeBtnY, removeBtnX + 10, removeBtnY + 10, btnColor);
                RenderUtils.drawScaledString(g, this.font, "X", removeBtnX + 3, removeBtnY + 3, txtColor, 0.5f, false);
            }
            if (this.sharedPlayers.size() > 4) {
                RenderUtils.drawScaledString(g, this.font, "+ inca " + (this.sharedPlayers.size() - 4), cardX + 6, listY + 56 + 2, -11180425, 0.55f, false);
            }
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
        if (this.nameField != null) {
            RenderUtils.drawGlassPanel(g, cardX + 6, currentCardY + 34, 68, 12, -2012276950, 0x5500F0FF);
            this.nameField.render(g, mouseX, mouseY, partialTick);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cardY;
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int currentCardY = cardY = this.height - cardH - 12;
        int listY = currentCardY + 62;
        if (button == 0 && !this.sharedPlayers.isEmpty()) {
            int maxDisplay = Math.min(this.sharedPlayers.size(), 4);
            for (int i = 0; i < maxDisplay; ++i) {
                int itemY = listY + i * 14;
                int removeBtnX = cardX + 95;
                int removeBtnY = itemY + 2;
                if (!(mouseX >= (double)removeBtnX) || !(mouseX <= (double)(removeBtnX + 10)) || !(mouseY >= (double)removeBtnY) || !(mouseY <= (double)(removeBtnY + 10))) continue;
                String targetName = this.sharedPlayers.get(i);
                EgkNet.sendToServer(new ServerboundShareKeyPacket(this.doorId, targetName, false, this.fromRemote));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
