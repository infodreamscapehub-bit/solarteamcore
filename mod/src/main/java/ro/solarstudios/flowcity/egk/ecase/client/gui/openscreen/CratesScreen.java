package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CardFlipAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.Chest3DAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CrateAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.RadialSpinAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.RouletteAnimation;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.block.ModBlocks;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketCrateGuiClosed;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketRequestOpenCrate;

public class CratesScreen
extends Screen {
    Crate activeCrate = null;
    final int guiWidth = 360;
    final int guiHeight = 260;
    int guiX;
    int guiY;
    float scaleFactor = 1.0f;
    boolean isSpinning = false;
    long spinStartTime = 0L;
    CrateReward winningReward = null;
    boolean showWinnerModal = false;
    private CrateAnimation activeAnimation = null;
    private double scrollAmount = 0.0;

    public CratesScreen() {
        this("");
    }

    public CratesScreen(String preselectedCrateId) {
        super((Component)Component.literal((String)"eCase Premium"));
        if (!ClientAccess.SYNCED_CRATES.isEmpty()) {
            this.activeCrate = ClientAccess.SYNCED_CRATES.get(0);
            if (preselectedCrateId != null && !preselectedCrateId.isEmpty()) {
                for (Crate c : ClientAccess.SYNCED_CRATES) {
                    if (!c.getId().equalsIgnoreCase(preselectedCrateId)) continue;
                    this.activeCrate = c;
                    break;
                }
            }
        }
    }

    private void updateLayout() {
        int windowHeight = Minecraft.getInstance().getWindow().getHeight();
        int desiredPhysicalHeight = (int)((double)windowHeight * 0.85);
        float desiredScale = (float)desiredPhysicalHeight / 260.0f;
        float currentGuiScale = (float)Minecraft.getInstance().getWindow().getGuiScale();
        this.scaleFactor = desiredScale / Math.max(1.0f, currentGuiScale);
        float scaledWidth = (float)this.width / this.scaleFactor;
        float scaledHeight = (float)this.height / this.scaleFactor;
        this.guiX = (int)((scaledWidth - 360.0f) / 2.0f);
        this.guiY = (int)((scaledHeight - 260.0f) / 2.0f);
    }

    protected void init() {
        this.updateLayout();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        long duration;
        this.renderBackground(graphics);
        int adjMouseX = (int)((float)mouseX / this.scaleFactor);
        int adjMouseY = (int)((float)mouseY / this.scaleFactor);
        long elapsed = 0L;
        float progress = 0.0f;
        if (this.isSpinning && (progress = (float)(elapsed = System.currentTimeMillis() - this.spinStartTime) / (float)(duration = this.getSpinDuration())) > 1.0f) {
            progress = 1.0f;
        }
        graphics.pose().pushPose();
        graphics.pose().scale(this.scaleFactor, this.scaleFactor, 1.0f);
        this.drawSemiTransparentPanel(graphics, this.guiX, this.guiY, 360, 260);
        this.drawHeader(graphics);
        if (this.isSpinning && this.activeAnimation != null) {
            this.activeAnimation.render(graphics, this, adjMouseX, adjMouseY, partialTicks, elapsed, progress);
        } else {
            this.drawCratePreviewHeader(graphics, adjMouseX, adjMouseY);
            CrateReward hoveredReward = this.drawDropsGrid(graphics, adjMouseX, adjMouseY);
            if (hoveredReward != null && !this.showWinnerModal) {
                graphics.renderTooltip(this.font, hoveredReward.getItemStack(), adjMouseX, adjMouseY);
            }
        }
        if (this.showWinnerModal && this.winningReward != null) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 300.0f);
            this.drawWinnerModal(graphics, adjMouseX, adjMouseY);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }

    private void drawSemiTransparentPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 2, y + h, x + w + 2, y + h + 2, -1442840576);
        graphics.fill(x + w, y + 2, x + w + 2, y + h, -1442840576);
        graphics.fill(x, y, x + w, y + h, -670233326);
        this.renderOutline(graphics, x, y, w, h, -13882059);
        this.renderOutline(graphics, x + 1, y + 1, w - 2, h - 2, -16711766);
        this.renderOutline(graphics, x + 2, y + 2, w - 4, h - 4, -15461350);
    }

    private void drawHeader(GuiGraphics graphics) {
        if (this.activeCrate == null) {
            return;
        }
        String title = this.activeCrate.getDisplayName();
        graphics.drawString(this.font, title, this.guiX + 12, this.guiY + 10, -1, true);
        int keyCount = this.getKeyCountFor(this.activeCrate);
        String keyText = "Chei: " + (keyCount == 999 ? "\u221e" : String.valueOf(keyCount));
        int kw = this.font.width(keyText);
        graphics.drawString(this.font, keyText, this.guiX + 360 - 12 - kw, this.guiY + 10, -16711766, true);
    }

    private void drawCratePreviewHeader(GuiGraphics graphics, int mx, int my) {
        int keyColor;
        Object keyLabel;
        if (this.activeCrate == null) {
            return;
        }
        int headerX = this.guiX + 10;
        int headerY = this.guiY + 28;
        int headerW = 340;
        int headerH = 80;
        graphics.fill(headerX, headerY, headerX + headerW, headerY + headerH, 437523486);
        this.renderOutline(graphics, headerX, headerY, headerW, headerH, -13882059);
        int crateBoxX = headerX + 10;
        int crateBoxY = headerY + 10;
        int crateBoxW = 60;
        int crateBoxH = 60;
        graphics.fill(crateBoxX, crateBoxY, crateBoxX + crateBoxW, crateBoxY + crateBoxH, 0x50050508);
        this.renderOutline(graphics, crateBoxX, crateBoxY, crateBoxW, crateBoxH, -16711766);
        graphics.pose().pushPose();
        float previewScale = 2.8f;
        float floatBob = (float)Math.sin((double)System.currentTimeMillis() / 250.0) * 2.0f;
        graphics.pose().translate((float)crateBoxX + (float)crateBoxW / 2.0f, (float)crateBoxY + (float)crateBoxH / 2.0f + floatBob + 2.0f, 100.0f);
        graphics.pose().scale(previewScale, previewScale, 1.0f);
        graphics.pose().translate(-8.0f, -8.0f, 0.0f);
        graphics.renderFakeItem(new ItemStack((ItemLike)ModBlocks.CRATE_BLOCK_ITEM.get()), 0, 0);
        graphics.pose().popPose();
        int infoX = crateBoxX + crateBoxW + 15;
        graphics.drawString(this.font, this.activeCrate.getDisplayName(), infoX, headerY + 14, -1, true);
        String keyReg = this.activeCrate.getKeyItem();
        boolean requiresKey = keyReg != null && !keyReg.isEmpty() && !keyReg.equalsIgnoreCase("NONE");
        ItemStack keyStack = ItemStack.EMPTY;
        if (requiresKey) {
            ResourceLocation loc = new ResourceLocation(keyReg);
            Item keyItem = (Item)ForgeRegistries.ITEMS.getValue(loc);
            if (keyItem != null) {
                keyStack = new ItemStack((ItemLike)keyItem);
                Object displayName = keyStack.getHoverName().getString();
                if (((String)displayName).length() > 18) {
                    displayName = ((String)displayName).substring(0, 16) + "..";
                }
                keyLabel = "Cheie: " + (String)displayName;
            } else {
                Object shortReg;
                Object object = shortReg = keyReg.contains(":") ? keyReg.split(":")[1] : keyReg;
                if (((String)shortReg).length() > 18) {
                    shortReg = ((String)shortReg).substring(0, 16) + "..";
                }
                keyLabel = "Cheie: " + (String)shortReg;
            }
            int keysOwned = this.getKeyCountFor(this.activeCrate);
            keyColor = keysOwned > 0 || keysOwned == 999 ? -16711766 : -43691;
        } else {
            keyLabel = "Cheie: \u221e";
            keyColor = -16711766;
        }
        graphics.drawString(this.font, (String)keyLabel, infoX, headerY + 32, keyColor, true);
        if (!keyStack.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate((float)(infoX + this.font.width((String)keyLabel) + 5), (float)(headerY + 28), 100.0f);
            graphics.pose().scale(0.8f, 0.8f, 1.0f);
            graphics.renderFakeItem(keyStack, 0, 0);
            graphics.pose().popPose();
        }
        String animTag = "Animatie: " + this.activeCrate.getAnimationType();
        graphics.drawString(this.font, animTag, infoX, headerY + 50, -7434605, true);
        this.drawOpenButton(graphics, mx, my, headerX + headerW - 120, headerY + headerH / 2 - 10);
    }

    private void drawOpenButton(GuiGraphics graphics, int mx, int my, int bx, int by) {
        Object label;
        int btnBg;
        if (this.activeCrate == null) {
            return;
        }
        int btnW = 110;
        int btnH = 20;
        int keyCount = this.getKeyCountFor(this.activeCrate);
        boolean hasKey = keyCount > 0;
        boolean hoverBtn = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
        int textCol = -1;
        if (this.isSpinning) {
            btnBg = -14671835;
            textCol = -7434605;
            label = "EXTRAGERE..";
        } else if (hasKey) {
            btnBg = hoverBtn ? -16711766 : -16731273;
            textCol = -1;
            label = "DESCHIDE (" + String.valueOf(keyCount == 999 ? "\u221e" : Integer.valueOf(keyCount)) + ")";
        } else {
            btnBg = hoverBtn ? -9825003 : -11923440;
            label = "FARA CHEIE (0)";
        }
        graphics.fill(bx, by, bx + btnW, by + btnH, btnBg);
        this.renderOutline(graphics, bx, by, btnW, btnH, hoverBtn ? -1 : -13882059);
        graphics.drawCenteredString(this.font, (String)label, bx + btnW / 2, by + btnH / 2 - 4, textCol);
    }

    private CrateReward drawDropsGrid(GuiGraphics graphics, int mx, int my) {
        if (this.activeCrate == null) {
            return null;
        }
        int gridX = this.guiX + 18;
        int gridY = this.guiY + 122;
        int cols = 8;
        int cellW = 28;
        int cellH = 28;
        int gapX = 12;
        int stepX = cellW + gapX;
        int stepY = cellH + 14;
        List<CrateReward> rewards = this.activeCrate.getRewards();
        if (rewards.isEmpty()) {
            return null;
        }
        int clipX1 = (int)((float)this.guiX * this.scaleFactor);
        int clipY1 = (int)((float)gridY * this.scaleFactor);
        int clipX2 = (int)((float)(this.guiX + 360) * this.scaleFactor);
        int clipY2 = (int)((float)(this.guiY + 260 - 10) * this.scaleFactor);
        graphics.enableScissor(clipX1, clipY1, clipX2, clipY2);
        CrateReward hovered = null;
        int i = 0;
        while (true) {
            if (i >= rewards.size()) {
                graphics.disableScissor();
                return hovered;
            }
            CrateReward reward = rewards.get(i);
            int c = i % cols;
            int r = i / cols;
            int bx = gridX + c * stepX;
            int by = gridY + r * stepY - (int)this.scrollAmount;
            graphics.fill(bx, by, bx + cellW, by + cellH, -15461350);
            this.renderOutline(graphics, bx, by, cellW, cellH, this.getRarityColor(reward.getRarity()));
            graphics.renderFakeItem(reward.getItemStack(), bx + cellW / 2 - 8, by + cellH / 2 - 8);
            if (reward.getItemStack().getCount() > 1) {
                graphics.pose().pushPose();
                graphics.pose().translate(0.0f, 0.0f, 200.0f);
                graphics.drawString(this.font, String.valueOf(reward.getItemStack().getCount()), bx + cellW - 10, by + cellH - 10, -1);
                graphics.pose().popPose();
            }
            graphics.pose().pushPose();
            graphics.pose().translate((double)bx + (double)cellW / 2.0, (double)(by + cellH) + 2.0, 100.0);
            graphics.pose().scale(0.7f, 0.7f, 1.0f);
            String pctStr = reward.getFormattedWeight();
            int tw = this.font.width(pctStr);
            graphics.drawString(this.font, pctStr, -tw / 2, 0, -7434605, false);
            graphics.pose().popPose();
            if (mx >= bx && mx <= bx + cellW && my >= by && my <= by + cellH && my >= gridY && my <= this.guiY + 260 - 10) {
                hovered = reward;
            }
            ++i;
        }
    }

    private void drawWinnerModal(GuiGraphics graphics, int mx, int my) {
        int modalW = 200;
        int modalH = 150;
        int mx1 = this.guiX + 180 - modalW / 2;
        int my1 = this.guiY + 130 - modalH / 2;
        int itemCenterX = mx1 + modalW / 2;
        int itemCenterY = my1 + 60;
        int rarityColor = this.getRarityColor(this.winningReward.getRarity());
        double time = (double)System.currentTimeMillis() / 1000.0;
        graphics.fill(-this.guiX, -this.guiY, (int)((float)this.width / this.scaleFactor) + 100, (int)((float)this.height / this.scaleFactor) + 100, -586873592);
        graphics.fill(mx1, my1, mx1 + modalW, my1 + modalH, -99807982);
        this.renderOutline(graphics, mx1, my1, modalW, modalH, rarityColor);
        this.renderOutline(graphics, mx1 + 1, my1 + 1, modalW - 2, modalH - 2, 0x40FFFFFF & rarityColor);
        float titlePulse = 1.0f + 0.04f * (float)Math.sin(time * 4.0);
        graphics.pose().pushPose();
        graphics.pose().translate((float)itemCenterX, (float)(my1 + 16), 310.0f);
        graphics.pose().scale(titlePulse, titlePulse, 1.0f);
        String winTitle = "AI CASTIGAT!";
        int tw = this.font.width(winTitle);
        graphics.drawString(this.font, winTitle, -tw / 2, 0, -22016, true);
        graphics.pose().popPose();
        graphics.pose().pushPose();
        graphics.pose().translate((float)itemCenterX, (float)itemCenterY, 305.0f);
        int r = rarityColor >> 16 & 0xFF;
        int g = rarityColor >> 8 & 0xFF;
        int b = rarityColor & 0xFF;
        float rotationAngle = (float)(time * 45.0 % 360.0);
        for (int i = 5; i > 0; --i) {
            graphics.pose().pushPose();
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(rotationAngle * (float)(i % 2 == 0 ? 1 : -1) * 0.5f));
            int size = 15 + i * 8;
            int alpha = 40 - i * 6;
            int argb = alpha << 24 | r << 16 | g << 8 | b;
            graphics.fill(-size / 2, -size / 2, size / 2, size / 2, argb);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
        float itemBob = (float)Math.sin(time * 3.0) * 3.0f;
        float itemTilt = (float)Math.sin(time * 2.0) * 6.0f;
        float itemScale = 2.4f;
        graphics.pose().pushPose();
        graphics.pose().translate((float)itemCenterX, (float)itemCenterY + itemBob, 315.0f);
        graphics.pose().scale(itemScale, itemScale, 1.0f);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(itemTilt));
        graphics.pose().translate(-8.0f, -8.0f, 0.0f);
        graphics.renderFakeItem(this.winningReward.getItemStack(), 0, 0);
        graphics.pose().popPose();
        int textY = my1 + 95;
        Object name = this.winningReward.getItemStack().getHoverName().getString();
        if (((String)name).length() > 24) {
            name = ((String)name).substring(0, 22) + "..";
        }
        graphics.drawString(this.font, (String)name, itemCenterX - this.font.width((String)name) / 2, textY, -1, true);
        String rarityText = this.winningReward.getRarity().toUpperCase();
        graphics.drawString(this.font, rarityText, itemCenterX - this.font.width(rarityText) / 2, textY + 12, rarityColor, true);
        int btnW = 60;
        int btnH = 14;
        int bx = itemCenterX - btnW / 2;
        int by = my1 + modalH - btnH - 10;
        boolean hoverClose = mx >= bx && mx <= bx + btnW && my >= by && my <= by + btnH;
        int btnCol = hoverClose ? -16711766 : -14013646;
        int btnBorderCol = hoverClose ? -1 : -12237230;
        int btnTextCol = -1;
        graphics.fill(bx, by, bx + btnW, by + btnH, btnCol);
        this.renderOutline(graphics, bx, by, btnW, btnH, btnBorderCol);
        graphics.drawCenteredString(this.font, "Inchide", bx + btnW / 2, by + btnH / 2 - 4, btnTextCol);
    }

    int getKeyCountFor(Crate crate) {
        String keyReg = crate.getKeyItem();
        if (keyReg == null || keyReg.isEmpty() || keyReg.equalsIgnoreCase("NONE")) {
            return 999;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        if (player.isCreative()) {
            return 999;
        }
        ResourceLocation loc = new ResourceLocation(keyReg);
        Item keyItem = (Item)ForgeRegistries.ITEMS.getValue(loc);
        if (keyItem == null || keyItem == Items.AIR) {
            return 0;
        }
        int count = 0;
        int i = 0;
        while (i < player.getInventory().getContainerSize()) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() == keyItem) {
                count += stack.getCount();
            }
            ++i;
        }
        return count;
    }

    private int getMaxScroll() {
        if (this.activeCrate == null) {
            return 0;
        }
        int size = this.activeCrate.getRewards().size();
        int rows = (int)Math.ceil((double)size / 8.0);
        int gridHeight = rows * 42 - 8;
        int visibleHeight = 128;
        return Math.max(0, gridHeight - visibleHeight);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        this.scrollAmount = Math.max(0.0, Math.min((double)this.getMaxScroll(), this.scrollAmount - delta * 12.0));
        return true;
    }

    public void startRollAnimation(String crateId, int winnerRewardId) {
        for (Crate crate : ClientAccess.SYNCED_CRATES) {
            if (!crate.getId().equalsIgnoreCase(crateId)) continue;
            this.activeCrate = crate;
            break;
        }
        if (this.activeCrate == null) {
            return;
        }
        CrateReward winner = null;
        for (CrateReward r : this.activeCrate.getRewards()) {
            if (r.getId() != winnerRewardId) continue;
            winner = r;
            break;
        }
        if (winner == null) {
            return;
        }
        this.winningReward = winner;
        this.showWinnerModal = false;
        this.isSpinning = true;
        this.spinStartTime = System.currentTimeMillis();
        double d = (new Random().nextDouble() - 0.5) * 16.0;
        String animType = this.activeCrate.getAnimationType();
        this.activeAnimation = "ROULETTE".equalsIgnoreCase(animType) ? new RouletteAnimation() : ("CARD_FLIP".equalsIgnoreCase(animType) ? new CardFlipAnimation() : ("RADIAL_SPIN".equalsIgnoreCase(animType) ? new RadialSpinAnimation() : new Chest3DAnimation()));
        this.activeAnimation.start(this, this.activeCrate, this.winningReward, d);
    }

    long getSpinDuration() {
        if (this.activeCrate != null) {
            String type = this.activeCrate.getAnimationType();
            if ("ROULETTE".equalsIgnoreCase(type)) {
                return 8500L;
            }
            if ("CARD_FLIP".equalsIgnoreCase(type)) {
                return 3000L;
            }
            if ("RADIAL_SPIN".equalsIgnoreCase(type)) {
                return 6000L;
            }
        }
        return 4500L;
    }

    public void tick() {
        if (this.isSpinning && this.activeAnimation != null) {
            this.activeAnimation.tick(this);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.showWinnerModal && this.winningReward != null) {
            int modalW = 200;
            int modalH = 150;
            int mx1 = this.guiX + 180 - modalW / 2;
            int my1 = this.guiY + 130 - modalH / 2;
            int btnW = 60;
            int btnH = 14;
            int bx = mx1 + modalW / 2 - btnW / 2;
            int by = my1 + modalH - btnH - 10;
            double adjMouseX = mouseX / (double)this.scaleFactor;
            double adjMouseY = mouseY / (double)this.scaleFactor;
            if (adjMouseX >= (double)bx && adjMouseX <= (double)(bx + btnW) && adjMouseY >= (double)by && adjMouseY <= (double)(by + btnH)) {
                this.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                this.showWinnerModal = false;
                return true;
            }
            return true;
        }
        if (this.isSpinning) {
            double adjMouseX = mouseX / (double)this.scaleFactor;
            double adjMouseY = mouseY / (double)this.scaleFactor;
            if (this.activeAnimation != null && this.activeAnimation.mouseClicked(this, adjMouseX, adjMouseY, button)) {
                return true;
            }
            return true;
        }
        double adjMouseX = mouseX / (double)this.scaleFactor;
        double adjMouseY = mouseY / (double)this.scaleFactor;
        if (this.activeCrate != null) {
            int headerX = this.guiX + 10;
            int headerY = this.guiY + 28;
            int headerW = 340;
            int btnW = 110;
            int btnH = 20;
            int bx = headerX + headerW - 120;
            int by = headerY + 40 - 10;
            if (adjMouseX >= (double)bx && adjMouseX <= (double)(bx + btnW) && adjMouseY >= (double)by && adjMouseY <= (double)(by + btnH)) {
                if (this.getKeyCountFor(this.activeCrate) > 0) {
                    this.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                    ModNetwork.sendToServer(new PacketRequestOpenCrate(this.activeCrate.getId()));
                } else {
                    this.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.5f);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    void playSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
    }

    void renderOutline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    int getRarityColor(String rarity) {
        return switch (rarity.toUpperCase()) {
            case "UNCOMMON" -> -11141291;
            case "RARE" -> -16723201;
            case "EPIC" -> -2883329;
            case "LEGENDARY" -> -22016;
            default -> -7434605;
        };
    }

    public Font getFont() {
        return this.font;
    }

    public void onClose() {
        ModNetwork.sendToServer(new PacketCrateGuiClosed());
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
    }
}
