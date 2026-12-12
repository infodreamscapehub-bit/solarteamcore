package ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui;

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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;

public class PizzaChefCatalogScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final ResourceLocation ICON_PIZZA = new ResourceLocation("egk", "textures/item/icons/pizza_delivery.png");
    private final Screen parentScreen;

    public PizzaChefCatalogScreen(Screen parentScreen) {
        super((Component)Component.literal((String)"Catalog Retete Pizza"));
        this.parentScreen = parentScreen;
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
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 120.0f, 100.0f, 180.0f, 183871011);
        this.drawRadialGlow(guiGraphics, 520.0f, 260.0f, 180.0f, 183452740);
        int cardX = 40;
        int cardY = 20;
        int cardW = 560;
        int cardH = 320;
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -299035121, -98956537);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 586524195);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 44, 572401979);
        guiGraphics.fill(cardX, cardY + 44, cardX + cardW, cardY + 45, 871736867);
        guiGraphics.fill(cardX, cardY + 45, cardX + cardW, cardY + 46, 361377822);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 8;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 452306467);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 28, 28, 871736867);
        this.drawIcon(guiGraphics, ICON_PIZZA, iconFrameX + 4, iconFrameY + 4, 20);
        this.drawScaledString(guiGraphics, "CATALOG RETETE PIZZA CHEF", cardX + 46, cardY + 11, 0.44f, -678365);
        this.drawScaledString(guiGraphics, "Ingrediente si parametrii de coacere recomandati", cardX + 46, cardY + 21, 0.65f, -1);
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
        int startX = cardX + 15;
        int startY = cardY + 54;
        int colW = 260;
        int rowH = 100;
        int gapX = 10;
        int gapY = 10;
        this.drawRecipeCard(guiGraphics, startX, startY, colW, rowH, "Margherita", new String[]{"- Sos Rosii (2-4 buc)", "- Mozzarella (2-4 buc)", "- Busuioc (1-3 buc)", "- Ulei Masline (1-2 buc)", "- Rosii Cherry (1-3 buc)"}, 350.0f, 15.0f, virtualMouseX, virtualMouseY);
        this.drawRecipeCard(guiGraphics, startX + colW + gapX, startY, colW, rowH, "Pepperoni", new String[]{"- Sos Rosii (2-4 buc)", "- Mozzarella (2-4 buc)", "- Salam Pepperoni (3-6 buc)", "- Ardei Iute (1-3 buc)", "- Usturoi (1-2 buc)", "- Oregano (1-3 buc)"}, 380.0f, 20.0f, virtualMouseX, virtualMouseY);
        this.drawRecipeCard(guiGraphics, startX, startY + rowH + gapY, colW, rowH, "Quattro Formaggi", new String[]{"- Sos Rosii (1-2 buc)", "- Mozzarella (2-4 buc)", "- Gorgonzola (2-4 buc)", "- Parmezan (2-4 buc)", "- Cheddar (1-3 buc)", "- Emmental (1-3 buc)"}, 400.0f, 25.0f, virtualMouseX, virtualMouseY);
        this.drawRecipeCard(guiGraphics, startX + colW + gapX, startY + rowH + gapY, colW, rowH, "Pizza Rustica", new String[]{"- Sos Rosii (2-4 buc)", "- Mozzarella (2-4 buc)", "- Sunca (2-4 buc)", "- Ciuperci (2-4 buc)", "- Masline (2-4 buc)", "- Porumb (1-3 buc)", "- Bacon (1-3 buc)"}, 420.0f, 30.0f, virtualMouseX, virtualMouseY);
        int btnW = 100;
        int btnH = 20;
        int btnX = cardX + (cardW - btnW) / 2;
        int btnY = cardY + cardH - 28;
        this.drawButton(guiGraphics, btnX, btnY, btnW, btnH, "Inapoi", -7720930, virtualMouseX, virtualMouseY);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void drawRecipeCard(GuiGraphics g, int rx, int ry, int rw, int rh, String name, String[] ingredients, float temp, float time, int mx, int my) {
        boolean hover = mx >= rx && mx <= rx + rw && my >= ry && my <= ry + rh;
        g.fill(rx, ry, rx + rw, ry + rh, hover ? 0x22FFFFFF : 0x14FFFFFF);
        this.renderThinBorder(g, rx, ry, rw, rh, hover ? 1089840675 : 0xDFFFFFF);
        g.fill(rx, ry, rx + 3, ry + rh, -678365);
        this.drawScaledString(g, name, rx + 10, ry + 6, 0.75f, -149170);
        String targetBake = String.format("%.0f \u00b0C | %.0f s", Float.valueOf(temp), Float.valueOf(time));
        int targetBakeW = (int)((float)this.font.width(targetBake) * 0.58f);
        this.drawScaledString(g, targetBake, rx + rw - 10 - targetBakeW, ry + 8, 0.58f, -2320);
        int startIngY = ry + 22;
        for (int i = 0; i < ingredients.length; ++i) {
            this.drawScaledString(g, ingredients[i], rx + 12, startIngY + i * 10, 0.52f, -1906448);
        }
    }

    public boolean mouseClicked(double rawMx, double rawMy, int button) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        double mx = rawMx / (double)scaleX;
        double my = rawMy / (double)scaleY;
        int cardX = 40;
        int cardY = 20;
        int cardW = 560;
        int cardH = 320;
        int closeBtnSize = 24;
        int closeBtnX = cardX + cardW - 12 - closeBtnSize;
        int closeBtnY = cardY + (44 - closeBtnSize) / 2;
        if (this.checkHover(closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, mx, my)) {
            this.playClickSound();
            Minecraft.getInstance().setScreen(this.parentScreen);
            return true;
        }
        int btnW = 100;
        int btnX = cardX + (cardW - btnW) / 2;
        int btnY = cardY + cardH - 28;
        int btnH = 20;
        if (this.checkHover(btnX, btnY, btnW, btnH, mx, my)) {
            this.playClickSound();
            Minecraft.getInstance().setScreen(this.parentScreen);
            return true;
        }
        return super.mouseClicked(rawMx, rawMy, button);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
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

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String label, int color, int mx, int my) {
        boolean hover = this.checkHover(bx, by, bw, bh, mx, my);
        int startCol = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int endCol = hover ? color | 0x333333 : color & Integer.MAX_VALUE | 0x50000000;
        this.fillGradientHorizontal(graphics, bx, by, bx + bw, by + bh, startCol, endCol);
        this.renderThinBorder(graphics, bx, by, bw, bh, hover ? -1 : 0x40FFFFFF);
        float btnScale = 0.65f;
        float btnTextY = (float)by + ((float)bh - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(graphics, label, bx + bw / 2, (int)btnTextY, btnScale, -1);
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
}
