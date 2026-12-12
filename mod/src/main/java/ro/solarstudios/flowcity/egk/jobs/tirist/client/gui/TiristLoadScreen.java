package ro.solarstudios.flowcity.egk.jobs.tirist.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketRequestTiristLoad;
import org.joml.Matrix4f;

public class TiristLoadScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private final String stationName;
    private final boolean hasTruck;
    private final int truckEntityId;
    private boolean isLoading = false;
    private int progressTicks = 0;

    public TiristLoadScreen(String stationName, boolean hasTruck, int truckEntityId) {
        super((Component)Component.literal((String)"Incarcare Camion"));
        this.stationName = stationName;
        this.hasTruck = hasTruck;
        this.truckEntityId = truckEntityId;
    }

    protected void init() {
        super.init();
    }

    public void tick() {
        if (this.isLoading) {
            ++this.progressTicks;
            if (this.progressTicks >= 60) {
                this.isLoading = false;
                ModNetwork.sendToServer(new PacketRequestTiristLoad(this.stationName, this.truckEntityId));
                this.onClose();
            }
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int statusBorder;
        int statusBg;
        int statusColor;
        String statusTxt;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 320.0f, 180.0f, 150.0f, 172393140);
        int cardW = 320;
        int cardH = 180;
        int cardX = (int)((640.0f - (float)cardW) / 2.0f);
        int cardY = (int)((360.0f - (float)cardH) / 2.0f);
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -301000918, -100333030);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 0x22FFFFFF);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 36, 572401979);
        guiGraphics.fill(cardX, cardY + 36, cardX + cardW, cardY + 37, 860258996);
        this.drawCenteredScaledString(guiGraphics, "INCARCARE CAMION - DEPOZIT", cardX + cardW / 2, cardY + 10, 0.7f, -12156236);
        this.drawCenteredScaledString(guiGraphics, "Locatie: Parcare " + this.stationName, cardX + cardW / 2, cardY + 22, 0.5f, -7035976);
        int closeBtnSize = 16;
        int closeBtnX = cardX + cardW - 8 - closeBtnSize;
        int closeBtnY = cardY + (36 - closeBtnSize) / 2;
        boolean hoverClose = !this.isLoading && virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + closeBtnSize && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        guiGraphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(guiGraphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        this.drawCenteredScaledString(guiGraphics, "\u2716", closeBtnX + closeBtnSize / 2, (int)((float)closeBtnY + ((float)closeBtnSize - 6.2999997f) / 2.0f), 0.7f, hoverClose ? -495247 : -7035976);
        if (this.hasTruck) {
            statusTxt = "CAMION PARCAT CORESPUNZATOR";
            statusColor = -13315175;
            statusBg = 437303681;
            statusBorder = 859100057;
        } else {
            statusTxt = "CAMION NEPARCAT IN PARCARE";
            statusColor = -495247;
            statusBg = 451888196;
            statusBorder = 871919985;
        }
        int badgeW = 200;
        int badgeH = 20;
        int badgeX = cardX + (cardW - badgeW) / 2;
        int badgeY = cardY + 54;
        guiGraphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, statusBg);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, badgeW, badgeH, statusBorder);
        this.drawCenteredScaledString(guiGraphics, statusTxt, badgeX + badgeW / 2, (int)((float)badgeY + ((float)badgeH - 5.4f) / 2.0f), 0.6f, statusColor);
        if (!this.hasTruck && !this.isLoading) {
            this.drawCenteredScaledString(guiGraphics, "(Parcheaza camionul propriu in parcare)", cardX + cardW / 2, cardY + 80, 0.48f, -10193781);
        }
        if (this.isLoading) {
            float pct = Math.min(1.0f, (float)this.progressTicks / 60.0f);
            int barW = 200;
            int barH = 14;
            int barX = cardX + (cardW - barW) / 2;
            int barY = cardY + 90;
            guiGraphics.fill(barX, barY, barX + barW, barY + barH, -16644585);
            this.renderThinBorder(guiGraphics, barX, barY, barW, barH, 0x1AFFFFFF);
            int fillW = (int)((float)(barW - 2) * pct);
            if (fillW > 0) {
                this.fillGradientHorizontal(guiGraphics, barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, -12156236, -10443270);
            }
            int percentage = (int)(pct * 100.0f);
            String progressStr = "Incarcare container... " + percentage + "%";
            this.drawCenteredScaledString(guiGraphics, progressStr, cardX + cardW / 2, (int)((float)barY + ((float)barH - 4.9500003f) / 2.0f), 0.55f, -1);
        }
        if (!this.isLoading) {
            int btnBg;
            boolean hoverBtn;
            int btnW = 120;
            int btnH = 24;
            int btnX = cardX + (cardW - btnW) / 2;
            int btnY = cardY + 124;
            boolean canLoad = this.hasTruck;
            hoverBtn = canLoad && virtualMouseX >= btnX && virtualMouseX <= btnX + btnW && virtualMouseY >= btnY && virtualMouseY <= btnY + btnH;
            btnBg = canLoad ? (hoverBtn ? -297368908 : -1153006924) : (522070331);
            int btnBorder = canLoad ? (hoverBtn ? -10443270 : 861971962) : 0x1AFFFFFF;
            int btnTextCol = canLoad ? -1 : -10193781;
            guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            this.renderThinBorder(guiGraphics, btnX, btnY, btnW, btnH, btnBorder);
            this.drawCenteredScaledString(guiGraphics, "INCARCA MARFA", btnX + btnW / 2, (int)((float)btnY + ((float)btnH - 5.4f) / 2.0f), 0.6f, btnTextCol);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        int cardW = 320;
        int cardH = 180;
        int cardX = (int)((640.0f - (float)cardW) / 2.0f);
        int cardY = (int)((360.0f - (float)cardH) / 2.0f);
        int closeBtnSize = 16;
        int closeBtnX = cardX + cardW - 8 - closeBtnSize;
        int closeBtnY = cardY + (36 - closeBtnSize) / 2;
        if (!this.isLoading && mX >= closeBtnX && mX <= closeBtnX + closeBtnSize && mY >= closeBtnY && mY <= closeBtnY + closeBtnSize) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        if (!this.isLoading) {
            int btnW = 120;
            int btnH = 24;
            int btnX = cardX + (cardW - btnW) / 2;
            int btnY = cardY + 124;
            if (this.hasTruck && mX >= btnX && mX <= btnX + btnW && mY >= btnY && mY <= btnY + btnH) {
                this.playClickSound();
                this.isLoading = true;
                this.progressTicks = 0;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public boolean isPauseScreen() {
        return false;
    }
}
