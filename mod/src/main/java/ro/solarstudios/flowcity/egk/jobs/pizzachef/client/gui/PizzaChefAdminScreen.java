package ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketPizzaChefAdminAction;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketSavePizzaChefAdminSettings;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class PizzaChefAdminScreen
extends Screen {
    private static final int VIRTUAL_WIDTH = 640;
    private static final int VIRTUAL_HEIGHT = 360;
    private static final String[] TABS = new String[]{"STATII", "DEST", "SETARI", "PIZZA", "INGREDIENTE", "STELE"};
    private static final int[] TAB_X = new int[]{220, 280, 330, 390, 440, 520};
    private static final int[] TAB_W = new int[]{55, 45, 55, 45, 75, 45};
    private int activeTab = 0;
    private int selectedLevel = 1;
    private float scrollAmount = 0.0f;
    private float maxScroll = 0.0f;
    private final List<String> cachedStationTexts = new ArrayList<String>();
    private final List<String> cachedDestTexts = new ArrayList<String>();
    private EditBox moneyBox;
    private EditBox distMoneyBox;
    private EditBox xpBox;
    private EditBox levelXpEdit;
    private EditBox levelBonusEdit;
    private EditBox[] pizzaPriceBoxes = new EditBox[4];
    private EditBox[] pizzaLevelBoxes = new EditBox[4];
    private String[] pizzaNames = new String[]{"Margherita", "Diavola", "Quattro Formaggi", "Pizza Rustica"};
    private EditBox[] ingPriceBoxes = new EditBox[3];
    private String[] ingNames = new String[]{"SAUCE", "CHEESE", "TOPPINGS"};
    private EditBox[] starBoxes = new EditBox[5];

    public PizzaChefAdminScreen() {
        super((Component)Component.literal((String)"PizzaChef Admin"));
    }

    protected void init() {
        int i;
        super.init();
        this.clearWidgets();
        this.cachedStationTexts.clear();
        for (JobDatabase.PizzaChefStationData s : ClientAccess.adminPizzaChefStations) {
            this.cachedStationTexts.add(String.format("X: %.1f, Y: %.1f, Z: %.1f | Yaw: %.0f | Lume: %s", s.x, s.y, s.z, Float.valueOf(s.yaw), s.world));
        }
        this.cachedDestTexts.clear();
        for (JobDatabase.PizzaChefDestinationData d : ClientAccess.adminPizzaChefDestinations) {
            this.cachedDestTexts.add(String.format("X: %.1f, Y: %.1f, Z: %.1f | Raza: %.1f | Lume: %s", d.x, d.y, d.z, d.radius, d.world));
        }
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int boxW = (int)(80.0f * scaleX);
        int boxH = (int)(16.0f * scaleY);
        this.moneyBox = new EditBox(this.font, (int)(290.0f * scaleX), (int)(80.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Money"));
        this.moneyBox.setMaxLength(10);
        this.moneyBox.setValue(String.valueOf(ClientAccess.adminPizzaChefMoneyPerDelivery));
        this.addRenderableWidget(this.moneyBox);
        this.xpBox = new EditBox(this.font, (int)(290.0f * scaleX), (int)(110.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"XP"));
        this.xpBox.setMaxLength(10);
        this.xpBox.setValue(String.valueOf(ClientAccess.adminPizzaChefXpPerDelivery));
        this.addRenderableWidget(this.xpBox);
        this.distMoneyBox = new EditBox(this.font, (int)(290.0f * scaleX), (int)(140.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Money per 10 Blocks"));
        this.distMoneyBox.setMaxLength(10);
        this.distMoneyBox.setValue(String.valueOf(ClientAccess.adminPizzaChefMoneyPer10Blocks));
        this.addRenderableWidget(this.distMoneyBox);
        this.levelXpEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(80.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Level XP"));
        this.levelXpEdit.setMaxLength(10);
        this.addRenderableWidget(this.levelXpEdit);
        this.levelBonusEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(110.0f * scaleY), boxW, boxH, (Component)Component.literal((String)"Level Bonus"));
        this.levelBonusEdit.setMaxLength(10);
        this.addRenderableWidget(this.levelBonusEdit);
        for (i = 0; i < 4; ++i) {
            this.pizzaPriceBoxes[i] = new EditBox(this.font, (int)(220.0f * scaleX), (int)((float)(80 + i * 25) * scaleY), boxW, boxH, (Component)Component.literal((String)("Price " + this.pizzaNames[i])));
            this.pizzaPriceBoxes[i].setMaxLength(10);
            if (ClientAccess.adminPizzaChefPizzaPrices.containsKey(this.pizzaNames[i])) {
                this.pizzaPriceBoxes[i].setValue(String.valueOf(ClientAccess.adminPizzaChefPizzaPrices.get(this.pizzaNames[i])));
            }
            this.addRenderableWidget(this.pizzaPriceBoxes[i]);
            this.pizzaLevelBoxes[i] = new EditBox(this.font, (int)(380.0f * scaleX), (int)((float)(80 + i * 25) * scaleY), boxW, boxH, (Component)Component.literal((String)("Level " + this.pizzaNames[i])));
            this.pizzaLevelBoxes[i].setMaxLength(10);
            if (ClientAccess.adminPizzaChefPizzaLevels.containsKey(this.pizzaNames[i])) {
                this.pizzaLevelBoxes[i].setValue(String.valueOf(ClientAccess.adminPizzaChefPizzaLevels.get(this.pizzaNames[i])));
            }
            this.addRenderableWidget(this.pizzaLevelBoxes[i]);
        }
        for (i = 0; i < 3; ++i) {
            this.ingPriceBoxes[i] = new EditBox(this.font, (int)(300.0f * scaleX), (int)((float)(80 + i * 25) * scaleY), boxW, boxH, (Component)Component.literal((String)("Ing " + this.ingNames[i])));
            this.ingPriceBoxes[i].setMaxLength(10);
            if (ClientAccess.adminPizzaChefIngredientPrices.containsKey(this.ingNames[i])) {
                this.ingPriceBoxes[i].setValue(String.valueOf(ClientAccess.adminPizzaChefIngredientPrices.get(this.ingNames[i])));
            }
            this.addRenderableWidget(this.ingPriceBoxes[i]);
        }
        for (i = 0; i < 5; ++i) {
            this.starBoxes[i] = new EditBox(this.font, (int)(300.0f * scaleX), (int)((float)(80 + i * 25) * scaleY), boxW, boxH, (Component)Component.literal((String)("Star " + (5 - i))));
            this.starBoxes[i].setMaxLength(10);
            int star = 5 - i;
            if (ClientAccess.adminPizzaChefStarMultipliers.containsKey(star)) {
                this.starBoxes[i].setValue(String.valueOf(ClientAccess.adminPizzaChefStarMultipliers.get(star)));
            }
            this.addRenderableWidget(this.starBoxes[i]);
        }
        this.loadLevelState(this.selectedLevel);
        this.updateWidgetVisibility();
    }

    private void saveActiveLevelState() {
        if (this.selectedLevel < 1 || this.selectedLevel > 10 || ClientAccess.adminPizzaChefLevelConfigs.size() < this.selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpEdit.getValue());
            double bonus = Double.parseDouble(this.levelBonusEdit.getValue().replace(",", "."));
            EconomyConfig.PizzaChefLevelConfig cfg = ClientAccess.adminPizzaChefLevelConfigs.get(this.selectedLevel - 1);
            cfg.xpRequired = xp;
            cfg.deliveryMoneyBonus = bonus;
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void loadLevelState(int level) {
        this.saveActiveLevelState();
        this.selectedLevel = level;
        if (level >= 1 && level <= 10 && ClientAccess.adminPizzaChefLevelConfigs.size() >= level) {
            EconomyConfig.PizzaChefLevelConfig cfg = ClientAccess.adminPizzaChefLevelConfigs.get(level - 1);
            this.levelXpEdit.setValue(String.valueOf(cfg.xpRequired));
            this.levelBonusEdit.setValue(String.valueOf(cfg.deliveryMoneyBonus));
        }
    }

    private void updateWidgetVisibility() {
        int i;
        this.moneyBox.visible = this.activeTab == 2;
        this.distMoneyBox.visible = this.activeTab == 2;
        this.xpBox.visible = this.activeTab == 2;
        this.levelXpEdit.visible = this.activeTab == 2;
        this.levelBonusEdit.visible = this.activeTab == 2;
        for (i = 0; i < 4; ++i) {
            this.pizzaPriceBoxes[i].visible = this.activeTab == 3;
            this.pizzaLevelBoxes[i].visible = this.activeTab == 3;
        }
        for (i = 0; i < 3; ++i) {
            this.ingPriceBoxes[i].visible = this.activeTab == 4;
        }
        for (i = 0; i < 5; ++i) {
            this.starBoxes[i].visible = this.activeTab == 5;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)((float)mouseX / scaleX);
        int mY = (int)((float)mouseY / scaleY);
        this.updateWidgetVisibility();
        this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -13822449, -15070457);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        guiGraphics.fill(20, 20, 620, 340, -652342521);
        this.renderThinBorder(guiGraphics, 20, 20, 600, 320, 452306467);
        this.drawScaledString(guiGraphics, "\u00a7l?? ADMIN PIZZA CHEF", 35, 30, 0.95f, -678365);
        this.renderTabs(guiGraphics, mX, mY);
        if (this.activeTab >= 0 && this.activeTab <= 1) {
            this.renderListContent(guiGraphics, mX, mY);
        } else if (this.activeTab == 2) {
            this.renderSettingsContent(guiGraphics, mX, mY);
        } else if (this.activeTab == 3) {
            this.renderPizzaContent(guiGraphics, mX, mY);
        } else if (this.activeTab == 4) {
            this.renderIngredientContent(guiGraphics, mX, mY);
        } else if (this.activeTab == 5) {
            this.renderStarsContent(guiGraphics, mX, mY);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        for (int i = 0; i < TABS.length; ++i) {
            int bgCol;
            boolean isHover;
            boolean isSelected = this.activeTab == i;
            isHover = mX >= TAB_X[i] && mX <= TAB_X[i] + TAB_W[i] && mY >= 25 && mY <= 41;
            bgCol = isSelected ? 0x1EFFFFFF : (isHover ? 0xAFFFFFF : 0);
            int textCol = isSelected ? -678365 : (isHover ? -1906448 : -7035976);
            gui.fill(TAB_X[i], 25, TAB_X[i] + TAB_W[i], 41, bgCol);
            this.renderThinBorder(gui, TAB_X[i], 25, TAB_W[i], 16, isSelected ? 1089840675 : 0x10FFFFFF);
            this.drawCenteredScaledString(gui, TABS[i], TAB_X[i] + TAB_W[i] / 2, 30, 0.5f, textCol);
            if (!isSelected) continue;
            gui.fill(TAB_X[i] + 4, 39, TAB_X[i] + TAB_W[i] - 4, 41, -678365);
        }
    }

    private void renderListContent(GuiGraphics gui, int mX, int mY) {
        int size = this.activeTab == 0 ? ClientAccess.adminPizzaChefStations.size() : ClientAccess.adminPizzaChefDestinations.size();
        int listStartY = 60;
        int itemH = 35;
        int visibleH = 270;
        int totalH = size * itemH;
        this.maxScroll = Math.max(0, totalH - visibleH);
        if (this.scrollAmount > this.maxScroll) {
            this.scrollAmount = this.maxScroll;
        }
        gui.enableScissor(35, 60, 605, 330);
        for (int i = 0; i < size; ++i) {
            int cy = listStartY + i * itemH - (int)this.scrollAmount;
            String txt;
            gui.fill(35, cy, 605, cy + 30, 0xFFFFFFF);
            this.renderThinBorder(gui, 35, cy, 570, 30, 0x10FFFFFF);
            if (this.activeTab == 0) {
                JobDatabase.PizzaChefStationData s = ClientAccess.adminPizzaChefStations.get(i);
                this.drawScaledString(gui, s.name + " (" + s.type + ")", 45, cy + 5, 0.65f, -1);
                txt = i < this.cachedStationTexts.size() ? this.cachedStationTexts.get(i) : "";
                this.drawScaledString(gui, txt, 45, cy + 17, 0.48f, -7035976);
            } else {
                JobDatabase.PizzaChefDestinationData d = ClientAccess.adminPizzaChefDestinations.get(i);
                this.drawScaledString(gui, d.name, 45, cy + 5, 0.65f, -1);
                txt = i < this.cachedDestTexts.size() ? this.cachedDestTexts.get(i) : "";
                this.drawScaledString(gui, txt, 45, cy + 17, 0.48f, -7035976);
            }
            boolean isTpHover = mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24;
            gui.fill(510, cy + 6, 540, cy + 24, isTpHover ? -15681151 : -16411031);
            this.drawCenteredScaledString(gui, "TP", 525, cy + 11, 0.52f, -1);
            boolean isDelHover = mX >= 545 && mX <= 595 && mY >= cy + 6 && mY <= cy + 24;
            gui.fill(545, cy + 6, 595, cy + 24, isDelHover ? -1096636 : -2349530);
            this.drawCenteredScaledString(gui, "STERGE", 570, cy + 11, 0.52f, -1);
        }
        gui.disableScissor();
        if (this.maxScroll > 0.0f) {
            gui.fill(610, 60, 613, 330, 0x1AFFFFFF);
            int handleH = Math.max(15, 72900 / totalH);
            int handleY = 60 + (int)(this.scrollAmount / this.maxScroll * (float)(270 - handleH));
            gui.fill(610, handleY, 613, handleY + handleH, -678365);
        }
    }

    private void renderSettingsContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(35, 60, 145, 330, 0xFFFFFFF);
        this.renderThinBorder(gui, 35, 60, 110, 270, 0x15FFFFFF);
        this.drawCenteredScaledString(gui, "NIVELE JOB", 90, 65, 0.55f, -678365);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            boolean isHover;
            int cy = 76 + (i - 1) * 24;
            boolean isSelected = this.selectedLevel == i;
            isHover = mX >= 43 && mX <= 137 && mY >= cy && mY <= cy + 20;
            bgCol = isSelected ? 586524195 : (isHover ? 0x10FFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -678365 : (isHover ? -1906448 : -7035976);
            gui.fill(43, cy, 137, cy + 20, bgCol);
            this.renderThinBorder(gui, 43, cy, 94, 20, isSelected ? 1358276131 : 0x5FFFFFF);
            this.drawCenteredScaledString(gui, "Nivelul " + i, 90, cy + 6, 0.55f, textCol);
        }
        gui.fill(155, 60, 605, 330, 0xAFFFFFF);
        this.renderThinBorder(gui, 155, 60, 450, 270, 0x15FFFFFF);
        this.drawScaledString(gui, "SETARI GENERALE", 170, 65, 0.65f, -678365);
        this.drawScaledString(gui, "Plata per Pizza:", 170, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "XP per Pizza:", 170, 114, 0.55f, -1906448);
        this.drawScaledString(gui, "Bani per 10 bl.:", 170, 144, 0.55f, -1906448);
        this.drawScaledString(gui, "SETARI NIVEL " + this.selectedLevel, 390, 65, 0.65f, -678365);
        this.drawScaledString(gui, "XP necesar lvl up:", 390, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "Bonus plata pizza:", 390, 114, 0.55f, -1906448);
        this.drawSaveButton(gui, mX, mY);
    }

    private void renderPizzaContent(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "SETARI PRETURI SI NIVELE PIZZA", 100, 65, 0.65f, -678365);
        for (int i = 0; i < 4; ++i) {
            this.drawScaledString(gui, this.pizzaNames[i], 100, 84 + i * 25, 0.55f, -1906448);
            this.drawScaledString(gui, "Pret:", 185, 84 + i * 25, 0.55f, -7035976);
            this.drawScaledString(gui, "Nivel Necesar:", 300, 84 + i * 25, 0.55f, -7035976);
        }
        this.drawSaveButton(gui, mX, mY);
    }

    private void renderIngredientContent(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "SETARI PRETURI INGREDIENTE", 100, 65, 0.65f, -678365);
        for (int i = 0; i < 3; ++i) {
            this.drawScaledString(gui, this.ingNames[i], 100, 84 + i * 25, 0.55f, -1906448);
            this.drawScaledString(gui, "Pret:", 260, 84 + i * 25, 0.55f, -7035976);
        }
        this.drawSaveButton(gui, mX, mY);
    }

    private void renderStarsContent(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "SETARI MULTIPLICATORI STELE (CALITATE PIZZA)", 100, 65, 0.65f, -678365);
        for (int i = 0; i < 5; ++i) {
            this.drawScaledString(gui, 5 - i + " Stele", 100, 84 + i * 25, 0.55f, -278748);
            this.drawScaledString(gui, "Multiplicator Pret:", 180, 84 + i * 25, 0.55f, -7035976);
        }
        this.drawSaveButton(gui, mX, mY);
    }

    private void drawSaveButton(GuiGraphics gui, int mX, int mY) {
        boolean isSaveHover = mX >= 270 && mX <= 490 && mY >= 270 && mY <= 295;
        int saveBg = isSaveHover ? -678365 : -2525434;
        gui.fill(270, 270, 490, 295, saveBg);
        this.renderThinBorder(gui, 270, 270, 220, 25, 0x40FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA SETARI", 380, 278, 0.65f, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        for (i = 0; i < TABS.length; ++i) {
            if (mX < TAB_X[i] || mX > TAB_X[i] + TAB_W[i] || mY < 25 || mY > 41) continue;
            this.saveActiveLevelState();
            this.activeTab = i;
            this.scrollAmount = 0.0f;
            this.playClickSound();
            return true;
        }
        if (this.activeTab >= 0 && this.activeTab <= 1 && mY >= 60 && mY <= 330) {
            int size = this.activeTab == 0 ? ClientAccess.adminPizzaChefStations.size() : ClientAccess.adminPizzaChefDestinations.size();
            int listStartY = 60;
            int itemH = 35;
            for (int i2 = 0; i2 < size; ++i2) {
                int cy = listStartY + i2 * itemH - (int)this.scrollAmount;
                if (cy + 6 < 60 || cy + 24 > 330) continue;
                if (mX >= 510 && mX <= 540 && mY >= cy + 6 && mY <= cy + 24) {
                    this.playClickSound();
                    double tx = 0.0;
                    double ty = 0.0;
                    double tz = 0.0;
                    if (this.activeTab == 0) {
                        JobDatabase.PizzaChefStationData s = ClientAccess.adminPizzaChefStations.get(i2);
                        tx = s.x;
                        ty = s.y;
                        tz = s.z;
                    } else {
                        JobDatabase.PizzaChefDestinationData d = ClientAccess.adminPizzaChefDestinations.get(i2);
                        tx = d.x;
                        ty = d.y;
                        tz = d.z;
                    }
                    ModNetwork.sendToServer(new PacketPizzaChefAdminAction(1, "", tx, ty, tz));
                    return true;
                }
                if (mX < 545 || mX > 595 || mY < cy + 6 || mY > cy + 24) continue;
                this.playClickSound();
                String name = "";
                int action = 0;
                if (this.activeTab == 0) {
                    name = ClientAccess.adminPizzaChefStations.get((int)i2).name;
                    action = 2;
                } else {
                    name = ClientAccess.adminPizzaChefDestinations.get((int)i2).name;
                    action = 3;
                }
                ModNetwork.sendToServer(new PacketPizzaChefAdminAction(action, name, 0.0, 0.0, 0.0));
                return true;
            }
        }
        if (this.activeTab == 2) {
            for (i = 1; i <= 10; ++i) {
                int cy = 76 + (i - 1) * 24;
                if (mX < 43 || mX > 137 || mY < cy || mY > cy + 20) continue;
                this.playClickSound();
                this.loadLevelState(i);
                return true;
            }
        }
        if (this.activeTab >= 2 && this.activeTab <= 5 && mX >= 270 && mX <= 490 && mY >= 270 && mY <= 295) {
            this.playClickSound();
            this.saveAllSettings();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void saveAllSettings() {
        this.saveActiveLevelState();
        try {
            double money = Double.parseDouble(this.moneyBox.getValue().replace(",", "."));
            double distMoney = Double.parseDouble(this.distMoneyBox.getValue().replace(",", "."));
            int xp = Integer.parseInt(this.xpBox.getValue());
            ArrayList<EconomyConfig.PizzaChefLevelConfig> toSend = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
            for (int i = 0; i < 10; ++i) {
                if (ClientAccess.adminPizzaChefLevelConfigs.size() <= i) continue;
                toSend.add(ClientAccess.adminPizzaChefLevelConfigs.get(i));
            }
            HashMap<String, Double> pPrices = new HashMap<String, Double>();
            HashMap<String, Integer> pLevels = new HashMap<String, Integer>();
            for (int i = 0; i < 4; ++i) {
                pPrices.put(this.pizzaNames[i], Double.parseDouble(this.pizzaPriceBoxes[i].getValue().replace(",", ".")));
                pLevels.put(this.pizzaNames[i], Integer.parseInt(this.pizzaLevelBoxes[i].getValue()));
            }
            HashMap<String, Double> iPrices = new HashMap<String, Double>();
            for (int i = 0; i < 3; ++i) {
                iPrices.put(this.ingNames[i], Double.parseDouble(this.ingPriceBoxes[i].getValue().replace(",", ".")));
            }
            HashMap<Integer, Double> sMults = new HashMap<Integer, Double>();
            for (int i = 0; i < 5; ++i) {
                sMults.put(5 - i, Double.parseDouble(this.starBoxes[i].getValue().replace(",", ".")));
            }
            ModNetwork.sendToServer(new PacketSavePizzaChefAdminSettings(money, distMoney, xp, toSend, pPrices, pLevels, iPrices, sMults));
        }
        catch (NumberFormatException e) {
            ClientAccess.showNotificationWithSound("Formatul numerelor este invalid!", true);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        if (this.activeTab >= 0 && this.activeTab <= 1 && mX >= 35 && mX <= 605 && mY >= 60 && mY <= 330) {
            if (delta < 0.0) {
                this.scrollAmount += 20.0f;
            } else if (delta > 0.0) {
                this.scrollAmount -= 20.0f;
            }
            if (this.scrollAmount < 0.0f) {
                this.scrollAmount = 0.0f;
            }
            if (this.scrollAmount > this.maxScroll) {
                this.scrollAmount = this.maxScroll;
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

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y + 1, x + 1, y + h - 1, color);
        gui.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawCenteredString(this.font, text, 0, 0, color);
        gui.pose().popPose();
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

    public boolean isPauseScreen() {
        return false;
    }
}
