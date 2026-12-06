package ro.solarstudios.flowcity.phone.apps;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;

/** Galeria: capturile de ecran din folderul screenshots (cele facute cu Camera sau cu F2), 6 pe pagina, cu vizualizare mare. */
final class GalleryScreen extends FlowScreen {
    private static final int PER = 6;
    private static final class Tex {
        ResourceLocation loc;
        int w;
        int h;
    }

    private final List<File> files = new ArrayList<>();
    private final Map<File, Tex> tex = new HashMap<>();
    private int page;
    private File open;
    private int seq;

    GalleryScreen() {
        super("Galerie", 470, 330);
        File dir = new File(Minecraft.getInstance().gameDirectory, "screenshots");
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        if (fs != null) {
            Arrays.sort(fs, Comparator.comparingLong(File::lastModified).reversed());
            files.addAll(Arrays.asList(fs));
        }
    }

    private Tex load(File f) {
        Tex t = tex.get(f);
        if (t != null) return t;
        t = new Tex();
        tex.put(f, t); // pune intrarea si la eroare, ca sa nu reincercam in fiecare cadru
        try (InputStream in = new FileInputStream(f)) {
            NativeImage img = NativeImage.read(in);
            t.w = img.getWidth();
            t.h = img.getHeight();
            t.loc = Minecraft.getInstance().getTextureManager().register("flowcity_gallery_" + (seq++), new DynamicTexture(img));
        } catch (Exception | LinkageError e) {
            t.loc = null;
        }
        return t;
    }

    @Override
    public void removed() {
        for (Tex t : tex.values()) if (t.loc != null) Minecraft.getInstance().getTextureManager().release(t.loc);
        tex.clear();
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "GALERIE", files.size() + " poze", mx, my);
        int x = px + 12;
        int y = py + HEAD + 10;
        if (open != null) {
            Tex t = load(open);
            int aw = pw - 24;
            int ah = ph - HEAD - 56;
            if (t.loc != null) {
                float s = Math.min((float) aw / t.w, (float) ah / t.h);
                int dw = (int) (t.w * s);
                int dh = (int) (t.h * s);
                ms.blit(t.loc, x + (aw - dw) / 2, y, dw, dh, 0, 0, t.w, t.h, t.w, t.h);
            } else {
                Ui.text(ms, "Imaginea nu poate fi citita.", x, y, Theme.BAD);
            }
            ghost(ms, "INAPOI", x, py + ph - 26, 70, 16, mx, my, () -> open = null);
            Ui.text(ms, Ui.clip(open.getName(), aw - 90), x + 80, py + ph - 22, Theme.FAINT);
            return;
        }
        if (files.isEmpty()) {
            Ui.text(ms, "Nicio poza. Fa una cu aplicatia Camera.", x, y, Theme.FAINT);
            return;
        }
        int pages = (files.size() + PER - 1) / PER;
        page = Math.max(0, Math.min(page, pages - 1));
        int cw = (pw - 24 - 16) / 3;
        int ch = cw * 9 / 16;
        for (int i = 0; i < PER; i++) {
            int idx = page * PER + i;
            if (idx >= files.size()) break;
            final File f = files.get(idx);
            int cx = x + (i % 3) * (cw + 8);
            int cy = y + (i / 3) * (ch + 22);
            Ui.round(ms, cx, cy, cw, ch, Theme.PANEL_2);
            Tex t = load(f);
            if (t.loc != null) ms.blit(t.loc, cx, cy, cw, ch, 0, 0, t.w, t.h, t.w, t.h);
            Ui.text(ms, Ui.clip(f.getName(), cw), cx, cy + ch + 4, Theme.FAINT);
            hit(cx, cy, cw, ch, () -> open = f);
        }
        int by = py + ph - 26;
        ghost(ms, "<", x, by, 30, 16, mx, my, () -> page = Math.max(0, page - 1));
        ghost(ms, ">", x + 34, by, 30, 16, mx, my, () -> page = Math.min(pages - 1, page + 1));
        Ui.text(ms, (page + 1) + " / " + pages, x + 72, by + 4, Theme.MUTED);
    }
}
