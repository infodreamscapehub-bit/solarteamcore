package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketGiveKey;

public class GiveKeyModalPanel {
    private final CrateAdminScreen parent;
    public int targetPlayerIdx = 0;
    public int amount = 1;
    public boolean showConfirmation = false;
    private final List<String> cachedPlayers = new ArrayList<String>();
    private long lastPlayersUpdate = 0L;

    public GiveKeyModalPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    private List<String> getOnlinePlayerNames() {
        long now = System.currentTimeMillis();
        if (now - this.lastPlayersUpdate > 2000L || this.cachedPlayers.isEmpty()) {
            this.lastPlayersUpdate = now;
            this.cachedPlayers.clear();
            this.cachedPlayers.add("ALL");
            if (Minecraft.getInstance().getConnection() != null) {
                for (PlayerInfo info : Minecraft.getInstance().getConnection().getOnlinePlayers()) {
                    String name = info.getProfile().getName();
                    if (this.cachedPlayers.contains(name)) continue;
                    this.cachedPlayers.add(name);
                }
            }
        }
        return this.cachedPlayers;
    }

    public void render(GuiGraphics graphics, int mx, int my) {
        int modalW = 200;
        int modalH = 130;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        graphics.fill(this.parent.guiX, this.parent.guiY, this.parent.guiX + this.parent.guiWidth, this.parent.guiY + this.parent.guiHeight, -805306368);
        graphics.fill(mx1, my1, mx1 + modalW, my1 + modalH, -15658730);
        this.parent.renderOutline(graphics, mx1, my1, modalW, modalH, -16711766);
        if (!this.showConfirmation) {
            graphics.drawCenteredString(this.parent.getFont(), "OFERA CHEI", mx1 + modalW / 2, my1 + 10, -22016);
            List<String> players = this.getOnlinePlayerNames();
            if (this.targetPlayerIdx >= players.size()) {
                this.targetPlayerIdx = 0;
            }
            String targetName = players.get(this.targetPlayerIdx);
            graphics.drawString(this.parent.getFont(), "Destinatar:", mx1 + 15, my1 + 35, -7434605);
            int selectX = mx1 + 80;
            int selectY = my1 + 33;
            int selectW = 105;
            int selectH = 14;
            graphics.fill(selectX, selectY, selectX + selectW, selectY + selectH, -15198178);
            this.parent.renderOutline(graphics, selectX, selectY, selectW, selectH, -13882059);
            Object displayName = targetName;
            if (((String)displayName).length() > 10) {
                displayName = ((String)displayName).substring(0, 8) + "..";
            }
            graphics.drawCenteredString(this.parent.getFont(), (String)displayName, selectX + selectW / 2, selectY + 3, -1);
            boolean hoverLeft = mx >= selectX - 12 && mx <= selectX - 2 && my >= selectY && my <= selectY + selectH;
            graphics.fill(selectX - 12, selectY, selectX - 2, selectY + selectH, hoverLeft ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, selectX - 12, selectY, 10, selectH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "<", selectX - 7, selectY + 3, hoverLeft ? -16777216 : -7434605);
            boolean hoverRight = mx >= selectX + selectW + 2 && mx <= selectX + selectW + 12 && my >= selectY && my <= selectY + selectH;
            graphics.fill(selectX + selectW + 2, selectY, selectX + selectW + 12, selectY + selectH, hoverRight ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, selectX + selectW + 2, selectY, 10, selectH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), ">", selectX + selectW + 7, selectY + 3, hoverRight ? -16777216 : -7434605);
            graphics.drawString(this.parent.getFont(), "Cantitate:", mx1 + 15, my1 + 60, -7434605);
            int amtX = mx1 + 80;
            int amtY = my1 + 58;
            int amtW = 105;
            int amtH = 14;
            graphics.fill(amtX, amtY, amtX + amtW, amtY + amtH, -15198178);
            this.parent.renderOutline(graphics, amtX, amtY, amtW, amtH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), String.valueOf(this.amount), amtX + amtW / 2, amtY + 3, -1);
            boolean hoverAmtLeft = mx >= amtX - 12 && mx <= amtX - 2 && my >= amtY && my <= amtY + amtH;
            graphics.fill(amtX - 12, amtY, amtX - 2, amtY + amtH, hoverAmtLeft ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, amtX - 12, amtY, 10, amtH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "-", amtX - 7, amtY + 3, hoverAmtLeft ? -16777216 : -7434605);
            boolean hoverAmtRight = mx >= amtX + amtW + 2 && mx <= amtX + amtW + 12 && my >= amtY && my <= amtY + amtH;
            graphics.fill(amtX + amtW + 2, amtY, amtX + amtW + 12, amtY + amtH, hoverAmtRight ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, amtX + amtW + 2, amtY, 10, amtH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "+", amtX + amtW + 7, amtY + 3, hoverAmtRight ? -16777216 : -7434605);
            int btnW = 60;
            int btnH = 16;
            int bx = mx1 + modalW / 2 - btnW - 10;
            int by = my1 + modalH - btnH - 10;
            boolean hoverSend = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
            graphics.fill(bx, by, bx + btnW, by + btnH, hoverSend ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, bx, by, btnW, btnH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "Trimite", bx + btnW / 2, by + 4, hoverSend ? -16777216 : -16711766);
            int cx = mx1 + modalW / 2 + 10;
            int cy = my1 + modalH - btnH - 10;
            boolean hoverCancel = mx >= cx && mx <= cx + btnW && my >= cy && my <= cy + btnH;
            graphics.fill(cx, cy, cx + btnW, cy + btnH, hoverCancel ? -11184811 : -15198178);
            this.parent.renderOutline(graphics, cx, cy, btnW, btnH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "Inchide", cx + btnW / 2, cy + 4, hoverCancel ? -1 : -7434605);
        } else {
            graphics.drawCenteredString(this.parent.getFont(), "CONFIRMARE", mx1 + modalW / 2, my1 + 10, -50384);
            List<String> players = this.getOnlinePlayerNames();
            if (this.targetPlayerIdx >= players.size()) {
                this.targetPlayerIdx = 0;
            }
            String targetName = players.get(this.targetPlayerIdx);
            String msg1 = "Sigur trimiti " + this.amount + "x chei";
            String msg2 = "catre " + (targetName.equals("ALL") ? "TOTI jucatorii" : targetName) + "?";
            graphics.drawCenteredString(this.parent.getFont(), msg1, mx1 + modalW / 2, my1 + 38, -1);
            graphics.drawCenteredString(this.parent.getFont(), msg2, mx1 + modalW / 2, my1 + 52, -1);
            int btnW = 60;
            int btnH = 16;
            int bx = mx1 + modalW / 2 - btnW - 10;
            int by = my1 + modalH - btnH - 12;
            boolean hoverConfirm = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
            graphics.fill(bx, by, bx + btnW, by + btnH, hoverConfirm ? -16711766 : -14927321);
            this.parent.renderOutline(graphics, bx, by, btnW, btnH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "DA", bx + btnW / 2, by + 4, hoverConfirm ? -16777216 : -16711766);
            int cx = mx1 + modalW / 2 + 10;
            int cy = my1 + modalH - btnH - 12;
            boolean hoverCancel = mx >= cx && mx <= cx + btnW && my >= cy && my <= cy + btnH;
            graphics.fill(cx, cy, cx + btnW, cy + btnH, hoverCancel ? -50384 : -12773866);
            this.parent.renderOutline(graphics, cx, cy, btnW, btnH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "NU", cx + btnW / 2, cy + 4, hoverCancel ? -1 : -50384);
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int modalW = 200;
        int modalH = 130;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        if (!this.showConfirmation) {
            List<String> players = this.getOnlinePlayerNames();
            int selectX = mx1 + 80;
            int selectY = my1 + 33;
            int selectH = 14;
            if (mx >= (double)(selectX - 12) && mx <= (double)(selectX - 2) && my >= (double)selectY && my <= (double)(selectY + selectH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                if (!players.isEmpty()) {
                    this.targetPlayerIdx = (this.targetPlayerIdx - 1 + players.size()) % players.size();
                }
                return true;
            }
            if (mx >= (double)(selectX + 105 + 2) && mx <= (double)(selectX + 105 + 12) && my >= (double)selectY && my <= (double)(selectY + selectH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                if (!players.isEmpty()) {
                    this.targetPlayerIdx = (this.targetPlayerIdx + 1) % players.size();
                }
                return true;
            }
            int amtX = mx1 + 80;
            int amtY = my1 + 58;
            int amtH = 14;
            if (mx >= (double)(amtX - 12) && mx <= (double)(amtX - 2) && my >= (double)amtY && my <= (double)(amtY + amtH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.amount = Math.max(1, this.amount - 1);
                return true;
            }
            if (mx >= (double)(amtX + 105 + 2) && mx <= (double)(amtX + 105 + 12) && my >= (double)amtY && my <= (double)(amtY + amtH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.amount = Math.min(64, this.amount + 1);
                return true;
            }
            int btnW = 60;
            int btnH = 16;
            int bx = mx1 + modalW / 2 - btnW - 10;
            int by = my1 + modalH - btnH - 10;
            if (mx >= (double)bx && mx <= (double)(bx + btnW) && my >= (double)by && my <= (double)(by + btnH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.showConfirmation = true;
                return true;
            }
            int cx = mx1 + modalW / 2 + 10;
            int cy = my1 + modalH - btnH - 10;
            if (mx >= (double)cx && mx <= (double)(cx + btnW) && my >= (double)cy && my <= (double)(cy + btnH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.parent.showGiveKeyModal = false;
                return true;
            }
        } else {
            int btnW = 60;
            int btnH = 16;
            int bx = mx1 + modalW / 2 - btnW - 10;
            int by = my1 + modalH - btnH - 12;
            if (mx >= (double)bx && mx <= (double)(bx + btnW) && my >= (double)by && my <= (double)(by + btnH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                List<String> players = this.getOnlinePlayerNames();
                if (this.targetPlayerIdx < players.size()) {
                    String targetName = players.get(this.targetPlayerIdx);
                    ModNetwork.sendToServer(new PacketGiveKey(this.parent.activeCrate.getId(), this.amount, targetName.equals("ALL") ? "ALL" : targetName));
                }
                this.showConfirmation = false;
                this.parent.showGiveKeyModal = false;
                return true;
            }
            int cx = mx1 + modalW / 2 + 10;
            int cy = my1 + modalH - btnH - 12;
            if (mx >= (double)cx && mx <= (double)(cx + btnW) && my >= (double)cy && my <= (double)(cy + btnH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.showConfirmation = false;
                return true;
            }
        }
        return true;
    }
}
