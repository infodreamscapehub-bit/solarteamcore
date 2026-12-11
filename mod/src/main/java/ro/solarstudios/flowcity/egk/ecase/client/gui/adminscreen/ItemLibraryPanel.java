package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketDeleteSavedItem;

public class ItemLibraryPanel {
    private final CrateAdminScreen parent;
    public EditBox librarySearchField;
    private final int itemsPerPage = 24;
    private final List<SavedItem> filteredItems = new ArrayList<SavedItem>();
    private String lastQuery = null;
    private int lastSavedItemsSize = -1;

    private void updateFilteredItemsIfNeeded() {
        String query;
        String string = query = this.librarySearchField != null ? this.librarySearchField.getValue().toLowerCase() : "";
        if (ClientAccess.SYNCED_SAVED_ITEMS.size() != this.lastSavedItemsSize || !query.equals(this.lastQuery)) {
            this.lastSavedItemsSize = ClientAccess.SYNCED_SAVED_ITEMS.size();
            this.lastQuery = query;
            this.filteredItems.clear();
            for (SavedItem item : ClientAccess.SYNCED_SAVED_ITEMS) {
                if (!query.isEmpty() && !item.getItemStack().getHoverName().getString().toLowerCase().contains(query)) continue;
                this.filteredItems.add(item);
            }
        }
    }

    public ItemLibraryPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    public void init() {
        this.librarySearchField = new EditBox(this.parent.getFont(), this.parent.guiX + 314, this.parent.guiY + 18, 98, 12, (Component)Component.literal((String)"Cautare..."));
        this.librarySearchField.setMaxLength(32);
        this.parent.addEditBox(this.librarySearchField);
    }

    public void updateVisibility(boolean modalOpen) {
        this.librarySearchField.setVisible(!modalOpen);
    }

