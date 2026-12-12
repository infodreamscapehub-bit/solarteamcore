package ro.solarstudios.flowcity.fvehicle.client.screen;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.compat.GarageUiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.fvehicle.compat.EgkUiRenderer;

@OnlyIn(value=Dist.CLIENT)
public class StorageScreen
extends AbstractContainerScreen<StorageContainer> {
    private static final int PANEL_WIDTH = 194;
    private final int inventoryRows;
    private Entity storageEntity = null;
    private long lastLockClickTime = 0L;

    public StorageScreen(StorageContainer container, Inventory playerInventory, Component title) {
        super((AbstractContainerMenu)container, playerInventory, title);
        this.inventoryRows = container.getNumRows();
        this.imageWidth = 194;
        this.imageHeight = 150 + this.inventoryRows * 18;
        IStorage iStorage = container.getStorageInventory();
        if (iStorage instanceof Entity) {
            Entity entity;
            this.storageEntity = entity = (Entity)iStorage;
        }
    }

    public void render(GuiGraphics matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        this.renderTooltip(matrixStack, mouseX, mouseY);
        if (!this.isAmbulanceCabinet() && this.isLockHovered(mouseX, mouseY)) {
            boolean isLocked = ((StorageContainer)this.menu).isTrunkLocked();
            matrixStack.renderTooltip(this.font, (Component)Component.literal((String)(isLocked ? "Portbagaj: Incuiat (Click pentru a descuia)" : "Portbagaj: Descuiat (Click pentru a incuia)")), mouseX, mouseY);
        } else if (this.isCloseHovered(mouseX, mouseY)) {
            matrixStack.renderTooltip(this.font, (Component)Component.literal((String)"Inchide"), mouseX, mouseY);
        } else {
            int closeBtnX = this.leftPos + 194 - 8 - 14;
            int rightAnchorX = this.isAmbulanceCabinet() ? closeBtnX : closeBtnX - 16;
            String capacityText = this.inventoryRows * 9 + " Sloturi";
            int badgeW = Math.round((float)this.font.width(capacityText) * 0.8f) + 8;
            int badgeX = rightAnchorX - 4 - badgeW;
            int badgeY = this.topPos + 8;
            if (mouseX >= badgeX && mouseX <= badgeX + badgeW && mouseY >= badgeY && mouseY <= badgeY + 14) {
                String prefix = this.isAmbulanceCabinet() ? "Capacitate Sertare: " : "Capacitate Portbagaj: ";
                matrixStack.renderTooltip(this.font, (Component)Component.literal((String)(prefix + this.inventoryRows * 9 + " sloturi")), mouseX, mouseY);
            }
        }
    }

    protected void renderLabels(GuiGraphics matrixStack, int mouseX, int mouseY) {
    }

    protected void renderBg(GuiGraphics matrixStack, float partialTicks, int mouseX, int mouseY) {
        int rawNameW;
        float scale;
        String displayTitle;
        int maxCharW;
        int panelX = this.leftPos;
        int panelY = this.topPos;
        int panelW = 194;
        int panelH = this.imageHeight;
        EgkUiRenderer.drawShadow((GuiGraphics)matrixStack, (int)panelX, (int)panelY, (int)panelW, (int)panelH);
        EgkUiRenderer.drawPanel((GuiGraphics)matrixStack, (int)panelX, (int)panelY, (int)panelW, (int)panelH, (int)8, (int)-183693033, (int)0x2AFFFFFF);
        EgkUiRenderer.drawTopHighlight((GuiGraphics)matrixStack, (int)panelX, (int)panelY, (int)panelW, (int)8);
        GarageUiHelper.drawHorizontalGradient((GuiGraphics)matrixStack, (int)(panelX + 12), (int)(panelY + 1), (int)(panelW - 24), (int)1, (int)3718648, (int)-2009547272);
        int closeBtnX = panelX + panelW - 8 - 14;
        int closeBtnY = panelY + 8;
        int closeBtnSize = 14;
        boolean closeHovered = this.isCloseHovered(mouseX, mouseY);
        int closeBg = closeHovered ? 1626293316 : 0x1AFFFFFF;
        int closeBorder = closeHovered ? -1096636 : 0x28FFFFFF;
        EgkUiRenderer.drawPanel((GuiGraphics)matrixStack, (int)closeBtnX, (int)closeBtnY, (int)closeBtnSize, (int)closeBtnSize, (int)3, (int)closeBg, (int)closeBorder);
        matrixStack.drawString(this.font, "x", closeBtnX + 4, closeBtnY + 2, closeHovered ? -1 : -7035976, false);
        int lockBtnX = closeBtnX - 16;
        if (!this.isAmbulanceCabinet()) {
            int lockBtnY = panelY + 8;
            int lockBtnSize = 14;
            boolean lockHovered = this.isLockHovered(mouseX, mouseY);
            boolean isLocked = ((StorageContainer)this.menu).isTrunkLocked();
            GarageUiHelper.drawTrunkLockIcon((GuiGraphics)matrixStack, (int)lockBtnX, (int)lockBtnY, (int)lockBtnSize, (int)lockBtnSize, (boolean)isLocked, (boolean)lockHovered);
        }
        int rightAnchorX = this.isAmbulanceCabinet() ? closeBtnX : lockBtnX;
        String capacityText = this.inventoryRows * 9 + " Sloturi";
        int badgeTextW = Math.round((float)this.font.width(capacityText) * 0.8f);
        int badgeW = badgeTextW + 8;
        int badgeH = 14;
        int badgeX = rightAnchorX - 4 - badgeW;
        int badgeY = panelY + 8;
        EgkUiRenderer.drawPill((GuiGraphics)matrixStack, (int)badgeX, (int)badgeY, (int)badgeW, (int)badgeH, (int)572401979, (int)859356664);
        EgkUiRenderer.drawScaledText((GuiGraphics)matrixStack, (Font)this.font, (String)capacityText, (float)(badgeX + 4), (float)(badgeY + 4), (int)-10169601, (float)0.8f);
        int iconX = panelX + 9;
        int iconY = panelY + 9;
        this.drawTrunkIcon(matrixStack, iconX, iconY);
        String rawTitle = this.title.getString();
        String vehicleName = rawTitle.replaceFirst("^(?i)(trunk|portbagaj|sertare)\\s*-\\s*", "");
        if (vehicleName.isEmpty()) {
            vehicleName = rawTitle;
        }
        String plate = "";
        if (this.storageEntity != null) {
            plate = this.storageEntity.getPersistentData().getString("LicensePlate");
        }
        int titleX = iconX + 16;
        int availableTitleW = Math.max(30, badgeX - titleX - 4);
        if (!plate.isEmpty()) {
            rawNameW = this.font.width(vehicleName);
            scale = 1.0f;
            if (rawNameW > availableTitleW) {
                scale = (float)availableTitleW / (float)rawNameW;
            }
            displayTitle = vehicleName;
            if (scale < 0.7f) {
                scale = 0.7f;
                maxCharW = (int)((float)availableTitleW / scale);
                displayTitle = EgkUiRenderer.trimToWidth((Font)this.font, (String)vehicleName, (int)maxCharW);
            }
            EgkUiRenderer.drawScaledText((GuiGraphics)matrixStack, (Font)this.font, (String)displayTitle, (float)titleX, (float)(panelY + 6), (int)-1, (float)scale);
            this.drawMiniPlate(matrixStack, titleX, panelY + 17, plate);
        } else {
            EgkUiRenderer.drawScaledText((GuiGraphics)matrixStack, (Font)this.font, (String)(this.isAmbulanceCabinet() ? "SERTARE" : "PORTBAGAJ"), (float)titleX, (float)(panelY + 6), (int)-13058568, (float)0.7f);
            rawNameW = this.font.width(vehicleName);
            scale = 1.0f;
            if (rawNameW > availableTitleW) {
                scale = (float)availableTitleW / (float)rawNameW;
            }
            displayTitle = vehicleName;
            if (scale < 0.7f) {
                scale = 0.7f;
                maxCharW = (int)((float)availableTitleW / scale);
                displayTitle = EgkUiRenderer.trimToWidth((Font)this.font, (String)vehicleName, (int)maxCharW);
            }
            EgkUiRenderer.drawScaledText((GuiGraphics)matrixStack, (Font)this.font, (String)displayTitle, (float)titleX, (float)(panelY + 16), (int)-1, (float)scale);
        }
        int trunkTrayX = panelX + 10;
        int trunkTrayY = panelY + 29;
        int trunkTrayW = 174;
        int trunkTrayH = this.inventoryRows * 18 + 10;
        EgkUiRenderer.drawPanel((GuiGraphics)matrixStack, (int)trunkTrayX, (int)trunkTrayY, (int)trunkTrayW, (int)trunkTrayH, (int)5, (int)1426590223, (int)0x1AFFFFFF);
        int r = 0;
        while (true) {
            if (r >= this.inventoryRows) break;
            for (int c = 0; c < 9; ++c) {
                int slotX = panelX + 17 + c * 18;
                int slotY = panelY + 35 + r * 18;
                boolean isHovered = mouseX >= slotX - 1 && mouseX < slotX + 17 && mouseY >= slotY - 1 && mouseY < slotY + 17;
                this.drawModernSlot(matrixStack, slotX - 1, slotY - 1, false, isHovered);
            }
            ++r;
        }
        int dividerY = trunkTrayY + trunkTrayH + 4;
        EgkUiRenderer.drawScaledText((GuiGraphics)matrixStack, (Font)this.font, (String)"INVENTAR JUCATOR", (float)(panelX + 12), (float)(dividerY + 3), (int)-7171426, (float)0.75f);
        int labelWidth = Math.round((float)this.font.width("INVENTAR JUCATOR") * 0.75f);
        matrixStack.fill(panelX + 14 + labelWidth, dividerY + 6, panelX + panelW - 12, dividerY + 7, 0x1AFFFFFF);
        int playerTrayX = panelX + 10;
        int playerTrayY = panelY + 110 + (this.inventoryRows - 3) * 18;
        int playerTrayW = 174;
        int playerTrayH = 86;
        EgkUiRenderer.drawPanel((GuiGraphics)matrixStack, (int)playerTrayX, (int)playerTrayY, (int)playerTrayW, (int)playerTrayH, (int)5, (int)1426590223, (int)0x1AFFFFFF);
        int playerStartY = playerTrayY + 6;
        int r2 = 0;
        while (true) {
            if (r2 >= 3) break;
            for (int c = 0; c < 9; ++c) {
                int slotX = panelX + 17 + c * 18;
                int slotY = playerStartY + r2 * 18;
                boolean isHovered = mouseX >= slotX - 1 && mouseX < slotX + 17 && mouseY >= slotY - 1 && mouseY < slotY + 17;
                this.drawModernSlot(matrixStack, slotX - 1, slotY - 1, false, isHovered);
            }
            ++r2;
        }
        int hotbarSepY = playerStartY + 54 + 2;
        matrixStack.fill(panelX + 17, hotbarSepY, panelX + 177, hotbarSepY + 1, 0x1AFFFFFF);
        int hotbarY = playerStartY + 54 + 4;
        int c = 0;
        while (c < 9) {
            int slotX = panelX + 17 + c * 18;
            int slotY = hotbarY;
            boolean isHovered = mouseX >= slotX - 1 && mouseX < slotX + 17 && mouseY >= slotY - 1 && mouseY < slotY + 17;
            this.drawModernSlot(matrixStack, slotX - 1, slotY - 1, true, isHovered);
            ++c;
        }
        return;
    }

    private void drawModernSlot(GuiGraphics g, int x, int y, boolean isHotbar, boolean isHovered) {
        int fill;
        int n = fill = isHotbar ? -16118768 : -15855336;
        int border = isHovered ? -13058568 : (isHotbar ? -14012867 : -14933456);
        g.fill(x + 1, y, x + 17, y + 18, fill);
        g.fill(x, y + 1, x + 18, y + 17, fill);
        g.fill(x + 1, y, x + 17, y + 1, border);
        g.fill(x + 1, y + 17, x + 17, y + 18, border);
        g.fill(x, y + 1, x + 1, y + 17, border);
        g.fill(x + 17, y + 1, x + 18, y + 17, border);
        if (isHovered) {
            g.fill(x + 1, y + 1, x + 17, y + 17, 574143992);
        }
    }

    private void drawTrunkIcon(GuiGraphics g, int x, int y) {
        g.fill(x + 2, y, x + 12, y + 2, -13058568);
        g.fill(x + 3, y + 2, x + 11, y + 5, 1714994680);
        g.fill(x + 2, y + 2, x + 3, y + 5, -14800581);
        g.fill(x + 11, y + 2, x + 12, y + 5, -14800581);
        g.fill(x + 1, y + 5, x + 13, y + 7, -13058568);
        g.fill(x, y + 7, x + 14, y + 11, -14800581);
        g.fill(x, y + 7, x + 3, y + 9, -1096636);
        g.fill(x + 11, y + 7, x + 14, y + 9, -1096636);
        g.fill(x + 5, y + 8, x + 9, y + 10, -460036);
    }

    private void drawMiniPlate(GuiGraphics g, int x, int y, String plate) {
        String formatted = GarageUiHelper.formatPlate((String)plate);
        int textW = Math.round((float)this.font.width(formatted) * 0.7f);
        int euW = 9;
        int plateW = euW + textW + 6;
        int plateH = 9;
        g.fill(x, y, x + plateW, y + plateH, -15788246);
        g.fill(x + 1, y + 1, x + plateW - 1, y + plateH - 1, -460036);
        g.fill(x + 1, y + 1, x + euW, y + plateH - 1, -16764007);
        EgkUiRenderer.drawScaledText((GuiGraphics)g, (Font)this.font, (String)"RO", (float)(x + 2), (float)(y + 2), (int)-1, (float)0.55f);
        EgkUiRenderer.drawScaledText((GuiGraphics)g, (Font)this.font, (String)formatted, (float)(x + euW + 3), (float)(y + 2), (int)-15788246, (float)0.7f);
    }

    private boolean isAmbulanceCabinet() {
        return this.storageEntity instanceof AmbulanceEntity;
    }

    private boolean isCloseHovered(double mouseX, double mouseY) {
        int closeBtnX = this.leftPos + 194 - 8 - 14;
        int closeBtnY = this.topPos + 8;
        int closeBtnSize = 14;
        return mouseX >= (double)closeBtnX && mouseX <= (double)(closeBtnX + closeBtnSize) && mouseY >= (double)closeBtnY && mouseY <= (double)(closeBtnY + closeBtnSize);
    }

    private boolean isLockHovered(double mouseX, double mouseY) {
        if (this.isAmbulanceCabinet()) {
            return false;
        }
        int closeBtnX = this.leftPos + 194 - 8 - 14;
        int lockBtnX = closeBtnX - 16;
        int lockBtnY = this.topPos + 8;
        int lockBtnSize = 14;
        return mouseX >= (double)lockBtnX && mouseX <= (double)(lockBtnX + lockBtnSize) && mouseY >= (double)lockBtnY && mouseY <= (double)(lockBtnY + lockBtnSize);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isCloseHovered(mouseX, mouseY)) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
            this.onClose();
            return true;
        }
        if (button == 0 && !this.isAmbulanceCabinet() && this.isLockHovered(mouseX, mouseY)) {
            long now = System.currentTimeMillis();
            if (now - this.lastLockClickTime >= 1000L) {
                this.lastLockClickTime = now;
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(((StorageContainer)this.menu).containerId, 0);
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
