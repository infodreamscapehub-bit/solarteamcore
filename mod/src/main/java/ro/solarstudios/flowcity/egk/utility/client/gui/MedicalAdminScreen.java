package ro.solarstudios.flowcity.egk.utility.client.gui;

import com.google.gson.Gson;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalChildScreen;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.C2S_SaveMedicalConfig;

public class MedicalAdminScreen
extends MedicalChildScreen {
    private MedicalConfigManager.ConfigHolder configHolder;
    private String selectedItem = "m_bandage1";
    private EditBox cooldownField;
    private EditBox useField;
    private EditBox healthField;
    private EditBox regenDurField;
    private EditBox regenAmpField;
    private EditBox reviveField;
    private EditBox permNodeField;
    private Button permToggleBtn;
    private Button reviveToggleBtn;

    public MedicalAdminScreen(String jsonConfig) {
        super((Component)Component.literal((String)"Meniu Admin Medical"));
        try {
            this.configHolder = (MedicalConfigManager.ConfigHolder)new Gson().fromJson(jsonConfig, MedicalConfigManager.ConfigHolder.class);
            if (this.configHolder == null || this.configHolder.items == null) {
                this.configHolder = new MedicalConfigManager.ConfigHolder();
            }
        }
        catch (Exception e) {
            this.configHolder = new MedicalConfigManager.ConfigHolder();
        }
    }

    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int cardWidth = 330;
        int cardHeight = 210;
        int x = centerX - cardWidth / 2;
        int y = centerY - cardHeight / 2;
        int sidebarX = x + 10;
        int sidebarY = y + 25;
        String[] items = new String[]{"m_bandage1", "m_bandage2", "m_bandage3", "m_bandage4", "m_bandage5", "m_medkit1", "m_medkit2", "m_medkit3", "m_medkit4"};
        String[] displayNames = new String[]{"Bandaj 1", "Bandaj 2", "Bandaj 3", "Bandaj 4", "Bandaj 5", "Medkit 1", "Medkit 2", "Medkit 3", "Medkit 4"};
        for (int i = 0; i < items.length; ++i) {
            String name = items[i];
            this.addRenderableWidget(Button.builder((Component)Component.literal((String)displayNames[i]), button -> this.loadConfigToFields(name)).bounds(sidebarX, sidebarY + i * 17, 85, 14).build());
        }
        int col1X = x + 110;
        int col2X = x + 215;
        this.cooldownField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col1X, y + 35, 90, 14, (Component)Component.literal((String)"Cooldown")));
        this.cooldownField.setMaxLength(6);
        this.cooldownField.setFilter(s -> s.matches("\\d*"));
        this.useField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col1X, y + 70, 90, 14, (Component)Component.literal((String)"Durata Utilizare")));
        this.useField.setMaxLength(6);
        this.useField.setFilter(s -> s.matches("\\d*"));
        this.healthField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col1X, y + 105, 90, 14, (Component)Component.literal((String)"Viata Adaugata")));
        this.healthField.setMaxLength(5);
        this.healthField.setFilter(s -> s.matches("^[0-9]*\\.?[0-9]*$"));
        this.regenDurField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col1X, y + 140, 90, 14, (Component)Component.literal((String)"Durata Regen")));
        this.regenDurField.setMaxLength(6);
        this.regenDurField.setFilter(s -> s.matches("\\d*"));
        this.regenAmpField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col2X, y + 35, 90, 14, (Component)Component.literal((String)"Amplificator Regen")));
        this.regenAmpField.setMaxLength(2);
        this.regenAmpField.setFilter(s -> s.matches("\\d*"));
        this.reviveField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col2X, y + 70, 90, 14, (Component)Component.literal((String)"Valoare Speciala")));
        this.reviveField.setMaxLength(5);
        this.reviveField.setFilter(s -> s.matches("^[0-9]*\\.?[0-9]*$"));
        this.permNodeField = (EditBox)this.addRenderableWidget(new EditBox(this.font, col2X, y + 105, 90, 14, (Component)Component.literal((String)"Nod Permisiune")));
        this.permNodeField.setMaxLength(64);
        this.permToggleBtn = (Button)this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Permisiune: NU"), button -> {
            MedicalConfigManager.MedicalItemConfig config = this.configHolder.items.get(this.selectedItem);
            if (config != null) {
                config.requiresPermission = !config.requiresPermission;
                button.setMessage((Component)Component.literal((String)("Permisiune: " + (config.requiresPermission ? "DA" : "NU"))));
            }
        }).bounds(col2X, y + 130, 90, 14).build());
        this.reviveToggleBtn = (Button)this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Revive: NU"), button -> {
            MedicalConfigManager.MedicalItemConfig config = this.configHolder.items.get(this.selectedItem);
            if (config != null) {
                config.canRevive = !config.canRevive;
                button.setMessage((Component)Component.literal((String)("Revive: " + (config.canRevive ? "DA" : "NU"))));
                if (config.canRevive) {
                    this.reviveField.setValue(String.valueOf(config.reviveHp));
                } else {
                    this.reviveField.setValue(String.valueOf(config.stabilizeSeconds));
                }
            }
        }).bounds(col2X, y + 148, 90, 14).build());
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Salveaza"), button -> {
            this.saveCurrentToConfig();
            String json = new Gson().toJson(this.configHolder);
            ModNetwork.sendToServer(new C2S_SaveMedicalConfig(json));
            this.onClose();
        }).bounds(col1X, y + 180, 90, 16).build());
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Inchide"), button -> this.onClose()).bounds(col2X, y + 180, 90, 16).build());
        this.loadConfigToFields(this.selectedItem);
    }

    private void saveCurrentToConfig() {
        if (this.selectedItem == null || this.selectedItem.isEmpty()) {
            return;
        }
        MedicalConfigManager.MedicalItemConfig config = this.configHolder.items.get(this.selectedItem);
        if (config == null) {
            return;
        }
        try {
            config.cooldownTicks = Integer.parseInt(this.cooldownField.getValue());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        try {
            config.useTicks = Integer.parseInt(this.useField.getValue());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        try {
            config.healthToAdd = Float.parseFloat(this.healthField.getValue());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        try {
            config.regenDurationTicks = Integer.parseInt(this.regenDurField.getValue());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        try {
            config.regenAmplifier = Integer.parseInt(this.regenAmpField.getValue());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        if (config.canRevive) {
            try {
                config.reviveHp = Float.parseFloat(this.reviveField.getValue());
            }
            catch (NumberFormatException numberFormatException) {}
        } else {
            try {
                config.stabilizeSeconds = Integer.parseInt(this.reviveField.getValue());
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }
        if (this.permNodeField != null) {
            config.permissionNode = this.permNodeField.getValue();
        }
    }

    private void loadConfigToFields(String itemName) {
        this.saveCurrentToConfig();
        this.selectedItem = itemName;
        MedicalConfigManager.MedicalItemConfig config = this.configHolder.items.get(this.selectedItem);
        if (config == null) {
            return;
        }
        this.cooldownField.setValue(String.valueOf(config.cooldownTicks));
        this.useField.setValue(String.valueOf(config.useTicks));
        this.healthField.setValue(String.valueOf(config.healthToAdd));
        this.regenDurField.setValue(String.valueOf(config.regenDurationTicks));
        this.regenAmpField.setValue(String.valueOf(config.regenAmplifier));
        if (config.canRevive) {
            this.reviveField.setValue(String.valueOf(config.reviveHp));
        } else {
            this.reviveField.setValue(String.valueOf(config.stabilizeSeconds));
        }
        this.permNodeField.setValue(config.permissionNode != null ? config.permissionNode : "");
        this.permToggleBtn.setMessage((Component)Component.literal((String)("Permisiune: " + (config.requiresPermission ? "DA" : "NU"))));
        this.reviveToggleBtn.setMessage((Component)Component.literal((String)("Revive: " + (config.canRevive ? "DA" : "NU"))));
    }

    public void tick() {
        super.tick();
        if (this.cooldownField != null) {
            this.cooldownField.tick();
        }
        if (this.useField != null) {
            this.useField.tick();
        }
        if (this.healthField != null) {
            this.healthField.tick();
        }
        if (this.regenDurField != null) {
            this.regenDurField.tick();
        }
        if (this.regenAmpField != null) {
            this.regenAmpField.tick();
        }
        if (this.reviveField != null) {
            this.reviveField.tick();
        }
        if (this.permNodeField != null) {
            this.permNodeField.tick();
        }
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int cardWidth = 330;
        int cardHeight = 210;
        int x = centerX - cardWidth / 2;
        int y = centerY - cardHeight / 2;
        graphics.fill(x, y, x + cardWidth, y + cardHeight, -804253675);
        graphics.renderOutline(x, y, cardWidth, cardHeight, -11751600);
        graphics.renderOutline(x + 1, y + 1, cardWidth - 2, cardHeight - 2, 0x30FFFFFF);
        graphics.fill(x + 100, y + 5, x + 101, y + cardHeight - 5, 0x40FFFFFF);
        graphics.drawCenteredString(this.font, "MED ADMIN: " + this.selectedItem.toUpperCase(), x + (cardWidth + 100) / 2, y + 10, -11751600);
        int activeIdx = this.getActiveIndex(this.selectedItem);
        if (activeIdx >= 0) {
            int indicatorY = y + 25 + activeIdx * 17;
            graphics.fill(x + 6, indicatorY, x + 8, indicatorY + 14, -11751600);
        }
        int col1X = x + 110;
        int col2X = x + 215;
        graphics.drawString(this.font, "Cooldown (Ticks)", col1X, y + 25, -5592406, false);
        graphics.drawString(this.font, "Utilizare (Ticks)", col1X, y + 60, -5592406, false);
        graphics.drawString(this.font, "Viata (HP)", col1X, y + 95, -5592406, false);
        graphics.drawString(this.font, "Regen Ticks", col1X, y + 130, -5592406, false);
        graphics.drawString(this.font, "Regen Amp (0=I)", col2X, y + 25, -5592406, false);
        String dynamicLabel = "Stabilize Sec";
        MedicalConfigManager.MedicalItemConfig config = this.configHolder.items.get(this.selectedItem);
        if (config != null && config.canRevive) {
            dynamicLabel = "Revive HP";
        }
        graphics.drawString(this.font, dynamicLabel, col2X, y + 60, -5592406, false);
        graphics.drawString(this.font, "Perm Node", col2X, y + 95, -5592406, false);
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    private int getActiveIndex(String item) {
        if ("m_bandage1".equals(item)) {
            return 0;
        }
        if ("m_bandage2".equals(item)) {
            return 1;
        }
        if ("m_bandage3".equals(item)) {
            return 2;
        }
        if ("m_bandage4".equals(item)) {
            return 3;
        }
        if ("m_bandage5".equals(item)) {
            return 4;
        }
        if ("m_medkit1".equals(item)) {
            return 5;
        }
        if ("m_medkit2".equals(item)) {
            return 6;
        }
        if ("m_medkit3".equals(item)) {
            return 7;
        }
        if ("m_medkit4".equals(item)) {
            return 8;
        }
        return -1;
    }

    public boolean isPauseScreen() {
        return false;
    }
}
