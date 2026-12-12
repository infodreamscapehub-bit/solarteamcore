package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketRequestElectricianAction;

public class ElectricianTrunkScreen
extends Screen {
    private final int guiWidth = 280;
    private final int guiHeight = 180;
    private int x;
    private int y;

    public ElectricianTrunkScreen() {
        super((Component)Component.literal((String)"Portbagaj Electrician"));
    }

    protected void init() {
        this.x = (this.width - this.guiWidth) / 2;
        this.y = (this.height - this.guiHeight) / 2;
    }

    private boolean isAtDestination() {
        double maxDist;
        double dz;
        double dy;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        if (ClientAccess.electricianDestRadius <= 0.0) {
            return false;
        }
        double dx = player.getX() - ClientAccess.electricianDestX;
        double distSq = dx * dx + (dy = player.getY() - ClientAccess.electricianDestY) * dy + (dz = player.getZ() - ClientAccess.electricianDestZ) * dz;
        return distSq <= (maxDist = Math.max(ClientAccess.electricianDestRadius, 32.0)) * maxDist;
    }

    private int countItemInInventory(Item item) {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }
        int count = 0;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !stack.is(item) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
            count += stack.getCount();
        }
        return count;
    }

    private List<RequiredItem> getRequiredItems() {
        ArrayList<RequiredItem> items = new ArrayList<RequiredItem>();
        items.add(new RequiredItem("Cheie Electrica", "power_wrench", (Item)ElectricityRegistry.POWER_WRENCH.get(), true));
        if (ClientAccess.electricianActiveMinigame != null && !ClientAccess.electricianActiveMinigame.isEmpty()) {
            switch (ClientAccess.electricianActiveMinigame) {
                case "wires": {
                    items.add(new RequiredItem("Fir (Wire)", "wire", (Item)ElectricityRegistry.WIRE.get(), false));
                    break;
                }
                case "cpu": {
                    items.add(new RequiredItem("Procesor (CPU)", "cpu", (Item)ElectricityRegistry.CPU.get(), false));
                    break;
                }
                case "screen": {
                    items.add(new RequiredItem("Ecran de Sticla", "screen", (Item)ElectricityRegistry.SCREEN.get(), false));
                    break;
                }
                case "potentiometer": {
                    items.add(new RequiredItem("Placa de Circuit", "circuit_board", (Item)ElectricityRegistry.CIRCUIT_BOARD.get(), false));
                    break;
                }
                case "insulator": {
                    items.add(new RequiredItem("Izolator", "insulator", (Item)ElectricityRegistry.INSULATOR.get(), false));
                    break;
                }
                case "winding": {
                    items.add(new RequiredItem("Fir (Wire)", "wire", (Item)ElectricityRegistry.WIRE.get(), false));
                    items.add(new RequiredItem("Nucleu Motor", "motor_core", (Item)ElectricityRegistry.MOTOR_CORE.get(), false));
                    break;
                }
                case "balancer": {
                    items.add(new RequiredItem("Placa de Circuit", "circuit_board", (Item)ElectricityRegistry.CIRCUIT_BOARD.get(), false));
                    items.add(new RequiredItem("Carcasa Metalica", "metal_casing", (Item)ElectricityRegistry.METAL_CASING.get(), false));
                    break;
                }
                case "rotor": {
                    items.add(new RequiredItem("Nucleu Motor", "motor_core", (Item)ElectricityRegistry.MOTOR_CORE.get(), false));
                    items.add(new RequiredItem("Carcasa Metalica", "metal_casing", (Item)ElectricityRegistry.METAL_CASING.get(), false));
                    break;
                }
                case "gates": {
                    items.add(new RequiredItem("Placa de Circuit", "circuit_board", (Item)ElectricityRegistry.CIRCUIT_BOARD.get(), false));
                    break;
                }
                case "grid": {
                    items.add(new RequiredItem("Fir (Wire)", "wire", (Item)ElectricityRegistry.WIRE.get(), false));
                }
            }
        }
        return items;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        this.drawRoundedPanel(graphics, this.x - 1, this.y - 1, 282, 182, 352380415, 0);
        this.drawRoundedGradientPanel(graphics, this.x, this.y, 280, 180, -233827036, -234353900, 1073800703);
        Font font = this.font;
        this.drawRoundedPanel(graphics, this.x + 10, this.y + 10, 260, 16, 536929791, 1610671615);
        graphics.drawCenteredString(font, "STOCARE VEHICUL - ELECTRICIAN", this.x + 140, this.y + 14, -16718337);
        int closeX = this.x + 280 - 20;
        int closeY = this.y + 14;
        boolean hoverClose = this.checkHover(closeX - 2, closeY - 2, 12, 12, mouseX, mouseY);
        int closeCol = hoverClose ? -1096636 : -7035976;
        graphics.drawString(font, "X", closeX, closeY, closeCol, false);
        if (!ClientAccess.electricianOnDuty) {
            graphics.drawCenteredString(font, "Nu esti de serviciu ca electrician!", this.x + 140, this.y + 90 - 4, -65536);
            super.render(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        if (ClientAccess.electricianActiveMinigame == null || ClientAccess.electricianActiveMinigame.isEmpty()) {
            graphics.drawCenteredString(font, "Alege o sarcina pe Tableta de Lucru!", this.x + 140, this.y + 90 - 4, -4473925);
            super.render(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        boolean atLocation = this.isAtDestination();
        List<RequiredItem> items = this.getRequiredItems();
        int startY = this.y + 36;
        int cardH = 26;
        int itemWidth = 256;
        for (int i = 0; i < items.size(); ++i) {
            String statusStr = "";
            RequiredItem item = items.get(i);
            int itemX = this.x + 12;
            int itemY = startY + i * 30;
            int owned = this.countItemInInventory(item.item);
            boolean isAvailable = item.isAlwaysAvailable || atLocation;
            boolean canTake = owned == 0 && isAvailable;
            boolean hoveredCard = this.checkHover(itemX, itemY, itemWidth, cardH, mouseX, mouseY);
            int bg = hoveredCard ? 0x25FFFFFF : 0x10FFFFFF;
            int borderCol = 0x30FFFFFF;
            int textCol = -1;
            if (owned > 0) {
                bg = hoveredCard ? 537966977 : 269531521;
                borderCol = 1611708801;
                textCol = -13315175;
            } else if (!isAvailable) {
                bg = hoveredCard ? 552551492 : 284116036;
                borderCol = 1626293316;
                textCol = -7035976;
            } else if (hoveredCard) {
                borderCol = -16718337;
            }
            this.drawRoundedPanel(graphics, itemX, itemY, itemWidth, cardH, bg, borderCol);
            graphics.renderFakeItem(new ItemStack((ItemLike)item.item), itemX + 5, itemY + 5);
            graphics.drawString(font, item.displayName, itemX + 28, itemY + 9, textCol, false);
            String string = owned > 0 ? "Detinut" : (statusStr = !isAvailable ? "Locatie Blocata" : "Disponibil");
            int statusCol = owned > 0 ? -15681151 : (!isAvailable ? -1096636 : -1906448);
            graphics.drawString(font, statusStr, itemX + 125, itemY + 9, statusCol, false);
            int btnW = 45;
            int btnH = 16;
            int btnX = itemX + itemWidth - btnW - 5;
            int btnY = itemY + (cardH - btnH) / 2;
            if (owned > 0) {
                this.drawActionBtn(graphics, btnX, btnY, btnW, btnH, "Ok", -13418155, -12102295, -7035976);
                continue;
            }
            if (!isAvailable) {
                this.drawActionBtn(graphics, btnX, btnY, btnW, btnH, "Blocat", -13418155, -12102295, -7035976);
                continue;
            }
            boolean hoverBtn = this.checkHover(btnX, btnY, btnW, btnH, mouseX, mouseY);
            int btnBg = hoverBtn ? -16718337 : -14800326;
            int btnBorder = hoverBtn ? -1 : -16718337;
            int btnTxtCol = hoverBtn ? -14800326 : -16718337;
            this.drawActionBtn(graphics, btnX, btnY, btnW, btnH, "Ia", btnBg, btnBorder, btnTxtCol);
        }
        int bannerY = this.y + 148;
        if (!atLocation) {
            this.drawRoundedPanel(graphics, this.x + 12, bannerY, 256, 20, 368418315, 821403147);
            graphics.drawCenteredString(font, "Mergi la destinatie pentru a debloca componentele!", this.x + 140, bannerY + 6, -680437);
        } else {
            this.drawRoundedPanel(graphics, this.x + 12, bannerY, 256, 20, 353417601, 806402433);
            graphics.drawCenteredString(font, "Esti la destinatie. Componentele sunt active!", this.x + 140, bannerY + 6, -13315175);
        }
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawActionBtn(GuiGraphics g, int bx, int by, int bw, int bh, String text, int bg, int border, int textCol) {
        this.drawRoundedPanel(g, bx, by, bw, bh, bg, border);
        g.drawCenteredString(this.font, text, bx + bw / 2, by + (bh - 8) / 2, textCol);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int closeX = this.x + 280 - 20;
        int closeY = this.y + 14;
        if (this.checkHover(closeX - 2, closeY - 2, 12, 12, mouseX, mouseY)) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        if (ClientAccess.electricianOnDuty && ClientAccess.electricianActiveMinigame != null && !ClientAccess.electricianActiveMinigame.isEmpty()) {
            boolean atLocation = this.isAtDestination();
            List<RequiredItem> items = this.getRequiredItems();
            int startY = this.y + 36;
            int cardH = 26;
            int itemWidth = 256;
            for (int i = 0; i < items.size(); ++i) {
                RequiredItem item = items.get(i);
                int itemX = this.x + 12;
                int itemY = startY + i * 30;
                int owned = this.countItemInInventory(item.item);
                boolean isAvailable = item.isAlwaysAvailable || atLocation;
                boolean canTake = owned == 0 && isAvailable;
                int btnW = 45;
                int btnH = 16;
                int btnX = itemX + itemWidth - btnW - 5;
                int btnY = itemY + (cardH - btnH) / 2;
                if (!canTake || !this.checkHover(btnX, btnY, btnW, btnH, mouseX, mouseY)) continue;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestElectricianAction("TAKE_ITEM:" + item.packetName));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        graphics.fill(ox, oy, ox + ow, oy + 1, color);
        graphics.fill(ox, oy + oh - 1, ox + ow, oy + oh, color);
        graphics.fill(ox, oy + 1, ox + 1, oy + oh - 1, color);
        graphics.fill(ox + ow - 1, oy + 1, ox + ow, oy + oh - 1, color);
    }

    private void drawRoundedPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int fillColor, int borderColor) {
        graphics.fill(ox + 2, oy, ox + ow - 2, oy + oh, fillColor);
        graphics.fill(ox, oy + 2, ox + ow, oy + oh - 2, fillColor);
        graphics.fill(ox + 1, oy + 1, ox + ow - 1, oy + oh - 1, fillColor);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    private void drawRoundedGradientPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int colorFrom, int colorTo, int borderColor) {
        graphics.fillGradient(ox + 2, oy, ox + ow - 2, oy + 1, colorFrom, colorFrom);
        graphics.fillGradient(ox + 1, oy + 1, ox + ow - 1, oy + 2, colorFrom, colorFrom);
        graphics.fillGradient(ox, oy + 2, ox + ow, oy + oh - 2, colorFrom, colorTo);
        graphics.fillGradient(ox + 1, oy + oh - 2, ox + ow - 1, oy + oh - 1, colorTo, colorTo);
        graphics.fillGradient(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, colorTo, colorTo);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static class RequiredItem {
        final String displayName;
        final String packetName;
        final Item item;
        final boolean isAlwaysAvailable;

        RequiredItem(String displayName, String packetName, Item item, boolean isAlwaysAvailable) {
            this.displayName = displayName;
            this.packetName = packetName;
            this.item = item;
            this.isAlwaysAvailable = isAlwaysAvailable;
        }
    }
}
