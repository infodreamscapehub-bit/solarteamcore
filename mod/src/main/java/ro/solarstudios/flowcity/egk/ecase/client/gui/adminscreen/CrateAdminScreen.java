package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateDetailsPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateListPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.DeleteConfirmModalPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.GiveKeyModalPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.InventoryModalPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.ItemLibraryPanel;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.SimulationModalPanel;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;

public class CrateAdminScreen
extends Screen {
    public final int guiWidth = 420;
    public final int guiHeight = 245;
    public int guiX;
    public int guiY;
    public float scaleFactor = 1.0f;
    public Crate activeCrate = null;
    public CrateReward activeReward = null;
    public SavedItem activeLibraryItem = null;
    public int libraryPage = 0;
    public int rewardScrollRow = 0;
    public boolean showSimulationModal = false;
    public final Map<CrateReward, Double> simulationResults = new HashMap<CrateReward, Double>();
    public boolean showInventoryModal = false;
    public boolean showGiveKeyModal = false;
    public boolean showDeleteConfirmModal = false;
    private CrateListPanel listPanel;
    private CrateDetailsPanel detailsPanel;
    private ItemLibraryPanel libraryPanel;
    private SimulationModalPanel simulationModalPanel;
    private InventoryModalPanel inventoryModalPanel;
    private GiveKeyModalPanel giveKeyModalPanel;
    private DeleteConfirmModalPanel deleteConfirmModalPanel;

    public CrateAdminScreen() {
        super((Component)Component.literal((String)"eCase Admin Editor"));
        if (!ClientAccess.SYNCED_CRATES.isEmpty()) {
            this.activeCrate = ClientAccess.SYNCED_CRATES.get(0);
        }
        this.listPanel = new CrateListPanel(this);
        this.detailsPanel = new CrateDetailsPanel(this);
        this.libraryPanel = new ItemLibraryPanel(this);
        this.simulationModalPanel = new SimulationModalPanel(this);
        this.inventoryModalPanel = new InventoryModalPanel(this);
        this.giveKeyModalPanel = new GiveKeyModalPanel(this);
        this.deleteConfirmModalPanel = new DeleteConfirmModalPanel(this);
    }

    private void updateLayout() {
        int windowHeight = Minecraft.getInstance().getWindow().getHeight();
        int desiredPhysicalHeight = (int)((double)windowHeight * 0.8);
        float desiredScale = (float)desiredPhysicalHeight / 245.0f;
        float currentGuiScale = (float)Minecraft.getInstance().getWindow().getGuiScale();
        this.scaleFactor = desiredScale / Math.max(1.0f, currentGuiScale);
        float scaledWidth = (float)this.width / this.scaleFactor;
        float scaledHeight = (float)this.height / this.scaleFactor;
        this.guiX = (int)((scaledWidth - 420.0f) / 2.0f);
        this.guiY = (int)((scaledHeight - 245.0f) / 2.0f);
    }

    protected void init() {
        this.updateLayout();
        this.clearWidgets();
        this.detailsPanel.init();
        this.libraryPanel.init();
        this.selectCrate(this.activeCrate);
    }

    public <T extends GuiEventListener & NarratableEntry> T addEditBox(T widget) {
        return (T)this.addWidget(widget);
    }

    public Font getFont() {
        return this.font;
    }

    public void selectCrate(Crate crate) {
        this.activeCrate = crate;
        this.activeReward = null;
        this.rewardScrollRow = 0;
        this.detailsPanel.selectCrate(crate);
        this.selectReward(null);
    }

    public void selectReward(CrateReward reward) {
        this.activeReward = reward;
        this.detailsPanel.selectReward(reward);
    }

    public void refreshSavedItems() {
        if (this.activeLibraryItem != null) {
            boolean exists = false;
            for (SavedItem item : ClientAccess.SYNCED_SAVED_ITEMS) {
                if (item.getId() != this.activeLibraryItem.getId()) continue;
                exists = true;
                break;
            }
            if (!exists) {
                this.activeLibraryItem = null;
            }
        }
    }

    public void refreshCrates() {
        if (this.activeCrate != null) {
            Crate found = null;
            for (Crate c : ClientAccess.SYNCED_CRATES) {
                if (!c.getId().equals(this.activeCrate.getId())) continue;
                found = c;
                break;
            }
            if (found != null) {
                String activeRewardIdStr = this.activeReward != null ? String.valueOf(this.activeReward.getId()) : null;
                this.selectCrate(found);
                if (activeRewardIdStr != null) {
                    for (CrateReward r : found.getRewards()) {
                        if (!String.valueOf(r.getId()).equals(activeRewardIdStr)) continue;
                        this.selectReward(r);
                        break;
                    }
                }
            } else {
                this.selectCrate(!ClientAccess.SYNCED_CRATES.isEmpty() ? ClientAccess.SYNCED_CRATES.get(0) : null);
            }
        } else {
            this.selectCrate(!ClientAccess.SYNCED_CRATES.isEmpty() ? ClientAccess.SYNCED_CRATES.get(0) : null);
        }
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        int adjMouseX = (int)((float)mouseX / this.scaleFactor);
        int adjMouseY = (int)((float)mouseY / this.scaleFactor);
        boolean modalOpen = this.showSimulationModal || this.showInventoryModal || this.showGiveKeyModal;
        this.detailsPanel.updateVisibility(modalOpen);
        this.libraryPanel.updateVisibility(modalOpen);
        graphics.pose().pushPose();
        graphics.pose().scale(this.scaleFactor, this.scaleFactor, 1.0f);
        this.drawDarkPanel(graphics, this.guiX, this.guiY, 420, 245);
        if (!modalOpen) {
            this.listPanel.render(graphics, adjMouseX, adjMouseY);
            if (this.activeCrate != null) {
                this.detailsPanel.render(graphics, adjMouseX, adjMouseY, partialTicks);
            } else {
                graphics.drawString(this.font, "Alege sau creeaza un crate", this.guiX + 104, this.guiY + 24, -7434605);
            }
            this.libraryPanel.render(graphics, adjMouseX, adjMouseY, partialTicks);
        }
        if (this.showSimulationModal) {
            this.simulationModalPanel.render(graphics, adjMouseX, adjMouseY);
        } else if (this.showInventoryModal) {
            this.inventoryModalPanel.render(graphics, adjMouseX, adjMouseY);
        } else if (this.showGiveKeyModal) {
            this.giveKeyModalPanel.render(graphics, adjMouseX, adjMouseY);
        } else if (this.showDeleteConfirmModal) {
            this.deleteConfirmModalPanel.render(graphics, adjMouseX, adjMouseY);
        }
        graphics.pose().popPose();
    }

    private void drawDarkPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 2, y + h, x + w + 2, y + h + 2, -1442840576);
        graphics.fill(x + w, y + 2, x + w + 2, y + h, -1442840576);
        graphics.fill(x, y, x + w, y + h, -15921903);
        this.renderOutline(graphics, x, y, w, h, -13882059);
        this.renderOutline(graphics, x + 2, y + 2, w - 4, h - 4, -15000798);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double adjMouseX = mouseX / (double)this.scaleFactor;
        double adjMouseY = mouseY / (double)this.scaleFactor;
        if (this.showSimulationModal) {
            return this.simulationModalPanel.mouseClicked(adjMouseX, adjMouseY, button);
        }
        if (this.showInventoryModal) {
            return this.inventoryModalPanel.mouseClicked(adjMouseX, adjMouseY, button);
        }
        if (this.showGiveKeyModal) {
            return this.giveKeyModalPanel.mouseClicked(adjMouseX, adjMouseY, button);
        }
        if (this.showDeleteConfirmModal) {
            return this.deleteConfirmModalPanel.mouseClicked(adjMouseX, adjMouseY, button);
        }
        if (this.listPanel.mouseClicked(adjMouseX, adjMouseY, button)) {
            return true;
        }
        if (this.activeCrate != null && this.detailsPanel.mouseClicked(adjMouseX, adjMouseY, button)) {
            return true;
        }
        if (this.libraryPanel.mouseClicked(adjMouseX, adjMouseY, button)) {
            return true;
        }
        return super.mouseClicked(adjMouseX, adjMouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        double adjMouseX = mouseX / (double)this.scaleFactor;
        double adjMouseY = mouseY / (double)this.scaleFactor;
        return super.mouseReleased(adjMouseX, adjMouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        double adjMouseX = mouseX / (double)this.scaleFactor;
        double adjMouseY = mouseY / (double)this.scaleFactor;
        return super.mouseDragged(adjMouseX, adjMouseY, button, dragX / (double)this.scaleFactor, dragY / (double)this.scaleFactor);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double adjMouseX = mouseX / (double)this.scaleFactor;
        double adjMouseY = mouseY / (double)this.scaleFactor;
        if (this.showSimulationModal) {
            if (this.simulationModalPanel.mouseScrolled(adjMouseX, adjMouseY, delta)) {
                return true;
            }
            return true;
        }
        if (this.showInventoryModal || this.showGiveKeyModal || this.showDeleteConfirmModal) {
            return true;
        }
        if (this.listPanel.mouseScrolled(adjMouseX, adjMouseY, delta)) {
            return true;
        }
        if (this.activeCrate != null && this.detailsPanel.mouseScrolled(adjMouseX, adjMouseY, delta)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public void playSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
    }

    public void renderOutline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public int getRarityColor(String rarity) {
        return switch (rarity.toUpperCase()) {
            case "UNCOMMON" -> -11141291;
            case "RARE" -> -16723201;
            case "EPIC" -> -2883329;
            case "LEGENDARY" -> -22016;
            default -> -7434605;
        };
    }

    /*
     * WARNING - void declaration
     */
    public void runSimulation() {
        void var4_6;
        this.simulationResults.clear();
        if (this.activeCrate == null || this.activeCrate.getRewards().isEmpty()) {
            return;
        }
        double totalWeight = 0.0;
        for (CrateReward crateReward : this.activeCrate.getRewards()) {
            totalWeight += crateReward.getWeight();
        }
        HashMap<CrateReward, Integer> counts = new HashMap<CrateReward, Integer>();
        for (CrateReward r : this.activeCrate.getRewards()) {
            counts.put(r, 0);
        }
        boolean iterator = false;
        while (var4_6 < 1000) {
            CrateReward rolled = CrateManager.rollReward(this.activeCrate);
            if (rolled != null) {
                counts.put(rolled, (Integer)counts.get(rolled) + 1);
            }
            ++var4_6;
        }
        Iterator<CrateReward> iterator2 = this.activeCrate.getRewards().iterator();
        while (iterator2.hasNext()) {
            CrateReward r;
            r = iterator2.next();
            double actualPct = (double)((Integer)counts.get(r)).intValue() / 1000.0 * 100.0;
            this.simulationResults.put(r, actualPct);
        }
        return;
    }

    public boolean isPauseScreen() {
        return false;
    }
}
