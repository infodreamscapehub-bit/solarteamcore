package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAdminAction;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketSavePescarAdminSettings;
import org.joml.Matrix4f;

public class PescarDropsAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final String[] TABS = new String[]{"STATII", "ZONE & DROPURI", "SETARI JOB"};
    private static final int[] TAB_X = new int[]{210, 290, 420};
    private static final int[] TAB_W = new int[]{70, 120, 90};
    private static int activeTab = 0;
    private static float stationScroll = 0.0f;
    private float maxStationScroll = 0.0f;
    private static JobDatabase.PescarZoneData selectedZone = null;
    private static JobDatabase.PescarDropData selectedDrop = null;
    private boolean isCreatingNewDrop = false;
    private EditBox itemIdEdit;
    private EditBox weightEdit;
    private EditBox minQtyEdit;
    private EditBox maxQtyEdit;
    private static float zoneScroll = 0.0f;
    private float maxZoneScroll = 0.0f;
    private static float dropScroll = 0.0f;
    private float maxDropScroll = 0.0f;
    private EditBox moneyBox;
    private EditBox xpBox;
    private EditBox levelXpBox;
    private EditBox levelBonusBox;
    private static int selectedLevel = 1;

    public PescarDropsAdminScreen() {
        super((Component)Component.literal((String)"Panou Administrativ Pescar"));
    }

    private void saveActiveLevelState() {
        if (selectedLevel < 1 || selectedLevel > 10 || ClientAccess.adminPescarLevelConfigs.size() < selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpBox.getValue());
            double bonus = Double.parseDouble(this.levelBonusBox.getValue());
            EconomyConfig.PescarLevelConfig cfg = ClientAccess.adminPescarLevelConfigs.get(selectedLevel - 1);
            cfg.xpRequired = xp;
            cfg.deliveryMoneyBonus = bonus;
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void loadLevelState(int level) {
        this.saveActiveLevelState();
        selectedLevel = level;
        if (level >= 1 && level <= 10 && ClientAccess.adminPescarLevelConfigs.size() >= level) {
            EconomyConfig.PescarLevelConfig cfg = ClientAccess.adminPescarLevelConfigs.get(level - 1);
            this.levelXpBox.setValue(String.valueOf(cfg.xpRequired));
            this.levelBonusBox.setValue(String.valueOf(cfg.deliveryMoneyBonus));
        }
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int formX = (int)(440.0f * scaleX);
        int formW = (int)(160.0f * scaleX);
        int inputH = (int)(18.0f * scaleY);
        this.itemIdEdit = new EditBox(this.font, formX, (int)(66.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Item ID"));
        this.itemIdEdit.setMaxLength(128);
        this.addRenderableWidget((GuiEventListener)this.itemIdEdit);
        this.weightEdit = new EditBox(this.font, formX, (int)(100.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Weight"));
        this.weightEdit.setMaxLength(8);
        this.addRenderableWidget((GuiEventListener)this.weightEdit);
        this.minQtyEdit = new EditBox(this.font, formX, (int)(134.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Min Qty"));
        this.minQtyEdit.setMaxLength(4);
        this.addRenderableWidget((GuiEventListener)this.minQtyEdit);
        this.maxQtyEdit = new EditBox(this.font, formX, (int)(168.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Max Qty"));
        this.maxQtyEdit.setMaxLength(4);
        this.addRenderableWidget((GuiEventListener)this.maxQtyEdit);
        int boxW = (int)(80.0f * scaleX);
        int boxH = (int)(16.0f * scaleY);
        this.moneyBox = new EditBox(this.font, (int)(290.0f * scaleX), (int)(80.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Money"));
        this.moneyBox.setMaxLength(8);
        this.moneyBox.setValue(String.valueOf(ClientAccess.adminPescarMoneyPerFish));
        this.addRenderableWidget((GuiEventListener)this.moneyBox);
        this.xpBox = new EditBox(this.font, (int)(290.0f * scaleX), (int)(110.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"XP"));
        this.xpBox.setMaxLength(6);
        this.xpBox.setValue(String.valueOf(ClientAccess.adminPescarXpPerFish));
        this.addRenderableWidget((GuiEventListener)this.xpBox);
        this.levelXpBox = new EditBox(this.font, (int)(500.0f * scaleX), (int)(80.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Lvl XP"));
        this.levelXpBox.setMaxLength(6);
        this.addRenderableWidget((GuiEventListener)this.levelXpBox);
        this.levelBonusBox = new EditBox(this.font, (int)(500.0f * scaleX), (int)(110.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Lvl Bonus"));
        this.levelBonusBox.setMaxLength(8);
        this.addRenderableWidget((GuiEventListener)this.levelBonusBox);
        this.loadLevelState(selectedLevel);
        if (selectedZone != null) {
            boolean exists = false;
            for (JobDatabase.PescarZoneData z : ClientAccess.adminPescarZones) {
                if (!z.name.equals(PescarDropsAdminScreen.selectedZone.name)) continue;
                selectedZone = z;
                exists = true;
                break;
            }
            if (!exists) {
                selectedZone = ClientAccess.adminPescarZones.isEmpty() ? null : ClientAccess.adminPescarZones.get(0);
                selectedDrop = null;
            }
        } else if (!ClientAccess.adminPescarZones.isEmpty()) {
            selectedZone = ClientAccess.adminPescarZones.get(0);
            selectedDrop = null;
        }
        if (selectedZone != null) {
            this.selectZone(selectedZone);
        }
    }

    private void selectZone(JobDatabase.PescarZoneData zone) {
        selectedZone = zone;
        List<JobDatabase.PescarDropData> zoneDrops = this.getDropsForSelectedZone();
        boolean dropExists = false;
        if (selectedDrop != null && PescarDropsAdminScreen.selectedDrop.zoneName.equalsIgnoreCase(zone.name)) {
            for (JobDatabase.PescarDropData d : zoneDrops) {
                if (!d.itemId.equals(PescarDropsAdminScreen.selectedDrop.itemId)) continue;
                selectedDrop = d;
                dropExists = true;
                break;
            }
        }
        if (!dropExists) {
            selectedDrop = zoneDrops.isEmpty() ? null : zoneDrops.get(0);
            this.isCreatingNewDrop = false;
        }
        if (selectedDrop != null) {
            this.selectDrop(selectedDrop);
        } else {
            this.clearForm();
        }
    }

    private void selectDrop(JobDatabase.PescarDropData drop) {
        selectedDrop = drop;
        this.isCreatingNewDrop = false;
        if (drop != null) {
            this.itemIdEdit.setValue(drop.itemId);
            this.weightEdit.setValue(String.valueOf(drop.weight));
            this.minQtyEdit.setValue(String.valueOf(drop.minQty));
            this.maxQtyEdit.setValue(String.valueOf(drop.maxQty));
        }
    }

    private void startNewDropCreation() {
        selectedDrop = null;
        this.isCreatingNewDrop = true;
        this.clearForm();
        this.itemIdEdit.setValue("minecraft:cod");
        this.weightEdit.setValue("10");
        this.minQtyEdit.setValue("1");
        this.maxQtyEdit.setValue("1");
    }

    private void clearForm() {
        this.itemIdEdit.setValue("");
        this.weightEdit.setValue("");
        this.minQtyEdit.setValue("");
        this.maxQtyEdit.setValue("");
    }

    private List<JobDatabase.PescarDropData> getDropsForSelectedZone() {
        ArrayList<JobDatabase.PescarDropData> list = new ArrayList<JobDatabase.PescarDropData>();
        if (selectedZone == null) {
            return list;
        }
        for (JobDatabase.PescarDropData d : ClientAccess.adminPescarDrops) {
            if (!d.zoneName.equalsIgnoreCase(PescarDropsAdminScreen.selectedZone.name)) continue;
            list.add(d);
        }
        return list;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void updateWidgetVisibility() {
        boolean showTab2;
        boolean showTab1Form;
        this.itemIdEdit.visible = showTab1Form = activeTab == 1 && selectedZone != null && (selectedDrop != null || this.isCreatingNewDrop);
        this.itemIdEdit.setEditable(this.isCreatingNewDrop);
        this.weightEdit.visible = showTab1Form;
        this.minQtyEdit.visible = showTab1Form;
        this.maxQtyEdit.visible = showTab1Form;
        this.moneyBox.visible = showTab2 = activeTab == 2;
        this.xpBox.visible = showTab2;
        this.levelXpBox.visible = showTab2;
        this.levelBonusBox.visible = showTab2;
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        block10: {
            float scaleY;
            float scaleX;
            block11: {
                scaleX = (float)this.width / 640.0f;
                scaleY = (float)this.height / 360.0f;
                int virtualMouseX = (int)((float)mouseX / scaleX);
                int virtualMouseY = (int)((float)mouseY / scaleY);
                this.updateWidgetVisibility();
                this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16052455, -14804149);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
                guiGraphics.fill(20, 20, 620, 340, -653915372);
                this.renderThinBorder(guiGraphics, 20, 20, 600, 320, 0x1AFFFFFF);
                this.drawScaledString(guiGraphics, "\u00a7lADMIN PESCAR", 35, 30, 0.95f, -13058568);
                this.drawScaledString(guiGraphics, "Configurare statii, zone, dropuri si economie", 35, 42, 0.5f, -7035976);
                this.renderTabs(guiGraphics, virtualMouseX, virtualMouseY);
                if (activeTab == 0) {
                    this.renderStatiiContent(guiGraphics, virtualMouseX, virtualMouseY);
                } else if (activeTab == 1) {
                    this.renderZoneDropContent(guiGraphics, virtualMouseX, virtualMouseY);
                } else if (activeTab == 2) {
                    this.renderSettingsContent(guiGraphics, virtualMouseX, virtualMouseY);
                }
                guiGraphics.pose().popPose();
                super.render(guiGraphics, mouseX, mouseY, partialTick);
                if (activeTab != 1) break block10;
                if (selectedZone == null) break block10;
                if (this.isCreatingNewDrop) break block11;
                if (selectedDrop == null) break block10;
            }
            Inventory inv = Minecraft.getInstance().player.getInventory();
            int invStartX = 444;
            int invStartY = 202;
            int slotSize = 18;
            for (int row = 0; row < 4; ++row) {
                for (int col = 0; col < 9; ++col) {
                    ItemStack stack;
                    boolean isHover;
                    int slotIndex = row < 3 ? 9 + row * 9 + col : col;
                    int slotX = (int)((float)(invStartX + col * slotSize) * scaleX);
                    int slotY = (int)((float)(invStartY + row * slotSize) * scaleY);
                    boolean bl = isHover = mouseX >= slotX && (float)mouseX <= (float)slotX + (float)slotSize * scaleX && mouseY >= slotY && (float)mouseY <= (float)slotY + (float)slotSize * scaleY;
                    if (!isHover || (stack = inv.getItem(slotIndex)).isEmpty()) continue;
                    guiGraphics.renderTooltip(this.font, stack, mouseX, mouseY);
                }
            }
        }
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        for (int i = 0; i < TABS.length; ++i) {
            int bgCol;
            boolean isHover;
            boolean isSelected = activeTab == i;
            boolean bl = isHover = mX >= TAB_X[i] && mX <= TAB_X[i] + TAB_W[i] && mY >= 25 && mY <= 41;
            int n = isSelected ? 0x1EFFFFFF : (bgCol = isHover ? 0xAFFFFFF : 0);
            int textCol = isSelected ? -13058568 : (isHover ? -1906448 : -7035976);
            gui.fill(TAB_X[i], 25, TAB_X[i] + TAB_W[i], 41, bgCol);
            this.renderThinBorder(gui, TAB_X[i], 25, TAB_W[i], 16, isSelected ? 1077460472 : 0x10FFFFFF);
            this.drawCenteredScaledString(gui, TABS[i], TAB_X[i] + TAB_W[i] / 2, 30, 0.55f, textCol);
            if (!isSelected) continue;
            gui.fill(TAB_X[i] + 4, 39, TAB_X[i] + TAB_W[i] - 4, 41, -13058568);
        }
    }

    private void renderStatiiContent(GuiGraphics gui, int mX, int mY) {
        List<JobDatabase.StationData> stations = ClientAccess.adminPescarStations;
        int listStartY = 60;
        int itemH = 35;
        int visibleH = 270;
        int totalH = stations.size() * itemH;
        this.maxStationScroll = Math.max(0, totalH - visibleH);
        if (stationScroll > this.maxStationScroll) {
            stationScroll = this.maxStationScroll;
        }
        double sScaleX = (double)Minecraft.getInstance().getWindow().getWidth() / 640.0;
        double sScaleY = (double)Minecraft.getInstance().getWindow().getHeight() / 360.0;
        int scissorX = (int)(35.0 * sScaleX);
        int scissorY = (int)(30.0 * sScaleY);
        int scissorW = (int)(570.0 * sScaleX);
        int scissorH = (int)(270.0 * sScaleY);
        RenderSystem.enableScissor((int)scissorX, (int)scissorY, (int)scissorW, (int)scissorH);
        for (int i = 0; i < stations.size(); ++i) {
            JobDatabase.StationData s = stations.get(i);
            int cy = listStartY + i * itemH - (int)stationScroll;
            gui.fill(35, cy, 605, cy + 30, 0xFFFFFFF);
            this.renderThinBorder(gui, 35, cy, 570, 30, 0x10FFFFFF);
            this.drawScaledString(gui, s.name + " (" + s.type + ")", 45, cy + 5, 0.65f, -1);
            this.drawScaledString(gui, String.format("X: %.1f, Y: %.1f, Z: %.1f | Yaw: %.0f | Lume: %s", s.x, s.y, s.z, Float.valueOf(s.yaw), s.world), 45, cy + 17, 0.48f, -7035976);
            boolean isTpHover = mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24;
            int tpBg = isTpHover ? -15681151 : -16411031;
            gui.fill(510, cy + 6, 540, cy + 24, tpBg);
            this.drawCenteredScaledString(gui, "TP", 525, cy + 11, 0.52f, -1);
            boolean isDelHover = mX >= 545 && mX <= 595 && mY >= cy + 6 && mY <= cy + 24;
            int delBg = isDelHover ? -1096636 : -2349530;
            gui.fill(545, cy + 6, 595, cy + 24, delBg);
            this.drawCenteredScaledString(gui, "STERGE", 570, cy + 11, 0.52f, -1);
        }
        RenderSystem.disableScissor();
        if (this.maxStationScroll > 0.0f) {
            gui.fill(610, 60, 613, 330, 0x1AFFFFFF);
            int handleH = Math.max(15, 72900 / totalH);
            int handleY = 60 + (int)(stationScroll / this.maxStationScroll * (float)(270 - handleH));
            gui.fill(610, handleY, 613, handleY + handleH, -13058568);
        }
    }

    private void renderZoneDropContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(30, 56, 180, 330, -352188905);
        this.renderThinBorder(gui, 30, 56, 150, 274, 0x1AFFFFFF);
        gui.fill(180, 56, 430, 330, -837871830);
        this.renderThinBorder(gui, 180, 56, 250, 274, 0x1AFFFFFF);
        gui.fill(430, 56, 610, 330, -452260071);
        this.renderThinBorder(gui, 430, 56, 180, 274, 0x1AFFFFFF);
        this.renderSidebarZones(gui, mX, mY);
        this.renderMiddleDrops(gui, mX, mY);
        this.renderRightForm(gui, mX, mY);
    }

    private void renderSidebarZones(GuiGraphics gui, int mX, int mY) {
        int startY = 60;
        int itemH = 24;
        int visibleH = 260;
        List<JobDatabase.PescarZoneData> zones = ClientAccess.adminPescarZones;
        this.maxZoneScroll = Math.max(0, zones.size() * itemH - visibleH);
        if (zoneScroll > this.maxZoneScroll) {
            zoneScroll = this.maxZoneScroll;
        }
        double scaleX = (double)Minecraft.getInstance().getWindow().getWidth() / 640.0;
        double scaleY = (double)Minecraft.getInstance().getWindow().getHeight() / 360.0;
        int scissorX = (int)(30.0 * scaleX);
        int scissorY = (int)((double)(360.0f - (float)startY - (float)visibleH) * scaleY);
        int scissorH = (int)((double)visibleH * scaleY);
        int scissorW = (int)(150.0 * scaleX);
        RenderSystem.enableScissor((int)scissorX, (int)scissorY, (int)scissorW, (int)scissorH);
        for (int i = 0; i < zones.size(); ++i) {
            int bgCol;
            boolean isHover;
            JobDatabase.PescarZoneData zone = zones.get(i);
            int cy = startY + i * itemH - (int)zoneScroll;
            boolean isSelected = selectedZone == zone;
            boolean bl = isHover = mX >= 36 && mX <= 174 && mY >= cy && mY <= cy + itemH - 2 && mY >= startY && mY <= startY + visibleH;
            int n = isSelected ? 586105924 : (bgCol = isHover ? 0x1AFFFFFF : 0);
            int borderCol = isSelected ? 1089422404 : (isHover ? 0x10FFFFFF : 0);
            int textCol = isSelected ? -1 : -7035976;
            gui.fill(36, cy, 174, cy + itemH - 2, bgCol);
            if (borderCol != 0) {
                this.renderThinBorder(gui, 36, cy, 138, itemH - 2, borderCol);
            }
            this.drawScaledString(gui, zone.name, 42, cy + 6, 0.65f, textCol);
        }
        RenderSystem.disableScissor();
    }

    private void renderMiddleDrops(GuiGraphics gui, int mX, int mY) {
        int addBg;
        boolean isAddHover;
        if (selectedZone == null) {
            this.drawCenteredScaledString(gui, "Alege o zona", 305, 170, 0.65f, -10193781);
            return;
        }
        int startY = 60;
        int itemH = 26;
        int visibleH = 230;
        List<JobDatabase.PescarDropData> drops = this.getDropsForSelectedZone();
        this.maxDropScroll = Math.max(0, (drops.size() + 1) * itemH - visibleH);
        if (dropScroll > this.maxDropScroll) {
            dropScroll = this.maxDropScroll;
        }
        double scaleX = (double)Minecraft.getInstance().getWindow().getWidth() / 640.0;
        double scaleY = (double)Minecraft.getInstance().getWindow().getHeight() / 360.0;
        int scissorX = (int)(180.0 * scaleX);
        int scissorY = (int)((double)(360.0f - (float)startY - (float)visibleH) * scaleY);
        int scissorH = (int)((double)visibleH * scaleY);
        int scissorW = (int)(250.0 * scaleX);
        RenderSystem.enableScissor((int)scissorX, (int)scissorY, (int)scissorW, (int)scissorH);
        for (int i = 0; i < drops.size(); ++i) {
            int bgCol;
            boolean isHover;
            JobDatabase.PescarDropData drop = drops.get(i);
            int cy = startY + i * itemH - (int)dropScroll;
            boolean isSelected = selectedDrop == drop && !this.isCreatingNewDrop;
            boolean bl = isHover = mX >= 190 && mX <= 420 && mY >= cy && mY <= cy + itemH - 2 && mY >= startY && mY <= startY + visibleH;
            int n = isSelected ? 574143992 : (bgCol = isHover ? 0x14FFFFFF : 0xCFFFFFF);
            int borderCol = isSelected ? 1077460472 : (isHover ? 0x1AFFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -1 : -1906448;
            gui.fill(190, cy, 420, cy + itemH - 2, bgCol);
            this.renderThinBorder(gui, 190, cy, 230, itemH - 2, borderCol);
            Object displayName = drop.itemId;
            Item itemObj = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(drop.itemId));
            if (itemObj != null && itemObj != Items.AIR) {
                displayName = new ItemStack((ItemLike)itemObj).getHoverName().getString();
            } else if (((String)displayName).contains(":")) {
                displayName = ((String)displayName).substring(((String)displayName).indexOf(":") + 1);
            }
            if (((String)displayName).length() > 14) {
                displayName = ((String)displayName).substring(0, 12) + "...";
            }
            this.drawScaledString(gui, (String)displayName, 198, cy + 8, 0.6f, textCol);
            String wStr = "W:" + drop.weight + " Q:" + drop.minQty + "-" + drop.maxQty;
            int wStrW = (int)((float)this.font.width(wStr) * 0.46f);
            this.drawScaledString(gui, wStr, 412 - wStrW, cy + 9, 0.46f, -7035976);
        }
        int addBtnY = startY + drops.size() * itemH - (int)dropScroll;
        boolean bl = isAddHover = mX >= 190 && mX <= 420 && mY >= addBtnY && mY <= addBtnY + itemH - 2 && mY >= startY && mY <= startY + visibleH;
        int n = this.isCreatingNewDrop ? 571521409 : (addBg = isAddHover ? 0x22FFFFFF : 0xAFFFFFF);
        int addBrd = this.isCreatingNewDrop ? 1427159425 : (isAddHover ? 0x33FFFFFF : 0x10FFFFFF);
        gui.fill(190, addBtnY, 420, addBtnY + itemH - 2, addBg);
        this.renderThinBorder(gui, 190, addBtnY, 230, itemH - 2, addBrd);
        this.drawCenteredScaledString(gui, "+ ADAUGA DROP NOU", 305, addBtnY + 8, 0.58f, this.isCreatingNewDrop ? -13315175 : -7035976);
        RenderSystem.disableScissor();
        int delZoneY = 300;
        boolean hoverDelZone = mX >= 190 && mX <= 420 && mY >= delZoneY && mY <= delZoneY + 22;
        int delBg = hoverDelZone ? -1096636 : -1427159996;
        gui.fill(190, delZoneY, 420, delZoneY + 22, delBg);
        this.renderThinBorder(gui, 190, delZoneY, 230, 22, 0x60FFFFFF);
        this.drawCenteredScaledString(gui, "STERGE ZONA", 305, delZoneY + 6, 0.58f, -1);
    }

    private void renderRightForm(GuiGraphics gui, int mX, int mY) {
        if (selectedZone == null) {
            return;
        }
        if (!this.isCreatingNewDrop && selectedDrop == null) {
            this.drawCenteredScaledString(gui, "Alege un drop", 520, 170, 0.65f, -10193781);
            return;
        }
        this.drawScaledString(gui, "REGISTRY ITEM ID", 440, 56, 0.5f, -7035976);
        this.drawScaledString(gui, "PONDERE WEIGHT", 440, 90, 0.5f, -7035976);
        this.drawScaledString(gui, "MIN QTY", 440, 124, 0.5f, -7035976);
        this.drawScaledString(gui, "MAX QTY", 440, 158, 0.5f, -7035976);
        this.drawScaledString(gui, "CLICK PT. ITEM ID", 440, 192, 0.5f, -680437);
        Inventory inv = Minecraft.getInstance().player.getInventory();
        int invStartX = 444;
        int invStartY = 202;
        int slotSize = 18;
        for (int row = 0; row < 4; ++row) {
            for (int col = 0; col < 9; ++col) {
                ItemStack stack;
                boolean isHover;
                int slotIndex = row < 3 ? 9 + row * 9 + col : col;
                int slotX = invStartX + col * slotSize;
                int slotY = invStartY + row * slotSize;
                gui.fill(slotX, slotY, slotX + slotSize - 1, slotY + slotSize - 1, 504305450);
                this.renderThinBorder(gui, slotX, slotY, slotSize, slotSize, 0x1AFFFFFF);
                boolean bl = isHover = mX >= slotX && mX <= slotX + slotSize && mY >= slotY && mY <= slotY + slotSize;
                if (isHover) {
                    gui.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, 0x22FFFFFF);
                }
                if ((stack = inv.getItem(slotIndex)).isEmpty()) continue;
                gui.renderItem(stack, slotX + 1, slotY + 1);
                gui.renderItemDecorations(this.font, stack, slotX + 1, slotY + 1);
            }
        }
        int btnY = 280;
        int btnH = 20;
        boolean hoverSave = mX >= 435 && mX <= 515 && mY >= btnY && mY <= btnY + btnH;
        int saveBg = hoverSave ? -16411031 : -15681151;
        gui.fill(435, btnY, 515, btnY + btnH, saveBg);
        this.renderThinBorder(gui, 435, btnY, 80, btnH, 0x60FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA", 475, btnY + 6, 0.55f, -1);
        boolean hoverDel = mX >= 525 && mX <= 605 && mY >= btnY && mY <= btnY + btnH;
        int delBg = hoverDel ? -4645860 : -1096636;
        gui.fill(525, btnY, 605, btnY + btnH, delBg);
        this.renderThinBorder(gui, 525, btnY, 80, btnH, 0x60FFFFFF);
        String cancelText = this.isCreatingNewDrop ? "ANULEAZA" : "STERGE";
        this.drawCenteredScaledString(gui, cancelText, 565, btnY + 6, 0.55f, -1);
    }

    private void renderSettingsContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(35, 60, 145, 330, 0xFFFFFFF);
        this.renderThinBorder(gui, 35, 60, 110, 270, 0x15FFFFFF);
        this.drawCenteredScaledString(gui, "NIVELE JOB", 90, 65, 0.55f, -13058568);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            boolean isHover;
            int cy = 76 + (i - 1) * 24;
            boolean isSelected = selectedLevel == i;
            boolean bl = isHover = mX >= 43 && mX <= 137 && mY >= cy && mY <= cy + 20;
            int n = isSelected ? 574143992 : (bgCol = isHover ? 0x10FFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -13058568 : (isHover ? -1906448 : -7035976);
            gui.fill(43, cy, 137, cy + 20, bgCol);
            this.renderThinBorder(gui, 43, cy, 94, 20, isSelected ? 1345895928 : 0x5FFFFFF);
            this.drawCenteredScaledString(gui, "Nivelul " + i, 90, cy + 6, 0.55f, textCol);
        }
        gui.fill(155, 60, 605, 330, 0xAFFFFFF);
        this.renderThinBorder(gui, 155, 60, 450, 270, 0x15FFFFFF);
        this.drawScaledString(gui, "SETARI GENERALE", 170, 65, 0.65f, -13058568);
        this.drawScaledString(gui, "Plata per peste ($):", 170, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "XP per peste:", 170, 114, 0.55f, -1906448);
        this.drawScaledString(gui, "SETARI NIVEL " + selectedLevel, 390, 65, 0.65f, -13058568);
        this.drawScaledString(gui, "XP necesar lvl up:", 390, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "Bonus plata peste:", 390, 114, 0.55f, -1906448);
        boolean isSaveHover = mX >= 270 && mX <= 490 && mY >= 270 && mY <= 295;
        int saveBg = isSaveHover ? -13058568 : -16612153;
        gui.fill(270, 270, 490, 295, saveBg);
        this.renderThinBorder(gui, 270, 270, 220, 25, 0x40FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA SETARI", 380, 278, 0.65f, -1);
    }

    private void saveSettings() {
        try {
            double money = Double.parseDouble(this.moneyBox.getValue().replace(",", "."));
            int xp = Integer.parseInt(this.xpBox.getValue());
            this.saveActiveLevelState();
            ModNetwork.sendToServer(new PacketSavePescarAdminSettings(money, xp, ClientAccess.adminPescarLevelConfigs));
        }
        catch (NumberFormatException ignored) {
            ClientAccess.showNotificationWithSound("Formatul numerelor este invalid!", true);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int i;
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            for (i = 0; i < TABS.length; ++i) {
                if (mX < TAB_X[i] || mX > TAB_X[i] + TAB_W[i] || mY < 25 || mY > 41) continue;
                if (activeTab == 2) {
                    this.saveActiveLevelState();
                }
                activeTab = i;
                this.playClickSound();
                return true;
            }
            if (activeTab == 0) {
                List<JobDatabase.StationData> stations = ClientAccess.adminPescarStations;
                int listStartY = 60;
                int itemH = 35;
                for (int i2 = 0; i2 < stations.size(); ++i2) {
                    int cy = listStartY + i2 * itemH - (int)stationScroll;
                    if (cy + 6 < 60 || cy + 24 > 330) continue;
                    if (mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24) {
                        this.playClickSound();
                        JobDatabase.StationData s = stations.get(i2);
                        ModNetwork.sendToServer(new PacketRequestPescarAdminAction("TELEPORT", "", s.x, s.y, s.z));
                        return true;
                    }
                    if (mX < 545 || mX > 595 || mY < cy + 6 || mY > cy + 24) continue;
                    this.playClickSound();
                    JobDatabase.StationData s = stations.get(i2);
                    ModNetwork.sendToServer(new PacketRequestPescarAdminAction("DELETE_STATION", s.name, 0.0, 0.0, 0.0));
                    return true;
                }
            }
            if (activeTab == 1) {
                int zoneStartY = 60;
                int zoneItemH = 24;
                int zoneVisibleH = 260;
                List<JobDatabase.PescarZoneData> zones = ClientAccess.adminPescarZones;
                for (int i3 = 0; i3 < zones.size(); ++i3) {
                    int cy = zoneStartY + i3 * zoneItemH - (int)zoneScroll;
                    if (mX < 36 || mX > 174 || mY < cy || mY > cy + zoneItemH - 2 || mY < zoneStartY || mY > zoneStartY + zoneVisibleH) continue;
                    this.playClickSound();
                    this.selectZone(zones.get(i3));
                    return true;
                }
                if (selectedZone != null) {
                    int dropStartY = 60;
                    int dropItemH = 26;
                    int dropVisibleH = 230;
                    List<JobDatabase.PescarDropData> drops = this.getDropsForSelectedZone();
                    for (int i4 = 0; i4 < drops.size(); ++i4) {
                        int cy = dropStartY + i4 * dropItemH - (int)dropScroll;
                        if (mX < 190 || mX > 420 || mY < cy || mY > cy + dropItemH - 2 || mY < dropStartY || mY > dropStartY + dropVisibleH) continue;
                        this.playClickSound();
                        this.selectDrop(drops.get(i4));
                        return true;
                    }
                    int addBtnY = dropStartY + drops.size() * dropItemH - (int)dropScroll;
                    if (mX >= 190 && mX <= 420 && mY >= addBtnY && mY <= addBtnY + dropItemH - 2 && mY >= dropStartY && mY <= dropStartY + dropVisibleH) {
                        this.playClickSound();
                        this.startNewDropCreation();
                        return true;
                    }
                    int delZoneY = 300;
                    if (mX >= 190 && mX <= 420 && mY >= delZoneY && mY <= delZoneY + 22) {
                        this.playClickSound();
                        ModNetwork.sendToServer(new PacketRequestPescarAdminAction("DELETE_ZONE", PescarDropsAdminScreen.selectedZone.name, "", 0, 0, 0));
                        selectedZone = null;
                        selectedDrop = null;
                        this.isCreatingNewDrop = false;
                        this.clearForm();
                        return true;
                    }
                    if (this.isCreatingNewDrop || selectedDrop != null) {
                        int invStartX = 444;
                        int invStartY = 202;
                        int slotSize = 18;
                        if (mX >= invStartX && mX <= invStartX + 9 * slotSize && mY >= invStartY && mY <= invStartY + 4 * slotSize) {
                            int col = (mX - invStartX) / slotSize;
                            int row = (mY - invStartY) / slotSize;
                            if (col >= 0 && col < 9 && row >= 0 && row < 4) {
                                int slotIndex = row < 3 ? 9 + row * 9 + col : col;
                                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slotIndex);
                                if (!stack.isEmpty()) {
                                    this.playClickSound();
                                    String registryName = ForgeRegistries.ITEMS.getKey((Object)stack.getItem()).toString();
                                    this.itemIdEdit.setValue(registryName);
                                    return true;
                                }
                            }
                        }
                        int btnY = 280;
                        int btnH = 20;
                        if (mX >= 435 && mX <= 515 && mY >= btnY && mY <= btnY + btnH) {
                            String itemId = this.itemIdEdit.getValue().trim();
                            String weightStr = this.weightEdit.getValue().trim();
                            String minQtyStr = this.minQtyEdit.getValue().trim();
                            String maxQtyStr = this.maxQtyEdit.getValue().trim();
                            if (itemId.isEmpty() || weightStr.isEmpty() || minQtyStr.isEmpty() || maxQtyStr.isEmpty()) {
                                return true;
                            }
                            try {
                                int weight = Integer.parseInt(weightStr);
                                int minQty = Integer.parseInt(minQtyStr);
                                int maxQty = Integer.parseInt(maxQtyStr);
                                this.playClickSound();
                                ModNetwork.sendToServer(new PacketRequestPescarAdminAction("ADD_DROP", PescarDropsAdminScreen.selectedZone.name, itemId, weight, minQty, maxQty));
                                this.isCreatingNewDrop = false;
                            }
                            catch (NumberFormatException numberFormatException) {
                                // empty catch block
                            }
                            return true;
                        }
                        if (mX >= 525 && mX <= 605 && mY >= btnY && mY <= btnY + btnH) {
                            this.playClickSound();
                            if (this.isCreatingNewDrop) {
                                this.isCreatingNewDrop = false;
                                this.selectZone(selectedZone);
                            } else {
                                ModNetwork.sendToServer(new PacketRequestPescarAdminAction("REMOVE_DROP", PescarDropsAdminScreen.selectedZone.name, PescarDropsAdminScreen.selectedDrop.itemId, 0, 0, 0));
                                selectedDrop = null;
                                this.clearForm();
                            }
                            return true;
                        }
                    }
                }
            }
            if (activeTab == 2) {
                for (i = 1; i <= 10; ++i) {
                    int cy = 76 + (i - 1) * 24;
                    if (mX < 43 || mX > 137 || mY < cy || mY > cy + 20) continue;
                    this.playClickSound();
                    this.loadLevelState(i);
                    return true;
                }
                if (mX >= 270 && mX <= 490 && mY >= 270 && mY <= 295) {
                    this.playClickSound();
                    this.saveSettings();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scaleX = (float)this.width / 640.0f;
        int mX = (int)(mouseX / (double)scaleX);
        if (activeTab == 0) {
            if ((stationScroll = (float)((double)stationScroll - delta * 12.0)) < 0.0f) {
                stationScroll = 0.0f;
            }
            if (stationScroll > this.maxStationScroll) {
                stationScroll = this.maxStationScroll;
            }
            return true;
        }
        if (activeTab == 1) {
            if (mX < 180) {
                if ((zoneScroll = (float)((double)zoneScroll - delta * 12.0)) < 0.0f) {
                    zoneScroll = 0.0f;
                }
                if (zoneScroll > this.maxZoneScroll) {
                    zoneScroll = this.maxZoneScroll;
                }
                return true;
            }
            if (mX >= 180 && mX < 430) {
                if ((dropScroll = (float)((double)dropScroll - delta * 12.0)) < 0.0f) {
                    dropScroll = 0.0f;
                }
                if (dropScroll > this.maxDropScroll) {
                    dropScroll = this.maxDropScroll;
                }
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.playClickSound();
            Minecraft.getInstance().setScreen((Screen)new PescarScreen());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aT = (float)(colorTop >> 24 & 0xFF) / 255.0f;
        float rT = (float)(colorTop >> 16 & 0xFF) / 255.0f;
        float gT = (float)(colorTop >> 8 & 0xFF) / 255.0f;
        float bT = (float)(colorTop & 0xFF) / 255.0f;
        float aB = (float)(colorBottom >> 24 & 0xFF) / 255.0f;
        float rB = (float)(colorBottom >> 16 & 0xFF) / 255.0f;
        float gB = (float)(colorBottom >> 8 & 0xFF) / 255.0f;
        float bB = (float)(colorBottom & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }
}
