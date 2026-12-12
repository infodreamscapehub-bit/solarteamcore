package ro.solarstudios.flowcity.egk.jobs.padurar.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.client.JobsScreen;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.padurar.client.gui.PadurarPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketRequestPadurarAction;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class PadurarScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final ResourceLocation ICON_LUMBERJACK = new ResourceLocation("egk", "textures/item/icons/lumberjack.png");
    private static Method cachedOwnIdMethod = null;
    private static boolean reflectionAttempted = false;

    public PadurarScreen() {
        super((Component)Component.literal((String)"Meniu Padurar - Dispecerat"));
    }

    protected void init() {
        super.init();
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int b2TxtCol;
        String b2Txt;
        int b2BrdCol;
        String b1Txt;
        int b1BrdCol;
        boolean isOnShift = ClientAccess.padurarOnDuty;
        double totalEarnings = ClientAccess.padurarTotalMoney;
        int currentXP = ClientAccess.padurarXP;
        int level = ClientAccess.padurarLevel;
        int maxXP = ClientAccess.padurarMaxXP;
        int totalXPAcumulated = (level - 1) * 100 + currentXP;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 120.0f, 100.0f, 180.0f, 168138345);
        this.drawRadialGlow(guiGraphics, 520.0f, 260.0f, 180.0f, 171672310);
        int cardX = 40;
        int cardY = 20;
        int cardW = 560;
        int cardH = 300;
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -301000918, -100333030);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 0x22FFFFFF);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 44, 572401979);
        guiGraphics.fill(cardX, cardY + 44, cardX + cardW, cardY + 45, 856734081);
        guiGraphics.fill(cardX, cardY + 45, cardX + cardW, cardY + 46, 352687721);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 8;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 437303681);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 28, 28, 859100057);
        this.drawIcon(guiGraphics, ICON_LUMBERJACK, iconFrameX + 6, iconFrameY + 6, 16);
        int badgeW = 76;
        int badgeH = 18;
        int badgeX = cardX + (cardW - badgeW) / 2;
        int badgeY = cardY + (44 - badgeH) / 2;
        int statusBg = isOnShift ? 571521409 : 522070331;
        int statusBrd = isOnShift ? 859100057 : 0x22FFFFFF;
        int statusTxtCol = isOnShift ? -13315175 : -7035976;
        String statusTxt = isOnShift ? "PE TURA" : "IN REPAUS";
        guiGraphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, statusBg);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, badgeW, badgeH, statusBrd);
        float badgeScale = 0.58f;
        float badgeTxtY = (float)badgeY + ((float)badgeH - 9.0f * badgeScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, statusTxt, badgeX + badgeW / 2, (int)badgeTxtY, badgeScale, statusTxtCol);
        this.drawScaledString(guiGraphics, "GESTIONARE JOB", cardX + 46, cardY + 11, 0.44f, -13315175);
        this.drawScaledString(guiGraphics, "Job Padurar", cardX + 46, cardY + 21, 0.85f, -1);
        int closeBtnSize = 24;
        int closeBtnX = cardX + cardW - 12 - closeBtnSize;
        int closeBtnY = cardY + (44 - closeBtnSize) / 2;
        boolean hoverClose = virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + closeBtnSize && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        guiGraphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(guiGraphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        float xScale = 1.65f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(guiGraphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int leftColX = cardX + 12;
        int leftColY = cardY + 50;
        int leftColW = 312;
        int lvlY = leftColY;
        int lvlH = 66;
        guiGraphics.fill(leftColX, lvlY, leftColX + leftColW, lvlY + lvlH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, lvlY, leftColW, lvlH, 0xDFFFFFF);
        guiGraphics.fill(leftColX, lvlY, leftColX + 3, lvlY + lvlH, -15681151);
        this.drawScaledString(guiGraphics, "Rang si Experienta Padurar", leftColX + 10, lvlY + 6, 0.65f, -7035976);
        String rankName = "(Taietor Incepator)";
        if (level >= 3) {
            rankName = "(Taietor Experimentat)";
        }
        if (level >= 6) {
            rankName = "(Padurar Silvic)";
        }
        if (level >= 10) {
            rankName = "(Inginer Silvic Chef)";
        }
        this.drawScaledString(guiGraphics, "Nivel " + level, leftColX + 10, lvlY + 18, 0.85f, -13315175);
        this.drawScaledString(guiGraphics, rankName, leftColX + 56, lvlY + 20, 0.5f, -10193781);
        String xpStr = currentXP + " / " + maxXP + " XP";
        int xpStrW = (int)((float)this.font.width(xpStr) * 0.8f);
        this.drawScaledString(guiGraphics, xpStr, leftColX + leftColW - 10 - xpStrW, lvlY + 18, 0.8f, -7035976);
        int barOuterX = leftColX + 10;
        int barOuterY = lvlY + 38;
        int barOuterW = leftColW - 20;
        int barOuterH = 8;
        guiGraphics.fill(barOuterX, barOuterY, barOuterX + barOuterW, barOuterY + barOuterH, -16644585);
        this.renderThinBorder(guiGraphics, barOuterX, barOuterY, barOuterW, barOuterH, 0x1AFFFFFF);
        double pct = maxXP > 0 ? (double)currentXP / (double)maxXP : 0.0;
        pct = Math.min(1.0, Math.max(0.0, pct));
        int fillBarW = (int)((double)(barOuterW - 2) * pct);
        if (fillBarW > 0) {
            this.fillGradientHorizontal(guiGraphics, barOuterX + 1, barOuterY + 1, barOuterX + 1 + fillBarW, barOuterY + barOuterH - 1, -15681151, -13315175);
        }
        this.drawScaledString(guiGraphics, "XP total acumulat: " + totalXPAcumulated + " XP", leftColX + 10, lvlY + 53, 0.58f, -10193781);
        int percentVal = (int)(pct * 100.0);
        String pctStr = percentVal + "% finalizat";
        int pctStrW = (int)((float)this.font.width(pctStr) * 0.8f);
        this.drawScaledString(guiGraphics, pctStr, leftColX + leftColW - 10 - pctStrW, lvlY + 50, 0.8f, -13315175);
        int statsY = lvlY + lvlH + 8;
        int cardW3 = (leftColW - 16) / 3;
        int cardH3 = 52;
        int sc1X = leftColX;
        boolean hc1 = virtualMouseX >= sc1X && virtualMouseX <= sc1X + cardW3 && virtualMouseY >= statsY && virtualMouseY <= statsY + cardH3;
        guiGraphics.fill(sc1X, statsY, sc1X + cardW3, statsY + cardH3, hc1 ? 571521409 : 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, sc1X, statsY, cardW3, cardH3, hc1 ? 856734081 : 0xDFFFFFF);
        guiGraphics.fill(sc1X, statsY, sc1X + 3, statsY + cardH3, -15681151);
        this.drawCenteredScaledString(guiGraphics, "\u00a7lCASTIGURI", sc1X + cardW3 / 2, statsY + 6, 0.6f, -7035976);
        this.drawCenteredScaledString(guiGraphics, "\u00a7l" + this.formatCurrency(totalEarnings), sc1X + cardW3 / 2, statsY + 18, 0.85f, -13315175);
        this.drawCenteredScaledString(guiGraphics, "Suma totala", sc1X + cardW3 / 2, statsY + 36, 0.46f, -10193781);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cash.png"), sc1X + cardW3 - 20, statsY + 18, 14);
        int sc2X = sc1X + cardW3 + 8;
        boolean hc2 = virtualMouseX >= sc2X && virtualMouseX <= sc2X + cardW3 && virtualMouseY >= statsY && virtualMouseY <= statsY + cardH3;
        guiGraphics.fill(sc2X, statsY, sc2X + cardW3, statsY + cardH3, hc2 ? 586522123 : 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, sc2X, statsY, cardW3, cardH3, hc2 ? 872136484 : 0xDFFFFFF);
        guiGraphics.fill(sc2X, statsY, sc2X + 3, statsY + cardH3, -680437);
        this.drawCenteredScaledString(guiGraphics, "\u00a7lBUSTENI", sc2X + cardW3 / 2, statsY + 6, 0.6f, -7035976);
        this.drawCenteredScaledString(guiGraphics, "\u00a7l" + ClientAccess.padurarUnpaidLogs, sc2X + cardW3 / 2, statsY + 18, 0.95f, -278748);
        this.drawCenteredScaledString(guiGraphics, "De predat", sc2X + cardW3 / 2, statsY + 36, 0.46f, -10193781);
        this.drawIcon(guiGraphics, ICON_LUMBERJACK, sc2X + cardW3 - 20, statsY + 18, 14);
        int sc3X = sc2X + cardW3 + 8;
        boolean hc3 = virtualMouseX >= sc3X && virtualMouseX <= sc3X + cardW3 && virtualMouseY >= statsY && virtualMouseY <= statsY + cardH3;
        guiGraphics.fill(sc3X, statsY, sc3X + cardW3, statsY + cardH3, hc3 ? 574325494 : 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, sc3X, statsY, cardW3, cardH3, hc3 ? 861971962 : 0xDFFFFFF);
        guiGraphics.fill(sc3X, statsY, sc3X + 3, statsY + cardH3, -12877066);
        this.drawCenteredScaledString(guiGraphics, "\u00a7lDE PLATA", sc3X + cardW3 / 2, statsY + 6, 0.6f, -7035976);
        this.drawCenteredScaledString(guiGraphics, "\u00a7l" + this.formatCurrency(ClientAccess.padurarUnpaidMoney), sc3X + cardW3 / 2, statsY + 18, 0.85f, -10443270);
        this.drawCenteredScaledString(guiGraphics, "Neincasati", sc3X + cardW3 / 2, statsY + 36, 0.46f, -10193781);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/timer.png"), sc3X + cardW3 - 20, statsY + 18, 14);
        int descY = statsY + cardH3 + 8;
        int descH = 96;
        guiGraphics.fill(leftColX, descY, leftColX + leftColW, descY + descH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, descY, leftColW, descH, 0xDFFFFFF);
        guiGraphics.fill(leftColX, descY, leftColX + 3, descY + descH, -7643914);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/clipboard.png"), leftColX + 10, descY + 4, 12);
        this.drawScaledString(guiGraphics, "INFORMATII & ATRIBUTII JOB", leftColX + 26, descY + 8, 0.58f, -13315175);
        int bulletY = descY + 23;
        this.drawBulletItem(guiGraphics, "Exploatare Forestiera:", "Intra in tura, asigura-te ca esti in zona marcata si doboara copaci pentru busteni.", leftColX + 10, bulletY, leftColW - 20);
        this.drawBulletItem(guiGraphics, "Identificare Lemne:", "Lemnele exploatate contin marcajul forestier NBT. Preda doar lemnele autorizate.", leftColX + 10, bulletY += 19, leftColW - 20);
        this.drawBulletItem(guiGraphics, "Predare & Plata:", "Descarca bustenii la NPC-ul forestier, apoi incaseaza castigurile din acest dispecerat.", leftColX + 10, bulletY += 19, leftColW - 20);
        guiGraphics.fill(leftColX + 10, descY + descH - 20, leftColX + leftColW - 10, descY + descH - 19, 0xDFFFFFF);
        double effectiveRate = ClientAccess.padurarMoneyPerLog + ClientAccess.padurarLevelBonus;
        this.drawScaledString(guiGraphics, "Pret de achizitie: " + this.formatCurrency(effectiveRate) + " / bustean", leftColX + 10, descY + descH - 13, 0.44f, -10193781);
        String contractText = "Contract curent: EGK Forestry Division";
        int contractW = (int)((float)this.font.width(contractText) * 0.44f);
        this.drawScaledString(guiGraphics, contractText, leftColX + leftColW - 10 - contractW, descY + descH - 13, 0.44f, -1906448);
        int rightColX = cardX + 336;
        int rightColY = cardY + 50;
        int rightColW = 212;
        int opY = rightColY;
        int opH = 136;
        guiGraphics.fill(rightColX, opY, rightColX + rightColW, opY + opH, 572401979);
        this.renderThinBorder(guiGraphics, rightColX, opY, rightColW, opH, 0x1AFFFFFF);
        this.drawIcon(guiGraphics, ICON_LUMBERJACK, rightColX + 10, opY + 4, 12);
        this.drawScaledString(guiGraphics, "PANOU CONTROL OPERATIV", rightColX + 26, opY + 8, 0.85f, -10443270);
        int b1Y = opY + 31;
        int b1H = 22;
        boolean hb1 = virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b1Y && virtualMouseY <= b1Y + b1H;
        boolean pb1 = hb1 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b1RenderY = b1Y;
        if (hb1) {
            int n = b1RenderY = pb1 ? b1Y + 1 : b1Y - 1;
        }
        if (isOnShift) {
            int b1BgCol = pb1 ? -5622989 : (hb1 ? -1096636 : -856734652);
            b1BrdCol = -495247;
            b1Txt = "\u00a7lTERMINA TURA";
            this.fillGradientHorizontal(guiGraphics, rightColX + 10, b1RenderY, rightColX + rightColW - 10, b1RenderY + b1H, b1BgCol, -2024120);
        } else {
            int b1BgCol = pb1 ? -16484265 : (hb1 ? -16411031 : -872049047);
            b1BrdCol = -15681151;
            b1Txt = "\u00a7lINCEPE TURA";
            this.fillGradientHorizontal(guiGraphics, rightColX + 10, b1RenderY, rightColX + rightColW - 10, b1RenderY + b1H, b1BgCol, -15887224);
        }
        this.drawScaledString(guiGraphics, "Gestionare Tura Lucru", rightColX + 10, b1Y - 11, 0.5f, -7035976);
        this.renderThinBorder(guiGraphics, rightColX + 10, b1RenderY, rightColW - 20, b1H, b1BrdCol);
        float b1TxtScale = 0.56f;
        float b1TxtY = (float)b1RenderY + ((float)b1H - 9.0f * b1TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b1Txt, rightColX + rightColW / 2, (int)b1TxtY, b1TxtScale, -1);
        int b2Y = opY + 69;
        int b2H = 22;
        boolean hasUnpaid = ClientAccess.padurarUnpaidMoney > 0.0 || ClientAccess.padurarUnpaidXp > 0;
        boolean hb2 = virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b2Y && virtualMouseY <= b2Y + b2H;
        boolean pb2 = hb2 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b2RenderY = b2Y;
        if (hb2) {
            int n = b2RenderY = pb2 ? b2Y + 1 : b2Y - 1;
        }
        if (!hasUnpaid) {
            int b2BgCol = 522070331;
            b2BrdCol = 0x12FFFFFF;
            b2Txt = "\u00a7lDECONTEAZA SALARIU";
            b2TxtCol = -10193781;
            guiGraphics.fill(rightColX + 10, b2RenderY, rightColX + rightColW - 10, b2RenderY + b2H, b2BgCol);
        } else {
            int b2BgCol = pb2 ? -14796150 : (hb2 ? -14326805 : -869964821);
            b2BrdCol = -12877066;
            b2Txt = "\u00a7lDECONTEAZA SALARIU";
            b2TxtCol = -1;
            this.fillGradientHorizontal(guiGraphics, rightColX + 10, b2RenderY, rightColX + rightColW - 10, b2RenderY + b2H, b2BgCol, -11581723);
        }
        this.drawScaledString(guiGraphics, "Sistem Decontare Castiguri", rightColX + 10, b2Y - 11, 0.5f, -7035976);
        this.renderThinBorder(guiGraphics, rightColX + 10, b2RenderY, rightColW - 20, b2H, b2BrdCol);
        float b2TxtScale = 0.56f;
        float b2TxtY = (float)b2RenderY + ((float)b2H - 9.0f * b2TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b2Txt, rightColX + rightColW / 2, (int)b2TxtY, b2TxtScale, b2TxtCol);
        int infoY = opY + 98;
        int infoH = 32;
        guiGraphics.fill(rightColX + 10, infoY, rightColX + rightColW - 10, infoY + infoH, 1073874455);
        this.renderThinBorder(guiGraphics, rightColX + 10, infoY, rightColW - 20, infoH, 0xDFFFFFF);
        int infoBarColor = isOnShift ? -15681151 : -680437;
        guiGraphics.fill(rightColX + 10, infoY, rightColX + 13, infoY + infoH, infoBarColor);
        String infoText = isOnShift ? "Tura activa. Doboara copaci si preda bustenii la NPC." : "Incepe tura silvica din panou pentru a putea sparge lemne.";
        float infoTxtScale = 0.58f;
        this.drawCenteredScaledString(guiGraphics, infoText, rightColX + rightColW / 2, infoY + 12, infoTxtScale, -1906448);
        int profY2 = opY + opH + 8;
        int profH2 = 76;
        guiGraphics.fill(rightColX, profY2, rightColX + rightColW, profY2 + profH2, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, rightColX, profY2, rightColW, profH2, 0xDFFFFFF);
        guiGraphics.fill(rightColX, profY2, rightColX + 3, profY2 + profH2, -15817239);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/user.png"), rightColX + 10, profY2 + 4, 12);
        this.drawScaledString(guiGraphics, "\u00a7lPROFIL ANGAJAT", rightColX + 26, profY2 + 8, 0.58f, -15817239);
        int avatarX = rightColX + 10;
        int avatarY = profY2 + 22;
        if (Minecraft.getInstance().player != null) {
            ResourceLocation skinRes = Minecraft.getInstance().player.getSkinTextureLocation();
            PlayerFaceRenderer.draw((GuiGraphics)guiGraphics, (ResourceLocation)skinRes, (int)avatarX, (int)avatarY, (int)48);
            this.renderThinBorder(guiGraphics, avatarX - 1, avatarY - 1, 50, 50, 0x1AFFFFFF);
        }
        int detailsX = avatarX + 56;
        String pName = Minecraft.getInstance().getUser().getName();
        int pId = this.getRealPlayerId();
        this.drawScaledString(guiGraphics, "\u00a7lNume: \u00a7l\u00a7e" + pName, detailsX, profY2 + 29, 0.58f, -1906448);
        this.drawScaledString(guiGraphics, "\u00a7lID: \u00a7l\u00a7b#" + pId, detailsX, profY2 + 39, 0.58f, -7035976);
        this.drawScaledString(guiGraphics, "\u00a7lStatut: \u00a7l\u00a7aPADURAR", detailsX, profY2 + 49, 0.58f, -10193781);
        this.drawScaledString(guiGraphics, "SECURE CONNECTION ESTABLISHED \u2022 DISPATCH APPROVED", cardX + 12, cardY + cardH - 12, 0.4f, -10193781);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            int cardX = 40;
            int cardY = 20;
            int cardW = 560;
            int closeBtnSize = 24;
            int closeBtnX = cardX + cardW - 12 - closeBtnSize;
            int closeBtnY = cardY + (44 - closeBtnSize) / 2;
            if (mX >= closeBtnX && mX <= closeBtnX + closeBtnSize && mY >= closeBtnY && mY <= closeBtnY + closeBtnSize) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            int rightColX = cardX + 336;
            int rightColY = cardY + 50;
            int rightColW = 212;
            boolean isOnShift = ClientAccess.padurarOnDuty;
            boolean hasUnpaid = ClientAccess.padurarUnpaidMoney > 0.0 || ClientAccess.padurarUnpaidXp > 0;
            int b1Y = rightColY + 31;
            int b1H = 22;
            if (mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b1Y && mY <= b1Y + b1H) {
                this.playClickSound();
                String action = isOnShift ? "END_DUTY" : "START_DUTY";
                ModNetwork.sendToServer(new PacketRequestPadurarAction(action));
                return true;
            }
            int b2Y = rightColY + 69;
            int b2H = 22;
            if (hasUnpaid && mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b2Y && mY <= b2Y + b2H) {
                this.playClickSound();
                Minecraft.getInstance().setScreen((Screen)new PadurarPayoutScreen());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawBulletItem(GuiGraphics gui, String boldTitle, String normalDesc, int x, int y, int wrapWidth) {
        gui.fill(x, y + 2, x + 3, y + 5, -15681151);
        float titleScale = 0.58f;
        this.drawScaledString(gui, "\u00a7l" + boldTitle, x + 8, y, titleScale, -1);
        float descScale = 0.5f;
        List<String> lines = this.wrapText(normalDesc, wrapWidth - 8, descScale);
        int rowY = y + 6;
        for (int i = 0; i < Math.min(2, lines.size()); ++i) {
            this.drawScaledString(gui, "\u00a77" + lines.get(i), x + 8, rowY, descScale, -7035976);
            rowY += 6;
        }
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
    }

    private int getRealPlayerId() {
        if (!reflectionAttempted) {
            reflectionAttempted = true;
            try {
                Class<?> cacheClass = Class.forName("ro.solarstudios.flowcity.egk.utility.id.client.OwnIdClientCache");
                cachedOwnIdMethod = cacheClass.getMethod("get", new Class[0]);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        if (cachedOwnIdMethod != null) {
            try {
                return (Integer)cachedOwnIdMethod.invoke(null, new Object[0]);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        if (JobsScreen.ownId != -1) {
            return JobsScreen.ownId;
        }
        if (Minecraft.getInstance().player != null) {
            return Minecraft.getInstance().player.getId();
        }
        return 999;
    }

    private List<String> wrapText(String text, int maxTextWidth, float scale) {
        ArrayList<String> wrappedLines = new ArrayList<String>();
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            String tempLine;
            String string = tempLine = currentLine.length() == 0 ? word : String.valueOf(currentLine) + " " + word;
            if ((float)this.font.width(tempLine) * scale > (float)maxTextWidth) {
                wrappedLines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
                continue;
            }
            currentLine.append(currentLine.length() == 0 ? "" : " ").append(word);
        }
        if (currentLine.length() > 0) {
            wrappedLines.add(currentLine.toString());
        }
        return wrappedLines;
    }
}
