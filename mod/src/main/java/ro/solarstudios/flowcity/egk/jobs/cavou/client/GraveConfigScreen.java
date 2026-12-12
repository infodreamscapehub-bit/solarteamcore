package ro.solarstudios.flowcity.egk.jobs.cavou.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundGraveAdminActionPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundSaveConfigPacket;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.shop.client.ModernButton;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

@OnlyIn(value=Dist.CLIENT)
public class GraveConfigScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private int activeTab = 0;
    private float scrollLocations = 0.0f;
    private float scrollLoot = 0.0f;
    private boolean isDraggingScrollbar = false;
    private float scale = 1.0f;
    private float originX = 0.0f;
    private float originY = 0.0f;
    private static final Component SAVE_BUTTON_TEXT = Component.literal((String)"SALVEAZA").withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD});
    private static final Component CANCEL_BUTTON_TEXT = Component.literal((String)"RENUNTA").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
    private EditBox bronzeChanceBox;
    private EditBox bronzeMinBox;
    private EditBox bronzeMaxBox;
    private EditBox silverChanceBox;
    private EditBox silverMinBox;
    private EditBox silverMaxBox;
    private EditBox goldChanceBox;
    private EditBox goldMinBox;
    private EditBox goldMaxBox;
    private EditBox daggerChanceBox;
    private EditBox cooldownMinutesBox;
    private EditBox goldChainChanceBox;
    private EditBox goldChainMinBox;
    private EditBox goldChainMaxBox;
    private EditBox goldRingChanceBox;
    private EditBox goldRingMinBox;
    private EditBox goldRingMaxBox;
    private EditBox royalCrownChanceBox;
    private EditBox royalCrownMinBox;
    private EditBox royalCrownMaxBox;
    private EditBox silverChainChanceBox;
    private EditBox silverChainMinBox;
    private EditBox silverChainMaxBox;
    private EditBox silverRingChanceBox;
    private EditBox silverRingMinBox;
    private EditBox silverRingMaxBox;
    private EditBox teethChanceBox;
    private EditBox teethMinBox;
    private EditBox teethMaxBox;
    private EditBox dogTagChanceBox;
    private EditBox dogTagMinBox;
    private EditBox dogTagMaxBox;
    private EditBox merchantDespawnSecondsBox;
    private EditBox merchantWalkRadiusBox;
    private EditBox robStartHourBox;
    private EditBox robEndHourBox;
    private ModernButton saveBtn;
    private ModernButton cancelBtn;
    private Component errorComponent = null;

    public GraveConfigScreen() {
        super((Component)Component.literal((String)"Configurare Cavou"));
    }

    private void updateGeometry() {
        this.scale = Math.min((float)this.width / 640.0f, (float)this.height / 360.0f);
        this.originX = ((float)this.width - 640.0f * this.scale) / 2.0f;
        this.originY = ((float)this.height - 360.0f * this.scale) / 2.0f;
    }

    private int screenX(float vx) {
        return Math.round(this.originX + vx * this.scale);
    }

    private int screenY(float vy) {
        return Math.round(this.originY + vy * this.scale);
    }

    private int screenWidth(float vw) {
        return Math.max(1, Math.round(vw * this.scale));
    }

    private int screenHeight(float vh) {
        return Math.max(1, Math.round(vh * this.scale));
    }

    private int toVirtualX(double sx) {
        return Math.round((float)((sx - (double)this.originX) / (double)this.scale));
    }

    private int toVirtualY(double sy) {
        return Math.round((float)((sy - (double)this.originY) / (double)this.scale));
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        this.updateGeometry();
        int startX = 320;
        if (this.bronzeChanceBox == null) {
            this.initEditBoxes();
        } else {
            this.registerAllEditBoxes();
        }
        this.saveBtn = new ModernButton(this.screenX(startX - 105), this.screenY(310.0f), this.screenWidth(95.0f), this.screenHeight(20.0f), SAVE_BUTTON_TEXT, button -> this.saveAndClose()).withAccentColor(-15681151);
        this.addRenderableWidget((GuiEventListener)this.saveBtn);
        this.cancelBtn = new ModernButton(this.screenX(startX + 10), this.screenY(310.0f), this.screenWidth(95.0f), this.screenHeight(20.0f), CANCEL_BUTTON_TEXT, button -> this.onClose()).withAccentColor(-1096636);
        this.addRenderableWidget((GuiEventListener)this.cancelBtn);
        this.updateLootSettingsWidgets();
    }

    private void initEditBoxes() {
        this.bronzeChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.BRONZE_COIN_CHANCE.get()));
        this.bronzeMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.BRONZE_COIN_MIN.get()));
        this.bronzeMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.BRONZE_COIN_MAX.get()));
        this.silverChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_COIN_CHANCE.get()));
        this.silverMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_COIN_MIN.get()));
        this.silverMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_COIN_MAX.get()));
        this.goldChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_COIN_CHANCE.get()));
        this.goldMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_COIN_MIN.get()));
        this.goldMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_COIN_MAX.get()));
        this.goldChainChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_CHAIN_CHANCE.get()));
        this.goldChainMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_CHAIN_MIN.get()));
        this.goldChainMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_CHAIN_MAX.get()));
        this.goldRingChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_RING_CHANCE.get()));
        this.goldRingMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_RING_MIN.get()));
        this.goldRingMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLD_RING_MAX.get()));
        this.royalCrownChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ROYAL_CROWN_CHANCE.get()));
        this.royalCrownMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ROYAL_CROWN_MIN.get()));
        this.royalCrownMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ROYAL_CROWN_MAX.get()));
        this.silverChainChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_CHAIN_CHANCE.get()));
        this.silverChainMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_CHAIN_MIN.get()));
        this.silverChainMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_CHAIN_MAX.get()));
        this.silverRingChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_RING_CHANCE.get()));
        this.silverRingMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_RING_MIN.get()));
        this.silverRingMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.SILVER_RING_MAX.get()));
        this.teethChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_TEETH_CHANCE.get()));
        this.teethMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_TEETH_MIN.get()));
        this.teethMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_TEETH_MAX.get()));
        this.dogTagChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_DOG_TAG_CHANCE.get()));
        this.dogTagMinBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_DOG_TAG_MIN.get()));
        this.dogTagMaxBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ALUMINUM_DOG_TAG_MAX.get()));
        this.daggerChanceBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.GOLDEN_DAGGER_CHANCE.get()));
        this.cooldownMinutesBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.COOLDOWN_MINUTES.get()));
        this.merchantDespawnSecondsBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.MERCHANT_DESPAWN_SECONDS.get()));
        this.merchantWalkRadiusBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.MERCHANT_WALK_RADIUS.get()));
        this.robStartHourBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ROB_START_HOUR.get()));
        this.robEndHourBox = this.createScaledEditBox(String.valueOf(ModCommonConfigs.ROB_END_HOUR.get()));
    }

    private void registerAllEditBoxes() {
        for (int i = 0; i < 16; ++i) {
            if (i < 10) {
                this.addWidget((GuiEventListener)this.getBoxFromRow(i, 0));
                this.addWidget((GuiEventListener)this.getBoxFromRow(i, 1));
                this.addWidget((GuiEventListener)this.getBoxFromRow(i, 2));
                continue;
            }
            this.addWidget((GuiEventListener)this.getBoxFromRow(i, 0));
        }
    }

    private EditBox createScaledEditBox(String defaultValue) {
        EditBox box = new EditBox(this.font, 0, 0, 50, 14, (Component)Component.literal((String)""));
        box.setBordered(false);
        box.setTextColor(-1906448);
        box.setMaxLength(12);
        box.setValue(defaultValue);
        this.addWidget((GuiEventListener)box);
        return box;
    }

    private void updateLootSettingsWidgets() {
        boolean isLootTab = this.activeTab == 1;
        this.hideAllLootWidgets();
        if (this.saveBtn != null) {
            this.saveBtn.visible = isLootTab;
        }
        if (this.cancelBtn != null) {
            this.cancelBtn.visible = isLootTab;
        }
        if (!isLootTab) {
            return;
        }
        int listStartY = 60;
        int itemH = 35;
        for (int i = 0; i < 16; ++i) {
            int cy = listStartY + i * itemH - (int)this.scrollLoot;
            boolean inViewport = cy + itemH > 60 && cy < 295;
            this.setRowWidgets(i, cy, inViewport);
        }
    }

    private void setRowWidgets(int row, int cy, boolean inViewport) {
        if (row == 0) {
            this.setupThreeBoxes(this.bronzeChanceBox, this.bronzeMinBox, this.bronzeMaxBox, cy, inViewport);
        } else if (row == 1) {
            this.setupThreeBoxes(this.silverChanceBox, this.silverMinBox, this.silverMaxBox, cy, inViewport);
        } else if (row == 2) {
            this.setupThreeBoxes(this.goldChanceBox, this.goldMinBox, this.goldMaxBox, cy, inViewport);
        } else if (row == 3) {
            this.setupThreeBoxes(this.goldChainChanceBox, this.goldChainMinBox, this.goldChainMaxBox, cy, inViewport);
        } else if (row == 4) {
            this.setupThreeBoxes(this.goldRingChanceBox, this.goldRingMinBox, this.goldRingMaxBox, cy, inViewport);
        } else if (row == 5) {
            this.setupThreeBoxes(this.royalCrownChanceBox, this.royalCrownMinBox, this.royalCrownMaxBox, cy, inViewport);
        } else if (row == 6) {
            this.setupThreeBoxes(this.silverChainChanceBox, this.silverChainMinBox, this.silverChainMaxBox, cy, inViewport);
        } else if (row == 7) {
            this.setupThreeBoxes(this.silverRingChanceBox, this.silverRingMinBox, this.silverRingMaxBox, cy, inViewport);
        } else if (row == 8) {
            this.setupThreeBoxes(this.teethChanceBox, this.teethMinBox, this.teethMaxBox, cy, inViewport);
        } else if (row == 9) {
            this.setupThreeBoxes(this.dogTagChanceBox, this.dogTagMinBox, this.dogTagMaxBox, cy, inViewport);
        } else if (row == 10) {
            this.setupOneBox(this.daggerChanceBox, cy, inViewport);
        } else if (row == 11) {
            this.setupOneBox(this.cooldownMinutesBox, cy, inViewport);
        } else if (row == 12) {
            this.setupOneBox(this.merchantDespawnSecondsBox, cy, inViewport);
        } else if (row == 13) {
            this.setupOneBox(this.merchantWalkRadiusBox, cy, inViewport);
        } else if (row == 14) {
            this.setupOneBox(this.robStartHourBox, cy, inViewport);
        } else if (row == 15) {
            this.setupOneBox(this.robEndHourBox, cy, inViewport);
        }
    }

    private void setupThreeBoxes(EditBox bChance, EditBox bMin, EditBox bMax, int cy, boolean inViewport) {
        bChance.visible = inViewport;
        bMin.visible = inViewport;
        bMax.visible = inViewport;
        if (inViewport) {
            this.positionEditBox(bChance, 394, cy + 9, 37, 14);
            this.positionEditBox(bMin, 494, cy + 9, 22, 14);
            this.positionEditBox(bMax, 564, cy + 9, 22, 14);
        }
    }

    private void setupOneBox(EditBox box, int cy, boolean inViewport) {
        box.visible = inViewport;
        if (inViewport) {
            this.positionEditBox(box, 394, cy + 9, 37, 14);
        }
    }

    private void positionEditBox(EditBox box, int vx, int vy, int vw, int vh) {
        box.setX(this.screenX(vx));
        box.setY(this.screenY(vy));
        box.setWidth(this.screenWidth(vw));
        box.setHeight(this.screenHeight(vh));
    }

    private void hideAllLootWidgets() {
        this.bronzeChanceBox.visible = false;
        this.bronzeMinBox.visible = false;
        this.bronzeMaxBox.visible = false;
        this.silverChanceBox.visible = false;
        this.silverMinBox.visible = false;
        this.silverMaxBox.visible = false;
        this.goldChanceBox.visible = false;
        this.goldMinBox.visible = false;
        this.goldMaxBox.visible = false;
        this.daggerChanceBox.visible = false;
        this.cooldownMinutesBox.visible = false;
        this.goldChainChanceBox.visible = false;
        this.goldChainMinBox.visible = false;
        this.goldChainMaxBox.visible = false;
        this.goldRingChanceBox.visible = false;
        this.goldRingMinBox.visible = false;
        this.goldRingMaxBox.visible = false;
        this.royalCrownChanceBox.visible = false;
        this.royalCrownMinBox.visible = false;
        this.royalCrownMaxBox.visible = false;
        this.silverChainChanceBox.visible = false;
        this.silverChainMinBox.visible = false;
        this.silverChainMaxBox.visible = false;
        this.silverRingChanceBox.visible = false;
        this.silverRingMinBox.visible = false;
        this.silverRingMaxBox.visible = false;
        this.teethChanceBox.visible = false;
        this.teethMinBox.visible = false;
        this.teethMaxBox.visible = false;
        this.dogTagChanceBox.visible = false;
        this.dogTagMinBox.visible = false;
        this.dogTagMaxBox.visible = false;
        this.merchantDespawnSecondsBox.visible = false;
        this.merchantWalkRadiusBox.visible = false;
        if (this.robStartHourBox != null) {
            this.robStartHourBox.visible = false;
        }
        if (this.robEndHourBox != null) {
            this.robEndHourBox.visible = false;
        }
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.updateGeometry();
        int mX = this.toVirtualX(mouseX);
        int mY = this.toVirtualY(mouseY);
        this.updateLootSettingsWidgets();
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(this.originX, this.originY, 0.0f);
        guiGraphics.pose().scale(this.scale, this.scale, 1.0f);
        guiGraphics.fill(20, 20, 620, 340, -653915372);
        RenderUtils.drawGlassPanel(guiGraphics, 20, 20, 600, 320, -653915372, 0x1AFFFFFF);
        this.drawScaledString(guiGraphics, "\u00a7l\u2699 ADMIN CAVOURI", 35, 30, 0.95f, -680437);
        this.drawScaledString(guiGraphics, "Configurare setari loot si evidenta locatii morminte", 35, 42, 0.5f, -7035976);
        this.renderTabs(guiGraphics, mX, mY);
        this.renderCloseButton(guiGraphics, mX, mY);
        if (this.activeTab == 0) {
            this.renderLocationsTab(guiGraphics, mX, mY);
        } else {
            this.renderLootSettingsTab(guiGraphics, mX, mY);
        }
        guiGraphics.pose().popPose();
        if (this.activeTab == 1) {
            int scissorX1 = this.screenX(35.0f);
            int scissorY1 = this.screenY(60.0f);
            int scissorX2 = this.screenX(605.0f);
            int scissorY2 = this.screenY(295.0f);
            guiGraphics.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);
            int listStartY = 60;
            int itemH = 35;
            for (int i = 0; i < 16; ++i) {
                int cy = listStartY + i * itemH - (int)this.scrollLoot;
                if (cy + itemH <= 60 || cy >= 295) continue;
                if (i < 10) {
                    this.getBoxFromRow(i, 0).render(guiGraphics, mouseX, mouseY, partialTick);
                    this.getBoxFromRow(i, 1).render(guiGraphics, mouseX, mouseY, partialTick);
                    this.getBoxFromRow(i, 2).render(guiGraphics, mouseX, mouseY, partialTick);
                    continue;
                }
                this.getBoxFromRow(i, 0).render(guiGraphics, mouseX, mouseY, partialTick);
            }
            guiGraphics.disableScissor();
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderCloseButton(GuiGraphics gui, int mX, int mY) {
        boolean isCloseHover = mX >= 595 && mX <= 611 && mY >= 25 && mY <= 41;
        int closeBg = isCloseHover ? 1089422404 : 0x15FFFFFF;
        int closeBorder = isCloseHover ? -1096636 : 0x20FFFFFF;
        RenderUtils.drawGlassPanel(gui, 595, 25, 16, 16, closeBg, closeBorder);
        this.drawCenteredScaledString(gui, "X", 603, 29, 0.6f, isCloseHover ? -1 : -7035976);
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        String[] tabs = new String[]{"LOCATII MORMINTE", "SETARI LOOT"};
        int[] tabX = new int[]{380, 500};
        int[] tabW = new int[]{115, 85};
        for (int i = 0; i < tabs.length; ++i) {
            int bgCol;
            boolean isHover;
            boolean isSelected = this.activeTab == i;
            boolean bl = isHover = mX >= tabX[i] && mX <= tabX[i] + tabW[i] && mY >= 25 && mY <= 41;
            int n = isSelected ? 0x1EFFFFFF : (bgCol = isHover ? 0xAFFFFFF : 0);
            int textCol = isSelected ? -680437 : (isHover ? -1906448 : -7035976);
            gui.fill(tabX[i], 25, tabX[i] + tabW[i], 41, bgCol);
            RenderUtils.drawGlassPanel(gui, tabX[i], 25, tabW[i], 16, bgCol, isSelected ? 1089838603 : 0x10FFFFFF);
            this.drawCenteredScaledString(gui, tabs[i], tabX[i] + tabW[i] / 2, 30, 0.55f, textCol);
            if (!isSelected) continue;
            gui.fill(tabX[i] + 4, 39, tabX[i] + tabW[i] - 4, 41, -680437);
        }
    }

    private void renderLocationsTab(GuiGraphics gui, int mX, int mY) {
        int size = ClientAccess.adminGraveLocations.size();
        int listStartY = 60;
        int itemH = 35;
        int totalH = size * itemH;
        int visibleH = 260;
        float maxScroll = Math.max(0, totalH - visibleH);
        if (this.scrollLocations > maxScroll) {
            this.scrollLocations = maxScroll;
        }
        if (this.scrollLocations < 0.0f) {
            this.scrollLocations = 0.0f;
        }
        if (size == 0) {
            this.drawCenteredScaledString(gui, "Nu exista cavouri inregistrate pe server.", 320, 175, 0.65f, -7035976);
            this.drawCenteredScaledString(gui, "Cavourile generate sau plasate in lume vor aparea automat aici.", 320, 192, 0.5f, -10193781);
            return;
        }
        gui.enableScissor(this.screenX(35.0f), this.screenY(60.0f), this.screenX(605.0f), this.screenY(320.0f));
        for (int i = 0; i < size; ++i) {
            int cy = listStartY + i * itemH - (int)this.scrollLocations;
            if (cy + itemH < 60 || cy > 320) continue;
            boolean isHover = mX >= 35 && mX <= 605 && mY >= cy && mY <= cy + 30 && mY >= 60 && mY <= 320;
            int cardBg = isHover ? 0x1AFFFFFF : 0xFFFFFFF;
            int cardBorder = isHover ? 0x28FFFFFF : 0x10FFFFFF;
            RenderUtils.drawGlassPanel(gui, 35, cy, 570, 30, cardBg, cardBorder);
            JobDatabase.GraveLocationData loc = ClientAccess.adminGraveLocations.get(i);
            this.drawScaledString(gui, loc.name, 45, cy + 6, 0.65f, -1);
            this.drawScaledString(gui, String.format("Coordonate: X: %.1f, Y: %.1f, Z: %.1f | Lume: %s", loc.x, loc.y, loc.z, loc.world), 45, cy + 18, 0.48f, -7035976);
            boolean isTpHover = mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24 && mY >= 60 && mY <= 320;
            int tpBg = isTpHover ? -15681151 : -16411031;
            RenderUtils.drawGlassPanel(gui, 510, cy + 6, 30, 18, tpBg, isTpHover ? -13315175 : 1074837889);
            this.drawCenteredScaledString(gui, "TP", 525, cy + 11, 0.52f, -1);
            boolean isDelHover = mX >= 545 && mX <= 595 && mY >= cy + 6 && mY <= cy + 24 && mY >= 60 && mY <= 320;
            int delBg = isDelHover ? -1096636 : -2349530;
            RenderUtils.drawGlassPanel(gui, 545, cy + 6, 50, 18, delBg, isDelHover ? -495247 : 1089422404);
            this.drawCenteredScaledString(gui, "STERGE", 570, cy + 11, 0.52f, -1);
        }
        gui.disableScissor();
        if (maxScroll > 0.0f) {
            gui.fill(609, 60, 614, 320, 0x1AFFFFFF);
            int handleH = Math.max(20, visibleH * visibleH / totalH);
            int handleY = 60 + (int)(this.scrollLocations / maxScroll * (float)(visibleH - handleH));
            boolean isHandleHover = mX >= 607 && mX <= 616 && mY >= handleY && mY <= handleY + handleH;
            int handleBg = isHandleHover || this.isDraggingScrollbar && this.activeTab == 0 ? -278748 : -680437;
            RenderUtils.drawGlassPanel(gui, 609, handleY, 5, handleH, handleBg, isHandleHover ? -137590 : 0x40FFFFFF);
        }
    }

    private void renderLootSettingsTab(GuiGraphics gui, int mX, int mY) {
        int listStartY = 60;
        int itemH = 35;
        int totalH = 16 * itemH;
        int visibleH = 235;
        float maxScroll = Math.max(0, totalH - visibleH);
        if (this.scrollLoot > maxScroll) {
            this.scrollLoot = maxScroll;
        }
        if (this.scrollLoot < 0.0f) {
            this.scrollLoot = 0.0f;
        }
        gui.enableScissor(this.screenX(35.0f), this.screenY(60.0f), this.screenX(605.0f), this.screenY(295.0f));
        for (int i = 0; i < 16; ++i) {
            int cy = listStartY + i * itemH - (int)this.scrollLoot;
            if (cy + itemH < 60 || cy > 295) continue;
            boolean isRowHover = mX >= 35 && mX <= 605 && mY >= cy && mY <= cy + 30 && mY >= 60 && mY <= 295;
            int cardBg = isRowHover ? 0x1AFFFFFF : 0xFFFFFFF;
            int cardBorder = isRowHover ? 0x28FFFFFF : 0x10FFFFFF;
            RenderUtils.drawGlassPanel(gui, 35, cy, 570, 30, cardBg, cardBorder);
            String rowName = this.getRowName(i);
            this.drawScaledString(gui, rowName, 45, cy + 12, 0.6f, -1);
            this.drawRowLootFields(gui, i, cy);
        }
        gui.disableScissor();
        if (maxScroll > 0.0f) {
            gui.fill(609, 60, 614, 295, 0x1AFFFFFF);
            int handleH = Math.max(20, visibleH * visibleH / totalH);
            int handleY = 60 + (int)(this.scrollLoot / maxScroll * (float)(visibleH - handleH));
            boolean isHandleHover = mX >= 607 && mX <= 616 && mY >= handleY && mY <= handleY + handleH;
            int handleBg = isHandleHover || this.isDraggingScrollbar && this.activeTab == 1 ? -278748 : -680437;
            RenderUtils.drawGlassPanel(gui, 609, handleY, 5, handleH, handleBg, isHandleHover ? -137590 : 0x40FFFFFF);
        }
        if (this.errorComponent != null) {
            this.drawCenteredScaledString(gui, this.errorComponent.getString(), 320, 302, 0.55f, -1096636);
        }
    }

    private void drawRowLootFields(GuiGraphics gui, int row, int cy) {
        if (row < 10) {
            this.drawInputBg(gui, 390, cy + 7, 45, 16, this.getBoxFromRow(row, 0));
            this.drawInputBg(gui, 490, cy + 7, 30, 16, this.getBoxFromRow(row, 1));
            this.drawInputBg(gui, 560, cy + 7, 30, 16, this.getBoxFromRow(row, 2));
            this.drawScaledString(gui, "Sansa:", 355, cy + 11, 0.5f, -7035976);
            this.drawScaledString(gui, "Min:", 465, cy + 11, 0.5f, -7035976);
            this.drawScaledString(gui, "Max:", 535, cy + 11, 0.5f, -7035976);
        } else {
            this.drawInputBg(gui, 390, cy + 7, 45, 16, this.getBoxFromRow(row, 0));
            String label = "";
            if (row == 10) {
                label = "Sansa:";
            } else if (row == 11) {
                label = "Timp (min):";
            } else if (row == 12) {
                label = "Timp (sec):";
            } else if (row == 13) {
                label = "Raza (blocuri):";
            } else if (row == 14) {
                label = "Ora (0-23):";
            } else if (row == 15) {
                label = "Ora (0-23):";
            }
            this.drawScaledString(gui, label, 320, cy + 11, 0.5f, -7035976);
        }
    }

    private void drawInputBg(GuiGraphics gui, int x, int y, int w, int h, EditBox box) {
        boolean focused = box.isFocused();
        int bg = -1440866770;
        int border = focused ? -680437 : 0x22FFFFFF;
        RenderUtils.drawGlassPanel(gui, x, y, w, h, bg, border);
    }

    private String getRowName(int row) {
        switch (row) {
            case 0: {
                return "Monede Bronz";
            }
            case 1: {
                return "Monede Argint";
            }
            case 2: {
                return "Monede Aur";
            }
            case 3: {
                return "Lant Aur";
            }
            case 4: {
                return "Inel Aur";
            }
            case 5: {
                return "Coroana Regala";
            }
            case 6: {
                return "Lant Argint";
            }
            case 7: {
                return "Inel Argint";
            }
            case 8: {
                return "Dinti Aluminiu";
            }
            case 9: {
                return "Dog Tag Aluminiu";
            }
            case 10: {
                return "Pumnal Aur";
            }
            case 11: {
                return "Cooldown Resetare";
            }
            case 12: {
                return "Timp Despawn NPC";
            }
            case 13: {
                return "Raza Deplasare NPC";
            }
            case 14: {
                return "Ora Inceput Jaf";
            }
            case 15: {
                return "Ora Sfarsit Jaf";
            }
        }
        return "";
    }

    private EditBox getBoxFromRow(int row, int col) {
        if (row == 0) {
            return col == 0 ? this.bronzeChanceBox : (col == 1 ? this.bronzeMinBox : this.bronzeMaxBox);
        }
        if (row == 1) {
            return col == 0 ? this.silverChanceBox : (col == 1 ? this.silverMinBox : this.silverMaxBox);
        }
        if (row == 2) {
            return col == 0 ? this.goldChanceBox : (col == 1 ? this.goldMinBox : this.goldMaxBox);
        }
        if (row == 3) {
            return col == 0 ? this.goldChainChanceBox : (col == 1 ? this.goldChainMinBox : this.goldChainMaxBox);
        }
        if (row == 4) {
            return col == 0 ? this.goldRingChanceBox : (col == 1 ? this.goldRingMinBox : this.goldRingMaxBox);
        }
        if (row == 5) {
            return col == 0 ? this.royalCrownChanceBox : (col == 1 ? this.royalCrownMinBox : this.royalCrownMaxBox);
        }
        if (row == 6) {
            return col == 0 ? this.silverChainChanceBox : (col == 1 ? this.silverChainMinBox : this.silverChainMaxBox);
        }
        if (row == 7) {
            return col == 0 ? this.silverRingChanceBox : (col == 1 ? this.silverRingMinBox : this.silverRingMaxBox);
        }
        if (row == 8) {
            return col == 0 ? this.teethChanceBox : (col == 1 ? this.teethMinBox : this.teethMaxBox);
        }
        if (row == 9) {
            return col == 0 ? this.dogTagChanceBox : (col == 1 ? this.dogTagMinBox : this.dogTagMaxBox);
        }
        if (row == 10) {
            return this.daggerChanceBox;
        }
        if (row == 11) {
            return this.cooldownMinutesBox;
        }
        if (row == 12) {
            return this.merchantDespawnSecondsBox;
        }
        if (row == 13) {
            return this.merchantWalkRadiusBox;
        }
        if (row == 14) {
            return this.robStartHourBox;
        }
        return this.robEndHourBox;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int mX = this.toVirtualX(mouseX);
            int mY = this.toVirtualY(mouseY);
            if (mX >= 595 && mX <= 611 && mY >= 25 && mY <= 41) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            int[] tabX = new int[]{380, 500};
            int[] tabW = new int[]{115, 85};
            for (int i = 0; i < 2; ++i) {
                if (mX < tabX[i] || mX > tabX[i] + tabW[i] || mY < 25 || mY > 41) continue;
                this.playClickSound();
                this.activeTab = i;
                this.setFocused(null);
                this.clearAllBoxFocus();
                this.updateLootSettingsWidgets();
                return true;
            }
            if (this.activeTab == 0) {
                int size = ClientAccess.adminGraveLocations.size();
                int totalH = size * 35;
                float maxScroll = Math.max(0, totalH - 260);
                if (maxScroll > 0.0f && mX >= 607 && mX <= 616 && mY >= 60 && mY <= 320) {
                    this.isDraggingScrollbar = true;
                    int visibleH = 260;
                    int handleH = Math.max(20, visibleH * visibleH / totalH);
                    float ratio = (float)(mY - 60 - handleH / 2) / (float)Math.max(1, visibleH - handleH);
                    this.scrollLocations = Math.max(0.0f, Math.min(maxScroll, ratio * maxScroll));
                    return true;
                }
                if (mY >= 60 && mY <= 320) {
                    int listStartY = 60;
                    int itemH = 35;
                    for (int i = 0; i < size; ++i) {
                        int cy = listStartY + i * itemH - (int)this.scrollLocations;
                        if (mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24) {
                            this.playClickSound();
                            JobDatabase.GraveLocationData loc = ClientAccess.adminGraveLocations.get(i);
                            ModNetwork.sendToServer(new ServerboundGraveAdminActionPacket(1, "", loc.x, loc.y, loc.z));
                            return true;
                        }
                        if (mX < 545 || mX > 595 || mY < cy + 6 || mY > cy + 24) continue;
                        this.playClickSound();
                        JobDatabase.GraveLocationData loc = ClientAccess.adminGraveLocations.get(i);
                        ModNetwork.sendToServer(new ServerboundGraveAdminActionPacket(2, loc.name, loc.x, loc.y, loc.z));
                        return true;
                    }
                }
            } else if (this.activeTab == 1) {
                int totalH = 560;
                float maxScroll = Math.max(0, totalH - 235);
                if (maxScroll > 0.0f && mX >= 607 && mX <= 616 && mY >= 60 && mY <= 295) {
                    this.isDraggingScrollbar = true;
                    int visibleH = 235;
                    int handleH = Math.max(20, visibleH * visibleH / totalH);
                    float ratio = (float)(mY - 60 - handleH / 2) / (float)Math.max(1, visibleH - handleH);
                    this.scrollLoot = Math.max(0.0f, Math.min(maxScroll, ratio * maxScroll));
                    this.updateLootSettingsWidgets();
                    return true;
                }
                if (mY < 60 || mY > 295) {
                    boolean overCancel;
                    boolean overSave = this.saveBtn != null && this.saveBtn.isMouseOver(mouseX, mouseY);
                    boolean bl = overCancel = this.cancelBtn != null && this.cancelBtn.isMouseOver(mouseX, mouseY);
                    if (!overSave && !overCancel) {
                        this.clearAllBoxFocus();
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.isDraggingScrollbar) {
            int visibleH;
            int totalH;
            float maxScroll;
            int mY = this.toVirtualY(mouseY);
            if (this.activeTab == 0) {
                int visibleH2;
                int size = ClientAccess.adminGraveLocations.size();
                int totalH2 = size * 35;
                float maxScroll2 = Math.max(0, totalH2 - (visibleH2 = 260));
                if (maxScroll2 > 0.0f) {
                    int handleH = Math.max(20, visibleH2 * visibleH2 / totalH2);
                    float ratio = (float)(mY - 60 - handleH / 2) / (float)Math.max(1, visibleH2 - handleH);
                    this.scrollLocations = Math.max(0.0f, Math.min(maxScroll2, ratio * maxScroll2));
                    return true;
                }
            } else if (this.activeTab == 1 && (maxScroll = (float)Math.max(0, (totalH = 560) - (visibleH = 235))) > 0.0f) {
                int handleH = Math.max(20, visibleH * visibleH / totalH);
                float ratio = (float)(mY - 60 - handleH / 2) / (float)Math.max(1, visibleH - handleH);
                this.scrollLoot = Math.max(0.0f, Math.min(maxScroll, ratio * maxScroll));
                this.updateLootSettingsWidgets();
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.isDraggingScrollbar = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int mX = this.toVirtualX(mouseX);
        int mY = this.toVirtualY(mouseY);
        if (this.activeTab == 0) {
            if (mX >= 30 && mX <= 616 && mY >= 55 && mY <= 325) {
                int size = ClientAccess.adminGraveLocations.size();
                float maxScroll = Math.max(0, size * 35 - 260);
                this.scrollLocations = Math.max(0.0f, Math.min(maxScroll, this.scrollLocations - (float)(delta * 24.0)));
                return true;
            }
        } else if (this.activeTab == 1 && mX >= 30 && mX <= 616 && mY >= 55 && mY <= 300) {
            float maxScroll = Math.max(0, 325);
            this.scrollLoot = Math.max(0.0f, Math.min(maxScroll, this.scrollLoot - (float)(delta * 24.0)));
            this.updateLootSettingsWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void saveAndClose() {
        try {
            double bChance = Double.parseDouble(this.bronzeChanceBox.getValue());
            int bMin = Integer.parseInt(this.bronzeMinBox.getValue());
            int bMax = Integer.parseInt(this.bronzeMaxBox.getValue());
            double sChance = Double.parseDouble(this.silverChanceBox.getValue());
            int sMin = Integer.parseInt(this.silverMinBox.getValue());
            int sMax = Integer.parseInt(this.silverMaxBox.getValue());
            double gChance = Double.parseDouble(this.goldChanceBox.getValue());
            int gMin = Integer.parseInt(this.goldMinBox.getValue());
            int gMax = Integer.parseInt(this.goldMaxBox.getValue());
            double dChance = Double.parseDouble(this.daggerChanceBox.getValue());
            int cooldown = Integer.parseInt(this.cooldownMinutesBox.getValue());
            double goldChainChance = Double.parseDouble(this.goldChainChanceBox.getValue());
            int goldChainMin = Integer.parseInt(this.goldChainMinBox.getValue());
            int goldChainMax = Integer.parseInt(this.goldChainMaxBox.getValue());
            double goldRingChance = Double.parseDouble(this.goldRingChanceBox.getValue());
            int goldRingMin = Integer.parseInt(this.goldRingMinBox.getValue());
            int goldRingMax = Integer.parseInt(this.goldRingMaxBox.getValue());
            double royalCrownChance = Double.parseDouble(this.royalCrownChanceBox.getValue());
            int royalCrownMin = Integer.parseInt(this.royalCrownMinBox.getValue());
            int royalCrownMax = Integer.parseInt(this.royalCrownMaxBox.getValue());
            double silverChainChance = Double.parseDouble(this.silverChainChanceBox.getValue());
            int silverChainMin = Integer.parseInt(this.silverChainMinBox.getValue());
            int silverChainMax = Integer.parseInt(this.silverChainMaxBox.getValue());
            double silverRingChance = Double.parseDouble(this.silverRingChanceBox.getValue());
            int silverRingMin = Integer.parseInt(this.silverRingMinBox.getValue());
            int silverRingMax = Integer.parseInt(this.silverRingMaxBox.getValue());
            double teethChance = Double.parseDouble(this.teethChanceBox.getValue());
            int teethMin = Integer.parseInt(this.teethMinBox.getValue());
            int teethMax = Integer.parseInt(this.teethMaxBox.getValue());
            double dogTagChance = Double.parseDouble(this.dogTagChanceBox.getValue());
            int dogTagMin = Integer.parseInt(this.dogTagMinBox.getValue());
            int dogTagMax = Integer.parseInt(this.dogTagMaxBox.getValue());
            int merchantDespawnSeconds = Integer.parseInt(this.merchantDespawnSecondsBox.getValue());
            int merchantWalkRadius = Integer.parseInt(this.merchantWalkRadiusBox.getValue());
            int robStartHour = Integer.parseInt(this.robStartHourBox.getValue());
            int robEndHour = Integer.parseInt(this.robEndHourBox.getValue());
            if (bChance < 0.0 || bChance > 1.0 || sChance < 0.0 || sChance > 1.0 || gChance < 0.0 || gChance > 1.0 || dChance < 0.0 || dChance > 1.0 || goldChainChance < 0.0 || goldChainChance > 1.0 || goldRingChance < 0.0 || goldRingChance > 1.0 || royalCrownChance < 0.0 || royalCrownChance > 1.0 || silverChainChance < 0.0 || silverChainChance > 1.0 || silverRingChance < 0.0 || silverRingChance > 1.0 || teethChance < 0.0 || teethChance > 1.0 || dogTagChance < 0.0 || dogTagChance > 1.0) {
                this.errorComponent = Component.literal((String)"Sansele trebuie sa fie intre 0.0 si 1.0!");
                return;
            }
            if (bMin < 1 || bMin > 64 || bMax < 1 || bMax > 64 || sMin < 1 || sMin > 64 || sMax < 1 || sMax > 64 || gMin < 1 || gMin > 64 || gMax < 1 || gMax > 64 || goldChainMin < 1 || goldChainMin > 64 || goldChainMax < 1 || goldChainMax > 64 || goldRingMin < 1 || goldRingMin > 64 || goldRingMax < 1 || goldRingMax > 64 || royalCrownMin < 1 || royalCrownMin > 64 || royalCrownMax < 1 || royalCrownMax > 64 || silverChainMin < 1 || silverChainMin > 64 || silverChainMax < 1 || silverChainMax > 64 || silverRingMin < 1 || silverRingMin > 64 || silverRingMax < 1 || silverRingMax > 64 || teethMin < 1 || teethMin > 64 || teethMax < 1 || teethMax > 64 || dogTagMin < 1 || dogTagMin > 64 || dogTagMax < 1 || dogTagMax > 64) {
                this.errorComponent = Component.literal((String)"Cantitatile trebuie sa fie intre 1 si 64!");
                return;
            }
            if (bMin > bMax || sMin > sMax || gMin > gMax || goldChainMin > goldChainMax || goldRingMin > goldRingMax || royalCrownMin > royalCrownMax || silverChainMin > silverChainMax || silverRingMin > silverRingMax || teethMin > teethMax || dogTagMin > dogTagMax) {
                this.errorComponent = Component.literal((String)"Valoarea Min nu poate fi mai mare ca Max!");
                return;
            }
            if (cooldown < 1 || cooldown > 1440) {
                this.errorComponent = Component.literal((String)"Cooldown-ul trebuie sa fie 1 - 1440 minute!");
                return;
            }
            if (merchantDespawnSeconds < 0 || merchantDespawnSeconds > 86400) {
                this.errorComponent = Component.literal((String)"Timpul de despawn: 0 - 86400 secunde!");
                return;
            }
            if (merchantWalkRadius < 2 || merchantWalkRadius > 100) {
                this.errorComponent = Component.literal((String)"Raza de patrulare: 2 - 100 blocuri!");
                return;
            }
            if (robStartHour < 0 || robStartHour > 23 || robEndHour < 0 || robEndHour > 23) {
                this.errorComponent = Component.literal((String)"Orele trebuie sa fie intre 0 si 23!");
                return;
            }
            ModNetwork.sendToServer(new ServerboundSaveConfigPacket(bChance, bMin, bMax, sChance, sMin, sMax, gChance, gMin, gMax, dChance, goldChainChance, goldChainMin, goldChainMax, goldRingChance, goldRingMin, goldRingMax, royalCrownChance, royalCrownMin, royalCrownMax, silverChainChance, silverChainMin, silverChainMax, silverRingChance, silverRingMin, silverRingMax, teethChance, teethMin, teethMax, dogTagChance, dogTagMin, dogTagMax, cooldown, merchantDespawnSeconds, merchantWalkRadius, robStartHour, robEndHour));
            this.onClose();
        }
        catch (NumberFormatException e) {
            this.errorComponent = Component.literal((String)"Introdu doar numere valide!");
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void clearAllBoxFocus() {
        for (int i = 0; i < 16; ++i) {
            if (i < 10) {
                this.getBoxFromRow(i, 0).setFocused(false);
                this.getBoxFromRow(i, 1).setFocused(false);
                this.getBoxFromRow(i, 2).setFocused(false);
                continue;
            }
            this.getBoxFromRow(i, 0).setFocused(false);
        }
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        RenderUtils.drawScaledString(gui, this.font, text, x, y, color, scale, false);
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        RenderUtils.drawCenteredScaledString(gui, this.font, text, cx, y, color, scale);
    }
}
