package ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.ModernButton;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenRemoteScreenPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestRemoteMenuPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundToggleDoorFromRemotePacket;

public class GarageDoorRemoteScreen
extends Screen {
    private final List<ClientboundOpenRemoteScreenPacket.DoorInfo> doors;
    private final Map<String, Boolean> localStates = new HashMap<String, Boolean>();
    private float smoothScrollOffset = 0.0f;
    private int targetScrollOffset = 0;
    private static final int VISIBLE_DOORS = 3;
    private long openTime;
    private long lastRefreshTime = 0L;
    private ModernButton btnTabGates;
    private ModernButton btnTabHide;
    private final List<ModernButton> btnToggleList = new ArrayList<ModernButton>();
    private final List<ModernButton> btnSetariList = new ArrayList<ModernButton>();

    public GarageDoorRemoteScreen(List<ClientboundOpenRemoteScreenPacket.DoorInfo> doors) {
        super((Component)Component.literal((String)"Telecomanda eRemote"));
        this.doors = doors != null ? doors : new ArrayList();
        for (ClientboundOpenRemoteScreenPacket.DoorInfo d : this.doors) {
            this.localStates.put(d.id, d.isOpen);
        }
        this.openTime = System.currentTimeMillis();
    }

    protected void init() {
        this.btnToggleList.clear();
        this.btnSetariList.clear();
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int cardY = this.height - cardH - 12;
        this.btnTabGates = new ModernButton(cardX + 15, cardY + 128, 40, 9, (Component)Component.literal((String)"Refresh"), btn -> {
            long now = System.currentTimeMillis();
            if (now - this.lastRefreshTime >= 2000L) {
                this.lastRefreshTime = now;
                EgkNet.sendToServer(new ServerboundRequestRemoteMenuPacket());
            }
        }).withAccentColor(-16715521);
        this.addRenderableWidget((GuiEventListener)this.btnTabGates);
        this.btnTabHide = new ModernButton(cardX + 60, cardY + 128, 40, 9, (Component)Component.literal((String)"Off"), btn -> this.onClose()).withAccentColor(-54689);
        this.addRenderableWidget((GuiEventListener)this.btnTabHide);
        int startY = cardY + 23;
        for (int i = 0; i < this.doors.size(); ++i) {
            ClientboundOpenRemoteScreenPacket.DoorInfo door = this.doors.get(i);
            boolean isOpen = Boolean.TRUE.equals(this.localStates.get(door.id));
            ModernButton btnToggle = new ModernButton(cardX + 10, startY + 20, 50, 8, (Component)Component.literal((String)(isOpen ? "Inchide" : "Deschide")), btn -> {
                boolean currentState = Boolean.TRUE.equals(this.localStates.get(door.id));
                this.toggleDoor(door.id, !currentState);
            }, isOpen ? -1441002220 : -1441982700, isOpen ? -54689 : -16711779);
            ModernButton btnSetari = new ModernButton(cardX + 64, startY + 20, 38, 8, (Component)Component.literal((String)"Optiuni"), btn -> EgkNet.sendToServer(new ServerboundRequestControlGuiPacket(door.id, true)), -1441982684, -16715521);
            this.btnToggleList.add(btnToggle);
            this.btnSetariList.add(btnSetari);
            this.addRenderableWidget((GuiEventListener)btnToggle);
            this.addRenderableWidget((GuiEventListener)btnSetari);
        }
        this.updateTabVisibility();
    }

    private void updateTabVisibility() {
        for (int i = 0; i < this.doors.size(); ++i) {
            boolean isVisible;
            boolean bl = isVisible = i >= this.targetScrollOffset - 1 && i <= this.targetScrollOffset + 3;
            if (i < this.btnToggleList.size()) {
                this.btnToggleList.get((int)i).visible = isVisible;
            }
            if (i >= this.btnSetariList.size()) continue;
            this.btnSetariList.get((int)i).visible = isVisible;
        }
    }

    public void updateDoors(List<ClientboundOpenRemoteScreenPacket.DoorInfo> newDoors) {
        this.doors.clear();
        this.doors.addAll(newDoors);
        for (ClientboundOpenRemoteScreenPacket.DoorInfo d : this.doors) {
            this.localStates.put(d.id, d.isOpen);
        }
        if (this.minecraft != null) {
            this.init(this.minecraft, this.width, this.height);
        }
    }

    private void toggleDoor(String doorId, boolean openState) {
        this.localStates.put(doorId, openState);
        EgkNet.sendToServer(new ServerboundToggleDoorFromRemotePacket(doorId));
        for (int i = 0; i < this.doors.size() && i < this.btnToggleList.size(); ++i) {
            if (!this.doors.get((int)i).id.equals(doorId)) continue;
            this.btnToggleList.get(i).setMessage((Component)Component.literal((String)(openState ? "Inchide" : "Deschide")));
            break;
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.doors.size() > 3) {
            int maxScroll = this.doors.size() - 3;
            if (delta > 0.0 && this.targetScrollOffset > 0) {
                --this.targetScrollOffset;
                this.updateTabVisibility();
                return true;
            }
            if (delta < 0.0 && this.targetScrollOffset < maxScroll) {
                ++this.targetScrollOffset;
                this.updateTabVisibility();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int rowY;
        float floatIndex;
        int i;
        int cardW = 115;
        int cardH = 150;
        int cardX = this.width - cardW - 42;
        int cardY = this.height - cardH - 12;
        long elapsed = System.currentTimeMillis() - this.openTime;
        float animProgress = Math.min(1.0f, (float)elapsed / 240.0f);
        float ease = 1.0f - (float)Math.pow(1.0f - animProgress, 3.0);
        int animOffsetY = (int)((1.0f - ease) * 45.0f);
        int currentCardY = cardY + animOffsetY;
        this.smoothScrollOffset += ((float)this.targetScrollOffset - this.smoothScrollOffset) * 0.3f;
        if (Math.abs((float)this.targetScrollOffset - this.smoothScrollOffset) < 0.005f) {
            this.smoothScrollOffset = this.targetScrollOffset;
        }
        if (this.btnTabGates != null) {
            this.btnTabGates.setX(cardX + 15);
            this.btnTabGates.setY(currentCardY + 128);
        }
        if (this.btnTabHide != null) {
            this.btnTabHide.setX(cardX + 60);
            this.btnTabHide.setY(currentCardY + 128);
        }
        int startY = currentCardY + 23;
        for (i = 0; i < this.doors.size(); ++i) {
            boolean isInViewport;
            floatIndex = (float)i - this.smoothScrollOffset;
            rowY = startY + Math.round(floatIndex * 33.0f);
            boolean bl = isInViewport = rowY >= startY - 5 && rowY <= startY + 75;
            if (i < this.btnToggleList.size()) {
                this.btnToggleList.get((int)i).visible = isInViewport;
                this.btnToggleList.get(i).setX(cardX + 10);
                this.btnToggleList.get(i).setY(rowY + 20);
            }
            if (i >= this.btnSetariList.size()) continue;
            this.btnSetariList.get((int)i).visible = isInViewport;
            this.btnSetariList.get(i).setX(cardX + 64);
            this.btnSetariList.get(i).setY(rowY + 20);
        }
        g.fill(0, 0, this.width, this.height, 0x20000000);
        RenderUtils.drawGlassPanel(g, cardX, currentCardY, cardW, cardH, -301331180, -14735043);
        g.fill(cardX + 25, currentCardY + 2, cardX + cardW - 25, currentCardY + 4, -15459285);
        g.fill(cardX + 2, currentCardY + 13, cardX + cardW - 2, currentCardY + 14, -16715521);
        g.fill(cardX + 6, currentCardY + 5, cardX + 9, currentCardY + 8, -16711779);
        RenderUtils.drawScaledString(g, this.font, "eRemote", cardX + 12, currentCardY + 3, -16715521, 0.75f, false);
        RenderUtils.drawScaledString(g, this.font, "PORTI (" + this.doors.size() + ")", cardX + 6, currentCardY + 16, -7035976, 0.65f, false);
        g.enableScissor(cardX + 4, currentCardY + 22, cardX + cardW - 4, currentCardY + 122);
        for (i = 0; i < this.doors.size(); ++i) {
            floatIndex = (float)i - this.smoothScrollOffset;
            rowY = startY + Math.round(floatIndex * 33.0f);
            if (rowY < startY - 33 || rowY > startY + 105) continue;
            ClientboundOpenRemoteScreenPacket.DoorInfo door = this.doors.get(i);
            boolean isOpen = Boolean.TRUE.equals(this.localStates.get(door.id));
            RenderUtils.drawGlassPanel(g, cardX + 6, rowY, cardW - 12, 31, -871954162, isOpen ? 1610678173 : 1075718459);
            String displayTitle = RenderUtils.trimToWidth(this.font, door.id, 60);
            RenderUtils.drawScaledString(g, this.font, displayTitle, cardX + 10, rowY + 3, -1, 0.7f, false);
            String distText = "Dist: ~" + door.distance + "m";
            RenderUtils.drawScaledString(g, this.font, distText, cardX + 10, rowY + 12, -10193781, 0.6f, false);
        }
        g.disableScissor();
        if (this.doors.size() > 3) {
            int scrollBarTrackY = startY;
            int scrollBarTrackH = 97;
            int scrollBarX = cardX + cardW - 4;
            g.fill(scrollBarX, scrollBarTrackY, scrollBarX + 2, scrollBarTrackY + scrollBarTrackH, 0x33FFFFFF);
            float maxScroll = this.doors.size() - 3;
            float thumbProgress = Math.max(0.0f, Math.min(1.0f, this.smoothScrollOffset / maxScroll));
            int thumbH = Math.max(10, (int)((float)scrollBarTrackH * (3.0f / (float)this.doors.size())));
            int thumbY = scrollBarTrackY + (int)((float)(scrollBarTrackH - thumbH) * thumbProgress);
            g.fill(scrollBarX, thumbY, scrollBarX + 2, thumbY + thumbH, -16715521);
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
    }

    public boolean isPauseScreen() {
        return false;
    }
}
