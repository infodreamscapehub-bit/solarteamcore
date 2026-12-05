package ro.solarstudios.flowcity.menu.content;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Imaginile optionale ale postarilor: descarcate in fundal (max 2 MB, redimensionate la 640 px), apoi urcate ca textura pe firul de randare. */
public final class ImageCache {
    private ImageCache() {}

    public static final class Img {
        public final ResourceLocation tex;
        public final int w;
        public final int h;

        Img(ResourceLocation tex, int w, int h) {
            this.tex = tex;
            this.w = w;
            this.h = h;
        }
    }

    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 640;
    private static final int MAX_IMAGES = 16;
    private static final Map<String, Img> READY = new HashMap<>();
    private static final Map<String, Boolean> PENDING = new HashMap<>();
    private static int counter;

    /** Imaginea daca e gata; altfel null si porneste descarcarea (o singura data pe adresa). Se apeleaza doar din firul de randare. */
    public static Img get(String url) {
        if (url == null || url.isEmpty() || !MenuContent.safeUrl(url)) return null;
        Img i = READY.get(url);
        if (i != null) return i;
        if (PENDING.containsKey(url) || PENDING.size() + READY.size() >= MAX_IMAGES) return null;
        PENDING.put(url, Boolean.TRUE);
        Thread t = new Thread(() -> load(url), "flowcity-menu-image");
        t.setDaemon(true);
        t.start();
        return null;
    }

    private static void load(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", "FlowCity-Menu");
            if (c.getResponseCode() != 200) return;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > MAX_BYTES) return;
                }
            }
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(bo.toByteArray()));
            if (src == null) return;
            int w = src.getWidth();
            int h = src.getHeight();
            if (w > MAX_SIDE || h > MAX_SIDE) {
                float k = MAX_SIDE / (float) Math.max(w, h);
                int nw = Math.max(1, Math.round(w * k));
                int nh = Math.max(1, Math.round(h * k));
                BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g2 = dst.createGraphics();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(src, 0, 0, nw, nh, null);
                g2.dispose();
                src = dst;
                w = nw;
                h = nh;
            }
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(src, "png", png);
            final NativeImage img = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
            final int fw = w;
            final int fh = h;
            Minecraft.getInstance().execute(() -> {
                ResourceLocation rl = Minecraft.getInstance().getTextureManager().register("flowcity_news_" + (counter++), new DynamicTexture(img));
                READY.put(url, new Img(rl, fw, fh));
                PENDING.remove(url);
            });
        } catch (IOException | RuntimeException ignored) {
            // imagine optionala: fara ea cardul foloseste fundalul de categorie
        }
    }
}
