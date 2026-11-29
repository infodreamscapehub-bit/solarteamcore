package ro.solarstudios.flowcity.announce;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.HudLayout;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Banda LIVE de sus: un singur anunt activ (serverul decide ordinea si coada), orizontala, cu indicator LIVE animat, pictograma si
 * culoarea categoriei, titlu + mesaj, expeditor si bara de timp. Intra si iese lin; pozitia se poate muta din editorul de HUD (id "announce").
 */
public final class AnnounceHud {
    private AnnounceHud() {}

    static final int ORANGE = 0xFFFF8A1F;
    static final int RED = 0xFFEF4444;
    public static final float H = 46f;
    private static final long IN_MS = 420;
    private static final long OUT_MS = 340;

    /** Cat spatiu (de sus) ocupa banda acum; alte elemente de sus (stirile CNN) se coboara cu atata. */
    public static float bandBottom;

    static final class Banner {
        String title = "";
        String text = "";
        String from = "";
        String cat = "GENERAL";
        String prio = "INFO";
        boolean closable = true;
        int secs = 8;
        long born;
        long outAt;
        // tipuri (kind goala = anunt clasic cu categorie)
        String kind = "";
        String creator = "";
        String game = "";
        String url = "";
        String platform = "";
        String timeStr = "";
        boolean live;
        boolean hasThumb;
        boolean anim = true;
        long id = -1;

        float height() {
            return kind.isEmpty() ? H : AnnounceStyle.height(this);
        }
    }

    /** Anuntul afisat acum (sau null), pentru tasta de deschidere a linkului. */
    static synchronized Banner current() {
        return cur != null && cur.outAt == 0 ? cur : null;
    }

    private static Banner cur;

    static synchronized void show(Banner b) {
        b.born = System.currentTimeMillis();
        cur = b;
    }

    /** Porneste animatia de iesire (stop de la server sau inchidere). */
    static synchronized void stop() {
        if (cur != null && cur.outAt == 0) cur.outAt = System.currentTimeMillis();
    }

    static synchronized void clear() {
        cur = null;
        bandBottom = 0f;
    }

    static int catColor(String cat) {
        switch (cat) {
            case "POLICE":
                return 0xFF3B82F6;
            case "EMS":
                return 0xFF22C55E;
            case "FIRE":
                return 0xFFF97316;
            case "CITY":
                return 0xFFA78BFA;
            case "EVENT":
                return 0xFFEC4899;
            case "EMERGENCY":
                return RED;
            case "STAFF":
                return 0xFF94A3B8;
            default:
                return ORANGE;
        }
    }

    static String catLabel(String cat) {
        switch (cat) {
            case "POLICE":
                return "POLIȚIE";
            case "EMS":
                return "EMS";
            case "FIRE":
                return "POMPIERI";
            case "CITY":
                return "PRIMĂRIE";
            case "EVENT":
                return "EVENIMENT";
            case "EMERGENCY":
                return "ALERTĂ";
            case "STAFF":
                return "STAFF";
            default:
                return "GENERAL";
        }
    }

