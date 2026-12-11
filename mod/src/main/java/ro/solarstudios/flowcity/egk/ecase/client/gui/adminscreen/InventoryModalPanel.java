package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketAddSavedItem;

public class InventoryModalPanel {
    private final CrateAdminScreen parent;

    public InventoryModalPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    public void render(GuiGraphics graphics, int mx, int my) {
        boolean hover;
        int sy;
        int sx;
        ItemStack stack;
        int slotIndex;
        int col;
        int hotbarY;
        int modalW = 210;
        int modalH = 130;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        graphics.fill(this.parent.guiX, this.parent.guiY, this.parent.guiX + this.parent.guiWidth, this.parent.guiY + this.parent.guiHeight, -805306368);
        graphics.fill(mx1, my1, mx1 + modalW, my1 + modalH, -15658730);
        this.parent.renderOutline(graphics, mx1, my1, modalW, modalH, -16711766);
        graphics.drawString(this.parent.getFont(), "Alege Item din Inventar", mx1 + 10, my1 + 10, -22016);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int slotSize = 18;
        int gap = 2;
        int startGridX = mx1 + 15;
        int startGridY = my1 + 25;
        int row = 0;
        while (true) {
            if (row < 3) {
            } else {
                hotbarY = startGridY + 3 * (slotSize + gap) + 4;
                break;
            }
            for (col = 0; col < 9; ++col) {
                slotIndex = 9 + row * 9 + col;
                stack = player.getInventory().getItem(slotIndex);
                sx = startGridX + col * (slotSize + gap);
                sy = startGridY + row * (slotSize + gap);
                hover = mx >= sx && mx <= sx + slotSize && my >= sy && my <= sy + slotSize;
                graphics.fill(sx, sy, sx + slotSize, sy + slotSize, -15461350);
                this.parent.renderOutline(graphics, sx, sy, slotSize, slotSize, hover ? -1 : -13882059);
                if (stack.isEmpty()) continue;
                graphics.renderFakeItem(stack, sx + 1, sy + 1);
                if (!hover) continue;
                graphics.renderTooltip(this.parent.getFont(), stack.getHoverName(), mx, my);
            }
            ++row;
        }
        for (col = 0; col < 9; ++col) {
            slotIndex = col;
            stack = player.getInventory().getItem(slotIndex);
            sx = startGridX + col * (slotSize + gap);
            sy = hotbarY;
            hover = mx >= sx && mx <= sx + slotSize && my >= sy && my <= sy + slotSize;
            graphics.fill(sx, sy, sx + slotSize, sy + slotSize, -15461350);
            this.parent.renderOutline(graphics, sx, sy, slotSize, slotSize, hover ? -1 : -13882059);
            if (stack.isEmpty()) continue;
            graphics.renderFakeItem(stack, sx + 1, sy + 1);
            if (!hover) continue;
            graphics.renderTooltip(this.parent.getFont(), stack.getHoverName(), mx, my);
        }
        int btnW = 50;
        int btnH = 12;
        int bx = mx1 + modalW / 2 - btnW / 2;
        int by = my1 + modalH - btnH - 6;
        boolean hoverClose = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
        graphics.fill(bx, by, bx + btnW, by + btnH, hoverClose ? -16711766 : -14013646);
        this.parent.renderOutline(graphics, bx, by, btnW, btnH, -12237230);
        graphics.drawCenteredString(this.parent.getFont(), "Inchide", bx + btnW / 2, by + btnH / 2 - 3, hoverClose ? -16777216 : -1);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int sy;
        int sx;
        int slotIndex;
        int col;
        int hotbarY;
        int modalW = 210;
        int modalH = 130;
        int mx1 = this.parent.guiX + this.parent.guiWidth / 2 - modalW / 2;
        int my1 = this.parent.guiY + this.parent.guiHeight / 2 - modalH / 2;
        int slotSize = 18;
        int gap = 2;
        int startGridX = mx1 + 15;
        int startGridY = my1 + 25;
        int row = 0;
        while (true) {
            if (row < 3) {
            } else {
                hotbarY = startGridY + 3 * (slotSize + gap) + 4;
                break;
            }
            for (col = 0; col < 9; ++col) {
                slotIndex = 9 + row * 9 + col;
                sx = startGridX + col * (slotSize + gap);
                sy = startGridY + row * (slotSize + gap);
                if (!(mx >= (double)sx) || !(mx <= (double)(sx + slotSize)) || !(my >= (double)sy) || !(my <= (double)(sy + slotSize))) continue;
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && !player.getInventory().getItem(slotIndex).isEmpty()) {
                    this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                    ModNetwork.sendToServer(new PacketAddSavedItem(slotIndex));
                }
                return true;
            }
            ++row;
        }
        for (col = 0; col < 9; ++col) {
            slotIndex = col;
            sx = startGridX + col * (slotSize + gap);
            sy = hotbarY;
            if (!(mx >= (double)sx) || !(mx <= (double)(sx + slotSize)) || !(my >= (double)sy) || !(my <= (double)(sy + slotSize))) continue;
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && !player.getInventory().getItem(slotIndex).isEmpty()) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                ModNetwork.sendToServer(new PacketAddSavedItem(slotIndex));
            }
            return true;
        }
        int btnW = 50;
        int btnH = 12;
        int bx = mx1 + modalW / 2 - btnW / 2;
        int by = my1 + modalH - btnH - 6;
        if (mx >= (double)bx && mx <= (double)(bx + btnW) && my >= (double)by && my <= (double)(by + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showInventoryModal = false;
        }
        return true;
    }
}
