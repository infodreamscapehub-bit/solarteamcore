package ro.solarstudios.flowcity.announce;

import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Imaginile anunturilor, primite de la server (nu descarcam nimic de pe internet pe client): thumbnail-ul transmisiunii active
 * (PNG redimensionat si verificat de server) si iconitele oficiale ale platformelor puse de owner. Texturile se creeaza pe thread-ul
 * randarii si se elibereaza la inlocuire / deconectare. Dimensiunile sunt limitate si aici (nu ne bazam doar pe server).
 */
final class AnnounceImages {
    private AnnounceImages() {}

    static final class Tex {
        final ResourceLocation rl;
        final int w;
        final int h;

        Tex(ResourceLocation rl, int w, int h) {
            this.rl = rl;
            this.w = w;
            this.h = h;
        }
    }

    private static Tex thumb;
    private static long thumbId = -1;
    private static final Map<String, Tex> ICONS = new HashMap<>();
    private static int seq;

    private static NativeImage decode(String b64, int maxBytes, int maxDim) {
        try {
            byte[] png = Base64.getDecoder().decode(b64.getBytes(StandardCharsets.US_ASCII));
            if (png.length > maxBytes) return null;
            NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
            if (img.getWidth() > maxDim || img.getHeight() > maxDim || img.getWidth() < 4 || img.getHeight() < 4) {
                img.close();
                return null;
            }
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private static Tex make(NativeImage img, String name) {
        DynamicTexture dt = new DynamicTexture(img);
        ResourceLocation rl = new ResourceLocation("flowcitycore", "dyn/" + name + (seq++));
        Minecraft.getInstance().getTextureManager().register(rl, dt);
        dt.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return new Tex(rl, img.getWidth(), img.getHeight());
    }

    /** Thumbnail-ul anuntului cu id-ul dat (sau null daca nu a sosit / e al altui anunt). */
    static synchronized Tex thumb(long id) {
        return thumb != null && thumbId == id ? thumb : null;
    }

    static void setThumb(long id, String b64) {
        final NativeImage img = decode(b64, 300_000, 640);
        if (img == null) return;
        final Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            synchronized (AnnounceImages.class) {
                if (thumb != null) mc.getTextureManager().release(thumb.rl);
                thumb = make(img, "ann_t");
                thumbId = id;
            }
        });
    }

    static void setIcons(JsonObject o) {
        final Minecraft mc = Minecraft.getInstance();
        final Map<String, NativeImage> in = new HashMap<>();
        for (Map.Entry<String, com.google.gson.JsonElement> e : o.entrySet()) {
            if (!e.getValue().isJsonPrimitive()) continue;
            NativeImage img = decode(e.getValue().getAsString(), 90_000, 128);
            if (img != null) in.put(e.getKey(), img);
        }
        mc.execute(() -> {
            synchronized (AnnounceImages.class) {
                for (Tex t : ICONS.values()) mc.getTextureManager().release(t.rl);
                ICONS.clear();
                for (Map.Entry<String, NativeImage> e : in.entrySet()) ICONS.put(e.getKey(), make(e.getValue(), "ann_i"));
            }
        });
    }

    /** Iconita oficiala a platformei (daca ownerul a pus-o), altfel null: se foloseste pictograma proprie. */
    static synchronized Tex icon(String platform) {
        return platform == null ? null : ICONS.get(platform);
    }

    static void releaseThumb() {
        final Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            synchronized (AnnounceImages.class) {
                if (thumb != null) mc.getTextureManager().release(thumb.rl);
                thumb = null;
                thumbId = -1;
            }
        });
    }

    static void clear() {
        releaseThumb();
        final Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            synchronized (AnnounceImages.class) {
                for (Tex t : ICONS.values()) mc.getTextureManager().release(t.rl);
                ICONS.clear();
            }
        });
    }
}
