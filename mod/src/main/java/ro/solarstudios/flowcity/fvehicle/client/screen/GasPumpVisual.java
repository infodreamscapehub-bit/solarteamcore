package ro.solarstudios.flowcity.fvehicle.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
final class GasPumpVisual {
    private static final int SURFACE_SCALE = 2;
    private static final int MAX_TEXT_CACHE = 220;
    private static final Map<String, Surface> SURFACES = new HashMap<String, Surface>();
    private static final Map<String, SpriteAsset> SPRITES = new HashMap<String, SpriteAsset>();
    private static final LinkedHashMap<TextKey, TextSprite> TEXT_CACHE = new LinkedHashMap(128, 0.75f, true);
    private static final BufferedImage MEASURE_SURFACE = new BufferedImage(4, 4, 2);
    private static Font baseRegular;
    private static Font baseBold;
    private static float activePixelScale;
    private static int cachedScaleBucket;
    private static long nextSpriteSeq;

    private GasPumpVisual() {
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("fvehicle", "textures/gui/gaspump/" + name + ".png");
    }

    private static void addSurface(String name, int width, int height) {
        SURFACES.put(name, new Surface(GasPumpVisual.texture(name), width, height));
    }

    static void filtering() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getTextureManager() != null) {
            TextureManager textures = mc.getTextureManager();
            SURFACES.values().forEach(s -> textures.getTexture(s.texture).setFilter(true, false));
            SPRITES.values().forEach(i -> textures.getTexture(i.texture).setFilter(true, false));
            return;
        }
    }

    static void beginFrame(float virtualToScreenScale) {
        float computed;
        int bucket;
        double guiScale = 1.0;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getWindow() != null) {
            guiScale = Math.max(1.0, mc.getWindow().getGuiScale());
        }
        if ((bucket = Math.round((computed = Math.max(0.5f, (float)((double)virtualToScreenScale * guiScale))) * 100.0f)) != cachedScaleBucket) {
            GasPumpVisual.clearTextCache();
            cachedScaleBucket = bucket;
        }
        activePixelScale = computed;
    }

    static void clearTextCache() {
        if (TEXT_CACHE.isEmpty()) {
            return;
        }
        Iterator<TextSprite> iterator = TEXT_CACHE.values().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                TEXT_CACHE.clear();
                return;
            }
            TextSprite sprite = iterator.next();
            sprite.release();
        }
    }

    private static Font loadFont(String path, int fallbackStyle) {
        ResourceLocation loc = new ResourceLocation("weaponrack", "font/" + path);
        try {
            Optional res;
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getResourceManager() != null && (res = mc.getResourceManager().getResource(loc)).isPresent()) {
                try (InputStream in = ((Resource)res.get()).open();){
                    Font font = Font.createFont(0, in);
                    return font;
                }
            }
        }
        catch (Throwable mc) {
            // empty catch block
        }
        try (InputStream in = GasPumpVisual.class.getResourceAsStream("/assets/weaponrack/font/" + path);){
            if (in != null) {
                Font font = Font.createFont(0, in);
                return font;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return new Font("SansSerif", fallbackStyle, 16);
    }

    private static Font awtFont(int fontPx2x, boolean bold) {
        if (baseRegular == null) {
            baseRegular = GasPumpVisual.loadFont("segoeui.ttf", 0);
        }
        if (baseBold == null) {
            baseBold = GasPumpVisual.loadFont("segoeuib.ttf", 1);
        }
        return (bold ? baseBold : baseRegular).deriveFont(0, fontPx2x);
    }

    private static int computeFontPx2x(float virtualSize) {
        return Math.max(14, Math.round(virtualSize * activePixelScale * 1.34f * 2.0f));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static float textWidth(String value, float virtualSize, boolean bold) {
        if (value == null || value.isEmpty()) {
            return 0.0f;
        }
        int fontPx2x = GasPumpVisual.computeFontPx2x(virtualSize);
        Graphics2D g = MEASURE_SURFACE.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            Font f = GasPumpVisual.awtFont(fontPx2x, bold);
            FontMetrics fm = g.getFontMetrics(f);
            float extra2x = bold ? (virtualSize <= 11.0f ? 0.45f : 0.0f) : 0.75f;
            float width1x = ((float)fm.stringWidth(value) + extra2x) * 0.5f;
            float f2 = width1x / activePixelScale;
            return f2;
        }
        finally {
            g.dispose();
        }
    }

    private static String ellipsize(FontMetrics fm, String text, int maxWidth2x, float extra2x) {
        String candidate;
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (maxWidth2x <= 0 || (float)fm.stringWidth(text) + extra2x <= (float)maxWidth2x) {
            return text;
        }
        String dots = "...";
        if ((float)fm.stringWidth(dots) + extra2x > (float)maxWidth2x) {
            return "";
        }
        int end = text.length();
        do {
            if (end > 0) continue;
            return dots;
        } while (!((float)fm.stringWidth(candidate = text.substring(0, end = text.offsetByCodePoints(end, -1)).stripTrailing() + dots) + extra2x <= (float)maxWidth2x));
        return candidate;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static TextSprite sprite(String rawValue, float virtualSize, int color, boolean bold, float maxVirtualWidth) {
        Iterator<Map.Entry<TextKey, TextSprite>> it;
        TextSprite created;
        float capHeight2x;
        int descent2x;
        int ascent2x;
        int advance2x;
        String fitted;
        int maxPx1x;
        int fontPx2x;
        String value = rawValue == null ? "" : rawValue;
        TextKey key = new TextKey(value, fontPx2x = GasPumpVisual.computeFontPx2x(virtualSize), bold, color, maxPx1x = maxVirtualWidth > 0.0f ? Math.max(4, Math.round(maxVirtualWidth * activePixelScale)) : 0);
        TextSprite hit = TEXT_CACHE.get(key);
        if (hit != null) {
            return hit;
        }
        Font font = GasPumpVisual.awtFont(fontPx2x, bold);
        float extraStem2x = bold ? (virtualSize <= 11.0f ? 0.45f : 0.0f) : 0.75f;
        Graphics2D mg = MEASURE_SURFACE.createGraphics();
        try {
            mg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            mg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            FontMetrics fm = mg.getFontMetrics(font);
            fitted = maxPx1x > 0 ? GasPumpVisual.ellipsize(fm, value, maxPx1x * 2, extraStem2x) : value;
            advance2x = Math.max(1, (int)Math.ceil((float)fm.stringWidth(fitted) + extraStem2x));
            ascent2x = fm.getAscent();
            descent2x = fm.getDescent();
            FontRenderContext frc = mg.getFontRenderContext();
            Rectangle2D capBounds = font.createGlyphVector(frc, "H").getVisualBounds();
            capHeight2x = (float)Math.max((double)fontPx2x * 0.66, capBounds.getHeight());
        }
        finally {
            mg.dispose();
        }
        int padL2x = 4;
        int padR2x = 6;
        int padT2x = 4;
        int padB2x = 6;
        int w2 = Math.max(4, advance2x + padL2x + padR2x);
        int h2 = Math.max(4, ascent2x + descent2x + padT2x + padB2x);
        if ((w2 & 1) != 0) {
            ++w2;
        }
        if ((h2 & 1) != 0) {
            ++h2;
        }
        int outW = w2 / 2;
        int outH = h2 / 2;
        BufferedImage hi = new BufferedImage(w2, h2, 3);
        Graphics2D g2 = hi.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setFont(font);
            int a = color >>> 24 & 0xFF;
            if (a == 0) {
                a = 255;
            }
            int r = color >>> 16 & 0xFF;
            int gr = color >>> 8 & 0xFF;
            int b = color & 0xFF;
            float baseX = padL2x;
            float baseY = padT2x + ascent2x;
            if (!fitted.isEmpty()) {
                Color shadow = new Color(6, 10, 16, Math.round(150.0f * ((float)a / 255.0f)));
                g2.setColor(shadow);
                g2.drawString(fitted, baseX + 1.2f, baseY + 1.8f);
                if (extraStem2x > 0.0f) {
                    g2.drawString(fitted, baseX + extraStem2x + 1.2f, baseY + 1.8f);
                }
                g2.setComposite(AlphaComposite.SrcOver);
                g2.setColor(new Color(r, gr, b, a));
                g2.drawString(fitted, baseX, baseY);
                if (extraStem2x > 0.0f) {
                    g2.drawString(fitted, baseX + extraStem2x, baseY);
                }
            }
        }
        finally {
            g2.dispose();
        }
        BufferedImage pre1x = new BufferedImage(outW, outH, 3);
        Graphics2D gd = pre1x.createGraphics();
        try {
            gd.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gd.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            gd.drawImage(hi, 0, 0, outW, outH, null);
        }
        finally {
            gd.dispose();
        }
        BufferedImage argb1x = new BufferedImage(outW, outH, 2);
        Graphics2D ga = argb1x.createGraphics();
        try {
            ga.drawImage((Image)pre1x, 0, 0, null);
        }
        finally {
            ga.dispose();
        }
        int fallbackR = color >>> 16 & 0xFF;
        int fallbackG = color >>> 8 & 0xFF;
        int fallbackB = color & 0xFF;
        int[] pixels = argb1x.getRGB(0, 0, outW, outH, null, 0, outW);
        NativeImage nativeImg = new NativeImage(outW, outH, false);
        int y = 0;
        while (true) {
            int rowOff;
            if (y < outH) {
                rowOff = y * outW;
            } else {
                DynamicTexture dyn = new DynamicTexture(nativeImg);
                dyn.setFilter(false, false);
                dyn.upload();
                ResourceLocation id = new ResourceLocation("fvehicle", "gaspump_txt_" + nextSpriteSeq++);
                Minecraft.getInstance().getTextureManager().register(id, (AbstractTexture)dyn);
                float capCenter2x = (float)(padT2x + ascent2x) - capHeight2x * 0.5f;
                created = new TextSprite(id, dyn, outW, outH, (float)advance2x * 0.5f, (float)padL2x * 0.5f, capCenter2x * 0.5f);
                break;
            }
            for (int x = 0; x < outW; ++x) {
                int p = pixels[rowOff + x];
                int pa = p >>> 24 & 0xFF;
                int pr = pa == 0 ? fallbackR : p >>> 16 & 0xFF;
                int pg = pa == 0 ? fallbackG : p >>> 8 & 0xFF;
                int pb = pa == 0 ? fallbackB : p & 0xFF;
                nativeImg.setPixelRGBA(x, y, pa << 24 | pb << 16 | pg << 8 | pr);
            }
            ++y;
        }
        while (TEXT_CACHE.size() >= 220 && (it = TEXT_CACHE.entrySet().iterator()).hasNext()) {
            Map.Entry<TextKey, TextSprite> eldest = it.next();
            it.remove();
            eldest.getValue().release();
        }
        TEXT_CACHE.put(key, created);
        return created;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void blitTextAtCenterY(GuiGraphics g, TextSprite s, float virtualLeftX, float virtualCenterY) {
        int pxLeft = Math.round(virtualLeftX * activePixelScale - s.padLeftPx);
        int pxTop = Math.round(virtualCenterY * activePixelScale - s.capCenterOffsetPx);
        float vx = (float)pxLeft / activePixelScale;
        float vy = (float)pxTop / activePixelScale;
        float vw = (float)s.pxWidth / activePixelScale;
        float vh = (float)s.pxHeight / activePixelScale;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.pose().pushPose();
        try {
            g.pose().translate(vx, vy, 0.0f);
            g.pose().scale(vw / (float)s.pxWidth, vh / (float)s.pxHeight, 1.0f);
            g.blit(s.id, 0, 0, 0.0f, 0.0f, s.pxWidth, s.pxHeight, s.pxWidth, s.pxHeight);
        }
        finally {
            g.pose().popPose();
            RenderSystem.disableBlend();
        }
    }

    static void labelMidY(GuiGraphics g, String value, float x, float centerY, float size, int color, boolean bold) {
        if (value != null && !value.isEmpty()) {
            TextSprite s = GasPumpVisual.sprite(value, size, color, bold, 0.0f);
            GasPumpVisual.blitTextAtCenterY(g, s, x, centerY);
            return;
        }
    }

    static void fittedMidY(GuiGraphics g, String value, float x, float centerY, float maxWidth, float size, int color, boolean bold) {
        if (value != null && !value.isEmpty() && !(maxWidth <= 0.0f)) {
            TextSprite s = GasPumpVisual.sprite(value, size, color, bold, maxWidth);
            GasPumpVisual.blitTextAtCenterY(g, s, x, centerY);
            return;
        }
    }

    static void boxCentered(GuiGraphics g, String value, float boxX, float boxY, float boxW, float boxH, float size, int color, boolean bold) {
        if (value != null && !value.isEmpty()) {
            TextSprite s = GasPumpVisual.sprite(value, size, color, bold, Math.max(8.0f, boxW - 6.0f));
            float w = s.advancePx / activePixelScale;
            GasPumpVisual.blitTextAtCenterY(g, s, boxX + (boxW - w) * 0.5f, boxY + boxH * 0.5f);
            return;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void frame(GuiGraphics g, String name, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Surface s = SURFACES.get(name);
        if (s == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            if (width == s.width && height == s.height) {
                g.blit(s.texture, x - 6, y - 6, width + 12, height + 12, 0.0f, 0.0f, (s.width + 12) * 2, (s.height + 12) * 2, (s.width + 12) * 2, (s.height + 12) * 2);
            } else {
                int sw = s.width + 12;
                int sh = s.height + 12;
                int dw = width + 12;
                int dh = height + 12;
                int capX = Math.min(14, Math.max(1, (sw - 4) / 2));
                int capY = Math.min(14, Math.max(1, (sh - 4) / 2));
                int cx = Math.min(capX, dw / 2);
                int cy = Math.min(capY, dh / 2);
                for (int row = 0; row < 3; ++row) {
                    for (int col = 0; col < 3; ++col) {
                        int dstH;
                        int dx;
                        int sy;
                        int sx;
                        int n = col == 0 ? 0 : (sx = col == 1 ? capX : sw - capX);
                        int n2 = row == 0 ? 0 : (sy = row == 1 ? capY : sh - capY);
                        int n3 = col == 0 ? 0 : (dx = col == 1 ? cx : dw - cx);
                        int dy = row == 0 ? 0 : (row == 1 ? cy : dh - cy);
                        int srcW = col == 1 ? sw - 2 * capX : capX;
                        int srcH = row == 1 ? sh - 2 * capY : capY;
                        int dstW = col == 1 ? dw - 2 * cx : cx;
                        int n4 = dstH = row == 1 ? dh - 2 * cy : cy;
                        if (dstW <= 0 || dstH <= 0 || srcW <= 0 || srcH <= 0) continue;
                        g.blit(s.texture, x - 6 + dx, y - 6 + dy, dstW, dstH, (float)(sx * 2), (float)(sy * 2), srcW * 2, srcH * 2, sw * 2, sh * 2);
                    }
                }
            }
        }
        finally {
            RenderSystem.disableBlend();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void spriteRect(GuiGraphics g, String name, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        SpriteAsset asset = SPRITES.get(name);
        if (asset == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            g.blit(asset.texture, x, y, width, height, 0.0f, 0.0f, asset.texW, asset.texH, asset.texW, asset.texH);
        }
        finally {
            RenderSystem.disableBlend();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void progressBar(GuiGraphics g, float ox, float oy, float scale, int x, int y, int width, int height, float ratio) {
        float clamped;
        GasPumpVisual.frame(g, "progress_track", x, y, width, height);
        float f = clamped = Float.isNaN(ratio) ? 0.0f : Math.max(0.0f, Math.min(1.0f, ratio));
        if (clamped <= 0.001f) {
            return;
        }
        int fillW = Math.max(6, Math.round((float)width * clamped));
        int sx0 = (int)Math.floor(ox + (float)(x - 4) * scale);
        int sy0 = (int)Math.floor(oy + (float)(y - 4) * scale);
        int sx1 = (int)Math.ceil(ox + (float)(x + fillW + (clamped >= 0.995f ? 4 : 0)) * scale);
        int sy1 = (int)Math.ceil(oy + (float)(y + height + 4) * scale);
        if (sx1 > sx0 && sy1 > sy0) {
            g.enableScissor(sx0, sy0, sx1, sy1);
            try {
                GasPumpVisual.frame(g, "progress_fill", x, y, width, height);
            }
            finally {
                g.disableScissor();
            }
        }
    }

    static {
        activePixelScale = 2.0f;
        cachedScaleBucket = -1;
        nextSpriteSeq = 1L;
        GasPumpVisual.addSurface("outer", 712, 429);
        GasPumpVisual.addSurface("tab_active", 270, 34);
        GasPumpVisual.addSurface("tab_active_hover", 270, 34);
        GasPumpVisual.addSurface("tab_inactive", 270, 34);
        GasPumpVisual.addSurface("tab_inactive_hover", 270, 34);
        GasPumpVisual.addSurface("tab_disabled", 270, 34);
        GasPumpVisual.addSurface("left_card", 220, 310);
        GasPumpVisual.addSurface("stat_card", 225, 66);
        GasPumpVisual.addSurface("bill_card", 109, 51);
        GasPumpVisual.addSurface("bill_card_available", 109, 51);
        GasPumpVisual.addSurface("bill_card_hover", 109, 51);
        GasPumpVisual.addSurface("progress_track", 196, 11);
        GasPumpVisual.addSurface("progress_fill", 196, 11);
        GasPumpVisual.addSurface("amber_button", 246, 43);
        GasPumpVisual.addSurface("amber_button_hover", 246, 43);
        GasPumpVisual.addSurface("amber_button_disabled", 246, 43);
        GasPumpVisual.addSurface("primary_button", 246, 43);
        GasPumpVisual.addSurface("primary_button_hover", 246, 43);
        GasPumpVisual.addSurface("primary_button_disabled", 246, 43);
        GasPumpVisual.addSurface("slate_button", 202, 43);
        GasPumpVisual.addSurface("slate_button_hover", 202, 43);
        GasPumpVisual.addSurface("admin_profit_card", 462, 44);
        GasPumpVisual.addSurface("admin_section_card", 462, 128);
        GasPumpVisual.addSurface("admin_global_card", 462, 62);
        GasPumpVisual.addSurface("admin_withdraw_btn", 116, 30);
        GasPumpVisual.addSurface("admin_withdraw_btn_hover", 116, 30);
        GasPumpVisual.addSurface("admin_withdraw_btn_disabled", 116, 30);
        GasPumpVisual.addSurface("chip_btn", 38, 20);
        GasPumpVisual.addSurface("chip_btn_hover", 38, 20);
        GasPumpVisual.addSurface("toggle_on", 168, 20);
        GasPumpVisual.addSurface("toggle_off", 168, 20);
        for (String icon : new String[]{"pump_icon", "drum_icon", "coins_mint_icon", "coins_gold_icon", "cash_stack_icon", "jerrycan_icon", "close_icon", "check_icon"}) {
            SPRITES.put(icon, new SpriteAsset(GasPumpVisual.texture(icon), 128, 128));
        }
        int[] nArray = new int[]{500, 200, 100, 50, 20, 10, 5, 1};
        int n = nArray.length;
        int n2 = 0;
        while (true) {
            if (n2 >= n) {
                SPRITES.put("pump_hero", new SpriteAsset(GasPumpVisual.texture("pump_hero"), 424, 356));
                return;
            }
            int denom = nArray[n2];
            String key = "bill_" + denom;
            SPRITES.put(key, new SpriteAsset(GasPumpVisual.texture(key), 176, 144));
            ++n2;
        }
    }

    private record Surface(ResourceLocation texture, int width, int height) {
    }

    private static final class TextSprite {
        final ResourceLocation id;
        final DynamicTexture texture;
        final int pxWidth;
        final int pxHeight;
        final float advancePx;
        final float padLeftPx;
        final float capCenterOffsetPx;

        TextSprite(ResourceLocation id, DynamicTexture texture, int pxWidth, int pxHeight, float advancePx, float padLeftPx, float capCenterOffsetPx) {
            this.id = id;
            this.texture = texture;
            this.pxWidth = pxWidth;
            this.pxHeight = pxHeight;
            this.advancePx = advancePx;
            this.padLeftPx = padLeftPx;
            this.capCenterOffsetPx = capCenterOffsetPx;
        }

        void release() {
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.getTextureManager() != null) {
                    mc.getTextureManager().release(this.id);
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            try {
                this.texture.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    private record TextKey(String text, int fontPx2x, boolean bold, int argb, int maxPx) {
    }

    private record SpriteAsset(ResourceLocation texture, int texW, int texH) {
    }
}
