package ro.solarstudios.flowcity.egk.jobs.padurar.client.gui;

import java.util.List;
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
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketPadurarAdminAction;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketSavePadurarAdminSettings;

public class PadurarAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static int activeTab = 0;
    private EditBox moneyPerLogEdit;
    private EditBox xpPerLogEdit;
    private int selectedLevel = 1;
    private EditBox levelXpEdit;
    private EditBox levelBonusEdit;
    private EditBox newZoneNameEdit;
    private EditBox newStationNameEdit;
    private EditBox newWoodTypeIdEdit;
    private float scrollAmount = 0.0f;
    private float maxScroll = 0.0f;
    private boolean showDeleteModal = false;
    private int pendingDeleteAction = -1;
    private String pendingDeleteName = "";

    public PadurarAdminScreen() {
        super((Component)Component.literal((String)"Padurar Admin Panel"));
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        this.moneyPerLogEdit = new EditBox(this.font, (int)(170.0f * scaleX), (int)(125.0f * scaleY), (int)(110.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"Money per log"));
        this.moneyPerLogEdit.setMaxLength(8);
        this.moneyPerLogEdit.setValue(String.valueOf(ClientAccess.adminPadurarMoneyPerLog));
        this.addRenderableWidget((GuiEventListener)this.moneyPerLogEdit);
        this.xpPerLogEdit = new EditBox(this.font, (int)(170.0f * scaleX), (int)(165.0f * scaleY), (int)(110.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"XP per log"));
        this.xpPerLogEdit.setMaxLength(6);
        this.xpPerLogEdit.setValue(String.valueOf(ClientAccess.adminPadurarXpPerLog));
        this.addRenderableWidget((GuiEventListener)this.xpPerLogEdit);
        this.levelXpEdit = new EditBox(this.font, (int)(350.0f * scaleX), (int)(125.0f * scaleY), (int)(110.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"Level XP"));
        this.levelXpEdit.setMaxLength(8);
        this.addRenderableWidget((GuiEventListener)this.levelXpEdit);
        this.levelBonusEdit = new EditBox(this.font, (int)(350.0f * scaleX), (int)(165.0f * scaleY), (int)(110.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"Level Bonus"));
        this.levelBonusEdit.setMaxLength(8);
        this.addRenderableWidget((GuiEventListener)this.levelBonusEdit);
        this.loadLevelState(this.selectedLevel);
        this.newZoneNameEdit = new EditBox(this.font, (int)(40.0f * scaleX), (int)(315.0f * scaleY), (int)(140.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"Nume Zona"));
        this.newZoneNameEdit.setMaxLength(24);
        this.newZoneNameEdit.setHint((Component)Component.literal((String)"Nume zona..."));
        this.addRenderableWidget((GuiEventListener)this.newZoneNameEdit);
        this.newStationNameEdit = new EditBox(this.font, (int)(40.0f * scaleX), (int)(315.0f * scaleY), (int)(140.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"Nume Statie"));
        this.newStationNameEdit.setMaxLength(24);
        this.newStationNameEdit.setHint((Component)Component.literal((String)"Nume statie..."));
        this.addRenderableWidget((GuiEventListener)this.newStationNameEdit);
        this.newWoodTypeIdEdit = new EditBox(this.font, (int)(40.0f * scaleX), (int)(315.0f * scaleY), (int)(180.0f * scaleX), (int)(18.0f * scaleY), (Component)Component.literal((String)"ID Lemn"));
        this.newWoodTypeIdEdit.setMaxLength(64);
        this.newWoodTypeIdEdit.setHint((Component)Component.literal((String)"minecraft:oak_log..."));
        this.addRenderableWidget((GuiEventListener)this.newWoodTypeIdEdit);
        this.updateWidgetVisibility();
    }

    private void saveActiveLevelState() {
        if (this.selectedLevel < 1 || this.selectedLevel > 10 || ClientAccess.adminPadurarLevelConfigs.size() < this.selectedLevel) {
            return;
        }
        try {
            int xp = Integer.parseInt(this.levelXpEdit.getValue().trim());
            double bonus = Double.parseDouble(this.levelBonusEdit.getValue().trim().replace(",", "."));
            EconomyConfig.PadurarLevelConfig cfg = ClientAccess.adminPadurarLevelConfigs.get(this.selectedLevel - 1);
            cfg.xpRequired = xp;
            cfg.logMoneyBonus = bonus;
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void loadLevelState(int level) {
        this.saveActiveLevelState();
        this.selectedLevel = level;
        if (level >= 1 && level <= 10 && ClientAccess.adminPadurarLevelConfigs.size() >= level) {
            EconomyConfig.PadurarLevelConfig cfg = ClientAccess.adminPadurarLevelConfigs.get(level - 1);
            this.levelXpEdit.setValue(String.valueOf(cfg.xpRequired));
            this.levelBonusEdit.setValue(String.valueOf(cfg.logMoneyBonus));
        }
    }

    private void updateWidgetVisibility() {
        if (this.moneyPerLogEdit != null) {
            boolean bl = this.moneyPerLogEdit.visible = activeTab == 3;
        }
        if (this.xpPerLogEdit != null) {
            boolean bl = this.xpPerLogEdit.visible = activeTab == 3;
        }
        if (this.levelXpEdit != null) {
            boolean bl = this.levelXpEdit.visible = activeTab == 3;
        }
        if (this.levelBonusEdit != null) {
            boolean bl = this.levelBonusEdit.visible = activeTab == 3;
        }
        if (this.newZoneNameEdit != null) {
            boolean bl = this.newZoneNameEdit.visible = activeTab == 0 && !this.showDeleteModal;
        }
        if (this.newStationNameEdit != null) {
            boolean bl = this.newStationNameEdit.visible = activeTab == 1 && !this.showDeleteModal;
        }
        if (this.newWoodTypeIdEdit != null) {
            this.newWoodTypeIdEdit.visible = activeTab == 2 && !this.showDeleteModal;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.updateWidgetVisibility();
        this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16052455, -14804149);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        guiGraphics.fill(20, 15, 620, 55, -837871830);
        this.drawScaledString(guiGraphics, "ADMIN PADURAR", 35, 25, 1.2f, -14498466);
        this.drawScaledString(guiGraphics, "Gestionare Zone Padure, Statii NPC, Tipuri Lemn si Economie", 35, 40, 0.7f, -7035976);
        this.renderTabs(guiGraphics, virtualMouseX, virtualMouseY);
        guiGraphics.fill(20, 60, 620, 345, -1106307286);
        switch (activeTab) {
            case 0: {
                this.renderZonesTab(guiGraphics, virtualMouseX, virtualMouseY);
                break;
            }
            case 1: {
                this.renderStationsTab(guiGraphics, virtualMouseX, virtualMouseY);
                break;
            }
            case 2: {
                this.renderWoodTypesTab(guiGraphics, virtualMouseX, virtualMouseY);
                break;
            }
            case 3: {
                this.renderSettingsTab(guiGraphics, virtualMouseX, virtualMouseY);
            }
        }
        if (this.showDeleteModal) {
            this.renderDeleteModal(guiGraphics, virtualMouseX, virtualMouseY);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTabs(GuiGraphics gui, int mX, int mY) {
        String[] tabs = new String[]{"Zone Padure", "Statii NPC", "Tipuri Lemn", "Economie"};
        int startX = 250;
        int tabW = 88;
        int tabH = 26;
        for (int i = 0; i < tabs.length; ++i) {
            int bg;
            boolean selected;
            int tx = startX + i * 92;
            int ty = 22;
            boolean hovered = mX >= tx && mX <= tx + tabW && mY >= ty && mY <= ty + tabH;
            boolean bl = selected = activeTab == i;
            int n = selected ? -14498466 : (bg = hovered ? 0x40FFFFFF : 0x20FFFFFF);
            int textCol = selected ? -1 : (hovered ? -1906448 : -7035976);
            gui.fill(tx, ty, tx + tabW, ty + tabH, bg);
            this.drawCenteredScaledString(gui, tabs[i], tx + tabW / 2, ty + 8, 0.7f, textCol);
        }
    }

    private void renderZonesTab(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "Zone de Taiere Copaci inregistrate (" + ClientAccess.adminPadurarZones.size() + ")", 35, 72, 0.8f, -1906448);
        int listX = 35;
        int listY = 90;
        int listW = 570;
        int listH = 215;
        int rowH = 40;
        List<JobDatabase.PadurarZoneData> zones = ClientAccess.adminPadurarZones;
        this.maxScroll = Math.max(0, zones.size() * rowH - listH);
        if (this.scrollAmount > this.maxScroll) {
            this.scrollAmount = this.maxScroll;
        }
        gui.enableScissor(listX, listY, listX + listW, listY + listH);
        int currentY = listY - (int)this.scrollAmount;
        for (JobDatabase.PadurarZoneData z : zones) {
            if (currentY + rowH >= listY && currentY <= listY + listH) {
                gui.fill(listX, currentY, listX + listW, currentY + rowH - 4, 1075718459);
                this.drawScaledString(gui, z.name, listX + 10, currentY + 6, 0.85f, -14498466);
                this.drawScaledString(gui, "Lume: " + z.world + " | Bounds: (" + z.x1 + "," + z.y1 + "," + z.z1 + ") -> (" + z.x2 + "," + z.y2 + "," + z.z2 + ")", listX + 10, currentY + 22, 0.65f, -7035976);
                int tpX = listX + listW - 140;
                int btnY = currentY + 8;
                boolean tpHovered = mX >= tpX && mX <= tpX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(tpX, btnY, tpX + 60, btnY + 20, tpHovered ? -12877066 : -2143583498);
                this.drawCenteredScaledString(gui, "Teleport", tpX + 30, btnY + 6, 0.7f, -1);
                int delX = listX + listW - 70;
                boolean delHovered = mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(delX, btnY, delX + 60, btnY + 20, delHovered ? -1096636 : -2131803068);
                this.drawCenteredScaledString(gui, "Sterge", delX + 30, btnY + 6, 0.7f, -1);
            }
            currentY += rowH;
        }
        gui.disableScissor();
        gui.fill(35, 310, 605, 340, 1612589371);
        int addBtnX = 190;
        boolean addHovered = mX >= addBtnX && mX <= addBtnX + 150 && mY >= 314 && mY <= 334;
        gui.fill(addBtnX, 314, addBtnX + 150, 334, addHovered ? -14498466 : -2145204898);
        this.drawCenteredScaledString(gui, "Adauga Zona Noua (Aici)", addBtnX + 75, 320, 0.75f, -1);
    }

    private void renderStationsTab(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "Statii Padurar (NPC si Payout) (" + ClientAccess.adminPadurarStations.size() + ")", 35, 72, 0.8f, -1906448);
        int listX = 35;
        int listY = 90;
        int listW = 570;
        int listH = 215;
        int rowH = 40;
        List<JobDatabase.StationData> stations = ClientAccess.adminPadurarStations;
        this.maxScroll = Math.max(0, stations.size() * rowH - listH);
        if (this.scrollAmount > this.maxScroll) {
            this.scrollAmount = this.maxScroll;
        }
        gui.enableScissor(listX, listY, listX + listW, listY + listH);
        int currentY = listY - (int)this.scrollAmount;
        for (JobDatabase.StationData s : stations) {
            if (currentY + rowH >= listY && currentY <= listY + listH) {
                gui.fill(listX, currentY, listX + listW, currentY + rowH - 4, 1075718459);
                String badge = s.type.equalsIgnoreCase("NPC") ? " [NPC Angajare]" : " [PAYOUT Salariu]";
                int badgeCol = s.type.equalsIgnoreCase("NPC") ? -12877066 : -1395960;
                this.drawScaledString(gui, s.name + badge, listX + 10, currentY + 6, 0.85f, badgeCol);
                this.drawScaledString(gui, "Lume: " + s.world + " | Coordonate: X:" + String.format("%.1f", s.x) + " Y:" + String.format("%.1f", s.y) + " Z:" + String.format("%.1f", s.z) + " Yaw:" + (int)s.yaw, listX + 10, currentY + 22, 0.65f, -7035976);
                int tpX = listX + listW - 140;
                int btnY = currentY + 8;
                boolean tpHovered = mX >= tpX && mX <= tpX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(tpX, btnY, tpX + 60, btnY + 20, tpHovered ? -12877066 : -2143583498);
                this.drawCenteredScaledString(gui, "Teleport", tpX + 30, btnY + 6, 0.7f, -1);
                int delX = listX + listW - 70;
                boolean delHovered = mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(delX, btnY, delX + 60, btnY + 20, delHovered ? -1096636 : -2131803068);
                this.drawCenteredScaledString(gui, "Sterge", delX + 30, btnY + 6, 0.7f, -1);
            }
            currentY += rowH;
        }
        gui.disableScissor();
        gui.fill(35, 310, 605, 340, 1612589371);
        int addNpcX = 190;
        boolean addNpcHovered = mX >= addNpcX && mX <= addNpcX + 120 && mY >= 314 && mY <= 334;
        gui.fill(addNpcX, 314, addNpcX + 120, 334, addNpcHovered ? -12877066 : -2143583498);
        this.drawCenteredScaledString(gui, "Statie NPC", addNpcX + 60, 320, 0.75f, -1);
        int addPayX = 320;
        boolean addPayHovered = mX >= addPayX && mX <= addPayX + 120 && mY >= 314 && mY <= 334;
        gui.fill(addPayX, 314, addPayX + 120, 334, addPayHovered ? -1395960 : -2132102392);
        this.drawCenteredScaledString(gui, "Statie Payout", addPayX + 60, 320, 0.75f, -1);
    }

    private void renderWoodTypesTab(GuiGraphics gui, int mX, int mY) {
        String info = ClientAccess.adminPadurarAllowedWood.isEmpty() ? "Tipuri de Lemn Permise (Implicit: Toate din tag-ul vanilla minecraft:logs)" : "Tipuri de Lemn Permise Configurate Custom (" + ClientAccess.adminPadurarAllowedWood.size() + ")";
        this.drawScaledString(gui, info, 35, 72, 0.8f, -1906448);
        int listX = 35;
        int listY = 90;
        int listW = 570;
        int listH = 215;
        int rowH = 34;
        List<String> woodTypes = ClientAccess.adminPadurarAllowedWood;
        this.maxScroll = Math.max(0, woodTypes.size() * rowH - listH);
        if (this.scrollAmount > this.maxScroll) {
            this.scrollAmount = this.maxScroll;
        }
        gui.enableScissor(listX, listY, listX + listW, listY + listH);
        int currentY = listY - (int)this.scrollAmount;
        for (String woodId : woodTypes) {
            if (currentY + rowH >= listY && currentY <= listY + listH) {
                gui.fill(listX, currentY, listX + listW, currentY + rowH - 4, 1075718459);
                this.drawScaledString(gui, woodId, listX + 10, currentY + 8, 0.85f, -1395960);
                int getX = listX + listW - 140;
                int btnY = currentY + 5;
                boolean getHovered = mX >= getX && mX <= getX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(getX, btnY, getX + 60, btnY + 20, getHovered ? -12877066 : -2143583498);
                this.drawCenteredScaledString(gui, "Ia Item", getX + 30, btnY + 6, 0.7f, -1);
                int delX = listX + listW - 70;
                boolean delHovered = mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20;
                gui.fill(delX, btnY, delX + 60, btnY + 20, delHovered ? -1096636 : -2131803068);
                this.drawCenteredScaledString(gui, "Sterge", delX + 30, btnY + 6, 0.7f, -1);
            }
            currentY += rowH;
        }
        gui.disableScissor();
        gui.fill(35, 310, 605, 340, 1612589371);
        int addHeldX = 230;
        boolean heldHovered = mX >= addHeldX && mX <= addHeldX + 160 && mY >= 314 && mY <= 334;
        gui.fill(addHeldX, 314, addHeldX + 160, 334, heldHovered ? -1395960 : -2132102392);
        this.drawCenteredScaledString(gui, "Adauga Lemn din Mana", addHeldX + 80, 320, 0.72f, -1);
        int addIdX = 400;
        boolean idHovered = mX >= addIdX && mX <= addIdX + 120 && mY >= 314 && mY <= 334;
        gui.fill(addIdX, 314, addIdX + 120, 334, idHovered ? -14498466 : -2145204898);
        this.drawCenteredScaledString(gui, "Adauga dupa ID", addIdX + 60, 320, 0.75f, -1);
    }

    private void renderSettingsTab(GuiGraphics gui, int mX, int mY) {
        this.drawScaledString(gui, "Configurare Economie si XP Padurar", 35, 72, 0.8f, -1906448);
        gui.fill(35, 85, 145, 335, 0x1AFFFFFF);
        this.drawCenteredScaledString(gui, "NIVELE JOB", 90, 90, 0.65f, -14498466);
        for (int i = 1; i <= 10; ++i) {
            int bgCol;
            boolean isHover;
            int cy = 105 + (i - 1) * 22;
            boolean isSelected = this.selectedLevel == i;
            boolean bl = isHover = mX >= 40 && mX <= 140 && mY >= cy && mY <= cy + 18;
            int n = isSelected ? 857916766 : (bgCol = isHover ? 0x1AFFFFFF : 0xAFFFFFF);
            int textCol = isSelected ? -14498466 : (isHover ? -1906448 : -7035976);
            gui.fill(40, cy, 140, cy + 18, bgCol);
            this.drawCenteredScaledString(gui, "Nivelul " + i, 90, cy + 5, 0.55f, textCol);
        }
        gui.fill(155, 85, 605, 335, 0xAFFFFFF);
        this.drawScaledString(gui, "SETARI GENERALE", 170, 92, 0.65f, -14498466);
        this.drawScaledString(gui, "Plata per Bustean (Lei):", 170, 110, 0.55f, -3418655);
        this.drawScaledString(gui, "XP per Bustean:", 170, 150, 0.55f, -3418655);
        this.drawScaledString(gui, "SETARI NIVEL " + this.selectedLevel, 350, 92, 0.65f, -14498466);
        this.drawScaledString(gui, "XP necesar lvl up:", 350, 110, 0.55f, -3418655);
        this.drawScaledString(gui, "Bonus plata bustean (Lei):", 350, 150, 0.55f, -3418655);
        this.drawScaledString(gui, "Nota: Bonusul de nivel se adauga la plata de baza per bustean taiat.", 170, 190, 0.55f, -10193781);
        int saveX = 220;
        int saveY = 230;
        int saveW = 200;
        int saveH = 32;
        boolean hovered = mX >= saveX && mX <= saveX + saveW && mY >= saveY && mY <= saveY + saveH;
        gui.fill(saveX, saveY, saveX + saveW, saveY + saveH, hovered ? -14498466 : -2145204898);
        this.drawCenteredScaledString(gui, "SALVEAZA SETARILE", saveX + saveW / 2, saveY + 11, 0.85f, -1);
    }

    private void renderDeleteModal(GuiGraphics gui, int mX, int mY) {
        gui.fill(0, 0, 640, 360, -1442840576);
        int modalX = 170;
        int modalY = 110;
        int modalW = 300;
        int modalH = 140;
        gui.fill(modalX, modalY, modalX + modalW, modalY + modalH, -15788246);
        gui.fill(modalX + 2, modalY + 2, modalX + modalW - 2, modalY + modalH - 2, -14800581);
        this.drawCenteredScaledString(gui, "CONFIRMARE STERGERE", modalX + modalW / 2, modalY + 20, 1.0f, -1096636);
        this.drawCenteredScaledString(gui, "Esti sigur ca vrei sa stergi '" + this.pendingDeleteName + "'?", modalX + modalW / 2, modalY + 50, 0.75f, -1906448);
        int cX = modalX + 40;
        int btnY = modalY + 90;
        boolean cHovered = mX >= cX && mX <= cX + 100 && mY >= btnY && mY <= btnY + 28;
        gui.fill(cX, btnY, cX + 100, btnY + 28, cHovered ? -1096636 : -2131803068);
        this.drawCenteredScaledString(gui, "Sterge", cX + 50, btnY + 9, 0.8f, -1);
        int cancelX = modalX + 160;
        boolean cancelHovered = mX >= cancelX && mX <= cancelX + 100 && mY >= btnY && mY <= btnY + 28;
        gui.fill(cancelX, btnY, cancelX + 100, btnY + 28, cancelHovered ? -10193781 : -2140900213);
        this.drawCenteredScaledString(gui, "Renunta", cancelX + 50, btnY + 9, 0.8f, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        if (this.showDeleteModal) {
            int modalX = 170;
            int modalY = 110;
            int modalW = 300;
            int btnY = modalY + 90;
            int cX = modalX + 40;
            if (mX >= cX && mX <= cX + 100 && mY >= btnY && mY <= btnY + 28) {
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                ModNetwork.sendToServer(new PacketPadurarAdminAction(this.pendingDeleteAction, this.pendingDeleteName, "", 0.0, 0.0, 0.0));
                this.showDeleteModal = false;
                return true;
            }
            int cancelX = modalX + 160;
            if (mX >= cancelX && mX <= cancelX + 100 && mY >= btnY && mY <= btnY + 28) {
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                this.showDeleteModal = false;
                return true;
            }
            return true;
        }
        String[] tabs = new String[]{"Zone Padure", "Statii NPC", "Tipuri Lemn", "Economie"};
        int startX = 250;
        int tabW = 88;
        int tabH = 26;
        for (i = 0; i < tabs.length; ++i) {
            int tx = startX + i * 92;
            int ty = 22;
            if (mX < tx || mX > tx + tabW || mY < ty || mY > ty + tabH) continue;
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
            activeTab = i;
            this.scrollAmount = 0.0f;
            this.updateWidgetVisibility();
            return true;
        }
        if (activeTab == 0) {
            int addBtnX;
            listX = 35;
            listY = 90;
            listW = 570;
            int listH = 215;
            int rowH = 40;
            if (mX >= listX && mX <= listX + listW && mY >= listY && mY <= listY + listH) {
                int currentY = listY - (int)this.scrollAmount;
                for (JobDatabase.PadurarZoneData z : ClientAccess.adminPadurarZones) {
                    if (currentY + rowH >= listY && currentY <= listY + listH) {
                        int btnY = currentY + 8;
                        int tpX = listX + listW - 140;
                        int delX = listX + listW - 70;
                        if (mX >= tpX && mX <= tpX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            int cx = (z.x1 + z.x2) / 2;
                            int cy = (z.y1 + z.y2) / 2;
                            int cz = (z.z1 + z.z2) / 2;
                            ModNetwork.sendToServer(new PacketPadurarAdminAction(1, "", "", (double)cx + 0.5, cy + 1, (double)cz + 0.5));
                            return true;
                        }
                        if (mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            this.pendingDeleteAction = 2;
                            this.pendingDeleteName = z.name;
                            this.showDeleteModal = true;
                            return true;
                        }
                    }
                    currentY += rowH;
                }
            }
            if (mX >= (addBtnX = 190) && mX <= addBtnX + 150 && mY >= 314 && mY <= 334) {
                String name = this.newZoneNameEdit.getValue().trim();
                if (!name.isEmpty()) {
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                    ModNetwork.sendToServer(new PacketPadurarAdminAction(3, name, "", 0.0, 0.0, 0.0));
                    this.newZoneNameEdit.setValue("");
                }
                return true;
            }
        } else if (activeTab == 1) {
            int addNpcX;
            listX = 35;
            listY = 90;
            listW = 570;
            int listH = 215;
            int rowH = 40;
            if (mX >= listX && mX <= listX + listW && mY >= listY && mY <= listY + listH) {
                int currentY = listY - (int)this.scrollAmount;
                for (JobDatabase.StationData s : ClientAccess.adminPadurarStations) {
                    if (currentY + rowH >= listY && currentY <= listY + listH) {
                        int btnY = currentY + 8;
                        int tpX = listX + listW - 140;
                        int delX = listX + listW - 70;
                        if (mX >= tpX && mX <= tpX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            ModNetwork.sendToServer(new PacketPadurarAdminAction(1, "", "", s.x, s.y, s.z));
                            return true;
                        }
                        if (mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            this.pendingDeleteAction = 4;
                            this.pendingDeleteName = s.name;
                            this.showDeleteModal = true;
                            return true;
                        }
                    }
                    currentY += rowH;
                }
            }
            if (mX >= (addNpcX = 190) && mX <= addNpcX + 120 && mY >= 314 && mY <= 334) {
                String name = this.newStationNameEdit.getValue().trim();
                if (!name.isEmpty()) {
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                    ModNetwork.sendToServer(new PacketPadurarAdminAction(5, name, "NPC", 0.0, 0.0, 0.0));
                    this.newStationNameEdit.setValue("");
                }
                return true;
            }
            int addPayX = 320;
            if (mX >= addPayX && mX <= addPayX + 120 && mY >= 314 && mY <= 334) {
                String name = this.newStationNameEdit.getValue().trim();
                if (!name.isEmpty()) {
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                    ModNetwork.sendToServer(new PacketPadurarAdminAction(5, name, "PAYOUT", 0.0, 0.0, 0.0));
                    this.newStationNameEdit.setValue("");
                }
                return true;
            }
        } else if (activeTab == 2) {
            int addHeldX;
            listX = 35;
            listY = 90;
            listW = 570;
            int listH = 215;
            int rowH = 34;
            if (mX >= listX && mX <= listX + listW && mY >= listY && mY <= listY + listH) {
                int currentY = listY - (int)this.scrollAmount;
                for (String woodId : ClientAccess.adminPadurarAllowedWood) {
                    if (currentY + rowH >= listY && currentY <= listY + listH) {
                        int getX = listX + listW - 140;
                        int delX = listX + listW - 70;
                        int btnY = currentY + 5;
                        if (mX >= getX && mX <= getX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            ModNetwork.sendToServer(new PacketPadurarAdminAction(9, woodId, "", 0.0, 0.0, 0.0));
                            return true;
                        }
                        if (mX >= delX && mX <= delX + 60 && mY >= btnY && mY <= btnY + 20) {
                            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                            this.pendingDeleteAction = 6;
                            this.pendingDeleteName = woodId;
                            this.showDeleteModal = true;
                            return true;
                        }
                    }
                    currentY += rowH;
                }
            }
            if (mX >= (addHeldX = 230) && mX <= addHeldX + 160 && mY >= 314 && mY <= 334) {
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                ModNetwork.sendToServer(new PacketPadurarAdminAction(8, "", "", 0.0, 0.0, 0.0));
                return true;
            }
            int addIdX = 400;
            if (mX >= addIdX && mX <= addIdX + 120 && mY >= 314 && mY <= 334) {
                String id = this.newWoodTypeIdEdit.getValue().trim();
                if (!id.isEmpty()) {
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                    ModNetwork.sendToServer(new PacketPadurarAdminAction(7, id, "", 0.0, 0.0, 0.0));
                    this.newWoodTypeIdEdit.setValue("");
                }
                return true;
            }
        } else if (activeTab == 3) {
            for (i = 1; i <= 10; ++i) {
                int cy = 105 + (i - 1) * 22;
                if (mX < 40 || mX > 140 || mY < cy || mY > cy + 18) continue;
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                this.loadLevelState(i);
                return true;
            }
            int saveX = 220;
            int saveY = 230;
            int saveW = 200;
            int saveH = 32;
            if (mX >= saveX && mX <= saveX + saveW && mY >= saveY && mY <= saveY + saveH) {
                try {
                    this.saveActiveLevelState();
                    double money = Double.parseDouble(this.moneyPerLogEdit.getValue().trim());
                    int xp = Integer.parseInt(this.xpPerLogEdit.getValue().trim());
                    Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                    ModNetwork.sendToServer(new PacketSavePadurarAdminSettings(money, xp, ClientAccess.adminPadurarLevelConfigs));
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (activeTab == 0 || activeTab == 1 || activeTab == 2) {
            this.scrollAmount = (float)((double)this.scrollAmount - delta * 15.0);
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
        if (keyCode == 256 && this.showDeleteModal) {
            this.showDeleteModal = false;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int centerX, int y, float scale, int color) {
        int strW = this.font.width(text);
        int realX = (int)((float)centerX - (float)strW * scale / 2.0f);
        this.drawScaledString(gui, text, realX, y, scale, color);
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        gui.fillGradient(x1, y1, x2, y2, colorTop, colorBottom);
    }
}
