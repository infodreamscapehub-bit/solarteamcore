package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.ModernButton;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundTransferDoorPacket;

public class GarageDoorTransferScreen
extends Screen {
    private final String doorId;
    private final boolean fromRemote;
    private EditBox nameField;
    private ModernButton btnTransfer;
    private ModernButton btnBack;
    private String selectedPlayer = null;
    private List<String> cachedFilteredPlayers = new ArrayList<String>();
    private String lastSearchQuery = null;
    private long openTime;

    public GarageDoorTransferScreen(String doorId) {
        this(doorId, false);
    }

    public GarageDoorTransferScreen(String doorId, boolean fromRemote) {
        super((Component)Component.literal((String)"Telecomanda eRemote"));
        this.doorId = doorId;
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
        this.nameField = new EditBox(this.font, cardX + 10, cardY + 36, 95, 12, (Component)Component.literal((String)"Cauta..."));
        this.nameField.setMaxLength(32);
        this.nameField.setValue(existingText);
        this.nameField.setBordered(false);
        this.nameField.setTextColor(-16711779);
        this.nameField.setResponder(text -> this.updateFilteredPlayers((String)text));
        this.addWidget((GuiEventListener)this.nameField);
        this.updateFilteredPlayers(this.nameField.getValue());
        this.btnTransfer = new ModernButton(cardX + 6, cardY + 108, 103, 12, (Component)Component.literal((String)"Confirma Transfer"), button -> {
            String target;
            String string = target = this.selectedPlayer != null ? this.selectedPlayer : this.nameField.getValue().trim();
            if (!target.isEmpty()) {
                EgkNet.sendToServer(new ServerboundTransferDoorPacket(this.doorId, target));
                this.onClose();
            }
        }).withAccentColor(-54689).withTextScale(0.65f);
        this.addRenderableWidget((GuiEventListener)this.btnTransfer);
        this.btnBack = new ModernButton(cardX + 32, cardY + 128, 50, 9, (Component)Component.literal((String)"< Inapoi"), button -> {
            EgkNet.sendToServer(new ServerboundRequestControlGuiPacket(this.doorId, this.fromRemote));
            this.onClose();
        }).withAccentColor(-16715521);
        this.addRenderableWidget((GuiEventListener)this.btnBack);
    }

    private void updateFilteredPlayers(String filter) {
        if (filter.equals(this.lastSearchQuery) && !this.cachedFilteredPlayers.isEmpty()) {
            return;
        }
        this.lastSearchQuery = filter;
        this.cachedFilteredPlayers = this.getFilteredPlayersRaw(filter);
    }

    private List<String> getFilteredPlayersRaw(String filter) {
        ArrayList<String> list = new ArrayList<String>();
        if (Minecraft.getInstance().getConnection() == null) {
            return list;
        }
        String query = filter.trim().toLowerCase(Locale.ROOT);
        String selfName = Minecraft.getInstance().getUser().getName().toLowerCase(Locale.ROOT);
        for (PlayerInfo info : Minecraft.getInstance().getConnection().getOnlinePlayers()) {
            String name = info.getProfile().getName();
            if (name.toLowerCase(Locale.ROOT).equals(selfName) || !query.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(query)) continue;
            list.add(name);
        }
        Collections.sort(list);
        return list;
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
        if (this.btnTransfer != null) {
            this.btnTransfer.setX(cardX + 6);
            this.btnTransfer.setY(currentCardY + 108);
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
        RenderUtils.drawScaledString(g, this.font, "TRANSFER (ATENTIE)", cardX + 6, currentCardY + 16, -54689, 0.65f, false);
        RenderUtils.drawScaledString(g, this.font, "Jucator online:", cardX + 6, currentCardY + 28, -7820613, 0.6f, false);
        int listY = currentCardY + 52;
        List<String> players = this.cachedFilteredPlayers;
        if (players.isEmpty()) {
            RenderUtils.drawScaledString(g, this.font, "Nimeni gasit.", cardX + 6, listY + 6, -11180425, 0.6f, false);
        } else {
            int maxDisplay = Math.min(players.size(), 4);
            for (int i = 0; i < maxDisplay; ++i) {
                boolean isHovered;
                String name = players.get(i);
                int itemY = listY + i * 12;
                boolean isSelected = name.equals(this.selectedPlayer);
                boolean bl = isHovered = mouseX >= cardX + 6 && mouseX <= cardX + 109 && mouseY >= itemY && mouseY <= itemY + 12;
                int bgColor = isSelected ? 1157573215 : (isHovered ? 0x22FFFFFF : 0);
                g.fill(cardX + 6, itemY, cardX + 109, itemY + 12, bgColor);
                int textColor = isSelected ? -54689 : (isHovered ? -1 : -7035976);
                RenderUtils.drawScaledString(g, this.font, name, cardX + 10, itemY + 3, textColor, 0.65f, false);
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
            RenderUtils.drawGlassPanel(g, cardX + 6, currentCardY + 34, 103, 12, -2012276950, 0x5500F0FF);
            this.nameField.render(g, mouseX, mouseY, partialTick);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cardY;
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int currentCardY = cardY = this.height - cardH - 12;
        int listY = currentCardY + 52;
        List<String> players = this.cachedFilteredPlayers;
        if (button == 0 && !players.isEmpty()) {
            int maxDisplay = Math.min(players.size(), 4);
            for (int i = 0; i < maxDisplay; ++i) {
                int itemY = listY + i * 12;
                if (!(mouseX >= (double)(cardX + 6)) || !(mouseX <= (double)(cardX + 109)) || !(mouseY >= (double)itemY) || !(mouseY <= (double)(itemY + 12))) continue;
                this.selectedPlayer = players.get(i);
                this.nameField.setValue(this.selectedPlayer);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
