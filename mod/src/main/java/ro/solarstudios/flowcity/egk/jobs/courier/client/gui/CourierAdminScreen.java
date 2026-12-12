package ro.solarstudios.flowcity.egk.jobs.courier.client.gui;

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
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketCourierAdminAction;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketSaveCourierAdminSettings;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import org.joml.Matrix4f;

public class CourierAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static int activeTab = 0;
    private static int selectedLevel = 1;
    private EditBox moneyPerDeliveryEdit;
    private EditBox xpPerDeliveryEdit;
    private EditBox levelXpEdit;
    private EditBox levelPackagesEdit;
    private EditBox levelBonusEdit;
    private int tempEngineStage = 1;
    private int tempWheelStage = 1;
    private static float scrollAmount = 0.0f;
    private float maxScroll = 0.0f;

    public CourierAdminScreen() {
        super((Component)Component.literal((String)"Courier Admin Panel"));
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        this.moneyPerDeliveryEdit = new EditBox(this.font, (int)(290.0f * scaleX), (int)(80.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Money"));
        this.moneyPerDeliveryEdit.setMaxLength(8);
        this.moneyPerDeliveryEdit.setValue(String.valueOf(ClientAccess.adminCourierMoneyPerDelivery));
        this.addRenderableWidget(this.moneyPerDeliveryEdit);
        this.xpPerDeliveryEdit = new EditBox(this.font, (int)(290.0f * scaleX), (int)(110.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"XP"));
        this.xpPerDeliveryEdit.setMaxLength(6);
        this.xpPerDeliveryEdit.setValue(String.valueOf(ClientAccess.adminCourierXpPerDelivery));
        this.addRenderableWidget(this.xpPerDeliveryEdit);
        this.levelXpEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(80.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Lvl XP"));
        this.levelXpEdit.setMaxLength(6);
        this.addRenderableWidget(this.levelXpEdit);
        this.levelPackagesEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(110.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Lvl Pkgs"));
        this.levelPackagesEdit.setMaxLength(3);
        this.addRenderableWidget(this.levelPackagesEdit);
        this.levelBonusEdit = new EditBox(this.font, (int)(500.0f * scaleX), (int)(140.0f * scaleY), (int)(80.0f * scaleX), (int)(16.0f * scaleY), (Component)Component.literal((String)"Lvl Bonus"));
        this.levelBonusEdit.setMaxLength(8);
        this.addRenderableWidget(this.levelBonusEdit);
        this.loadLevelState(selectedLevel);
    }

    private void saveActiveLevelState() {
        if (selectedLevel < 1 || selectedLevel > 10 || ClientAccess.adminCourierLevelConfigs.size() < selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpEdit.getValue());
            int maxP = Integer.parseInt(this.levelPackagesEdit.getValue());
            double bonus = Double.parseDouble(this.levelBonusEdit.getValue());
            if (maxP > 30) {
                maxP = 30;
                this.levelPackagesEdit.setValue("30");
            }
            if (maxP < 1) {
                maxP = 1;
                this.levelPackagesEdit.setValue("1");
            }
            EconomyConfig.CourierLevelConfig cfg = ClientAccess.adminCourierLevelConfigs.get(selectedLevel - 1);
            cfg.xpRequired = xp;
            cfg.maxPackages = maxP;
            cfg.deliveryMoneyBonus = bonus;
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
        if (level >= 1 && level <= 10 && ClientAccess.adminCourierLevelConfigs.size() >= level) {
            EconomyConfig.CourierLevelConfig cfg = ClientAccess.adminCourierLevelConfigs.get(level - 1);
            this.levelXpEdit.setValue(String.valueOf(cfg.xpRequired));
            this.levelPackagesEdit.setValue(String.valueOf(cfg.maxPackages));
            this.levelBonusEdit.setValue(String.valueOf(cfg.deliveryMoneyBonus));
            this.tempEngineStage = cfg.engineStage;
            this.tempWheelStage = cfg.wheelStage;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean isSettings;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)((float)mouseX / scaleX);
        int mY = (int)((float)mouseY / scaleY);
        this.moneyPerDeliveryEdit.visible = isSettings = activeTab == 3;
        this.xpPerDeliveryEdit.visible = isSettings;
        this.levelXpEdit.visible = isSettings;
        this.levelPackagesEdit.visible = isSettings;
        this.levelBonusEdit.visible = isSettings;
        this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16051680, -15264976);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        guiGraphics.fill(20, 20, 620, 340, -653915372);
        this.renderThinBorder(guiGraphics, 20, 20, 600, 320, 0x1AFFFFFF);
        this.drawScaledString(guiGraphics, "\u00a7l\u2699 ADMIN COURIER", 35, 30, 0.95f, -680437);
        this.drawScaledString(guiGraphics, "Configurare statii, chest-uri si nivele", 35, 42, 0.5f, -7035976);
        this.renderTabs(guiGraphics, mX, mY);
        if (activeTab >= 0 && activeTab <= 2) {
            this.renderListContent(guiGraphics, mX, mY);
        } else if (activeTab == 3) {
            this.renderSettingsContent(guiGraphics, mX, mY);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        String[] tabs = new String[]{"STATII", "CHEST-URI", "DESTINATII", "SETARI JOB"};
        int[] tabX = new int[]{200, 300, 400, 500};
        int[] tabW = new int[]{90, 90, 90, 105};
        for (int i = 0; i < tabs.length; ++i) {
            int bgCol;
            boolean isHover;
            boolean isSelected = activeTab == i;
            isHover = mX >= tabX[i] && mX <= tabX[i] + tabW[i] && mY >= 25 && mY <= 41;
            bgCol = isSelected ? 0x1EFFFFFF : (isHover ? 0xAFFFFFF : 0);
            int textCol = isSelected ? -680437 : (isHover ? -1906448 : -7035976);
            gui.fill(tabX[i], 25, tabX[i] + tabW[i], 41, bgCol);
            this.renderThinBorder(gui, tabX[i], 25, tabW[i], 16, isSelected ? 1089838603 : 0x10FFFFFF);
            this.drawCenteredScaledString(gui, tabs[i], tabX[i] + tabW[i] / 2, 30, 0.55f, textCol);
            if (!isSelected) continue;
            gui.fill(tabX[i] + 4, 39, tabX[i] + tabW[i] - 4, 41, -680437);
        }
    }

    private void renderListContent(GuiGraphics gui, int mX, int mY) {
        int size = activeTab == 0 ? ClientAccess.adminCourierStations.size() : (activeTab == 1 ? ClientAccess.adminCourierChests.size() : ClientAccess.adminCourierDestinations.size());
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
                JobDatabase.CourierStationData s = ClientAccess.adminCourierStations.get(i);
                this.drawScaledString(gui, s.name + " (" + s.type + ")", 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("X: %.1f, Y: %.1f, Z: %.1f | Yaw: %.0f | Lume: %s", s.x, s.y, s.z, Float.valueOf(s.yaw), s.world), 45, cy + 17, 0.48f, -7035976);
            } else if (activeTab == 1) {
                JobDatabase.CourierChestData c = ClientAccess.adminCourierChests.get(i);
                this.drawScaledString(gui, c.name, 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("X: %d, Y: %d, Z: %d | Lume: %s", c.x, c.y, c.z, c.world), 45, cy + 17, 0.48f, -7035976);
            } else if (activeTab == 2) {
                JobDatabase.CourierDestinationData d = ClientAccess.adminCourierDestinations.get(i);
                this.drawScaledString(gui, d.name, 45, cy + 5, 0.65f, -1);
                this.drawScaledString(gui, String.format("X: %.1f, Y: %.1f, Z: %.1f | Raza: %.1f | Lume: %s", d.x, d.y, d.z, d.radius, d.world), 45, cy + 17, 0.48f, -7035976);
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
            gui.fill(610, handleY, 613, handleY + handleH, -680437);
        }
    }

    private void renderSettingsContent(GuiGraphics gui, int mX, int mY) {
        gui.fill(35, 60, 145, 330, 0xFFFFFFF);
        this.renderThinBorder(gui, 35, 60, 110, 270, 0x15FFFFFF);
        this.drawCenteredScaledString(gui, "NIVELE JOB", 90, 65, 0.55f, -680437);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            boolean isHover;
            int cy = 76 + (i - 1) * 24;
            boolean isSelected = selectedLevel == i;
            isHover = mX >= 43 && mX <= 137 && mY >= cy && mY <= cy + 20;
            bgCol = isSelected ? 586522123 : (isHover ? 0x10FFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -680437 : (isHover ? -1906448 : -7035976);
            gui.fill(43, cy, 137, cy + 20, bgCol);
            this.renderThinBorder(gui, 43, cy, 94, 20, isSelected ? 1358274059 : 0x5FFFFFF);
            this.drawCenteredScaledString(gui, "Nivelul " + i, 90, cy + 6, 0.55f, textCol);
        }
        gui.fill(155, 60, 605, 330, 0xAFFFFFF);
        this.renderThinBorder(gui, 155, 60, 450, 270, 0x15FFFFFF);
        this.drawScaledString(gui, "SETARI GENERALE", 170, 65, 0.65f, -680437);
        this.drawScaledString(gui, "Plata per colet ($):", 170, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "XP per colet:", 170, 114, 0.55f, -1906448);
        this.drawScaledString(gui, "SETARI NIVEL " + selectedLevel, 390, 65, 0.65f, -680437);
        this.drawScaledString(gui, "XP necesar lvl up:", 390, 84, 0.55f, -1906448);
        this.drawScaledString(gui, "Pachete duba max:", 390, 114, 0.55f, -1906448);
        this.drawScaledString(gui, "Bonus plata colet:", 390, 144, 0.55f, -1906448);
        boolean hasCustomVehicle = false;
        String customEngineName = "";
        String customWheelName = "";
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminCourierLevelConfigs.size() >= selectedLevel) {
            EconomyConfig.CourierLevelConfig cfg = ClientAccess.adminCourierLevelConfigs.get(selectedLevel - 1);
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
        this.drawScaledString(gui, "Upgrade motor:", 390, 174, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaledString(gui, customEngineName, 485, 174, 0.5f, -15681151);
        } else {
            boolean isMotorHover = mX >= 500 && mX <= 580 && mY >= 170 && mY <= 186;
            gui.fill(500, 170, 580, 186, isMotorHover ? 0x1AFFFFFF : 0xDFFFFFF);
            this.renderThinBorder(gui, 500, 170, 80, 16, 0x22FFFFFF);
            String motorText = this.tempEngineStage == 2 ? "Gold Large" : "Iron Large";
            this.drawCenteredScaledString(gui, motorText, 540, 175, 0.5f, -13058568);
        }
        this.drawScaledString(gui, "Upgrade roti:", 390, 204, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaledString(gui, customWheelName, 485, 204, 0.5f, -15681151);
        } else {
            boolean isRotiHover = mX >= 500 && mX <= 580 && mY >= 200 && mY <= 216;
            gui.fill(500, 200, 580, 216, isRotiHover ? 0x1AFFFFFF : 0xDFFFFFF);
            this.renderThinBorder(gui, 500, 200, 80, 16, 0x22FFFFFF);
            String rotiText = this.tempWheelStage == 3 ? "Stage 3" : (this.tempWheelStage == 2 ? "Stage 2" : "Stage 1");
            this.drawCenteredScaledString(gui, rotiText, 540, 205, 0.5f, -13058568);
        }
        boolean isSetVehicleHover = mX >= 390 && mX <= 580 && mY >= 230 && mY <= 250;
        int vehicleBg = isSetVehicleHover ? -16411031 : -15681151;
        gui.fill(390, 230, 580, 250, vehicleBg);
        this.renderThinBorder(gui, 390, 230, 190, 20, 0x33FFFFFF);
        this.drawCenteredScaledString(gui, "\u00a7lSETEAZA MASINA ACTUALA", 485, 236, 0.52f, -1);
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminCourierLevelConfigs.size() >= selectedLevel) {
            String vType = ClientAccess.adminCourierLevelConfigs.get((int)(CourierAdminScreen.selectedLevel - 1)).vehicleType;
            if (vType == null || vType.isEmpty()) {
                vType = "vehicle:amazon";
            }
            this.drawScaledString(gui, "Model salvat: " + vType, 390, 256, 0.48f, -7035976);
            if (hasCustomVehicle) {
                boolean isResetHover = mX >= 535 && mX <= 575 && mY >= 254 && mY <= 264;
                int resetBg = isResetHover ? -1096636 : -2349530;
                gui.fill(535, 254, 575, 264, resetBg);
                this.renderThinBorder(gui, 535, 254, 40, 10, 0x33FFFFFF);
                this.drawCenteredScaledString(gui, "STERGE", 555, 256, 0.42f, -1);
            }
        }
        boolean isSaveHover = mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305;
        int saveBg = isSaveHover ? -680437 : -2525434;
        gui.fill(270, 280, 490, 305, saveBg);
        this.renderThinBorder(gui, 270, 280, 220, 25, 0x40FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA SETARI & NIVELE", 380, 288, 0.65f, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        int[] tabX = new int[]{200, 300, 400, 500};
        int[] tabW = new int[]{90, 90, 90, 105};
        for (i = 0; i < tabX.length; ++i) {
            if (mX < tabX[i] || mX > tabX[i] + tabW[i] || mY < 25 || mY > 41) continue;
            this.saveActiveLevelState();
            activeTab = i;
            scrollAmount = 0.0f;
            this.playClickSound();
            return true;
        }
        if (activeTab >= 0 && activeTab <= 2) {
            int size = activeTab == 0 ? ClientAccess.adminCourierStations.size() : (activeTab == 1 ? ClientAccess.adminCourierChests.size() : ClientAccess.adminCourierDestinations.size());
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
                        JobDatabase.CourierStationData s = ClientAccess.adminCourierStations.get(i2);
                        tx = s.x;
                        ty = s.y;
                        tz = s.z;
                    } else if (activeTab == 1) {
                        JobDatabase.CourierChestData c = ClientAccess.adminCourierChests.get(i2);
                        tx = c.x;
                        ty = c.y;
                        tz = c.z;
                    } else if (activeTab == 2) {
                        JobDatabase.CourierDestinationData d = ClientAccess.adminCourierDestinations.get(i2);
                        tx = d.x;
                        ty = d.y;
                        tz = d.z;
                    }
                    ModNetwork.sendToServer(new PacketCourierAdminAction(1, "", tx, ty, tz));
                    return true;
                }
                if (mX < 545 || mX > 595 || mY < cy + 6 || mY > cy + 24) continue;
                this.playClickSound();
                String name = "";
                int action = 0;
                if (activeTab == 0) {
                    name = ClientAccess.adminCourierStations.get((int)i2).name;
                    action = 2;
                } else if (activeTab == 1) {
                    name = ClientAccess.adminCourierChests.get((int)i2).name;
                    action = 3;
                } else if (activeTab == 2) {
                    name = ClientAccess.adminCourierDestinations.get((int)i2).name;
                    action = 4;
                }
                ModNetwork.sendToServer(new PacketCourierAdminAction(action, name, 0.0, 0.0, 0.0));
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
            if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminCourierLevelConfigs.size() >= selectedLevel) {
                EconomyConfig.CourierLevelConfig cfg = ClientAccess.adminCourierLevelConfigs.get(selectedLevel - 1);
                if (cfg.vehicleNbt != null && !cfg.vehicleNbt.isEmpty()) {
                    hasCustomVehicle = true;
                }
            }
            if (!hasCustomVehicle && mX >= 500 && mX <= 580 && mY >= 170 && mY <= 186) {
                this.playClickSound();
                this.tempEngineStage = this.tempEngineStage == 1 ? 2 : 1;
                return true;
            }
            if (!hasCustomVehicle && mX >= 500 && mX <= 580 && mY >= 200 && mY <= 216) {
                this.playClickSound();
                this.tempWheelStage = this.tempWheelStage == 3 ? 1 : this.tempWheelStage + 1;
                return true;
            }
            if (mX >= 270 && mX <= 490 && mY >= 280 && mY <= 305) {
                this.playClickSound();
                this.saveAllSettings();
                return true;
            }
            if (mX >= 390 && mX <= 580 && mY >= 230 && mY <= 250) {
                this.playClickSound();
                ModNetwork.sendToServer(new PacketCourierAdminAction(5, String.valueOf(selectedLevel), 0.0, 0.0, 0.0));
                return true;
            }
            if (hasCustomVehicle && mX >= 535 && mX <= 575 && mY >= 254 && mY <= 264) {
                this.playClickSound();
                ModNetwork.sendToServer(new PacketCourierAdminAction(6, String.valueOf(selectedLevel), 0.0, 0.0, 0.0));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void saveAllSettings() {
        this.saveActiveLevelState();
        try {
            double money = Double.parseDouble(this.moneyPerDeliveryEdit.getValue());
            int xp = Integer.parseInt(this.xpPerDeliveryEdit.getValue());
            ModNetwork.sendToServer(new PacketSaveCourierAdminSettings(money, xp, ClientAccess.adminCourierLevelConfigs));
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
