package ro.solarstudios.flowcity.mdt.flow;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class CyberRenderHelper {
    public static final int VIRTUAL_WIDTH = 640;
    public static final int VIRTUAL_HEIGHT = 360;
    private static final Random random = new Random();

    public static void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void draw2DLine(GuiGraphics gui, float x1, float y1, float x2, float y2, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, x1, y1, 0.0f).color(red, green, blue, alpha).endVertex();
        buffer.vertex(matrix, x2, y2, 0.0f).color(red, green, blue, alpha).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    public static void draw2DLines(GuiGraphics gui, List<Line> lines) {
        if (lines.isEmpty()) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        for (Line line : lines) {
            float alpha = (float)(line.color >> 24 & 0xFF) / 255.0f;
            float red = (float)(line.color >> 16 & 0xFF) / 255.0f;
            float green = (float)(line.color >> 8 & 0xFF) / 255.0f;
            float blue = (float)(line.color & 0xFF) / 255.0f;
            buffer.vertex(matrix, line.x1, line.y1, 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, line.x2, line.y2, 0.0f).color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    public static void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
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

    public static void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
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

    public static void fillGradientHorizontal(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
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

    public static void drawGlobe(GuiGraphics gui, float x, float y, float r, float timeSec) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float angleY = timeSec * 0.45f;
        float angleX = 0.25f;
        int color = 571521409;
        int latRings = 5;
        for (int i = 1; i < latRings; ++i) {
            float lat = (float)(Math.PI * (double)i / (double)latRings - 1.5707963267948966);
            CyberRenderHelper.drawLatCircle(gui, x, y, r, lat, angleX, angleY, color);
        }
        int lonRings = 6;
        for (int i = 0; i < lonRings; ++i) {
            float lon = (float)(Math.PI * (double)i / (double)lonRings);
            CyberRenderHelper.drawLonCircle(gui, x, y, r, lon, angleX, angleY, color);
        }
        RenderSystem.disableBlend();
    }

    private static void drawLatCircle(GuiGraphics gui, float cx, float cy, float r, float lat, float angleX, float angleY, int color) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        int steps = 24;
        float cosLat = (float)Math.cos(lat);
        float sinLat = (float)Math.sin(lat);
        for (int i = 0; i <= steps; ++i) {
            float lon = (float)(Math.PI * 2 * (double)i / (double)steps);
            float x = r * cosLat * (float)Math.sin(lon);
            float y = r * sinLat;
            float z = r * cosLat * (float)Math.cos(lon);
            float x1 = x * (float)Math.cos(angleY) - z * (float)Math.sin(angleY);
            float z1 = x * (float)Math.sin(angleY) + z * (float)Math.cos(angleY);
            float y2 = y * (float)Math.cos(angleX) - z1 * (float)Math.sin(angleX);
            buffer.vertex(matrix, cx + x1, cy + y2, 0.0f).color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
    }

    private static void drawLonCircle(GuiGraphics gui, float cx, float cy, float r, float lon, float angleX, float angleY, int color) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        int steps = 24;
        for (int i = 0; i <= steps; ++i) {
            float lat = (float)(Math.PI * 2 * (double)i / (double)steps);
            float x = r * (float)Math.cos(lat) * (float)Math.sin(lon);
            float y = r * (float)Math.sin(lat);
            float z = r * (float)Math.cos(lat) * (float)Math.cos(lon);
            float x1 = x * (float)Math.cos(angleY) - z * (float)Math.sin(angleY);
            float z1 = x * (float)Math.sin(angleY) + z * (float)Math.cos(angleY);
            float y2 = y * (float)Math.cos(angleX) - z1 * (float)Math.sin(angleX);
            buffer.vertex(matrix, cx + x1, cy + y2, 0.0f).color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
    }

    public static void drawBorderLaserTrace(GuiGraphics gui, int x, int y, int w, int h, float timeSec, int colorHex) {
        float speed = 0.3f;
        float progress = timeSec * speed % 1.0f;
        int perimeter = 2 * w + 2 * h;
        int d = (int)(progress * (float)perimeter);
        int trailLength = 15;
        for (int i = 0; i < trailLength; ++i) {
            float py;
            float px;
            int currentD = (d - i + perimeter) % perimeter;
            if (currentD < w) {
                px = x + currentD;
                py = y;
            } else if (currentD < w + h) {
                px = x + w - 1;
                py = y + (currentD - w);
            } else if (currentD < 2 * w + h) {
                px = x + w - 1 - (currentD - w - h);
                py = y + h - 1;
            } else {
                px = x;
                py = y + h - 1 - (currentD - 2 * w - h);
            }
            float alpha = 1.0f - (float)i / (float)trailLength;
            int alphaInt = (int)(alpha * 255.0f * 0.8f);
            int color = alphaInt << 24 | colorHex & 0xFFFFFF;
            gui.fill((int)px - 1, (int)py - 1, (int)px + 2, (int)py + 2, color);
        }
    }

    public static int blendColors(int c1, int c2, float t) {
        int a1 = c1 >> 24 & 0xFF;
        int r1 = c1 >> 16 & 0xFF;
        int g1 = c1 >> 8 & 0xFF;
        int b1 = c1 & 0xFF;
        int a2 = c2 >> 24 & 0xFF;
        int r2 = c2 >> 16 & 0xFF;
        int g2 = c2 >> 8 & 0xFF;
        int b2 = c2 & 0xFF;
        int a = (int)((float)a1 + (float)(a2 - a1) * t);
        int r = (int)((float)r1 + (float)(r2 - r1) * t);
        int g = (int)((float)g1 + (float)(g2 - g1) * t);
        int b = (int)((float)b1 + (float)(b2 - b1) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static String trimToWidth(Font font, String text, int maxPixelWidth) {
        if (text == null || font.width(text) <= maxPixelWidth) {
            return text;
        }
        String ellipsis = "...";
        int ellipsisW = font.width(ellipsis);
        int avail = maxPixelWidth - ellipsisW;
        if (avail <= 0) {
            return ellipsis;
        }
        return font.plainSubstrByWidth(text, avail) + ellipsis;
    }

    public static void drawGlassPanel(GuiGraphics graphics, int x, int y, int width, int height, int bgColor, int borderColor) {
        graphics.fill(x, y + 2, x + width, y + height - 2, bgColor);
        graphics.fill(x + 2, y, x + width - 2, y + 1, bgColor);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, bgColor);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, bgColor);
        graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, bgColor);
        graphics.fill(x + 2, y, x + width - 2, y + 1, 0x40FFFFFF);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, 0x20FFFFFF);
        graphics.fill(x + 2, y, x + width - 2, y + 1, borderColor);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, borderColor);
        graphics.fill(x, y + 2, x + 1, y + height - 2, borderColor);
        graphics.fill(x + width - 1, y + 2, x + width, y + height - 2, borderColor);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, borderColor);
        graphics.fill(x + width - 2, y + 1, x + width - 1, y + 2, borderColor);
        graphics.fill(x + 1, y + height - 2, x + 2, y + height - 1, borderColor);
        graphics.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, borderColor);
    }

    public static int interpolateColor(int color1, int color2, float factor) {
        factor = Math.max(0.0f, Math.min(1.0f, factor));
        int a1 = color1 >> 24 & 0xFF;
        int r1 = color1 >> 16 & 0xFF;
        int g1 = color1 >> 8 & 0xFF;
        int b1 = color1 & 0xFF;
        int a2 = color2 >> 24 & 0xFF;
        int r2 = color2 >> 16 & 0xFF;
        int g2 = color2 >> 8 & 0xFF;
        int b2 = color2 & 0xFF;
        int a = (int)((float)a1 + (float)(a2 - a1) * factor);
        int r = (int)((float)r1 + (float)(r2 - r1) * factor);
        int g = (int)((float)g1 + (float)(g2 - g1) * factor);
        int b = (int)((float)b1 + (float)(b2 - b1) * factor);
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static int withAlpha(int color, float alpha) {
        int a = (int)(alpha * 255.0f) & 0xFF;
        return a << 24 | color & 0xFFFFFF;
    }

    public static void drawCenteredScaledString(GuiGraphics graphics, Font font, String text, int centerX, int y, int color, float scale) {
        graphics.pose().pushPose();
        int width = font.width(text);
        float scaledWidth = (float)width * scale;
        graphics.pose().translate((float)centerX - scaledWidth / 2.0f, (float)y, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    public static void drawRoundBadge(GuiGraphics graphics, Font font, String label, int x, int y, int badgeColor, int textColor) {
        String trimmedLabel = CyberRenderHelper.trimToWidth(font, label, 80);
        int textWidth = font.width(trimmedLabel);
        int paddingH = 4;
        int height = 11;
        int totalWidth = textWidth + paddingH * 2;
        graphics.fill(x + 1, y, x + totalWidth - 1, y + height, badgeColor);
        graphics.fill(x, y + 1, x + 1, y + height - 1, badgeColor);
        graphics.fill(x + totalWidth - 1, y + 1, x + totalWidth, y + height - 1, badgeColor);
        graphics.drawString(font, trimmedLabel, x + paddingH, y + 2, textColor, false);
    }

    public static class Line {
        public final float x1;
        public final float y1;
        public final float x2;
        public final float y2;
        public final int color;

        public Line(float x1, float y1, float x2, float y2, int color) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.color = color;
        }
    }

    public static class Sparkle {
        public double x;
        public double y;
        public double vx;
        public double vy;
        public float alpha;
        public int color;
        public float size;

        public Sparkle(double x, double y, double vx, double vy, int color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.alpha = 1.0f;
            this.color = color;
            this.size = 2.0f + random.nextFloat() * 2.0f;
        }

        public void update() {
            this.x += this.vx;
            this.y += this.vy;
            this.vy += 0.04;
            this.alpha -= 0.025f;
        }
    }

    public static class Particle {
        public double x;
        public double y;
        public double size;
        public double speedX;
        public double speedY;
        public int color;
        public float alpha;
        public float angle;
        public float spin;

        public Particle(boolean fullRandom) {
            this.reset(fullRandom);
        }

        public void reset(boolean fullRandom) {
            this.x = random.nextDouble() * 640.0;
            this.y = fullRandom ? random.nextDouble() * 360.0 : 370.0;
            this.size = random.nextDouble() * 3.5 + 2.0;
            this.speedX = (random.nextDouble() - 0.5) * 0.4;
            this.speedY = -random.nextDouble() * 0.6 - 0.2;
            int r = random.nextInt(3);
            this.color = r == 0 ? 1096065 : (r == 1 ? 11032055 : 16096779);
            this.alpha = random.nextFloat() * 0.35f + 0.2f;
            this.spin = (random.nextFloat() - 0.5f) * 0.015f;
            this.angle = random.nextFloat() * (float)Math.PI;
        }

        public void update(double mouseX, double mouseY) {
            this.x += this.speedX;
            this.y += this.speedY;
            this.angle += this.spin;
            double dx = this.x - mouseX;
            double dy = this.y - mouseY;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist < 110.0) {
                double force = (110.0 - dist) / 110.0;
                this.x += dx / dist * force * 1.5;
                this.y += dy / dist * force * 1.5;
            }
            if (this.y < -10.0) {
                this.reset(false);
            }
            if (this.x < 0.0 || this.x > 640.0) {
                this.speedX = -this.speedX;
            }
        }

        public void draw(GuiGraphics gui, float globalAlpha) {
            if (globalAlpha <= 0.0f) {
                return;
            }
            gui.pose().pushPose();
            gui.pose().translate(this.x, this.y, 0.0);
            gui.pose().mulPose(Axis.ZP.rotation(this.angle));
            int colorWithAlpha = (int)(this.alpha * globalAlpha * 255.0f) << 24 | this.color & 0xFFFFFF;
            int halfSize = (int)(this.size / 2.0);
            gui.fill(-halfSize, -halfSize, halfSize, halfSize, colorWithAlpha);
            int borderColor = (int)(this.alpha * 0.3f * globalAlpha * 255.0f) << 24 | 0xFFFFFF;
            CyberRenderHelper.renderThinBorder(gui, -halfSize, -halfSize, (int)this.size, (int)this.size, borderColor);
            gui.pose().popPose();
        }
    }
}
