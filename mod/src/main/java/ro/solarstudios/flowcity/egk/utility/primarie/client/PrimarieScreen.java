package ro.solarstudios.flowcity.egk.utility.primarie.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;
import ro.solarstudios.flowcity.mdt.flow.MdtDatabase;
import ro.solarstudios.flowcity.mdt.flow.ClientDatabase;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.primarie.PrimarieDatabase;
import ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_AddFirmPacket;
import ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_ModifyFirmPacket;
import ro.solarstudios.flowcity.egk.utility.primarie.network.C2S_UpdateConfigPacket;

public class PrimarieScreen
extends Screen {
    private static final Gson GSON = new Gson();
    private static final Type FIRM_LIST_TYPE = new TypeToken<List<PrimarieDatabase.Firma>>(){}.getType();
    private static final Type CONFIG_MAP_TYPE = new TypeToken<Map<String, String>>(){}.getType();
    private static final ResourceLocation ICON_LOGO = new ResourceLocation("flowcitycore", "textures/egk_icons/flowcity_logo.png");
    private static final ResourceLocation ICON_GPS = new ResourceLocation("flowcitycore", "textures/egk_icons/gps_pin.png");
    private static final ResourceLocation ICON_SHIELD = new ResourceLocation("flowcitycore", "textures/egk_icons/shield.png");
    private static final ResourceLocation ICON_TRASH = new ResourceLocation("flowcitycore", "textures/egk_icons/trash_can.png");
    private static final ResourceLocation ICON_CASH = new ResourceLocation("flowcitycore", "textures/egk_icons/cash.png");
    private static final ResourceLocation ICON_LIST = new ResourceLocation("flowcitycore", "textures/egk_icons/list.png");
    private static final ResourceLocation ICON_SETTINGS = new ResourceLocation("flowcitycore", "textures/egk_icons/settings.png");
    private static final ResourceLocation ICON_STATUS = new ResourceLocation("flowcitycore", "textures/egk_icons/verified_badge.png");
    private static final ResourceLocation ICON_CLIPBOARD = new ResourceLocation("flowcitycore", "textures/egk_icons/clipboard.png");
    private static final ResourceLocation ICON_SEDAN = new ResourceLocation("flowcitycore", "textures/egk_icons/sedan.png");
    private Map<String, String> config;
    private List<PrimarieDatabase.Firma> firms;
    private final boolean isAdmin;
    private List<Integer> allowedFirms;
    private int panelX;
    private int panelY;
    private final int panelW = 520;
    private final int panelH = 320;
    private int currentTab = 0;
    private boolean showAddFirmDialog = false;
    private EditBox fNameInput;
    private EditBox fTypeInput;
    private EditBox fOwnerInput;
    private EditBox fXInput;
    private EditBox fYInput;
    private EditBox fZInput;
    private Button saveFirmBtn;
    private Button cancelFirmBtn;
    private PrimarieDatabase.Firma selectedFirmForActions = null;
    private int activeActionTab = 0;
    private EditBox editNameInput;
    private EditBox editTypeInput;
    private EditBox editOwnerInput;
    private Button saveEditBtn;
    private EditBox addMemberNameInput;
    private EditBox citizenSearchInput;
    private Button citizenSearchBtn;
    private String lastSearchedName = "";
    private MdtDatabase.Citizen foundCitizen = null;
    private EditBox newPollQuestionInput;
    private Button createPollBtn;
    private Button deletePollBtn;
    private Button voteYesBtn;
    private Button voteNoBtn;
    private EditBox announcementInput;
    private Button saveAnnounceBtn;
    private EditBox cmdTemplateInput;
    private Button saveCmdBtn;
    private EditBox cmdAdminTemplateInput;
    private Button saveAdminCmdBtn;
    private Button increaseTaxBtn;
    private Button decreaseTaxBtn;
    private Button increasePriceBtn;
    private Button decreasePriceBtn;
    private List<String> cachedAnnouncementLines = new ArrayList<String>();

    public PrimarieScreen(String configJson, String firmsJson, boolean isAdmin, List<Integer> allowedFirms) {
        super((Component)Component.literal((String)"Tableta de Primarie"));
        this.isAdmin = isAdmin;
        this.allowedFirms = allowedFirms != null ? allowedFirms : new ArrayList();
        this.updateData(configJson, firmsJson);
    }

    public void updateAllowedFirms(List<Integer> allowedFirms) {
        this.allowedFirms = allowedFirms != null ? allowedFirms : new ArrayList();
    }

    public void updateData(String configJson, String firmsJson) {
        int selectedId = this.selectedFirmForActions != null ? this.selectedFirmForActions.id : -1;
        try {
            this.config = (Map)GSON.fromJson(configJson, CONFIG_MAP_TYPE);
            this.firms = (List)GSON.fromJson(firmsJson, FIRM_LIST_TYPE);
            if (this.config == null) {
                this.config = new HashMap<String, String>();
            }
            if (this.firms == null) {
                this.firms = new ArrayList<PrimarieDatabase.Firma>();
            }
        }
        catch (Exception e) {
            this.config = new HashMap<String, String>();
            this.firms = new ArrayList<PrimarieDatabase.Firma>();
        }
        if (selectedId != -1) {
            this.selectedFirmForActions = this.firms.stream().filter(f -> f.id == selectedId).findFirst().orElse(null);
        }
        String ann = this.config.getOrDefault("mayor_announcement", "Bine ati venit in oras! Respectati regulamentul local.");
        this.cachedAnnouncementLines = this.splitTextToLines(ann, 50);
        if (Minecraft.getInstance().screen == this) {
            this.init(Minecraft.getInstance(), this.width, this.height);
        }
    }

    private void fillRounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, color);
        g.fill(x + 2, y, x + w - 2, y + 2, color);
        g.fill(x + 2, y + h - 2, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private void renderRoundedOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    protected void init() {
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        this.clearWidgets();
        this.addRenderableWidget(new CustomSidebarButton(this.panelX + 7, this.panelY + 60, 60, 20, (Component)Component.literal((String)"Status"), ICON_STATUS, b -> this.selectTab(0), 0));
        this.addRenderableWidget(new CustomSidebarButton(this.panelX + 7, this.panelY + 85, 60, 20, (Component)Component.literal((String)"Firme"), ICON_LIST, b -> this.selectTab(1), 1));
        if (this.isAdmin) {
            this.addRenderableWidget(new CustomSidebarButton(this.panelX + 7, this.panelY + 110, 60, 20, (Component)Component.literal((String)"Setari"), ICON_SETTINGS, b -> this.selectTab(2), 2));
        }
        this.addRenderableWidget(new CustomSidebarButton(this.panelX + 7, this.panelY + 135, 60, 20, (Component)Component.literal((String)"Cautare"), ICON_GPS, b -> this.selectTab(3), 3));
        this.addRenderableWidget(new CustomSidebarButton(this.panelX + 7, this.panelY + 160, 60, 20, (Component)Component.literal((String)"Voturi"), ICON_CLIPBOARD, b -> this.selectTab(4), 4));
        int dialogX = this.panelX + 140;
        int dialogY = this.panelY + 50;
        this.fNameInput = new EditBox(this.font, dialogX, dialogY + 38, 240, 16, (Component)Component.literal((String)"Nume Firma"));
        this.fNameInput.setMaxLength(32);
        this.fNameInput.setValue("");
        this.fNameInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fNameInput);
        this.fTypeInput = new EditBox(this.font, dialogX, dialogY + 72, 240, 16, (Component)Component.literal((String)"Tip Firma"));
        this.fTypeInput.setMaxLength(24);
        this.fTypeInput.setValue("Magazin");
        this.fTypeInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fTypeInput);
        this.fOwnerInput = new EditBox(this.font, dialogX, dialogY + 106, 240, 16, (Component)Component.literal((String)"Proprietar"));
        this.fOwnerInput.setMaxLength(16);
        this.fOwnerInput.setValue("");
        this.fOwnerInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fOwnerInput);
        this.fXInput = new EditBox(this.font, dialogX, dialogY + 140, 70, 16, (Component)Component.literal((String)"X"));
        this.fXInput.setValue("0");
        this.fXInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fXInput);
        this.fYInput = new EditBox(this.font, dialogX + 85, dialogY + 140, 70, 16, (Component)Component.literal((String)"Y"));
        this.fYInput.setValue("64");
        this.fYInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fYInput);
        this.fZInput = new EditBox(this.font, dialogX + 170, dialogY + 140, 70, 16, (Component)Component.literal((String)"Z"));
        this.fZInput.setValue("0");
        this.fZInput.setVisible(this.currentTab == 1 && this.showAddFirmDialog);
        this.addRenderableWidget(this.fZInput);
        this.saveFirmBtn = new CustomActionButton(this.panelX + 160, dialogY + 170, 90, 18, (Component)Component.literal((String)"Inregistreaza"), b -> this.saveNewFirm());
        this.saveFirmBtn.visible = this.currentTab == 1 && this.showAddFirmDialog;
        this.addRenderableWidget(this.saveFirmBtn);
        this.cancelFirmBtn = new CustomActionButton(this.panelX + 270, dialogY + 170, 90, 18, (Component)Component.literal((String)"Renunta"), b -> this.toggleAddFirmDialog(false));
        this.cancelFirmBtn.visible = this.currentTab == 1 && this.showAddFirmDialog;
        this.addRenderableWidget(this.cancelFirmBtn);
        CustomActionButton addFirmTriggerBtn = new CustomActionButton(this.panelX + 410, this.panelY + 30, 100, 16, (Component)Component.literal((String)"Adauga Firma"), b -> this.toggleAddFirmDialog(true));
        addFirmTriggerBtn.visible = this.currentTab == 1 && this.isAdmin && !this.showAddFirmDialog && this.selectedFirmForActions == null;
        this.addRenderableWidget(addFirmTriggerBtn);
        if (this.currentTab == 1 && !this.showAddFirmDialog && this.selectedFirmForActions != null) {
            int leftBtnX = this.panelX + 80;
            if (this.isAdmin) {
                CustomActionButton editOptionBtn = new CustomActionButton(leftBtnX, this.panelY + 60, 75, 18, (Component)Component.literal((String)"Editeaza"), b -> this.setActionTab(1));
                CustomActionButton activeOptionBtn = new CustomActionButton(leftBtnX, this.panelY + 85, 75, 18, (Component)Component.literal((String)(this.selectedFirmForActions.status.equals("ACTIVE") ? "Suspenda" : "Activeaza")), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "TOGGLE_STATUS", "")));
                this.addRenderableWidget(editOptionBtn);
                this.addRenderableWidget(activeOptionBtn);
            }
            CustomActionButton memberOptionBtn = new CustomActionButton(leftBtnX, this.panelY + 110, 75, 18, (Component)Component.literal((String)"Membri"), b -> this.setActionTab(2));
            CustomActionButton backOptionBtn = new CustomActionButton(leftBtnX, this.panelY + 135, 75, 18, (Component)Component.literal((String)"Inapoi"), b -> {
                this.selectedFirmForActions = null;
                this.init();
            });
            this.addRenderableWidget(memberOptionBtn);
            this.addRenderableWidget(backOptionBtn);
            int editX = this.panelX + 240;
            this.editNameInput = new EditBox(this.font, editX, this.panelY + 60, 180, 16, (Component)Component.literal((String)"Nume Nou"));
            this.editNameInput.setMaxLength(32);
            this.editNameInput.setValue(this.selectedFirmForActions.nume);
            this.editNameInput.setVisible(this.activeActionTab == 1);
            this.addRenderableWidget(this.editNameInput);
            this.editTypeInput = new EditBox(this.font, editX, this.panelY + 90, 180, 16, (Component)Component.literal((String)"Tip Nou"));
            this.editTypeInput.setMaxLength(24);
            this.editTypeInput.setValue(this.selectedFirmForActions.tip);
            this.editTypeInput.setVisible(this.activeActionTab == 1);
            this.addRenderableWidget(this.editTypeInput);
            this.editOwnerInput = new EditBox(this.font, editX, this.panelY + 120, 180, 16, (Component)Component.literal((String)"Owner Nou"));
            this.editOwnerInput.setMaxLength(16);
            this.editOwnerInput.setValue(this.selectedFirmForActions.proprietarNume);
            this.editOwnerInput.setVisible(this.activeActionTab == 1);
            this.addRenderableWidget(this.editOwnerInput);
            this.saveEditBtn = new CustomActionButton(editX, this.panelY + 150, 70, 18, (Component)Component.literal((String)"Salveaza"), b -> {
                String newName = this.editNameInput.getValue().trim();
                String newType = this.editTypeInput.getValue().trim();
                String newOwner = this.editOwnerInput.getValue().trim();
                if (!newName.isEmpty() && !newOwner.isEmpty()) {
                    EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "EDIT_DETAILS", newName + ";" + newType + ";" + newOwner));
                    this.selectedFirmForActions = null;
                    this.activeActionTab = 0;
                    this.init();
                }
            });
            this.saveEditBtn.visible = this.activeActionTab == 1;
            this.addRenderableWidget(this.saveEditBtn);
            if (this.activeActionTab == 2) {
                int startY = this.panelY + 58;
                for (int i = 0; i < Math.min(this.selectedFirmForActions.membri.size(), 5); ++i) {
                    String entry = this.selectedFirmForActions.membri.get(i);
                    String[] parts = entry.split(";");
                    String uuid = parts[0];
                    String name = parts.length > 1 ? parts[1] : "Necunoscut";
                    String role = parts.length > 2 ? parts[2] : "Membru";
                    boolean isLeader = "co lider afacere".equals(role);
                    String nextRole = isLeader ? "Membru" : "co lider afacere";
                    int rowY = startY + i * 22;
                    CustomActionButton setLiderBtn = new CustomActionButton(this.panelX + 360, rowY + 1, 35, 14, (Component)Component.literal((String)"Lider"), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "SET_OWNER", uuid + ";" + name)));
                    this.addRenderableWidget(setLiderBtn);
                    CustomActionButton promBtn = new CustomActionButton(this.panelX + 400, rowY + 1, 75, 14, (Component)Component.literal((String)(isLeader ? "Retrogradeaza" : "Promoveaza")), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "SET_MEMBER_ROLE", uuid + ";" + nextRole)));
                    this.addRenderableWidget(promBtn);
                    CustomActionButton delBtn = new CustomActionButton(this.panelX + 480, rowY + 1, 14, 14, ICON_TRASH, b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "REMOVE_MEMBER", uuid)));
                    this.addRenderableWidget(delBtn);
                }
                int cmdY = this.panelY + 185;
                this.cmdTemplateInput = new EditBox(this.font, this.panelX + 172, cmdY + 1, 245, 16, (Component)Component.literal((String)"Comanda Membru"));
                this.cmdTemplateInput.setMaxLength(128);
                this.cmdTemplateInput.setValue(this.selectedFirmForActions.comandaMembri != null ? this.selectedFirmForActions.comandaMembri : "/orga addmember %player% %firm%");
                this.addRenderableWidget(this.cmdTemplateInput);
                CustomActionButton saveCmdMemberTabBtn = new CustomActionButton(this.panelX + 427, cmdY, 80, 18, (Component)Component.literal((String)"Salveaza"), b -> {
                    String cmdVal = this.cmdTemplateInput.getValue().trim();
                    if (!cmdVal.isEmpty()) {
                        EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "UPDATE_COMMAND", cmdVal));
                    }
                });
                this.addRenderableWidget(saveCmdMemberTabBtn);
                int inputX = this.panelX + 172;
                int inputY = this.panelY + 230;
                this.addMemberNameInput = new EditBox(this.font, inputX, inputY, 165, 16, (Component)Component.literal((String)"Nume Jucator"));
                this.addMemberNameInput.setMaxLength(16);
                this.addMemberNameInput.setValue("");
                this.addRenderableWidget(this.addMemberNameInput);
                CustomActionButton addRegularBtn = new CustomActionButton(this.panelX + 342, inputY - 1, 80, 18, (Component)Component.literal((String)"Adauga"), b -> {
                    String target = this.addMemberNameInput.getValue().trim();
                    if (!target.isEmpty()) {
                        EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "ADD_MEMBER", target + ";Membru"));
                        this.addMemberNameInput.setValue("");
                    }
                });
                this.addRenderableWidget(addRegularBtn);
                CustomActionButton addLeaderBtn = new CustomActionButton(this.panelX + 427, inputY - 1, 80, 18, (Component)Component.literal((String)"Co-Lider"), b -> {
                    String target = this.addMemberNameInput.getValue().trim();
                    if (!target.isEmpty()) {
                        EgkNet.sendToServer(new C2S_ModifyFirmPacket(this.selectedFirmForActions.id, "ADD_MEMBER", target + ";co lider afacere"));
                        this.addMemberNameInput.setValue("");
                    }
                });
                this.addRenderableWidget(addLeaderBtn);
            }
        }
        if (this.currentTab == 1 && !this.showAddFirmDialog && this.selectedFirmForActions == null) {
            int startX = this.panelX + 80;
            int startY = this.panelY + 62;
            for (int i = 0; i < Math.min(this.firms.size(), 7); ++i) {
                boolean canManage;
                PrimarieDatabase.Firma f = this.firms.get(i);
                int rowY = startY + i * 35;
                if (this.isAdmin) {
                    this.addRenderableWidget(new CustomActionButton(this.panelX + 435, rowY + 6, 16, 16, ICON_GPS, b -> this.triggerGps(f)));
                    this.addRenderableWidget(new CustomActionButton(this.panelX + 458, rowY + 6, 16, 16, ICON_SETTINGS, b -> {
                        this.selectedFirmForActions = f;
                        this.activeActionTab = 0;
                        this.init();
                    }));
                    this.addRenderableWidget(new CustomActionButton(this.panelX + 481, rowY + 6, 16, 16, ICON_TRASH, b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(f.id, "DELETE", ""))));
                    continue;
                }
                boolean bl = canManage = this.allowedFirms != null && this.allowedFirms.contains(f.id);
                if (canManage) {
                    this.addRenderableWidget(new CustomActionButton(this.panelX + 458, rowY + 6, 16, 16, ICON_GPS, b -> this.triggerGps(f)));
                    this.addRenderableWidget(new CustomActionButton(this.panelX + 481, rowY + 6, 16, 16, ICON_SETTINGS, b -> {
                        this.selectedFirmForActions = f;
                        this.activeActionTab = 2;
                        this.init();
                    }));
                    continue;
                }
                this.addRenderableWidget(new CustomActionButton(this.panelX + 481, rowY + 6, 16, 16, ICON_GPS, b -> this.triggerGps(f)));
            }
        }
        if (this.currentTab == 2 && this.isAdmin) {
            int btnY1 = this.panelY + 48;
            int btnY2 = this.panelY + 73;
            this.increaseTaxBtn = new CustomActionButton(this.panelX + 260, btnY1, 16, 16, (Component)Component.literal((String)"+"), b -> this.adjustTax(1));
            this.decreaseTaxBtn = new CustomActionButton(this.panelX + 280, btnY1, 16, 16, (Component)Component.literal((String)"-"), b -> this.adjustTax(-1));
            this.increasePriceBtn = new CustomActionButton(this.panelX + 260, btnY2, 16, 16, (Component)Component.literal((String)"+"), b -> this.adjustLicense(50));
            this.decreasePriceBtn = new CustomActionButton(this.panelX + 280, btnY2, 16, 16, (Component)Component.literal((String)"-"), b -> this.adjustLicense(-50));
            this.addRenderableWidget(this.increaseTaxBtn);
            this.addRenderableWidget(this.decreaseTaxBtn);
            this.addRenderableWidget(this.increasePriceBtn);
            this.addRenderableWidget(this.decreasePriceBtn);
            this.cmdTemplateInput = new EditBox(this.font, this.panelX + 80, this.panelY + 132, 420, 16, (Component)Component.literal((String)"Comanda Membru"));
            this.cmdTemplateInput.setMaxLength(128);
            this.cmdTemplateInput.setValue(this.config.getOrDefault("member_add_command", "/orga addmember %player% %firm%"));
            this.addRenderableWidget(this.cmdTemplateInput);
            this.saveCmdBtn = new CustomActionButton(this.panelX + 400, this.panelY + 152, 100, 14, (Component)Component.literal((String)"Salvare Comanda"), b -> {
                String cmdVal = this.cmdTemplateInput.getValue().trim();
                if (!cmdVal.isEmpty()) {
                    EgkNet.sendToServer(new C2S_UpdateConfigPacket("member_add_command", cmdVal));
                }
            });
            this.addRenderableWidget(this.saveCmdBtn);
            this.cmdAdminTemplateInput = new EditBox(this.font, this.panelX + 80, this.panelY + 187, 420, 16, (Component)Component.literal((String)"Comanda Co-Lider"));
            this.cmdAdminTemplateInput.setMaxLength(128);
            this.cmdAdminTemplateInput.setValue(this.config.getOrDefault("member_admin_command", "/orga addleader %player% %firm%"));
            this.addRenderableWidget(this.cmdAdminTemplateInput);
            this.saveAdminCmdBtn = new CustomActionButton(this.panelX + 400, this.panelY + 207, 100, 14, (Component)Component.literal((String)"Salvare Comanda"), b -> {
                String cmdVal = this.cmdAdminTemplateInput.getValue().trim();
                if (!cmdVal.isEmpty()) {
                    EgkNet.sendToServer(new C2S_UpdateConfigPacket("member_admin_command", cmdVal));
                }
            });
            this.addRenderableWidget(this.saveAdminCmdBtn);
            int annX = this.panelX + 80;
            int annY = this.panelY + 242;
            this.announcementInput = new EditBox(this.font, annX, annY, 320, 16, (Component)Component.literal((String)"Anunt Primar"));
            this.announcementInput.setMaxLength(128);
            this.announcementInput.setValue(this.config.getOrDefault("mayor_announcement", "Bine ati venit in oras!"));
            this.addRenderableWidget(this.announcementInput);
            this.saveAnnounceBtn = new CustomActionButton(this.panelX + 410, annY - 1, 90, 18, (Component)Component.literal((String)"Salvare Anunt"), b -> {
                String val = this.announcementInput.getValue().trim();
                if (!val.isEmpty()) {
                    EgkNet.sendToServer(new C2S_UpdateConfigPacket("mayor_announcement", val));
                }
            });
            this.addRenderableWidget(this.saveAnnounceBtn);
        }
        if (this.currentTab == 3) {
            this.citizenSearchInput = new EditBox(this.font, this.panelX + 80, this.panelY + 50, 180, 16, (Component)Component.literal((String)"Cauta Cetatean..."));
            this.citizenSearchInput.setMaxLength(16);
            this.citizenSearchInput.setValue(this.lastSearchedName);
            this.addRenderableWidget(this.citizenSearchInput);
            this.citizenSearchBtn = new CustomActionButton(this.panelX + 265, this.panelY + 49, 60, 18, (Component)Component.literal((String)"Cauta"), b -> this.triggerCitizenSearch());
            this.addRenderableWidget(this.citizenSearchBtn);
        }
        if (this.currentTab == 4) {
            boolean alreadyVoted = false;
            if (Minecraft.getInstance().player != null) {
                String votersJson = this.config.getOrDefault("poll_voters", "[]");
                try {
                    List voters = (List)GSON.fromJson(votersJson, new TypeToken<List<String>>(){}.getType());
                    if (voters != null && voters.contains(Minecraft.getInstance().player.getUUID().toString())) {
                        alreadyVoted = true;
                    }
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
            String pollQ = this.config.getOrDefault("poll_question", "");
            if (!alreadyVoted && !pollQ.isEmpty()) {
                this.voteYesBtn = new CustomActionButton(this.panelX + 120, this.panelY + 115, 90, 18, (Component)Component.literal((String)"Voteaza DA"), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(0, "VOTE_POLL", "YES")));
                this.voteNoBtn = new CustomActionButton(this.panelX + 230, this.panelY + 115, 90, 18, (Component)Component.literal((String)"Voteaza NU"), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(0, "VOTE_POLL", "NO")));
                this.addRenderableWidget(this.voteYesBtn);
                this.addRenderableWidget(this.voteNoBtn);
            }
            if (this.isAdmin) {
                if (!pollQ.isEmpty()) {
                    this.deletePollBtn = new CustomActionButton(this.panelX + 200, this.panelY + 250, 100, 18, (Component)Component.literal((String)"Sterge Vot"), b -> EgkNet.sendToServer(new C2S_ModifyFirmPacket(0, "DELETE_POLL", "")));
                    this.addRenderableWidget(this.deletePollBtn);
                }
                this.newPollQuestionInput = new EditBox(this.font, this.panelX + 90, this.panelY + 225, 320, 16, (Component)Component.literal((String)"Intrebare Referendum"));
                this.newPollQuestionInput.setMaxLength(64);
                this.newPollQuestionInput.setValue("");
                this.addRenderableWidget(this.newPollQuestionInput);
                this.createPollBtn = new CustomActionButton(this.panelX + 90, this.panelY + 250, 100, 18, (Component)Component.literal((String)"Creeaza Vot"), b -> {
                    String q = this.newPollQuestionInput.getValue().trim();
                    if (!q.isEmpty()) {
                        EgkNet.sendToServer(new C2S_ModifyFirmPacket(0, "CREATE_POLL", q));
                        this.newPollQuestionInput.setValue("");
                    }
                });
                this.addRenderableWidget(this.createPollBtn);
            }
        }
    }

    /** Raspunsurile MDT (cautare / dosar) au ajuns: refacem rezultatul. */
    public void citizenDataChanged() {
        if (this.lastSearchedName == null || this.lastSearchedName.isEmpty()) return;
        String query = this.lastSearchedName.toLowerCase();
        MdtDatabase.Citizen best = null;
        for (MdtDatabase.Citizen c : ClientDatabase.getCitizens().values()) {
            if (!c.username.toLowerCase().contains(query)) continue;
            if (best == null || c.username.equalsIgnoreCase(query)) best = c;
        }
        if (best != null && !best.detailed && (this.foundCitizen == null || !best.uuid.equals(this.foundCitizen.uuid))) {
            ro.solarstudios.flowcity.mdt.MdtClient.act("select", "u", best.uuid.toString());
        }
        this.foundCitizen = best;
        this.init();
    }

    private void triggerCitizenSearch() {
        this.lastSearchedName = this.citizenSearchInput.getValue().trim();
        this.foundCitizen = null;
        // datele vin din MDT-ul FlowCity (primarul trebuie sa aiba acces MDT)
        if (!this.lastSearchedName.isEmpty()) ro.solarstudios.flowcity.mdt.MdtClient.act("find", "q", this.lastSearchedName);
        if (!this.lastSearchedName.isEmpty()) {
            String query = this.lastSearchedName.toLowerCase();
            for (MdtDatabase.Citizen c : ClientDatabase.getCitizens().values()) {
                if (!c.username.toLowerCase().equals(query) && !c.username.toLowerCase().contains(query)) continue;
                this.foundCitizen = c;
                break;
            }
        }
        this.init();
    }

    private void setActionTab(int tab) {
        this.activeActionTab = tab;
        this.init();
    }

    private void selectTab(int tab) {
        this.currentTab = tab;
        this.showAddFirmDialog = false;
        this.selectedFirmForActions = null;
        this.init();
    }

    private void toggleAddFirmDialog(boolean show) {
        this.showAddFirmDialog = show;
        if (show && Minecraft.getInstance().player != null) {
            this.fXInput.setValue(String.valueOf((int)Minecraft.getInstance().player.getX()));
            this.fYInput.setValue(String.valueOf((int)Minecraft.getInstance().player.getY()));
            this.fZInput.setValue(String.valueOf((int)Minecraft.getInstance().player.getZ()));
        }
        this.init();
    }

    private void saveNewFirm() {
        String name = this.fNameInput.getValue().trim();
        String type = this.fTypeInput.getValue().trim();
        String owner = this.fOwnerInput.getValue().trim();
        double x = Double.parseDouble(this.fXInput.getValue().trim());
        double y = Double.parseDouble(this.fYInput.getValue().trim());
        double z = Double.parseDouble(this.fZInput.getValue().trim());
        if (!name.isEmpty() && !owner.isEmpty()) {
            EgkNet.sendToServer(new C2S_AddFirmPacket(name, type, owner, x, y, z));
            this.toggleAddFirmDialog(false);
        }
    }

    private void triggerGps(PrimarieDatabase.Firma f) {
        ClientAccess.setGPSWaypoint(new S2C_SyncWaypointsPacket.WaypointEntry(-2000 - f.id, f.nume, f.x, f.y, f.z, 15));
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Rutele GPS configurate catre sediul '" + f.nume + "'!")));
        }
        this.onClose();
    }

    private void adjustTax(int amount) {
        int currentTax = Integer.parseInt(this.config.getOrDefault("tax_rate", "5"));
        int newTax = Math.max(1, Math.min(20, currentTax + amount));
        EgkNet.sendToServer(new C2S_UpdateConfigPacket("tax_rate", String.valueOf(newTax)));
    }

    private void adjustLicense(int amount) {
        int currentPrice = Integer.parseInt(this.config.getOrDefault("license_price", "250"));
        int newPrice = Math.max(100, Math.min(1000, currentPrice + amount));
        EgkNet.sendToServer(new C2S_UpdateConfigPacket("license_price", String.valueOf(newPrice)));
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        g.fillGradient(0, 0, this.width, this.height, -300016821, -301857257);
        this.fillRounded(g, this.panelX - 8, this.panelY - 8, 536, 336, -14800581);
        this.fillRounded(g, this.panelX, this.panelY, 520, 320, -16052455);
        this.fillRounded(g, this.panelX + 4, this.panelY + 4, 66, 312, 1426195991);
        this.renderRoundedOutline(g, this.panelX + 4, this.panelY + 4, 66, 312, 0x1AFFFFFF);
        g.blit(ICON_LOGO, this.panelX + 8, this.panelY + 8, 0.0f, 0.0f, 20, 20, 20, 20);
        g.drawString(this.font, "FlowCity RP", this.panelX + 32, this.panelY + 14, -680437, false);
        g.fill(this.panelX + 71, this.panelY + 28, this.panelX + 520, this.panelY + 29, 0x1AFFFFFF);
        g.drawString(this.font, "Primaria Municipiului FlowCity", this.panelX + 80, this.panelY + 11, -1, false);
        g.fill(this.panelX + 438, this.panelY + 14, this.panelX + 442, this.panelY + 18, -15681151);
        g.drawString(this.font, "Online  v1.105", this.panelX + 446, this.panelY + 11, -7035976, false);
        if (this.currentTab == 0) {
            this.renderDashboard(g);
        } else if (this.currentTab == 1) {
            this.renderFirmsTab(g);
        } else if (this.currentTab == 2) {
            this.renderFinancesTab(g);
        } else if (this.currentTab == 3) {
            this.renderSearchTab(g);
        } else if (this.currentTab == 4) {
            this.renderPollsTab(g);
        }
        super.render(g, mouseX, mouseY, partialTicks);
    }

    private void renderDashboard(GuiGraphics g) {
        int contentX = this.panelX + 80;
        int contentY = this.panelY + 36;
        this.fillRounded(g, contentX, contentY, 130, 40, 0x11FFFFFF);
        this.renderRoundedOutline(g, contentX, contentY, 130, 40, 0x1AFFFFFF);
        g.fill(contentX + 2, contentY, contentX + 128, contentY + 1, -680437);
        g.blit(ICON_CASH, contentX + 6, contentY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "BUGET PUBLIC", contentX + 18, contentY + 7, -7035976, false);
        g.drawString(this.font, this.config.getOrDefault("budget", "50.000") + " Lei", contentX + 6, contentY + 22, -680437, false);
        this.fillRounded(g, contentX + 140, contentY, 130, 40, 0x11FFFFFF);
        this.renderRoundedOutline(g, contentX + 140, contentY, 130, 40, 0x1AFFFFFF);
        g.fill(contentX + 142, contentY, contentX + 268, contentY + 1, -680437);
        g.blit(ICON_SHIELD, contentX + 146, contentY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "IMPOZIT VENIT", contentX + 158, contentY + 7, -7035976, false);
        g.drawString(this.font, this.config.getOrDefault("tax_rate", "5") + "%", contentX + 146, contentY + 22, -1, false);
        this.fillRounded(g, contentX + 280, contentY, 130, 40, 0x11FFFFFF);
        this.renderRoundedOutline(g, contentX + 280, contentY, 130, 40, 0x1AFFFFFF);
        g.fill(contentX + 282, contentY, contentX + 408, contentY + 1, -10443270);
        g.blit(ICON_LIST, contentX + 286, contentY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "FIRME ACTIVE", contentX + 298, contentY + 7, -7035976, false);
        g.drawString(this.font, String.valueOf(this.firms.size()), contentX + 286, contentY + 22, -10443270, false);
        int refY = this.panelY + 84;
        this.fillRounded(g, contentX, refY, 430, 40, 0x11FFFFFF);
        this.renderRoundedOutline(g, contentX, refY, 430, 40, 0x1AFFFFFF);
        String question = this.config.getOrDefault("poll_question", "");
        if (question.isEmpty()) {
            g.blit(ICON_CLIPBOARD, contentX + 8, refY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "REFERENDUM: Niciun referendum activ", contentX + 22, refY + 7, -7035976, false);
        } else {
            int fillW;
            int no;
            int yes = Integer.parseInt(this.config.getOrDefault("poll_votes_yes", "0"));
            int total = yes + (no = Integer.parseInt(this.config.getOrDefault("poll_votes_no", "0")));
            int pctYes = total > 0 ? yes * 100 / total : 0;
            int pctNo = total > 0 ? no * 100 / total : 0;
            g.blit(ICON_CLIPBOARD, contentX + 8, refY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "REFERENDUM: " + question, contentX + 22, refY + 7, -1, false);
            int barW = 260;
            int barH = 6;
            int barX = contentX + 8;
            int barY = refY + 24;
            this.fillRounded(g, barX, barY, barW, barH, 0x33FFFFFF);
            if (total > 0 && (fillW = yes * barW / total) > 0) {
                this.fillRounded(g, barX, barY, fillW, barH, -680437);
            }
            g.drawString(this.font, pctYes + "% DA", barX + barW + 10, refY + 23, -15681151, false);
            g.drawString(this.font, pctNo + "% NU", barX + barW + 62, refY + 23, -1096636, false);
        }
        int monitorY = this.panelY + 132;
        this.fillRounded(g, contentX, monitorY, 430, 172, 0x22000000);
        this.renderRoundedOutline(g, contentX, monitorY, 430, 172, -2525434);
        g.blit(ICON_CLIPBOARD, contentX + 8, monitorY + 8, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "MONITORUL OFICIAL / ANUNT:", contentX + 22, monitorY + 9, -680437, false);
        int textY = monitorY + 24;
        Iterator<String> iterator = this.cachedAnnouncementLines.iterator();
        while (iterator.hasNext()) {
            String line = iterator.next();
            g.drawString(this.font, line, contentX + 8, textY, -1906448, false);
            textY += 12;
        }
        return;
    }

    private void renderFirmsTab(GuiGraphics g) {
        int startY;
        int startX;
        block10: {
            block7: {
                int startY2;
                block9: {
                    block5: {
                        block8: {
                            block6: {
                                if (this.showAddFirmDialog) {
                                    this.fillRounded(g, this.panelX + 130, this.panelY + 50, 260, 210, -586477799);
                                    this.renderRoundedOutline(g, this.panelX + 130, this.panelY + 50, 260, 210, -680437);
                                    int labelsX = this.panelX + 140;
                                    g.drawString(this.font, "Inregistrare Firma Noua", labelsX + 30, this.panelY + 58, -1, false);
                                    g.drawString(this.font, "\u00a77Nume Firma:", labelsX, this.panelY + 76, -1, false);
                                    g.drawString(this.font, "\u00a77Tip Afacere:", labelsX, this.panelY + 110, -1, false);
                                    g.drawString(this.font, "\u00a77Nume Proprietar:", labelsX, this.panelY + 144, -1, false);
                                    g.drawString(this.font, "\u00a77Locatie sediu (X, Y, Z):", labelsX, this.panelY + 178, -1, false);
                                    return;
                                }
                                if (this.selectedFirmForActions == null) break block5;
                                this.fillRounded(g, this.panelX + 162, this.panelY + 32, 352, 280, 0x33FFFFFF);
                                this.renderRoundedOutline(g, this.panelX + 162, this.panelY + 32, 352, 280, 0x1AFFFFFF);
                                if (this.activeActionTab != 0) break block6;
                                int detX = this.panelX + 172;
                                g.drawString(this.font, "Detalii: " + this.selectedFirmForActions.nume, detX, this.panelY + 42, -680437, false);
                                g.drawString(this.font, "\u00a77Tip: \u00a7f" + this.selectedFirmForActions.tip, detX, this.panelY + 65, -1, false);
                                g.drawString(this.font, "\u00a77Owner: \u00a7f" + this.selectedFirmForActions.proprietarNume, detX, this.panelY + 85, -1, false);
                                g.drawString(this.font, "\u00a77Status: " + (this.selectedFirmForActions.status.equals("ACTIVE") ? "\u00a7aActiv" : "\u00a7cSuspendat"), detX, this.panelY + 105, -1, false);
                                g.drawString(this.font, "\u00a77Sediul: \u00a7b[" + (int)this.selectedFirmForActions.x + ", " + (int)this.selectedFirmForActions.y + ", " + (int)this.selectedFirmForActions.z + "]", detX, this.panelY + 125, -1, false);
                                g.drawString(this.font, "\u00a77Angajati: \u00a7e" + this.selectedFirmForActions.membri.size(), detX, this.panelY + 145, -1, false);
                                break block7;
                            }
                            if (this.activeActionTab != 1) break block8;
                            int detX = this.panelX + 172;
                            g.drawString(this.font, "Modifica Firma", detX, this.panelY + 42, -680437, false);
                            break block7;
                        }
                        if (this.activeActionTab != 2) break block7;
                        int detX = this.panelX + 172;
                        g.drawString(this.font, "Membri & Roluri", detX, this.panelY + 42, -680437, false);
                        startY2 = this.panelY + 58;
                        break block9;
                    }
                    startX = this.panelX + 80;
                    startY = this.panelY + 62;
                    g.drawString(this.font, "Nume", startX + 16, startY - 10, -7035976, false);
                    g.drawString(this.font, "Tip", startX + 130, startY - 10, -7035976, false);
                    g.drawString(this.font, "Proprietar", startX + 200, startY - 10, -7035976, false);
                    g.drawString(this.font, "Membri", startX + 300, startY - 10, -7035976, false);
                    g.drawString(this.font, "Actiuni", this.panelX + 455, startY - 10, -7035976, false);
                    if (this.firms.isEmpty()) {
                        g.drawString(this.font, "\u00a7cNu exista nicio firma inregistrata in registru.", startX, startY + 20, -1, false);
                        return;
                    }
                    break block10;
                }
                for (int i = 0; i < Math.min(this.selectedFirmForActions.membri.size(), 5); ++i) {
                    String entry = this.selectedFirmForActions.membri.get(i);
                    String[] parts = entry.split(";");
                    String name = parts.length > 1 ? parts[1] : "Necunoscut";
                    String role = parts.length > 2 ? parts[2] : "Membru";
                    int rowY = startY2 + i * 22;
                    this.fillRounded(g, this.panelX + 168, rowY - 2, 340, 20, 0x11FFFFFF);
                    this.renderRoundedOutline(g, this.panelX + 168, rowY - 2, 340, 20, 0x1AFFFFFF);
                    g.drawString(this.font, name, this.panelX + 174, rowY + 4, -1, false);
                    boolean isLeader = "co lider afacere".equals(role);
                    g.drawString(this.font, isLeader ? "co lider afacere" : "Membru", this.panelX + 270, rowY + 4, isLeader ? -680437 : -7035976, false);
                }
                g.drawString(this.font, "Comanda Inregistrare:", this.panelX + 172, this.panelY + 174, -7035976, false);
                g.drawString(this.font, "Adauga membru nou:", this.panelX + 172, this.panelY + 218, -7035976, false);
            }
            return;
        }
        int i = 0;
        while (i < Math.min(this.firms.size(), 7)) {
            PrimarieDatabase.Firma f = this.firms.get(i);
            int rowY = startY + i * 35;
            this.fillRounded(g, startX, rowY - 2, 430, 30, 0x11FFFFFF);
            this.renderRoundedOutline(g, startX, rowY - 2, 430, 30, 0x1AFFFFFF);
            boolean active = f.status.equals("ACTIVE");
            int statusBadgeColor = active ? -15681151 : -1096636;
            g.fill(startX + 8, rowY + 11, startX + 12, rowY + 15, statusBadgeColor);
            g.drawString(this.font, f.nume, startX + 16, rowY + 6, -1, false);
            g.drawString(this.font, "\u00a7b[" + (int)f.x + ", " + (int)f.y + ", " + (int)f.z + "]", startX + 16, rowY + 16, -11184811, false);
            g.drawString(this.font, f.tip, startX + 130, rowY + 11, -1906448, false);
            g.drawString(this.font, f.proprietarNume, startX + 200, rowY + 11, -1906448, false);
            g.drawString(this.font, f.membri.size() + " ang", startX + 300, rowY + 11, -10443270, false);
            ++i;
        }
        return;
    }

    private void renderFinancesTab(GuiGraphics g) {
        int contentX = this.panelX + 80;
        g.drawString(this.font, "Setari Financiare Public:", contentX, this.panelY + 42, -7035976, false);
        g.drawString(this.font, "Impozit pe Venit:", contentX, this.panelY + 60, -1, false);
        g.drawString(this.font, this.config.getOrDefault("tax_rate", "5") + "%", this.panelX + 210, this.panelY + 60, -680437, false);
        g.drawString(this.font, "Pret Licenta Auto:", contentX, this.panelY + 90, -1, false);
        g.drawString(this.font, this.config.getOrDefault("license_price", "250") + " Lei", this.panelX + 210, this.panelY + 90, -680437, false);
        g.drawString(this.font, "Comanda Inregistrare Membri:", contentX, this.panelY + 120, -7035976, false);
        g.drawString(this.font, "Comanda Inregistrare Co-Lideri:", contentX, this.panelY + 175, -7035976, false);
        g.drawString(this.font, "Anunt Public Oficial:", contentX, this.panelY + 230, -7035976, false);
    }

    private void renderSearchTab(GuiGraphics g) {
        int contentX = this.panelX + 80;
        g.blit(ICON_GPS, contentX, this.panelY + 38, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "Cautare Registru Populatie:", contentX + 14, this.panelY + 39, -7035976, false);
        if (this.foundCitizen == null) {
            int infoY = this.panelY + 120;
            if (!this.lastSearchedName.isEmpty()) {
                g.drawString(this.font, "\u00a7cNu s-a gasit niciun cetatean cu numele '" + this.lastSearchedName + "'!", contentX, infoY, -1, false);
            } else {
                g.drawString(this.font, "\u00a77Introduceti un nume pentru a cauta amenzi, masini sau locuinte.", contentX, infoY, -1, false);
            }
        } else {
            int headY = this.panelY + 75;
            g.drawString(this.font, "Profil: \u00a7e" + this.foundCitizen.username, contentX, headY, -1, false);
            g.drawString(this.font, "\u00a77UUID: " + this.foundCitizen.uuid.toString(), contentX, headY + 12, -1, false);
            int cardsY = this.panelY + 105;
            int cardW = 135;
            int cardH = 200;
            this.fillRounded(g, contentX, cardsY, cardW, cardH, 0x11FFFFFF);
            this.renderRoundedOutline(g, contentX, cardsY, cardW, cardH, 0x1AFFFFFF);
            g.fill(contentX + 2, cardsY, contentX + cardW - 2, cardsY + 1, -1096636);
            g.blit(ICON_SHIELD, contentX + 6, cardsY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "AMENZI ACTIVE", contentX + 18, cardsY + 7, -1096636, false);
            if (this.foundCitizen.fines == null || this.foundCitizen.fines.isEmpty()) {
                g.drawString(this.font, "\u00a7aFara amenzi", contentX + 8, cardsY + 24, -1, false);
            } else {
                int rowY = cardsY + 24;
                for (int i = 0; i < Math.min(this.foundCitizen.fines.size(), 8); ++i) {
                    MdtDatabase.Fine f = this.foundCitizen.fines.get(i);
                    g.drawString(this.font, "\u2022 " + f.amount + " L", contentX + 8, rowY, -1, false);
                    g.drawString(this.font, "  \u00a78" + (String)(f.reason.length() > 14 ? f.reason.substring(0, 12) + ".." : f.reason), contentX + 8, rowY + 9, -1, false);
                    rowY += 20;
                }
            }
            int vehX = contentX + 145;
            this.fillRounded(g, vehX, cardsY, cardW, cardH, 0x11FFFFFF);
            this.renderRoundedOutline(g, vehX, cardsY, cardW, cardH, 0x1AFFFFFF);
            g.fill(vehX + 2, cardsY, vehX + cardW - 2, cardsY + 1, -10443270);
            g.blit(ICON_SEDAN, vehX + 6, cardsY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "VEHICULE", vehX + 18, cardsY + 7, -10443270, false);
            if (this.foundCitizen.vehicles == null || this.foundCitizen.vehicles.isEmpty()) {
                g.drawString(this.font, "\u00a77Niciun vehicul", vehX + 8, cardsY + 24, -1, false);
            } else {
                int rowY = cardsY + 24;
                for (int i = 0; i < Math.min(this.foundCitizen.vehicles.size(), 5); ++i) {
                    MdtDatabase.Vehicle v = this.foundCitizen.vehicles.get(i);
                    g.drawString(this.font, "\u2022 " + v.model, vehX + 8, rowY, -1, false);
                    g.drawString(this.font, "  \u00a7b" + v.plate + " \u00a78(" + v.status + ")", vehX + 8, rowY + 9, -1, false);
                    rowY += 22;
                }
            }
            int houseX = contentX + 290;
            this.fillRounded(g, houseX, cardsY, cardW, cardH, 0x11FFFFFF);
            this.renderRoundedOutline(g, houseX, cardsY, cardW, cardH, 0x1AFFFFFF);
            g.fill(houseX + 2, cardsY, houseX + cardW - 2, cardsY + 1, -15681151);
            g.blit(ICON_GPS, houseX + 6, cardsY + 6, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "LOCUINTE", houseX + 18, cardsY + 7, -15681151, false);
            if (this.foundCitizen.properties == null || this.foundCitizen.properties.isEmpty()) {
                g.drawString(this.font, "\u00a77Nicio locuinta", houseX + 8, cardsY + 24, -1, false);
            } else {
                int rowY = cardsY + 24;
                for (int i = 0; i < Math.min(this.foundCitizen.properties.size(), 7); ++i) {
                    String prop = this.foundCitizen.properties.get(i);
                    String disp = prop.length() > 18 ? prop.substring(0, 16) + ".." : prop;
                    g.drawString(this.font, "\u2022 " + disp, houseX + 8, rowY, -1906448, false);
                    rowY += 12;
                }
            }
        }
    }

    private void renderPollsTab(GuiGraphics g) {
        int contentX = this.panelX + 80;
        g.blit(ICON_CLIPBOARD, contentX, this.panelY + 38, 0.0f, 0.0f, 10, 10, 10, 10);
        g.drawString(this.font, "Sistem de Referendum / Sondaje:", contentX + 14, this.panelY + 39, -7035976, false);
        String question = this.config.getOrDefault("poll_question", "");
        if (question.isEmpty()) {
            g.drawString(this.font, "\u00a7cNu este configurat niciun referendum activ.", contentX, this.panelY + 70, -1, false);
        } else {
            int fillW;
            this.fillRounded(g, contentX, this.panelY + 60, 430, 80, 0x11FFFFFF);
            this.renderRoundedOutline(g, contentX, this.panelY + 60, 430, 80, 0x1AFFFFFF);
            g.fill(contentX + 2, this.panelY + 60, contentX + 520 - 92, this.panelY + 61, -680437);
            g.drawString(this.font, "Intrebare: \u00a7e" + question, contentX + 8, this.panelY + 68, -1, false);
            int yes = Integer.parseInt(this.config.getOrDefault("poll_votes_yes", "0"));
            int no = Integer.parseInt(this.config.getOrDefault("poll_votes_no", "0"));
            int total = yes + no;
            int pctYes = total > 0 ? yes * 100 / total : 0;
            int pctNo = total > 0 ? no * 100 / total : 0;
            int barW = 280;
            int barH = 8;
            int barX = contentX + 8;
            int barY = this.panelY + 86;
            this.fillRounded(g, barX, barY, barW, barH, 0x33FFFFFF);
            if (total > 0 && (fillW = yes * barW / total) > 0) {
                this.fillRounded(g, barX, barY, fillW, barH, -680437);
            }
            g.drawString(this.font, "Rezultate: \u00a7a" + pctYes + "% DA \u00a78(" + yes + " voturi) \u00a77/ \u00a7c" + pctNo + "% NU \u00a78(" + no + " voturi)", contentX + 8, this.panelY + 100, -1, false);
            boolean alreadyVoted = false;
            if (Minecraft.getInstance().player != null) {
                String votersJson = this.config.getOrDefault("poll_voters", "[]");
                try {
                    List voters = (List)GSON.fromJson(votersJson, new TypeToken<List<String>>(){}.getType());
                    if (voters != null && voters.contains(Minecraft.getInstance().player.getUUID().toString())) {
                        alreadyVoted = true;
                    }
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
            if (alreadyVoted) {
                g.drawString(this.font, "\u00a77Ati inregistrat deja votul dumneavoastra pentru acest referendum.", contentX + 8, this.panelY + 118, -7035976, false);
            }
        }
        if (this.isAdmin) {
            int createY = this.panelY + 155;
            this.fillRounded(g, contentX, createY, 430, 125, 0x22000000);
            this.renderRoundedOutline(g, contentX, createY, 430, 125, -2525434);
            g.blit(ICON_SETTINGS, contentX + 8, createY + 8, 0.0f, 0.0f, 10, 10, 10, 10);
            g.drawString(this.font, "ADMIN: Creare Referendum Nou", contentX + 22, createY + 9, -680437, false);
            g.drawString(this.font, "Intrebare Referendum:", contentX + 10, createY + 24, -1906448, false);
            g.drawString(this.font, "\u00a78Aceasta va aparea pe panoul principal si va reseta voturile anterioare.", contentX + 10, createY + 36, -1906448, false);
        }
    }

    private List<String> splitTextToLines(String text, int maxCharsPerLine) {
        ArrayList<String> list = new ArrayList<String>();
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            if (currentLine.length() + word.length() + 1 > maxCharsPerLine) {
                list.add(currentLine.toString());
                currentLine = new StringBuilder(word);
                continue;
            }
            if (currentLine.length() > 0) {
                currentLine.append(" ");
            }
            currentLine.append(word);
        }
        if (currentLine.length() > 0) {
            list.add(currentLine.toString());
        }
        return list;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private class CustomSidebarButton
    extends Button {
        private final int tabIndex;
        private final ResourceLocation icon;

        public CustomSidebarButton(int x, int y, int width, int height, Component message, ResourceLocation icon, Button.OnPress onPress, int tabIndex) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.tabIndex = tabIndex;
            this.icon = icon;
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int outlineColor;
            boolean active;
            if (!this.visible) {
                return;
            }
            boolean hovered = this.isHoveredOrFocused();
            boolean bl = active = PrimarieScreen.this.currentTab == this.tabIndex;
            int n = active ? -680437 : (outlineColor = hovered ? 0x66FFFFFF : 0x1AFFFFFF);
            int textColor = active ? -680437 : (hovered ? -1 : -7035976);
            PrimarieScreen.this.fillRounded(g, this.getX(), this.getY(), this.width, this.height, active ? 586522123 : (hovered ? 0x1AFFFFFF : 0x5FFFFFF));
            PrimarieScreen.this.renderRoundedOutline(g, this.getX(), this.getY(), this.width, this.height, outlineColor);
            if (active) {
                g.fill(this.getX() + 1, this.getY() + 2, this.getX() + 3, this.getY() + this.height - 2, -680437);
            }
            if (this.icon != null) {
                g.blit(this.icon, this.getX() + 5, this.getY() + 5, 0.0f, 0.0f, 10, 10, 10, 10);
                g.drawString(PrimarieScreen.this.font, this.getMessage(), this.getX() + 18, this.getY() + (this.height - 8) / 2, textColor, false);
            } else {
                g.drawCenteredString(PrimarieScreen.this.font, this.getMessage(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, textColor);
            }
        }
    }

    private class CustomActionButton
    extends Button {
        private ResourceLocation icon;

        public CustomActionButton(int x, int y, int width, int height, Component message, Button.OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.icon = null;
        }

        public CustomActionButton(int x, int y, int width, int height, ResourceLocation icon, Button.OnPress onPress) {
            super(x, y, width, height, (Component)Component.empty(), onPress, DEFAULT_NARRATION);
            this.icon = null;
            this.icon = icon;
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (!this.visible) {
                return;
            }
            boolean hovered = this.isHoveredOrFocused();
            int color = hovered ? -680437 : -2525434;
            PrimarieScreen.this.fillRounded(g, this.getX(), this.getY(), this.width, this.height, hovered ? 0x44FFFFFF : 0x11FFFFFF);
            PrimarieScreen.this.renderRoundedOutline(g, this.getX(), this.getY(), this.width, this.height, color);
            if (this.icon != null) {
                g.blit(this.icon, this.getX() + (this.width - 12) / 2, this.getY() + (this.height - 12) / 2, 0.0f, 0.0f, 12, 12, 12, 12);
            } else {
                g.drawCenteredString(PrimarieScreen.this.font, this.getMessage(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, -1);
            }
        }
    }
}
