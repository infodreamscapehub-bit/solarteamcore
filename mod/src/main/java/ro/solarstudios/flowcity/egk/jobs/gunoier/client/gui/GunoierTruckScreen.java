package ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketRequestGunoierAction;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class GunoierTruckScreen
extends Screen {
    public static final float VIRTUAL_WIDTH = 640.0f;
    public static final float VIRTUAL_HEIGHT = 360.0f;
    private int x;
    private int y;
    private final int guiWidth = 460;
    private final int guiHeight = 248;
    private long lastClickTime = 0L;
    private float animTime = 0.0f;
    private boolean isCompressing = false;
    private float compressionProgress = 0.0f;
    private int pressureBarValue = 120;
    private float compactionRatio = 1.0f;
    private boolean safetyLock = true;
    private String toastMessage = null;
    private long toastExpireTime = 0L;
    private String toastType = "success";

    public GunoierTruckScreen() {
        super((Component)Component.literal((String)"Compartiment Camion"));
    }

    protected void init() {
        super.init();
        Objects.requireNonNull(this);
        this.x = (int)((640.0f - 460.0f) / 2.0f);
        Objects.requireNonNull(this);
        this.y = (int)((360.0f - 248.0f) / 2.0f);
        this.isCompressing = false;
        this.compressionProgress = 0.0f;
        this.compactionRatio = 1.0f;
        this.pressureBarValue = this.getTargetBaselinePressure();
    }

    private int getTargetBaselinePressure() {
        int maxB = Math.max(1, ClientAccess.gunoierMaxBags);
        float fillRatio = Math.min(1.0f, (float)ClientAccess.gunoierLoadedBags / (float)maxB);
        return 100 + Math.round(fillRatio * 120.0f);
    }

    public void tick() {
        super.tick();
        if (this.isCompressing) {
            this.compressionProgress += 0.05f;
            this.pressureBarValue = 240;
            if (this.compressionProgress >= 1.0f) {
                this.isCompressing = false;
                this.compressionProgress = 0.0f;
                this.compactionRatio = Math.min(3.0f, this.compactionRatio + 0.4f);
                this.pressureBarValue = 90;
                ModNetwork.sendToServer(new PacketRequestGunoierAction("COMPRESS"));
                this.playLocalSound(SoundEvents.ANVIL_USE, 0.8f);
                this.showToast("Compresare finalizata! Spatiu eliberat cu 30%.", "success");
            }
        } else {
            int targetPressure = this.getTargetBaselinePressure();
            if (this.pressureBarValue < targetPressure) {
                ++this.pressureBarValue;
            }
            if (this.pressureBarValue > targetPressure) {
                --this.pressureBarValue;
            }
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.animTime = (float)(System.currentTimeMillis() % 100000L) / 1000.0f;
        this.renderBackground(g);
        float scale = (float)this.width / 640.0f;
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        this.drawVirtualLayout(g, mx, my, partialTick);
        super.render(g, mx, my, partialTick);
        g.pose().popPose();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = (float)this.width / 640.0f;
        double vMouseX = mouseX / (double)scale;
        double vMouseY = mouseY / (double)scale;
        if (this.isCompressing) {
            return false;
        }
        int closeBtnX = this.x + 460 - 18;
        int closeBtnY = this.y + 8;
        if (vMouseX >= (double)closeBtnX && vMouseX <= (double)(closeBtnX + 12) && vMouseY >= (double)closeBtnY && vMouseY <= (double)(closeBtnY + 12)) {
            this.playLocalSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.0f);
            this.onClose();
            return true;
        }
        int btn1X = this.x + 15;
        int btn1Y = this.y + 185;
        if (this.canGetBag() && vMouseX >= (double)btn1X && vMouseX <= (double)(btn1X + 135) && vMouseY >= (double)btn1Y && vMouseY <= (double)(btn1Y + 48)) {
            this.triggerGetBag();
            return true;
        }
        int btn2X = this.x + 162;
        int btn2Y = this.y + 185;
        if (this.canCompress() && vMouseX >= (double)btn2X && vMouseX <= (double)(btn2X + 135) && vMouseY >= (double)btn2Y && vMouseY <= (double)(btn2Y + 48)) {
            this.triggerCompress();
            return true;
        }
        int btn3X = this.x + 310;
        int btn3Y = this.y + 185;
        if (this.canUnload() && vMouseX >= (double)btn3X && vMouseX <= (double)(btn3X + 135) && vMouseY >= (double)btn3Y && vMouseY <= (double)(btn3Y + 48)) {
            this.triggerUnload();
            return true;
        }
        return super.mouseClicked(vMouseX, vMouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.isCompressing) {
            return false;
        }
        if (keyCode == 69) {
            if (this.canGetBag()) {
                this.triggerGetBag();
                return true;
            }
        } else if (keyCode == 71) {
            if (this.canCompress()) {
                this.triggerCompress();
                return true;
            }
        } else if (keyCode == 72 && this.canUnload()) {
            this.triggerUnload();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawVirtualLayout(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderUtils.drawGlassPanel(graphics, this.x, this.y, 460, 248, -586412265, -14800581);
        graphics.fill(this.x, this.y + 2, this.x + 3, this.y + 248 - 2, -15681151);
        int closeBtnX = this.x + 460 - 18;
        int closeBtnY = this.y + 8;
        boolean hoverClose = mouseX >= closeBtnX && mouseX <= closeBtnX + 12 && mouseY >= closeBtnY && mouseY <= closeBtnY + 12;
        graphics.drawString(this.font, "x", closeBtnX, closeBtnY, hoverClose ? -1096636 : -7035976, false);
        graphics.drawString(this.font, "ECO-COMPACT 4000", this.x + 16, this.y + 12, -1, true);
        graphics.drawString(this.font, "SISTEM DE MANIPULARE SI COMPRESARE DESEURI", this.x + 16, this.y + 24, -7035976, false);
        graphics.drawString(this.font, "MOTOR: PORNIT", this.x + 460 - 110, this.y + 12, -15681151, false);
        graphics.drawString(this.font, "STATUS: CONECTAT", this.x + 460 - 110, this.y + 22, -16337196, false);
        graphics.fill(this.x + 10, this.y + 38, this.x + 460 - 10, this.y + 39, 540557650);
        int leftX = this.x + 15;
        int leftY = this.y + 48;
        int leftW = 255;
        int leftH = 125;
        int rightX = this.x + 280;
        int rightY = this.y + 48;
        int rightW = 165;
        int rightH = 125;
        RenderUtils.drawGlassPanel(graphics, leftX, leftY, leftW, leftH, -1878192879, 1075718459);
        graphics.drawString(this.font, "Nivel Umplere Container", leftX + 10, leftY + 8, -7035976, false);
        int maxB = Math.max(1, ClientAccess.gunoierMaxBags);
        int currentWeight = ClientAccess.gunoierLoadedBags * 200;
        int maxWeight = maxB * 200;
        String capText = currentWeight + " / " + maxWeight + " KG";
        graphics.drawString(this.font, capText, leftX + leftW - this.font.width(capText) - 10, leftY + 8, -16337196, true);
        float capacityPercent = (float)ClientAccess.gunoierLoadedBags / (float)maxB;
        int barColor = -15681151;
        if (capacityPercent >= 1.0f) {
            barColor = -1096636;
        } else if (capacityPercent >= 0.8f) {
            barColor = -680437;
        }
        RenderUtils.drawProgressBar(graphics, leftX + 10, leftY + 20, leftW - 20, 10, capacityPercent, -15656921, barColor, barColor);
        if (this.isCompressing) {
            int stripeOffset;
            int fillW = (int)((float)(leftW - 20) * capacityPercent);
            for (int sx = stripeOffset = (int)(this.animTime * 30.0f) % 12; sx < fillW; sx += 12) {
                graphics.fill(leftX + 10 + sx, leftY + 20, leftX + 10 + Math.min(fillW, sx + 4), leftY + 30, 0x40FFFFFF);
            }
        }
        graphics.drawString(this.font, "PROCENTAJ OCUPAT:", leftX + 10, leftY + 34, -10193781, false);
        int percentage = Math.round(capacityPercent * 100.0f);
        graphics.drawString(this.font, percentage + "%", leftX + 120, leftY + 34, barColor, true);
        int gaugeY = leftY + 48;
        RenderUtils.drawGlassPanel(graphics, leftX + 10, gaugeY, 110, 68, 1611205908, 540557650);
        graphics.drawString(this.font, "PRESIUNE", leftX + 15, gaugeY + 6, -1, false);
        graphics.drawString(this.font, this.pressureBarValue + " BAR", leftX + 15, gaugeY + 18, -680437, true);
        RenderUtils.drawProgressBar(graphics, leftX + 15, gaugeY + 30, 100, 6, (float)this.pressureBarValue / 250.0f, -15921903, -680437, -278748);
        String pressureStatus = "STARE: OPTIMA";
        int pressureStatusColor = -15681151;
        if (this.pressureBarValue > 220) {
            pressureStatus = "STARE: LIMITA";
            pressureStatusColor = -1096636;
        }
        graphics.drawString(this.font, pressureStatus, leftX + 15, gaugeY + 42, pressureStatusColor, false);
        RenderUtils.drawGlassPanel(graphics, leftX + 135, gaugeY, 110, 68, 1611205908, 540557650);
        graphics.drawString(this.font, "COMPACTARE", leftX + 140, gaugeY + 6, -1, false);
        graphics.drawString(this.font, String.format("%.1fx", Float.valueOf(this.compactionRatio)), leftX + 140, gaugeY + 18, -15681151, true);
        graphics.pose().pushPose();
        float detailScale = 0.8f;
        graphics.pose().scale(detailScale, detailScale, 1.0f);
        int tx = Math.round((float)(leftX + 140) / detailScale);
        int ty1 = Math.round((float)(gaugeY + 34) / detailScale);
        int ty2 = Math.round((float)(gaugeY + 44) / detailScale);
        graphics.drawString(this.font, "EFICIENTA DENSITATE", tx, ty1, -10193781, false);
        graphics.drawString(this.font, this.compactionRatio > 1.0f ? "EFICIENTA: MAX" : "EFICIENTA: STD", tx, ty2, -16337196, false);
        graphics.pose().popPose();
        RenderUtils.drawGlassPanel(graphics, rightX, rightY, rightW, rightH, -1878192879, 1075718459);
        graphics.drawString(this.font, "SACI COLECTATI", rightX + 10, rightY + 8, -7035976, false);
        String bagsStr = String.format("%02d / %02d", ClientAccess.gunoierLoadedBags, ClientAccess.gunoierMaxBags);
        graphics.drawString(this.font, bagsStr, rightX + rightW - this.font.width(bagsStr) - 10, rightY + 8, -1, true);
        int payBoxX = rightX + 10;
        int payBoxY = rightY + 22;
        int payBoxW = rightW - 20;
        int payBoxH = 38;
        RenderUtils.drawGlassPanel(graphics, payBoxX, payBoxY, payBoxW, payBoxH, 0x40000000, 540557650);
        graphics.drawCenteredString(this.font, "CASTIG ESTIMAT", payBoxX + payBoxW / 2, payBoxY + 5, -10193781);
        int payBadgeW = 75;
        int payBadgeH = 13;
        int payBadgeX = payBoxX + (payBoxW - payBadgeW) / 2;
        int payBadgeY = payBoxY + 18;
        int payGlowBg = 621853057;
        int payGlowBorder = 1611708801;
        RenderUtils.drawGlassPanel(graphics, payBadgeX, payBadgeY, payBadgeW, payBadgeH, payGlowBg, payGlowBorder);
        graphics.pose().pushPose();
        float payScale = 0.8f;
        graphics.pose().scale(payScale, payScale, 1.0f);
        int txP = Math.round(((float)payBadgeX + (float)payBadgeW / 2.0f) / payScale);
        int tyP = Math.round((float)(payBadgeY + 3) / payScale);
        int payout = ClientAccess.gunoierLoadedBags * 50;
        graphics.drawCenteredString(this.font, "$" + payout, txP, tyP, -15681151);
        graphics.pose().popPose();
        int statusBoxX = rightX + 10;
        int statusBoxY = rightY + 65;
        int statusBoxW = rightW - 20;
        int statusBoxH = 51;
        RenderUtils.drawGlassPanel(graphics, statusBoxX, statusBoxY, statusBoxW, statusBoxH, 0x40000000, 540557650);
        int dotColor = -15681151;
        Object statusText = "PREGATIT";
        if (capacityPercent >= 1.0f) {
            dotColor = -1096636;
            statusText = "CONTAINER PLIN";
        } else if (this.isCompressing) {
            dotColor = -680437;
            int compPct = Math.round(this.compressionProgress * 100.0f);
            statusText = "COMPRESARE " + compPct + "%";
        } else if (capacityPercent >= 0.8f) {
            dotColor = -680437;
            statusText = "RECOM. COMP.";
        }
        graphics.drawCenteredString(this.font, "STARE SISTEM", statusBoxX + statusBoxW / 2, statusBoxY + 8, -10193781);
        int badgeW = 95;
        int badgeH = 15;
        int badgeX = statusBoxX + (statusBoxW - badgeW) / 2;
        int badgeY = statusBoxY + 24;
        int glowBgColor = 0x25000000 | dotColor & 0xFFFFFF;
        int glowBorderColor = 0x60000000 | dotColor & 0xFFFFFF;
        RenderUtils.drawGlassPanel(graphics, badgeX, badgeY, badgeW, badgeH, glowBgColor, glowBorderColor);
        graphics.pose().pushPose();
        float textScale = 0.8f;
        graphics.pose().scale(textScale, textScale, 1.0f);
        int txS = Math.round(((float)badgeX + (float)badgeW / 2.0f) / textScale);
        int tyS = Math.round((float)(badgeY + 4) / textScale);
        graphics.drawCenteredString(this.font, (String)statusText, txS, tyS, dotColor);
        graphics.pose().popPose();
        int btn1X = this.x + 15;
        int btn2X = this.x + 162;
        int btn3X = this.x + 310;
        int btnY = this.y + 185;
        this.drawCyberButton(graphics, btn1X, btnY, 135, 48, "INCARCA SAC GUNOI", "+1 Sac / Ia Sac Gol", null, -15681151, mouseX, mouseY, this.canGetBag());
        String compressSub = this.isCompressing ? "Compresare..." : "Reduce volumul 30%";
        this.drawCyberButton(graphics, btn2X, btnY, 135, 48, "COMPRESARE", compressSub, "[G]", -680437, mouseX, mouseY, this.canCompress());
        this.drawCyberButton(graphics, btn3X, btnY, 135, 48, "EVACUARE", "Goleste containerul", "[H]", -16337196, mouseX, mouseY, this.canUnload());
        graphics.fill(this.x + 10, this.y + 240, this.x + 460 - 10, this.y + 241, 540557650);
        if (this.toastMessage != null && System.currentTimeMillis() < this.toastExpireTime) {
            this.drawToastNotification(graphics);
        } else {
            this.toastMessage = null;
        }
    }

    private void drawCyberButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String title, String subtext, String keyBadge, int themeColor, int mx, int my, boolean enabled) {
        int titleColor;
        boolean hover;
        hover = enabled && mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
        int alpha = hover ? 221 : (enabled ? 144 : 48);
        int bgColor = alpha << 24 | themeColor & 0xFFFFFF;
        int borderColor = enabled ? (hover ? -1 : 0x40000000 | themeColor & 0xFFFFFF) : 541545833;
        RenderUtils.drawGlassPanel(graphics, bx, by, bw, bh, bgColor, borderColor);
        int highlightColor = enabled ? (hover ? -1 : Integer.MIN_VALUE | themeColor & 0xFFFFFF) : 541545833;
        graphics.fill(bx + 2, by + bh - 3, bx + bw - 2, by + bh - 1, highlightColor);
        if (enabled && keyBadge != null) {
            int badgeW = this.font.width(keyBadge) + 6;
            int badgeX = bx + bw - badgeW - 4;
            int badgeY = by + 4;
            graphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 9, Integer.MIN_VALUE);
            graphics.renderOutline(badgeX, badgeY, badgeW, 9, 0x40FFFFFF);
            graphics.drawString(this.font, keyBadge, badgeX + 3, badgeY + 1, -1906448, false);
        }
        int titleY = by + 12;
        titleColor = enabled ? -1 : -10193781;
        int subColor = enabled ? (hover ? -1 : -7035976) : -12102295;
        graphics.drawCenteredString(this.font, title, bx + bw / 2, titleY, titleColor);
        graphics.drawCenteredString(this.font, subtext, bx + bw / 2, titleY + 12, subColor);
    }

    private void drawToastNotification(GuiGraphics graphics) {
        int toastW = 190;
        int toastH = 34;
        int toastX = 640 - toastW - 10;
        int toastY = 360 - toastH - 10;
        int themeColor = -15681151;
        if ("warning".equals(this.toastType)) {
            themeColor = -680437;
        } else if ("info".equals(this.toastType)) {
            themeColor = -16337196;
        }
        long remaining = this.toastExpireTime - System.currentTimeMillis();
        if (remaining < 300L) {
            toastY += (int)((float)(300L - remaining) * 0.2f);
        } else if (remaining > 2700L) {
            toastY += (int)((float)(remaining - 2700L) * 0.2f);
        }
        RenderUtils.drawGlassPanel(graphics, toastX, toastY, toastW, toastH, -301000918, themeColor);
        graphics.fill(toastX, toastY + 1, toastX + 3, toastY + toastH - 1, themeColor);
        graphics.fill(toastX + 10, toastY + 13, toastX + 16, toastY + 19, themeColor);
        Object trimmedMsg = this.toastMessage;
        if (this.font.width((String)trimmedMsg) > toastW - 35) {
            trimmedMsg = this.font.plainSubstrByWidth((String)trimmedMsg, toastW - 40) + "...";
        }
        graphics.drawString(this.font, (String)trimmedMsg, toastX + 24, toastY + 13, -1906448, false);
    }

    private boolean canGetBag() {
        boolean hasDest;
        Minecraft mc = Minecraft.getInstance();
        boolean hasEmptyBag = false;
        boolean hasFullBag = false;
        if (mc.player != null) {
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); ++i) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.is((Item)ModItems.GARBAGE_BAG_EMPTY.get())) {
                    hasEmptyBag = true;
                }
                if (!stack.is((Item)ModItems.GARBAGE_BAG_FULL.get())) continue;
                hasFullBag = true;
            }
        }
        double distToContainerSq = 0.0;
        hasDest = !ClientAccess.gunoierDestName.isEmpty() && !ClientAccess.gunoierDestName.equals("Rampa de gunoi");
        if (hasDest && mc.player != null) {
            distToContainerSq = mc.player.distanceToSqr(ClientAccess.gunoierDestX, ClientAccess.gunoierDestY, ClientAccess.gunoierDestZ);
        }
        boolean isCloseToContainer = !hasDest || distToContainerSq <= 225.0;
        return !hasEmptyBag && !hasFullBag && ClientAccess.gunoierLoadedBags < ClientAccess.gunoierMaxBags && isCloseToContainer;
    }

    private boolean canCompress() {
        boolean hasDest;
        Minecraft mc = Minecraft.getInstance();
        boolean hasFullBag = false;
        if (mc.player != null) {
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); ++i) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (stack.isEmpty() || !stack.is((Item)ModItems.GARBAGE_BAG_FULL.get())) continue;
                hasFullBag = true;
            }
        }
        double distToContainerSq = 0.0;
        hasDest = !ClientAccess.gunoierDestName.isEmpty() && !ClientAccess.gunoierDestName.equals("Rampa de gunoi");
        if (hasDest && mc.player != null) {
            distToContainerSq = mc.player.distanceToSqr(ClientAccess.gunoierDestX, ClientAccess.gunoierDestY, ClientAccess.gunoierDestZ);
        }
        boolean isCloseToContainer = !hasDest || distToContainerSq <= 225.0;
        return hasFullBag && ClientAccess.gunoierLoadedBags < ClientAccess.gunoierMaxBags && isCloseToContainer;
    }

    private boolean canUnload() {
        boolean isAtDumpsite = "Rampa de gunoi".equals(ClientAccess.gunoierDestName);
        return isAtDumpsite && ClientAccess.gunoierLoadedBags > 0;
    }

    private void triggerGetBag() {
        long now = System.currentTimeMillis();
        if (now - this.lastClickTime < 1000L) {
            return;
        }
        this.lastClickTime = now;
        this.playLocalSound(SoundEvents.ITEM_PICKUP, 1.2f);
        ModNetwork.sendToServer(new PacketRequestGunoierAction("GET_EMPTY_BAG"));
        this.showToast("Sac gol adaugat in inventar!", "success");
    }

    private void triggerCompress() {
        long now = System.currentTimeMillis();
        if (now - this.lastClickTime < 1000L) {
            return;
        }
        this.lastClickTime = now;
        this.isCompressing = true;
        this.compressionProgress = 0.0f;
        this.playLocalSound(SoundEvents.PISTON_EXTEND, 0.7f);
    }

    private void triggerUnload() {
        long now = System.currentTimeMillis();
        if (now - this.lastClickTime < 1000L) {
            return;
        }
        this.lastClickTime = now;
        int finalEarnings = ClientAccess.gunoierLoadedBags * 50;
        this.playLocalSound(SoundEvents.BARREL_CLOSE, 0.9f);
        ClientAccess.gunoierLoadedBags = 0;
        this.compactionRatio = 1.0f;
        this.pressureBarValue = 100;
        ModNetwork.sendToServer(new PacketRequestGunoierAction("UNLOAD_TRUCK"));
        this.showToast("Evacuare reusita! Incasat: $" + finalEarnings, "success");
    }

    private void showToast(String message, String type) {
        this.toastMessage = message;
        this.toastType = type;
        this.toastExpireTime = System.currentTimeMillis() + 3000L;
    }

    private void playLocalSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
    }

    private void playLocalSound(Holder<SoundEvent> sound, float pitch) {
        this.playLocalSound((SoundEvent)sound.value(), pitch);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
