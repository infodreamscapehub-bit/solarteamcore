package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanMenu;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanTier;

@OnlyIn(value=Dist.CLIENT)
public class GhiozdanScreen
extends AbstractContainerScreen<GhiozdanMenu> {
    private static final float ANIMATION_STEP = 0.25f;
    private final GhiozdanTier tier;
    private boolean leftOpen = false;
    private boolean rightOpen = false;
    private float leftAnimProgress = 0.0f;
    private float rightAnimProgress = 0.0f;
    private float previousLeftAnimProgress = 0.0f;
    private float previousRightAnimProgress = 0.0f;
    private float renderedLeftAnimProgress = 0.0f;
    private float renderedRightAnimProgress = 0.0f;

    public GhiozdanScreen(GhiozdanMenu menu, Inventory playerInventory, Component title) {
        super((AbstractContainerMenu)menu, playerInventory, title);
        this.tier = menu.getTier() != null ? menu.getTier() : GhiozdanTier.LARGE;
        this.imageWidth = this.tier.getScreenWidth();
        this.imageHeight = this.tier.guiHeight;
        this.inventoryLabelY = this.tier.getInvY() + 3;
    }

    protected void containerTick() {
        super.containerTick();
        this.previousLeftAnimProgress = this.leftAnimProgress;
        this.previousRightAnimProgress = this.rightAnimProgress;
        this.leftAnimProgress = Mth.approach((float)this.leftAnimProgress, (float)(this.leftOpen ? 1.0f : 0.0f), (float)0.25f);
        this.rightAnimProgress = Mth.approach((float)this.rightAnimProgress, (float)(this.rightOpen ? 1.0f : 0.0f), (float)0.25f);
        ((GhiozdanMenu)this.menu).setLeftSideSlotsActive(this.isLeftVanillaActive());
        ((GhiozdanMenu)this.menu).setRightSideSlotsActive(this.isRightVanillaActive());
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderedLeftAnimProgress = Mth.lerp((float)partialTicks, (float)this.previousLeftAnimProgress, (float)this.leftAnimProgress);
        this.renderedRightAnimProgress = Mth.lerp((float)partialTicks, (float)this.previousRightAnimProgress, (float)this.rightAnimProgress);
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        int sideY = guiTop + this.tier.getSideY();
        if (this.tier.leftSideSlots > 0 && this.renderedLeftAnimProgress > 0.0f) {
            int leftW = this.tier.getSidePanelWidth(this.tier.leftSideSlots);
            int animLeftX = guiLeft + this.tier.getLeftSidePanelX(this.renderedLeftAnimProgress);
            if (GhiozdanScreen.isInside(mouseX, mouseY, animLeftX, sideY, leftW, 44)) {
                return false;
            }
        }
        if (this.tier.rightSideSlots > 0 && this.renderedRightAnimProgress > 0.0f) {
            int rightW = this.tier.getSidePanelWidth(this.tier.rightSideSlots);
            int animRightX = guiLeft + this.tier.getRightSidePanelX(this.renderedRightAnimProgress);
            if (GhiozdanScreen.isInside(mouseX, mouseY, animRightX, sideY, rightW, 44)) {
                return false;
            }
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= (double)x && mouseX < (double)(x + width) && mouseY >= (double)y && mouseY < (double)(y + height);
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int startMainX = this.tier.getMainPanelX() + (this.tier.guiWidth - 162) / 2;
        this.drawCenteredString(graphics, "BUZUNAR PRINCIPAL", startMainX, 4, 162, -8351584);
        if (this.tier.frontRows > 0) {
            int mainH = this.tier.mainRows * 18 + 8;
            int frontHeaderY = 14 + mainH + 2;
            this.drawCenteredString(graphics, "BUZUNAR FRONTAL", startMainX, frontHeaderY, 162, -2056080);
        }
        int invY = this.tier.getInvY();
        this.drawCenteredString(graphics, this.playerInventoryTitle.getString(), startMainX, invY + 3, 162, -8347456);
    }

    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int slotY;
        int slotX;
        int c;
        int r;
        int c2;
        int r2;
        int screenX = (this.width - this.imageWidth) / 2;
        int startY = (this.height - this.imageHeight) / 2;
        int mainX = screenX + this.tier.getMainPanelX();
        int startMainX = mainX + (this.tier.guiWidth - 162) / 2;
        String topTitle = this.tier.displayName + " - " + this.tier.totalContainerSlots + "x";
        int titleW = this.font.width(topTitle) + 24;
        int cardX = mainX + (this.tier.guiWidth - titleW) / 2;
        int cardY = startY - 14;
        this.drawRoundedPanel(graphics, cardX, cardY, titleW, 16, -15066076, -11643541);
        this.drawCenteredString(graphics, topTitle, cardX, cardY + 4, titleW, -10496);
        int mainY = startY + 14;
        int sideY = startY + this.tier.getSideY();
        if (this.tier.leftSideSlots > 0) {
            int leftW = this.tier.getSidePanelWidth(this.tier.leftSideSlots);
            int animLeftX = screenX + this.tier.getLeftSidePanelX(this.renderedLeftAnimProgress);
            this.drawRoundedPanel(graphics, animLeftX, sideY, leftW, 44, -15326940, -13941686);
            if (this.renderedLeftAnimProgress > 0.05f) {
                if (this.tier.leftSideSlots == 2) {
                    for (r2 = 0; r2 < 2; ++r2) {
                        this.drawRoundedSlot(graphics, animLeftX + 4, sideY + 4 + r2 * 18, -15854056, -14403008);
                    }
                } else {
                    for (r2 = 0; r2 < 2; ++r2) {
                        for (c2 = 0; c2 < 2; ++c2) {
                            this.drawRoundedSlot(graphics, animLeftX + 4 + c2 * 18, sideY + 4 + r2 * 18, -15854056, -14403008);
                        }
                    }
                }
            }
        }
        if (this.tier.rightSideSlots > 0) {
            int rightW = this.tier.getSidePanelWidth(this.tier.rightSideSlots);
            int animRightX = screenX + this.tier.getRightSidePanelX(this.renderedRightAnimProgress);
            this.drawRoundedPanel(graphics, animRightX, sideY, rightW, 44, -15326940, -13941686);
            if (this.renderedRightAnimProgress > 0.05f) {
                if (this.tier.rightSideSlots == 2) {
                    for (r2 = 0; r2 < 2; ++r2) {
                        this.drawRoundedSlot(graphics, animRightX + 4, sideY + 4 + r2 * 18, -15854056, -14403008);
                    }
                } else {
                    for (r2 = 0; r2 < 2; ++r2) {
                        for (c2 = 0; c2 < 2; ++c2) {
                            this.drawRoundedSlot(graphics, animRightX + 4 + c2 * 18, sideY + 4 + r2 * 18, -15854056, -14403008);
                        }
                    }
                }
            }
        }
        this.renderAnimatedSideItems(graphics, ((GhiozdanMenu)this.menu).getLeftPocketSlots(), this.renderedLeftAnimProgress, this.isLeftVanillaActive(), true, screenX, mainX, startY, sideY);
        this.renderAnimatedSideItems(graphics, ((GhiozdanMenu)this.menu).getRightPocketSlots(), this.renderedRightAnimProgress, this.isRightVanillaActive(), false, screenX, mainX, startY, sideY);
        this.drawSideToggleButtons(graphics, mainX, sideY, mouseX, mouseY);
        this.drawRoundedPanel(graphics, mainX, startY, this.tier.guiWidth, this.imageHeight, -15461093, -12697004);
        int mainH = this.tier.mainRows * 18 + 8;
        this.drawRoundedPanel(graphics, startMainX - 4, mainY, 170, mainH, -14934746, -13486522);
        for (int r3 = 0; r3 < this.tier.mainRows; ++r3) {
            for (int c3 = 0; c3 < 9; ++c3) {
                int slotX2 = startMainX + c3 * 18;
                int slotY2 = mainY + 4 + r3 * 18;
                this.drawRoundedSlot(graphics, slotX2, slotY2, -15724524, -13750724);
            }
        }
        if (this.tier.frontRows > 0) {
            int frontY = mainY + mainH + 12;
            int frontH = this.tier.frontRows * 18 + 8;
            this.drawRoundedPanel(graphics, startMainX - 4, frontY, 170, frontH, -14410730, -11716565);
            for (r = 0; r < this.tier.frontRows; ++r) {
                for (c = 0; c < 9; ++c) {
                    slotX = startMainX + c * 18;
                    slotY = frontY + 4 + r * 18;
                    this.drawRoundedSlot(graphics, slotX, slotY, -15199730, -11914203);
                }
            }
        }
        int invY = startY + this.tier.getInvY();
        int invH = 96;
        this.drawRoundedPanel(graphics, startMainX - 4, invY, 170, invH, -15197662, -14013124);
        this.drawRoundedPanel(graphics, startMainX - 2, invY + 2, 166, 11, -14539730, -13289142);
        for (r = 0; r < 3; ++r) {
            for (c = 0; c < 9; ++c) {
                slotX = startMainX + c * 18;
                slotY = invY + 15 + r * 18;
                this.drawRoundedSlot(graphics, slotX, slotY, -15724266, -14013126);
            }
        }
        c2 = 0;
        while (c2 < 9) {
            int slotX3 = startMainX + c2 * 18;
            int slotY3 = invY + 73;
            this.drawRoundedSlot(graphics, slotX3, slotY3, -15855852, -13223092);
            ++c2;
        }
        return;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void renderAnimatedSideItems(GuiGraphics graphics, Iterable<? extends Slot> slots, float progress, boolean vanillaActive, boolean left, int screenX, int mainX, int startY, int sideY) {
        if (progress <= 0.0f || vanillaActive) {
            return;
        }
        int currentPanelX = left ? this.tier.getLeftSidePanelX(progress) : this.tier.getRightSidePanelX(progress);
        int finalPanelX = left ? this.tier.getLeftSidePanelX(1.0f) : this.tier.getRightSidePanelX(1.0f);
        int offsetX = currentPanelX - finalPanelX;
        int clipLeft = left ? screenX : mainX + this.tier.guiWidth;
        int clipRight = left ? mainX : screenX + this.imageWidth;
        graphics.enableScissor(clipLeft, sideY, clipRight, sideY + 44);
        try {
            for (Slot slot : slots) {
                ItemStack stack = slot.getItem();
                if (stack.isEmpty()) continue;
                int itemX = screenX + slot.x + offsetX;
                int itemY = startY + slot.y;
                graphics.renderItem(stack, itemX, itemY, slot.index);
                graphics.renderItemDecorations(this.font, stack, itemX, itemY);
            }
        }
        finally {
            graphics.disableScissor();
        }
    }

    private boolean isLeftVanillaActive() {
        return this.leftOpen && this.previousLeftAnimProgress >= 1.0f && this.leftAnimProgress >= 1.0f;
    }

    private boolean isRightVanillaActive() {
        return this.rightOpen && this.previousRightAnimProgress >= 1.0f && this.rightAnimProgress >= 1.0f;
    }

    private void drawSideToggleButtons(GuiGraphics graphics, int startX, int sideY, int mouseX, int mouseY) {
        int arrowColor;
        boolean pointingLeft;
        int border;
        boolean hovered;
        int btnW = 8;
        int btnH = 18;
        if (this.tier.leftSideSlots > 0) {
            int leftBtnX = (int)((float)(startX - 8) - 43.0f * this.renderedLeftAnimProgress);
            int leftBtnY = sideY + 13;
            hovered = mouseX >= leftBtnX && mouseX <= leftBtnX + btnW && mouseY >= leftBtnY && mouseY <= leftBtnY + btnH;
            border = hovered ? -13058568 : -13941686;
            this.drawRoundedPanel(graphics, leftBtnX, leftBtnY, btnW, btnH, -15326940, border);
            pointingLeft = !this.leftOpen;
            arrowColor = hovered ? -1 : -9387835;
            this.drawCustomArrow(graphics, leftBtnX + 2, leftBtnY + 5, pointingLeft, arrowColor);
        }
        if (this.tier.rightSideSlots > 0) {
            int rightBtnX = (int)((float)(startX + this.tier.guiWidth) + 43.0f * this.renderedRightAnimProgress);
            int rightBtnY = sideY + 13;
            hovered = mouseX >= rightBtnX && mouseX <= rightBtnX + btnW && mouseY >= rightBtnY && mouseY <= rightBtnY + btnH;
            border = hovered ? -13058568 : -13941686;
            this.drawRoundedPanel(graphics, rightBtnX, rightBtnY, btnW, btnH, -15326940, border);
            pointingLeft = this.rightOpen;
            arrowColor = hovered ? -1 : -9387835;
            this.drawCustomArrow(graphics, rightBtnX + 2, rightBtnY + 5, pointingLeft, arrowColor);
        }
    }

    private void drawCustomArrow(GuiGraphics graphics, int x, int y, boolean pointingLeft, int color) {
        if (pointingLeft) {
            graphics.fill(x + 3, y, x + 4, y + 7, color);
            graphics.fill(x + 2, y + 1, x + 3, y + 6, color);
            graphics.fill(x + 1, y + 2, x + 2, y + 5, color);
            graphics.fill(x, y + 3, x + 1, y + 4, color);
        } else {
            graphics.fill(x, y, x + 1, y + 7, color);
            graphics.fill(x + 1, y + 1, x + 2, y + 6, color);
            graphics.fill(x + 2, y + 2, x + 3, y + 5, color);
            graphics.fill(x + 3, y + 3, x + 4, y + 4, color);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int screenX = (this.width - this.imageWidth) / 2;
        int startX = screenX + this.tier.getMainPanelX();
        int startY = (this.height - this.imageHeight) / 2;
        int sideY = startY + this.tier.getSideY();
        int btnW = 8;
        int btnH = 18;
        if (this.tier.leftSideSlots > 0) {
            int leftBtnX = (int)((float)(startX - 8) - 43.0f * this.renderedLeftAnimProgress);
            int leftBtnY = sideY + 13;
            if (mouseX >= (double)leftBtnX && mouseX <= (double)(leftBtnX + btnW) && mouseY >= (double)leftBtnY && mouseY <= (double)(leftBtnY + btnH)) {
                this.leftOpen = !this.leftOpen;
                ((GhiozdanMenu)this.menu).setLeftSideSlotsActive(false);
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                return true;
            }
        }
        if (this.tier.rightSideSlots > 0) {
            int rightBtnX = (int)((float)(startX + this.tier.guiWidth) + 43.0f * this.renderedRightAnimProgress);
            int rightBtnY = sideY + 13;
            if (mouseX >= (double)rightBtnX && mouseX <= (double)(rightBtnX + btnW) && mouseY >= (double)rightBtnY && mouseY <= (double)(rightBtnY + btnH)) {
                this.rightOpen = !this.rightOpen;
                ((GhiozdanMenu)this.menu).setRightSideSlotsActive(false);
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawCenteredString(GuiGraphics graphics, String text, int startX, int startY, int panelWidth, int color) {
        int textWidth = this.font.width(text);
        int textX = startX + (panelWidth - textWidth) / 2;
        graphics.drawString(this.font, text, textX, startY, color, false);
    }

    private void drawRoundedPanel(GuiGraphics graphics, int x, int y, int width, int height, int fillColor, int borderColor) {
        graphics.fill(x + 2, y, x + width - 2, y + height, fillColor);
        graphics.fill(x, y + 2, x + width, y + height - 2, fillColor);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fillColor);
        graphics.fill(x + 2, y, x + width - 2, y + 1, borderColor);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, borderColor);
        graphics.fill(x, y + 2, x + 1, y + height - 2, borderColor);
        graphics.fill(x + width - 1, y + 2, x + width, y + height - 2, borderColor);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, borderColor);
        graphics.fill(x + width - 2, y + 1, x + width - 1, y + 2, borderColor);
        graphics.fill(x + 1, y + height - 2, x + 2, y + height - 1, borderColor);
        graphics.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, borderColor);
    }

    private void drawRoundedSlot(GuiGraphics graphics, int x, int y, int fillColor, int borderColor) {
        graphics.fill(x + 1, y, x + 17, y + 18, fillColor);
        graphics.fill(x, y + 1, x + 18, y + 17, fillColor);
        graphics.fill(x + 1, y, x + 17, y + 1, borderColor);
        graphics.fill(x + 1, y + 17, x + 17, y + 18, borderColor);
        graphics.fill(x, y + 1, x + 1, y + 17, borderColor);
        graphics.fill(x + 17, y + 1, x + 18, y + 17, borderColor);
    }
}
