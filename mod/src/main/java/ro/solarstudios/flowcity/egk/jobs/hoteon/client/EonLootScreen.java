package ro.solarstudios.flowcity.egk.jobs.hoteon.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.SetLootPacket;

public class EonLootScreen
extends Screen {
    private static final int GUI_WIDTH = 360;
    private static final int GUI_HEIGHT = 220;
    private static final float TARGET_PROPORTION = 0.8f;
    private int x;
    private int y;
    private final List<ItemStack> customLoots = new ArrayList<ItemStack>();
    private ItemStack selectedStack = ItemStack.EMPTY;

    public EonLootScreen(List<ItemStack> currentLoots) {
        super((Component)Component.literal((String)"E.ON Loot Configuration Panel"));
        for (int i = 0; i < 5; ++i) {
            if (i < currentLoots.size()) {
                this.customLoots.add(currentLoots.get(i).copy());
                continue;
            }
            this.customLoots.add(ItemStack.EMPTY);
        }
    }

    protected float getScale() {
        if (this.minecraft == null) {
            return 1.0f;
        }
        long windowWidth = this.minecraft.getWindow().getWidth();
        double guiScale = this.minecraft.getWindow().getGuiScale();
        float physicalTarget = (float)windowWidth * 0.8f;
        return physicalTarget / (360.0f * (float)guiScale);
    }

    protected void init() {
        super.init();
        float scale = this.getScale();
        int scaledW = (int)((float)this.width / scale);
        int scaledH = (int)((float)this.height / scale);
        this.x = (scaledW - 360) / 2;
        this.y = (scaledH - 220) / 2;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.playSound(null, this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
    }

    private void renderOutline(GuiGraphics graphics, int x1, int y1, int w, int h, int color) {
        graphics.fill(x1, y1, x1 + w, y1 + 1, color);
        graphics.fill(x1, y1 + h - 1, x1 + w, y1 + h, color);
        graphics.fill(x1, y1, x1 + 1, y1 + h, color);
        graphics.fill(x1 + w - 1, y1, x1 + w, y1 + h, color);
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int slotY;
        int slotIndex;
        int col;
        int slotY2;
        int slotX;
        int col2;
        int row;
        ItemStack stack;
        this.renderBackground(guiGraphics);
        float scale = this.getScale();
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.fillGradient(this.x, this.y, this.x + 360, this.y + 220, -435154410, -436075771);
        this.renderOutline(guiGraphics, this.x, this.y, 360, 220, -16723201);
        this.drawScaledString(guiGraphics, "[E.ON] CONFIGURARE LOOT JAFASE", this.x + 10, this.y + 8, 0.75f, -16723201, false);
        int[] targetX = new int[]{40, 105, 170, 235, 300};
        String[] slotNames = new String[]{"WIRE (GUI 1)", "CPU (GUI 2)", "HDD (GUI 3)", "COIL (GUI 4)", "BATTERY (GUI 5)"};
        for (int i = 0; i < 5; ++i) {
            int slotX2 = this.x + targetX[i];
            int slotY3 = this.y + 40;
            boolean hover = mx >= slotX2 && mx < slotX2 + 24 && my >= slotY3 && my < slotY3 + 24;
            guiGraphics.fill(slotX2, slotY3, slotX2 + 24, slotY3 + 24, hover ? 0x40FFFFFF : 0x1AFFFFFF);
            this.renderOutline(guiGraphics, slotX2, slotY3, 24, 24, -16723201);
            stack = this.customLoots.get(i);
            if (!stack.isEmpty()) {
                guiGraphics.renderFakeItem(stack, slotX2 + 4, slotY3 + 4);
                guiGraphics.renderItemDecorations(this.font, stack, slotX2 + 4, slotY3 + 4);
            } else {
                this.drawScaledString(guiGraphics, "DEF", slotX2 + 12, slotY3 + 8, 0.75f, 0x40FFFFFF, true);
            }
            this.drawScaledString(guiGraphics, slotNames[i], slotX2 + 12, slotY3 + 28, 0.7f, -7629666, true);
        }
        guiGraphics.fill(this.x + 10, this.y + 90, this.x + 360 - 10, this.y + 91, 0x30FFFFFF);
        this.drawScaledString(guiGraphics, "INVENTAR JUCATOR", this.x + 180, this.y + 95, 0.8f, -1, true);
        Inventory inv = this.minecraft.player.getInventory();
        for (row = 0; row < 3; ++row) {
            for (col2 = 0; col2 < 9; ++col2) {
                int slotIndex2 = 9 + row * 9 + col2;
                stack = inv.getItem(slotIndex2);
                slotX = this.x + 90 + col2 * 20;
                slotY2 = this.y + 110 + row * 20;
                boolean hover = mx >= slotX && mx < slotX + 18 && my >= slotY2 && my < slotY2 + 18;
                guiGraphics.fill(slotX, slotY2, slotX + 18, slotY2 + 18, hover ? 0x40FFFFFF : 0x1AFFFFFF);
                this.renderOutline(guiGraphics, slotX, slotY2, 18, 18, 0x40FFFFFF);
                if (stack.isEmpty()) continue;
                guiGraphics.renderFakeItem(stack, slotX + 1, slotY2 + 1);
                guiGraphics.renderItemDecorations(this.font, stack, slotX + 1, slotY2 + 1);
            }
        }
        for (col = 0; col < 9; ++col) {
            slotIndex = col;
            ItemStack stack2 = inv.getItem(slotIndex);
            int slotX3 = this.x + 90 + col * 20;
            slotY = this.y + 175;
            boolean hover = mx >= slotX3 && mx < slotX3 + 18 && my >= slotY && my < slotY + 18;
            guiGraphics.fill(slotX3, slotY, slotX3 + 18, slotY + 18, hover ? 0x40FFFFFF : 0x1AFFFFFF);
            this.renderOutline(guiGraphics, slotX3, slotY, 18, 18, 0x40FFFFFF);
            if (stack2.isEmpty()) continue;
            guiGraphics.renderFakeItem(stack2, slotX3 + 1, slotY + 1);
            guiGraphics.renderItemDecorations(this.font, stack2, slotX3 + 1, slotY + 1);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (this.selectedStack.isEmpty()) {
            for (int i = 0; i < 5; ++i) {
                ItemStack stack3;
                int slotX4 = this.x + targetX[i];
                int slotY4 = this.y + 40;
                if (mx < slotX4 || mx >= slotX4 + 24 || my < slotY4 || my >= slotY4 + 24 || (stack3 = this.customLoots.get(i)).isEmpty()) continue;
                guiGraphics.renderTooltip(this.font, stack3, mouseX, mouseY);
            }
            for (row = 0; row < 3; ++row) {
                for (col2 = 0; col2 < 9; ++col2) {
                    int slotIndex3 = 9 + row * 9 + col2;
                    ItemStack stack4 = inv.getItem(slotIndex3);
                    slotX = this.x + 90 + col2 * 20;
                    slotY2 = this.y + 110 + row * 20;
                    if (mx < slotX || mx >= slotX + 18 || my < slotY2 || my >= slotY2 + 18 || stack4.isEmpty()) continue;
                    guiGraphics.renderTooltip(this.font, stack4, mouseX, mouseY);
                }
            }
            for (col = 0; col < 9; ++col) {
                slotIndex = col;
                ItemStack stack5 = inv.getItem(slotIndex);
                int slotX5 = this.x + 90 + col * 20;
                slotY = this.y + 175;
                if (mx < slotX5 || mx >= slotX5 + 18 || my < slotY || my >= slotY + 18 || stack5.isEmpty()) continue;
                guiGraphics.renderTooltip(this.font, stack5, mouseX, mouseY);
            }
        } else {
            guiGraphics.renderFakeItem(this.selectedStack, mouseX - 8, mouseY - 8);
            guiGraphics.renderItemDecorations(this.font, this.selectedStack, mouseX - 8, mouseY - 8);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int slotY;
        int slotX;
        float scale = this.getScale();
        int mx = (int)(mouseX / (double)scale);
        int my = (int)(mouseY / (double)scale);
        Inventory inv = this.minecraft.player.getInventory();
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                int slotIndex = 9 + row * 9 + col;
                int slotX2 = this.x + 90 + col * 20;
                int slotY2 = this.y + 110 + row * 20;
                if (mx < slotX2 || mx >= slotX2 + 18 || my < slotY2 || my >= slotY2 + 18) continue;
                ItemStack clicked = inv.getItem(slotIndex);
                if (!clicked.isEmpty()) {
                    this.playClickSound();
                    this.selectedStack = clicked.copy();
                } else {
                    this.selectedStack = ItemStack.EMPTY;
                }
                return true;
            }
        }
        for (int col = 0; col < 9; ++col) {
            int slotIndex = col;
            slotX = this.x + 90 + col * 20;
            slotY = this.y + 175;
            if (mx < slotX || mx >= slotX + 18 || my < slotY || my >= slotY + 18) continue;
            ItemStack clicked = inv.getItem(slotIndex);
            if (!clicked.isEmpty()) {
                this.playClickSound();
                this.selectedStack = clicked.copy();
            } else {
                this.selectedStack = ItemStack.EMPTY;
            }
            return true;
        }
        int[] targetX = new int[]{40, 105, 170, 235, 300};
        for (int i = 0; i < 5; ++i) {
            slotX = this.x + targetX[i];
            slotY = this.y + 40;
            if (mx < slotX || mx >= slotX + 24 || my < slotY || my >= slotY + 24) continue;
            this.playClickSound();
            this.customLoots.set(i, this.selectedStack.copy());
            ModMessages.sendToServer(new SetLootPacket(i, this.selectedStack));
            this.selectedStack = ItemStack.EMPTY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawScaledString(GuiGraphics graphics, String text, int xCoord, int yCoord, float scale, int color, boolean centered) {
        graphics.pose().pushPose();
        graphics.pose().translate((float)xCoord, (float)yCoord, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        if (centered) {
            graphics.drawCenteredString(this.font, text, 0, 0, color);
        } else {
            graphics.drawString(this.font, text, 0, 0, color, false);
        }
        graphics.pose().popPose();
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey((int)keyCode, (int)scanCode))) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
