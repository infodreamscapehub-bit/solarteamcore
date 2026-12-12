package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui;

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
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketRequestElectricianAction;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class ElectricianScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private long lastClickTime = 0L;

    public ElectricianScreen() {
        super((Component)Component.literal((String)"Meniu Electrician - Dispecerat"));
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
        int b3TxtCol;
        int b2TxtCol;
        String b2Txt;
        String b1Txt;
        boolean isOnShift = ClientAccess.electricianOnDuty;
        boolean isVehicleSpawned = ClientAccess.electricianHasVehicle;
        double totalEarnings = ClientAccess.electricianTotalMoney;
        int totalItems = ClientAccess.electricianDelivered;
        int currentXP = ClientAccess.electricianXP;
        int level = ClientAccess.electricianLevel;
        int maxXP = ClientAccess.electricianMaxXP;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 120.0f, 100.0f, 180.0f, 184475947);
        this.drawRadialGlow(guiGraphics, 520.0f, 260.0f, 180.0f, 171672310);
        int cardX = 40;
        int cardY = 20;
        int cardW = 560;
        int cardH = 300;
        this.drawRoundedGradientPanel(guiGraphics, cardX, cardY, cardW, cardH, -301265646, -100531451, 587129131);
        guiGraphics.fill(cardX + 2, cardY + 2, cardX + cardW - 2, cardY + 44, 572401979);
        guiGraphics.fill(cardX + 2, cardY + 44, cardX + cardW - 2, cardY + 45, 872341803);
        guiGraphics.fill(cardX + 2, cardY + 45, cardX + cardW - 2, cardY + 46, 356221686);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 8;
        this.drawRoundedPanel(guiGraphics, iconFrameX, iconFrameY, 28, 28, 452911403, 872341803);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cpu.png"), iconFrameX + 4, iconFrameY + 4, 20);
        int badgeW = 76;
        int badgeH = 18;
        int badgeX = cardX + (cardW - badgeW) / 2;
        int badgeY = cardY + (44 - badgeH) / 2;
        int statusBg = isOnShift ? 587129131 : 522070331;
        int statusBrd = isOnShift ? 872341803 : 0x22FFFFFF;
        int statusTxtCol = isOnShift ? -73429 : -7035976;
        String statusTxt = isOnShift ? "PE TURA" : "IN REPAUS";
        this.drawRoundedPanel(guiGraphics, badgeX, badgeY, badgeW, badgeH, statusBg, statusBrd);
        float badgeScale = 0.58f;
        float badgeTxtY = (float)badgeY + ((float)badgeH - 9.0f * badgeScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, statusTxt, badgeX + badgeW / 2, (int)badgeTxtY, badgeScale, statusTxtCol);
        this.drawScaledString(guiGraphics, "DISPECERAT SISTEM ENERGETIC", cardX + 46, cardY + 11, 0.44f, -73429);
        this.drawScaledString(guiGraphics, "Serviciu EGK Electrica S.A.", cardX + 46, cardY + 21, 0.85f, -1);
        int closeBtnSize = 24;
        int closeBtnX = cardX + cardW - 12 - closeBtnSize;
        int closeBtnY = cardY + (44 - closeBtnSize) / 2;
        boolean hoverClose = virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + closeBtnSize && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        this.drawRoundedPanel(guiGraphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBgCol, closeBorderCol);
        float xScale = 1.65f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(guiGraphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int leftColX = cardX + 12;
        int leftColY = cardY + 50;
        int leftColW = 312;
        int lvlY = leftColY;
        int lvlH = 66;
        this.drawRoundedPanel(guiGraphics, leftColX, lvlY, leftColW, lvlH, 0x14FFFFFF, 0xDFFFFFF);
        this.drawRoundedPanel(guiGraphics, leftColX, lvlY, 4, lvlH, -73429, -73429);
        this.drawScaledString(guiGraphics, "Rang si Experienta", leftColX + 10, lvlY + 6, 0.65f, -7035976);
        String rankName = "(Ucenic Electrician)";
        if (level >= 3) {
            rankName = "(Electrician Autorizat)";
        }
        if (level >= 6) {
            rankName = "(Tehnician Retele)";
        }
        if (level >= 10) {
            rankName = "(Inginer Automatist)";
        }
        this.drawScaledString(guiGraphics, "Nivel " + level, leftColX + 10, lvlY + 18, 0.85f, -73429);
        this.drawScaledString(guiGraphics, rankName, leftColX + 56, lvlY + 20, 0.5f, -10193781);
        String xpStr = level >= 10 ? "NIVEL MAXIM" : currentXP + " / " + maxXP + " XP";
        int xpStrW = (int)((float)this.font.width(xpStr) * 0.8f);
        this.drawScaledString(guiGraphics, xpStr, leftColX + leftColW - 10 - xpStrW, lvlY + 18, 0.8f, -7035976);
        int barOuterX = leftColX + 10;
        int barOuterY = lvlY + 38;
        int barOuterW = leftColW - 20;
        int barOuterH = 8;
        this.drawRoundedPanel(guiGraphics, barOuterX, barOuterY, barOuterW, barOuterH, -16644585, 0x1AFFFFFF);
        double pct = level >= 10 ? 1.0 : (maxXP > 0 ? (double)currentXP / (double)maxXP : 0.0);
        pct = Math.min(1.0, Math.max(0.0, pct));
        int fillBarW = (int)((double)(barOuterW - 2) * pct);
        if (fillBarW > 0) {
            this.fillGradientHorizontal(guiGraphics, barOuterX + 1, barOuterY + 1, barOuterX + 1 + fillBarW, barOuterY + barOuterH - 1, -73429, -149170);
        }
        int statsY = lvlY + lvlH + 8;
        int cardW3 = (leftColW - 8) / 2;
        int cardH3 = 48;
        boolean hc1 = virtualMouseX >= leftColX && virtualMouseX <= leftColX + cardW3 && virtualMouseY >= statsY && virtualMouseY <= statsY + cardH3;
        this.drawRoundedPanel(guiGraphics, leftColX, statsY, cardW3, cardH3, hc1 ? 571521409 : 0x14FFFFFF, hc1 ? 859100057 : 0xDFFFFFF);
        this.drawRoundedPanel(guiGraphics, leftColX, statsY, 4, cardH3, -15681151, -15681151);
        this.drawCenteredScaledString(guiGraphics, "VENITURI TOTAL", leftColX + cardW3 / 2, statsY + 6, 0.6f, -7035976);
        this.drawCenteredScaledString(guiGraphics, this.formatCurrency(totalEarnings), leftColX + cardW3 / 2, statsY + 18, 0.85f, -13315175);
        this.drawCenteredScaledString(guiGraphics, "Total incasat", leftColX + cardW3 / 2, statsY + 36, 0.46f, -10193781);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cash.png"), leftColX + cardW3 - 22, statsY + 18, 16);
        int sc2X = leftColX + cardW3 + 8;
        boolean hc2 = virtualMouseX >= sc2X && virtualMouseX <= sc2X + cardW3 && virtualMouseY >= statsY && virtualMouseY <= statsY + cardH3;
        this.drawRoundedPanel(guiGraphics, sc2X, statsY, cardW3, cardH3, hc2 ? 586522123 : 0x14FFFFFF, hc2 ? 872136484 : 0xDFFFFFF);
        this.drawRoundedPanel(guiGraphics, sc2X, statsY, 4, cardH3, -73429, -73429);
        this.drawCenteredScaledString(guiGraphics, "SARCINI", sc2X + cardW3 / 2, statsY + 6, 0.6f, -7035976);
        this.drawCenteredScaledString(guiGraphics, String.valueOf(totalItems), sc2X + cardW3 / 2, statsY + 18, 0.95f, -278748);
        this.drawCenteredScaledString(guiGraphics, "Sarcini rezolvate", sc2X + cardW3 / 2, statsY + 36, 0.46f, -10193781);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cpu.png"), sc2X + cardW3 - 22, statsY + 18, 16);
        int descY = statsY + cardH3 + 8;
        int descH = 96;
        this.drawRoundedPanel(guiGraphics, leftColX, descY, leftColW, descH, 0x14FFFFFF, 0xDFFFFFF);
        this.drawRoundedPanel(guiGraphics, leftColX, descY, 4, descH, -7643914, -7643914);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/clipboard.png"), leftColX + 10, descY + 4, 12);
        this.drawScaledString(guiGraphics, "INFORMATII & ATRIBUTII JOB", leftColX + 26, descY + 8, 0.58f, -73429);
        int bulletY = descY + 23;
        this.drawBulletItem(guiGraphics, "Localizare Defectiuni:", "Verificati panourile electrice din oras raportate ca fiind defecte.", leftColX + 10, bulletY, leftColW - 20);
        this.drawBulletItem(guiGraphics, "Reparatii Panouri:", "Rezolvati minigame-ul de cablare pentru a repune panoul in functiune.", leftColX + 10, bulletY += 19, leftColW - 20);
        this.drawBulletItem(guiGraphics, "Profit & Securitate:", "Asigurati functionarea retelei pentru recompense si XP.", leftColX + 10, bulletY += 19, leftColW - 20);
        guiGraphics.fill(leftColX + 10, descY + descH - 20, leftColX + leftColW - 10, descY + descH - 19, 0xDFFFFFF);
        this.drawScaledString(guiGraphics, "Grid management system", leftColX + 10, descY + descH - 13, 0.44f, -10193781);
        String contractText = "Contract curent: EGK Electrica S.A.";
        int contractW = (int)((float)this.font.width(contractText) * 0.44f);
        this.drawScaledString(guiGraphics, contractText, leftColX + leftColW - 10 - contractW, descY + descH - 13, 0.44f, -1906448);
        int rightColX = cardX + 336;
        int rightColY = cardY + 50;
        int rightColW = 212;
        int opY = rightColY;
        int opH = 148;
        this.drawRoundedPanel(guiGraphics, rightColX, opY, rightColW, opH, 572401979, 0x1AFFFFFF);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/settings.png"), rightColX + 10, opY + 4, 12);
        this.drawScaledString(guiGraphics, "PANOU CONTROL OPERATIV", rightColX + 26, opY + 8, 0.85f, -10443270);
        int b1Y = opY + 26;
        int b1H = 19;
        boolean hb1 = virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b1Y && virtualMouseY <= b1Y + b1H;
        boolean pb1 = hb1 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b1RenderY = b1Y;
        if (hb1) {
            b1RenderY = pb1 ? b1Y + 1 : b1Y - 1;
        }
        if (isOnShift) {
            int b1BgCol = pb1 ? -5622989 : (hb1 ? -1096636 : -856734652);
            int b1BrdCol = -495247;
            b1Txt = "TERMINA TURA";
            this.drawRoundedGradientPanel(guiGraphics, rightColX + 10, b1RenderY, rightColW - 20, b1H, b1BgCol, -2024120, b1BrdCol);
        } else {
            int b1BgCol = pb1 ? -16484265 : (hb1 ? -16411031 : -872049047);
            int b1BrdCol = -15681151;
            b1Txt = "INCEPE TURA";
            this.drawRoundedGradientPanel(guiGraphics, rightColX + 10, b1RenderY, rightColW - 20, b1H, b1BgCol, -15887224, b1BrdCol);
        }
        this.drawScaledString(guiGraphics, "Gestionare Tura Lucru", rightColX + 10, b1Y - 9, 0.48f, -7035976);
        float b1TxtScale = 0.52f;
        float b1TxtY = (float)b1RenderY + ((float)b1H - 9.0f * b1TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b1Txt, rightColX + rightColW / 2, (int)b1TxtY, b1TxtScale, -1);
        int b2Y = opY + 57;
        int b2H = 19;
        boolean hb2 = isOnShift && virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b2Y && virtualMouseY <= b2Y + b2H;
        boolean pb2 = hb2 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b2RenderY = b2Y;
        if (hb2) {
            b2RenderY = pb2 ? b2Y + 1 : b2Y - 1;
        }
        if (!isOnShift) {
            int b2BgCol = 522070331;
            int b2BrdCol = 0x12FFFFFF;
            b2Txt = "SPAWN DUBA";
            b2TxtCol = -10193781;
            this.drawRoundedPanel(guiGraphics, rightColX + 10, b2RenderY, rightColW - 20, b2H, b2BgCol, b2BrdCol);
        } else if (isVehicleSpawned) {
            int b2BgCol = pb2 ? -7192562 : (hb2 ? -2525434 : -858163450);
            int b2BrdCol = -680437;
            b2Txt = "DESPAWN DUBA";
            b2TxtCol = -1;
            this.drawRoundedGradientPanel(guiGraphics, rightColX + 10, b2RenderY, rightColW - 20, b2H, b2BgCol, -4959479, b2BrdCol);
        } else {
            int b2BgCol = pb2 ? -14796150 : (hb2 ? -14326805 : -869964821);
            int b2BrdCol = -12877066;
            b2Txt = "SPAWN DUBA";
            b2TxtCol = -1;
            this.drawRoundedGradientPanel(guiGraphics, rightColX + 10, b2RenderY, rightColW - 20, b2H, b2BgCol, -11581723, b2BrdCol);
        }
        this.drawScaledString(guiGraphics, "Sistem Management Vehicul", rightColX + 10, b2Y - 9, 0.48f, -7035976);
        float b2TxtScale = 0.52f;
        float b2TxtY = (float)b2RenderY + ((float)b2H - 9.0f * b2TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b2Txt, rightColX + rightColW / 2, (int)b2TxtY, b2TxtScale, b2TxtCol);
        int b3Y = opY + 88;
        int b3H = 19;
        boolean allTasksDone = ClientAccess.electricianDeliveredCount >= ClientAccess.electricianTotalTasks && ClientAccess.electricianTotalTasks > 0;
        boolean hb3 = isOnShift && virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b3Y && virtualMouseY <= b3Y + b3H;
        boolean pb3 = hb3 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b3RenderY = b3Y;
        if (hb3) {
            b3RenderY = pb3 ? b3Y + 1 : b3Y - 1;
        }
        String b3Txt = "RESETEAZA SARCINILE";
        if (!isOnShift) {
            int b3BgCol = 522070331;
            int b3BrdCol = 0x12FFFFFF;
            b3TxtCol = -10193781;
            this.drawRoundedPanel(guiGraphics, rightColX + 10, b3RenderY, rightColW - 20, b3H, b3BgCol, b3BrdCol);
        } else if (allTasksDone) {
            int b3BgCol = pb3 ? -3503612 : (hb3 ? -1395960 : -857033976);
            int b3BrdCol = -139193;
            b3TxtCol = -16777216;
            this.drawRoundedGradientPanel(guiGraphics, rightColX + 10, b3RenderY, rightColW - 20, b3H, b3BgCol, -6200825, b3BrdCol);
        } else {
            int b3BgCol = pb3 ? -14800581 : (hb3 ? -13418155 : -869056171);
            int b3BrdCol = -12102295;
            b3TxtCol = -7035976;
            this.drawRoundedPanel(guiGraphics, rightColX + 10, b3RenderY, rightColW - 20, b3H, b3BgCol, b3BrdCol);
        }
        this.drawScaledString(guiGraphics, "Fisa Sarcini Energetice", rightColX + 10, b3Y - 9, 0.48f, -7035976);
        float b3TxtScale = 0.52f;
        float b3TxtY = (float)b3RenderY + ((float)b3H - 9.0f * b3TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b3Txt, rightColX + rightColW / 2, (int)b3TxtY, b3TxtScale, b3TxtCol);
        int infoY = opY + 114;
        int infoH = 28;
        this.drawRoundedPanel(guiGraphics, rightColX + 10, infoY, rightColW - 20, infoH, 1073874455, 0xDFFFFFF);
        int infoBarColor = isOnShift ? (allTasksDone ? -1395960 : -15681151) : -680437;
        this.drawRoundedPanel(guiGraphics, rightColX + 10, infoY, 4, infoH, infoBarColor, infoBarColor);
        String infoText = !isOnShift ? "Incepe tura pentru a primi sarcini si a spawna duba." : (allTasksDone ? "Toate sarcinile sunt gata! Apasa pe Reseteaza Sarcinile." : "Tura activa. Spawneaza duba si rezolva defectiunile.");
        float infoTxtScale = 0.52f;
        this.drawCenteredScaledString(guiGraphics, infoText, rightColX + rightColW / 2, infoY + 10, infoTxtScale, -1906448);
        int profY2 = opY + opH + 6;
        int profH2 = 70;
        this.drawRoundedPanel(guiGraphics, rightColX, profY2, rightColW, profH2, 0x14FFFFFF, 0xDFFFFFF);
        this.drawRoundedPanel(guiGraphics, rightColX, profY2, 4, profH2, -73429, -73429);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/user.png"), rightColX + 10, profY2 + 4, 12);
        this.drawScaledString(guiGraphics, "PROFIL ANGAJAT", rightColX + 26, profY2 + 8, 0.58f, -73429);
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
        this.drawScaledString(guiGraphics, "Nume: " + pName, detailsX, profY2 + 29, 0.58f, -1906448);
        this.drawScaledString(guiGraphics, "ID: #" + pId, detailsX, profY2 + 39, 0.58f, -7035976);
        this.drawScaledString(guiGraphics, "Statut: ELECTRICIAN", detailsX, profY2 + 49, 0.58f, -10193781);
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
            boolean isOnShift = ClientAccess.electricianOnDuty;
            boolean isVehicleSpawned = ClientAccess.electricianHasVehicle;
            int b1Y = rightColY + 26;
            int b1H = 19;
            if (mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b1Y && mY <= b1Y + b1H) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestElectricianAction(isOnShift ? "STOP" : "START"));
                return true;
            }
            int b2Y = rightColY + 57;
            int b2H = 19;
            if (isOnShift && mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b2Y && mY <= b2Y + b2H) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestElectricianAction(isVehicleSpawned ? "DESPAWN" : "SPAWN"));
                return true;
            }
            int b3Y = rightColY + 88;
            int b3H = 19;
            if (isOnShift && mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b3Y && mY <= b3Y + b3H) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new PacketRequestElectricianAction("RESET_TASKS"));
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
        gui.fill(x, y + 2, x + 3, y + 5, -73429);
        float titleScale = 0.58f;
        this.drawScaledString(gui, boldTitle, x + 8, y, titleScale, -1);
        float descScale = 0.5f;
        List<String> lines = this.wrapText(normalDesc, wrapWidth - 8, descScale);
        int rowY = y + 6;
        for (int i = 0; i < Math.min(2, lines.size()); ++i) {
            this.drawScaledString(gui, lines.get(i), x + 8, rowY, descScale, -7035976);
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
        RenderSystem.disableBlend();
    }

    private int getRealPlayerId() {
        try {
            Class<?> cacheClass = Class.forName("ro.solarstudios.flowcity.egk.utility.id.client.OwnIdClientCache");
            Method getOwnIdMethod = cacheClass.getMethod("get", new Class[0]);
            return (Integer)getOwnIdMethod.invoke(null, new Object[0]);
        }
        catch (Exception e) {
            if (JobsScreen.ownId != -1) {
                return JobsScreen.ownId;
            }
            if (Minecraft.getInstance().player != null) {
                return Minecraft.getInstance().player.getId();
            }
            return 999;
        }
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

    private void drawRoundedPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int fillColor, int borderColor) {
        graphics.fill(ox + 2, oy, ox + ow - 2, oy + oh, fillColor);
        graphics.fill(ox, oy + 2, ox + ow, oy + oh - 2, fillColor);
        graphics.fill(ox + 1, oy + 1, ox + ow - 1, oy + oh - 1, fillColor);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    private void drawRoundedGradientPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int colorFrom, int colorTo, int borderColor) {
        graphics.fillGradient(ox + 2, oy, ox + ow - 2, oy + 1, colorFrom, colorFrom);
        graphics.fillGradient(ox + 1, oy + 1, ox + ow - 1, oy + 2, colorFrom, colorFrom);
        graphics.fillGradient(ox, oy + 2, ox + ow, oy + oh - 2, colorFrom, colorTo);
        graphics.fillGradient(ox + 1, oy + oh - 2, ox + ow - 1, oy + oh - 1, colorTo, colorTo);
        graphics.fillGradient(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, colorTo, colorTo);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }
}
