package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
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
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketElectricianAdminAction;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketSaveElectricianAdminSettings;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public final class ElectricianAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final int TAB_STATIONS = 0;
    private static final int TAB_DESTINATIONS = 1;
    private static final int TAB_SETTINGS = 2;
    private static final int LIST_X = 35;
    private static final int LIST_Y = 70;
    private static final int LIST_WIDTH = 570;
    private static final int LIST_HEIGHT = 228;
    private static final int ROW_HEIGHT = 42;
    private int activeTab = 0;
    private float scrollAmount;
    private float maxScroll;
    private EditBox moneyPerBagField;
    private EditBox moneyPer10BlocksField;
    private EditBox xpPerBagField;
    private static int selectedLevel = 1;
    private EditBox levelXpField;
    private EditBox levelBonusField;
    private int tempEngineStage = 1;
    private int tempWheelStage = 1;
    private int pendingDeleteAction;
    private String pendingDeleteName = "";
    private String localStatus = "";
    private boolean localStatusIsError;

    public ElectricianAdminScreen() {
        super((Component)Component.literal((String)"Administrare Electrician"));
    }

    protected void init() {
        this.clearWidgets();
        this.moneyPerBagField = new EditBox(this.font, this.screenX(300), this.screenY(90), this.screenSize(70), this.screenSize(16), (Component)Component.literal((String)"Money"));
        this.moneyPerBagField.setMaxLength(8);
        this.moneyPerBagField.setValue(String.valueOf(ClientAccess.adminElectricianMoneyPerDelivery));
        this.addRenderableWidget(this.moneyPerBagField);
        this.moneyPer10BlocksField = new EditBox(this.font, this.screenX(300), this.screenY(120), this.screenSize(70), this.screenSize(16), (Component)Component.literal((String)"Money 10 Blocks"));
        this.moneyPer10BlocksField.setMaxLength(8);
        this.moneyPer10BlocksField.setValue(String.valueOf(ClientAccess.adminElectricianMoneyPer10Blocks));
        this.addRenderableWidget(this.moneyPer10BlocksField);
        this.xpPerBagField = new EditBox(this.font, this.screenX(300), this.screenY(150), this.screenSize(70), this.screenSize(16), (Component)Component.literal((String)"XP"));
        this.xpPerBagField.setMaxLength(6);
        this.xpPerBagField.setValue(String.valueOf(ClientAccess.adminElectricianXpPerDelivery));
        this.addRenderableWidget(this.xpPerBagField);
        this.levelXpField = new EditBox(this.font, this.screenX(500), this.screenY(90), this.screenSize(80), this.screenSize(16), (Component)Component.literal((String)"Lvl XP"));
        this.levelXpField.setMaxLength(8);
        this.addRenderableWidget(this.levelXpField);
        this.levelBonusField = new EditBox(this.font, this.screenX(500), this.screenY(120), this.screenSize(80), this.screenSize(16), (Component)Component.literal((String)"Lvl Bonus"));
        this.levelBonusField.setMaxLength(8);
        this.addRenderableWidget(this.levelBonusField);
        this.loadLevelState(selectedLevel);
        this.updateFieldVisibility();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.updateFieldVisibility();
        graphics.fillGradient(0, 0, this.width, this.height, -16182501, -15261645);
        float scale = this.scale();
        int virtualMouseX = this.toVirtualX(mouseX);
        int virtualMouseY = this.toVirtualY(mouseY);
        graphics.pose().pushPose();
        graphics.pose().translate(this.originX(), this.originY(), 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        this.renderPanel(graphics, virtualMouseX, virtualMouseY);
        graphics.pose().popPose();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(20, 20, 620, 340, -317711836);
        ElectricianAdminScreen.border(graphics, 20, 20, 600, 320, 0x2EFFFFFF);
        graphics.fill(20, 20, 24, 340, -15293622);
        this.drawScaled(graphics, "ADMIN Electrician", 36, 31, 0.95f, -7934036);
        this.drawScaled(graphics, "Configurare statii, aparate si economie", 36, 45, 0.52f, -7035976);
        this.drawScaled(graphics, "Acces server-validat", 498, 47, 0.45f, -10193781);
        this.renderTabs(graphics, mouseX, mouseY);
        if (this.activeTab == 0) {
            this.renderStationList(graphics, mouseX, mouseY);
        } else if (this.activeTab == 1) {
            this.renderDestinationList(graphics, mouseX, mouseY);
        } else {
            this.renderSettings(graphics, mouseX, mouseY);
        }
        if (!this.localStatus.isEmpty()) {
            this.drawCenteredScaled(graphics, this.localStatus, 320, 318, 0.5f, this.localStatusIsError ? -219739 : -7934036);
        }
        if (this.pendingDeleteAction != 0) {
            this.renderDeleteConfirmation(graphics, mouseX, mouseY);
        }
    }

    private void renderTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        String[] labels = new String[]{"STATII", "PANOURI", "SETARI"};
        int[] positions = new int[]{328, 415, 492};
        int[] widths = new int[]{76, 66, 92};
        for (int index = 0; index < labels.length; ++index) {
            int background;
            boolean selected = this.activeTab == index;
            boolean hover = ElectricianAdminScreen.inBounds(mouseX, mouseY, positions[index], 28, widths[index], 18);
            background = selected ? 640996249 : (hover ? 0x14FFFFFF : 0);
            int color = selected ? -7934036 : (hover ? -460036 : -7035976);
            graphics.fill(positions[index], 28, positions[index] + widths[index], 46, background);
            ElectricianAdminScreen.border(graphics, positions[index], 28, widths[index], 18, selected ? 1430969984 : 0x18FFFFFF);
            this.drawCenteredScaled(graphics, labels[index], positions[index] + widths[index] / 2, 34, 0.52f, color);
            if (!selected) continue;
            graphics.fill(positions[index] + 5, 44, positions[index] + widths[index] - 5, 46, -14498466);
        }
    }

    private void renderStationList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<JobDatabase.ElectricianStationData> stations = ClientAccess.adminElectricianStations;
        this.renderListFrame(graphics, "STATII Electrician", stations.isEmpty(), mouseX, mouseY);
        this.updateScroll(stations.size());
        for (int index = 0; index < stations.size(); ++index) {
            JobDatabase.ElectricianStationData station = stations.get(index);
            int rowY = 70 + index * 42 - (int)this.scrollAmount;
            if (rowY + 42 < 70 || rowY > 298) continue;
            this.renderListRow(graphics, station.name + "  [" + station.type + "]", String.format(Locale.ROOT, "%s  |  X %.1f  Y %.1f  Z %.1f  |  yaw %.0f", station.world, station.x, station.y, station.z, Float.valueOf(station.yaw)), rowY, mouseX, mouseY);
        }
        this.renderScrollbar(graphics, stations.size());
    }

    private void renderDestinationList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<JobDatabase.ElectricianDestinationData> destinations = ClientAccess.adminElectricianDestinations;
        this.renderListFrame(graphics, "PANOURI DE REPARAT", destinations.isEmpty(), mouseX, mouseY);
        this.updateScroll(destinations.size());
        for (int index = 0; index < destinations.size(); ++index) {
            JobDatabase.ElectricianDestinationData destination = destinations.get(index);
            int rowY = 70 + index * 42 - (int)this.scrollAmount;
            if (rowY + 42 < 70 || rowY > 298) continue;
            this.renderListRow(graphics, destination.name, String.format(Locale.ROOT, "%s  |  X %.1f  Y %.1f  Z %.1f  |  raza %.1f", destination.world, destination.x, destination.y, destination.z, destination.radius), rowY, mouseX, mouseY);
        }
        this.renderScrollbar(graphics, destinations.size());
    }

    private void renderListFrame(GuiGraphics graphics, String title, boolean empty, int mouseX, int mouseY) {
        graphics.fill(35, 63, 605, 305, 0xDFFFFFF);
        ElectricianAdminScreen.border(graphics, 35, 63, 570, 242, 0x1AFFFFFF);
        this.drawScaled(graphics, title, 45, 67, 0.55f, -7934036);
        this.drawScaled(graphics, "TP", 488, 67, 0.46f, -7035976);
        this.drawScaled(graphics, "STERGE", 535, 67, 0.46f, -7035976);
        if (empty) {
            this.drawCenteredScaled(graphics, "Nu exista intrari configurate. Foloseste comenzile /electrician addstation sau adddestination.", 320, 178, 0.53f, -7035976);
        }
    }

    private void renderListRow(GuiGraphics graphics, String title, String details, int rowY, int mouseX, int mouseY) {
        boolean rowHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 39, rowY, 564, 39);
        graphics.fill(39, rowY, 603, rowY + 42 - 3, rowHover ? 0x18FFFFFF : 0xBFFFFFF);
        ElectricianAdminScreen.border(graphics, 39, rowY, 564, 39, rowHover ? 0x2DFFFFFF : 0x12FFFFFF);
        graphics.fill(39, rowY, 42, rowY + 42 - 3, -14498466);
        this.drawScaled(graphics, this.trimForWidth(title, 405, 0.62f), 49, rowY + 6, 0.62f, -460036);
        this.drawScaled(graphics, this.trimForWidth(details, 405, 0.46f), 49, rowY + 20, 0.46f, -7035976);
        boolean teleportHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 476, rowY + 8, 43, 18);
        graphics.fill(476, rowY + 8, 519, rowY + 26, teleportHover ? -16411031 : -16484265);
        ElectricianAdminScreen.border(graphics, 476, rowY + 8, 43, 18, 1299113911);
        this.drawCenteredScaled(graphics, "TP", 497, rowY + 13, 0.5f, -1);
        boolean deleteHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 524, rowY + 8, 72, 18);
        graphics.fill(524, rowY + 8, 596, rowY + 26, deleteHover ? -2349530 : -4645860);
        ElectricianAdminScreen.border(graphics, 524, rowY + 8, 72, 18, 1442620837);
        this.drawCenteredScaled(graphics, "STERGE", 560, rowY + 13, 0.47f, -1);
    }

    private void renderScrollbar(GuiGraphics graphics, int entryCount) {
        if (this.maxScroll <= 0.0f || entryCount == 0) {
            return;
        }
        int trackX = 602;
        graphics.fill(trackX, 73, trackX + 3, 295, 0x2AFFFFFF);
        int totalHeight = entryCount * 42;
        int handleHeight = Math.max(18, 51984 / totalHeight);
        int handleY = 70 + (int)(this.scrollAmount / this.maxScroll * (float)(228 - handleHeight));
        graphics.fill(trackX, handleY, trackX + 3, handleY + handleHeight, -14498466);
    }

    private void renderSettings(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean isSaveHover;
        graphics.fill(35, 70, 145, 298, 0xDFFFFFF);
        ElectricianAdminScreen.border(graphics, 35, 70, 110, 228, 0x1AFFFFFF);
        this.drawCenteredScaled(graphics, "NIVELE JOB", 90, 75, 0.55f, -7934036);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            int cy = 88 + (i - 1) * 20;
            boolean isSelected = selectedLevel == i;
            boolean isHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 43, cy, 94, 18);
            bgCol = isSelected ? 579268524 : (isHover ? 0x10FFFFFF : 0x5FFFFFF);
            int textCol = isSelected ? -7934036 : (isHover ? -460036 : -7035976);
            graphics.fill(43, cy, 137, cy + 18, bgCol);
            ElectricianAdminScreen.border(graphics, 43, cy, 94, 18, isSelected ? 1351020460 : 0x5FFFFFF);
            this.drawCenteredScaled(graphics, "Nivelul " + i, 90, cy + 5, 0.52f, textCol);
        }
        graphics.fill(155, 70, 605, 298, 0xDFFFFFF);
        ElectricianAdminScreen.border(graphics, 155, 70, 450, 228, 0x1AFFFFFF);
        this.drawScaled(graphics, "SETARI GENERALE", 170, 75, 0.65f, -7934036);
        this.drawScaled(graphics, "Plata per reparatie (Lei):", 170, 94, 0.55f, -1906448);
        this.drawScaled(graphics, "Plata per 10 blocuri (Lei):", 170, 124, 0.55f, -1906448);
        this.drawScaled(graphics, "XP per reparatie:", 170, 154, 0.55f, -1906448);
        this.drawScaled(graphics, "SETARI NIVEL " + selectedLevel, 390, 75, 0.65f, -7934036);
        this.drawScaled(graphics, "XP necesar lvl up:", 390, 94, 0.55f, -1906448);
        this.drawScaled(graphics, "Bonus plata per reparatie (Lei):", 390, 124, 0.55f, -1906448);
        boolean hasCustomVehicle = false;
        String customEngineName = "";
        String customWheelName = "";
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminElectricianLevelConfigs.size() >= selectedLevel) {
            EconomyConfig.ElectricianLevelConfig cfg = ClientAccess.adminElectricianLevelConfigs.get(selectedLevel - 1);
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
        this.drawScaled(graphics, "Upgrade motor:", 390, 154, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaled(graphics, customEngineName, 485, 154, 0.5f, -15681151);
        } else {
            boolean isMotorHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 500, 150, 80, 16);
            graphics.fill(500, 150, 580, 166, isMotorHover ? 0x1AFFFFFF : 0xDFFFFFF);
            ElectricianAdminScreen.border(graphics, 500, 150, 80, 16, 0x22FFFFFF);
            String motorText = this.tempEngineStage == 2 ? "Gold Large" : "Iron Large";
            this.drawCenteredScaled(graphics, motorText, 540, 155, 0.5f, -13058568);
        }
        this.drawScaled(graphics, "Upgrade roti:", 390, 184, 0.55f, -1906448);
        if (hasCustomVehicle) {
            this.drawScaled(graphics, customWheelName, 485, 184, 0.5f, -15681151);
        } else {
            boolean isRotiHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 500, 180, 80, 16);
            graphics.fill(500, 180, 580, 196, isRotiHover ? 0x1AFFFFFF : 0xDFFFFFF);
            ElectricianAdminScreen.border(graphics, 500, 180, 80, 16, 0x22FFFFFF);
            String rotiText = this.tempWheelStage == 3 ? "Stage 3" : (this.tempWheelStage == 2 ? "Stage 2" : "Stage 1");
            this.drawCenteredScaled(graphics, rotiText, 540, 185, 0.5f, -13058568);
        }
        boolean isSetVehicleHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 390, 205, 190, 20);
        int vehicleBg = isSetVehicleHover ? -16411031 : -15681151;
        graphics.fill(390, 205, 580, 225, vehicleBg);
        ElectricianAdminScreen.border(graphics, 390, 205, 190, 20, 0x33FFFFFF);
        this.drawCenteredScaled(graphics, "SETEAZA MASINA ACTUALA", 485, 211, 0.52f, -1);
        if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminElectricianLevelConfigs.size() >= selectedLevel) {
            String vType = ClientAccess.adminElectricianLevelConfigs.get((int)(ElectricianAdminScreen.selectedLevel - 1)).vehicleType;
            if (vType == null || vType.isEmpty()) {
                vType = "vehicle:amazon";
            }
            this.drawScaled(graphics, "Model salvat: " + this.trimForWidth(vType, 160, 0.45f), 390, 230, 0.45f, -7035976);
            if (hasCustomVehicle) {
                boolean isResetHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 535, 228, 40, 10);
                int resetBg = isResetHover ? -1096636 : -2349530;
                graphics.fill(535, 228, 575, 238, resetBg);
                ElectricianAdminScreen.border(graphics, 535, 228, 40, 10, 0x33FFFFFF);
                this.drawCenteredScaled(graphics, "STERGE", 555, 230, 0.42f, -1);
            }
        }
        int saveBg = (isSaveHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 220, 274, 220, 20)) ? -680437 : -2525434;
        graphics.fill(220, 274, 440, 294, saveBg);
        ElectricianAdminScreen.border(graphics, 220, 274, 220, 20, 0x40FFFFFF);
        this.drawCenteredScaled(graphics, "SALVEAZA SETARI & NIVELE", 330, 280, 0.6f, -1);
    }

    private void renderDeleteConfirmation(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, 640, 360, -1509949440);
        graphics.fill(161, 130, 479, 229, -14998222);
        ElectricianAdminScreen.border(graphics, 161, 130, 318, 99, 1727833509);
        this.drawCenteredScaled(graphics, "CONFIRMA STERGEREA", 320, 143, 0.75f, -219739);
        this.drawCenteredScaled(graphics, "Intrarea '" + this.trimForWidth(this.pendingDeleteName, 220, 0.52f) + "' va fi eliminata definitiv.", 320, 162, 0.52f, -1906448);
        this.drawCenteredScaled(graphics, "Aceasta actiune nu poate fi anulata.", 320, 174, 0.48f, -7035976);
        boolean cancelHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 184, 194, 124, 22);
        graphics.fill(184, 194, 308, 216, cancelHover ? -12102295 : -13418155);
        ElectricianAdminScreen.border(graphics, 184, 194, 124, 22, 0x40FFFFFF);
        this.drawCenteredScaled(graphics, "ANULEAZA", 246, 201, 0.54f, -1);
        boolean confirmHover = ElectricianAdminScreen.inBounds(mouseX, mouseY, 332, 194, 124, 22);
        graphics.fill(332, 194, 456, 216, confirmHover ? -2349530 : -4645860);
        ElectricianAdminScreen.border(graphics, 332, 194, 124, 22, 1442620837);
        this.drawCenteredScaled(graphics, "STERGE", 394, 201, 0.54f, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int virtualMouseX = this.toVirtualX(mouseX);
        int virtualMouseY = this.toVirtualY(mouseY);
        if (this.pendingDeleteAction != 0) {
            if (ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 184, 194, 124, 22)) {
                this.clearPendingDelete();
                ElectricianAdminScreen.playClickSound();
                return true;
            }
            if (ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 332, 194, 124, 22)) {
                ModNetwork.sendToServer(new PacketElectricianAdminAction(this.pendingDeleteAction, this.pendingDeleteName));
                this.localStatus = "Stergerea a fost trimisa spre validare.";
                this.localStatusIsError = false;
                this.clearPendingDelete();
                ElectricianAdminScreen.playClickSound();
                return true;
            }
            return true;
        }
        int[] tabPositions = new int[]{328, 415, 492};
        int[] tabWidths = new int[]{76, 66, 92};
        for (int index = 0; index < tabPositions.length; ++index) {
            if (!ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, tabPositions[index], 28, tabWidths[index], 18)) continue;
            this.saveActiveLevelState();
            this.activeTab = index;
            this.scrollAmount = 0.0f;
            this.localStatus = "";
            this.updateFieldVisibility();
            ElectricianAdminScreen.playClickSound();
            return true;
        }
        if (this.activeTab == 2) {
            for (int i = 1; i <= 10; ++i) {
                int cy = 88 + (i - 1) * 20;
                if (!ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 43, cy, 94, 18)) continue;
                ElectricianAdminScreen.playClickSound();
                this.loadLevelState(i);
                return true;
            }
            boolean hasCustomVehicle = false;
            if (selectedLevel >= 1 && selectedLevel <= 10 && ClientAccess.adminElectricianLevelConfigs.size() >= selectedLevel) {
                EconomyConfig.ElectricianLevelConfig cfg = ClientAccess.adminElectricianLevelConfigs.get(selectedLevel - 1);
                if (cfg.vehicleNbt != null && !cfg.vehicleNbt.isEmpty()) {
                    hasCustomVehicle = true;
                }
            }
            if (!hasCustomVehicle && ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 500, 150, 80, 16)) {
                ElectricianAdminScreen.playClickSound();
                this.tempEngineStage = this.tempEngineStage == 1 ? 2 : 1;
                return true;
            }
            if (!hasCustomVehicle && ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 500, 180, 80, 16)) {
                ElectricianAdminScreen.playClickSound();
                this.tempWheelStage = this.tempWheelStage == 3 ? 1 : this.tempWheelStage + 1;
                return true;
            }
            if (ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 220, 274, 220, 20)) {
                ElectricianAdminScreen.playClickSound();
                this.saveAllSettings();
                return true;
            }
            if (ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 390, 205, 190, 20)) {
                ElectricianAdminScreen.playClickSound();
                ModNetwork.sendToServer(new PacketElectricianAdminAction(5, String.valueOf(selectedLevel)));
                return true;
            }
            if (hasCustomVehicle && ElectricianAdminScreen.inBounds(virtualMouseX, virtualMouseY, 535, 228, 40, 10)) {
                ElectricianAdminScreen.playClickSound();
                ModNetwork.sendToServer(new PacketElectricianAdminAction(6, String.valueOf(selectedLevel)));
                return true;
            }
        }
        if ((this.activeTab == 0 || this.activeTab == 1) && this.handleListClick(virtualMouseX, virtualMouseY)) {
            ElectricianAdminScreen.playClickSound();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleListClick(int mouseX, int mouseY) {
        String entryName;
        int entryCount;
        int index = (int)(((float)(mouseY - 70) + this.scrollAmount) / 42.0f);
        entryCount = this.activeTab == 0 ? ClientAccess.adminElectricianStations.size() : ClientAccess.adminElectricianDestinations.size();
        if (index < 0 || index >= entryCount) {
            return false;
        }
        int rowY = 70 + index * 42 - (int)this.scrollAmount;
        String string = entryName = this.activeTab == 0 ? ClientAccess.adminElectricianStations.get((int)index).name : ClientAccess.adminElectricianDestinations.get((int)index).name;
        if (ElectricianAdminScreen.inBounds(mouseX, mouseY, 476, rowY + 8, 43, 18)) {
            int action = this.activeTab == 0 ? 1 : 3;
            ModNetwork.sendToServer(new PacketElectricianAdminAction(action, entryName));
            return true;
        }
        if (ElectricianAdminScreen.inBounds(mouseX, mouseY, 524, rowY + 8, 72, 18)) {
            this.pendingDeleteAction = this.activeTab == 0 ? 2 : 4;
            this.pendingDeleteName = entryName;
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (this.pendingDeleteAction == 0 && (this.activeTab == 0 || this.activeTab == 1) && ElectricianAdminScreen.inBounds(this.toVirtualX(mouseX), this.toVirtualY(mouseY), 35, 70, 570, 228)) {
            this.scrollAmount = ElectricianAdminScreen.clamp(this.scrollAmount - (float)amount * 18.0f, 0.0f, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            if (this.pendingDeleteAction != 0) {
                this.clearPendingDelete();
            } else {
                this.saveActiveLevelState();
                this.onClose();
            }
            ElectricianAdminScreen.playClickSound();
            return true;
        }
        if (keyCode == 257 && this.activeTab == 2) {
            this.saveAllSettings();
            ElectricianAdminScreen.playClickSound();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void saveActiveLevelState() {
        if (selectedLevel < 1 || selectedLevel > 10 || ClientAccess.adminElectricianLevelConfigs.size() < selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpField.getValue());
            double bonus = Double.parseDouble(this.levelBonusField.getValue());
            EconomyConfig.ElectricianLevelConfig cfg = ClientAccess.adminElectricianLevelConfigs.get(selectedLevel - 1);
            cfg.xpRequired = xp;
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
        if (level >= 1 && level <= 10 && ClientAccess.adminElectricianLevelConfigs.size() >= level) {
            EconomyConfig.ElectricianLevelConfig cfg = ClientAccess.adminElectricianLevelConfigs.get(level - 1);
            this.levelXpField.setValue(String.valueOf(cfg.xpRequired));
            this.levelBonusField.setValue(String.valueOf(cfg.deliveryMoneyBonus));
            this.tempEngineStage = cfg.engineStage;
            this.tempWheelStage = cfg.wheelStage;
        }
    }

    private void saveAllSettings() {
        this.saveActiveLevelState();
        try {
            double money = Double.parseDouble(this.moneyPerBagField.getValue().replace(',', '.'));
            double money10Blocks = Double.parseDouble(this.moneyPer10BlocksField.getValue().replace(',', '.'));
            int xp = Integer.parseInt(this.xpPerBagField.getValue());
            if (!Double.isFinite(money) || money < 0.0 || money > 10000.0 || !Double.isFinite(money10Blocks) || money10Blocks < 0.0 || money10Blocks > 10000.0 || xp < 0 || xp > 100000) {
                throw new NumberFormatException();
            }
            ModNetwork.sendToServer(new PacketSaveElectricianAdminSettings(money, money10Blocks, xp, ClientAccess.adminElectricianLevelConfigs));
            this.localStatus = "Setarile au fost trimise spre salvare.";
            this.localStatusIsError = false;
        }
        catch (NumberFormatException e) {
            this.localStatus = "Introdu valori valide pentru setari.";
            this.localStatusIsError = true;
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.6f));
        }
    }

    private void updateScroll(int entryCount) {
        this.maxScroll = Math.max(0.0f, (float)(entryCount * 42 - 228));
        this.scrollAmount = ElectricianAdminScreen.clamp(this.scrollAmount, 0.0f, this.maxScroll);
    }

    private void updateFieldVisibility() {
        if (this.moneyPerBagField != null) {
            boolean visible;
            this.moneyPerBagField.visible = visible = this.activeTab == 2 && this.pendingDeleteAction == 0;
            this.moneyPer10BlocksField.visible = visible;
            this.xpPerBagField.visible = visible;
            this.levelXpField.visible = visible;
            this.levelBonusField.visible = visible;
        }
    }

    private void clearPendingDelete() {
        this.pendingDeleteAction = 0;
        this.pendingDeleteName = "";
        this.updateFieldVisibility();
    }

    private float scale() {
        return Math.min((float)this.width / 640.0f, (float)this.height / 360.0f);
    }

    private float originX() {
        return ((float)this.width - 640.0f * this.scale()) / 2.0f;
    }

    private float originY() {
        return ((float)this.height - 360.0f * this.scale()) / 2.0f;
    }

    private int toVirtualX(double screenX) {
        return (int)((screenX - (double)this.originX()) / (double)this.scale());
    }

    private int toVirtualY(double screenY) {
        return (int)((screenY - (double)this.originY()) / (double)this.scale());
    }

    private int screenX(int virtualX) {
        return Math.round(this.originX() + (float)virtualX * this.scale());
    }

    private int screenY(int virtualY) {
        return Math.round(this.originY() + (float)virtualY * this.scale());
    }

    private int screenSize(int virtualSize) {
        return Math.max(1, Math.round((float)virtualSize * this.scale()));
    }

    private String trimForWidth(String text, int maxWidth, float textScale) {
        if ((float)this.font.width(text) * textScale <= (float)maxWidth) {
            return text;
        }
        String ellipsis = "...";
        return this.font.plainSubstrByWidth(text, (int)((float)maxWidth / textScale) - this.font.width(ellipsis)) + ellipsis;
    }

    private static boolean inBounds(int mouseX, int mouseY, int x, int y, int buttonWidth, int buttonHeight) {
        return mouseX >= x && mouseX <= x + buttonWidth && mouseY >= y && mouseY <= y + buttonHeight;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String formatMoney(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }

    private void drawScaled(GuiGraphics graphics, String text, int x, int y, float textScale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate((float)x, (float)y, 0.0f);
        graphics.pose().scale(textScale, textScale, 1.0f);
        graphics.drawString(this.font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private void drawCenteredScaled(GuiGraphics graphics, String text, int centerX, int y, float textScale, int color) {
        int textWidth = Math.round((float)this.font.width(text) * textScale);
        this.drawScaled(graphics, text, centerX - textWidth / 2, y, textScale, color);
    }

    private static void border(GuiGraphics graphics, int x, int y, int borderWidth, int borderHeight, int color) {
        graphics.fill(x, y, x + borderWidth, y + 1, color);
        graphics.fill(x, y + borderHeight - 1, x + borderWidth, y + borderHeight, color);
        graphics.fill(x, y, x + 1, y + borderHeight, color);
        graphics.fill(x + borderWidth - 1, y, x + borderWidth, y + borderHeight, color);
    }

    private static void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }
}
