package ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Locale;
import java.util.Random;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketClaimPizzaChefPayout;
import org.joml.Matrix4f;

public class PizzaChefPayoutScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private double moneyToCollect = 0.0;
    private int xpToCollect = 0;
    private int itemsCollected = 0;
    private boolean isCollected = false;
    private double displayMoney = 0.0;
    private double displayXp = 0.0;
    private double displayItems = 0.0;
    private double lastFormattedMoney = -1.0;
    private String cachedBaseSalaryStr = "";
    private String cachedBonusPerfStr = "";
    private String cachedBonusSafeStr = "";
    private String cachedBoostLabel = "Job Boost:";
    private String cachedBoostValue = "Inactiv (0%)";
    private int cachedBoostColor = -10193781;
    private String cachedDisplayMoneyStr = "";
    private boolean isAnimating = false;
    private long animationStartTime = 0L;
    private double animStartMoney = 0.0;
    private double animStartXp = 0.0;
    private double animStartItems = 0.0;

    public PizzaChefPayoutScreen() {
        super((Component)Component.literal((String)"Sistem Decontare Job - Pizza Chef"));
    }

    protected void init() {
        super.init();
        this.isCollected = false;
        this.moneyToCollect = ClientAccess.pizzaChefUnpaidMoney;
        this.xpToCollect = ClientAccess.pizzaChefUnpaidXp;
        this.itemsCollected = ClientAccess.pizzaChefUnpaidDelivered;
        this.displayMoney = this.moneyToCollect;
        this.displayXp = this.xpToCollect;
        this.displayItems = this.itemsCollected;
        this.isAnimating = false;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private void playSuccessSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.PLAYER_LEVELUP, (float)0.8f));
    }

    private void playCloseSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.5f));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int btnBg = 0;
        int btn2TextCol;
        String btn2Text;
        int btn2Border;
        boolean hoverBtn2;
        int btn1TextCol;
        String btn1Text;
        int btn1Border;
        boolean hoverBtn1;
        long now = Util.getMillis();
        if (this.isAnimating) {
            long elapsed = now - this.animationStartTime;
            if (elapsed >= 1000L) {
                this.isAnimating = false;
                this.displayMoney = 0.0;
                this.displayXp = 0.0;
                this.displayItems = 0.0;
                this.moneyToCollect = 0.0;
                this.xpToCollect = 0;
                this.itemsCollected = 0;
            } else {
                double pct = (double)elapsed / 1000.0;
                this.displayMoney = this.animStartMoney * (1.0 - pct);
                this.displayXp = this.animStartXp * (1.0 - pct);
                this.displayItems = this.animStartItems * (1.0 - pct);
            }
        } else if (!this.isCollected) {
            this.displayMoney = this.moneyToCollect;
            this.displayXp = this.xpToCollect;
            this.displayItems = this.itemsCollected;
        }
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 150.0f, 100.0f, 180.0f, 183871011);
        this.drawRadialGlow(guiGraphics, 490.0f, 260.0f, 180.0f, 183452740);
        int cardX = 80;
        int cardY = 45;
        int cardW = 480;
        int cardH = 250;
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -299035121, -98956537);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 586524195);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 36, 572401979);
        guiGraphics.fill(cardX, cardY + 36, cardX + cardW, cardY + 37, 871736867);
        guiGraphics.fill(cardX, cardY + 37, cardX + cardW, cardY + 38, 361377822);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 4;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 452306467);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 28, 28, 871736867);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/document.png"), iconFrameX + 4, iconFrameY + 4, 20);
        this.drawScaledString(guiGraphics, "TERMINAL DECONTARE PIZZERIA", cardX + 46, cardY + 10, 0.44f, -678365);
        this.drawScaledString(guiGraphics, "Decontare Pizza Chef", cardX + 46, cardY + 19, 0.85f, -1);
        int closeBtnX = cardX + cardW - 32;
        int closeBtnY = cardY + 8;
        boolean hoverClose = virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + 20 && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + 20;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        guiGraphics.fill(closeBtnX, closeBtnY, closeBtnX + 20, closeBtnY + 20, closeBgCol);
        this.renderThinBorder(guiGraphics, closeBtnX, closeBtnY, 20, 20, closeBorderCol);
        float xScale = 1.1f;
        float xTextX = (float)closeBtnX + (20.0f - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + (20.0f - 9.0f * xScale) / 2.0f;
        this.drawScaledString(guiGraphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int col1X = cardX + 12;
        int col1Y = cardY + 48;
        int col1W = 168;
        int col1H = 154;
        guiGraphics.fill(col1X, col1Y, col1X + col1W, col1Y + col1H, 570557975);
        this.renderThinBorder(guiGraphics, col1X, col1Y, col1W, col1H, 529226998);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/list.png"), col1X + 8, col1Y + 6, 12);
        this.drawScaledString(guiGraphics, "DETALII SUME ACUMULATE", col1X + 24, col1Y + 8, 0.58f, -7035976);
        if (this.displayMoney != this.lastFormattedMoney) {
            double baseSalary = this.displayMoney * 0.65;
            long seed = (long)(this.displayMoney * 100.0) + (long)(Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getUUID().hashCode() : 0);
            Random rand = new Random(seed);
            double perfMult = 0.22 + rand.nextDouble() * 0.06;
            double bonusPerf = this.displayMoney * perfMult;
            double safeMult = 0.08 + rand.nextDouble() * 0.04;
            double bonusSafe = this.displayMoney * safeMult;
            int boostPct = ClientAccess.pizzaChefBoostPercent;
            if (boostPct > 0) {
                this.cachedBoostLabel = "Job Boost (+" + boostPct + "%):";
                this.cachedBoostValue = "+ " + boostPct + "% Activ";
                this.cachedBoostColor = -13315175;
            } else {
                this.cachedBoostLabel = "Job Boost:";
                this.cachedBoostValue = "Inactiv (0%)";
                this.cachedBoostColor = -10193781;
            }
            this.cachedBaseSalaryStr = this.formatCurrency(baseSalary);
            this.cachedBonusPerfStr = "+ " + this.formatCurrency(bonusPerf);
            this.cachedBonusSafeStr = "+ " + this.formatCurrency(bonusSafe);
            this.cachedDisplayMoneyStr = this.formatCurrency(this.displayMoney);
            this.lastFormattedMoney = this.displayMoney;
        }
        int rowY = col1Y + 22;
        this.drawRow(guiGraphics, "Salariu de baza:", this.cachedBaseSalaryStr, col1X + 8, rowY, -7035976, -1906448);
        this.drawRow(guiGraphics, "Bonus Reteta:", this.cachedBonusPerfStr, col1X + 8, rowY += 15, -7035976, -13315175);
        this.drawRow(guiGraphics, "Bonus Calitate:", this.cachedBonusSafeStr, col1X + 8, rowY += 15, -7035976, -13315175);
        this.drawRow(guiGraphics, this.cachedBoostLabel, this.cachedBoostValue, col1X + 8, rowY += 15, -7035976, this.cachedBoostColor);
        guiGraphics.fill(col1X + 8, col1Y + 98, col1X + col1W - 8, col1Y + 99, 0xDFFFFFF);
        int brutY = col1Y + 106;
        this.drawScaledString(guiGraphics, "VALOARE BRUTA DECONTATA", col1X + 8, brutY, 0.44f, -10193781);
        this.drawScaledString(guiGraphics, this.cachedDisplayMoneyStr, col1X + 8, brutY + 7, 0.75f, -1);
        int badgeX = col1X + col1W - 54;
        int badgeY = brutY + 6;
        guiGraphics.fill(badgeX, badgeY, badgeX + 46, badgeY + 11, 571521409);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, 46, 11, 859100057);
        this.drawCenteredScaledString(guiGraphics, "VERIFICAT", badgeX + 23, badgeY + 3, 0.42f, -13315175);
        int col2X = cardX + 192;
        int col2Y = cardY + 48;
        int col2W = 276;
        int cardSpacing = 8;
        int itemCardH = 46;
        int rc1Y = col2Y;
        boolean hoverCard1 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc1Y && virtualMouseY <= rc1Y + itemCardH;
        int cardBg1 = hoverCard1 ? 605075841 : 336640385;
        int cardBrd1 = hoverCard1 ? 976540569 : 437303681;
        guiGraphics.fill(col2X, rc1Y, col2X + col2W, rc1Y + itemCardH, cardBg1);
        this.renderThinBorder(guiGraphics, col2X, rc1Y, col2W, itemCardH, cardBrd1);
        guiGraphics.fill(col2X, rc1Y, col2X + 3, rc1Y + itemCardH, -15681151);
        this.drawScaledString(guiGraphics, "Bani de Incasat", col2X + 12, rc1Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, this.formatCurrency(this.displayMoney), col2X + 12, rc1Y + 18, 1.0f, -13315175);
        int f1X = col2X + col2W - 38;
        int f1Y = rc1Y + 8;
        guiGraphics.fill(f1X, f1Y, f1X + 30, f1Y + 30, hoverCard1 ? 856734081 : 437303681);
        this.renderThinBorder(guiGraphics, f1X, f1Y, 30, 30, hoverCard1 ? 1714738073 : 859100057);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cash_alt.png"), f1X + 6, f1Y + 6, 18);
        int rc2Y = rc1Y + itemCardH + cardSpacing;
        boolean hoverCard2 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc2Y && virtualMouseY <= rc2Y + itemCardH;
        int cardBg2 = hoverCard2 ? 607879926 : 339444470;
        int cardBrd2 = hoverCard2 ? 979412474 : 440107766;
        guiGraphics.fill(col2X, rc2Y, col2X + col2W, rc2Y + itemCardH, cardBg2);
        this.renderThinBorder(guiGraphics, col2X, rc2Y, col2W, itemCardH, cardBrd2);
        guiGraphics.fill(col2X, rc2Y, col2X + 3, rc2Y + itemCardH, -12877066);
        this.drawScaledString(guiGraphics, "Experienta de Primit", col2X + 12, rc2Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, String.format(Locale.US, "%,d XP", (int)Math.round(this.displayXp)), col2X + 12, rc2Y + 18, 1.0f, -10443270);
        int f2X = col2X + col2W - 38;
        int f2Y = rc2Y + 8;
        guiGraphics.fill(f2X, f2Y, f2X + 30, f2Y + 30, hoverCard2 ? 859538166 : 440107766);
        this.renderThinBorder(guiGraphics, f2X, f2Y, 30, 30, hoverCard2 ? 1717609978 : 861971962);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/star.png"), f2X + 6, f2Y + 6, 18);
        int rc3Y = rc2Y + itemCardH + cardSpacing;
        boolean hoverCard3 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc3Y && virtualMouseY <= rc3Y + itemCardH;
        int cardBg3 = hoverCard3 ? 620076555 : 351641099;
        int cardBrd3 = hoverCard3 ? 989576996 : 452304395;
        guiGraphics.fill(col2X, rc3Y, col2X + col2W, rc3Y + itemCardH, cardBg3);
        this.renderThinBorder(guiGraphics, col2X, rc3Y, col2W, itemCardH, cardBrd3);
        guiGraphics.fill(col2X, rc3Y, col2X + 3, rc3Y + itemCardH, -680437);
        this.drawScaledString(guiGraphics, "Pizza Livrata in Sesiune", col2X + 12, rc3Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, String.format(Locale.US, "%d unitati", (int)Math.round(this.displayItems)), col2X + 12, rc3Y + 18, 1.0f, -278748);
        int f3X = col2X + col2W - 38;
        int f3Y = rc3Y + 8;
        guiGraphics.fill(f3X, f3Y, f3X + 30, f3Y + 30, hoverCard3 ? 871734795 : 452304395);
        this.renderThinBorder(guiGraphics, f3X, f3Y, 30, 30, hoverCard3 ? 1727774500 : 872136484);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/pizza_delivery.png"), f3X + 6, f3Y + 6, 18);
        int footerDivY = cardY + cardH - 36;
        guiGraphics.fill(cardX, footerDivY, cardX + cardW, footerDivY + 1, 0x12FFFFFF);
        int footTextY = footerDivY + 8;
        this.drawScaledString(guiGraphics, "Prin decontare, sumele sunt transferate instant.", cardX + 12, footTextY, 0.48f, -7035976);
        this.drawScaledString(guiGraphics, "ID Tranzactie Securizata: TR-4819-P", cardX + 12, footTextY + 10, 0.42f, -10193781);
        int btnW = 120;
        int btnH = 22;
        int btn2X = cardX + cardW - btnW - 12;
        int btn1X = btn2X - btnW - 8;
        int btnY = footerDivY + 7;
        hoverBtn1 = virtualMouseX >= btn1X && virtualMouseX <= btn1X + btnW && virtualMouseY >= btnY && virtualMouseY <= btnY + btnH;
        if (this.isCollected) {
            btnBg = 522070331;
            guiGraphics.fill(btn1X, btnY, btn1X + btnW, btnY + btnH, btnBg);
            btn1Border = 0x12FFFFFF;
            btn1Text = "CASH INCASAT";
            btn1TextCol = -10193781;
        } else if (this.moneyToCollect <= 0.0 && this.xpToCollect <= 0) {
            btnBg = 522070331;
            guiGraphics.fill(btn1X, btnY, btn1X + btnW, btnY + btnH, btnBg);
            btn1Border = 0x12FFFFFF;
            btn1Text = "NIMIC DE INCASAT";
            btn1TextCol = -10193781;
        } else {
            int startColor = hoverBtn1 ? -16411031 : -872049047;
            int endColor = hoverBtn1 ? -15887224 : -871525240;
            this.fillGradientHorizontal(guiGraphics, btn1X, btnY, btn1X + btnW, btnY + btnH, startColor, endColor);
            btn1Border = hoverBtn1 ? -13315175 : -15681151;
            btn1Text = "PLATA CASH (LEI)";
            btn1TextCol = -1;
        }
        this.renderThinBorder(guiGraphics, btn1X, btnY, btnW, btnH, btn1Border);
        float btnScale = 0.52f;
        float btnTextY = (float)btnY + ((float)btnH - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, btn1Text, btn1X + btnW / 2, (int)btnTextY, btnScale, btn1TextCol);
        hoverBtn2 = virtualMouseX >= btn2X && virtualMouseX <= btn2X + btnW && virtualMouseY >= btnY && virtualMouseY <= btnY + btnH;
        if (this.isCollected) {
            btnBg = 522070331;
            guiGraphics.fill(btn2X, btnY, btn2X + btnW, btnY + btnH, btnBg);
            btn2Border = 0x12FFFFFF;
            btn2Text = "DEPUS IN BANCA";
            btn2TextCol = -10193781;
        } else if (this.moneyToCollect <= 0.0 && this.xpToCollect <= 0) {
            btnBg = 522070331;
            guiGraphics.fill(btn2X, btnY, btn2X + btnW, btnY + btnH, btnBg);
            btn2Border = 0x12FFFFFF;
            btn2Text = "NIMIC DE INCASAT";
            btn2TextCol = -10193781;
        } else {
            int startColor = hoverBtn2 ? -2525434 : -858163450;
            int endColor = hoverBtn2 ? -4959479 : -860597495;
            this.fillGradientHorizontal(guiGraphics, btn2X, btnY, btn2X + btnW, btnY + btnH, startColor, endColor);
            btn2Border = hoverBtn2 ? -278748 : -680437;
            btn2Text = "DEPUNERE BANCA";
            btn2TextCol = -1;
        }
        this.renderThinBorder(guiGraphics, btn2X, btnY, btnW, btnH, btn2Border);
        float btn2TextY = (float)btnY + ((float)btnH - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, btn2Text, btn2X + btnW / 2, (int)btn2TextY, btnScale, btn2TextCol);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            int cardX = 80;
            int cardY = 45;
            int cardW = 480;
            int cardH = 250;
            int closeBtnX = cardX + cardW - 32;
            int closeBtnY = cardY + 8;
            if (mX >= closeBtnX && mX <= closeBtnX + 20 && mY >= closeBtnY && mY <= closeBtnY + 20) {
                this.playCloseSound();
                this.onClose();
                return true;
            }
            int footerDivY = cardY + cardH - 36;
            int btnW = 120;
            int btnH = 22;
            int btn2X = cardX + cardW - btnW - 12;
            int btn1X = btn2X - btnW - 8;
            int btnY = footerDivY + 7;
            if (mX >= btn1X && mX <= btn1X + btnW && mY >= btnY && mY <= btnY + btnH) {
                if (this.isCollected || this.moneyToCollect <= 0.0 && this.xpToCollect <= 0) {
                    this.playClickSound();
                    return true;
                }
                this.playSuccessSound();
                this.isCollected = true;
                this.isAnimating = true;
                this.animationStartTime = Util.getMillis();
                this.animStartMoney = this.moneyToCollect;
                this.animStartXp = this.xpToCollect;
                this.animStartItems = this.itemsCollected;
                ModNetwork.sendToServer(new PacketClaimPizzaChefPayout(false));
                return true;
            }
            if (mX >= btn2X && mX <= btn2X + btnW && mY >= btnY && mY <= btnY + btnH) {
                if (this.isCollected || this.moneyToCollect <= 0.0 && this.xpToCollect <= 0) {
                    this.playClickSound();
                    return true;
                }
                this.playSuccessSound();
                this.isCollected = true;
                this.isAnimating = true;
                this.animationStartTime = Util.getMillis();
                this.animStartMoney = this.moneyToCollect;
                this.animStartXp = this.xpToCollect;
                this.animStartItems = this.itemsCollected;
                ModNetwork.sendToServer(new PacketClaimPizzaChefPayout(true));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.playCloseSound();
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawRow(GuiGraphics gui, String label, String value, int x, int y, int labelColor, int valueColor) {
        this.drawScaledString(gui, label, x, y, 0.54f, labelColor);
        int valWidth = (int)((float)this.font.width(value) * 0.54f);
        this.drawScaledString(gui, value, x + 152 - valWidth, y, 0.54f, valueColor);
    }

    private String formatCurrency(double val) {
        return String.format(Locale.US, "%,.2f Lei", val).replace(",", "X").replace(".", ",").replace("X", ".");
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aT = (float)(colorTop >> 24 & 0xFF) / 255.0f;
        float rT = (float)(colorTop >> 16 & 0xFF) / 255.0f;
        float gT = (float)(colorTop >> 8 & 0xFF) / 255.0f;
        float bT = (float)(colorTop & 0xFF) / 255.0f;
        float aB = (float)(colorBottom >> 24 & 0xFF) / 255.0f;
        float rB = (float)(colorBottom >> 16 & 0xFF) / 255.0f;
        float gB = (float)(colorBottom >> 8 & 0xFF) / 255.0f;
        float bB = (float)(colorBottom & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientHorizontal(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aL = (float)(colorLeft >> 24 & 0xFF) / 255.0f;
        float rL = (float)(colorLeft >> 16 & 0xFF) / 255.0f;
        float gL = (float)(colorLeft >> 8 & 0xFF) / 255.0f;
        float bL = (float)(colorLeft & 0xFF) / 255.0f;
        float aR = (float)(colorRight >> 24 & 0xFF) / 255.0f;
        float rR = (float)(colorRight >> 16 & 0xFF) / 255.0f;
        float gR = (float)(colorRight >> 8 & 0xFF) / 255.0f;
        float bR = (float)(colorRight & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rR, gR, bR, aR).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rR, gR, bR, aR).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
        RenderSystem.disableBlend();
    }
}
