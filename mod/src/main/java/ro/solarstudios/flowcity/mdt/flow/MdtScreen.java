package ro.solarstudios.flowcity.mdt.flow;

import ro.solarstudios.flowcity.mdt.MdtClient;
import ro.solarstudios.flowcity.mdt.flow.Packets.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

public class MdtScreen
extends Screen {
    private static final ResourceLocation ICON_SHIELD = new ResourceLocation("flowcitycore", "textures/mdt/shield.png");
    private static final ResourceLocation ICON_DOCUMENT = new ResourceLocation("flowcitycore", "textures/mdt/document.png");
    private static final ResourceLocation ICON_VERIFIED = new ResourceLocation("flowcitycore", "textures/mdt/verified_badge.png");
    private static final ResourceLocation ICON_ROBBER = new ResourceLocation("flowcitycore", "textures/mdt/robber.png");
    private static final ResourceLocation ICON_SEDAN = new ResourceLocation("flowcitycore", "textures/mdt/sedan.png");
    private static final ResourceLocation ICON_SIGNAL = new ResourceLocation("flowcitycore", "textures/mdt/slot_175.png");
    private int panelX;
    private int panelY;
    private final int panelW = 520;
    private final int panelH = 320;
    private int ticks = 0;
    private final Map<TextCacheKey, List<FormattedCharSequence>> textCache = new HashMap<TextCacheKey, List<FormattedCharSequence>>();
    private List<FormattedCharSequence> onlineOfficersLines = new ArrayList<FormattedCharSequence>();
    private int currentTab = 0;
    private int currentSubTab = -1;
    private ModernButton subTabRecordBtn;
    private ModernButton subTabFineBtn;
    private ModernButton subTabVehicleBtn;
    private ModernButton subTabPropertyBtn;
    private ModernButton tabProfileBtn;
    private ModernButton tabUnitsBtn;
    private ModernButton tabBoloBtn;
    private ModernButton tabCodesBtn;
    private EditBox searchBox;
    private final ModernButton[] citizenButtons = new ModernButton[10];
    private final List<MdtDatabase.Citizen> filteredCitizens = new ArrayList<MdtDatabase.Citizen>();
    private UUID selectedCitizenUuid = null;
    private int recordScroll = 0;
    private int fineScroll = 0;
    private int vehicleScroll = 0;
    private int propertyScroll = 0;
    private ModernButton wantedBtn;
    private ModernButton addRecordBtn;
    private ModernButton addFineBtn;
    private ModernButton addVehicleBtn;
    private ModernButton addPropertyBtn;
    private ModernButton recordScrollUp;
    private ModernButton recordScrollDown;
    private ModernButton fineScrollUp;
    private ModernButton fineScrollDown;
    private ModernButton vehicleScrollUp;
    private ModernButton vehicleScrollDown;
    private ModernButton propertyScrollUp;
    private ModernButton propertyScrollDown;
    private final ModernButton[] recordDeleteBtns = new ModernButton[6];
    private final ModernButton[] finePayBtns = new ModernButton[6];
    private final ModernButton[] fineDeleteBtns = new ModernButton[6];
    private final ModernButton[] propertyDeleteBtns = new ModernButton[6];
    private EditBox unitNameBox;
    private ModernButton unitTypeBtn;
    private int selectedTypeIndex = 0;
    private final String[] unitTypes = new String[]{"RUTIERA", "RAZIE", "PATRULA"};
    private ModernButton createUnitBtn;
    private ModernButton leaveUnitBtn;
    private ModernButton setAvailableBtn;
    private ModernButton setBusyBtn;
    private final List<MdtDatabase.PatrolUnit> activeUnits = new ArrayList<MdtDatabase.PatrolUnit>();
    private final ModernButton[] unitJoinBtns = new ModernButton[4];
    private final List<MdtDatabase.Citizen> wantedCitizens = new ArrayList<MdtDatabase.Citizen>();
    private final ModernButton[] boloViewBtns = new ModernButton[6];
    private EditBox plateSearchBox;
    private MdtDatabase.Citizen foundPlateOwner = null;
    private MdtDatabase.Vehicle foundPlateVehicle = null;
    private ModernButton viewOwnerBtn;
    private ModernButton bkCode1Btn;
    private ModernButton bkCode2Btn;
    private ModernButton bkCode3Btn;
    private ModernButton bkPanicBtn;
    private final ModernButton[] resolveBackupBtns = new ModernButton[3];
    private int overlayState = 0;
    private EditBox dialogInput1;
    private EditBox dialogInput2;
    private ModernButton dialogConfirmBtn;
    private ModernButton dialogCancelBtn;
    private boolean isOfficer = false;
    private ModernButton tabPoliceInfoBtn;
    private EditBox officerSearchBox;
    private final ModernButton[] officerButtons = new ModernButton[8];
    private final List<MdtDatabase.Officer> filteredOfficers = new ArrayList<MdtDatabase.Officer>();
    private UUID selectedOfficerUuid = null;
    private int officerScroll = 0;
    private ModernButton officerScrollUp;
    private ModernButton officerScrollDown;
    private ModernButton changeRankBtn;
    private ModernButton fireOfficerBtn;
    private ModernButton addOfficerBtn;
    private ModernButton tabAdminBtn;
    private ModernButton advancedBtn;
    private final ModernButton[] rankSelectButtons = new ModernButton[15];
    private int selectedAdminRank = 1;
    private EditBox adminRankNameInput;
    private EditBox adminPromoteCmdInput;
    private EditBox adminDemoteCmdInput;
    private ModernButton adminSaveBtn;

    private List<FormattedCharSequence> getSplitText(int type, Object id, int index, String text, int width) {
        TextCacheKey key = new TextCacheKey(type, id, index, width);
        return this.textCache.computeIfAbsent(key, k -> this.font.split((FormattedText)Component.literal((String)text), width));
    }

    public MdtScreen() {
        super((Component)Component.literal((String)"FlowMDT"));
    }

    protected void init() {
        int i;
        int i2;
        super.init();
        this.textCache.clear();
        List<String> officers = ClientDatabase.getOnlineOfficers();
        String joinedText = officers.isEmpty() ? "Niciun ofiter online." : String.join((CharSequence)", ", officers);
        this.onlineOfficersLines = this.font.split((FormattedText)Component.literal((String)("Politistii conectati sunt: " + joinedText)), 350);
        this.panelX = 120;
        this.panelY = 40;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            this.isOfficer = mc.player.hasPermissions(2) || ClientDatabase.getOnlineOfficers().contains(mc.player.getScoreboardName());
        }
        this.clearWidgets();
        this.tabProfileBtn = new ModernButton(6, 52, 108, 20, (Component)Component.literal((String)"CETATENI"), b -> this.switchTab(0)).setIcon(ICON_DOCUMENT);
        this.tabUnitsBtn = new ModernButton(6, 76, 108, 20, (Component)Component.literal((String)"DISPECERAT"), b -> this.switchTab(1)).setIcon(ICON_VERIFIED);
        this.tabBoloBtn = new ModernButton(6, 100, 108, 20, (Component)Component.literal((String)"URMARITI"), b -> this.switchTab(2)).setIcon(ICON_ROBBER);
        this.tabCodesBtn = new ModernButton(6, 124, 108, 20, (Component)Component.literal((String)"BK & CODURI"), b -> this.switchTab(4)).setIcon(ICON_SIGNAL);
        this.tabPoliceInfoBtn = new ModernButton(6, 148, 108, 20, (Component)Component.literal((String)"INFO POLITIE"), b -> this.switchTab(5)).setIcon(ICON_SHIELD);
        this.tabAdminBtn = new ModernButton(6, 172, 108, 20, (Component)Component.literal((String)"ADMINISTRATOR"), b -> this.switchTab(6)).setIcon(ICON_DOCUMENT);
        this.addRenderableWidget(this.tabProfileBtn);
        this.addRenderableWidget(this.tabUnitsBtn);
        this.addRenderableWidget(this.tabBoloBtn);
        this.addRenderableWidget(this.tabCodesBtn);
        this.addRenderableWidget(this.tabPoliceInfoBtn);
        this.addRenderableWidget(this.tabAdminBtn);
        // MDT-ul FlowCity complet: bodycam, activitate pe saptamani, grade cu salariu/ore, cautare dupa numar
        this.advancedBtn = new ModernButton(6, 196, 108, 20, (Component)Component.literal((String)"MDT EXTINS"), b -> {
            MdtClient.advancedOpening = true;
            MdtClient.openAdvanced();
        }).setIcon(ICON_DOCUMENT);
        this.addRenderableWidget(this.advancedBtn);
        this.searchBox = new EditBox(this.font, this.panelX + 14, this.panelY + 28, 108, 14, (Component)Component.literal((String)"Cauta..."));
        this.searchBox.setMaxLength(32);
        this.searchBox.setResponder(s -> {
            this.updateCitizenList();
            MdtClient.act("find", "q", s.trim());
        });
        this.searchBox.setBordered(false);
        this.addRenderableWidget(this.searchBox);
        int listStartY = this.panelY + 54;
        for (i2 = 0; i2 < 10; ++i2) {
            final int index = i2;
            this.citizenButtons[i2] = new ModernButton(this.panelX + 8, listStartY + i2 * 22, 120, 18, (Component)Component.literal((String)""), b -> {
                if (index < this.filteredCitizens.size()) {
                    this.selectCitizen(this.filteredCitizens.get((int)index).uuid);
                }
            }, 0xAFFFFFF, 524768617, 0xDFFFFFF);
            this.addRenderableWidget(this.citizenButtons[i2]);
        }
        this.wantedBtn = new ModernButton(this.panelX + 415, this.panelY + 8, 95, 18, (Component)Component.literal((String)"MANDAT"), b -> {
            MdtDatabase.Citizen citizen = this.getSelectedCitizen();
            if (citizen != null) {
                if (citizen.wanted) {
                    int issuerRank;
                    MdtDatabase.Officer currentOfficer = ClientDatabase.getOfficers().get(Minecraft.getInstance().player.getUUID());
                    int currentRank = currentOfficer != null ? currentOfficer.rankNum : 1;
                    MdtDatabase.Officer issuerOfficer = ClientDatabase.getOfficers().get(citizen.warrantIssuerUuid);
                    int n = issuerRank = issuerOfficer != null ? issuerOfficer.rankNum : 1;
                    if (currentRank < issuerRank && !Minecraft.getInstance().player.hasPermissions(3)) {
                        Minecraft.getInstance().player.sendSystemMessage((Component)Component.literal((String)("\u00a7c[FlowMDT] Nu poti anula un mandat emis de un ofiter cu grad mai mare (" + citizen.warrantIssuerName + ")!")));
                        return;
                    }
                    ModMessages.sendToServer(new ServerboundToggleWantedPacket(citizen.uuid, false, ""));
                } else {
                    this.openOverlay(2);
                }
            }
        }, 586105924, -1096636, -1096636);
        this.addRenderableWidget(this.wantedBtn);
        this.subTabRecordBtn = new ModernButton(this.panelX + 145, this.panelY + 46, 86, 18, (Component)Component.literal((String)"CAZIER"), b -> {
            this.currentSubTab = 0;
            this.updateWidgetVisibility();
        }, 0x1AFFFFFF, 0x33FFFFFF, 0x1AFFFFFF);
        this.subTabFineBtn = new ModernButton(this.panelX + 235, this.panelY + 46, 86, 18, (Component)Component.literal((String)"AMENZI"), b -> {
            this.currentSubTab = 1;
            this.updateWidgetVisibility();
        }, 0x1AFFFFFF, 0x33FFFFFF, 0x1AFFFFFF);
        this.subTabVehicleBtn = new ModernButton(this.panelX + 325, this.panelY + 46, 86, 18, (Component)Component.literal((String)"VEHICULE"), b -> {
            this.currentSubTab = 2;
            this.updateWidgetVisibility();
        }, 0x1AFFFFFF, 0x33FFFFFF, 0x1AFFFFFF);
        this.subTabPropertyBtn = new ModernButton(this.panelX + 415, this.panelY + 46, 86, 18, (Component)Component.literal((String)"LOCUINTE"), b -> {
            this.currentSubTab = 3;
            this.updateWidgetVisibility();
        }, 0x1AFFFFFF, 0x33FFFFFF, 0x1AFFFFFF);
        this.addRenderableWidget(this.subTabRecordBtn);
        this.addRenderableWidget(this.subTabFineBtn);
        this.addRenderableWidget(this.subTabVehicleBtn);
        this.addRenderableWidget(this.subTabPropertyBtn);
        this.addRecordBtn = new ModernButton(this.panelX + 454, this.panelY + 74, 50, 14, (Component)Component.literal((String)"+ CAZIER"), b -> this.openOverlay(1), 574325494, -12877066, -12877066);
        this.addRecordBtn.setFontScale(0.72f);
        this.addFineBtn = new ModernButton(this.panelX + 454, this.panelY + 74, 50, 14, (Component)Component.literal((String)"+ AMENDA"), b -> this.openOverlay(3), 574325494, -12877066, -12877066);
        this.addFineBtn.setFontScale(0.72f);
        this.addPropertyBtn = new ModernButton(this.panelX + 454, this.panelY + 74, 50, 14, (Component)Component.literal((String)"+ CASA"), b -> this.openOverlay(5), 574325494, -12877066, -12877066);
        this.addPropertyBtn.setFontScale(0.72f);
        this.addRenderableWidget(this.addRecordBtn);
        this.addRenderableWidget(this.addFineBtn);
        this.addRenderableWidget(this.addPropertyBtn);
        this.recordScrollUp = new ModernButton(this.panelX + 490, this.panelY + 92, 18, 14, (Component)Component.literal((String)"\u25b2"), b -> this.scrollRecords(-1));
        this.recordScrollDown = new ModernButton(this.panelX + 490, this.panelY + 290, 18, 14, (Component)Component.literal((String)"\u25bc"), b -> this.scrollRecords(1));
        this.addRenderableWidget(this.recordScrollUp);
        this.addRenderableWidget(this.recordScrollDown);
        this.fineScrollUp = new ModernButton(this.panelX + 490, this.panelY + 92, 18, 14, (Component)Component.literal((String)"\u25b2"), b -> this.scrollFines(-1));
        this.fineScrollDown = new ModernButton(this.panelX + 490, this.panelY + 290, 18, 14, (Component)Component.literal((String)"\u25bc"), b -> this.scrollFines(1));
        this.addRenderableWidget(this.fineScrollUp);
        this.addRenderableWidget(this.fineScrollDown);
        this.vehicleScrollUp = new ModernButton(this.panelX + 490, this.panelY + 92, 18, 14, (Component)Component.literal((String)"\u25b2"), b -> this.scrollVehicles(-1));
        this.vehicleScrollDown = new ModernButton(this.panelX + 490, this.panelY + 290, 18, 14, (Component)Component.literal((String)"\u25bc"), b -> this.scrollVehicles(1));
        this.addRenderableWidget(this.vehicleScrollUp);
        this.addRenderableWidget(this.vehicleScrollDown);
        this.propertyScrollUp = new ModernButton(this.panelX + 490, this.panelY + 92, 18, 14, (Component)Component.literal((String)"\u25b2"), b -> this.scrollProperties(-1));
        this.propertyScrollDown = new ModernButton(this.panelX + 490, this.panelY + 290, 18, 14, (Component)Component.literal((String)"\u25bc"), b -> this.scrollProperties(1));
        this.addRenderableWidget(this.propertyScrollUp);
        this.addRenderableWidget(this.propertyScrollDown);
        for (i2 = 0; i2 < 6; ++i2) {
            final int idx = i2;
            this.recordDeleteBtns[i2] = new ModernButton(this.panelX + 468, this.panelY + 92 + i2 * 16, 16, 13, (Component)Component.literal((String)"X"), b -> this.deleteRecordIndex(idx), 586105924, -1096636, -1096636);
            this.addRenderableWidget(this.recordDeleteBtns[i2]);
        }
        for (i2 = 0; i2 < 6; ++i2) {
            final int idx = i2;
            this.fineDeleteBtns[i2] = new ModernButton(this.panelX + 448, this.panelY + 92 + i2 * 16, 16, 13, (Component)Component.literal((String)"X"), b -> this.deleteFineIndex(idx), 586105924, -1096636, -1096636);
            this.finePayBtns[i2] = new ModernButton(this.panelX + 468, this.panelY + 92 + i2 * 16, 16, 13, (Component)Component.literal((String)"P"), b -> this.payFineIndex(idx), 571521409, -15681151, -15681151);
            this.addRenderableWidget(this.fineDeleteBtns[i2]);
            this.addRenderableWidget(this.finePayBtns[i2]);
        }
        for (i2 = 0; i2 < 6; ++i2) {
            final int idx = i2;
            this.propertyDeleteBtns[i2] = new ModernButton(this.panelX + 468, this.panelY + 92 + i2 * 16, 16, 13, (Component)Component.literal((String)"X"), b -> this.deletePropertyIndex(idx), 586105924, -1096636, -1096636);
            this.addRenderableWidget(this.propertyDeleteBtns[i2]);
        }
        this.unitNameBox = new EditBox(this.font, this.panelX + 14, this.panelY + 30, 108, 14, (Component)Component.literal((String)"Nume Unitate"));
        this.unitNameBox.setMaxLength(16);
        this.unitNameBox.setBordered(false);
        this.addRenderableWidget(this.unitNameBox);
        this.unitTypeBtn = new ModernButton(this.panelX + 8, this.panelY + 50, 120, 18, (Component)Component.literal((String)"TIP: RUTIERA"), b -> {
            this.selectedTypeIndex = (this.selectedTypeIndex + 1) % 3;
            b.setMessage((Component)Component.literal((String)("TIP: " + this.unitTypes[this.selectedTypeIndex])));
        });
        this.addRenderableWidget(this.unitTypeBtn);
        this.createUnitBtn = new ModernButton(this.panelX + 8, this.panelY + 72, 120, 18, (Component)Component.literal((String)"CREEAZA"), b -> this.createPatrolUnit(), 571521409, -15681151, -15681151);
        this.setAvailableBtn = new ModernButton(this.panelX + 8, this.panelY + 214, 120, 18, (Component)Component.literal((String)"DISPONIBIL"), b -> this.setUnitStatus("Available"), 571521409, -15681151, -15681151);
        this.setBusyBtn = new ModernButton(this.panelX + 8, this.panelY + 236, 120, 18, (Component)Component.literal((String)"OCUPAT"), b -> this.setUnitStatus("Busy"), 586105924, -1096636, -1096636);
        this.leaveUnitBtn = new ModernButton(this.panelX + 8, this.panelY + 260, 120, 18, (Component)Component.literal((String)"PARASESTE"), b -> this.leavePatrolUnit(), 586105924, -1096636, -1096636);
        this.addRenderableWidget(this.createUnitBtn);
        this.addRenderableWidget(this.leaveUnitBtn);
        this.addRenderableWidget(this.setAvailableBtn);
        this.addRenderableWidget(this.setBusyBtn);
        for (i2 = 0; i2 < 4; ++i2) {
            final int idx = i2;
            this.unitJoinBtns[i2] = new ModernButton(this.panelX + 425, this.panelY + 44 + i2 * 44, 78, 16, (Component)Component.literal((String)"ALATURA-TE"), b -> this.joinPatrolUnit(idx), 574325494, -12877066, -12877066);
            this.addRenderableWidget(this.unitJoinBtns[i2]);
        }
        for (i2 = 0; i2 < 6; ++i2) {
            final int idx = i2;
            this.boloViewBtns[i2] = new ModernButton(this.panelX + 418, this.panelY + 38 + i2 * 42, 74, 16, (Component)Component.literal((String)"VEZI PROFIL"), b -> this.viewBoloCitizen(idx), 574325494, -12877066, -12877066);
            this.boloViewBtns[i2].setFontScale(0.55f);
            this.addRenderableWidget(this.boloViewBtns[i2]);
        }
        this.plateSearchBox = new EditBox(this.font, this.panelX + 180, this.panelY + 48, 160, 18, (Component)Component.literal((String)"Cauta numar..."));
        this.plateSearchBox.setMaxLength(16);
        this.plateSearchBox.setResponder(s -> this.searchPlateNumber());
        this.plateSearchBox.setBordered(false);
        this.addRenderableWidget(this.plateSearchBox);
        this.viewOwnerBtn = new ModernButton(this.panelX + 200, this.panelY + 280, 120, 20, (Component)Component.literal((String)"VEZI PROPRIETAR"), b -> this.viewPlateOwner(), 574325494, -12877066, -12877066);
        this.addRenderableWidget(this.viewOwnerBtn);
        this.bkCode1Btn = new ModernButton(this.panelX + 270, this.panelY + 30, 230, 18, (Component)Component.literal((String)"SOLICITA BK 1 (URGENT)"), b -> ModMessages.sendToServer(new ServerboundRequestBackupPacket(1)), 574325494, -12877066, -12877066);
        this.bkCode1Btn.setFontScale(0.75f);
        this.bkCode2Btn = new ModernButton(this.panelX + 270, this.panelY + 52, 230, 18, (Component)Component.literal((String)"SOLICITA BK 2 (TRANSPORT)"), b -> ModMessages.sendToServer(new ServerboundRequestBackupPacket(2)), 584677126, -2525434, -2525434);
        this.bkCode2Btn.setFontScale(0.75f);
        this.bkCode3Btn = new ModernButton(this.panelX + 270, this.panelY + 74, 230, 18, (Component)Component.literal((String)"SOLICITA BK 3 (URMARIRE)"), b -> ModMessages.sendToServer(new ServerboundRequestBackupPacket(3)), 586105924, -1096636, -1096636);
        this.bkCode3Btn.setFontScale(0.75f);
        this.bkPanicBtn = new ModernButton(this.panelX + 270, this.panelY + 96, 230, 18, (Component)Component.literal((String)"ALERTA PANICA (COD 99)"), b -> this.triggerPanicAlarm(), 580459291, -1096636, -1096636);
        this.bkPanicBtn.setFontScale(0.75f);
        this.addRenderableWidget(this.bkCode1Btn);
        this.addRenderableWidget(this.bkCode2Btn);
        this.addRenderableWidget(this.bkCode3Btn);
        this.addRenderableWidget(this.bkPanicBtn);
        for (i2 = 0; i2 < 3; ++i2) {
            final int index = i2;
            this.resolveBackupBtns[i2] = new ModernButton(this.panelX + 440, this.panelY + 160 + i2 * 28, 60, 14, (Component)Component.literal((String)"REZOLVA"), b -> {
                List<MdtDatabase.BackupRequest> activeBackups = ClientDatabase.getBackupRequests();
                if (index < activeBackups.size()) {
                    MdtDatabase.BackupRequest req = activeBackups.get(index);
                    ModMessages.sendToServer(new ServerboundResolveBackupPacket(req.id));
                }
            }, 586105924, -1096636, -1096636);
            this.resolveBackupBtns[i2].setFontScale(0.68f);
            this.addRenderableWidget(this.resolveBackupBtns[i2]);
        }
        int dlgW = 220;
        int dlgH = 105;
        int dlgX = (640 - dlgW) / 2;
        int dlgY = (360 - dlgH) / 2;
        this.dialogInput1 = new EditBox(this.font, dlgX + 16, dlgY + 38, 188, 14, (Component)Component.literal((String)"Input 1"));
        this.dialogInput1.setMaxLength(64);
        this.dialogInput1.setBordered(false);
        this.addRenderableWidget(this.dialogInput1);
        this.dialogInput2 = new EditBox(this.font, dlgX + 16, dlgY + 66, 188, 14, (Component)Component.literal((String)"Input 2"));
        this.dialogInput2.setMaxLength(64);
        this.dialogInput2.setBordered(false);
        this.addRenderableWidget(this.dialogInput2);
        this.dialogConfirmBtn = new ModernButton(dlgX + 26, dlgY + 72, 75, 16, (Component)Component.literal((String)"Confirma"), b -> this.confirmOverlay(), 571521409, -15681151, -15681151);
        this.dialogConfirmBtn.setFontScale(0.58f);
        this.dialogCancelBtn = new ModernButton(dlgX + 119, dlgY + 72, 75, 16, (Component)Component.literal((String)"Anuleaza"), b -> this.closeOverlay(), 586105924, -1096636, -1096636);
        this.dialogCancelBtn.setFontScale(0.58f);
        this.addRenderableWidget(this.dialogConfirmBtn);
        this.addRenderableWidget(this.dialogCancelBtn);
        this.officerSearchBox = new EditBox(this.font, this.panelX + 14, this.panelY + 28, 108, 14, (Component)Component.literal((String)"Cauta..."));
        this.officerSearchBox.setMaxLength(32);
        this.officerSearchBox.setResponder(s -> this.updateOfficerList());
        this.officerSearchBox.setBordered(false);
        this.addRenderableWidget(this.officerSearchBox);
        int officerStartY = this.panelY + 54;
        for (i = 0; i < 8; ++i) {
            int index2 = i;
            this.officerButtons[i] = new ModernButton(this.panelX + 8, officerStartY + i * 22, 120, 18, (Component)Component.literal((String)""), b -> {
                int listIdx = this.officerScroll + index2;
                if (listIdx < this.filteredOfficers.size()) {
                    this.selectOfficer(this.filteredOfficers.get((int)listIdx).uuid);
                }
            }, 0xAFFFFFF, 524768617, 0xDFFFFFF);
            this.addRenderableWidget(this.officerButtons[i]);
        }
        this.officerScrollUp = new ModernButton(this.panelX + 106, this.panelY + 236, 18, 14, (Component)Component.literal((String)"\u25b2"), b -> this.scrollOfficers(-1));
        this.officerScrollDown = new ModernButton(this.panelX + 106, this.panelY + 252, 18, 14, (Component)Component.literal((String)"\u25bc"), b -> this.scrollOfficers(1));
        this.addRenderableWidget(this.officerScrollUp);
        this.addRenderableWidget(this.officerScrollDown);
        this.changeRankBtn = new ModernButton(this.panelX + 415, this.panelY + 8, 95, 18, (Component)Component.literal((String)"SCHIMBA GRAD"), b -> {
            if (this.selectedOfficerUuid != null) {
                this.openOverlay(7);
            }
        }, 574325494, -12877066, -12877066);
        this.addRenderableWidget(this.changeRankBtn);
        this.fireOfficerBtn = new ModernButton(this.panelX + 415, this.panelY + 30, 95, 18, (Component)Component.literal((String)"DA AFARA"), b -> {
            if (this.selectedOfficerUuid != null) {
                ModMessages.sendToServer(new ServerboundFireOfficerPacket(this.selectedOfficerUuid));
                this.selectedOfficerUuid = null;
            }
        }, 586105924, -1096636, -1096636);
        this.addRenderableWidget(this.fireOfficerBtn);
        this.addOfficerBtn = new ModernButton(this.panelX + 8, this.panelY + 290, 120, 18, (Component)Component.literal((String)"+ ADAUGA OFITER"), b -> this.openOverlay(8), 571521409, -15681151, -15681151);
        this.addOfficerBtn.setFontScale(0.72f);
        this.addRenderableWidget(this.addOfficerBtn);
        i = 0;
        while (true) {
            if (i >= 15) {
                this.adminRankNameInput = new EditBox(this.font, this.panelX + 172, this.panelY + 57, 300, 16, (Component)Component.literal((String)"Nume grad"));
                this.adminRankNameInput.setMaxLength(32);
                this.adminRankNameInput.setBordered(false);
                this.addRenderableWidget(this.adminRankNameInput);
                this.adminPromoteCmdInput = new EditBox(this.font, this.panelX + 172, this.panelY + 117, 300, 16, (Component)Component.literal((String)"Comanda promovare"));
                this.adminPromoteCmdInput.setMaxLength(128);
                this.adminPromoteCmdInput.setBordered(false);
                this.addRenderableWidget(this.adminPromoteCmdInput);
                this.adminDemoteCmdInput = new EditBox(this.font, this.panelX + 172, this.panelY + 177, 300, 16, (Component)Component.literal((String)"Comanda demitere"));
                this.adminDemoteCmdInput.setMaxLength(128);
                this.adminDemoteCmdInput.setBordered(false);
                this.addRenderableWidget(this.adminDemoteCmdInput);
                this.adminSaveBtn = new ModernButton(this.panelX + 172, this.panelY + 258, 120, 18, (Component)Component.literal((String)"SALVEAZA GRAD"), b -> {
                    String nameVal = this.adminRankNameInput.getValue().trim();
                    String pCmd = this.adminPromoteCmdInput.getValue().trim();
                    String dCmd = this.adminDemoteCmdInput.getValue().trim();
                    ModMessages.sendToServer(new ServerboundSaveRankConfigsPacket(this.selectedAdminRank, pCmd, dCmd, nameVal));
                }, 571521409, -15681151, -15681151);
                this.addRenderableWidget(this.adminSaveBtn);
                this.switchTab(this.currentTab);
                this.updateCitizenList();
                this.updateOfficerList();
                this.selectCitizen(this.selectedCitizenUuid);
                this.selectAdminRank(1);
                return;
            }
            int rankIndex = i + 1;
            this.rankSelectButtons[i] = new ModernButton(this.panelX + 8, this.panelY + 8 + i * 20, 120, 16, (Component)Component.literal((String)("Grad " + rankIndex)), b -> this.selectAdminRank(rankIndex), 0xAFFFFFF, 524768617, 0xDFFFFFF);
            this.rankSelectButtons[i].setFontScale(0.7f);
            this.addRenderableWidget(this.rankSelectButtons[i]);
            ++i;
        }
    }

    private void switchTab(int tab) {
        this.currentTab = tab;
        this.overlayState = 0;
        this.updateWidgetVisibility();
    }

    private void triggerPanicAlarm() {
        ModMessages.sendToServer(new ServerboundTriggerPanicPacket());
    }

    private void updateOfficerList() {
        String query = this.officerSearchBox.getValue().toLowerCase().trim();
        Map<UUID, MdtDatabase.Officer> data = ClientDatabase.getOfficers();
        this.filteredOfficers.clear();
        Iterator<MdtDatabase.Officer> iterator = data.values().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                this.filteredOfficers.sort((o1, o2) -> {
                    boolean online2;
                    boolean online1 = ClientDatabase.getOnlineOfficers().contains(o1.username);
                    if (online1 == (online2 = ClientDatabase.getOnlineOfficers().contains(o2.username))) {
                        return o1.username.compareToIgnoreCase(o2.username);
                    }
                    return online1 ? -1 : 1;
                });
                this.updateOfficerButtons();
                return;
            }
            MdtDatabase.Officer o = iterator.next();
            if (!o.username.toLowerCase().contains(query)) continue;
            this.filteredOfficers.add(o);
        }
    }

    private void updateOfficerButtons() {
        boolean isTab5 = this.currentTab == 5 && this.overlayState == 0;
        int i = 0;
        while (i < 8) {
            ModernButton btn = this.officerButtons[i];
            if (btn != null) {
                boolean show;
                int listIdx = this.officerScroll + i;
                btn.visible = show = isTab5 && listIdx < this.filteredOfficers.size();
                if (show) {
                    MdtDatabase.Officer o = this.filteredOfficers.get(listIdx);
                    boolean online = ClientDatabase.getOnlineOfficers().contains(o.username);
                    btn.setMessage((Component)Component.literal((String)((online ? "\u00a7a\u25cf \u00a7f" : "\u00a77\u25cf \u00a77") + o.username)));
                    boolean isSelected = o.uuid.equals(this.selectedOfficerUuid);
                    btn.setSelected(isSelected);
                    if (isSelected) {
                        btn.setColors(1060864758, 1060864758, -12877066);
                    } else {
                        btn.setColors(0xAFFFFFF, 524768617, 0xDFFFFFF);
                    }
                } else {
                    btn.setMessage((Component)Component.literal((String)""));
                }
            }
            ++i;
        }
        return;
    }

    private void selectOfficer(UUID uuid) {
        this.selectedOfficerUuid = uuid;
        this.updateWidgetVisibility();
    }

    private void scrollOfficers(int amt) {
        this.officerScroll = Math.max(0, Math.min(Math.max(0, this.filteredOfficers.size() - 8), this.officerScroll + amt));
        this.updateOfficerButtons();
    }

    private void selectAdminRank(int rank) {
        this.selectedAdminRank = rank;
        MdtDatabase.RankConfig cfg = ClientDatabase.getRankConfigs().get(rank);
        if (cfg != null) {
            this.adminRankNameInput.setValue(cfg.rankName != null ? cfg.rankName : "");
            this.adminPromoteCmdInput.setValue(cfg.promoteCmd != null ? cfg.promoteCmd : "");
            this.adminDemoteCmdInput.setValue(cfg.demoteCmd != null ? cfg.demoteCmd : "");
        } else {
            this.adminRankNameInput.setValue("");
            this.adminPromoteCmdInput.setValue("");
            this.adminDemoteCmdInput.setValue("");
        }
        this.updateWidgetVisibility();
    }

    private void createPatrolUnit() {
        String name = this.unitNameBox.getValue().trim();
        String type = this.unitTypes[this.selectedTypeIndex];
        if (!name.isEmpty()) {
            ModMessages.sendToServer(new ServerboundCreateUnitPacket(name, type));
            this.unitNameBox.setValue("");
            this.selectedTypeIndex = 0;
            if (this.unitTypeBtn != null) {
                this.unitTypeBtn.setMessage((Component)Component.literal((String)"TIP: RUTIERA"));
            }
        }
    }

    private void leavePatrolUnit() {
        ModMessages.sendToServer(new ServerboundLeaveUnitPacket());
    }

    private void setUnitStatus(String status) {
        ModMessages.sendToServer(new ServerboundSetUnitStatusPacket(status));
    }

    private void joinPatrolUnit(int index) {
        if (index < this.activeUnits.size()) {
            ModMessages.sendToServer(new ServerboundJoinUnitPacket(this.activeUnits.get((int)index).id));
        }
    }

    private void viewBoloCitizen(int index) {
        if (index < this.wantedCitizens.size()) {
            UUID target = this.wantedCitizens.get((int)index).uuid;
            this.switchTab(0);
            this.selectCitizen(target);
        }
    }

    private void searchPlateNumber() {
        String query = this.plateSearchBox.getValue().toUpperCase().trim();
        this.foundPlateOwner = null;
        this.foundPlateVehicle = null;
        if (query.isEmpty()) {
            return;
        }
        for (MdtDatabase.Citizen c : ClientDatabase.getCitizens().values()) {
            for (MdtDatabase.Vehicle v : c.vehicles) {
                if (!v.plate.contains(query) && !query.contains(v.plate)) continue;
                this.foundPlateOwner = c;
                this.foundPlateVehicle = v;
                break;
            }
            if (this.foundPlateOwner == null) continue;
            break;
        }
    }

    private void viewPlateOwner() {
        if (this.foundPlateOwner != null) {
            UUID target = this.foundPlateOwner.uuid;
            this.switchTab(0);
            this.selectCitizen(target);
        }
    }

    private boolean isCitizenOnline(MdtDatabase.Citizen citizen) {
        PlayerInfo info;
        if (Minecraft.getInstance().getConnection() == null) {
            return false;
        }
        Iterator iterator = Minecraft.getInstance().getConnection().getOnlinePlayers().iterator();
        do {
            if (iterator.hasNext()) continue;
            return false;
        } while (!(info = (PlayerInfo)iterator.next()).getProfile().getId().equals(citizen.uuid) && !info.getProfile().getName().equalsIgnoreCase(citizen.username));
        return true;
    }

    private void updateCitizenList() {
        String query = this.searchBox.getValue().toLowerCase().trim();
        Map<UUID, MdtDatabase.Citizen> data = ClientDatabase.getCitizens();
        this.filteredCitizens.clear();
        for (MdtDatabase.Citizen c : data.values()) {
            if (!c.username.toLowerCase().contains(query)) continue;
            this.filteredCitizens.add(c);
        }
        this.filteredCitizens.sort((c1, c2) -> {
            boolean o2;
            boolean o1 = this.isCitizenOnline((MdtDatabase.Citizen)c1);
            if (o1 == (o2 = this.isCitizenOnline((MdtDatabase.Citizen)c2))) {
                return c1.username.compareToIgnoreCase(c2.username);
            }
            return o1 ? -1 : 1;
        });
        int i = 0;
        while (i < 10) {
            if (i < this.filteredCitizens.size()) {
                MdtDatabase.Citizen citizen = this.filteredCitizens.get(i);
                boolean online = this.isCitizenOnline(citizen);
                this.citizenButtons[i].setMessage((Component)Component.literal((String)((online ? "\u00a7a\u25cf \u00a7f" : "\u00a77\u25cf \u00a77") + citizen.username)));
            } else {
                this.citizenButtons[i].setMessage((Component)Component.literal((String)""));
            }
            ++i;
        }
        return;
    }

    public void refreshData() {
        this.textCache.clear();
        this.updateCitizenList();
        this.updateOfficerList();
        this.updateWidgetVisibility();
        List<String> officers = ClientDatabase.getOnlineOfficers();
        String joinedText = officers.isEmpty() ? "Niciun ofiter online." : String.join((CharSequence)", ", officers);
        this.onlineOfficersLines = this.font.split((FormattedText)Component.literal((String)("Politistii conectati sunt: " + joinedText)), 350);
    }

    private void selectCitizen(UUID uuid) {
        this.selectedCitizenUuid = uuid;
        if (uuid != null) MdtClient.act("select", "u", uuid.toString());
        this.textCache.clear();
        this.recordScroll = 0;
        this.fineScroll = 0;
        this.vehicleScroll = 0;
        this.propertyScroll = 0;
        this.updateWidgetVisibility();
    }

    private MdtDatabase.Citizen getSelectedCitizen() {
        if (this.selectedCitizenUuid == null) {
            return null;
        }
        return ClientDatabase.getCitizens().get(this.selectedCitizenUuid);
    }

    private void scrollRecords(int amt) {
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null) {
            this.recordScroll = Math.max(0, Math.min(Math.max(0, c.records.size() - 1), this.recordScroll + amt));
        }
    }

    private void scrollFines(int amt) {
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null) {
            this.fineScroll = Math.max(0, Math.min(Math.max(0, c.fines.size() - 1), this.fineScroll + amt));
        }
    }

    private void scrollVehicles(int amt) {
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null) {
            this.vehicleScroll = Math.max(0, Math.min(Math.max(0, c.vehicles.size() - 6), this.vehicleScroll + amt));
        }
    }

    private void scrollProperties(int amt) {
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null) {
            this.propertyScroll = Math.max(0, Math.min(Math.max(0, c.properties.size() - 6), this.propertyScroll + amt));
        }
    }

    private void deleteRecordIndex(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.recordScroll + relativeIndex) >= 0 && idx < c.records.size()) {
            ModMessages.sendToServer(new ServerboundDeleteRecordPacket(c.uuid, idx));
        }
    }

    private void payFineIndex(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.fineScroll + relativeIndex) >= 0 && idx < c.fines.size()) {
            ModMessages.sendToServer(new ServerboundPayFinePacket(c.uuid, idx));
        }
    }

    private void deleteFineIndex(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.fineScroll + relativeIndex) >= 0 && idx < c.fines.size()) {
            ModMessages.sendToServer(new ServerboundDeleteFinePacket(c.uuid, idx));
        }
    }

    private void toggleVehicleStatus(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.vehicleScroll + relativeIndex) >= 0 && idx < c.vehicles.size()) {
            MdtDatabase.Vehicle v = c.vehicles.get(idx);
            String nextStatus = "Clean";
            if (v.status.equalsIgnoreCase("Clean")) {
                nextStatus = "Stolen";
            } else if (v.status.equalsIgnoreCase("Stolen")) {
                nextStatus = "Confiscated";
            }
            ModMessages.sendToServer(new ServerboundSetVehicleStatusPacket(c.uuid, v.plate, nextStatus));
        }
    }

    private void deleteVehicleIndex(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.vehicleScroll + relativeIndex) >= 0 && idx < c.vehicles.size()) {
            ModMessages.sendToServer(new ServerboundDeleteVehiclePacket(c.uuid, idx));
        }
    }

    private void deletePropertyIndex(int relativeIndex) {
        int idx;
        MdtDatabase.Citizen c = this.getSelectedCitizen();
        if (c != null && (idx = this.propertyScroll + relativeIndex) >= 0 && idx < c.properties.size()) {
            ModMessages.sendToServer(new ServerboundDeletePropertyPacket(c.uuid, idx));
        }
    }

    private void openOverlay(int state) {
        this.overlayState = state;
        this.dialogInput1.setValue("");
        this.dialogInput2.setValue("");
        int dlgW = 220;
        int dlgH = state == 3 || state == 4 || state == 8 ? 135 : 105;
        int dlgX = (640 - dlgW) / 2;
        int dlgY = (360 - dlgH) / 2;
        if (state == 3 || state == 4 || state == 8) {
            this.dialogInput1.setX(dlgX + 16);
            this.dialogInput1.setY(dlgY + 34);
            this.dialogInput2.setX(dlgX + 16);
            this.dialogInput2.setY(dlgY + 69);
            this.dialogConfirmBtn.setX(dlgX + 26);
            this.dialogConfirmBtn.setY(dlgY + 104);
            this.dialogCancelBtn.setX(dlgX + 119);
            this.dialogCancelBtn.setY(dlgY + 104);
        } else {
            this.dialogInput1.setX(dlgX + 16);
            this.dialogInput1.setY(dlgY + 41);
            this.dialogConfirmBtn.setX(dlgX + 26);
            this.dialogConfirmBtn.setY(dlgY + 74);
            this.dialogCancelBtn.setX(dlgX + 119);
            this.dialogCancelBtn.setY(dlgY + 74);
        }
        this.setFocused((GuiEventListener)this.dialogInput1);
        this.dialogInput1.setFocused(true);
        this.updateWidgetVisibility();
    }

    private void closeOverlay() {
        this.overlayState = 0;
        this.updateWidgetVisibility();
    }

    private void confirmOverlay() {
        MdtDatabase.Citizen citizen = this.getSelectedCitizen();
        if (citizen == null && this.overlayState != 6 && this.overlayState != 7 && this.overlayState != 8) {
            this.closeOverlay();
            return;
        }
        if (this.overlayState == 1) {
            String record = this.dialogInput1.getValue().trim();
            if (!record.isEmpty()) {
                ModMessages.sendToServer(new ServerboundAddRecordPacket(citizen.uuid, record));
            }
        } else if (this.overlayState == 2) {
            String reason = this.dialogInput1.getValue().trim();
            if (!reason.isEmpty()) {
                ModMessages.sendToServer(new ServerboundToggleWantedPacket(citizen.uuid, true, reason));
            }
        } else if (this.overlayState == 3) {
            String amountStr = this.dialogInput1.getValue().trim();
            String reason = this.dialogInput2.getValue().trim();
            int amount = 0;
            try {
                amount = Integer.parseInt(amountStr);
            }
            catch (Exception exception) {
                // empty catch block
            }
            if (amount > 0 && !reason.isEmpty()) {
                String date = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
                ModMessages.sendToServer(new ServerboundAddFinePacket(citizen.uuid, amount, reason, date));
            }
        } else if (this.overlayState == 5) {
            String address = this.dialogInput1.getValue().trim();
            if (!address.isEmpty()) {
                ModMessages.sendToServer(new ServerboundAddPropertyPacket(citizen.uuid, address));
            }
        } else if (this.overlayState == 7) {
            String rankStr = this.dialogInput1.getValue().trim();
            int rNum = 1;
            try {
                rNum = Integer.parseInt(rankStr);
            }
            catch (Exception amount) {
                // empty catch block
            }
            if (rNum >= 1 && rNum <= 15 && this.selectedOfficerUuid != null) {
                ModMessages.sendToServer(new ServerboundSetOfficerRankPacket(this.selectedOfficerUuid, rNum));
            }
        } else if (this.overlayState == 8) {
            String username = this.dialogInput1.getValue().trim();
            String rankStr = this.dialogInput2.getValue().trim();
            int rNum = 1;
            try {
                rNum = Integer.parseInt(rankStr);
            }
            catch (Exception date) {
                // empty catch block
            }
            if (!username.isEmpty() && rNum >= 1 && rNum <= 15) {
                UUID targetUuid = null;
                for (MdtDatabase.Citizen c : ClientDatabase.getCitizens().values()) {
                    if (!c.username.equalsIgnoreCase(username)) continue;
                    targetUuid = c.uuid;
                    break;
                }
                if (true) {
                    // serverul cauta jucatorul dupa nume, nu trebuie sa fie deja in lista MDT
                    ModMessages.sendToServer(new ServerboundSetOfficerRankPacket(targetUuid, rNum, username));
                } else {
                    Minecraft.getInstance().player.sendSystemMessage((Component)Component.literal((String)("\u00a7c[FlowMDT] Cetateanul '" + username + "' nu a fost gasit in baza de date!")));
                }
            }
        }
        this.closeOverlay();
    }

    private void updateWidgetVisibility() {
        boolean isTab6;
        boolean isTab5;
        boolean isTab3;
        boolean isTab0;
        boolean hasSel;
        boolean isOverlay = this.overlayState > 0;
        MdtDatabase.Citizen citizen = this.getSelectedCitizen();
        boolean bl = hasSel = citizen != null;
        if (this.tabProfileBtn != null) {
            boolean bl2 = this.tabProfileBtn.active = !isOverlay;
        }
        if (this.tabUnitsBtn != null) {
            boolean bl3 = this.tabUnitsBtn.active = !isOverlay;
        }
        if (this.tabBoloBtn != null) {
            boolean bl4 = this.tabBoloBtn.active = !isOverlay;
        }
        if (this.tabCodesBtn != null) {
            boolean bl5 = this.tabCodesBtn.active = !isOverlay;
        }
        if (this.tabPoliceInfoBtn != null) {
            boolean bl6 = this.tabPoliceInfoBtn.active = !isOverlay;
        }
        if (this.tabAdminBtn != null) {
            boolean bl7 = this.tabAdminBtn.active = !isOverlay;
        }
        if (this.tabProfileBtn != null) {
            this.tabProfileBtn.setSelected(this.currentTab == 0);
        }
        if (this.tabUnitsBtn != null) {
            this.tabUnitsBtn.setSelected(this.currentTab == 1);
        }
        if (this.tabBoloBtn != null) {
            this.tabBoloBtn.setSelected(this.currentTab == 2);
        }
        if (this.tabCodesBtn != null) {
            this.tabCodesBtn.setSelected(this.currentTab == 4);
        }
        if (this.tabPoliceInfoBtn != null) {
            this.tabPoliceInfoBtn.setSelected(this.currentTab == 5);
        }
        if (this.tabAdminBtn != null) {
            this.tabAdminBtn.setSelected(this.currentTab == 6);
        }
        this.dialogInput1.visible = isOverlay;
        this.dialogInput2.visible = isOverlay && (this.overlayState == 3 || this.overlayState == 8);
        this.dialogConfirmBtn.visible = isOverlay;
        this.dialogCancelBtn.visible = isOverlay;
        this.searchBox.visible = isTab0 = this.currentTab == 0 && !isOverlay;
        for (int i = 0; i < 10; ++i) {
            boolean show;
            ModernButton btn = this.citizenButtons[i];
            if (btn == null) continue;
            btn.visible = show = isTab0 && i < this.filteredCitizens.size();
            if (show) {
                MdtDatabase.Citizen c2 = this.filteredCitizens.get(i);
                boolean online = this.isCitizenOnline(c2);
                btn.setMessage((Component)Component.literal((String)((online ? "\u00a7a\u25cf \u00a7f" : "\u00a77\u25cf \u00a77") + c2.username)));
                boolean isSelected = c2.uuid.equals(this.selectedCitizenUuid);
                btn.setSelected(isSelected);
                if (isSelected) {
                    btn.setColors(1060864758, 1060864758, -12877066);
                    continue;
                }
                btn.setColors(0xAFFFFFF, 524768617, 0xDFFFFFF);
                continue;
            }
            btn.setMessage((Component)Component.literal((String)""));
        }
        if (this.subTabRecordBtn != null) {
            boolean bl8 = this.subTabRecordBtn.visible = isTab0 && hasSel;
        }
        if (this.subTabFineBtn != null) {
            boolean bl9 = this.subTabFineBtn.visible = isTab0 && hasSel;
        }
        if (this.subTabVehicleBtn != null) {
            boolean bl10 = this.subTabVehicleBtn.visible = isTab0 && hasSel;
        }
        if (this.subTabPropertyBtn != null) {
            boolean bl11 = this.subTabPropertyBtn.visible = isTab0 && hasSel;
        }
        if (this.subTabRecordBtn != null) {
            this.subTabRecordBtn.setSelected(this.currentSubTab == 0);
        }
        if (this.subTabFineBtn != null) {
            this.subTabFineBtn.setSelected(this.currentSubTab == 1);
        }
        if (this.subTabVehicleBtn != null) {
            this.subTabVehicleBtn.setSelected(this.currentSubTab == 2);
        }
        if (this.subTabPropertyBtn != null) {
            this.subTabPropertyBtn.setSelected(this.currentSubTab == 3);
        }
        boolean bl12 = this.wantedBtn.visible = isTab0 && hasSel && this.isOfficer;
        if (citizen != null && this.wantedBtn.visible) {
            this.wantedBtn.setMessage((Component)Component.literal((String)(citizen.wanted ? "STERGE MANDAT" : "URMARESTE")));
        }
        this.addRecordBtn.visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 0;
        this.addFineBtn.visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 1;
        this.addPropertyBtn.visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 3;
        this.recordScrollUp.visible = isTab0 && hasSel && this.currentSubTab == 0 && citizen.records.size() > 1;
        this.recordScrollDown.visible = isTab0 && hasSel && this.currentSubTab == 0 && citizen.records.size() > 1;
        this.fineScrollUp.visible = isTab0 && hasSel && this.currentSubTab == 1 && citizen.fines.size() > 1;
        this.fineScrollDown.visible = isTab0 && hasSel && this.currentSubTab == 1 && citizen.fines.size() > 1;
        this.vehicleScrollUp.visible = isTab0 && hasSel && this.currentSubTab == 2 && citizen.vehicles.size() > 6;
        this.vehicleScrollDown.visible = isTab0 && hasSel && this.currentSubTab == 2 && citizen.vehicles.size() > 6;
        this.propertyScrollUp.visible = isTab0 && hasSel && this.currentSubTab == 3 && citizen.properties.size() > 6;
        this.propertyScrollDown.visible = isTab0 && hasSel && this.currentSubTab == 3 && citizen.properties.size() > 6;
        int recSize = citizen != null ? citizen.records.size() : 0;
        for (int i = 0; i < 6; ++i) {
            this.recordDeleteBtns[i].visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 0 && this.recordScroll + i < recSize;
        }
        int fineSize = citizen != null ? citizen.fines.size() : 0;
        for (int i = 0; i < 6; ++i) {
            boolean hasFine = this.fineScroll + i < fineSize;
            boolean paid = hasFine && citizen.fines.get((int)(this.fineScroll + i)).paid;
            this.finePayBtns[i].visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 1 && hasFine && !paid;
            this.fineDeleteBtns[i].visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 1 && hasFine;
        }
        int propSize = citizen != null ? citizen.properties.size() : 0;
        for (int i = 0; i < 6; ++i) {
            this.propertyDeleteBtns[i].visible = isTab0 && hasSel && this.isOfficer && this.currentSubTab == 3 && this.propertyScroll + i < propSize;
        }
        boolean isTab1 = this.currentTab == 1 && !isOverlay;
        MdtDatabase.PatrolUnit myUnit = null;
        UUID myUuid = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getUUID() : null;
        for (MdtDatabase.PatrolUnit unit : ClientDatabase.getUnits().values()) {
            if (!unit.memberUuids.contains(myUuid)) continue;
            myUnit = unit;
            break;
        }
        boolean inUnit = myUnit != null;
        boolean bl13 = this.unitNameBox.visible = isTab1 && this.isOfficer && !inUnit;
        if (this.unitTypeBtn != null) {
            this.unitTypeBtn.visible = isTab1 && this.isOfficer && !inUnit;
        }
        this.createUnitBtn.visible = isTab1 && this.isOfficer && !inUnit;
        this.leaveUnitBtn.visible = isTab1 && this.isOfficer && inUnit;
        this.setAvailableBtn.visible = isTab1 && this.isOfficer && inUnit;
        this.setBusyBtn.visible = isTab1 && this.isOfficer && inUnit;
        this.activeUnits.clear();
        if (isTab1) {
            this.activeUnits.addAll(ClientDatabase.getUnits().values());
        }
        for (int i = 0; i < 4; ++i) {
            boolean isOwnUnit = false;
            if (i < this.activeUnits.size()) {
                MdtDatabase.PatrolUnit unit = this.activeUnits.get(i);
                if (myUuid != null && unit.memberUuids.contains(myUuid)) {
                    isOwnUnit = true;
                }
            }
            this.unitJoinBtns[i].visible = isTab1 && this.isOfficer && i < this.activeUnits.size() && !isOwnUnit;
        }
        boolean isTab2 = this.currentTab == 2 && !isOverlay;
        this.wantedCitizens.clear();
        if (isTab2) {
            for (MdtDatabase.Citizen c3 : ClientDatabase.getCitizens().values()) {
                if (!c3.wanted) continue;
                this.wantedCitizens.add(c3);
            }
            this.wantedCitizens.sort(Comparator.comparing(c -> c.username.toLowerCase()));
        }
        for (int i = 0; i < 6; ++i) {
            this.boloViewBtns[i].visible = isTab2 && i < this.wantedCitizens.size();
        }
        this.plateSearchBox.visible = isTab3 = this.currentTab == 3 && !isOverlay;
        this.viewOwnerBtn.visible = isTab3 && this.foundPlateOwner != null;
        boolean isTab4 = this.currentTab == 4 && !isOverlay;
        this.bkCode1Btn.visible = isTab4 && this.isOfficer;
        this.bkCode2Btn.visible = isTab4 && this.isOfficer;
        this.bkCode3Btn.visible = isTab4 && this.isOfficer;
        this.bkPanicBtn.visible = isTab4 && this.isOfficer;
        List<MdtDatabase.BackupRequest> activeBackups = ClientDatabase.getBackupRequests();
        for (int i = 0; i < 3; ++i) {
            this.resolveBackupBtns[i].visible = isTab4 && this.isOfficer && i < activeBackups.size();
        }
        boolean bl14 = isTab5 = this.currentTab == 5 && !isOverlay;
        if (this.officerSearchBox != null) {
            this.officerSearchBox.visible = isTab5;
        }
        if (this.officerScrollUp != null) {
            boolean bl15 = this.officerScrollUp.visible = isTab5 && this.filteredOfficers.size() > 8;
        }
        if (this.officerScrollDown != null) {
            boolean bl16 = this.officerScrollDown.visible = isTab5 && this.filteredOfficers.size() > 8;
        }
        if (this.changeRankBtn != null) {
            boolean bl17 = this.changeRankBtn.visible = isTab5 && this.selectedOfficerUuid != null && ClientDatabase.isAdmin();
        }
        if (this.fireOfficerBtn != null) {
            boolean bl18 = this.fireOfficerBtn.visible = isTab5 && this.selectedOfficerUuid != null && ClientDatabase.isAdmin();
        }
        if (this.addOfficerBtn != null) {
            this.addOfficerBtn.visible = isTab5 && ClientDatabase.isAdmin();
        }
        this.updateOfficerButtons();
        boolean bl19 = isTab6 = this.currentTab == 6 && !isOverlay;
        if (this.adminRankNameInput != null) {
            this.adminRankNameInput.visible = isTab6;
        }
        if (this.adminPromoteCmdInput != null) {
            this.adminPromoteCmdInput.visible = isTab6;
        }
        if (this.adminDemoteCmdInput != null) {
            this.adminDemoteCmdInput.visible = isTab6;
        }
        if (this.adminSaveBtn != null) {
            this.adminSaveBtn.visible = isTab6;
        }
        for (int i = 0; i < 15; ++i) {
            if (this.rankSelectButtons[i] == null) continue;
            this.rankSelectButtons[i].visible = isTab6;
            if (!isTab6) continue;
            MdtDatabase.RankConfig cfg = ClientDatabase.getRankConfigs().get(i + 1);
            String btnText = cfg != null && cfg.rankName != null && !cfg.rankName.isEmpty() ? cfg.rankName : "Grad " + (i + 1);
            this.rankSelectButtons[i].setMessage((Component)Component.literal((String)btnText));
            this.rankSelectButtons[i].setSelected(this.selectedAdminRank == i + 1);
            if (this.selectedAdminRank == i + 1) {
                this.rankSelectButtons[i].setColors(1060864758, 1060864758, -12877066);
                continue;
            }
            this.rankSelectButtons[i].setColors(0xAFFFFFF, 524768617, 0xDFFFFFF);
        }
        if (this.tabAdminBtn != null) {
            boolean bl20 = this.tabAdminBtn.visible = !isOverlay && ClientDatabase.isAdmin();
        }
        if (this.advancedBtn != null) {
            this.advancedBtn.visible = !isOverlay;
        }
        if (this.dialogInput1 != null && !this.dialogInput1.visible && this.dialogInput1.isFocused()) {
            this.dialogInput1.setFocused(false);
        }
        if (this.dialogInput2 != null && !this.dialogInput2.visible && this.dialogInput2.isFocused()) {
            this.dialogInput2.setFocused(false);
        }
        if (this.searchBox != null && !this.searchBox.visible && this.searchBox.isFocused()) {
            this.searchBox.setFocused(false);
        }
        if (this.unitNameBox != null && !this.unitNameBox.visible && this.unitNameBox.isFocused()) {
            this.unitNameBox.setFocused(false);
        }
        if (this.plateSearchBox != null && !this.plateSearchBox.visible && this.plateSearchBox.isFocused()) {
            this.plateSearchBox.setFocused(false);
        }
        if (this.officerSearchBox != null && !this.officerSearchBox.visible && this.officerSearchBox.isFocused()) {
            this.officerSearchBox.setFocused(false);
        }
        if (this.adminRankNameInput != null && !this.adminRankNameInput.visible && this.adminRankNameInput.isFocused()) {
            this.adminRankNameInput.setFocused(false);
        }
        if (this.adminPromoteCmdInput != null && !this.adminPromoteCmdInput.visible && this.adminPromoteCmdInput.isFocused()) {
            this.adminPromoteCmdInput.setFocused(false);
        }
        if (this.adminDemoteCmdInput != null && !this.adminDemoteCmdInput.visible && this.adminDemoteCmdInput.isFocused()) {
            this.adminDemoteCmdInput.setFocused(false);
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        float scale = this.getUniformScale();
        float offsetX = this.getOffsetX();
        float offsetY = this.getOffsetY();
        int virtualMouseX = (int)(((float)mouseX - offsetX) / scale);
        int virtualMouseY = (int)(((float)mouseY - offsetY) / scale);
        this.drawGridAndHUD(g);
        g.pose().pushPose();
        g.pose().translate(offsetX, offsetY, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        this.drawRadialGlow(g, 100.0f, 50.0f, 180.0f, 339444470);
        this.drawRadialGlow(g, 540.0f, 310.0f, 180.0f, 342058737);
        CyberRenderHelper.drawGlassPanel(g, 0, 0, 120, 360, -351794156, 573784405);
        CyberRenderHelper.drawGlassPanel(g, 120, 0, 520, 40, -15788246, 573784405);
        CyberRenderHelper.drawGlassPanel(g, 8, 12, 20, 20, 0x22FFFFFF, 0x33FFFFFF);
        RenderSystem.enableBlend();
        g.blit(ICON_SHIELD, 10, 14, 0.0f, 0.0f, 16, 16, 16, 16);
        this.drawScaledString(g, "FLOWCITY POLICE", 34, 11, 0.85f, -12877066);
        this.drawScaledString(g, "FlowMDT v2.5", 34, 21, 0.46f, -7035976);
        String tabTitle = "BAZA DE DATE CETATENI";
        String tabSubtitle = "Cautare suspecti si istoric fapte penale/amenzi";
        if (this.currentTab == 1) {
            tabTitle = "DISPECERAT PATRULE";
            tabSubtitle = "Gestiunea echipajelor active si a ofiterilor online";
        } else if (this.currentTab == 2) {
            tabTitle = "MANDATE CAUTARE (BOLO)";
            tabSubtitle = "Mandate de arestare active si motive de urmarire";
        } else if (this.currentTab == 3) {
            tabTitle = "RADAR AUTO - PLACUTE";
            tabSubtitle = "Identificare rapida a proprietarilor de vehicule";
        } else if (this.currentTab == 4) {
            tabTitle = "RADIO & CODURI POLICE";
            tabSubtitle = "Ghid de coduri de urgenta si butoane de backup rapid";
        } else if (this.currentTab == 5) {
            tabTitle = "INFORMATII POLITIE";
            tabSubtitle = "Managementul ofiterilor si al gradelor active";
        } else if (this.currentTab == 6) {
            tabTitle = "CONFIGURARE ADMINISTRATOR";
            tabSubtitle = "Gestiunea comenzilor automate pentru grade";
        }
        this.drawScaledString(g, "\u00a7l" + tabTitle, 135, 12, 0.75f, -1);
        this.drawScaledString(g, tabSubtitle, 135, 24, 0.55f, -7035976);
        CyberRenderHelper.drawRoundBadge(g, this.font, "SYS: ACTIVE", 540, 14, 571521409, -15681151);
        CyberRenderHelper.drawGlassPanel(g, this.panelX, this.panelY, 520, 320, 1343166250, 858997077);
        if (this.currentTab == 0 || this.currentTab == 1 || this.currentTab == 5 || this.currentTab == 6) {
            CyberRenderHelper.drawGlassPanel(g, this.panelX + 1, this.panelY + 1, 135, 318, 538847547, 0x1AFFFFFF);
        }
        if (this.currentTab == 0) {
            this.renderTabProfile(g);
        } else if (this.currentTab == 1) {
            this.renderTabUnits(g);
        } else if (this.currentTab == 2) {
            this.renderTabBolo(g);
        } else if (this.currentTab == 3) {
            this.renderTabPlateLookup(g);
        } else if (this.currentTab == 4) {
            this.renderTabCodes(g);
        } else if (this.currentTab == 5) {
            this.renderTabPoliceInfo(g);
        } else if (this.currentTab == 6) {
            this.renderTabAdmin(g);
        }
        this.renderEditBox(g, this.searchBox);
        this.renderEditBox(g, this.unitNameBox);
        this.renderEditBox(g, this.plateSearchBox);
        this.renderEditBox(g, this.officerSearchBox);
        this.renderEditBox(g, this.adminRankNameInput);
        this.renderEditBox(g, this.adminPromoteCmdInput);
        this.renderEditBox(g, this.adminDemoteCmdInput);
        boolean isOverlay = this.overlayState > 0;
        this.dialogInput1.visible = false;
        this.dialogInput2.visible = false;
        this.dialogConfirmBtn.visible = false;
        this.dialogCancelBtn.visible = false;
        super.render(g, virtualMouseX, virtualMouseY, pt);
        this.dialogInput1.visible = isOverlay;
        this.dialogInput2.visible = isOverlay && (this.overlayState == 3 || this.overlayState == 8);
        this.dialogConfirmBtn.visible = isOverlay;
        this.dialogCancelBtn.visible = isOverlay;
        if (this.overlayState > 0) {
            this.renderOverlayDialog(g, virtualMouseX, virtualMouseY, pt);
        }
        g.pose().popPose();
    }

    private void renderTabPoliceInfo(GuiGraphics g) {
        this.drawScaledString(g, "\u00a7lLISTA POLITISTI", this.panelX + 10, this.panelY + 10, 0.58f, -7035976);
        MdtDatabase.Officer officer = null;
        if (this.selectedOfficerUuid != null) {
            officer = ClientDatabase.getOfficers().get(this.selectedOfficerUuid);
        }
        if (officer != null) {
            this.drawScaledString(g, "\u00a7l" + officer.username, this.panelX + 145, this.panelY + 10, 0.85f, -1);
            boolean isOnline = ClientDatabase.getOnlineOfficers().contains(officer.username);
            int badgeBg = isOnline ? 571521409 : 577008779;
            int badgeBrd = isOnline ? -15681151 : -10193781;
            String badgeTxt = isOnline ? "ONLINE" : "OFFLINE";
            int nameWidth = (int)((float)this.font.width("\u00a7l" + officer.username) * 0.85f);
            CyberRenderHelper.drawRoundBadge(g, this.font, badgeTxt, this.panelX + 145 + nameWidth + 8, this.panelY + 8, badgeBg, badgeBrd);
            this.drawScaledString(g, "UUID: " + officer.uuid.toString(), this.panelX + 145, this.panelY + 24, 0.46f, -13058568);
            CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 54, 365, 258, 286201642, 573784405);
            MdtDatabase.RankConfig cfg = ClientDatabase.getRankConfigs().get(officer.rankNum);
            String customRankName = cfg != null && cfg.rankName != null && !cfg.rankName.isEmpty() ? cfg.rankName : "Grad " + officer.rankNum;
            this.drawScaledString(g, "GRAD CURENT: " + customRankName, this.panelX + 155, this.panelY + 68, 0.65f, -1);
            String pCmd = cfg != null && cfg.promoteCmd != null ? cfg.promoteCmd : "Nespecificata";
            String dCmd = cfg != null && cfg.demoteCmd != null ? cfg.demoteCmd : "Nespecificata";
            this.drawScaledString(g, "COMANDA PROMOVARE GRAD:", this.panelX + 155, this.panelY + 98, 0.52f, -13058568);
            this.drawScaledString(g, pCmd, this.panelX + 155, this.panelY + 110, 0.5f, -3418655);
            this.drawScaledString(g, "COMANDA DEMITERE/FIRE:", this.panelX + 155, this.panelY + 138, 0.52f, -13058568);
            this.drawScaledString(g, dCmd, this.panelX + 155, this.panelY + 150, 0.5f, -3418655);
        } else {
            int cx = this.panelX + 145 + 182;
            this.drawCenteredScaledString(g, "SELECTATI UN OFITER DIN LISTA", cx, this.panelY + 160 - 10, 0.65f, -7035976);
            this.drawCenteredScaledString(g, "PENTRU A VEDEA DETALIILE", cx, this.panelY + 160 + 2, 0.5f, -10193781);
        }
    }

    private void renderTabAdmin(GuiGraphics g) {
        this.drawScaledString(g, "\u00a7lGRADE POLITIE", this.panelX + 10, this.panelY + 10, 0.58f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 8, 365, 304, 286201642, 573784405);
        this.drawScaledString(g, "\u00a7lCONFIGURARE GRADUL " + this.selectedAdminRank, this.panelX + 155, this.panelY + 20, 0.75f, -1);
        this.drawScaledString(g, "Nume grad (Cadet, Inspector, etc.):", this.panelX + 166, this.panelY + 45, 0.56f, -3418655);
        this.drawScaledString(g, "Comanda promovare (le da gradul):", this.panelX + 166, this.panelY + 105, 0.56f, -3418655);
        this.drawScaledString(g, "Se poate folosi variabila %player%", this.panelX + 166, this.panelY + 148, 0.44f, -7035976);
        this.drawScaledString(g, "Comanda demitere (ii da afara):", this.panelX + 166, this.panelY + 165, 0.56f, -3418655);
        this.drawScaledString(g, "Se poate folosi variabila %player%", this.panelX + 166, this.panelY + 208, 0.44f, -7035976);
    }

    private void renderTabProfile(GuiGraphics g) {
        block19: {
            MdtDatabase.Citizen citizen;
            block18: {
                block16: {
                    block14: {
                        block12: {
                            block10: {
                                block17: {
                                    block15: {
                                        block13: {
                                            block11: {
                                                this.drawScaledString(g, "\u00a7lBAZA DE DATE CETATENI", this.panelX + 10, this.panelY + 10, 0.58f, -7035976);
                                                for (int i = 0; i < 6; ++i) {
                                                    this.recordDeleteBtns[i].visible = false;
                                                    this.finePayBtns[i].visible = false;
                                                    this.fineDeleteBtns[i].visible = false;
                                                    this.propertyDeleteBtns[i].visible = false;
                                                }
                                                citizen = this.getSelectedCitizen();
                                                if (citizen == null) break block10;
                                                this.drawScaledString(g, "\u00a7l" + citizen.username, this.panelX + 145, this.panelY + 10, 0.85f, -1);
                                                int nameWidth = (int)((float)this.font.width("\u00a7l" + citizen.username) * 0.85f);
                                                int badgeX = this.panelX + 145 + nameWidth + 8;
                                                int badgeY = this.panelY + 8;
                                                int badgeBg = citizen.wanted ? 586105924 : 571521409;
                                                int badgeBrd = citizen.wanted ? -1096636 : -15681151;
                                                String badgeTxt = citizen.wanted ? "URMARIT" : "CURAT";
                                                CyberRenderHelper.drawRoundBadge(g, this.font, badgeTxt, badgeX, badgeY, badgeBg, badgeBrd);
                                                if (citizen.wanted) {
                                                    String issuer = citizen.warrantIssuerName != null && !citizen.warrantIssuerName.isEmpty() ? citizen.warrantIssuerName : "Sistem";
                                                    String shortWarrant = citizen.warrantReason.length() > 20 ? citizen.warrantReason.substring(0, 18) + "..." : citizen.warrantReason;
                                                    this.drawScaledString(g, "MOTIV: " + shortWarrant + " | EMIS DE: " + issuer, badgeX + 54, badgeY + 2, 0.44f, -7035976);
                                                }
                                                this.drawScaledString(g, "UUID: " + citizen.uuid.toString(), this.panelX + 145, this.panelY + 24, 0.46f, -13058568);
                                                g.fill(this.panelX + 145, this.panelY + 65, this.panelX + 510, this.panelY + 66, 858997077);
                                                if (this.currentSubTab != 0) break block11;
                                                CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 68, 365, 244, 286201642, 573784405);
                                                this.drawScaledString(g, "TOTAL CAZIER: " + citizen.records.size(), this.panelX + 152, this.panelY + 74, 0.54f, -13058568);
                                                g.fill(this.panelX + 150, this.panelY + 90, this.panelX + 505, this.panelY + 91, 0x22FFFFFF);
                                                break block12;
                                            }
                                            if (this.currentSubTab != 1) break block13;
                                            CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 68, 365, 244, 286201642, 573784405);
                                            this.drawScaledString(g, "TOTAL AMENZI: " + citizen.fines.size(), this.panelX + 152, this.panelY + 74, 0.54f, -13058568);
                                            g.fill(this.panelX + 150, this.panelY + 90, this.panelX + 505, this.panelY + 91, 0x22FFFFFF);
                                            break block14;
                                        }
                                        if (this.currentSubTab != 2) break block15;
                                        CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 68, 365, 244, 286201642, 573784405);
                                        this.drawScaledString(g, "VEHICULE INREGISTRATE: " + citizen.vehicles.size(), this.panelX + 152, this.panelY + 74, 0.54f, -13058568);
                                        g.fill(this.panelX + 150, this.panelY + 90, this.panelX + 505, this.panelY + 91, 0x22FFFFFF);
                                        break block16;
                                    }
                                    if (this.currentSubTab != 3) break block17;
                                    CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 68, 365, 244, 286201642, 573784405);
                                    this.drawScaledString(g, "LOCUINTE DETINUTE: " + citizen.properties.size(), this.panelX + 152, this.panelY + 74, 0.54f, -13058568);
                                    g.fill(this.panelX + 150, this.panelY + 90, this.panelX + 505, this.panelY + 91, 0x22FFFFFF);
                                    break block18;
                                }
                                this.drawCenteredScaledString(g, "SELECTEAZA O CATEGORIE DE MAI SUS", this.panelX + 145 + 182, this.panelY + 160, 0.55f, -7035976);
                                break block19;
                            }
                            int cx = this.panelX + 145 + 182;
                            this.drawCenteredScaledString(g, "SELECTATI UN SUSPECT DIN LISTA", cx, this.panelY + 160 - 10, 0.65f, -7035976);
                            this.drawCenteredScaledString(g, "PENTRU A INCEPE ANCHETA", cx, this.panelY + 160 + 2, 0.5f, -10193781);
                            break block19;
                        }
                        for (int i = 0; i < 5; ++i) {
                            int idx = this.recordScroll + i;
                            if (idx < citizen.records.size()) {
                                MdtDatabase.RecordEntry r = citizen.records.get(idx);
                                int rowY = this.panelY + 95 + i * 40;
                                int rowH = 36;
                                CyberRenderHelper.drawGlassPanel(g, this.panelX + 150, rowY, 335, rowH, 437196586, 858997077);
                                this.drawScaledString(g, "\u00a7lMOTIV:", this.panelX + 156, rowY + 5, 0.6f, -13058568);
                                List<FormattedCharSequence> reasonLines = this.getSplitText(0, this.selectedCitizenUuid, idx, r.description, 366);
                                int maxL = Math.min(3, reasonLines.size());
                                for (int l = 0; l < maxL; ++l) {
                                    this.drawScaledFormattedString(g, reasonLines.get(l), this.panelX + 156, rowY + 15 + l * 7, 0.6f, -1);
                                }
                                String issuerTxt = "\u00a7l" + r.issuerName;
                                int issuerWidth = (int)((float)this.font.width(issuerTxt) * 0.66f);
                                int textX = this.panelX + 460 - issuerWidth;
                                this.drawScaledString(g, issuerTxt, textX, rowY + 15, 0.66f, -7035976);
                                this.recordDeleteBtns[i].setPosition(this.panelX + 465, rowY + 10);
                                MdtDatabase.Officer currentOfficer = ClientDatabase.getOfficers().get(Minecraft.getInstance().player.getUUID());
                                int currentRank = currentOfficer != null ? currentOfficer.rankNum : 1;
                                MdtDatabase.Officer issuerOfficer = ClientDatabase.getOfficers().get(r.issuerUuid);
                                int issuerRank = issuerOfficer != null ? issuerOfficer.rankNum : 1;
                                boolean canDelete = currentRank >= issuerRank;
                                this.recordDeleteBtns[i].visible = this.isOfficer && this.overlayState == 0 && (canDelete || Minecraft.getInstance().player.hasPermissions(3));
                                continue;
                            }
                            this.recordDeleteBtns[i].visible = false;
                        }
                        break block19;
                    }
                    for (int i = 0; i < 5; ++i) {
                        int idx = this.fineScroll + i;
                        if (idx < citizen.fines.size()) {
                            MdtDatabase.Fine f = citizen.fines.get(idx);
                            int rowY = this.panelY + 95 + i * 40;
                            int rowH = 36;
                            CyberRenderHelper.drawGlassPanel(g, this.panelX + 150, rowY, 335, rowH, 437196586, 858997077);
                            this.drawScaledString(g, "\u00a7lSUMA:", this.panelX + 156, rowY + 7, 0.48f, -13058568);
                            this.drawScaledString(g, f.amount + " Lei", this.panelX + 156, rowY + 18, 0.54f, -1);
                            g.fill(this.panelX + 218, rowY + 5, this.panelX + 219, rowY + rowH - 5, 0x33FFFFFF);
                            this.drawScaledString(g, "\u00a7lMotiv:", this.panelX + 224, rowY + 5, 0.48f, -7035976);
                            List<FormattedCharSequence> reasonLines = this.getSplitText(1, this.selectedCitizenUuid, idx, f.reason, 231);
                            int maxL = Math.min(3, reasonLines.size());
                            for (int l = 0; l < maxL; ++l) {
                                this.drawScaledFormattedString(g, reasonLines.get(l), this.panelX + 224, rowY + 14 + l * 6, 0.54f, -1);
                            }
                            int pCol = f.paid ? -15681151 : -1096636;
                            String statusTxt = f.paid ? "PLATIT" : "NEPLATIT";
                            this.drawScaledString(g, "\u00a7l" + statusTxt, this.panelX + 355, rowY + 11, 0.66f, pCol);
                            this.finePayBtns[i].setPosition(this.panelX + 444, rowY + 10);
                            this.fineDeleteBtns[i].setPosition(this.panelX + 465, rowY + 10);
                            this.finePayBtns[i].visible = this.isOfficer && !f.paid && this.overlayState == 0;
                            MdtDatabase.Officer currentOfficer = ClientDatabase.getOfficers().get(Minecraft.getInstance().player.getUUID());
                            int currentRank = currentOfficer != null ? currentOfficer.rankNum : 1;
                            MdtDatabase.Officer issuerOfficer = ClientDatabase.getOfficers().get(f.issuerUuid);
                            int issuerRank = issuerOfficer != null ? issuerOfficer.rankNum : 1;
                            boolean canDelete = currentRank >= issuerRank;
                            this.fineDeleteBtns[i].visible = this.isOfficer && this.overlayState == 0 && (canDelete || Minecraft.getInstance().player.hasPermissions(3));
                            continue;
                        }
                        this.finePayBtns[i].visible = false;
                        this.fineDeleteBtns[i].visible = false;
                    }
                    break block19;
                }
                for (int i = 0; i < 6; ++i) {
                    int idx = this.vehicleScroll + i;
                    if (idx >= citizen.vehicles.size()) continue;
                    MdtDatabase.Vehicle v = citizen.vehicles.get(idx);
                    int rowY = this.panelY + 96 + i * 34;
                    CyberRenderHelper.drawGlassPanel(g, this.panelX + 150, rowY, 335, 30, 437196586, 858997077);
                    this.drawScaledString(g, "\u2022 \u00a7l" + v.model.toUpperCase() + " [" + v.plate + "]", this.panelX + 156, rowY + 11, 0.68f, -1);
                    int vCol = v.status.equalsIgnoreCase("Clean") ? -15681151 : -1096636;
                    this.drawScaledString(g, "\u00a7lSTATUS: " + v.status.toUpperCase(), this.panelX + 400, rowY + 12, 0.6f, vCol);
                }
                break block19;
            }
            for (int i = 0; i < 6; ++i) {
                int idx = this.propertyScroll + i;
                if (idx >= citizen.properties.size()) continue;
                String addr = citizen.properties.get(idx);
                int rowY = this.panelY + 96 + i * 34;
                CyberRenderHelper.drawGlassPanel(g, this.panelX + 150, rowY, 335, 30, 437196586, 858997077);
                this.drawScaledString(g, "\u2022 " + addr, this.panelX + 156, rowY + 8, 0.54f, -1);
                this.propertyDeleteBtns[i].setPosition(this.panelX + 465, rowY + 8);
                this.propertyDeleteBtns[i].visible = this.isOfficer && this.overlayState == 0;
            }
        }
    }

    private void renderTabUnits(GuiGraphics g) {
        this.drawScaledString(g, "\u00a7lUNITATEA TA", this.panelX + 10, this.panelY + 10, 0.7f, -7035976);
        MdtDatabase.PatrolUnit myUnit = null;
        UUID myUuid = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getUUID() : null;
        for (MdtDatabase.PatrolUnit unit : ClientDatabase.getUnits().values()) {
            if (!unit.memberUuids.contains(myUuid)) continue;
            myUnit = unit;
            break;
        }
        if (myUnit != null) {
            this.drawScaledString(g, "NUME: " + myUnit.name.toUpperCase(), this.panelX + 10, this.panelY + 34, 0.52f, -1);
            this.drawScaledString(g, "TIP: " + myUnit.type.toUpperCase(), this.panelX + 10, this.panelY + 48, 0.52f, -1);
            int col = myUnit.status.equalsIgnoreCase("Available") ? -15681151 : -1096636;
            this.drawScaledString(g, "STATUS: " + myUnit.status.toUpperCase(), this.panelX + 10, this.panelY + 62, 0.52f, col);
            this.drawScaledString(g, "OFITERI:", this.panelX + 10, this.panelY + 78, 0.52f, -7035976);
            for (int i = 0; i < myUnit.memberNames.size(); ++i) {
                this.drawScaledString(g, "\u2022 " + myUnit.memberNames.get(i), this.panelX + 10, this.panelY + 90 + i * 10, 0.52f, -1);
            }
        } else {
            this.drawScaledString(g, "STATUS: NU ESTI INROLAT", this.panelX + 10, this.panelY + 98, 0.52f, -1096636);
        }
        this.drawScaledString(g, "UNITATI ACTIVE IN ORAS (" + this.activeUnits.size() + ")", this.panelX + 145, this.panelY + 8, 0.55f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 20, 365, 218, 286201642, 573784405);
        int startY = this.panelY + 26;
        for (int i = 0; i < 4; ++i) {
            if (i >= this.activeUnits.size()) continue;
            MdtDatabase.PatrolUnit unit = this.activeUnits.get(i);
            int glowCol = unit.status.equalsIgnoreCase("Available") ? -15681151 : -1096636;
            this.drawScaledString(g, unit.name.toUpperCase() + " (" + unit.type + ")", this.panelX + 152, startY + i * 48, 0.55f, -1);
            this.drawScaledString(g, "STATUS: " + unit.status.toUpperCase(), this.panelX + 152, startY + i * 48 + 12, 0.5f, glowCol);
            this.drawScaledString(g, "OFITERI: " + String.join((CharSequence)", ", unit.memberNames), this.panelX + 152, startY + i * 48 + 24, 0.46f, -7035976);
        }
        List<String> officers = ClientDatabase.getOnlineOfficers();
        this.drawScaledString(g, "\u00a7lPOLITISTI CONECTATI (" + officers.size() + ")", this.panelX + 145, this.panelY + 242, 0.58f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 145, this.panelY + 252, 365, 60, 286201642, 573784405);
        int textY = this.panelY + 256;
        int i = 0;
        while (i < Math.min(3, this.onlineOfficersLines.size())) {
            g.drawString(this.font, this.onlineOfficersLines.get(i), this.panelX + 152, textY + i * 9, -1, false);
            ++i;
        }
        return;
    }

    private void renderTabBolo(GuiGraphics g) {
        this.drawScaledString(g, "\u00a7lLISTA SUSPECTI URMARITI (BOLO)", this.panelX + 10, this.panelY + 8, 0.58f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 10, this.panelY + 20, 500, 290, 286201642, 573784405);
        int i = 0;
        while (i < 6) {
            if (i < this.wantedCitizens.size()) {
                MdtDatabase.Citizen suspect = this.wantedCitizens.get(i);
                int rowY = this.panelY + 28 + i * 42;
                CyberRenderHelper.drawGlassPanel(g, this.panelX + 18, rowY, 484, 36, 437196586, 858997077);
                String nameStr = "\u2022 " + suspect.username;
                int nameWidth = (int)((float)this.font.width(nameStr) * 0.58f);
                this.drawScaledString(g, "\u2022 \u00a7l" + suspect.username, this.panelX + 26, rowY + 15, 0.58f, -1096636);
                int barX = this.panelX + 26 + nameWidth + 8;
                g.fill(barX, rowY + 5, barX + 1, rowY + 31, 0x33FFFFFF);
                this.drawScaledString(g, "\u00a7lMOTIV:", barX + 8, rowY + 15, 0.62f, -1096636);
                int motivLabelWidth = (int)((float)this.font.width("MOTIV:") * 0.62f);
                int reasonX = barX + 8 + motivLabelWidth + 14;
                List<FormattedCharSequence> reasonLines = this.getSplitText(2, suspect.uuid, i, suspect.warrantReason, (int)((float)(302 - reasonX) / 0.55f));
                int maxL = Math.min(3, reasonLines.size());
                int startTextY = rowY + (36 - ((maxL - 1) * 6 + 5)) / 2;
                for (int l = 0; l < maxL; ++l) {
                    this.drawScaledFormattedString(g, reasonLines.get(l), reasonX, startTextY + l * 6, 0.55f, -1);
                }
                String issuer = suspect.warrantIssuerName != null && !suspect.warrantIssuerName.isEmpty() ? suspect.warrantIssuerName : "Sistem";
                this.drawScaledString(g, "\u00a7lEMIS DE:", this.panelX + 308, rowY + 15, 0.55f, -7035976);
                int labelW = (int)((float)this.font.width("EMIS DE:") * 0.55f);
                this.drawScaledString(g, issuer, this.panelX + 308 + labelW + 12, rowY + 15, 0.55f, -1);
                this.boloViewBtns[i].setPosition(this.panelX + 418, rowY + 10);
                this.boloViewBtns[i].visible = this.overlayState == 0;
            } else {
                this.boloViewBtns[i].visible = false;
            }
            ++i;
        }
        return;
    }

    private void renderTabPlateLookup(GuiGraphics g) {
        this.drawCenteredScaledString(g, "\u00a7lRADAR AUTO - CAUTARE DUPA PLACUTA", this.panelX + 260, this.panelY + 12, 0.58f, -7035976);
        int boxX = this.panelX + 60;
        int boxY = this.panelY + 45;
        int boxW = 400;
        int boxH = 220;
        CyberRenderHelper.drawGlassPanel(g, boxX, boxY, boxW, boxH, 286201642, 573784405);
        if (this.foundPlateOwner != null && this.foundPlateVehicle != null) {
            this.drawScaledString(g, "VEHICUL IDENTIFICAT", boxX + 24, boxY + 20, 0.6f, -15681151);
            this.drawScaledString(g, "MODEL: " + this.foundPlateVehicle.model.toUpperCase(), boxX + 24, boxY + 48, 0.55f, -1);
            this.drawScaledString(g, "PLACUTA: " + this.foundPlateVehicle.plate, boxX + 24, boxY + 70, 0.55f, -1);
            int col = this.foundPlateVehicle.status.equalsIgnoreCase("Clean") ? -15681151 : (this.foundPlateVehicle.status.equalsIgnoreCase("Stolen") ? -1096636 : -2525434);
            this.drawScaledString(g, "STATUS: " + this.foundPlateVehicle.status.toUpperCase(), boxX + 24, boxY + 92, 0.55f, col);
            this.drawScaledString(g, "PROPRIETAR: " + this.foundPlateOwner.username.toUpperCase(), boxX + 24, boxY + 114, 0.55f, -12877066);
        } else {
            this.drawCenteredScaledString(g, "INTRODUCETI NUMARUL DE INMATRICULARE", boxX + boxW / 2, boxY + boxH / 2 - 10, 0.52f, -7035976);
            this.drawCenteredScaledString(g, "PENTRU A IDENTIFICA AUTOMOBILUL", boxX + boxW / 2, boxY + boxH / 2 + 2, 0.44f, -10193781);
        }
    }

    private void renderTabCodes(GuiGraphics g) {
        this.drawScaledString(g, "\u00a7lTRANSMISII RADIO & CODURI POLITIE", this.panelX + 10, this.panelY + 8, 0.72f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 10, this.panelY + 20, 240, 290, 286201642, 573784405);
        int startY = this.panelY + 28;
        this.drawScaledString(g, "\u00a7lCODURI DE STATUS:", this.panelX + 18, startY, 0.78f, -12877066);
        this.drawScaledString(g, "\u2022 Cod 1 - Rutina / Discretionar", this.panelX + 18, startY + 16, 0.75f, -1);
        this.drawScaledString(g, "\u2022 Cod 2 - Urgenta medie", this.panelX + 18, startY + 28, 0.75f, -1);
        this.drawScaledString(g, "\u2022 Cod 3 - Urgenta maxima", this.panelX + 18, startY + 40, 0.75f, -1);
        this.drawScaledString(g, "\u2022 Cod 4 - Situatie sub control", this.panelX + 18, startY + 52, 0.75f, -1);
        this.drawScaledString(g, "\u00a7lCODURI 10 (ZECE):", this.panelX + 18, startY + 70, 0.78f, -12877066);
        String[] codes = new String[]{"10-0 Suspect pierdut", "10-20 Locatie", "10-1 Schimba frecventa", "10-29 Ajuns la dest.", "10-2 Permis. depasire", "10-41 Inceput patrula", "10-3 Negativ", "10-42 Sfarsit patrula", "10-4 Afirmativ", "10-50 Accident", "10-8 Solicit coleg", "10-75 In drum spre", "10-9 Repeta", "10-78 Necesit echipaj", "10-11 Focuri de arma", "10-80 Urmarire", "10-15 Fara nr. inmatr.", "10-85 In custodie"};
        for (int i = 0; i < codes.length; ++i) {
            int col = i % 2;
            int row = i / 2;
            int xOffset = col == 0 ? 0 : 118;
            this.drawScaledString(g, "\u2022 " + codes[i], this.panelX + 18 + xOffset, startY + 86 + row * 18, 0.75f, -1);
        }
        this.drawScaledString(g, "\u00a7lSISTEM DE TRIMITERE BK", this.panelX + 260, this.panelY + 8, 0.72f, -7035976);
        CyberRenderHelper.drawGlassPanel(g, this.panelX + 260, this.panelY + 20, 250, 290, 286201642, 573784405);
        g.fill(this.panelX + 275, this.panelY + 122, this.panelX + 495, this.panelY + 123, 858997077);
        this.drawCenteredScaledString(g, "APELURI BACKUP ACTIVE", this.panelX + 385, this.panelY + 130, 1.05f, -13058568);
        List<MdtDatabase.BackupRequest> activeBackups = ClientDatabase.getBackupRequests();
        if (activeBackups.isEmpty()) {
            this.drawCenteredScaledString(g, "Nu exista apeluri active.", this.panelX + 385, this.panelY + 164, 0.62f, -10193781);
        } else {
            for (int i = 0; i < Math.min(3, activeBackups.size()); ++i) {
                String reqText;
                MdtDatabase.BackupRequest req = activeBackups.get(i);
                int rowY = this.panelY + 152 + i * 34;
                CyberRenderHelper.drawGlassPanel(g, this.panelX + 266, rowY, 238, 28, 437196586, 858997077);
                String officer = "\u00a7l" + req.officerName;
                int nameWidth = (int)((float)this.font.width(officer) * 0.62f);
                this.drawScaledString(g, officer, this.panelX + 272, rowY + 10, 0.62f, -1);
                int barX = this.panelX + 272 + nameWidth + 8;
                g.fill(barX, rowY + 4, barX + 1, rowY + 24, 0x33FFFFFF);
                reqText = req.code == 1 ? "BK 1" : (req.code == 2 ? "BK 2" : (req.code == 3 ? "BK 3" : "COD 99"));
                int reqCol = req.code == 1 ? -12877066 : (req.code == 2 ? -2525434 : -1096636);
                this.drawScaledString(g, reqText, barX + 8, rowY + 10, 0.62f, reqCol);
                this.resolveBackupBtns[i].setPosition(this.panelX + 440, rowY + 7);
            }
        }
    }

    private void renderOverlayDialog(GuiGraphics g, int mouseX, int mouseY, float pt) {
        g.fill(0, 0, 640, 360, -872085750);
        int dlgW = 220;
        int dlgH = this.overlayState == 3 || this.overlayState == 4 || this.overlayState == 8 ? 135 : 105;
        int dlgX = (640 - dlgW) / 2;
        int dlgY = (360 - dlgH) / 2;
        CyberRenderHelper.drawGlassPanel(g, dlgX, dlgY, dlgW, dlgH, -267446486, -12877066);
        String title = "ADAUGA INREGISTRARE";
        if (this.overlayState == 1) {
            title = "FAPTA CAZIER";
            this.drawScaledString(g, "Descriere fapta:", dlgX + 14, dlgY + 23, 0.56f, -3418655);
        } else if (this.overlayState == 2) {
            title = "MOTIV URMARIRE";
            this.drawScaledString(g, "Motiv mandat cautare:", dlgX + 14, dlgY + 23, 0.56f, -3418655);
        } else if (this.overlayState == 3) {
            title = "EMITE AMENDA";
            this.drawScaledString(g, "Valoare amenda ($):", dlgX + 14, dlgY + 19, 0.56f, -3418655);
            this.drawScaledString(g, "Motivul amenzii:", dlgX + 14, dlgY + 53, 0.56f, -3418655);
        } else if (this.overlayState == 5) {
            title = "INREGISTRARE CASA";
            this.drawScaledString(g, "Adresa locuinta:", dlgX + 14, dlgY + 23, 0.56f, -3418655);
        } else if (this.overlayState == 7) {
            title = "SCHIMBA GRAD";
            this.drawScaledString(g, "Numar grad (1-10):", dlgX + 14, dlgY + 23, 0.56f, -3418655);
        } else if (this.overlayState == 8) {
            title = "ADAUGA POLITIST";
            this.drawScaledString(g, "Nume cetatean:", dlgX + 14, dlgY + 19, 0.56f, -3418655);
            this.drawScaledString(g, "Grad initial (1-10):", dlgX + 14, dlgY + 53, 0.56f, -3418655);
        }
        this.drawCenteredScaledString(g, title, dlgX + dlgW / 2, dlgY + 7, 0.7f, -13058568);
        this.renderEditBox(g, this.dialogInput1);
        this.dialogInput1.render(g, mouseX, mouseY, pt);
        if (this.overlayState == 3 || this.overlayState == 8) {
            this.renderEditBox(g, this.dialogInput2);
            this.dialogInput2.render(g, mouseX, mouseY, pt);
        }
        this.dialogConfirmBtn.render(g, mouseX, mouseY, pt);
        this.dialogCancelBtn.render(g, mouseX, mouseY, pt);
    }

    private void drawScaledString(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate((float)x, (float)y, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(this.font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawScaledFormattedString(GuiGraphics g, FormattedCharSequence text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate((float)x, (float)y, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(this.font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics g, String text, int x, int y, float scale, int color) {
        int width = (int)((float)this.font.width(text) * scale);
        this.drawScaledString(g, text, x - width / 2, y, scale, color);
    }

    private void renderThinBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics g, float cx, float cy, float radius, int color) {
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = g.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        int i = 0;
        while (true) {
            if (i > steps) {
                tesselator.end();
                RenderSystem.disableBlend();
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                return;
            }
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float px = cx + (float)Math.cos(angle) * radius;
            float py = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, px, py, 0.0f).color(red, green, blue, 0.0f).endVertex();
            ++i;
        }
    }

    private void renderEditBox(GuiGraphics g, EditBox box) {
        if (box != null && box.visible) {
            int bx = box.getX() - 6;
            int by = box.getY() - 4;
            int bw = box.getWidth() + 12;
            int bh = box.getHeight() + 8;
            int borderCol = box.isFocused() ? -12877066 : -13418155;
            int bgCol = box.isFocused() ? -351332566 : -871426262;
            CyberRenderHelper.drawGlassPanel(g, bx, by, bw, bh, bgCol, borderCol);
        }
    }

    private void drawGridAndHUD(GuiGraphics g) {
        g.fillGradient(0, 0, this.width, this.height, -15919573, -16381676);
        int margin = 8;
        this.drawScaledString(g, "CAD // STATUS OPERATIONAL", margin + 10, margin + 10, 0.44f, -15681151);
        int rx = this.width - margin - 150;
        this.drawScaledString(g, "SECURE FREQUENCY: ENCRYPTED", rx, margin + 10, 0.44f, -12877066);
        this.drawScaledString(g, "NODE // LOCALHOST", rx, margin + 18, 0.44f, -7035976);
    }

    public static int lerpColor(int a, int b, float t) {
        int ar = a >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int ab = a & 0xFF;
        int br = b >> 16 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int bb = b & 0xFF;
        return 0xFF000000 | (int)((float)ar + t * (float)(br - ar)) << 16 | (int)((float)ag + t * (float)(bg - ag)) << 8 | (int)((float)ab + t * (float)(bb - ab));
    }

    @Override
    public void removed() {
        super.removed();
        if (MdtClient.advancedOpening) {
            MdtClient.advancedOpening = false;
        } else {
            MdtClient.act("close");
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void tick() {
        super.tick();
        ++this.ticks;
        this.searchBox.tick();
        this.unitNameBox.tick();
        this.plateSearchBox.tick();
        if (this.officerSearchBox != null) {
            this.officerSearchBox.tick();
        }
        if (this.adminRankNameInput != null) {
            this.adminRankNameInput.tick();
        }
        if (this.adminPromoteCmdInput != null) {
            this.adminPromoteCmdInput.tick();
        }
        if (this.adminDemoteCmdInput != null) {
            this.adminDemoteCmdInput.tick();
        }
        this.dialogInput1.tick();
        this.dialogInput2.tick();
        MdtDatabase.Citizen citizen = this.getSelectedCitizen();
        if (citizen != null && this.currentTab == 0 && this.overlayState == 0) {
            int propSize;
            int maxProp;
            int vehSize;
            int maxVeh;
            int fineSize;
            int maxFine;
            int recSize = citizen.records.size();
            int maxRec = Math.max(0, recSize - 1);
            if (this.recordScroll > maxRec) {
                this.recordScroll = maxRec;
            }
            if (this.fineScroll > (maxFine = Math.max(0, (fineSize = citizen.fines.size()) - 1))) {
                this.fineScroll = maxFine;
            }
            if (this.vehicleScroll > (maxVeh = Math.max(0, (vehSize = citizen.vehicles.size()) - 6))) {
                this.vehicleScroll = maxVeh;
            }
            if (this.propertyScroll > (maxProp = Math.max(0, (propSize = citizen.properties.size()) - 6))) {
                this.propertyScroll = maxProp;
            }
            for (int i = 0; i < 6; ++i) {
                boolean hasFine;
                boolean hasRec;
                int recIndex = this.recordScroll + i;
                boolean bl = hasRec = recIndex < recSize;
                if (hasRec) {
                    MdtDatabase.RecordEntry r = citizen.records.get(recIndex);
                    boolean isIssuer = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getUUID().equals(r.issuerUuid);
                    boolean isChestor = Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasPermissions(3);
                    this.recordDeleteBtns[i].active = this.isOfficer && (isIssuer || isChestor);
                } else {
                    this.recordDeleteBtns[i].active = false;
                }
                int fineIndex = this.fineScroll + i;
                boolean bl2 = hasFine = fineIndex < fineSize;
                if (hasFine) {
                    MdtDatabase.Fine f = citizen.fines.get(fineIndex);
                    boolean isIssuer = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getUUID().equals(f.issuerUuid);
                    boolean isChestor = Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasPermissions(3);
                    this.finePayBtns[i].active = this.isOfficer && !f.paid && (isIssuer || isChestor);
                    this.fineDeleteBtns[i].active = this.isOfficer && (isIssuer || isChestor);
                } else {
                    this.finePayBtns[i].active = false;
                    this.fineDeleteBtns[i].active = false;
                }
                int propIndex = this.propertyScroll + i;
                this.propertyDeleteBtns[i].active = this.isOfficer && propIndex < propSize;
            }
        }
    }

    private float getUniformScale() {
        return Math.min((float)this.width / 640.0f, (float)this.height / 360.0f);
    }

    private float getOffsetX() {
        return ((float)this.width - 640.0f * this.getUniformScale()) / 2.0f;
    }

    private float getOffsetY() {
        return ((float)this.height - 360.0f * this.getUniformScale()) / 2.0f;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = this.getUniformScale();
        double virtualX = (mouseX - (double)this.getOffsetX()) / (double)scale;
        double virtualY = (mouseY - (double)this.getOffsetY()) / (double)scale;
        return super.mouseClicked(virtualX, virtualY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        float scale = this.getUniformScale();
        double virtualX = (mouseX - (double)this.getOffsetX()) / (double)scale;
        double virtualY = (mouseY - (double)this.getOffsetY()) / (double)scale;
        return super.mouseReleased(virtualX, virtualY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        float scale = this.getUniformScale();
        double virtualX = (mouseX - (double)this.getOffsetX()) / (double)scale;
        double virtualY = (mouseY - (double)this.getOffsetY()) / (double)scale;
        return super.mouseDragged(virtualX, virtualY, button, dragX / (double)scale, dragY / (double)scale);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean editBoxFocused;
        if (keyCode == 256 && this.overlayState > 0) {
            this.overlayState = 0;
            this.updateWidgetVisibility();
            return true;
        }
        boolean bl = editBoxFocused = this.searchBox.isFocused() || this.unitNameBox.isFocused() || this.plateSearchBox.isFocused() || this.officerSearchBox != null && this.officerSearchBox.isFocused() || this.adminRankNameInput != null && this.adminRankNameInput.isFocused() || this.adminPromoteCmdInput != null && this.adminPromoteCmdInput.isFocused() || this.adminDemoteCmdInput != null && this.adminDemoteCmdInput.isFocused() || this.dialogInput1 != null && this.dialogInput1.isFocused() || this.dialogInput2 != null && this.dialogInput2.isFocused();
        if (editBoxFocused && keyCode != 256) {
            if (this.minecraft != null && this.minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey((int)keyCode, (int)scanCode))) {
                if (this.getFocused() != null) {
                    this.getFocused().keyPressed(keyCode, scanCode, modifiers);
                }
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.overlayState > 0) {
            return true;
        }
        float scale = this.getUniformScale();
        double virtualX = (mouseX - (double)this.getOffsetX()) / (double)scale;
        double virtualY = (mouseY - (double)this.getOffsetY()) / (double)scale;
        if (this.currentTab == 0 && this.getSelectedCitizen() != null && virtualX >= (double)(this.panelX + 136) && virtualX <= (double)(this.panelX + 510) && virtualY >= (double)(this.panelY + 40) && virtualY <= (double)(this.panelY + 260)) {
            int scrollAmt = (int)(-Math.signum(delta)) * Math.max(1, (int)Math.abs(delta));
            if (this.currentSubTab == 0) {
                this.scrollRecords(scrollAmt);
            } else if (this.currentSubTab == 1) {
                this.scrollFines(scrollAmt);
            } else if (this.currentSubTab == 2) {
                this.scrollVehicles(scrollAmt);
            } else if (this.currentSubTab == 3) {
                this.scrollProperties(scrollAmt);
            }
            return true;
        }
        if (this.currentTab == 5 && virtualX >= (double)(this.panelX + 1) && virtualX <= (double)(this.panelX + 135) && virtualY >= (double)(this.panelY + 40) && virtualY <= (double)(this.panelY + 260)) {
            int scrollAmt = (int)(-Math.signum(delta)) * Math.max(1, (int)Math.abs(delta));
            this.scrollOfficers(scrollAmt);
            return true;
        }
        return super.mouseScrolled(virtualX, virtualY, delta);
    }

    public void mouseMoved(double mouseX, double mouseY) {
        float scale = this.getUniformScale();
        double virtualX = (mouseX - (double)this.getOffsetX()) / (double)scale;
        double virtualY = (mouseY - (double)this.getOffsetY()) / (double)scale;
        super.mouseMoved(virtualX, virtualY);
    }

    private static class TextCacheKey {
        private final int type;
        private final Object id;
        private final int index;
        private final int width;
        private final int hash;

        public TextCacheKey(int type, Object id, int index, int width) {
            this.type = type;
            this.id = id;
            this.index = index;
            this.width = width;
            this.hash = Objects.hash(type, id, index, width);
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof TextCacheKey)) {
                return false;
            }
            TextCacheKey that = (TextCacheKey)o;
            return this.type == that.type && this.index == that.index && this.width == that.width && Objects.equals(this.id, that.id);
        }

        public int hashCode() {
            return this.hash;
        }
    }
}