    /** Pictograma categoriei, desenata din forme (fara imagini), centrata in (cx, cy). */
    static void glyph(GuiGraphics g, String cat, float cx, float cy, int col) {
        float s = 8f;
        switch (cat) {
            case "POLICE":
                Gfx.poly(g, new float[] {cx - s * .8f, cy - s, cx + s * .8f, cy - s, cx + s * .8f, cy, cx, cy + s, cx - s * .8f, cy}, col);
                break;
            case "EMS":
                Gfx.rrect(g, cx - s * .3f, cy - s, s * .6f, s * 2f, 1f, col);
                Gfx.rrect(g, cx - s, cy - s * .3f, s * 2f, s * .6f, 1f, col);
                break;
            case "FIRE":
                Gfx.poly(g, new float[] {cx, cy - s, cx + s * .75f, cy + s * .3f, cx, cy + s, cx - s * .75f, cy + s * .3f}, col);
                break;
            case "CITY":
                Gfx.rrect(g, cx - s, cy - s * .1f, s * .6f, s * 1.1f, 0.5f, col);
                Gfx.rrect(g, cx - s * .3f, cy - s, s * .7f, s * 2f, 0.5f, col);
                Gfx.rrect(g, cx + s * .5f, cy + s * .2f, s * .55f, s * .8f, 0.5f, col);
                break;
            case "EVENT":
                Gfx.poly(g, new float[] {cx, cy - s, cx + s * .3f, cy - s * .3f, cx + s, cy, cx + s * .3f, cy + s * .3f, cx, cy + s, cx - s * .3f, cy + s * .3f, cx - s, cy, cx - s * .3f, cy - s * .3f}, col);
                break;
            case "EMERGENCY":
                Gfx.poly(g, new float[] {cx, cy - s, cx + s, cy + s * .8f, cx - s, cy + s * .8f}, col);
                Gfx.text(g, "!", cx, cy - 3.2f, 9f, 0xFF14161B, 1, true, 0f);
                break;
            case "STAFF":
                Gfx.ring(g, cx, cy, s * .55f, s, col, col);
                Gfx.disc(g, cx, cy, s * .25f, col);
                break;
            default:
                Gfx.rrect(g, cx - s, cy - s * .8f, s * 2f, s * 1.3f, 2.5f, col);
                Gfx.poly(g, new float[] {cx - s * .5f, cy + s * .4f, cx - s * .1f, cy + s * .4f, cx - s * .6f, cy + s}, col);
                break;
        }
    }

