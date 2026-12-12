package ro.solarstudios.flowcity.egk.jobs.cavou.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundGraveJobActionPacket;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

@OnlyIn(value=Dist.CLIENT)
public class GraveJobScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private final boolean hasLicense;
    private final boolean isHired;
    private final int startHour;
    private final int endHour;
    private long lastClickTime = 0L;
    private int cachedPlayerId = -1;
    private List<String> bulletDesc1;
    private List<String> bulletDesc2;
    private List<String> bulletDesc3;

    public GraveJobScreen(boolean hasLicense, boolean isHired, int startHour, int endHour) {
        super((Component)Component.literal((String)"Meniu Jefuitor Cavouri"));
        this.hasLicense = hasLicense;
        this.isHired = isHired;
        this.startHour = startHour;
        this.endHour = endHour;
    }

    public GraveJobScreen(boolean hasLicense, boolean isHired) {
        this(hasLicense, isHired, 18, 6);
    }

    protected void init() {
        super.init();
        float descScale = 0.5f;
        int wrapW = 228;
        this.bulletDesc1 = this.wrapText("Foloseste ranga (Left Click) pe punctele slabe (crapaturi) pentru a slabi placa.", wrapW, descScale);
        this.bulletDesc2 = this.wrapText("Daca trezesti un Spirit din mormant, foloseste Crucea pentru a-l alunga.", wrapW, descScale);
        this.bulletDesc3 = this.wrapText("Vinde monedele antice si coroanele regale la Negustorul dedicat pentru Emeralds.", wrapW, descScale);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        String b1Txt;
        int b1BrdCol;
        String statusTxt;
        int statusTxtCol;
        int statusBrd;
        int statusBg;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 120.0f, 100.0f, 180.0f, 168212180);
        this.drawRadialGlow(guiGraphics, 520.0f, 260.0f, 180.0f, 175913709);
        int cardX = 40;
        int cardY = 20;
        int cardW = 560;
        int cardH = 300;
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -301265646, -100531451);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 570865364);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 44, 572401979);
        guiGraphics.fill(cardX, cardY + 44, cardX + cardW, cardY + 45, 856078036);
        guiGraphics.fill(cardX, cardY + 45, cardX + cardW, cardY + 46, 355942737);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 8;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 436647636);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 28, 28, 856078036);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.CROWBAR.get()), iconFrameX + 6, iconFrameY + 6);
        int badgeW = 86;
        int badgeH = 18;
        int badgeX = cardX + (cardW - badgeW) / 2;
        int badgeY = cardY + (44 - badgeH) / 2;
        if (!this.hasLicense) {
            statusBg = 586105924;
            statusBrd = 871318596;
            statusTxtCol = -1096636;
            statusTxt = "FARA LICENTA";
        } else if (this.isHired) {
            statusBg = 571521409;
            statusBrd = 856734081;
            statusTxtCol = -15681151;
            statusTxt = "ANGAJAT";
        } else {
            statusBg = 522070331;
            statusBrd = 0x22FFFFFF;
            statusTxtCol = -7035976;
            statusTxt = "NEANGAJAT";
        }
        guiGraphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, statusBg);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, badgeW, badgeH, statusBrd);
        float badgeScale = 0.58f;
        float badgeTxtY = (float)badgeY + ((float)badgeH - 9.0f * badgeScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, statusTxt, badgeX + badgeW / 2, (int)badgeTxtY, badgeScale, statusTxtCol);
        this.drawScaledString(guiGraphics, "DISPECERAT JAF CAVOURI", cardX + 46, cardY + 11, 0.44f, -16337196);
        this.drawScaledString(guiGraphics, "Serviciu Cimitir Los Santos", cardX + 46, cardY + 21, 0.85f, -1);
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
        int overviewY = leftColY;
        int overviewH = 46;
        guiGraphics.fill(leftColX, overviewY, leftColX + leftColW, overviewY + overviewH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, overviewY, leftColW, overviewH, 0xDFFFFFF);
        guiGraphics.fill(leftColX, overviewY, leftColX + 3, overviewY + overviewH, -16337196);
        this.drawScaledString(guiGraphics, "Informatii Tura de Noapte", leftColX + 10, overviewY + 6, 0.65f, -7035976);
        String scheduleText = this.startHour == this.endHour ? "Jafuri active permanent (24/7)" : String.format("Jafuri active intre orele %02d:00 si %02d:00", this.startHour, this.endHour);
        this.drawScaledString(guiGraphics, scheduleText, leftColX + 10, overviewY + 18, 0.85f, -1);
        this.drawScaledString(guiGraphics, "Pentru a sparge cavourile, ai nevoie de o ranga.", leftColX + 10, overviewY + 30, 0.58f, -10193781);
        int descY = overviewY + overviewH + 8;
        int descH = 110;
        guiGraphics.fill(leftColX, descY, leftColX + leftColW, descY + descH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, descY, leftColW, descH, 0xDFFFFFF);
        guiGraphics.fill(leftColX, descY, leftColX + 3, descY + descH, -7643914);
        this.drawScaledString(guiGraphics, "ATRIBUTII & MECANICA JOB", leftColX + 10, descY + 8, 0.58f, -16337196);
        int bulletY = descY + 23;
        this.drawBulletItem(guiGraphics, "Fortarea Placii Cavoului:", this.bulletDesc1, leftColX + 10, bulletY);
        this.drawBulletItem(guiGraphics, "Confruntarea cu Spiritele:", this.bulletDesc2, leftColX + 10, bulletY += 21);
        this.drawBulletItem(guiGraphics, "Valorificarea Loot-ului:", this.bulletDesc3, leftColX + 10, bulletY += 21);
        int showcaseY = descY + descH + 8;
        int showcaseH = 54;
        guiGraphics.fill(leftColX, showcaseY, leftColX + leftColW, showcaseY + showcaseH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, showcaseY, leftColW, showcaseH, 0xDFFFFFF);
        guiGraphics.fill(leftColX, showcaseY, leftColX + 3, showcaseY + showcaseH, -15681151);
        this.drawScaledString(guiGraphics, "Obiecte de Valoare Disponibile", leftColX + 10, showcaseY + 5, 0.58f, -15681151);
        int itemStartX = leftColX + 12;
        int itemY = showcaseY + 16;
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.ANCIENT_GOLD_COIN.get()), itemStartX, itemY);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.GOLDEN_DAGGER.get()), itemStartX + 24, itemY);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.ROYAL_CROWN.get()), itemStartX + 48, itemY);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.GOLD_CHAIN.get()), itemStartX + 72, itemY);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.ANCIENT_SILVER_COIN.get()), itemStartX + 96, itemY);
        guiGraphics.renderFakeItem(new ItemStack((ItemLike)ModItems.CROSS.get()), itemStartX + 120, itemY);
        this.drawScaledString(guiGraphics, "Monede, pumnale de aur, coroane regale si cruci sacre.", leftColX + 10, showcaseY + 38, 0.52f, -7035976);
        this.drawScaledString(guiGraphics, "SECURE CONNECTION ESTABLISHED \u2022 DISPATCH APPROVED", cardX + 12, cardY + cardH - 12, 0.4f, -10193781);
        int rightColX = cardX + 336;
        int rightColY = cardY + 50;
        int rightColW = 212;
        int opY = rightColY;
        int opH = 102;
        guiGraphics.fill(rightColX, opY, rightColX + rightColW, opY + opH, 572401979);
        this.renderThinBorder(guiGraphics, rightColX, opY, rightColW, opH, 0x1AFFFFFF);
        this.drawScaledString(guiGraphics, "PANOU CONTROL OPERATIV", rightColX + 10, opY + 8, 0.85f, -10443270);
        int b1Y = opY + 38;
        int b1H = 22;
        boolean hb1 = this.hasLicense && virtualMouseX >= rightColX + 10 && virtualMouseX <= rightColX + rightColW - 10 && virtualMouseY >= b1Y && virtualMouseY <= b1Y + b1H;
        boolean pb1 = hb1 && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        int b1RenderY = b1Y;
        if (hb1) {
            int n = b1RenderY = pb1 ? b1Y + 1 : b1Y - 1;
        }
        if (!this.hasLicense) {
            int b1BgCol = 522070331;
            b1BrdCol = 0x12FFFFFF;
            b1Txt = "LICENTA LIPSA";
            guiGraphics.fill(rightColX + 10, b1RenderY, rightColX + rightColW - 10, b1RenderY + b1H, b1BgCol);
        } else if (this.isHired) {
            int b1BgCol = pb1 ? -5622989 : (hb1 ? -1096636 : -856734652);
            b1BrdCol = -495247;
            b1Txt = "DEMISIE";
            this.fillGradientHorizontal(guiGraphics, rightColX + 10, b1RenderY, rightColX + rightColW - 10, b1RenderY + b1H, b1BgCol, -2024120);
        } else {
            int b1BgCol = pb1 ? -16484265 : (hb1 ? -16411031 : -872049047);
            b1BrdCol = -15681151;
            b1Txt = "ANGAJARE";
            this.fillGradientHorizontal(guiGraphics, rightColX + 10, b1RenderY, rightColX + rightColW - 10, b1RenderY + b1H, b1BgCol, -15887224);
        }
        this.drawScaledString(guiGraphics, "Gestionare Tura Lucru", rightColX + 10, b1Y - 11, 0.5f, -7035976);
        this.renderThinBorder(guiGraphics, rightColX + 10, b1RenderY, rightColW - 20, b1H, b1BrdCol);
        float b1TxtScale = 0.56f;
        float b1TxtY = (float)b1RenderY + ((float)b1H - 9.0f * b1TxtScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, b1Txt, rightColX + rightColW / 2, (int)b1TxtY, b1TxtScale, -1);
        int infoY = opY + 74;
        if (!this.hasLicense) {
            this.drawCenteredScaledString(guiGraphics, "Nu detii licenta.", rightColX + rightColW / 2, infoY + 4, 0.52f, -1096636);
        } else if (this.isHired) {
            this.drawCenteredScaledString(guiGraphics, "Poti lucra la cimitir.", rightColX + rightColW / 2, infoY + 4, 0.52f, -15681151);
        } else {
            this.drawCenteredScaledString(guiGraphics, "Angajeaza-te pentru a incepe.", rightColX + rightColW / 2, infoY + 4, 0.52f, -7035976);
        }
        int profY2 = opY + opH + 8;
        int profH2 = 82;
        guiGraphics.fill(rightColX, profY2, rightColX + rightColW, profY2 + profH2, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, rightColX, profY2, rightColW, profH2, 0xDFFFFFF);
        guiGraphics.fill(rightColX + 10, profY2 + 4, rightColX + 22, profY2 + 16, 0x1AFFFFFF);
        this.renderThinBorder(guiGraphics, rightColX + 10, profY2 + 4, 12, 12, 0x33FFFFFF);
        this.drawScaledString(guiGraphics, "PROFIL ANGAJAT", rightColX + 26, profY2 + 8, 0.85f, -7035976);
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
        this.drawScaledString(guiGraphics, "Job: Jefuitor", detailsX, profY2 + 49, 0.58f, -10193781);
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
            int b1Y = rightColY + 38;
            int b1H = 22;
            if (this.hasLicense && mX >= rightColX + 10 && mX <= rightColX + rightColW - 10 && mY >= b1Y && mY <= b1Y + b1H) {
                long now = System.currentTimeMillis();
                if (now - this.lastClickTime < 1500L) {
                    return false;
                }
                this.lastClickTime = now;
                this.playClickSound();
                ModNetwork.sendToServer(new ServerboundGraveJobActionPacket(!this.isHired));
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawBulletItem(GuiGraphics gui, String boldTitle, List<String> lines, int x, int y) {
        if (lines == null) {
            return;
        }
        gui.fill(x, y + 2, x + 3, y + 5, -16337196);
        float titleScale = 0.58f;
        this.drawScaledString(gui, boldTitle, x + 8, y, titleScale, -1);
        float descScale = 0.5f;
        int rowY = y + 6;
        for (int i = 0; i < Math.min(2, lines.size()); ++i) {
            this.drawScaledString(gui, lines.get(i), x + 8, rowY, descScale, -7035976);
            rowY += 6;
        }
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

    private int getRealPlayerId() {
        if (this.cachedPlayerId != -1) {
            return this.cachedPlayerId;
        }
        try {
            Class<?> cacheClass = Class.forName("ro.solarstudios.flowcity.egk.utility.id.client.OwnIdClientCache");
            Method getOwnIdMethod = cacheClass.getMethod("get", new Class[0]);
            this.cachedPlayerId = (Integer)getOwnIdMethod.invoke(null, new Object[0]);
        }
        catch (Exception e) {
            if (Minecraft.getInstance().player != null) {
                this.cachedPlayerId = Minecraft.getInstance().player.getId();
            }
            return 999;
        }
        return this.cachedPlayerId;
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
