package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketUpdateCrate;

public class CrateListPanel {
    private final CrateAdminScreen parent;
    private int scrollIndex = 0;
    private List<Crate> cachedSortedCrates = new ArrayList<Crate>();
    private int lastSyncedCratesSize = -1;
    private long lastRecalculateTime = 0L;

    public CrateListPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    private List<Crate> getSortedCrates() {
        if (ClientAccess.SYNCED_CRATES.size() != this.lastSyncedCratesSize || System.currentTimeMillis() - this.lastRecalculateTime > 1000L) {
            this.lastSyncedCratesSize = ClientAccess.SYNCED_CRATES.size();
            this.lastRecalculateTime = System.currentTimeMillis();
            this.cachedSortedCrates = new ArrayList<Crate>(ClientAccess.SYNCED_CRATES);
            this.cachedSortedCrates.sort((c1, c2) -> {
                if (c1.isEnabled() == c2.isEnabled()) {
                    return c1.getDisplayName().compareToIgnoreCase(c2.getDisplayName());
                }
                return c1.isEnabled() ? -1 : 1;
            });
        }
        return this.cachedSortedCrates;
    }

    public void render(GuiGraphics graphics, int mx, int my) {
        int startX = this.parent.guiX + 8;
        int startY = this.parent.guiY + 12;
        int maxVisibleCrates = 8;
        int itemH = 16;
        graphics.drawString(this.parent.getFont(), "Crates Admin", startX, startY, -22016);
        List<Crate> sortedCrates = this.getSortedCrates();
        int totalCrates = sortedCrates.size();
        int maxScroll = Math.max(0, totalCrates - maxVisibleCrates);
        if (this.scrollIndex > maxScroll) {
            this.scrollIndex = maxScroll;
        }
        if (this.scrollIndex < 0) {
            this.scrollIndex = 0;
        }
        boolean hasScroll = totalCrates > maxVisibleCrates;
        int activeListW = hasScroll ? 80 : 86;
        int drawY = this.parent.guiY + 28;
        int endIndex = Math.min(totalCrates, this.scrollIndex + maxVisibleCrates);
        for (int i = this.scrollIndex; i < endIndex; ++i) {
            int bg;
            boolean hover;
            Crate crate = sortedCrates.get(i);
            boolean active = this.parent.activeCrate == crate;
            boolean bl = hover = mx >= startX && mx <= startX + activeListW && my >= drawY && my <= drawY + itemH;
            int n = active ? -22016 : (hover ? -13487041 : (bg = crate.isEnabled() ? -15198178 : -15921903));
            int textCol = active ? -16777216 : (crate.isEnabled() ? -1 : -9539718);
            graphics.fill(startX, drawY, startX + activeListW, drawY + itemH, bg);
            this.parent.renderOutline(graphics, startX, drawY, activeListW, itemH, active ? -1 : (crate.isEnabled() ? -13882059 : -15000798));
            Object name = crate.getDisplayName();
            if (((String)name).length() > (hasScroll ? 10 : 11)) {
                name = ((String)name).substring(0, hasScroll ? 8 : 9) + "..";
            }
            graphics.drawString(this.parent.getFont(), (String)name, startX + 4, drawY + 4, textCol);
            drawY += itemH + 4;
        }
        if (hasScroll) {
            int trackX = startX + 82;
            int trackY = this.parent.guiY + 28;
            int trackW = 4;
            int trackH = maxVisibleCrates * 20 - 4;
            graphics.fill(trackX, trackY, trackX + trackW, trackY + trackH, -15395300);
            this.parent.renderOutline(graphics, trackX - 1, trackY - 1, trackW + 2, trackH + 2, -13882059);
            int thumbH = Math.max(12, (int)((double)maxVisibleCrates / (double)totalCrates * (double)trackH));
            int thumbY = trackY + (int)((double)this.scrollIndex / (double)maxScroll * (double)(trackH - thumbH));
            graphics.fill(trackX, thumbY, trackX + trackW, thumbY + thumbH, -22016);
        }
        int addY = this.parent.guiY + this.parent.guiHeight - 20;
        int listW = 86;
        boolean hoverAdd = mx >= startX && mx <= startX + listW && my >= addY && my <= addY + 14;
        graphics.fill(startX, addY, startX + listW, addY + 14, hoverAdd ? -16711766 : -14539733);
        this.parent.renderOutline(graphics, startX, addY, listW, 14, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "+ Nou Crate", startX + listW / 2, addY + 3, hoverAdd ? -16777216 : -1);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int startX = this.parent.guiX + 8;
        int startY = this.parent.guiY + 28;
        int maxVisibleCrates = 8;
        int itemH = 16;
        List<Crate> sortedCrates = this.getSortedCrates();
        int totalCrates = sortedCrates.size();
        int maxScroll = Math.max(0, totalCrates - maxVisibleCrates);
        if (this.scrollIndex > maxScroll) {
            this.scrollIndex = maxScroll;
        }
        if (this.scrollIndex < 0) {
            this.scrollIndex = 0;
        }
        boolean hasScroll = totalCrates > maxVisibleCrates;
        int activeListW = hasScroll ? 80 : 86;
        int drawY = startY;
        int endIndex = Math.min(totalCrates, this.scrollIndex + maxVisibleCrates);
        for (int i = this.scrollIndex; i < endIndex; ++i) {
            Crate crate = sortedCrates.get(i);
            if (mx >= (double)startX && mx <= (double)(startX + activeListW) && my >= (double)drawY && my <= (double)(drawY + itemH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.parent.selectCrate(crate);
                return true;
            }
            drawY += itemH + 4;
        }
        if (hasScroll) {
            int trackX = startX + 82;
            int trackY = this.parent.guiY + 28;
            int trackW = 4;
            int trackH = maxVisibleCrates * 20 - 4;
            if (mx >= (double)(trackX - 2) && mx <= (double)(trackX + trackW + 2) && my >= (double)trackY && my <= (double)(trackY + trackH)) {
                double relativeY = my - (double)trackY;
                double pct = relativeY / (double)trackH;
                this.scrollIndex = (int)Math.round(pct * (double)maxScroll);
                if (this.scrollIndex < 0) {
                    this.scrollIndex = 0;
                }
                if (this.scrollIndex > maxScroll) {
                    this.scrollIndex = maxScroll;
                }
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.8f);
                return true;
            }
        }
        int addY = this.parent.guiY + this.parent.guiHeight - 20;
        int listW = 86;
        if (mx >= (double)startX && mx <= (double)(startX + listW) && my >= (double)addY && my <= (double)(addY + 14)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            String randId = "crate_" + new Random().nextInt(1000);
            Crate temp = new Crate(randId, "Nou Crate", "minecraft:tripwire_hook", "FLAME");
            ClientAccess.SYNCED_CRATES.add(temp);
            this.parent.selectCrate(temp);
            ModNetwork.sendToServer(new PacketUpdateCrate(temp));
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        int startX = this.parent.guiX + 8;
        int listW = 86;
        int startY = this.parent.guiY + 28;
        int maxVisibleCrates = 8;
        int trackH = maxVisibleCrates * 20 - 4;
        if (mx >= (double)startX && mx <= (double)(startX + listW) && my >= (double)startY && my <= (double)(startY + trackH)) {
            List<Crate> sortedCrates = this.getSortedCrates();
            int totalCrates = sortedCrates.size();
            int maxScroll = Math.max(0, totalCrates - maxVisibleCrates);
            if (delta > 0.0) {
                this.scrollIndex = Math.max(0, this.scrollIndex - 1);
            } else if (delta < 0.0) {
                this.scrollIndex = Math.min(maxScroll, this.scrollIndex + 1);
            }
            return true;
        }
        return false;
    }
}