    public void render(GuiGraphics graphics, int mx, int my, float partialTicks) {
        boolean hoverB3;
        boolean hoverB2;
        int startX = this.parent.guiX + 314;
        int startY = this.parent.guiY + 6;
        graphics.drawString(this.parent.getFont(), "Librarie", startX, startY, -16711766);
        this.librarySearchField.render(graphics, mx, my, partialTicks);
        int libX = startX;
        int libY = this.parent.guiY + 34;
        int slotSize = 20;
        int gap = 2;
        this.updateFilteredItemsIfNeeded();
        int totalItems = this.filteredItems.size();
        int maxPages = Math.max(1, (int)Math.ceil((double)totalItems / 24.0));
        this.parent.libraryPage = Math.min(this.parent.libraryPage, maxPages - 1);
        this.parent.libraryPage = Math.max(0, this.parent.libraryPage);
        int startIndex = this.parent.libraryPage * 24;
        int endIndex = Math.min(startIndex + 24, totalItems);
        List<SavedItem> pageItems = this.filteredItems.subList(startIndex, endIndex);
        for (int i = 0; i < 24; ++i) {
            int col = i % 4;
            int row = i / 4;
            int slotX = libX + col * (slotSize + gap);
            int slotY = libY + row * (slotSize + gap);
            boolean hover = mx >= slotX && mx <= slotX + slotSize && my >= slotY && my <= slotY + slotSize;
            boolean selected = false;
            SavedItem item = null;
            if (i < pageItems.size()) {
                item = pageItems.get(i);
                boolean bl = selected = this.parent.activeLibraryItem == item;
            }
            int borderCol = selected ? -16711766 : (hover ? -1 : -13882059);
            graphics.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, -15461350);
            this.parent.renderOutline(graphics, slotX, slotY, slotSize, slotSize, borderCol);
            if (item == null) continue;
            graphics.renderFakeItem(item.getItemStack(), slotX + 2, slotY + 2);
            if (!hover) continue;
            graphics.renderTooltip(this.parent.getFont(), item.getItemStack().getHoverName(), mx, my);
        }
        String pageStr = this.parent.libraryPage + 1 + "/" + maxPages;
        graphics.drawCenteredString(this.parent.getFont(), pageStr, this.parent.guiX + 363, this.parent.guiY + 168, -7434605);
        boolean hoverPrev = mx >= this.parent.guiX + 314 && mx <= this.parent.guiX + 329 && my >= this.parent.guiY + 166 && my <= this.parent.guiY + 178;
        graphics.fill(this.parent.guiX + 314, this.parent.guiY + 166, this.parent.guiX + 329, this.parent.guiY + 178, hoverPrev ? -13487041 : -15198178);
        this.parent.renderOutline(graphics, this.parent.guiX + 314, this.parent.guiY + 166, 15, 12, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "<", this.parent.guiX + 321, this.parent.guiY + 168, hoverPrev ? -16711766 : -1);
        boolean hoverNext = mx >= this.parent.guiX + 387 && mx <= this.parent.guiX + 402 && my >= this.parent.guiY + 166 && my <= this.parent.guiY + 178;
        graphics.fill(this.parent.guiX + 387, this.parent.guiY + 166, this.parent.guiX + 402, this.parent.guiY + 178, hoverNext ? -13487041 : -15198178);
        this.parent.renderOutline(graphics, this.parent.guiX + 387, this.parent.guiY + 166, 15, 12, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), ">", this.parent.guiX + 394, this.parent.guiY + 168, hoverNext ? -16711766 : -1);
        int btnW = 98;
        int btnH = 14;
        int by1 = this.parent.guiY + 182;
        boolean hoverB1 = mx >= startX && mx <= startX + btnW && my >= by1 && my <= by1 + btnH;
        graphics.fill(startX, by1, startX + btnW, by1 + btnH, hoverB1 ? -16711766 : -15198178);
        this.parent.renderOutline(graphics, startX, by1, btnW, btnH, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "+ Din Inventar", startX + btnW / 2, by1 + 3, hoverB1 ? -16777216 : -1);
        int by2 = this.parent.guiY + 198;
        boolean hasSelLib = this.parent.activeLibraryItem != null;
        boolean bl = hoverB2 = hasSelLib && mx >= startX && mx <= startX + btnW && my >= by2 && my <= by2 + btnH;
        graphics.fill(startX, by2, startX + btnW, by2 + btnH, hoverB2 ? -16711766 : (hasSelLib ? -14539733 : -15461354));
        this.parent.renderOutline(graphics, startX, by2, btnW, btnH, hasSelLib ? -13882059 : -14737630);
        graphics.drawCenteredString(this.parent.getFont(), "+ Pune in Crate", startX + btnW / 2, by2 + 3, hasSelLib ? (hoverB2 ? -16777216 : -16711766) : -10526877);
        int by3 = this.parent.guiY + 214;
        boolean bl2 = hoverB3 = hasSelLib && mx >= startX && mx <= startX + btnW && my >= by3 && my <= by3 + btnH;
        graphics.fill(startX, by3, startX + btnW, by3 + btnH, hoverB3 ? -50384 : (hasSelLib ? -14539733 : -15461354));
        this.parent.renderOutline(graphics, startX, by3, btnW, btnH, hasSelLib ? -13882059 : -14737630);
        graphics.drawCenteredString(this.parent.getFont(), "Sterge din Lib", startX + btnW / 2, by3 + 3, hasSelLib ? (hoverB3 ? -1 : -50384) : -10526877);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int libX = this.parent.guiX + 314;
        int libY = this.parent.guiY + 34;
        int slotSize = 20;
        int gap = 2;
        this.updateFilteredItemsIfNeeded();
        int totalItems = this.filteredItems.size();
        int maxPages = Math.max(1, (int)Math.ceil((double)totalItems / 24.0));
        int startIndex = this.parent.libraryPage * 24;
        int endIndex = Math.min(startIndex + 24, totalItems);
        List<SavedItem> pageItems = this.filteredItems.subList(startIndex, endIndex);
        for (int i = 0; i < pageItems.size(); ++i) {
            int col = i % 4;
            int row = i / 4;
            int slotX = libX + col * (slotSize + gap);
            int slotY = libY + row * (slotSize + gap);
            if (!(mx >= (double)slotX) || !(mx <= (double)(slotX + slotSize)) || !(my >= (double)slotY) || !(my <= (double)(slotY + slotSize))) continue;
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.activeLibraryItem = pageItems.get(i);
            return true;
        }
        if (mx >= (double)(this.parent.guiX + 314) && mx <= (double)(this.parent.guiX + 329) && my >= (double)(this.parent.guiY + 166) && my <= (double)(this.parent.guiY + 178)) {
            if (this.parent.libraryPage > 0) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                --this.parent.libraryPage;
            }
            return true;
        }
        if (mx >= (double)(this.parent.guiX + 387) && mx <= (double)(this.parent.guiX + 402) && my >= (double)(this.parent.guiY + 166) && my <= (double)(this.parent.guiY + 178)) {
            if (this.parent.libraryPage < maxPages - 1) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                ++this.parent.libraryPage;
            }
            return true;
        }
        int by1 = this.parent.guiY + 182;
        int btnW = 98;
        int btnH = 14;
        if (mx >= (double)libX && mx <= (double)(libX + btnW) && my >= (double)by1 && my <= (double)(by1 + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showInventoryModal = true;
            return true;
        }
        int by2 = this.parent.guiY + 198;
        if (this.parent.activeLibraryItem != null && this.parent.activeCrate != null && mx >= (double)libX && mx <= (double)(libX + btnW) && my >= (double)by2 && my <= (double)(by2 + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            int nextId = this.parent.activeCrate.getRewards().size() + 1;
            CrateReward r = new CrateReward(nextId, this.parent.activeLibraryItem.getItemStack().copy(), 1.0, "COMMON", 0.0, 1.0, "");
            this.parent.activeCrate.addReward(r);
            this.parent.selectReward(r);
            return true;
        }
        int by3 = this.parent.guiY + 214;
        if (this.parent.activeLibraryItem != null && mx >= (double)libX && mx <= (double)(libX + btnW) && my >= (double)by3 && my <= (double)(by3 + btnH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.8f);
            ModNetwork.sendToServer(new PacketDeleteSavedItem(this.parent.activeLibraryItem.getId()));
            return true;
        }
        return false;
    }
}
