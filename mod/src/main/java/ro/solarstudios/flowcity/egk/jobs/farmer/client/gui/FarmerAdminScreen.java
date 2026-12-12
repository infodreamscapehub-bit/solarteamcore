package ro.solarstudios.flowcity.egk.jobs.farmer.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketFarmerAdminAction;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSaveFarmerAdminSettings;
import org.joml.Matrix4f;

public class FarmerAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static int activeTab = 0;
    private static int selectedLevel = 1;
    private EditBox plantingPriceEdit;
    private EditBox fertilizingPriceEdit;
    private EditBox plantingXpEdit;
    private EditBox plantingXpUnitEdit;
    private EditBox fertilizingXpEdit;
    private EditBox fertilizingXpUnitEdit;
    private EditBox safetyDistanceEdit;
    private EditBox levelXpEdit;
    private EditBox wheatPriceEdit;
    private EditBox potatoPriceEdit;
    private EditBox carrotPriceEdit;
    private EditBox seedsPriceEdit;
    private EditBox wheatUnitEdit;
    private EditBox potatoUnitEdit;
    private EditBox carrotUnitEdit;
    private EditBox seedsUnitEdit;
    private EditBox wheatXpEdit;
    private EditBox potatoXpEdit;
    private EditBox carrotXpEdit;
    private EditBox seedsXpEdit;
    private EditBox wheatXpUnitEdit;
    private EditBox potatoXpUnitEdit;
    private EditBox carrotXpUnitEdit;
    private EditBox seedsXpUnitEdit;
    private int tempEngineStage = 1;
    private int tempWheelStage = 1;
    private static float scrollAmount = 0.0f;
    private float maxScroll = 0.0f;

    public FarmerAdminScreen() {
        super((Component)Component.literal((String)"Farmer Admin Panel"));
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        this.plantingPriceEdit = new EditBox(this.font, (int)(290.0f * scaleX), (int)(80.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Planting Price"));
        this.plantingPriceEdit.setMaxLength(8);
        this.plantingPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerPlantingPrice));
        this.addRenderableWidget(this.plantingPriceEdit);
        this.fertilizingPriceEdit = new EditBox(this.font, (int)(290.0f * scaleX), (int)(110.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Fertilizing Price"));
        this.fertilizingPriceEdit.setMaxLength(8);
        this.fertilizingPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerFertilizingPrice));
        this.addRenderableWidget(this.fertilizingPriceEdit);
        this.plantingXpEdit = new EditBox(this.font, (int)(250.0f * scaleX), (int)(140.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Planting XP"));
        this.plantingXpEdit.setMaxLength(6);
        this.plantingXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerPlantingXp));
        this.addRenderableWidget(this.plantingXpEdit);
        this.plantingXpUnitEdit = new EditBox(this.font, (int)(320.0f * scaleX), (int)(140.0f * scaleY), (int)(40.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Planting XP Unit"));
        this.plantingXpUnitEdit.setMaxLength(6);
        this.plantingXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerPlantingXpUnit));
        this.addRenderableWidget(this.plantingXpUnitEdit);
        this.fertilizingXpEdit = new EditBox(this.font, (int)(250.0f * scaleX), (int)(170.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Fertilizing XP"));
        this.fertilizingXpEdit.setMaxLength(6);
        this.fertilizingXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerFertilizingXp));
        this.addRenderableWidget(this.fertilizingXpEdit);
        this.fertilizingXpUnitEdit = new EditBox(this.font, (int)(320.0f * scaleX), (int)(170.0f * scaleY), (int)(40.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Fertilizing XP Unit"));
        this.fertilizingXpUnitEdit.setMaxLength(6);
        this.fertilizingXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerFertilizingXpUnit));
        this.addRenderableWidget(this.fertilizingXpUnitEdit);
        this.safetyDistanceEdit = new EditBox(this.font, (int)(290.0f * scaleX), (int)(200.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Safety Distance"));
        this.safetyDistanceEdit.setMaxLength(6);
        this.safetyDistanceEdit.setValue(String.valueOf(ClientAccess.adminFarmerSafetyDistance));
        this.addRenderableWidget(this.safetyDistanceEdit);
        this.levelXpEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(80.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Lvl XP"));
        this.levelXpEdit.setMaxLength(6);
        this.addRenderableWidget(this.levelXpEdit);
        this.wheatPriceEdit = new EditBox(this.font, (int)(210.0f * scaleX), (int)(96.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Wheat Price"));
        this.wheatPriceEdit.setMaxLength(8);
        this.wheatPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerPriceWheat));
        this.addRenderableWidget(this.wheatPriceEdit);
        this.wheatUnitEdit = new EditBox(this.font, (int)(285.0f * scaleX), (int)(96.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Wheat Unit"));
        this.wheatUnitEdit.setMaxLength(6);
        this.wheatUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerUnitWheat));
        this.addRenderableWidget(this.wheatUnitEdit);
        this.wheatXpEdit = new EditBox(this.font, (int)(355.0f * scaleX), (int)(96.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Wheat XP"));
        this.wheatXpEdit.setMaxLength(6);
        this.wheatXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpWheat));
        this.addRenderableWidget(this.wheatXpEdit);
        this.wheatXpUnitEdit = new EditBox(this.font, (int)(430.0f * scaleX), (int)(96.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Wheat XP Unit"));
        this.wheatXpUnitEdit.setMaxLength(6);
        this.wheatXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpUnitWheat));
        this.addRenderableWidget(this.wheatXpUnitEdit);
        this.potatoPriceEdit = new EditBox(this.font, (int)(210.0f * scaleX), (int)(126.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Potato Price"));
        this.potatoPriceEdit.setMaxLength(8);
        this.potatoPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerPricePotato));
        this.addRenderableWidget(this.potatoPriceEdit);
        this.potatoUnitEdit = new EditBox(this.font, (int)(285.0f * scaleX), (int)(126.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Potato Unit"));
        this.potatoUnitEdit.setMaxLength(6);
        this.potatoUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerUnitPotato));
        this.addRenderableWidget(this.potatoUnitEdit);
        this.potatoXpEdit = new EditBox(this.font, (int)(355.0f * scaleX), (int)(126.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Potato XP"));
        this.potatoXpEdit.setMaxLength(6);
        this.potatoXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpPotato));
        this.addRenderableWidget(this.potatoXpEdit);
        this.potatoXpUnitEdit = new EditBox(this.font, (int)(430.0f * scaleX), (int)(126.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Potato XP Unit"));
        this.potatoXpUnitEdit.setMaxLength(6);
        this.potatoXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpUnitPotato));
        this.addRenderableWidget(this.potatoXpUnitEdit);
        this.carrotPriceEdit = new EditBox(this.font, (int)(210.0f * scaleX), (int)(156.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Carrot Price"));
        this.carrotPriceEdit.setMaxLength(8);
        this.carrotPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerPriceCarrot));
        this.addRenderableWidget(this.carrotPriceEdit);
        this.carrotUnitEdit = new EditBox(this.font, (int)(285.0f * scaleX), (int)(156.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Carrot Unit"));
        this.carrotUnitEdit.setMaxLength(6);
        this.carrotUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerUnitCarrot));
        this.addRenderableWidget(this.carrotUnitEdit);
        this.carrotXpEdit = new EditBox(this.font, (int)(355.0f * scaleX), (int)(156.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Carrot XP"));
        this.carrotXpEdit.setMaxLength(6);
        this.carrotXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpCarrot));
        this.addRenderableWidget(this.carrotXpEdit);
        this.carrotXpUnitEdit = new EditBox(this.font, (int)(430.0f * scaleX), (int)(156.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Carrot XP Unit"));
        this.carrotXpUnitEdit.setMaxLength(6);
        this.carrotXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpUnitCarrot));
        this.addRenderableWidget(this.carrotXpUnitEdit);
        this.seedsPriceEdit = new EditBox(this.font, (int)(210.0f * scaleX), (int)(186.0f * scaleY), (int)(45.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Seeds Price"));
        this.seedsPriceEdit.setMaxLength(8);
        this.seedsPriceEdit.setValue(String.valueOf(ClientAccess.adminFarmerPriceSeeds));
        this.addRenderableWidget(this.seedsPriceEdit);
        this.seedsUnitEdit = new EditBox(this.font, (int)(285.0f * scaleX), (int)(186.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Seeds Unit"));
        this.seedsUnitEdit.setMaxLength(6);
        this.seedsUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerUnitSeeds));
        this.addRenderableWidget(this.seedsUnitEdit);
        this.seedsXpEdit = new EditBox(this.font, (int)(355.0f * scaleX), (int)(186.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Seeds XP"));
        this.seedsXpEdit.setMaxLength(6);
        this.seedsXpEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpSeeds));
        this.addRenderableWidget(this.seedsXpEdit);
        this.seedsXpUnitEdit = new EditBox(this.font, (int)(430.0f * scaleX), (int)(186.0f * scaleY), (int)(35.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Seeds XP Unit"));
        this.seedsXpUnitEdit.setMaxLength(6);
        this.seedsXpUnitEdit.setValue(String.valueOf(ClientAccess.adminFarmerXpUnitSeeds));
        this.addRenderableWidget(this.seedsXpUnitEdit);
        this.loadLevelState(selectedLevel);
    }

    private void saveActiveLevelState() {
        if (selectedLevel < 1 || selectedLevel > 10 || ClientAccess.adminFarmerLevelConfigs.size() < selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpEdit.getValue());
            EconomyConfig.FarmerLevelConfig cfg = ClientAccess.adminFarmerLevelConfigs.get(selectedLevel - 1);
            cfg.xpRequired = xp;
            cfg.engineStage = this.tempEngineStage;
            cfg.wheelStage = this.tempWheelStage;
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void loadLevelState(int level) {
        this.saveActiveLevelState();
        selectedLevel = level;
        if (level >= 1 && level <= 10 && ClientAccess.adminFarmerLevelConfigs.size() >= level) {
            EconomyConfig.FarmerLevelConfig cfg = ClientAccess.adminFarmerLevelConfigs.get(level - 1);
            this.levelXpEdit.setValue(String.valueOf(cfg.xpRequired));
            this.tempEngineStage = cfg.engineStage;
            this.tempWheelStage = cfg.wheelStage;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)((float)mouseX / scaleX);
        int mY = (int)((float)mouseY / scaleY);
        boolean isSettings = activeTab == 3;
        boolean isPrices = activeTab == 4;
        this.plantingPriceEdit.visible = isSettings;
        this.fertilizingPriceEdit.visible = isSettings;
        this.plantingXpEdit.visible = isSettings;
        this.plantingXpUnitEdit.visible = isSettings;
        this.fertilizingXpEdit.visible = isSettings;
        this.fertilizingXpUnitEdit.visible = isSettings;
        this.safetyDistanceEdit.visible = isSettings;
        this.levelXpEdit.visible = isSettings;
        this.wheatPriceEdit.visible = isPrices;
        this.potatoPriceEdit.visible = isPrices;
        this.carrotPriceEdit.visible = isPrices;
        this.seedsPriceEdit.visible = isPrices;
        this.wheatUnitEdit.visible = isPrices;
        this.potatoUnitEdit.visible = isPrices;
        this.carrotUnitEdit.visible = isPrices;
        this.seedsUnitEdit.visible = isPrices;
        this.wheatXpEdit.visible = isPrices;
        this.potatoXpEdit.visible = isPrices;
        this.carrotXpEdit.visible = isPrices;
        this.seedsXpEdit.visible = isPrices;
        this.wheatXpUnitEdit.visible = isPrices;
        this.potatoXpUnitEdit.visible = isPrices;
        this.carrotXpUnitEdit.visible = isPrices;
        this.seedsXpUnitEdit.visible = isPrices;
        this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16051680, -15264976);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        guiGraphics.fill(20, 20, 620, 340, -653915372);
        this.renderThinBorder(guiGraphics, 20, 20, 600, 320, 0x1AFFFFFF);
        this.drawScaledString(guiGraphics, "\u00a7l\u2699 ADMIN FERMIER", 35, 30, 0.95f, -15681151);
        this.drawScaledString(guiGraphics, "Configurare statii, terenuri si zone de siguranta", 35, 42, 0.5f, -7035976);
        this.renderTabs(guiGraphics, mX, mY);
        if (activeTab >= 0 && activeTab <= 2) {
            this.renderListContent(guiGraphics, mX, mY);
        } else if (activeTab == 3) {
            this.renderSettingsContent(guiGraphics, mX, mY);
        } else if (activeTab == 4) {
            this.renderPricesContent(guiGraphics, mX, mY);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        String[] tabs = new String[]{"STATII", "TERENURI", "SIGURANTA", "SETARI JOB", "PRETURI & XP CULTURI"};
        int[] tabX = new int[]{170, 245, 320, 395, 500};
        int[] tabW = new int[]{70, 70, 70, 100, 110};
        for (int i = 0; i < tabs.length; ++i) {
            int bgCol;
            boolean isHover;
            boolean isSelected = activeTab == i;
            isHover = mX >= tabX[i] && mX <= tabX[i] + tabW[i] && mY >= 25 && mY <= 41;
            bgCol = isSelected ? 0x1EFFFFFF : (isHover ? 0xAFFFFFF : 0);
            int textCol = isSelected ? -15681151 : (isHover ? -1906448 : -7035976);
            gui.fill(tabX[i], 25, tabX[i] + tabW[i], 41, bgCol);
            this.renderThinBorder(gui, tabX[i], 25, tabW[i], 16, isSelected ? 1074837889 : 0x10FFFFFF);
            this.drawCenteredScaledString(gui, tabs[i], tabX[i] + tabW[i] / 2, 30, 0.55f, textCol);
            if (!isSelected) continue;
            gui.fill(tabX[i] + 4, 39, tabX[i] + tabW[i] - 4, 41, -15681151);
        }
    }

    private void renderListContent(GuiGraphics gui, int mX, int mY) {
        int size = activeTab == 0 ? ClientAccess.adminFarmerStations.size() : (activeTab == 1 ? ClientAccess.adminFarmerLands.size() : ClientAccess.adminFarmerSafetyZones.size());
        int listStartY = 60;
        int itemH = 35;
        int visibleH = 270;
        int totalH = size * itemH;
        this.maxScroll = Math.max(0, totalH - visibleH);
        if (scrollAmount > this.maxScroll) {
            scrollAmount = this.maxScroll;
        }
        double sScaleX = (double)Minecraft.getInstance().getWindow().getWidth() / 640.0;
        double sScaleY = (double)Minecraft.getInstance().getWindow().getHeight() / 360.0;
        int scissorX = (int)(35.0 * sScaleX);
        int scissorY = (int)(30.0 * sScaleY);
        int scissorW = (int)(570.0 * sScaleX);
        int scissorH = (int)(270.0 * sScaleY);
        RenderSystem.enableScissor((int)scissorX, (int)scissorY, (int)scissorW, (int)scissorH);
        for (int i = 0; i < size; ++i) {
            int cy = listStartY + i * itemH - (int)scrollAmount;
            gui.fill(35, cy, 605, cy + 30, 0xFFFFFFF);
            this.renderThinBorder(gui, 35, cy, 570, 30, 0x10FFFFFF);
            if (activeTab == 0) {
                JobDatabase.StationData s = ClientAccess.adminFarmerStations.get(i);
                this.drawScaledString(gui, s.name + " (" + s.type + ")", 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("X: %.1f, Y: %.1f, Z: %.1f | Yaw: %.0f | Lume: %s", s.x, s.y, s.z, Float.valueOf(s.yaw), s.world), 45, cy + 17, 0.48f, -7035976);
            } else if (activeTab == 1) {
                JobDatabase.FarmerLandData l = ClientAccess.adminFarmerLands.get(i);
                this.drawScaledString(gui, l.name, 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("P1: (%d, %d, %d) | P2: (%d, %d, %d) | Lume: %s", l.x1, l.y1, l.z1, l.x2, l.y2, l.z2, l.world), 45, cy + 17, 0.48f, -7035976);
            } else if (activeTab == 2) {
                JobDatabase.SafetyZoneData z = ClientAccess.adminFarmerSafetyZones.get(i);
                this.drawScaledString(gui, z.name, 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("P1: (%d, %d, %d) | P2: (%d, %d, %d) | Lume: %s", z.x1, z.y1, z.z1, z.x2, z.y2, z.z2, z.world), 45, cy + 17, 0.48f, -7035976);
            }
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
        if (this.maxScroll > 0.0f) {
            gui.fill(610, 60, 613, 330, 0x1AFFFFFF);
            int handleH = Math.max(15, 72900 / totalH);
            int handleY = 60 + (int)(scrollAmount / this.maxScroll * (float)(270 - handleH));
            gui.fill(610, handleY, 613, handleY + handleH, -15681151);
        }
    }

    private void renderSettingsContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(35, 60, 145, 330, 0xFFFFFFF);
        this.renderThinBorder(gui, 35, 60, 110, 270, 0x15FFFFFF);
        this.drawCenteredScaledString(gui, "NIVELE JOB", 90, 65, 0.55f, -15681151);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            boolean isHover;
            int cy = 76 + (i - 1) * 24;
            boolean isSelected = selectedLevel == i;
            isHover = mX >= 43 && mX <= 137 && mY >= cy && mY <= cy + 20;
            bgCol = isSelected ? 571521409 : (isHover ? 0x10FFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -15681151 : (isHover ? -1906448 : -7035976);
            gui.fill(43, cy, 137, cy + 20, bgCol);
            this.renderThinBorder(gui, 43, cy, 94, 20, isSelected ? 1343273345 : 0x5FFFFFF);
            this.drawCenteredScaledString(gui, "Nivelul " + i, 90, cy + 6, 0.55f, textCol);
        }
        gui.fill(155, 60, 605, 330, 0xAFFFFFF);
        this.renderThinBorder(gui, 155, 60, 450, 270, 0x15FFFFFF);
        this.drawScaledString(gui, "SETARI GENERALE", 170, 65, 0.65f, -15681151);
        this.drawScaledString(gui, "Pret Semanat ($):", 170, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "Pret Fertilizat ($):", 170, 114, 0.55f, -1906448);
        this.drawScaledString(gui, "XP Semanat:", 170, 144, 0.52f, -1906448);
        this.drawScaledString(gui, "per", 298, 144, 0.5f, -7035976);
        this.drawScaledString(gui, "bl.", 363, 144, 0.5f, -7035976);
        this.drawScaledString(gui, "XP Fertilizat:", 170, 174, 0.52f, -1906448);
        this.drawScaledString(gui, "per", 298, 174, 0.5f, -7035976);
        this.drawScaledString(gui, "bl.", 363, 174, 0.5f, -7035976);
        this.drawScaledString(gui, "Raza Siguranta (m):", 170, 204, 0.55f, -1906448);
        this.drawScaledString(gui, "SETARI NIVEL " + selectedLevel, 390, 65, 0.65f, -15681151);
        this.drawScaledString(gui, "XP necesar lvl up:", 390, 84, 0.55f, -1906448);
        boolean hasCustomVehicle = false;
        String customEngineName = "";
        String customWheelName = "";
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminFarmerLevelConfigs.size() >= selectedLevel) {
            EconomyConfig.FarmerLevelConfig cfg = ClientAccess.adminFarmerLevelConfigs.get(selectedLevel - 1);
            if (cfg.vehicleNbt != null && !cfg.vehicleNbt.isEmpty()) {
                hasCustomVehicle = true;
                try {
                    ItemStack wheelStack;
                    ItemStack engineStack;
                    CompoundTag tag = TagParser.parseTag((String)cfg.vehicleNbt);
                    if (tag.contains("EngineStack", 10) && !(engineStack = ItemStack.of((CompoundTag)tag.getCompound("EngineStack"))).isEmpty()) {
                        customEngineName = engineStack.getHoverName().getString();
                    }
                    if (tag.contains("WheelStack", 10) && !(wheelStack = ItemStack.of((CompoundTag)tag.getCompound("WheelStack"))).isEmpty()) {
                        customWheelName = wheelStack.getHoverName().getString();
                    }
                }
                catch (Exception tag) {
                    // empty catch block
                }
            }
        }
        if (customEngineName.isEmpty()) {
            customEngineName = "Nespecificat";
        }
        if (customWheelName.isEmpty()) {
            customWheelName = "Nespecificat";
        }
        this.drawScaledString(gui, "Upgrade motor:", 390, 114, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaledString(gui, customEngineName, 485, 114, 0.5f, -15681151);
        } else {
            boolean isMotorHover = mX >= 500 && mX <= 580 && mY >= 110 && mY <= 126;
            gui.fill(500, 110, 580, 126, isMotorHover ? 0x1AFFFFFF : 0xDFFFFFF);
            this.renderThinBorder(gui, 500, 110, 80, 16, 0x22FFFFFF);
            String motorText = this.tempEngineStage == 2 ? "Gold Large" : "Iron Large";
            this.drawCenteredScaledString(gui, motorText, 540, 115, 0.5f, -13058568);
        }
        this.drawScaledString(gui, "Upgrade roti:", 390, 144, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaledString(gui, customWheelName, 485, 144, 0.5f, -15681151);
        } else {
            boolean isRotiHover = mX >= 500 && mX <= 580 && mY >= 140 && mY <= 156;
            gui.fill(500, 140, 580, 156, isRotiHover ? 0x1AFFFFFF : 0xDFFFFFF);
            this.renderThinBorder(gui, 500, 140, 80, 16, 0x22FFFFFF);
            String rotiText = this.tempWheelStage == 3 ? "Stage 3" : (this.tempWheelStage == 2 ? "Stage 2" : "Stage 1");
            this.drawCenteredScaledString(gui, rotiText, 540, 145, 0.5f, -13058568);
        }
        boolean isSetVehicleHover = mX >= 390 && mX <= 580 && mY >= 180 && mY <= 200;
        int vehicleBg = isSetVehicleHover ? -16411031 : -15681151;
        gui.fill(390, 180, 580, 200, vehicleBg);
        this.renderThinBorder(gui, 390, 180, 190, 20, 0x33FFFFFF);
        this.drawCenteredScaledString(gui, "\u00a7lSETEAZA TRACTORUL ACTUAL", 485, 186, 0.52f, -1);
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminFarmerLevelConfigs.size() >= selectedLevel) {
            String vType = ClientAccess.adminFarmerLevelConfigs.get((int)(FarmerAdminScreen.selectedLevel - 1)).vehicleType;
            if (vType == null || vType.isEmpty()) {
                vType = "vehicle:tractor";
            }
            this.drawScaledString(gui, "Model salvat: " + vType, 390, 206, 0.48f, -7035976);
            if (hasCustomVehicle) {
                boolean isResetHover = mX >= 535 && mX <= 575 && mY >= 204 && mY <= 214;
                int resetBg = isResetHover ? -1096636 : -2349530;
                gui.fill(535, 204, 575, 214, resetBg);
                this.renderThinBorder(gui, 535, 204, 40, 10, 0x33FFFFFF);
                this.drawCenteredScaledString(gui, "STERGE", 555, 206, 0.42f, -1);
            }
        }
        boolean isSaveHover = mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305;
        int saveBg = isSaveHover ? -15681151 : -16411031;
        gui.fill(270, 280, 490, 305, saveBg);
        this.renderThinBorder(gui, 270, 280, 220, 25, 0x40FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA SETARI & NIVELE", 380, 288, 0.65f, -1);
    }

    private void renderPricesContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(155, 60, 605, 330, 0xAFFFFFF);
        this.renderThinBorder(gui, 155, 60, 450, 270, 0x15FFFFFF);
        this.drawScaledString(gui, "PRETURI VANZARE & XP CULTURI", 170, 65, 0.65f, -15681151);
        this.drawScaledString(gui, "PRODUS", 170, 80, 0.48f, -7035976);
        this.drawScaledString(gui, "PRET ($)", 210, 80, 0.48f, -7035976);
        this.drawScaledString(gui, "PER BUC.", 285, 80, 0.48f, -7035976);
        this.drawScaledString(gui, "XP RECOMP.", 355, 80, 0.48f, -7035976);
        this.drawScaledString(gui, "PER BUC.", 430, 80, 0.48f, -7035976);
        this.drawScaledString(gui, "Grau:", 170, 100, 0.55f, -1906448);
        this.drawScaledString(gui, "$ per", 258, 100, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 323, 100, 0.48f, -7035976);
        this.drawScaledString(gui, "XP per", 393, 100, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 468, 100, 0.48f, -7035976);
        this.drawScaledString(gui, "Cartofi:", 170, 130, 0.55f, -1906448);
        this.drawScaledString(gui, "$ per", 258, 130, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 323, 130, 0.48f, -7035976);
        this.drawScaledString(gui, "XP per", 393, 130, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 468, 130, 0.48f, -7035976);
        this.drawScaledString(gui, "Morcovi:", 170, 160, 0.55f, -1906448);
        this.drawScaledString(gui, "$ per", 258, 160, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 323, 160, 0.48f, -7035976);
        this.drawScaledString(gui, "XP per", 393, 160, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 468, 160, 0.48f, -7035976);
        this.drawScaledString(gui, "Seminte:", 170, 190, 0.55f, -1906448);
        this.drawScaledString(gui, "$ per", 258, 190, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 323, 190, 0.48f, -7035976);
        this.drawScaledString(gui, "XP per", 393, 190, 0.48f, -7035976);
        this.drawScaledString(gui, "buc", 468, 190, 0.48f, -7035976);
        boolean isSaveHover = mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305;
        int saveBg = isSaveHover ? -15681151 : -16411031;
        gui.fill(270, 280, 490, 305, saveBg);
        this.renderThinBorder(gui, 270, 280, 220, 25, 0x40FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA PRETURI & XP CULTURI", 380, 288, 0.65f, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        int[] tabX = new int[]{170, 245, 320, 395, 500};
        int[] tabW = new int[]{70, 70, 70, 100, 110};
        for (i = 0; i < tabX.length; ++i) {
            if (mX < tabX[i] || mX > tabX[i] + tabW[i] || mY < 25 || mY > 41) continue;
            this.saveActiveLevelState();
            activeTab = i;
            scrollAmount = 0.0f;
            this.playClickSound();
            return true;
        }
        if (activeTab >= 0 && activeTab <= 2) {
            int size = activeTab == 0 ? ClientAccess.adminFarmerStations.size() : (activeTab == 1 ? ClientAccess.adminFarmerLands.size() : ClientAccess.adminFarmerSafetyZones.size());
            int listStartY = 60;
            int itemH = 35;
            for (int i2 = 0; i2 < size; ++i2) {
                int cy = listStartY + i2 * itemH - (int)scrollAmount;
                if (mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24) {
                    this.playClickSound();
                    double tx = 0.0;
                    double ty = 0.0;
                    double tz = 0.0;
                    if (activeTab == 0) {
                        JobDatabase.StationData s = ClientAccess.adminFarmerStations.get(i2);
                        tx = s.x;
                        ty = s.y;
                        tz = s.z;
                    } else if (activeTab == 1) {
                        JobDatabase.FarmerLandData l = ClientAccess.adminFarmerLands.get(i2);
                        tx = l.x1;
                        ty = l.y1;
                        tz = l.z1;
                    } else if (activeTab == 2) {
                        JobDatabase.SafetyZoneData z = ClientAccess.adminFarmerSafetyZones.get(i2);
                        tx = z.x1;
                        ty = z.y1;
                        tz = z.z1;
                    }
                    ModNetwork.sendToServer(new PacketFarmerAdminAction(1, "", tx, ty, tz));
                    return true;
                }
                if (mX < 545 || mX > 595 || mY < cy + 6 || mY > cy + 24) continue;
                this.playClickSound();
                String name = "";
                int action = 0;
                if (activeTab == 0) {
                    name = ClientAccess.adminFarmerStations.get((int)i2).name;
                    action = 2;
                } else if (activeTab == 1) {
                    name = ClientAccess.adminFarmerLands.get((int)i2).name;
                    action = 3;
                } else if (activeTab == 2) {
                    name = ClientAccess.adminFarmerSafetyZones.get((int)i2).name;
                    action = 4;
                }
                ModNetwork.sendToServer(new PacketFarmerAdminAction(action, name, 0.0, 0.0, 0.0));
                return true;
            }
        }
        if (activeTab == 3) {
            for (i = 1; i <= 10; ++i) {
                int cy = 76 + (i - 1) * 24;
                if (mX < 43 || mX > 137 || mY < cy || mY > cy + 20) continue;
                this.playClickSound();
                this.loadLevelState(i);
                return true;
            }
            boolean hasCustomVehicle = false;
            if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminFarmerLevelConfigs.size() >= selectedLevel) {
                EconomyConfig.FarmerLevelConfig cfg = ClientAccess.adminFarmerLevelConfigs.get(selectedLevel - 1);
                if (cfg.vehicleNbt != null && !cfg.vehicleNbt.isEmpty()) {
                    hasCustomVehicle = true;
                }
            }
            if (!hasCustomVehicle && mX >= 500 && mX <= 580 && mY >= 110 && mY <= 126) {
                this.playClickSound();
                this.tempEngineStage = this.tempEngineStage == 1 ? 2 : 1;
                return true;
            }
            if (!hasCustomVehicle && mX >= 500 && mX <= 580 && mY >= 140 && mY <= 156) {
                this.playClickSound();
                this.tempWheelStage = this.tempWheelStage == 3 ? 1 : this.tempWheelStage + 1;
                return true;
            }
            if (mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305) {
                this.playClickSound();
                this.saveAllSettings();
                return true;
            }
            if (mX >= 390 && mX <= 580 && mY >= 180 && mY <= 200) {
                this.playClickSound();
                ModNetwork.sendToServer(new PacketFarmerAdminAction(5, String.valueOf(selectedLevel), 0.0, 0.0, 0.0));
                return true;
            }
            if (hasCustomVehicle && mX >= 535 && mX <= 575 && mY >= 204 && mY <= 214) {
                this.playClickSound();
                ModNetwork.sendToServer(new PacketFarmerAdminAction(6, String.valueOf(selectedLevel), 0.0, 0.0, 0.0));
                return true;
            }
        }
        if (activeTab == 4 && mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305) {
            this.playClickSound();
            this.saveAllSettings();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void saveAllSettings() {
        this.saveActiveLevelState();
        try {
            double plantingPrice = Double.parseDouble(this.plantingPriceEdit.getValue());
            double fertilizingPrice = Double.parseDouble(this.fertilizingPriceEdit.getValue());
            int plantingXp = Integer.parseInt(this.plantingXpEdit.getValue());
            int plantingXpUnit = Math.max(1, Integer.parseInt(this.plantingXpUnitEdit.getValue()));
            int fertilizingXp = Integer.parseInt(this.fertilizingXpEdit.getValue());
            int fertilizingXpUnit = Math.max(1, Integer.parseInt(this.fertilizingXpUnitEdit.getValue()));
            double safetyDistance = Double.parseDouble(this.safetyDistanceEdit.getValue());
            double priceWheat = Double.parseDouble(this.wheatPriceEdit.getValue());
            double pricePotato = Double.parseDouble(this.potatoPriceEdit.getValue());
            double priceCarrot = Double.parseDouble(this.carrotPriceEdit.getValue());
            double priceSeeds = Double.parseDouble(this.seedsPriceEdit.getValue());
            int unitWheat = Math.max(1, Integer.parseInt(this.wheatUnitEdit.getValue()));
            int unitPotato = Math.max(1, Integer.parseInt(this.potatoUnitEdit.getValue()));
            int unitCarrot = Math.max(1, Integer.parseInt(this.carrotUnitEdit.getValue()));
            int unitSeeds = Math.max(1, Integer.parseInt(this.seedsUnitEdit.getValue()));
            int xpWheat = Integer.parseInt(this.wheatXpEdit.getValue());
            int xpPotato = Integer.parseInt(this.potatoXpEdit.getValue());
            int xpCarrot = Integer.parseInt(this.carrotXpEdit.getValue());
            int xpSeeds = Integer.parseInt(this.seedsXpEdit.getValue());
            int xpUnitWheat = Math.max(1, Integer.parseInt(this.wheatXpUnitEdit.getValue()));
            int xpUnitPotato = Math.max(1, Integer.parseInt(this.potatoXpUnitEdit.getValue()));
            int xpUnitCarrot = Math.max(1, Integer.parseInt(this.carrotXpUnitEdit.getValue()));
            int xpUnitSeeds = Math.max(1, Integer.parseInt(this.seedsXpUnitEdit.getValue()));
            ModNetwork.sendToServer(new PacketSaveFarmerAdminSettings(plantingPrice, fertilizingPrice, plantingXp, fertilizingXp, plantingXpUnit, fertilizingXpUnit, safetyDistance, ClientAccess.adminFarmerLevelConfigs, priceWheat, pricePotato, priceCarrot, priceSeeds, unitWheat, unitPotato, unitCarrot, unitSeeds, xpWheat, xpPotato, xpCarrot, xpSeeds, xpUnitWheat, xpUnitPotato, xpUnitCarrot, xpUnitSeeds));
        }
        catch (NumberFormatException e) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.6f));
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        if (activeTab >= 0 && activeTab <= 2 && mX >= 35 && mX <= 605 && mY >= 60 && mY <= 330) {
            if (delta < 0.0) {
                scrollAmount += 20.0f;
            } else if (delta > 0.0) {
                scrollAmount -= 20.0f;
            }
            if (scrollAmount < 0.0f) {
                scrollAmount = 0.0f;
            }
            if (scrollAmount > this.maxScroll) {
                scrollAmount = this.maxScroll;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.saveActiveLevelState();
            this.onClose();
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

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }
}
