package ro.solarstudios.flowcity.egk.jobs.farmer.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketRefillMachinery;
import org.joml.Matrix4f;

public class FarmerRefillScreen
extends Screen {
    private static final ResourceLocation ICON_TRACTOR = new ResourceLocation("egk", "textures/item/icons/tractor.png");
    private int guiWidth;
    private final int guiHeight = 145;
    private int x;
    private int y;
    private int btn1W;
    private int btn2W;
    private int btn3W;
    private int btn1X;
    private int btn2X;
    private int btn3X;
    private String activeCropType = null;
    private long startFillTime = 0L;
    private final int fillDurationMs = 5000;
    private boolean isFinished = false;
    private int lastPctInt = -1;
    private String cachedStatus = "";

    public FarmerRefillScreen() {
        super((Component)Component.literal((String)"Incarcare Semanatoare"));
    }

    protected void init() {
        String title = "INCARCARE SEMANATOARE";
        String subtitle = "Alege cultura pe care vrei sa o incarci:";
        int titleW = this.font.width(title);
        int subW = this.font.width(subtitle);
        this.btn1W = this.font.width("1. Seminte de Grau") + 20;
        this.btn2W = this.font.width("2. Cartofi") + 20;
        this.btn3W = this.font.width("3. Morcovi") + 20;
        int maxBtnW = Math.max(this.btn1W, Math.max(this.btn2W, this.btn3W));
        this.btn1W = maxBtnW = Math.max(maxBtnW, 140);
        this.btn2W = maxBtnW;
        this.btn3W = maxBtnW;
        this.guiWidth = Math.max(220, Math.max(titleW + 50, Math.max(subW + 50, maxBtnW + 50)));
        this.x = (this.width - this.guiWidth) / 2;
        this.y = (this.height - 145) / 2;
        this.btn1X = this.x + (this.guiWidth - this.btn1W) / 2;
        this.btn2X = this.x + (this.guiWidth - this.btn2W) / 2;
        this.btn3X = this.x + (this.guiWidth - this.btn3W) / 2;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        this.drawRadialGlow(graphics, this.x + 40, this.y + 40, 100.0f, 168868225);
        this.drawRadialGlow(graphics, this.x + this.guiWidth - 40, this.y + 145 - 40, 100.0f, 183868939);
        this.fillGradientVertical(graphics, this.x, this.y, this.x + this.guiWidth, this.y + 145, -301526512, -100530940);
        this.renderThinBorder(graphics, this.x, this.y, this.guiWidth, 145, 571521409);
        graphics.fill(this.x + 1, this.y + 1, this.x + this.guiWidth - 1, this.y + 36, 572401979);
        graphics.fill(this.x, this.y + 36, this.x + this.guiWidth, this.y + 37, 856734081);
        graphics.fill(this.x, this.y + 37, this.x + this.guiWidth, this.y + 38, 352739142);
        int iconFrameX = this.x + 10;
        int iconFrameY = this.y + 6;
        graphics.fill(iconFrameX, iconFrameY, iconFrameX + 24, iconFrameY + 24, 437303681);
        this.renderThinBorder(graphics, iconFrameX, iconFrameY, 24, 24, 859100057);
        this.drawIcon(graphics, ICON_TRACTOR, iconFrameX + 4, iconFrameY + 4, 16);
        this.drawScaledString(graphics, "INCARCARE", this.x + 38, this.y + 9, 0.44f, -15681151);
        this.drawScaledString(graphics, "Semanatoare", this.x + 38, this.y + 17, 0.75f, -1);
        int closeBtnSize = 16;
        int closeBtnX = this.x + this.guiWidth - 10 - closeBtnSize;
        int closeBtnY = this.y + (36 - closeBtnSize) / 2;
        boolean hoverClose = mouseX >= closeBtnX && mouseX <= closeBtnX + closeBtnSize && mouseY >= closeBtnY && mouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        graphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(graphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        float xScale = 1.0f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(graphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        if (this.activeCropType == null) {
            this.drawCenteredScaledString(graphics, "Alege cultura pe care vrei sa o incarci:", this.x + this.guiWidth / 2, this.y + 43, 0.5f, -7035976);
            this.drawButton(graphics, this.btn1X, this.y + 54, this.btn1W, 16, "1. Seminte de Grau", -13726889, mouseX, mouseY);
            this.drawButton(graphics, this.btn2X, this.y + 74, this.btn2W, 16, "2. Cartofi", -2448096, mouseX, mouseY);
            this.drawButton(graphics, this.btn3X, this.y + 94, this.btn3W, 16, "3. Morcovi", -5103070, mouseX, mouseY);
        } else {
            long elapsed = System.currentTimeMillis() - this.startFillTime;
            float pct = Math.min(1.0f, (float)elapsed / 5000.0f);
            int pctInt = (int)(pct * 100.0f);
            if (pctInt != this.lastPctInt) {
                this.lastPctInt = pctInt;
                this.cachedStatus = "Se incarca... " + pctInt + "%";
            }
            this.drawCenteredScaledString(graphics, this.cachedStatus, this.x + this.guiWidth / 2, this.y + 52, 0.58f, -1);
            int barW = this.guiWidth - 40;
            int barH = 10;
            int barX = this.x + 20;
            int barY = this.y + 68;
            graphics.fill(barX, barY, barX + barW, barY + barH, -16644585);
            this.renderThinBorder(graphics, barX, barY, barW, barH, 0x1AFFFFFF);
            if (pct > 0.0f) {
                this.fillGradientHorizontal(graphics, barX + 1, barY + 1, barX + 1 + (int)((float)(barW - 2) * pct), barY + barH - 1, -15681151, -13315175);
            }
            this.drawCenteredScaledString(graphics, "Apasa ESC / Inchide pentru a opri", this.x + this.guiWidth / 2, this.y + 95, 0.5f, -7829368);
            if (pct >= 1.0f && !this.isFinished) {
                this.isFinished = true;
                ModNetwork.sendToServer(new PacketRefillMachinery(this.activeCropType, 1.0f));
                this.onClose();
            }
        }
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int closeBtnSize = 16;
            int closeBtnX = this.x + this.guiWidth - 10 - closeBtnSize;
            int closeBtnY = this.y + (36 - closeBtnSize) / 2;
            if (mouseX >= (double)closeBtnX && mouseX <= (double)(closeBtnX + closeBtnSize) && mouseY >= (double)closeBtnY && mouseY <= (double)(closeBtnY + closeBtnSize)) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            if (this.activeCropType == null) {
                if (this.checkHover(this.btn1X, this.y + 54, this.btn1W, 16, mouseX, mouseY)) {
                    this.playClickSound();
                    this.startFilling("WHEAT");
                    return true;
                }
                if (this.checkHover(this.btn2X, this.y + 74, this.btn2W, 16, mouseX, mouseY)) {
                    this.playClickSound();
                    this.startFilling("POTATO");
                    return true;
                }
                if (this.checkHover(this.btn3X, this.y + 94, this.btn3W, 16, mouseX, mouseY)) {
                    this.playClickSound();
                    this.startFilling("CARROT");
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void startFilling(String cropType) {
        this.activeCropType = cropType;
        this.startFillTime = System.currentTimeMillis();
        this.isFinished = false;
    }

    public void onClose() {
        long elapsed;
        float pct;
        if (this.activeCropType != null && !this.isFinished && (pct = Math.min(1.0f, (float)(elapsed = System.currentTimeMillis() - this.startFillTime) / 5000.0f)) > 0.05f) {
            ModNetwork.sendToServer(new PacketRefillMachinery(this.activeCropType, pct));
        }
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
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
        int steps = 20;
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

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String label, int color, int mx, int my) {
        boolean hover = this.checkHover(bx, by, bw, bh, mx, my);
        int startCol = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int endCol = hover ? color | 0x333333 : color & Integer.MAX_VALUE | 0x50000000;
        this.fillGradientHorizontal(graphics, bx, by, bx + bw, by + bh, startCol, endCol);
        this.renderThinBorder(graphics, bx, by, bw, bh, hover ? -1 : 0x40FFFFFF);
        float btnScale = 0.52f;
        float btnTextY = (float)by + ((float)bh - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(graphics, label, bx + bw / 2, (int)btnTextY, btnScale, -1);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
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

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        }
    }
}