    /** Rupe textul pe cuvinte, maxim {@code maxLines} randuri. */
    static List<String> wrap(String s, float size, float maxW, int maxLines) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n")) {
            StringBuilder cur = new StringBuilder();
            for (String w : para.split(" ")) {
                String next = cur.length() == 0 ? w : cur + " " + w;
                if (Gfx.width(next, size, false) > maxW && cur.length() > 0) {
                    out.add(cur.toString());
                    cur = new StringBuilder(w);
                } else {
                    cur = new StringBuilder(next);
                }
            }
            out.add(cur.toString());
        }
        if (out.size() > maxLines) {
            List<String> cut = new ArrayList<>(out.subList(0, maxLines));
            cut.set(maxLines - 1, cut.get(maxLines - 1) + "...");
            return cut;
        }
        return out;
    }

    public static float widthFor(int sw) {
        return Math.min(540f, sw - 24f);
    }

    /** Deseneaza banda la (x, y); alpha 0..1, progress 0..1 (cat din timp a trecut), t = secunde pentru animatii. */
    static void draw(GuiGraphics g, Banner b, float x, float y, float w, float alpha, float progress, double t) {
        if (!b.kind.isEmpty()) {
            AnnounceStyle.draw(g, b, x, y, w, alpha, progress, t);
            return;
        }
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        int cc = catColor(b.cat);
        boolean urgent = "URGENT".equals(b.prio);
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * (urgent ? 7.0 : 3.2));
        // umbra + corp
        Gfx.rrect(g, x - 1, y + 2, w + 2, H + 2, 9, (a * 80 / 255) << 24);
        Gfx.rrect(g, x, y, w, H, 8, ((a * 0xEE / 255) << 24) | 0x16181D, ((a * 0xF2 / 255) << 24) | 0x0A0B0E);
        if (urgent) Gfx.rrect(g, x, y, w, 1.5f, 0, ((int) (a * (0.5f + 0.5f * pulse)) << 24) | 0xEF4444);
        // blocul pictogramei
        Gfx.rrect(g, x + 4, y + 4, 38, H - 8, 6, ((a * 0x38 / 255) << 24) | (cc & 0xFFFFFF));
        glyph(g, b.cat, x + 23, y + H / 2f, (a << 24) | (cc & 0xFFFFFF));
        // LIVE
        float lx = x + 52;
        float dotR = 2.4f + pulse * 0.9f;
        Gfx.disc(g, lx + 3, y + 13, dotR + 2.2f, ((int) (a * 0.25f * pulse) << 24) | 0xEF4444);
        Gfx.disc(g, lx + 3, y + 13, 2.6f, (a << 24) | 0xEF4444);
        Gfx.text(g, "LIVE", lx + 10, y + 10, 6.4f, (a << 24) | 0xFFFFFF, 0, true, 1.4f);
        float lw = Gfx.width("LIVE", 6.4f, true) + 18;
        Gfx.text(g, catLabel(b.cat), lx + lw + 4, y + 10, 6.4f, (a << 24) | (cc & 0xFFFFFF), 0, true, 1.2f);
        // expeditor (dreapta sus)
        String from = b.from.isEmpty() ? "ANUNȚ OFICIAL" : b.from;
        Gfx.text(g, from, x + w - 10, y + 10, 6.2f, (a << 24) | 0x9AA3B2, 2, false, 0f);
        // titlu + mesaj
        float tw = w - 62f - 12f;
        Gfx.text(g, b.title, lx, y + 21, 9f, (a << 24) | 0xFFFFFF, 0, true, 0f);
        List<String> lines = wrap(b.text, 7f, tw, 1);
        if (!lines.isEmpty()) Gfx.text(g, lines.get(0), lx, y + 33, 7f, (a << 24) | 0xD7DBE3, 0);
        if (b.closable) Gfx.text(g, "/anunt inchide", x + w - 10, y + H - 12, 5.4f, (a * 110 / 255 << 24) | 0x9AA3B2, 2, false, 0f);
        // bara de timp
        float bw = (w - 16f) * Math.max(0f, Math.min(1f, 1f - progress));
        Gfx.rrect(g, x + 8, y + H - 4, w - 16f, 1.6f, 0.8f, ((a * 40 / 255) << 24) | 0xFFFFFF);
        Gfx.rrect(g, x + 8, y + H - 4, bw, 1.6f, 0.8f, (a << 24) | (cc & 0xFFFFFF));
    }

    public static final class Events {
        @SubscribeEvent
        public void onHud(RenderGameOverlayEvent.Post e) {
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
            Minecraft mc = Minecraft.getInstance();
            Banner b;
            synchronized (AnnounceHud.class) {
                b = cur;
            }
            if (b == null || mc.player == null || mc.options.hideGui) {
                bandBottom = 0f;
                return;
            }
            long now = System.currentTimeMillis();
            long age = now - b.born;
            long life = b.secs * 1000L;
            long outStart = b.outAt != 0 ? Math.min(b.outAt, b.born + life) : b.born + life;
            if (now - outStart > OUT_MS) {
                clear();
                return;
            }
            float in = Math.min(1f, age / (float) IN_MS);
            float easeIn = 1f - (1f - in) * (1f - in) * (1f - in);
            float out = now > outStart ? Math.min(1f, (now - outStart) / (float) OUT_MS) : 0f;
            float alpha = easeIn * (1f - out);
            float slide = easeIn * (1f - out * out);
            int sw = mc.getWindow().getGuiScaledWidth();
            float w = widthFor(sw);
            float x = (sw - w) / 2f;
            float baseY = 6f;
            float bh = b.height();
            float y = baseY - (1f - slide) * (bh + 12f);
            bandBottom = Math.max(0f, slide) * (bh + 4f);
            GuiGraphics g = new GuiGraphics(e.getMatrixStack());
            if (!HudLayout.begin(g, "announce", x, baseY, w, bh)) return;
            draw(g, b, x, y, w, alpha, Math.min(1f, age / (float) life), now / 1000.0);
            HudLayout.end(g);
        }
    }
}
