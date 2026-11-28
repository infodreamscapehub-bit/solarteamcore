package ro.solarstudios.flowcity.gps;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Bara laterala din stanga a GPS-ului: logo FlowCity, zona curenta, sectiunea SERVER (locatiile serverului pe grupuri) si
 * sectiunea PERSONAL (markere personale, favorite, recente, salvate). Se restrange la o coloana de iconite.
 * Desenul e original; doar logo-ul e o textura PNG.
 */
final class GpsSidebar {
    /** O intrare din bara: locatie de server, waypoint sau destinatie recenta. */
    static final class Entry {
        String key = "";
        String name = "";
        String sub = "";
        String icon = "pin";
        int color = 0xFFFF7A1A;
        double x;
        double z;
        String dim = "minecraft:overworld";
        /** Locatia de server (sau punctul ales pe harta); null pentru waypoint-uri si recente. */
        GpsData.Loc loc;
        GpsWps.Wp wp;
        GpsPrefs.Hist hist;
    }

    private static final ResourceLocation LOGO = new ResourceLocation("flowcitycore", "textures/gui/logo.png");

    private final GpsScreen host;
    boolean open = true;
    private float anim = 1f;
    private String expanded = "";
    private float scroll;
    private float contentH;
    private float viewH;
    private final List<float[]> rects = new ArrayList<>();
    private final List<Entry> rectEntries = new ArrayList<>();

    GpsSidebar(GpsScreen host) {
        this.host = host;
    }

    /** Latimea curenta (animata) a barii: ingusta si densa cand e deschisa, o banda subtire cand e restransa. */
    float width(float s, int screenW) {
        float full = Math.max(92f, Math.min(112f, screenW * 0.11f)) * s;
        float slim = 12f * s;
        return slim + (full - slim) * anim;
    }

    void scrollBy(double delta, float s) {
        scroll = Math.max(0f, Math.min(Math.max(0f, contentH - viewH), scroll - (float) delta * 30f * s));
    }

    /** Click dreapta pe un rand din bara: intoarce intrarea (null daca nu e niciuna). */
    Entry entryAt(double mx, double my) {
        for (int i = 0; i < rects.size(); i++) {
            float[] r = rects.get(i);
            if (GpsUi.in(mx, my, r[0], r[1], r[2], r[3])) return rectEntries.get(i);
        }
        return null;
    }

    // ------------------------------------------------------------------ date

    private List<String> groupNames(Map<String, List<GpsData.Loc>> by) {
        List<String> out = new ArrayList<>();
        for (String g : GpsData.groups) if (by.containsKey(g)) out.add(g);
        for (String g : by.keySet()) if (!out.contains(g)) out.add(g);
        return out;
    }

    private Map<String, List<GpsData.Loc>> byGroup() {
        Map<String, List<GpsData.Loc>> by = new LinkedHashMap<>();
        for (GpsData.Loc l : host.nearby()) {
            String g = l.group == null || l.group.isEmpty() ? "ALTELE" : l.group;
            by.computeIfAbsent(g, k -> new ArrayList<>()).add(l);
        }
        return by;
    }

    Entry of(GpsData.Loc l) {
        Entry e = new Entry();
        e.key = "l" + l.id;
        e.name = l.name;
        e.sub = host.distText(l.x, l.z);
        e.icon = l.icon;
        e.color = l.color;
        e.x = l.x;
        e.z = l.z;
        e.dim = l.dim;
        e.loc = l;
        return e;
    }

    Entry of(GpsWps.Wp w) {
        Entry e = new Entry();
        e.key = "w" + w.id;
        e.name = w.name;
        e.sub = host.distText(w.x, w.z);
        e.icon = w.icon;
        e.color = w.color;
        e.x = w.x;
        e.z = w.z;
        e.dim = w.dim;
        e.wp = w;
        return e;
    }

