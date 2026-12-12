package ro.solarstudios.flowcity.egk.jobs.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class NotificationManager {
    private static final int MAX_LINE_WIDTH_PX = 300;
    private static final int BASE_TICKS = 60;
    private static final float TICKS_PER_CHAR = 0.3f;
    private static final int FADE_IN_TICKS = 8;
    private static final int FADE_OUT_TICKS = 12;
    private static final int LINE_HEIGHT = 12;
    private static final int PADDING = 10;
    private static final Queue<Notification> queue = new LinkedList<Notification>();
    private static Notification current = null;
    private static int ticksShown = 0;
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, screenW, screenH) -> {
        int bgB;
        int bgG;
        int bgR;
        int accentB;
        int accentG;
        int accentR;
        if (current == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.font == null) {
            return;
        }
        double currentScale = mc.getWindow().getGuiScale();
        if (currentScale <= 0.0) {
            currentScale = 1.0;
        }
        double targetScale = Math.max(1.0, (double)mc.getWindow().getHeight() / 480.0);
        float scaleFactor = (float)(targetScale / currentScale);
        float virtualWidth = (float)((double)mc.getWindow().getWidth() / targetScale);
        float virtualHeight = (float)((double)mc.getWindow().getHeight() / targetScale);
        Font font = mc.font;
        List<String> lines = NotificationManager.current.lines;
        int lineCount = lines.size();
        int iconSize = 20;
        int iconSpacing = 8;
        int iconOffset = NotificationManager.current.iconLoc != null ? iconSize + iconSpacing : 0;
        int popupW = 326 + iconOffset;
        int popupH = Math.max(lineCount * 12, iconSize) + 20;
        int px = (int)((virtualWidth - (float)popupW) / 2.0f);
        int py = Math.max(8, (int)(virtualHeight * 0.04f));
        float alpha = ticksShown < 8 ? (float)ticksShown / 8.0f : (ticksShown > NotificationManager.current.totalTicks - 12 ? (float)(NotificationManager.current.totalTicks - ticksShown) / 12.0f : 1.0f);
        alpha = Math.max(0.0f, Math.min(1.0f, alpha));
        if (NotificationManager.current.isWarning) {
            accentR = 239;
            accentG = 68;
            accentB = 68;
            bgR = 26;
            bgG = 0;
            bgB = 0;
        } else {
            accentR = 16;
            accentG = 185;
            accentB = 129;
            bgR = 0;
            bgG = 26;
            bgB = 13;
        }
        int aBg = (int)(alpha * 210.0f);
        int aAccent = (int)(alpha * 220.0f);
        int aShadow = (int)(alpha * 60.0f);
        int aText = (int)(alpha * 255.0f);
        int bgColor = aBg << 24 | bgR << 16 | bgG << 8 | bgB;
        int accentColor = aAccent << 24 | accentR << 16 | accentG << 8 | accentB;
        int shadowColor = aShadow << 24;
        int textColor = aText << 24 | (NotificationManager.current.isWarning ? 16557477 : 13761253);
        int textShadow = aShadow << 24 | 0;
        graphics.pose().pushPose();
        graphics.pose().scale(scaleFactor, scaleFactor, 1.0f);
        graphics.fill(px + 3, py + 3, px + popupW + 3, py + popupH + 3, shadowColor);
        graphics.fill(px, py, px + popupW, py + popupH, bgColor);
        int borderColor = (int)(alpha * 80.0f) << 24 | accentR << 16 | accentG << 8 | accentB;
        graphics.fill(px, py, px + popupW, py + 1, borderColor);
        graphics.fill(px, py + popupH - 1, px + popupW, py + popupH, borderColor);
        graphics.fill(px, py + 1, px + 1, py + popupH - 1, borderColor);
        graphics.fill(px + popupW - 1, py + 1, px + popupW, py + popupH - 1, borderColor);
        graphics.fill(px, py, px + 4, py + popupH, accentColor);
        if (NotificationManager.current.iconLoc != null) {
            int iconX = px + 10 + 4;
            int iconY = py + (popupH - iconSize) / 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)alpha);
            graphics.blit(NotificationManager.current.iconLoc, iconX, iconY, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            RenderSystem.disableBlend();
        }
        int textStartX = px + 10 + 4 + iconOffset;
        int textBlockHeight = lineCount * 12;
        int textStartY = py + (popupH - textBlockHeight) / 2;
        for (int i = 0; i < lineCount; ++i) {
            int textX = textStartX;
            int textY = textStartY + i * 12;
            graphics.drawString(font, lines.get(i), textX + 1, textY + 1, textShadow, false);
            graphics.drawString(font, lines.get(i), textX, textY, textColor, false);
        }
        graphics.pose().popPose();
    };

    public static void showNotification(String message, boolean warning) {
        String currentText;
        if (message == null) {
            return;
        }
        if (message.contains("Mentenanta in curs")) {
            String txt;
            queue.removeIf(n -> {
                String txt = String.join((CharSequence)" ", n.lines);
                return txt.contains("Mentenanta in curs");
            });
            if (current != null && (txt = String.join((CharSequence)" ", NotificationManager.current.lines)).contains("Mentenanta in curs")) {
                current = null;
            }
        }
        if (current != null && message.equals(currentText = String.join((CharSequence)" ", NotificationManager.current.lines))) {
            return;
        }
        for (Notification n2 : queue) {
            String queueText = String.join((CharSequence)" ", n2.lines);
            if (!message.equals(queueText)) continue;
            return;
        }
        queue.add(new Notification(message, warning));
    }

    public static void tick() {
        if (current == null && !queue.isEmpty()) {
            current = queue.poll();
            ticksShown = 0;
        }
        if (current != null && ++ticksShown >= NotificationManager.current.totalTicks) {
            current = null;
        }
    }

    private static class Notification {
        final List<String> lines;
        final boolean isWarning;
        final int totalTicks;
        final ResourceLocation iconLoc;

        Notification(String rawText, boolean isWarning) {
            String lastWord;
            this.isWarning = isWarning;
            String iconPath = null;
            String processedText = rawText;
            int lastSpaceIdx = rawText.lastIndexOf(32);
            if (lastSpaceIdx != -1 && (lastWord = rawText.substring(lastSpaceIdx + 1)).contains(":") && lastWord.endsWith(".png")) {
                iconPath = lastWord;
                processedText = rawText.substring(0, lastSpaceIdx).trim();
            }
            if (processedText.contains("item.") || processedText.contains("block.")) {
                CharSequence[] tokens = processedText.split(" ");
                for (int i = 0; i < tokens.length; ++i) {
                    String token;
                    String cleanToken = token = tokens[i];
                    String suffix = "";
                    if (token.endsWith("!") || token.endsWith(".") || token.endsWith(",")) {
                        cleanToken = token.substring(0, token.length() - 1);
                        suffix = token.substring(token.length() - 1);
                    }
                    if (!cleanToken.startsWith("item.") && !cleanToken.startsWith("block.") || !I18n.exists((String)cleanToken)) continue;
                    tokens[i] = I18n.get((String)cleanToken, (Object[])new Object[0]) + suffix;
                }
                processedText = String.join((CharSequence)" ", tokens);
            }
            this.iconLoc = iconPath != null ? new ResourceLocation(iconPath) : null;
            this.lines = Notification.buildLines(processedText);
            int charCount = processedText.length();
            this.totalTicks = 60 + (int)((float)charCount * 0.3f);
        }

        private static List<String> buildLines(String text) {
            ArrayList<String> result = new ArrayList<String>();
            Font font = Minecraft.getInstance().font;
            if (font == null) {
                result.add(text);
                return result;
            }
            String[] words = text.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String candidate;
                String string = candidate = line.length() == 0 ? word : String.valueOf(line) + " " + word;
                if (font.width(candidate) <= 300) {
                    line = new StringBuilder(candidate);
                    continue;
                }
                if (line.length() > 0) {
                    result.add(line.toString());
                }
                line = new StringBuilder(word);
            }
            if (line.length() > 0) {
                result.add(line.toString());
            }
            return result;
        }
    }
}
