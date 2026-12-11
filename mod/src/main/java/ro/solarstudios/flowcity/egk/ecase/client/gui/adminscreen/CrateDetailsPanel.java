package ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen;

import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.adminscreen.CrateAdminScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketGiveKey;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketUpdateCrate;

public class CrateDetailsPanel {
    private final CrateAdminScreen parent;
    public EditBox nameField;
    public EditBox keyField;
    public EditBox weightField;
    public EditBox countField;
    public EditBox heightOffsetField;
    public EditBox scaleField;
    public EditBox commandField;
    public EditBox stockField;
    private final List<String> particleTypes = List.of("NONE", "FLAME", "GOLD", "PORTAL", "HEART", "SMOKE");
    public int particleIdx = 0;
    private final List<String> animTypes = List.of("CHEST_3D", "ROULETTE", "CARD_FLIP", "RADIAL_SPIN");
    public int animIdx = 0;

    public CrateDetailsPanel(CrateAdminScreen parent) {
        this.parent = parent;
    }

    public void init() {
        this.nameField = new EditBox(this.parent.getFont(), this.parent.guiX + 104, this.parent.guiY + 22, 96, 14, (Component)Component.literal((String)"Nume"));
        this.nameField.setMaxLength(32);
        this.parent.addEditBox(this.nameField);
        this.keyField = new EditBox(this.parent.getFont(), this.parent.guiX + 208, this.parent.guiY + 22, 70, 14, (Component)Component.literal((String)"Cheie"));
        this.keyField.setMaxLength(64);
        this.parent.addEditBox(this.keyField);
        this.weightField = new EditBox(this.parent.getFont(), this.parent.guiX + 104, this.parent.guiY + 150, 42, 14, (Component)Component.literal((String)"Pondere"));
        this.weightField.setMaxLength(6);
        this.parent.addEditBox(this.weightField);
        this.countField = new EditBox(this.parent.getFont(), this.parent.guiX + 150, this.parent.guiY + 150, 38, 14, (Component)Component.literal((String)"Qty"));
        this.countField.setMaxLength(4);
        this.parent.addEditBox(this.countField);
        this.heightOffsetField = new EditBox(this.parent.getFont(), this.parent.guiX + 104, this.parent.guiY + 178, 42, 14, (Component)Component.literal((String)"H.Off"));
        this.heightOffsetField.setMaxLength(6);
        this.parent.addEditBox(this.heightOffsetField);
        this.scaleField = new EditBox(this.parent.getFont(), this.parent.guiX + 150, this.parent.guiY + 178, 38, 14, (Component)Component.literal((String)"Scale"));
        this.scaleField.setMaxLength(6);
        this.parent.addEditBox(this.scaleField);
        this.commandField = new EditBox(this.parent.getFont(), this.parent.guiX + 104, this.parent.guiY + 206, 196, 14, (Component)Component.literal((String)"Comanda"));
        this.commandField.setMaxLength(256);
        this.parent.addEditBox(this.commandField);
        this.stockField = new EditBox(this.parent.getFont(), this.parent.guiX + 250, this.parent.guiY + 178, 50, 14, (Component)Component.literal((String)"Stock"));
        this.stockField.setMaxLength(6);
        this.parent.addEditBox(this.stockField);
    }

    public void updateVisibility(boolean modalOpen) {
        boolean showCrateFields = !modalOpen && this.parent.activeCrate != null;
        this.nameField.setVisible(showCrateFields);
        this.keyField.setVisible(showCrateFields);
        boolean showRewardFields = !modalOpen && this.parent.activeCrate != null && this.parent.activeReward != null;
        this.weightField.setVisible(showRewardFields);
        this.countField.setVisible(showRewardFields);
        this.heightOffsetField.setVisible(showRewardFields);
        this.scaleField.setVisible(showRewardFields);
        this.commandField.setVisible(showRewardFields);
        this.stockField.setVisible(showRewardFields);
    }

    public void selectCrate(Crate crate) {
        if (crate != null) {
            this.nameField.setValue(crate.getDisplayName());
            this.keyField.setValue(crate.getKeyItem());
            this.particleIdx = Math.max(0, this.particleTypes.indexOf(crate.getParticles()));
            this.animIdx = Math.max(0, this.animTypes.indexOf(crate.getAnimationType()));
        } else {
            this.nameField.setValue("");
            this.keyField.setValue("");
            this.particleIdx = 0;
            this.animIdx = 0;
        }
    }

    public void selectReward(CrateReward reward) {
        if (reward != null) {
            this.weightField.setValue(String.valueOf(reward.getWeight()));
            this.countField.setValue(String.valueOf(reward.getItemStack().getCount()));
            this.heightOffsetField.setValue(String.valueOf(reward.getHeightOffset()));
            this.scaleField.setValue(String.valueOf(reward.getScale()));
            this.stockField.setValue(String.valueOf(reward.getStock()));
            this.commandField.setValue(reward.getWinCommand());
        } else {
            this.weightField.setValue("");
            this.countField.setValue("");
            this.heightOffsetField.setValue("");
            this.scaleField.setValue("");
            this.stockField.setValue("");
            this.commandField.setValue("");
        }
    }

