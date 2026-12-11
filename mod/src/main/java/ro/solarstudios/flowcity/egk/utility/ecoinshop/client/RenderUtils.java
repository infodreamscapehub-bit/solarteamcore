package ro.solarstudios.flowcity.egk.utility.ecoinshop.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class RenderUtils {
    private RenderUtils() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void renderEntity(GuiGraphics g, int x, int y, int scale, Quaternionf pose, Entity entity) {
        g.pose().pushPose();
        g.pose().translate((double)x, (double)y, 50.0);
        g.pose().mulPoseMatrix(new Matrix4f().scaling((float)scale, (float)scale, (float)(-scale)));
        g.pose().mulPose(pose);
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        try {
            RenderSystem.runAsFancy(() -> dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0f, 1.0f, g.pose(), (MultiBufferSource)g.bufferSource(), 0xF000F0));
        }
        finally {
            g.bufferSource().endBatch();
            dispatcher.setRenderShadow(true);
            g.pose().popPose();
            Lighting.setupFor3DItems();
        }
    }

    public static String trimToWidth(Font font, String text, int maxPixelWidth) {
        if (text == null || font.width(text) <= maxPixelWidth) {
            return text;
        }
        String ellipsis = "...";
        int available = maxPixelWidth - font.width(ellipsis);
        if (available <= 0) {
            return ellipsis;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (font.width(result.toString() + c) > available) break;
            result.append(c);
        }
        return String.valueOf(result) + ellipsis;
    }

    public static void drawGlassPanel(GuiGraphics g, int x, int y, int width, int height, int bg, int border) {
        g.fill(x, y + 2, x + width, y + height - 2, bg);
        g.fill(x + 2, y, x + width - 2, y + 1, bg);
        g.fill(x + 1, y + 1, x + width - 1, y + 2, bg);
        g.fill(x + 2, y + height - 1, x + width - 2, y + height, bg);
        g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, bg);
        g.fill(x + 2, y, x + width - 2, y + 1, border);
        g.fill(x + 2, y + height - 1, x + width - 2, y + height, border);
        g.fill(x, y + 2, x + 1, y + height - 2, border);
        g.fill(x + width - 1, y + 2, x + width, y + height - 2, border);
        g.fill(x + 1, y + 1, x + 2, y + 2, border);
        g.fill(x + width - 2, y + 1, x + width - 1, y + 2, border);
        g.fill(x + 1, y + height - 2, x + 2, y + height - 1, border);
        g.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, border);
    }

    public static void drawCenteredString(GuiGraphics g, Font font, String text, int centerX, int y, int color) {
        String value = RenderUtils.trimToWidth(font, text, 180);
        g.drawString(font, value, centerX - font.width(value) / 2, y, color, true);
    }

    public static void drawScaledString(GuiGraphics g, Font font, String text, int x, int y, int color, float scale, boolean shadow) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, Math.round((float)x / scale), Math.round((float)y / scale), color, shadow);
        g.pose().popPose();
    }

    public static void drawCenteredScaledString(GuiGraphics g, Font font, String text, int centerX, int y, int color, float scale) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, Math.round((float)centerX / scale) - font.width(text) / 2, Math.round((float)y / scale), color, true);
        g.pose().popPose();
    }

    public static void drawWrappedScaledString(GuiGraphics g, Font font, String text, int x, int y, int width, int maxLines, int color, float scale, boolean shadow) {
        List<String> lines = RenderUtils.wrap(font, text, (int)((float)width / scale), maxLines);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        int sx = Math.round((float)x / scale);
        int sy = Math.round((float)y / scale);
        for (int i = 0; i < lines.size(); ++i) {
            g.drawString(font, lines.get(i), sx, sy + i * 9, color, shadow);
        }
        g.pose().popPose();
    }

    public static void drawCenteredWrappedScaledString(GuiGraphics g, Font font, String text, int centerX, int y, int width, int maxLines, int color, float scale, boolean shadow) {
        List<String> lines = RenderUtils.wrap(font, text, (int)((float)width / scale), maxLines);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        int cx = Math.round((float)centerX / scale);
        int sy = Math.round((float)y / scale);
        for (int i = 0; i < lines.size(); ++i) {
            g.drawString(font, lines.get(i), cx - font.width(lines.get(i)) / 2, sy + i * 9, color, shadow);
        }
        g.pose().popPose();
    }

    private static List<String> wrap(Font font, String text, int width, int maxLines) {
        ArrayList<String> lines = new ArrayList<String>();
        if (text == null || text.isBlank()) {
            return lines;
        }
        String[] words = text.trim().split("\\s+");
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < words.length; ++i) {
            String candidate;
            String string = candidate = line.isEmpty() ? words[i] : String.valueOf(line) + " " + words[i];
            if (font.width(candidate) <= width) {
                line.replace(0, line.length(), candidate);
                continue;
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
            line.setLength(0);
            if (lines.size() >= maxLines - 1) {
                StringBuilder rest = new StringBuilder(words[i]);
                for (int j = i + 1; j < words.length; ++j) {
                    rest.append(' ').append(words[j]);
                }
                lines.add(RenderUtils.trimToWidth(font, rest.toString(), width));
                return lines;
            }
            line.append(words[i]);
        }
        if (!line.isEmpty() && lines.size() < maxLines) {
            lines.add(line.toString());
        }
        return lines;
    }

    public static void drawRightAlignedBadge(GuiGraphics g, Font font, String label, int rightX, int y, int bg, int text, int border, float scale) {
        if (label == null || label.isEmpty()) {
            return;
        }
        int width = Math.round((float)font.width(label) * scale) + 8;
        RenderUtils.drawGlassPanel(g, rightX - width, y, width, 11, bg, border);
        RenderUtils.drawScaledString(g, font, label, rightX - width + 4, Math.round((float)y + (11.0f - 8.0f * scale) / 2.0f), text, scale, false);
    }

    public static void drawCloseCross(GuiGraphics g, int cx, int cy, int size, int color) {
        int half = size / 2;
        for (int i = -half; i <= half; ++i) {
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
        }
    }

    public static int parseHexColor(String hex, int fallback) {
        if (hex == null || hex.isBlank()) {
            return fallback;
        }
        try {
            String s = hex.trim();
            if (s.startsWith("#")) {
                s = s.substring(1);
            }
            if (s.length() == 6) {
                return 0xFF000000 | Integer.parseInt(s, 16);
            }
            if (s.length() == 8) {
                return (int)Long.parseLong(s, 16);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return fallback;
    }
}
