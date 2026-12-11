package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public class SimulationModalPanel {
    private final CrateAdminScreen parent;
    private int scrollIndex = 0;
    private List<CrateReward> sortedRewards = new ArrayList<CrateReward>();
    private double totalWeight = 0.0;
    private Crate lastCrate = null;

    private void updateSortedRewardsIfNeeded() {
        if (this.parent.activeCrate != this.lastCrate || this.sortedRewards.isEmpty()) {
            this.lastCrate = this.parent.activeCrate;
            if (this.lastCrate != null) {
                this.sortedRewards = new ArrayList<CrateReward>(this.lastCrate.getRewards());
                this.sortedRewards.sort((r1, r2) -> Double.compare(r2.getWeight(), r1.getWeight()));
            } else {
                this.sortedRewards = new ArrayList<CrateReward>();
            }
            this.totalWeight = 0.0;
            for (CrateReward r : this.sortedRewards) {
                this.totalWeight += r.getWeight();
            }
        }
    }

    public SimulationModalPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    public void render(GuiGraphics graphics, int mx, int my) {
        int modalW = 220;
        int modalH = 180;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        graphics.fill(this.parent.guiX, this.parent.guiY, this.parent.guiX + this.parent.guiWidth, this.parent.guiY + this.parent.guiHeight, -805306368);
        graphics.fill(mx1, my1, mx1 + modalW, my1 + modalH, -15658730);
        this.parent.renderOutline(graphics, mx1, my1, modalW, modalH, -16711766);
        graphics.drawString(this.parent.getFont(), "Rezultate Simulare (1000 Roll-uri)", mx1 + 10, my1 + 10, -22016);
        graphics.drawString(this.parent.getFont(), "Item", mx1 + 10, my1 + 28, -7434605);
        graphics.drawString(this.parent.getFont(), "Nominal", mx1 + 110, my1 + 28, -7434605);
        graphics.drawString(this.parent.getFont(), "Simulat", mx1 + 165, my1 + 28, -7434605);
        this.updateSortedRewardsIfNeeded();
        int maxItemsToShow = 7;
        int maxScroll = Math.max(0, this.sortedRewards.size() - maxItemsToShow);
        if (this.scrollIndex > maxScroll) {
            this.scrollIndex = maxScroll;
        }
        if (this.scrollIndex < 0) {
            this.scrollIndex = 0;
        }
        int drawY = my1 + 40;
        int endIndex = Math.min(this.sortedRewards.size(), this.scrollIndex + maxItemsToShow);
        for (int i = this.scrollIndex; i < endIndex; ++i) {
            CrateReward r = this.sortedRewards.get(i);
            graphics.renderFakeItem(r.getItemStack(), mx1 + 10, drawY);
            Object name = r.getItemStack().getHoverName().getString();
            if (((String)name).length() > 14) {
                name = ((String)name).substring(0, 12) + "..";
            }
            graphics.drawString(this.parent.getFont(), (String)name, mx1 + 30, drawY + 4, -1);
            double nomPct = this.totalWeight > 0.0 ? r.getWeight() / this.totalWeight * 100.0 : 0.0;
            graphics.drawString(this.parent.getFont(), String.format("%.1f%%", nomPct), mx1 + 110, drawY + 4, -7434605);
            double simPct = this.parent.simulationResults.getOrDefault(r, 0.0);
            graphics.drawString(this.parent.getFont(), String.format("%.1f%%", simPct), mx1 + 165, drawY + 4, -11141291);
            drawY += 15;
        }
        int totalRewards = this.sortedRewards.size();
        if (totalRewards > maxItemsToShow) {
            int trackX = mx1 + modalW - 10;
            int trackY = my1 + 40;
            int trackW = 4;
            int trackH = maxItemsToShow * 15;
            graphics.fill(trackX, trackY, trackX + trackW, trackY + trackH, -15395300);
            this.parent.renderOutline(graphics, trackX - 1, trackY - 1, trackW + 2, trackH + 2, -14013646);
            int thumbH = Math.max(15, (int)((double)maxItemsToShow / (double)totalRewards * (double)trackH));
            int thumbY = trackY + (int)((double)this.scrollIndex / (double)maxScroll * (double)(trackH - thumbH));
            graphics.fill(trackX, thumbY, trackX + trackW, thumbY + thumbH, -16711766);
        }
        int btnW = 50;
        int btnH = 14;
        int bx = mx1 + modalW / 2 - btnW / 2;
        int by = my1 + modalH - btnH - 8;
        boolean hoverClose = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
        graphics.fill(bx, by, bx + btnW, by + btnH, hoverClose ? -16711766 : -14013646);
        this.parent.renderOutline(graphics, bx, by, btnW, btnH, -12237230);
        graphics.drawCenteredString(this.parent.getFont(), "Inchide", bx + btnW / 2, by + btnH / 2 - 4, hoverClose ? -16777216 : -1);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int modalW = 220;
        int modalH = 180;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        int btnW = 50;
        int btnH = 14;
        int bx = mx1 + modalW / 2 - btnW / 2;
        int by = my1 + modalH - btnH - 8;
        if (mx >= (double)bx && mx <= (double)(bx + btnW) && my >= (double)by && my <= (double)(by + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showSimulationModal = false;
            return true;
        }
        this.updateSortedRewardsIfNeeded();
        int maxItemsToShow = 7;
        int totalRewards = this.sortedRewards.size();
        if (totalRewards > maxItemsToShow) {
            int trackX = mx1 + modalW - 10;
            int trackY = my1 + 40;
            int trackW = 4;
            int trackH = maxItemsToShow * 15;
            if (mx >= (double)(trackX - 2) && mx <= (double)(trackX + trackW + 2) && my >= (double)trackY && my <= (double)(trackY + trackH)) {
                double relativeY = my - (double)trackY;
                double pct = relativeY / (double)trackH;
                int maxScroll = totalRewards - maxItemsToShow;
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
        return true;
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        int modalW = 220;
        int modalH = 180;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        if (mx >= (double)mx1 && mx <= (double)(mx1 + modalW) && my >= (double)my1 && my <= (double)(my1 + modalH)) {
            this.updateSortedRewardsIfNeeded();
            int maxItemsToShow = 7;
            int maxScroll = Math.max(0, this.sortedRewards.size() - maxItemsToShow);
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