    public void saveActiveCrate() {
        if (this.parent.activeCrate == null) {
            return;
        }
        this.parent.activeCrate.setDisplayName(this.nameField.getValue());
        this.parent.activeCrate.setKeyItem(this.keyField.getValue());
        this.parent.activeCrate.setParticles(this.particleTypes.get(this.particleIdx));
        this.parent.activeCrate.setAnimationType(this.animTypes.get(this.animIdx));
        if (this.parent.activeReward != null) {
            try {
                double w = Double.parseDouble(this.weightField.getValue());
                int count = Integer.parseInt(this.countField.getValue());
                double hOff = Double.parseDouble(this.heightOffsetField.getValue());
                double scl = Double.parseDouble(this.scaleField.getValue());
                int stock = -1;
                try {
                    stock = Integer.parseInt(this.stockField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                String cmd = this.commandField.getValue();
                int idx = this.parent.activeCrate.getRewards().indexOf(this.parent.activeReward);
                if (idx != -1) {
                    ItemStack updatedStack = this.parent.activeReward.getItemStack().copy();
                    updatedStack.setCount(Math.max(1, count));
                    CrateReward updated = new CrateReward(this.parent.activeReward.getId(), updatedStack, w, this.parent.activeReward.getRarity(), hOff, scl, cmd, stock);
                    this.parent.activeCrate.getRewards().set(idx, updated);
                    this.parent.selectReward(updated);
                }
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }
        ModNetwork.sendToServer(new PacketUpdateCrate(this.parent.activeCrate));
    }

    public void normalizeWeights() {
        if (this.parent.activeCrate == null) {
            return;
        }
        this.saveActiveCrate();
        List<CrateReward> rewards = this.parent.activeCrate.getRewards();
        if (rewards.isEmpty()) {
            return;
        }
        double totalWeight = 0.0;
        for (CrateReward r : rewards) {
            totalWeight += r.getWeight();
        }
        if (totalWeight <= 0.0) {
            double equalWeight = 100.0 / (double)rewards.size();
            equalWeight = (double)Math.round(equalWeight * 10.0) / 10.0;
            for (int i = 0; i < rewards.size(); ++i) {
                CrateReward r = rewards.get(i);
                CrateReward updated = new CrateReward(r.getId(), r.getItemStack().copy(), equalWeight, r.getRarity(), r.getHeightOffset(), r.getScale(), r.getWinCommand(), r.getStock());
                rewards.set(i, updated);
            }
        } else {
            for (int i = 0; i < rewards.size(); ++i) {
                CrateReward r;
                r = rewards.get(i);
                double normWeight = r.getWeight() / totalWeight * 100.0;
                if ((normWeight = (double)Math.round(normWeight * 10.0) / 10.0) <= 0.0) {
                    normWeight = 0.1;
                }
                CrateReward updated = new CrateReward(r.getId(), r.getItemStack().copy(), normWeight, r.getRarity(), r.getHeightOffset(), r.getScale(), r.getWinCommand(), r.getStock());
                rewards.set(i, updated);
            }
        }
        if (this.parent.activeReward != null) {
            for (CrateReward r : rewards) {
                if (r.getId() != this.parent.activeReward.getId()) continue;
                this.parent.activeReward = r;
                this.weightField.setValue(String.valueOf(r.getWeight()));
                break;
            }
        }
        ModNetwork.sendToServer(new PacketUpdateCrate(this.parent.activeCrate));
    }

    public void render(GuiGraphics graphics, int mx, int my, float partialTicks) {
        boolean hoverEnabled;
        int startX = this.parent.guiX + 104;
        graphics.drawString(this.parent.getFont(), "Nume Crate", startX, this.parent.guiY + 12, -7434605);
        graphics.drawString(this.parent.getFont(), "ID Cheie", startX + 104, this.parent.guiY + 12, -7434605);
        this.nameField.render(graphics, mx, my, partialTicks);
        this.keyField.render(graphics, mx, my, partialTicks);
        int keySlotX = this.parent.guiX + 282;
        int keySlotY = this.parent.guiY + 19;
        int keySlotSize = 20;
        boolean hoverKeySlot = mx >= keySlotX && mx <= keySlotX + keySlotSize && my >= keySlotY && my <= keySlotY + keySlotSize;
        graphics.fill(keySlotX, keySlotY, keySlotX + keySlotSize, keySlotY + keySlotSize, -15461350);
        this.parent.renderOutline(graphics, keySlotX, keySlotY, keySlotSize, keySlotSize, hoverKeySlot ? -16711766 : -13882059);
        String currentKey = this.keyField.getValue();
        ItemStack keyStack = ItemStack.EMPTY;
        if (currentKey != null && !currentKey.isEmpty() && !currentKey.equalsIgnoreCase("NONE")) {
            try {
                ResourceLocation loc = new ResourceLocation(currentKey);
                Item item = (Item)ForgeRegistries.ITEMS.getValue(loc);
                if (item != null && item != Items.AIR) {
                    keyStack = new ItemStack((ItemLike)item);
                }
            }
            catch (Exception loc) {
                // empty catch block
            }
        }
        if (!keyStack.isEmpty()) {
            graphics.renderFakeItem(keyStack, keySlotX + 2, keySlotY + 2);
            if (hoverKeySlot) {
                graphics.renderTooltip(this.parent.getFont(), (Component)Component.literal((String)"Cheie: ").append(keyStack.getHoverName()), mx, my);
            }
        } else {
            graphics.drawString(this.parent.getFont(), "?", keySlotX + 8, keySlotY + 6, -11184811);
            if (hoverKeySlot) {
                graphics.renderTooltip(this.parent.getFont(), (Component)Component.literal((String)"Click cu un item in mana sau selectat din Librarie pentru a-l seta ca cheie"), mx, my);
            }
        }
        int keyGetX = this.parent.guiX + 282;
        int keyGetY = this.parent.guiY + 42;
        int keyGetW = 20;
        int keyGetH = 10;
        boolean hoverKeyGet = mx >= keyGetX && mx <= keyGetX + keyGetW && my >= keyGetY && my <= keyGetY + keyGetH;
        graphics.fill(keyGetX, keyGetY, keyGetX + keyGetW, keyGetY + keyGetH, hoverKeyGet ? -22016 : -15198178);
        this.parent.renderOutline(graphics, keyGetX, keyGetY, keyGetW, keyGetH, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Get", keyGetX + keyGetW / 2, keyGetY + 1, hoverKeyGet ? -16777216 : -1);
        int keyGiveX = this.parent.guiX + 282;
        int keyGiveY = this.parent.guiY + 54;
        int keyGiveW = 20;
        int keyGiveH = 10;
        boolean hoverKeyGive = mx >= keyGiveX && mx <= keyGiveX + keyGiveW && my >= keyGiveY && my <= keyGiveY + keyGiveH;
        graphics.fill(keyGiveX, keyGiveY, keyGiveX + keyGiveW, keyGiveY + keyGiveH, hoverKeyGive ? -16711766 : -15198178);
        this.parent.renderOutline(graphics, keyGiveX, keyGiveY, keyGiveW, keyGiveH, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Give", keyGiveX + keyGiveW / 2, keyGiveY + 1, hoverKeyGive ? -16777216 : -1);
        graphics.drawString(this.parent.getFont(), "Particule", startX, this.parent.guiY + 42, -7434605);
        int partBx = startX;
        int partBy = this.parent.guiY + 52;
        int partBw = 55;
        int partBh = 14;
        boolean hoverPart = mx >= partBx && mx <= partBx + partBw && my >= partBy && my <= partBy + partBh;
        graphics.fill(partBx, partBy, partBx + partBw, partBy + partBh, hoverPart ? -13487041 : -15198178);
        this.parent.renderOutline(graphics, partBx, partBy, partBw, partBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), this.particleTypes.get(this.particleIdx), partBx + partBw / 2, partBy + 3, -1);
        graphics.drawString(this.parent.getFont(), "Animatie", startX + 58, this.parent.guiY + 42, -7434605);
        int animBx = startX + 58;
        int animBy = this.parent.guiY + 52;
        int animBw = 60;
        int animBh = 14;
        boolean hoverAnim = mx >= animBx && mx <= animBx + animBw && my >= animBy && my <= animBy + animBh;
        graphics.fill(animBx, animBy, animBx + animBw, animBy + animBh, hoverAnim ? -13487041 : -15198178);
        this.parent.renderOutline(graphics, animBx, animBy, animBw, animBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), this.animTypes.get(this.animIdx), animBx + animBw / 2, animBy + 3, -1);
        graphics.drawString(this.parent.getFont(), "Status", startX + 121, this.parent.guiY + 42, -7434605);
        int enabledBx = startX + 121;
        int enabledBy = this.parent.guiY + 52;
        int enabledBw = 53;
        int enabledBh = 14;
        boolean bl = hoverEnabled = mx >= enabledBx && mx <= enabledBx + enabledBw && my >= enabledBy && my <= enabledBy + enabledBh;
        int btnCol = this.parent.activeCrate.isEnabled() ? (hoverEnabled ? -16711766 : -16731273) : (hoverEnabled ? -50384 : -5037020);
        int textCol = hoverEnabled ? -16777216 : -1;
        graphics.fill(enabledBx, enabledBy, enabledBx + enabledBw, enabledBy + enabledBh, btnCol);
        this.parent.renderOutline(graphics, enabledBx, enabledBy, enabledBw, enabledBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), this.parent.activeCrate.isEnabled() ? "ACTIV" : "INACTIV", enabledBx + enabledBw / 2, enabledBy + 3, textCol);
        graphics.drawString(this.parent.getFont(), "Loot Crate", startX, this.parent.guiY + 74, -22016);
        int simBx = startX + 68;
        int simBy = this.parent.guiY + 72;
        int simBw = 46;
        int simBh = 10;
        boolean hoverSim = mx >= simBx && mx <= simBx + simBw && my >= simBy && my <= simBy + simBh;
        graphics.fill(simBx, simBy, simBx + simBw, simBy + simBh, hoverSim ? -16711766 : -15198178);
        this.parent.renderOutline(graphics, simBx, simBy, simBw, simBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Simuleaza", simBx + simBw / 2, simBy + 1, hoverSim ? -16777216 : -16711766);
        int normBx = startX + 118;
        int normBy = this.parent.guiY + 72;
        int normBw = 78;
        int normBh = 10;
        boolean hoverNorm = mx >= normBx && mx <= normBx + normBw && my >= normBy && my <= normBy + normBh;
        graphics.fill(normBx, normBy, normBx + normBw, normBy + normBh, hoverNorm ? -16711766 : -15198178);
        this.parent.renderOutline(graphics, normBx, normBy, normBw, normBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Echilibreaza", normBx + normBw / 2, normBy + 1, hoverNorm ? -16777216 : -16711766);
        List<CrateReward> rewards = this.parent.activeCrate.getRewards();
        int maxCols = 9;
        int startIndex = this.parent.rewardScrollRow * maxCols;
        int endIndex = Math.min(rewards.size(), (this.parent.rewardScrollRow + 2) * maxCols);
        int lootX = startX;
        int lootY = this.parent.guiY + 84;
        int slotSize = 20;
        int gap = 2;
        for (int i = startIndex; i < endIndex; ++i) {
            boolean hover;
            CrateReward reward = rewards.get(i);
            boolean active = this.parent.activeReward == reward;
            boolean bl2 = hover = mx >= lootX && mx <= lootX + slotSize && my >= lootY && my <= lootY + slotSize;
            int frameCol = active ? -16711766 : (hover ? -1 : -13882059);
            graphics.fill(lootX, lootY, lootX + slotSize, lootY + slotSize, -15461350);
            this.parent.renderOutline(graphics, lootX, lootY, slotSize, slotSize, frameCol);
            graphics.renderFakeItem(reward.getItemStack(), lootX + 2, lootY + 2);
            if (reward.getItemStack().getCount() > 1) {
                graphics.pose().pushPose();
                graphics.pose().translate(0.0f, 0.0f, 200.0f);
                graphics.drawString(this.parent.getFont(), String.valueOf(reward.getItemStack().getCount()), lootX + slotSize - 9, lootY + slotSize - 9, -1);
                graphics.pose().popPose();
            }
            if (hover) {
                double totalW = 0.0;
                for (CrateReward r : rewards) {
                    totalW += r.getWeight();
                }
                double pct = totalW > 0.0 ? reward.getWeight() / totalW * 100.0 : 0.0;
                MutableComponent text = reward.getItemStack().getHoverName().copy().append(String.format(" (%.1f%%)", pct));
                graphics.renderTooltip(this.parent.getFont(), (Component)text, mx, my);
            }
            lootX += slotSize + gap;
            int relativeIndex = i - startIndex;
            if ((relativeIndex + 1) % maxCols != 0) continue;
            lootX = startX;
            lootY += slotSize + gap;
        }
        int maxRows = (int)Math.ceil((double)rewards.size() / (double)maxCols);
        if (maxRows > 2) {
            String scrollText = "Scroll \u2191\u2193 (" + (this.parent.rewardScrollRow + 1) + "/" + (maxRows - 1) + ")";
            graphics.drawString(this.parent.getFont(), scrollText, startX + 122, this.parent.guiY + 74, -7434605);
        }
        if (this.parent.activeReward != null) {
            int editY = this.parent.guiY + 130;
            graphics.drawString(this.parent.getFont(), "Editare Drop", startX, editY, -16711766);
            double totalWeight = 0.0;
            for (CrateReward r : rewards) {
                totalWeight += r.getWeight();
            }
            double pct = totalWeight > 0.0 ? this.parent.activeReward.getWeight() / totalWeight * 100.0 : 0.0;
            String pctStr = String.format("%.1f%%", pct);
            graphics.drawString(this.parent.getFont(), pctStr, startX + 70, editY, -11141291);
            graphics.drawString(this.parent.getFont(), "Weight", startX, editY + 10, -7434605);
            graphics.drawString(this.parent.getFont(), "Qty", startX + 46, editY + 10, -7434605);
            graphics.drawString(this.parent.getFont(), "Raritate", startX + 88, editY + 10, -7434605);
            this.weightField.render(graphics, mx, my, partialTicks);
            this.countField.render(graphics, mx, my, partialTicks);
            this.heightOffsetField.render(graphics, mx, my, partialTicks);
            this.scaleField.render(graphics, mx, my, partialTicks);
            this.stockField.render(graphics, mx, my, partialTicks);
            int rarBx = startX + 88;
            int rarBy = editY + 20;
            int rarBw = 54;
            int rarBh = 14;
            boolean hoverRar = mx >= rarBx && mx <= rarBx + rarBw && my >= rarBy && my <= rarBy + rarBh;
            graphics.fill(rarBx, rarBy, rarBx + rarBw, rarBy + rarBh, hoverRar ? -13487041 : -15198178);
            this.parent.renderOutline(graphics, rarBx, rarBy, rarBw, rarBh, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), this.parent.activeReward.getRarity(), rarBx + rarBw / 2, rarBy + 3, this.parent.getRarityColor(this.parent.activeReward.getRarity()));
            int delRbx = startX + 146;
            int delRby = editY + 20;
            int delRbw = 50;
            int delRbh = 14;
            boolean hoverDelRb = mx >= delRbx && mx <= delRbx + delRbw && my >= delRby && my <= delRby + delRbh;
            graphics.fill(delRbx, delRby, delRbx + delRbw, delRby + delRbh, hoverDelRb ? -50384 : -15198178);
            this.parent.renderOutline(graphics, delRbx, delRby, delRbw, delRbh, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "Sterge", delRbx + delRbw / 2, delRby + 3, hoverDelRb ? -1 : -50384);
            int cloneBx = startX + 88;
            int cloneBy = editY + 48;
            int cloneBw = 54;
            int cloneBh = 14;
            boolean hoverClone = mx >= cloneBx && mx <= cloneBx + cloneBw && my >= cloneBy && my <= cloneBy + cloneBh;
            graphics.fill(cloneBx, cloneBy, cloneBx + cloneBw, cloneBy + cloneBh, hoverClone ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, cloneBx, cloneBy, cloneBw, cloneBh, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "Duplica", cloneBx + cloneBw / 2, cloneBy + 3, hoverClone ? -16777216 : -1);
            graphics.drawString(this.parent.getFont(), "H.Off", startX, editY + 38, -7434605);
            graphics.drawString(this.parent.getFont(), "Scale", startX + 46, editY + 38, -7434605);
            graphics.drawString(this.parent.getFont(), "Stock", startX + 146, editY + 38, -7434605);
            graphics.drawString(this.parent.getFont(), "Win Command", startX, editY + 66, -7434605);
            int prGiveX = startX + 70;
            int prGiveY = editY + 65;
            int prGiveW = 26;
            int prGiveH = 9;
            boolean hoverPrGive = mx >= prGiveX && mx <= prGiveX + prGiveW && my >= prGiveY && my <= prGiveY + prGiveH;
            graphics.fill(prGiveX, prGiveY, prGiveX + prGiveW, prGiveY + prGiveH, hoverPrGive ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, prGiveX, prGiveY, prGiveW, prGiveH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "GIVE", prGiveX + prGiveW / 2, prGiveY + 1, hoverPrGive ? -16777216 : -7434605);
            int prEcoX = startX + 100;
            int prEcoY = editY + 65;
            int prEcoW = 32;
            int prEcoH = 9;
            boolean hoverPrEco = mx >= prEcoX && mx <= prEcoX + prEcoW && my >= prEcoY && my <= prEcoY + prEcoH;
            graphics.fill(prEcoX, prEcoY, prEcoX + prEcoW, prEcoY + prEcoH, hoverPrEco ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, prEcoX, prEcoY, prEcoW, prEcoH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "MONEY", prEcoX + prEcoW / 2, prEcoY + 1, hoverPrEco ? -16777216 : -7434605);
            int prMsgX = startX + 136;
            int prMsgY = editY + 65;
            int prMsgW = 22;
            int prMsgH = 9;
            boolean hoverPrMsg = mx >= prMsgX && mx <= prMsgX + prMsgW && my >= prMsgY && my <= prMsgY + prMsgH;
            graphics.fill(prMsgX, prMsgY, prMsgX + prMsgW, prMsgY + prMsgH, hoverPrMsg ? -16711766 : -15198178);
            this.parent.renderOutline(graphics, prMsgX, prMsgY, prMsgW, prMsgH, -13882059);
            graphics.drawCenteredString(this.parent.getFont(), "MSG", prMsgX + prMsgW / 2, prMsgY + 1, hoverPrMsg ? -16777216 : -7434605);
            this.commandField.render(graphics, mx, my, partialTicks);
        }
        int delBx = this.parent.guiX + 104;
        int delBy = this.parent.guiY + this.parent.guiHeight - 20;
        int delBw = 62;
        int delBh = 14;
        boolean hoverDel = mx >= delBx && mx <= delBx + delBw && my >= delBy && my <= delBy + delBh;
        graphics.fill(delBx, delBy, delBx + delBw, delBy + delBh, hoverDel ? -50384 : -15198178);
        this.parent.renderOutline(graphics, delBx, delBy, delBw, delBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Sterge", delBx + delBw / 2, delBy + 3, hoverDel ? -1 : -50384);
        int dupBx = this.parent.guiX + 168;
        int dupBy = this.parent.guiY + this.parent.guiHeight - 20;
        int dupBw = 62;
        int dupBh = 14;
        boolean hoverDup = mx >= dupBx && mx <= dupBx + dupBw && my >= dupBy && my <= dupBy + dupBh;
        graphics.fill(dupBx, dupBy, dupBx + dupBw, dupBy + dupBh, hoverDup ? -22016 : -15198178);
        this.parent.renderOutline(graphics, dupBx, dupBy, dupBw, dupBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Duplica", dupBx + dupBw / 2, dupBy + 3, hoverDup ? -16777216 : -22016);
        int saveBx = this.parent.guiX + 232;
        int saveBy = this.parent.guiY + this.parent.guiHeight - 20;
        int saveBw = 68;
        int saveBh = 14;
        boolean hoverSave = mx >= saveBx && mx <= saveBx + saveBw && my >= saveBy && my <= saveBy + saveBh;
        graphics.fill(saveBx, saveBy, saveBx + saveBw, saveBy + saveBh, hoverSave ? -16711766 : -15198178);
        this.parent.renderOutline(graphics, saveBx, saveBy, saveBw, saveBh, -13882059);
        graphics.drawCenteredString(this.parent.getFont(), "Salveaza", saveBx + saveBw / 2, saveBy + 3, hoverSave ? -16777216 : -16711766);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        int rightX = this.parent.guiX + 104;
        int centerStartX = this.parent.guiX + 104;
        int keySlotX = this.parent.guiX + 282;
        int keySlotY = this.parent.guiY + 19;
        int keySlotSize = 20;
        if (mx >= (double)keySlotX && mx <= (double)(keySlotX + keySlotSize) && my >= (double)keySlotY && my <= (double)(keySlotY + keySlotSize)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            if (this.parent.activeLibraryItem != null) {
                ResourceLocation loc = ForgeRegistries.ITEMS.getKey(this.parent.activeLibraryItem.getItemStack().getItem());
                if (loc != null) {
                    this.keyField.setValue(loc.toString());
                }
            } else {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null) {
                    ItemStack hand = player.getMainHandItem();
                    if (!hand.isEmpty()) {
                        ResourceLocation loc = ForgeRegistries.ITEMS.getKey(hand.getItem());
                        if (loc != null) {
                            this.keyField.setValue(loc.toString());
                        }
                    } else {
                        this.keyField.setValue("NONE");
                    }
                }
            }
            return true;
        }
        int keyGetX = this.parent.guiX + 282;
        int keyGetY = this.parent.guiY + 42;
        int keyGetW = 20;
        int keyGetH = 10;
        if (mx >= (double)keyGetX && mx <= (double)(keyGetX + keyGetW) && my >= (double)keyGetY && my <= (double)(keyGetY + keyGetH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            int amount = Screen.hasShiftDown() ? 64 : 1;
            ModNetwork.sendToServer(new PacketGiveKey(this.parent.activeCrate.getId(), amount));
            return true;
        }
        int keyGiveX = this.parent.guiX + 282;
        int keyGiveY = this.parent.guiY + 54;
        int keyGiveW = 20;
        int keyGiveH = 10;
        if (mx >= (double)keyGiveX && mx <= (double)(keyGiveX + keyGiveW) && my >= (double)keyGiveY && my <= (double)(keyGiveY + keyGiveH)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showGiveKeyModal = true;
            return true;
        }
        int partBx = rightX;
        int partBy = this.parent.guiY + 52;
        int partBw = 55;
        int partBh = 14;
        if (mx >= (double)partBx && mx <= (double)(partBx + partBw) && my >= (double)partBy && my <= (double)(partBy + partBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.particleIdx = (this.particleIdx + 1) % this.particleTypes.size();
            this.saveActiveCrate();
            return true;
        }
        int animBx = rightX + 58;
        int animBy = this.parent.guiY + 52;
        int animBw = 60;
        int animBh = 14;
        if (mx >= (double)animBx && mx <= (double)(animBx + animBw) && my >= (double)animBy && my <= (double)(animBy + animBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.animIdx = (this.animIdx + 1) % this.animTypes.size();
            this.saveActiveCrate();
            return true;
        }
        int enabledBx = rightX + 121;
        int enabledBy = this.parent.guiY + 52;
        int enabledBw = 53;
        int enabledBh = 14;
        if (mx >= (double)enabledBx && mx <= (double)(enabledBx + enabledBw) && my >= (double)enabledBy && my <= (double)(enabledBy + enabledBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.activeCrate.setEnabled(!this.parent.activeCrate.isEnabled());
            this.saveActiveCrate();
            return true;
        }
        int simBx = centerStartX + 68;
        int simBy = this.parent.guiY + 72;
        int simBw = 46;
        int simBh = 10;
        if (mx >= (double)simBx && mx <= (double)(simBx + simBw) && my >= (double)simBy && my <= (double)(simBy + simBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.runSimulation();
            this.parent.showSimulationModal = true;
            return true;
        }
        int normBx = centerStartX + 118;
        int normBy = this.parent.guiY + 72;
        int normBw = 78;
        int normBh = 10;
        if (mx >= (double)normBx && mx <= (double)(normBx + normBw) && my >= (double)normBy && my <= (double)(normBy + normBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.normalizeWeights();
            return true;
        }
        int maxCols = 9;
        int startIndex = this.parent.rewardScrollRow * maxCols;
        int endIndex = Math.min(this.parent.activeCrate.getRewards().size(), (this.parent.rewardScrollRow + 2) * maxCols);
        int slotX = rightX;
        int slotY = this.parent.guiY + 84;
        int slotSize = 20;
        int gap = 2;
        for (int i = startIndex; i < endIndex; ++i) {
            CrateReward reward = this.parent.activeCrate.getRewards().get(i);
            if (mx >= (double)slotX && mx <= (double)(slotX + slotSize) && my >= (double)slotY && my <= (double)(slotY + slotSize)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.parent.selectReward(reward);
                return true;
            }
            slotX += slotSize + gap;
            int relativeIndex = i - startIndex;
            if ((relativeIndex + 1) % maxCols != 0) continue;
            slotX = rightX;
            slotY += slotSize + gap;
        }
        if (this.parent.activeReward != null) {
            int editY = this.parent.guiY + 130;
            int rarBx = centerStartX + 88;
            int rarBy = editY + 20;
            int rarBw = 54;
            int rarBh = 14;
            if (mx >= (double)rarBx && mx <= (double)(rarBx + rarBw) && my >= (double)rarBy && my <= (double)(rarBy + rarBh)) {
                String nextRarity;
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                double presetWeight = switch (nextRarity = (switch (this.parent.activeReward.getRarity().toUpperCase()) {
                    case "COMMON" -> "UNCOMMON";
                    case "UNCOMMON" -> "RARE";
                    case "RARE" -> "EPIC";
                    case "EPIC" -> "LEGENDARY";
                    default -> "COMMON";
                })) {
                    case "UNCOMMON" -> 20.0;
                    case "RARE" -> 5.0;
                    case "EPIC" -> 1.5;
                    case "LEGENDARY" -> 0.2;
                    default -> 50.0;
                };
                this.weightField.setValue(String.valueOf(presetWeight));
                int idx = this.parent.activeCrate.getRewards().indexOf(this.parent.activeReward);
                if (idx != -1) {
                    int count = 1;
                    double hOff = 0.0;
                    double scl = 1.0;
                    int stock = -1;
                    String cmd = "";
                    try {
                        count = Integer.parseInt(this.countField.getValue());
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                    try {
                        hOff = Double.parseDouble(this.heightOffsetField.getValue());
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                    try {
                        scl = Double.parseDouble(this.scaleField.getValue());
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                    try {
                        stock = Integer.parseInt(this.stockField.getValue());
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                    cmd = this.commandField.getValue();
                    ItemStack updatedStack = this.parent.activeReward.getItemStack().copy();
                    updatedStack.setCount(Math.max(1, count));
                    CrateReward updated = new CrateReward(this.parent.activeReward.getId(), updatedStack, presetWeight, nextRarity, hOff, scl, cmd, stock);
                    this.parent.activeCrate.getRewards().set(idx, updated);
                    this.parent.selectReward(updated);
                    this.saveActiveCrate();
                }
                return true;
            }
            int cloneBx = centerStartX + 88;
            int cloneBy = editY + 48;
            int cloneBw = 54;
            int cloneBh = 14;
            if (mx >= (double)cloneBx && mx <= (double)(cloneBx + cloneBw) && my >= (double)cloneBy && my <= (double)(cloneBy + cloneBh)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                double w = 1.0;
                int count = 1;
                double hOff = 0.0;
                double scl = 1.0;
                int stock = -1;
                String cmd = "";
                try {
                    w = Double.parseDouble(this.weightField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                try {
                    count = Integer.parseInt(this.countField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                try {
                    hOff = Double.parseDouble(this.heightOffsetField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                try {
                    scl = Double.parseDouble(this.scaleField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                try {
                    stock = Integer.parseInt(this.stockField.getValue());
                }
                catch (NumberFormatException numberFormatException) {
                    // empty catch block
                }
                cmd = this.commandField.getValue();
                int newId = new Random().nextInt(1000000);
                ItemStack clonedStack = this.parent.activeReward.getItemStack().copy();
                clonedStack.setCount(Math.max(1, count));
                CrateReward clonedReward = new CrateReward(newId, clonedStack, w, this.parent.activeReward.getRarity(), hOff, scl, cmd, stock);
                this.parent.activeCrate.addReward(clonedReward);
                this.parent.selectReward(clonedReward);
                this.saveActiveCrate();
                return true;
            }
            int delRbx = centerStartX + 146;
            int delRby = editY + 20;
            int delRbw = 50;
            int delRbh = 14;
            if (mx >= (double)delRbx && mx <= (double)(delRbx + delRbw) && my >= (double)delRby && my <= (double)(delRby + delRbh)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.8f);
                this.parent.activeCrate.getRewards().remove(this.parent.activeReward);
                this.parent.selectReward(null);
                this.saveActiveCrate();
                return true;
            }
            int prGiveX = centerStartX + 70;
            int prGiveY = editY + 65;
            int prGiveW = 26;
            int prGiveH = 9;
            if (mx >= (double)prGiveX && mx <= (double)(prGiveX + prGiveW) && my >= (double)prGiveY && my <= (double)(prGiveY + prGiveH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.commandField.setValue("give %player% " + ForgeRegistries.ITEMS.getKey(this.parent.activeReward.getItemStack().getItem()).toString() + " " + this.countField.getValue());
                return true;
            }
            int prEcoX = centerStartX + 100;
            int prEcoY = editY + 65;
            int prEcoW = 32;
            int prEcoH = 9;
            if (mx >= (double)prEcoX && mx <= (double)(prEcoX + prEcoW) && my >= (double)prEcoY && my <= (double)(prEcoY + prEcoH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.commandField.setValue("eco give %player% 1000");
                return true;
            }
            int prMsgX = centerStartX + 136;
            int prMsgY = editY + 65;
            int prMsgW = 22;
            int prMsgH = 9;
            if (mx >= (double)prMsgX && mx <= (double)(prMsgX + prMsgW) && my >= (double)prMsgY && my <= (double)(prMsgY + prMsgH)) {
                this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.commandField.setValue("msg %player% Felicitari! Ai castigat " + this.parent.activeReward.getItemStack().getHoverName().getString());
                return true;
            }
        }
        int delBx = this.parent.guiX + 104;
        int delBy = this.parent.guiY + this.parent.guiHeight - 20;
        int delBw = 62;
        int delBh = 14;
        if (mx >= (double)delBx && mx <= (double)(delBx + delBw) && my >= (double)delBy && my <= (double)(delBy + delBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.parent.showDeleteConfirmModal = true;
            return true;
        }
        int dupBx = this.parent.guiX + 168;
        int dupBy = this.parent.guiY + this.parent.guiHeight - 20;
        int dupBw = 62;
        int dupBh = 14;
        if (mx >= (double)dupBx && mx <= (double)(dupBx + dupBw) && my >= (double)dupBy && my <= (double)(dupBy + dupBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            String dupId = this.parent.activeCrate.getId() + "_dup" + new Random().nextInt(100);
            Crate dupCrate = new Crate(dupId, this.parent.activeCrate.getDisplayName() + " (Copie)", this.parent.activeCrate.getKeyItem(), this.parent.activeCrate.getParticles());
            dupCrate.setAnimationType(this.parent.activeCrate.getAnimationType());
            Iterator<CrateReward> delRby = this.parent.activeCrate.getRewards().iterator();
            while (true) {
                if (!delRby.hasNext()) {
                    ClientAccess.SYNCED_CRATES.add(dupCrate);
                    this.parent.selectCrate(dupCrate);
                    ModNetwork.sendToServer(new PacketUpdateCrate(dupCrate));
                    return true;
                }
                CrateReward r = delRby.next();
                dupCrate.addReward(new CrateReward(r.getId(), r.getItemStack().copy(), r.getWeight(), r.getRarity(), r.getHeightOffset(), r.getScale(), r.getWinCommand()));
            }
        }
        int saveBx = this.parent.guiX + 232;
        int saveBy = this.parent.guiY + this.parent.guiHeight - 20;
        int saveBw = 68;
        int saveBh = 14;
        if (mx >= (double)saveBx && mx <= (double)(saveBx + saveBw) && my >= (double)saveBy && my <= (double)(saveBy + saveBh)) {
            this.parent.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
            this.saveActiveCrate();
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        int startX = this.parent.guiX + 104;
        int startY = this.parent.guiY + 84;
        int width = 196;
        int height = 42;
        if (mx >= (double)startX && mx <= (double)(startX + width) && my >= (double)startY && my <= (double)(startY + height)) {
            List<CrateReward> rewards = this.parent.activeCrate.getRewards();
            int maxCols = 9;
            int maxRows = (int)Math.ceil((double)rewards.size() / (double)maxCols);
            if (maxRows > 2) {
                if (delta > 0.0) {
                    if (this.parent.rewardScrollRow > 0) {
                        --this.parent.rewardScrollRow;
                        return true;
                    }
                } else if (delta < 0.0 && this.parent.rewardScrollRow < maxRows - 2) {
                    ++this.parent.rewardScrollRow;
                    return true;
                }
            }
        }
        return false;
    }
}