    Entry of(GpsPrefs.Hist h) {
        Entry e = new Entry();
        e.key = "h" + h.id + h.name;
        e.name = h.name;
        e.sub = host.distText(h.x, h.z);
        e.icon = "route";
        e.color = h.color;
        e.x = h.x;
        e.z = h.z;
        e.dim = h.dim;
        e.hist = h;
        return e;
    }

    private List<Entry> personal(String kind) {
        List<Entry> out = new ArrayList<>();
        String dim = GpsData.dimOf(Minecraft.getInstance());
        switch (kind) {
            case "mine":
                for (GpsWps.Wp w : GpsWps.mine) out.add(of(w));
                break;
            case "fav":
                for (GpsData.Loc l : host.favoriteLocs()) out.add(of(l));
                break;
            case "recent":
                for (GpsPrefs.Hist h : GpsPrefs.history) if (h.dim.equals(dim)) out.add(of(h));
                break;
            default:
                for (GpsWps.Wp w : GpsWps.shared) out.add(of(w));
                break;
        }
        return out;
    }

    private static String zoneName(Minecraft mc) {
        if (mc.player == null) return "";
        String dim = GpsData.dimOf(mc);
        float px = (float) mc.player.getX();
        float pz = (float) mc.player.getZ();
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.enabled || !z.dim.equals(dim) || z.px.length < 3) continue;
            if (px < z.minX || px > z.maxX || pz < z.minZ || pz > z.maxZ) continue;
            if (GpsData.inside(z.px, z.pz, px, pz)) return z.name;
        }
        return "";
    }

    // ------------------------------------------------------------------ desen (stil plat, dens: lista de randuri mici, fara carduri)

    /** Culori plate ale barii. */
    private static final int SB_BG = 0xF4050608;
    private static final int SB_EDGE = 0xFF1C2028;
    private static final int ROW = 0xFF0F1216;
    private static final int ROW_HI = 0xFF181C22;
    private static final int BOX = 0xFF0B0D10;
    private static final int BOX_EDGE = 0xFF2A2F38;
    private static final int ROW_TXT = 0xFFDCE1E8;

    private boolean serverOpen = true;
    private boolean personalOpen = true;
    private boolean favOpen;
    private boolean recentOpen;
    /** Glisorul de zoom: {x, y, w, h} (ultimul cadru) si daca e tras cu mouse-ul. */
    private final float[] slider = new float[4];
    boolean sliderDrag;

    /** Seteaza zoom-ul dupa pozitia mouse-ului pe glisor (scala logaritmica intre zoom-ul minim si maxim). */
    void dragSlider(double mx) {
        if (slider[2] <= 0f) return;
        float t = (float) Math.max(0.0, Math.min(1.0, (mx - slider[0]) / slider[2]));
        float z = (float) Math.exp(Math.log(GpsScreen.ZOOM_MIN) + t * (Math.log(GpsScreen.ZOOM_MAX) - Math.log(GpsScreen.ZOOM_MIN)));
        host.zoomStep(z / host.zoomLevel());
    }

    void draw(GuiGraphics g, int mx, int my, float dt, float s, int W, int H) {
        Minecraft mc = Minecraft.getInstance();
        anim = GpsTheme.to(anim, open ? 1f : 0f, dt, 14f);
        float w = width(s, W);
        float a = Math.max(0f, (anim - 0.6f) / 0.4f);
        rects.clear();
        rectEntries.clear();

        Gfx.rrect(g, 0, 0, w, H, 0, SB_BG);
        Gfx.rrect(g, w - 1f, 0, 1f, H, 0, SB_EDGE);
        host.hitF(0, 0, w, H, () -> {});

        if (anim < 0.5f) {
            // banda restransa: o sageata care redeschide bara
            boolean hv = GpsUi.in(mx, my, 0, 0, w, H);
            GpsUi.icon(g, "chev-right", w / 2f, 14f * s, 7f * s, hv ? GpsTheme.ORANGE : GpsTheme.MUTED);
            host.hitF(0, 0, w, H, () -> open = true);
            host.placeSearch(-10000f, -10000f, 10f, false, g, mx, my);
            contentH = 0f;
            return;
        }

        float x = 3f * s;
        float rw = w - 6f * s;

        // titlul (buton): restrange bara
        float th = 13f * s;
        float ty = 4f * s;
        boolean ht = GpsUi.in(mx, my, x, ty, rw, th);
        flatBox(g, x, ty, rw, th, ht ? 0xFF14181E : BOX, ht ? GpsTheme.ORANGE : BOX_EDGE);
        Gfx.text(g, "FLOWCITY GPS", x + rw / 2f, ty + th / 2f + 2.5f * s, 6.6f * s, GpsTheme.fade(GpsTheme.TEXT, a), 1, true, 0.8f);
        host.hitF(x, ty, rw, th, () -> open = false);
        if (ht) host.tip(g, "Restrânge bara", x + rw + 4f, ty);

        // cautare
        float sy = ty + th + 3f * s;
        float sh = 11f * s;
        boolean focused = host.searchFocused();
        flatBox(g, x, sy, rw, sh, BOX, focused ? GpsTheme.ORANGE : BOX_EDGE);
        host.placeSearch(x + 3f * s, sy + (sh - 8f) / 2f, rw - 6f * s, true, g, mx, my);

        // zona curenta (o linie discreta)
        String zone = zoneName(mc);
        float zy = sy + sh + 8.5f * s;
        Gfx.text(g, GpsScreen.clip(zone.isEmpty() ? dimLabel(GpsData.dimOf(mc)) : zone, 5.6f * s, true, rw - 2f * s), x + 1f * s, zy, 5.6f * s,
            GpsTheme.fade(zone.isEmpty() ? GpsTheme.FAINT : GpsTheme.AMBER, a), 0, true, 0.2f);

        // subsol: SETARI HARTA
        float rowH = 10f * s;
        float setH = 10f * s + (rowH + 2f * s) * 2f + 6f * s + (rowH + 2f * s) * 4f;
        float bottom = H - setH - 4f * s;
        Gfx.rrect(g, 0, bottom - 2f * s, w - 1f, 1f, 0, SB_EDGE);
        settings(g, x, rw, bottom, rowH, s, mx, my, a);

        // corp derulabil: SERVER / PERSONAL / FAVORITE / RECENTE
        float top = zy + 4f * s;
        viewH = Math.max(20f, bottom - top - 4f * s);
        Ui.scissor(0, Math.round(top), Math.round(w - 1f), Math.round(viewH));
        float vTop = top;
        float vBot = top + viewH;
        float y = top - scroll;
        y = section(g, "SERVER", serverOpen, () -> serverOpen = !serverOpen, x, y, rw, s, mx, my, vTop, vBot, a);
        if (serverOpen) {
            Map<String, List<GpsData.Loc>> by = byGroup();
            if (by.isEmpty()) {
                Gfx.text(g, host.searchActive() ? "Niciun rezultat" : "Nicio locație", x + 3f * s, y + 7f * s, 5.6f * s, GpsTheme.FAINT, 0, true, 0f);
                y += 10f * s;
            }
            boolean searching = host.searchActive();
            for (String grp : groupNames(by)) {
                List<GpsData.Loc> ls = by.get(grp);
                boolean gOpen = searching || !closedGroups.contains(grp);
                y = groupHeader(g, grp, ls, gOpen, x, y, rw, s, mx, my, vTop, vBot, a);
                if (!gOpen) continue;
                for (GpsData.Loc l : ls) y = row(g, of(l), x, y, rw, rowH, s, mx, my, vTop, vBot, a);
                y += 1.5f * s;
            }
        }
        y += 3f * s;
        y = section(g, "PERSONAL", personalOpen, () -> personalOpen = !personalOpen, x, y, rw, s, mx, my, vTop, vBot, a);
        if (personalOpen) {
            List<Entry> es = personal("mine");
            es.addAll(personal("saved"));
            if (es.isEmpty()) {
                Gfx.text(g, "Niciun marker (Shift + clic dreapta)", x + 3f * s, y + 7f * s, 5.4f * s, GpsTheme.FAINT, 0, true, 0f);
                y += 10f * s;
            }
            for (Entry e : es) y = row(g, e, x, y, rw, rowH, s, mx, my, vTop, vBot, a);
        }
        y += 3f * s;
        y = section(g, "FAVORITE", favOpen, () -> favOpen = !favOpen, x, y, rw, s, mx, my, vTop, vBot, a);
        if (favOpen) {
            List<Entry> es = personal("fav");
            if (es.isEmpty()) {
                Gfx.text(g, "Nicio favorită (tasta F)", x + 3f * s, y + 7f * s, 5.4f * s, GpsTheme.FAINT, 0, true, 0f);
                y += 10f * s;
            }
            for (Entry e : es) y = row(g, e, x, y, rw, rowH, s, mx, my, vTop, vBot, a);
        }
        y += 3f * s;
        y = section(g, "RECENTE", recentOpen, () -> recentOpen = !recentOpen, x, y, rw, s, mx, my, vTop, vBot, a);
        if (recentOpen) {
            List<Entry> es = personal("recent");
            if (es.isEmpty()) {
                Gfx.text(g, "Nicio destinație recentă", x + 3f * s, y + 7f * s, 5.4f * s, GpsTheme.FAINT, 0, true, 0f);
                y += 10f * s;
            }
            for (Entry e : es) y = row(g, e, x, y, rw, rowH, s, mx, my, vTop, vBot, a);
        }
        contentH = y + scroll - top + 4f * s;
        scroll = Math.max(0f, Math.min(Math.max(0f, contentH - viewH), scroll));
        Ui.endScissor();
        if (contentH > viewH) {
            float bh = Math.max(12f, viewH * viewH / contentH);
            float by = top + (viewH - bh) * (scroll / Math.max(1f, contentH - viewH));
            Gfx.rrect(g, w - 3f, by, 2f, bh, 0, GpsTheme.alpha(0xFFFFFF, 60));
        }
    }

    private static String dimLabel(String dim) {
        if (dim.endsWith("the_nether")) return "Nether";
        if (dim.endsWith("the_end")) return "End";
        return "Overworld";
    }

    /** Dreptunghi plat cu contur de 1px. */
    static void flatBox(GuiGraphics g, float x, float y, float w, float h, int fill, int edge) {
        Gfx.rrect(g, x, y, w, h, 0, edge);
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 0, fill);
    }

    /** Antet de sectiune: „SERVER ▾" (clic = restrange / extinde). */
    private float section(GuiGraphics g, String title, boolean isOpen, Runnable toggle, float x, float y, float w, float s,
                          int mx, int my, float vTop, float vBot, float a) {
        float h = 10f * s;
        boolean vis = y >= vTop - 1f && y + h <= vBot + 1f;
        boolean hov = vis && GpsUi.in(mx, my, x, y, w, h);
        int c = hov ? GpsTheme.AMBER : GpsTheme.ORANGE;
        Gfx.text(g, title + (isOpen ? " ▾" : " ▸"), x + 1f * s, y + 7f * s, 6f * s, GpsTheme.fade(c, a), 0, true, 0.9f);
        if (vis) host.hitF(x, y, w, h, toggle);
        return y + h;
    }

    /** Grupurile restranse din SERVER (clic pe antetul grupului). */
    private final java.util.Set<String> closedGroups = new java.util.HashSet<>();

    /** Antetul unui grup din SERVER: patrat in culoarea grupului, numele si numarul de locatii (clic = restrange). */
    private float groupHeader(GuiGraphics g, String grp, List<GpsData.Loc> ls, boolean isOpen, float x, float y, float w, float s,
                              int mx, int my, float vTop, float vBot, float a) {
        float h = 8.5f * s;
        boolean vis = y >= vTop - 1f && y + h <= vBot + 1f;
        boolean hov = vis && GpsUi.in(mx, my, x, y, w, h);
        int gc = GpsIcons.groupColor(grp, ls.isEmpty() ? 0xFF8A93A2 : 0xFF000000 | ls.get(0).color);
        Gfx.rrect(g, x + 1f * s, y + h / 2f - 1.5f * s, 3f * s, 3f * s, 0, GpsTheme.fade(gc, a));
        String label = (isOpen ? "" : "▸ ") + grp;
        Gfx.text(g, GpsScreen.clip(label, 5f * s, true, w - 16f * s), x + 6f * s, y + h / 2f + 1.8f * s, 5f * s,
            GpsTheme.fade(hov ? GpsTheme.TEXT : GpsTheme.MUTED, a), 0, true, 0.9f);
        Gfx.text(g, String.valueOf(ls.size()), x + w - 1.5f * s, y + h / 2f + 1.8f * s, 5f * s, GpsTheme.fade(GpsTheme.FAINT, a), 2, true, 0f);
        if (vis) host.hitF(x, y, w, h, () -> {
            if (!closedGroups.remove(grp)) closedGroups.add(grp);
        });
        return y + h;
    }

    /** Un rand din lista: bara de culoare a categoriei pe stanga, iconita mica, numele trunchiat cu „…". */
    private float row(GuiGraphics g, Entry e, float x, float y, float w, float h, float s, int mx, int my, float vTop, float vBot, float a) {
        boolean vis = y + h >= vTop && y <= vBot;
        if (!vis) return y + h + 1f * s;
        boolean inView = y >= vTop - 1f && y + h <= vBot + 1f;
        boolean hov = inView && GpsUi.in(mx, my, x, y, w, h);
        boolean sel = host.isSelected(e);
        boolean tgt = host.isTarget(e);
        int fill = sel ? 0xFF2A1A0C : (hov ? ROW_HI : ROW);
        Gfx.rrect(g, x, y, w, h, 0, fill);
        Gfx.rrect(g, x, y, 2f * s, h, 0, 0xFF000000 | e.color);
        if (sel) Gfx.rrect(g, x + w - 1f, y, 1f, h, 0, GpsTheme.ORANGE);
        float right = tgt ? 8f * s : 2f * s;
        GpsIcons.listIcon(g, e.icon, x + 6.8f * s, y + h / 2f, 7.4f * s, e.color, a);
        Gfx.text(g, GpsScreen.clip(e.name.toUpperCase(Locale.ROOT), 5.8f * s, true, w - 13f * s - right), x + 11.5f * s, y + h / 2f + 2.1f * s,
            5.8f * s, GpsTheme.fade(sel ? 0xFFFFFFFF : ROW_TXT, a), 0, true, 0.25f);
        if (tgt) Gfx.disc(g, x + w - 4f * s, y + h / 2f, 1.8f * s, GpsTheme.ORANGE);
        if (inView) {
            rects.add(new float[] {x, y, w, h});
            rectEntries.add(e);
            final Entry fe = e;
            host.hitF(x, y, w, h, () -> host.pick(fe));
            if (hov) host.tip(g, e.name + (e.sub.isEmpty() ? "" : "  ·  " + e.sub), x + w + 6f * s, y - 2f);
        }
        return y + h + 1f * s;
    }

    /** SETARI HARTA: [-] zoom [+], glisor, apoi comutatoarele Limita / Harta / Mini / GPS si meniul complet. */
    private void settings(GuiGraphics g, float x, float w, float y, float rh, float s, int mx, int my, float a) {
        Gfx.text(g, "SETĂRI HARTĂ", x + w / 2f, y + 6f * s, 5.4f * s, GpsTheme.fade(GpsTheme.FAINT, a), 1, true, 1.2f);
        y += 10f * s;
        float bw = 11f * s;
        boolean hm = GpsUi.in(mx, my, x, y, bw, rh);
        boolean hp = GpsUi.in(mx, my, x + w - bw, y, bw, rh);
        flatBox(g, x, y, bw, rh, hm ? ROW_HI : BOX, hm ? GpsTheme.ORANGE : BOX_EDGE);
        flatBox(g, x + bw + 2f * s, y, w - 2f * bw - 4f * s, rh, BOX, BOX_EDGE);
        flatBox(g, x + w - bw, y, bw, rh, hp ? ROW_HI : BOX, hp ? GpsTheme.ORANGE : BOX_EDGE);
        Gfx.text(g, "-", x + bw / 2f, y + rh / 2f + 2.4f * s, 7f * s, GpsTheme.TEXT, 1, true, 0f);
        Gfx.text(g, "+", x + w - bw / 2f, y + rh / 2f + 2.4f * s, 7f * s, GpsTheme.TEXT, 1, true, 0f);
        Gfx.text(g, String.format(Locale.ROOT, "%.2f", host.zoomLevel()), x + w / 2f, y + rh / 2f + 2.2f * s, 6.2f * s, GpsTheme.TEXT, 1, true, 0.2f);
        host.hitF(x, y, bw, rh, () -> host.zoomStep(1f / 1.25f));
        host.hitF(x + w - bw, y, bw, rh, () -> host.zoomStep(1.25f));
        y += rh + 2f * s;

        // glisorul de zoom (scala logaritmica)
        float sh = 6f * s;
        slider[0] = x + 2f * s;
        slider[1] = y;
        slider[2] = w - 4f * s;
        slider[3] = sh;
        float t = (float) ((Math.log(host.zoomLevel()) - Math.log(GpsScreen.ZOOM_MIN)) / (Math.log(GpsScreen.ZOOM_MAX) - Math.log(GpsScreen.ZOOM_MIN)));
        t = Math.max(0f, Math.min(1f, t));
        float ty = y + sh / 2f - 1f;
        Gfx.rrect(g, slider[0], ty, slider[2], 2f, 0, 0xFF2A2F38);
        Gfx.rrect(g, slider[0], ty, slider[2] * t, 2f, 0, GpsTheme.ORANGE);
        boolean hs = GpsUi.in(mx, my, slider[0] - 2f, y - 2f, slider[2] + 4f, sh + 4f);
        float kx = slider[0] + slider[2] * t;
        Gfx.rrect(g, kx - 1.5f * s, y, 3f * s, sh, 0, hs || sliderDrag ? GpsTheme.AMBER : GpsTheme.ORANGE);
        host.hitF(slider[0] - 2f, y - 2f, slider[2] + 4f, sh + 4f, () -> {
            sliderDrag = true;
            dragSlider(mx);
        });
        y += sh + 6f * s;

        toggle(g, "Limită", host.borderOn, x, y, w, rh, s, mx, my, () -> host.borderOn = !host.borderOn);
        y += rh + 2f * s;
        toggle(g, "Harta", host.baseOn, x, y, w, rh, s, mx, my, () -> host.baseOn = !host.baseOn);
        y += rh + 2f * s;
        toggle(g, "Mini", MiniMapSettings.enabled, x, y, w, rh, s, mx, my, host::toggleMini);
        y += rh + 2f * s;
        toggle(g, "GPS", GpsNav.active, x, y, w, rh, s, mx, my, host::toggleGps);
    }

    private void toggle(GuiGraphics g, String label, boolean on, float x, float y, float w, float h, float s, int mx, int my, Runnable r) {
        boolean hov = GpsUi.in(mx, my, x, y, w, h);
        flatBox(g, x, y, w, h, hov ? ROW_HI : BOX, on ? GpsTheme.alpha(GpsTheme.ORANGE, hov ? 255 : 150) : (hov ? 0xFF4A5261 : BOX_EDGE));
        Gfx.text(g, label + ": " + (on ? "ON" : "OFF"), x + w / 2f, y + h / 2f + 2.2f * s, 5.8f * s, on ? GpsTheme.AMBER : GpsTheme.MUTED, 1, true, 0.3f);
        host.hitF(x, y, w, h, r);
    }
}
