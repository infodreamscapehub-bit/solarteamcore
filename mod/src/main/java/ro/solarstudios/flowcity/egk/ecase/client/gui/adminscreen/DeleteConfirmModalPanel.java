package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketDeleteCrate;

public class DeleteConfirmModalPanel {
    private final CrateAdminScreen parent;

    public DeleteConfirmModalPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    public void render(GuiGraphics graphics, int mx, int my) {
        Object name;
        int modalW = 180;
        int modalH = 80;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        graphics.fill(this.parent.guiX, this.parent.guiY, this.parent.guiX + this.parent.guiWidth, this.parent.guiY + this.parent.guiHeight, -805306368);
        graphics.fill(mx1, my1, mx1 + modalW, my1 + modalH, -15658730);
        this.parent.renderOutline(graphics, mx1, my1, modalW, modalH, -50384);
        graphics.drawCenteredString(this.parent.getFont(), "CONFIRMA STERGEA", mx1 + modalW / 2, my1 + 12, -50384);
        Object object = name = this.parent.activeCrate != null ? this.parent.activeCrate.getDisplayName() : "Crate";
        if (((String)name).length() > 20) {
            name = ((String)name).substring(0, 18) + "..";
        }
        graphics.drawCenteredString(this.parent.getFont(), "Stergi cutia \"" + (String)name + "\"?", mx1 + modalW / 2, my1 + 32, -1);
        int btnW = 50;
        int btnH = 14;
        int yesX = mx1 + modalW / 4 - btnW / 2 + 10;
        int yesY = my1 + modalH - btnH - 12;
        boolean hoverYes = mx >= yesX && mx <= yesX + btnW && my >= yesY && my <= yesY + btnH;
        graphics.fill(yesX, yesY, yesX + btnW, yesY + btnH, hoverYes ? -50384 : -14013646);
        this.parent.renderOutline(graphics, yesX, yesY, btnW, btnH, -12237230);
        graphics.drawCenteredString(this.parent.getFont(), "Sterge", yesX + btnW / 2, yesY + 3, hoverYes ? -1 : -50384);
        int noX = mx1 + modalW * 3 / 4 - btnW / 2 - 10;
        int noY = yesY;
        boolean hoverNo = mx >= noX && mx <= noX + btnW && my >= noY && my <= noY + btnH;
        graphics.fill(noX, noY, noX + btnW, noY + btnH, hoverNo ? -16711766 : -14013646);
        this.parent.renderOutline(graphics, noX, noY, btnW, btnH, -12237230);
        graphics.drawCenteredString(this.parent.getFont(), "Anuleaza", noX + btnW / 2, noY + 3, hoverNo ? -16777216 : -1);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int modalW = 180;
        int modalH = 80;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        int btnW = 50;
        int btnH = 14;
        int yesX = mx1 + modalW / 4 - btnW / 2 + 10;
        int yesY = my1 + modalH - btnH - 12;
        int noX = mx1 + modalW * 3 / 4 - btnW / 2 - 10;
        int noY = yesY;
        if (mx >= (double)yesX && mx <= (double)(yesX + btnW) && my >= (double)yesY && my <= (double)(yesY + btnH)) {
            if (this.parent.activeCrate != null) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.8f);
                ModNetwork.sendToServer(new PacketDeleteCrate(this.parent.activeCrate.getId()));
                ClientAccess.SYNCED_CRATES.remove(this.parent.activeCrate);
                this.parent.selectCrate(!ClientAccess.SYNCED_CRATES.isEmpty() ? ClientAccess.SYNCED_CRATES.get(0) : null);
            }
            this.parent.showDeleteConfirmModal = false;
            return true;
        }
        if (mx >= (double)noX && mx <= (double)(noX + btnW) && my >= (double)noY && my <= (double)(noY + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showDeleteConfirmModal = false;
            return true;
        }
        return true;
    }
}
