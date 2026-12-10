package ro.solarstudios.flowcity.gps;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;

/**
 * GPS / Harta, rescrisa de la zero in designul FLW: harta pe tot ecranul si doar panouri plutitoare (cautare cu rezultate live,
 * lista cu Locatii / Favorite / Waypoint-uri / Recente, cardul punctului ales, banda de navigare, controale si straturi).
 * Foloseste straturile de date existente (GpsData, GpsNav, GpsPrefs, GpsWps, GpsMap, RoadNet), deci locatiile, zonele,
 * rutele si waypoint-urile raman aceleasi. Editorul de harta, harta clasica si World Map raman accesibile din meniul "Mai mult".
 */
public final class GpsHub extends FScreen {
    private static final String PIN = GpsScreen.PIN;
    private static final String[] TABS = {"Locații", "Favorite", "Waypoint", "Recente"};

    private double camX;
    private double camZ;
    private double tgtX;
    private double tgtZ;
    private boolean anim;
    private float zoom;
    private long lastNs;
    private final long born = System.currentTimeMillis();

    private boolean dirty = true;
    private long lastRefresh;
    private final List<GpsData.Loc> shown = new ArrayList<>();
    private List<GpsData.Loc> bar = new ArrayList<>();
    private GpsData.Loc selected;
    private float detailT;
    private String catFilter = "";
    private boolean layersOpen;
    private boolean moreOpen;

    // creare waypoint
    private boolean wpAdd;
    private boolean wpShared;
    private double wpX;
    private double wpY;
    private double wpZ;
    private String wpIcon = "pin";
    private int wpColor = 0xFFF5B942;
    private boolean wpEnabled = true;

    // mouse
    private boolean pressMap;
    private boolean moved;
    private double pressX;
    private double pressY;
    private String lastClickId = "";
    private long lastClickAt;

    // geometrie (recalculata la fiecare cadru)
    private float mapCx;
    private float mapCy;
    private List<float[]> ui = new ArrayList<>();
    /** Zonele panourilor din ultimul cadru complet (pentru hover si click pe harta). */
    private List<float[]> prev = new ArrayList<>();

    public GpsHub() {
        super("GPS", 960, 540);
        GpsPrefs.load();
        Minecraft mc = Minecraft.getInstance();
        zoom = GpsPrefs.zoom > 0f ? GpsPrefs.zoom : (float) GpsData.defaultZoom;
        if (mc.player != null) {
            camX = mc.player.getX();
            camZ = mc.player.getZ();
        }
        if (!GpsData.loaded) GpsClient.requestConfig();
        if (GpsNav.active) {
            for (GpsData.Loc l : GpsData.all()) if (GpsNav.isTarget(l.id)) selected = l;
        }
    }

    @Override
    protected boolean fullscreen() {
        return true;
    }

    public void dataChanged() {
        dirty = true;
    }

    public void say(String text) {
        toast(text, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (System.currentTimeMillis() - lastRefresh > 2000) {
            lastRefresh = System.currentTimeMillis();
            dirty = true;
            if (!GpsData.loaded) GpsClient.requestConfig();
        }
    }

    @Override
    public void removed() {
        GpsPrefs.zoom = zoom;
        GpsPrefs.save();
        GpsMap.flush();
        FTheme.reset();
        super.removed();
    }

    // ------------------------------------------------------------------ date

    private void rebuild() {
        dirty = false;
        Minecraft mc = Minecraft.getInstance();
        String dim = GpsData.dimOf(mc);
        String q = GpsData.norm(text("q").trim());
        String[] toks = q.isEmpty() ? new String[0] : q.split("\\s+");
        shown.clear();
        for (GpsData.Loc l : GpsData.all()) {
            if (!l.dim.equals(dim) || l.hidden) continue;
            if (!GpsPrefs.layerOn("locations") || !GpsPrefs.layerOn(GpsData.locLayer(l))) continue;
            if (MiniMapSettings.hiddenCats.contains(l.cat)) continue;
            boolean ok = true;
            for (String t : toks) {
                if (!l.key.contains(t)) {
                    ok = false;
                    break;
                }
            }
            if (ok) shown.add(l);
        }
        bar = byDistance(shown);
        if (selected != null && !PIN.equals(selected.id) && !selected.id.startsWith("wp:") && !selected.id.startsWith("h:")) {
            GpsData.Loc fresh = null;
            for (GpsData.Loc l : GpsData.all()) if (l.id.equals(selected.id)) fresh = l;
            selected = fresh;
        }
    }

    private List<GpsData.Loc> byDistance(List<GpsData.Loc> src) {
        Minecraft mc = Minecraft.getInstance();
        List<GpsData.Loc> out = new ArrayList<>(src);
        if (mc.player == null) return out;
        final double px = mc.player.getX();
        final double pz = mc.player.getZ();
        Collections.sort(out, (a, b) -> Double.compare(Math.hypot(a.x - px, a.z - pz), Math.hypot(b.x - px, b.z - pz)));
        return out;
    }

    private double dist(double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return -1;
        return Math.hypot(x - mc.player.getX(), z - mc.player.getZ());
    }

    private String distText(double x, double z) {
        double d = dist(x, z);
        return d < 0 ? "" : GpsNav.fmtDist(d);
    }

    private List<GpsData.Loc> favLocs() {
        String dim = GpsData.dimOf(Minecraft.getInstance());
        List<GpsData.Loc> out = new ArrayList<>();
        for (GpsData.Loc l : GpsData.all()) if (GpsPrefs.fav.contains(l.id) && l.dim.equals(dim) && !l.hidden) out.add(l);
        return byDistance(out);
    }

    /** Categoriile cu cel putin o locatie in dimensiunea curenta (in ordinea de pe server) si numarul lor. */
    private Map<GpsData.Cat, Integer> catCounts() {
        String dim = GpsData.dimOf(Minecraft.getInstance());
        Map<String, Integer> n = new LinkedHashMap<>();
        for (GpsData.Loc l : GpsData.all()) {
            if (!l.dim.equals(dim) || l.hidden) continue;
            n.merge(l.cat, 1, Integer::sum);
        }
        Map<GpsData.Cat, Integer> out = new LinkedHashMap<>();
        for (GpsData.Cat c : GpsData.cats) {
            if (!c.enabled) continue;
            Integer k = n.get(c.id);
            if (k != null && k > 0) out.put(c, k);
        }
        return out;
    }

    private GpsData.Loc pseudoWp(GpsWps.Wp w) {
        GpsData.Loc l = new GpsData.Loc();
        l.id = "wp:" + w.id;
        l.name = w.name;
        l.icon = w.icon;
        l.color = w.color;
        l.x = w.x;
        l.z = w.z;
        l.dim = w.dim;
        l.catName = w.shared ? "Waypoint partajat" : "Waypoint";
        return l;
    }

    private GpsData.Loc pseudoHist(GpsPrefs.Hist h) {
        GpsData.Loc l = new GpsData.Loc();
        l.id = h.id.isEmpty() ? "h:" + h.at : h.id;
        l.name = h.name;
        l.icon = "pin";
        l.color = h.color;
        l.x = h.x;
        l.z = h.z;
        l.dim = h.dim;
        l.catName = "Destinație recentă";
        return l;
    }

    // ------------------------------------------------------------------ actiuni

    private void select(GpsData.Loc l, boolean focus) {
        selected = l;
        if (l != null && focus) {
            tgtX = l.x;
            tgtZ = l.z;
            anim = true;
        }
    }

    private void navTo(GpsData.Loc l) {
        if (l == null) return;
        if (GpsNav.isTarget(l.id)) {
            GpsNav.clear();
            say("Navigare anulată");
            return;
        }
        GpsNav.set(l.id, l.name, l.x, l.z, l.dim, l.color);
        if (GpsPrefs.pickSound) click();
        say("Destinație: " + l.name);
    }

    private void toggleFav(GpsData.Loc l) {
        if (l == null || PIN.equals(l.id) || l.id.startsWith("wp:") || l.id.startsWith("h:")) return;
        if (!GpsPrefs.fav.remove(l.id)) GpsPrefs.fav.add(l.id);
        GpsPrefs.save();
        dirty = true;
    }

    private boolean canFav(GpsData.Loc l) {
        return l != null && !PIN.equals(l.id) && !l.id.startsWith("wp:") && !l.id.startsWith("h:");
    }

    private void centerOnPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        tgtX = mc.player.getX();
        tgtZ = mc.player.getZ();
        anim = true;
    }

    private void fitAll() {
        int[] b = GpsMap.explored();
        if (b == null) {
            say("Nu ai explorat încă nimic");
            return;
        }
        float w = b[2] - b[0];
        float h = b[3] - b[1];
        float aw = Math.max(100f, width - 120f);
        float ah = Math.max(100f, height - 120f);
        zoom = Math.max(GpsScreen.ZOOM_MIN, Math.min(GpsScreen.ZOOM_MAX, Math.min(aw / Math.max(64f, w), ah / Math.max(64f, h))));
        tgtX = (b[0] + b[2]) / 2.0;
        tgtZ = (b[1] + b[3]) / 2.0;
        anim = true;
    }

    private void zoomBy(float factor, float px, float py) {
        double wx = camX + (px - mapCx) / zoom;
        double wz = camZ + (py - mapCy) / zoom;
        zoom = Math.max(GpsScreen.ZOOM_MIN, Math.min(GpsScreen.ZOOM_MAX, zoom * factor));
        camX = wx - (px - mapCx) / zoom;
        camZ = wz - (py - mapCy) / zoom;
        anim = false;
    }

    private void setPin(double px, double py) {
        GpsData.Loc p = new GpsData.Loc();
        p.id = PIN;
        p.name = "Punct personalizat";
        p.catName = "Marcaj";
        p.icon = "pin";
        p.color = GpsTheme.GOLD;
        p.desc = "Punct ales de tine pe hartă";
        p.dim = GpsData.dimOf(Minecraft.getInstance());
        p.x = Math.round(camX + (px - mapCx) / zoom);
        p.z = Math.round(camZ + (py - mapCy) / zoom);
        selected = p;
    }

    private void openWpAdd(double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        wpEditId = "";
        wpEditSrc = null;
        wpAdd = true;
        wpShared = false;
        wpEnabled = true;
        wpIcon = "pin";
        wpColor = WP_COLORS[0];
        wpX = Math.round(x);
        wpZ = Math.round(z);
        wpY = mc.player != null ? Math.round(mc.player.getY()) : 64;
        setText("wpn", "");
        setText("wpx", String.valueOf((long) wpX));
        setText("wpy", String.valueOf((long) wpY));
        setText("wpz", String.valueOf((long) wpZ));
        focusField("wpn", 32);
    }

    private String wpEditId = "";
    private GpsWps.Wp wpEditSrc;

    private void openWpEdit(GpsWps.Wp w) {
        menuOpen = false;
        wpEditId = w.id;
        wpEditSrc = w;
        wpAdd = true;
        wpShared = w.shared;
        wpEnabled = w.enabled;
        wpIcon = w.icon;
        wpColor = w.color;
        wpX = w.x;
        wpY = w.y;
        wpZ = w.z;
        setText("wpn", w.name);
        setText("wpx", String.valueOf(Math.round(w.x)));
        setText("wpy", String.valueOf(Math.round(w.y)));
        setText("wpz", String.valueOf(Math.round(w.z)));
        focusField("wpn", 32);
    }

    private static final int[] WP_COLORS = {
        0xFFF5B942, 0xFFEF4444, 0xFF22C55E, 0xFF4F8FE0, 0xFF8B5CF6, 0xFF3BB8B0, 0xFFF2F2F0, 0xFF8A7A6A
    };
    private static final String[] WP_COLOR_NAMES = {"Auriu", "Roșu", "Verde", "Albastru", "Violet", "Turcoaz", "Alb", "Maro"};

    private static double parseNum(String s, double def) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (RuntimeException e) {
            return def;
        }
    }

    private void saveWp() {
        String name = text("wpn").trim();
        if (name.isEmpty()) {
            say("Scrie un nume pentru waypoint");
            return;
        }
        wpX = parseNum(text("wpx"), wpX);
        wpY = parseNum(text("wpy"), wpY);
        wpZ = parseNum(text("wpz"), wpZ);
        String dim = wpEditSrc != null ? wpEditSrc.dim : GpsData.dimOf(Minecraft.getInstance());
        GpsWps.save(wpEditId, name, wpX, wpY, wpZ, dim, wpColor, wpIcon, wpEditSrc != null ? wpEditSrc.label : "", wpEnabled, wpShared);
        wpAdd = false;
        blur();
        say(wpEditId.isEmpty() ? "Waypoint salvat" : "Waypoint actualizat");
    }

    private void teleport(GpsData.Loc l) {
        JsonObject o = new JsonObject();
        o.addProperty("id", l.id);
        GpsClient.sendTp(o);
        say("Se cere teleportarea…");
    }

    @Override
    protected void onInputChanged(String id) {
        if ("q".equals(id)) {
            dirty = true;
            sbScroll = 0f;
        }
    }

    @Override
    protected void onInputEnter(String id) {
        if ("wpn".equals(id) || "wpx".equals(id) || "wpy".equals(id) || "wpz".equals(id)) {
            saveWp();
            return;
        }
        if ("q".equals(id)) {
            GpsPrefs.addSearch(text("q"));
            if (dirty) rebuild();
            if (!bar.isEmpty()) {
                GpsData.Loc l = bar.get(0);
                select(l, true);
                navTo(l);
                setText("q", "");
                blur();
                dirty = true;
            }
        }
    }

    // ------------------------------------------------------------------ input

    private float sx(double wx) {
        return (float) (mapCx + (wx - camX) * zoom);
    }

    private float sy(double wz) {
        return (float) (mapCy + (wz - camZ) * zoom);
    }

    private boolean blocked(double mx, double my) {
        for (float[] r : prev) if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) return true;
        return false;
    }

    private void zone(float x, float y, float w, float h) {
        ui.add(new float[] {x, y, w, h});
        hit((int) x, (int) y, (int) w, (int) h, () -> { });
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (super.mouseClicked(mx, my, button)) return true;
            if (wpAdd) return true;
            if (menuOpen) {
                menuOpen = false;
                return true;
            }
            if (layersOpen) {
                layersOpen = false;
                return true;
            }
            if (!blocked(mx, my)) {
                pressMap = true;
                moved = false;
                pressX = mx;
                pressY = my;
            }
            return true;
        }
        if (button == 1 && !blocked(mx, my) && !wpAdd && !menuOpen) {
            if (hasShiftDown()) openWpAdd(camX + (mx - mapCx) / zoom, camZ + (my - mapCy) / zoom);
            else setPin(mx, my);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (sliderDrag && button == 0) {
            dragSlider(mx);
            return true;
        }
        if (pressMap && button == 0) {
            if (Math.abs(mx - pressX) + Math.abs(my - pressY) > 4) moved = true;
            if (moved) {
                camX -= dx / zoom;
                camZ -= dy / zoom;
                anim = false;
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (sliderDrag) {
            sliderDrag = false;
            return true;
        }
        if (pressMap && button == 0) {
            pressMap = false;
            if (!moved) mapClick((float) mx, (float) my);
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private void mapClick(float px, float py) {
        GpsData.Loc best = null;
        float bd = 15f * 15f;
        for (GpsData.Loc l : shown) {
            float dx = sx(l.x) - px;
            float dy = sy(l.z) - py;
            float d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = l;
            }
        }
        if (best == null && GpsPrefs.layerOn("waypoints")) {
            String wdim = GpsData.dimOf(Minecraft.getInstance());
            for (GpsWps.Wp w : GpsWps.all()) {
                if (!w.enabled || !w.dim.equals(wdim)) continue;
                float dx = sx(w.x) - px;
                float dy = sy(w.z) - py;
                float d = dx * dx + dy * dy;
                if (d < bd) {
                    bd = d;
                    best = pseudoWp(w);
                }
            }
        }
        if (best != null) {
            long now = System.currentTimeMillis();
            boolean dbl = best.id.equals(lastClickId) && now - lastClickAt < 380L;
            select(best, false);
            lastClickId = best.id;
            lastClickAt = now;
            if (dbl) {
                lastClickAt = 0L;
                if (!GpsNav.isTarget(best.id)) navTo(best);
            }
        } else {
            selected = null;
            lastClickId = "";
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (wpAdd) return true;
        if (menuOpen) {
            mscroll[mpage] = Math.max(0f, Math.min(Math.max(0f, mContentH - mvH), mscroll[mpage] - (float) delta * 40f));
            return true;
        }
        if (mx < sideW() && sbViewH > 0f) {
            sbScroll = Math.max(0f, Math.min(Math.max(0f, sbContentH - sbViewH), sbScroll - (float) delta * 34f));
            return true;
        }
        if (!blocked(mx, my)) zoomBy(delta > 0 ? 1.18f : 1f / 1.18f, (float) mx, (float) my);
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (!focused("q") && !wpAdd && !menuOpen && Character.isLetterOrDigit(c) && "cfmCFM".indexOf(c) < 0) {
            focusField("q", 40);
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (wpAdd) {
                wpAdd = false;
                blur();
                return true;
            }
            if (focused("q")) {
                setText("q", "");
                blur();
                dirty = true;
                return true;
            }
            if (menuOpen) {
                menuOpen = false;
                return true;
            }
            if (layersOpen) {
                layersOpen = false;
                return true;
            }
            if (selected != null) {
                selected = null;
                return true;
            }
            onClose();
            return true;
        }
        if (focused("q") || wpAdd) return super.keyPressed(key, scan, mods);
        if (GpsClient.key != null && GpsClient.key.matches(key, scan)) {
            onClose();
            return true;
        }
        if ((GpsClient.mapSetGps != null && GpsClient.mapSetGps.matches(key, scan)) || key == GLFW.GLFW_KEY_KP_ENTER) {
            navTo(selected);
            return true;
        }
        if (GpsClient.mapSearch != null && GpsClient.mapSearch.matches(key, scan)) {
            focusField("q", 40);
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE || (GpsClient.mapCenter != null && GpsClient.mapCenter.matches(key, scan))) {
            centerOnPlayer();
            return true;
        }
        if (GpsClient.mapFav != null && GpsClient.mapFav.matches(key, scan)) {
            toggleFav(selected);
            return true;
        }
        if ((GpsClient.mapZoomIn != null && GpsClient.mapZoomIn.matches(key, scan)) || key == GLFW.GLFW_KEY_KP_ADD) {
            zoomBy(1.3f, mapCx, mapCy);
            return true;
        }
        if ((GpsClient.mapZoomOut != null && GpsClient.mapZoomOut.matches(key, scan)) || key == GLFW.GLFW_KEY_KP_SUBTRACT) {
            zoomBy(1f / 1.3f, mapCx, mapCy);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    // ------------------------------------------------------------------ cadru

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long ns = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (ns - lastNs) / 1e9f);
        lastNs = ns;
        GpsUi.frame(dt);
        FTheme.accent = GpsPrefs.accent();
        float t = (System.currentTimeMillis() - born) / 1000f;
        float open = FTheme.ease((System.currentTimeMillis() - born) / 340f);
        detailT = FTheme.to(detailT, selected != null ? 1f : 0f, dt, 12f);
        sideT = FTheme.to(sideT, sideOpen ? 1f : 0f, dt, 14f);
        menuT = FTheme.to(menuT, menuOpen ? 1f : 0f, dt, 13f);
        if (anim) {
            camX += (tgtX - camX) * Math.min(1f, dt * 7f);
            camZ += (tgtZ - camZ) * Math.min(1f, dt * 7f);
            if (Math.abs(tgtX - camX) < 0.3 && Math.abs(tgtZ - camZ) < 0.3) anim = false;
        }
        if (dirty) rebuild();
        List<float[]> tmp = prev;
        prev = ui;
        ui = tmp;
        ui.clear();

        float sw = sideW();
        mapCx = sw + (width - sw) / 2f;
        mapCy = height / 2f;

        drawMap(g, mc, mx, my, t, open);

        // panouri (ordinea conteaza: ultimul inregistrat prinde click-ul)
        topBanner(g, mc);
        mapButtons(g, mc, mx, my);
        popovers(g, mx, my);
        detail(g, mx, my);
        sidebar(g, mc, mx, my);
        drawer(g, mc, mx, my);
        if (wpAdd) wpDialog(g, mx, my);
    }

    // ------------------------------------------------------------------ harta

    private void drawMap(GuiGraphics g, Minecraft mc, int mx, int my, float t, float open) {
        Gfx.rrect(g, 0, 0, width, height, 0, 0xFF0A0D13);
        GpsMap.draw(g, camX, camZ, zoom, mapCx, mapCy, width, height, open);
        if (GpsPrefs.grid) drawGrid(g);
        if (GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault) drawZones(g);
        if (GpsPrefs.layerOn("roads") && RoadNet.hasRoads()) {
            RoadDraw.network(g, RoadNet.live, camX, camZ, zoom, mapCx, mapCy, width, height,
                0x7F8FA3BD, Math.max(1.2f, Math.min(3f, zoom * 1.4f)), zoom >= 0.9f, null);
            RoadDraw.names(g, RoadNet.live, camX, camZ, zoom, mapCx, mapCy, width, height);
        }
        drawRoute(g, mc, t);
        GpsData.Loc hover = drawMarkers(g, mc, mx, my, t);
        drawPlayer(g, mc, t);
        if (hover != null && !blocked(mx, my)) tooltip(g, hover, mx, my);
    }

    private final Gfx.LineBuf gridBuf = new Gfx.LineBuf();
    private final Gfx.LineBuf zoneLines = new Gfx.LineBuf();
    private final Gfx.LineBuf glowBuf = new Gfx.LineBuf();
    private final Gfx.LineBuf mainBuf = new Gfx.LineBuf();
    private final Gfx.LineBuf dashBuf = new Gfx.LineBuf();
    private float[] triBuf = new float[512];

    private void drawGrid(GuiGraphics g) {
        int stepW = zoom >= 2.4f ? 16 : (zoom >= 1f ? 64 : 256);
        int c = FTheme.alpha(0xFFFFFF, 10);
        double x0 = Math.floor((camX - mapCx / zoom) / stepW) * stepW;
        for (double x = x0; sx(x) < width + stepW; x += stepW) {
            float px = sx(x);
            if (px >= 0 && px <= width) gridBuf.add(px, 0, px, height);
        }
        double z0 = Math.floor((camZ - mapCy / zoom) / stepW) * stepW;
        for (double z = z0; sy(z) < height + stepW; z += stepW) {
            float py = sy(z);
            if (py >= 0 && py <= height) gridBuf.add(0, py, width, py);
        }
        gridBuf.flush(g, 1f, c);
    }

    private void drawZones(GuiGraphics g) {
        String dim = GpsData.dimOf(Minecraft.getInstance());
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.enabled || !z.dim.equals(dim) || z.tris.length < 6) continue;
            if (!GpsPrefs.layerOn(GpsData.zoneLayer(z))) continue;
            if (sx(z.maxX) < 0 || sx(z.minX) > width || sy(z.maxZ) < 0 || sy(z.minZ) > height) continue;
            int n = z.tris.length - z.tris.length % 6;
            if (triBuf.length < n) triBuf = new float[n];
            for (int i = 0; i < n; i += 2) {
                triBuf[i] = sx(z.tris[i]);
                triBuf[i + 1] = sy(z.tris[i + 1]);
            }
            Gfx.triBatch(g, triBuf, n, z.color);
            for (int i = 0; i + 1 < z.px.length; i++) {
                zoneLines.add(sx(z.px[i]), sy(z.pz[i]), sx(z.px[i + 1]), sy(z.pz[i + 1]));
            }
            if (z.px.length > 1) {
                zoneLines.add(sx(z.px[z.px.length - 1]), sy(z.pz[z.pz.length - 1]), sx(z.px[0]), sy(z.pz[0]));
            }
            zoneLines.flush(g, 1.6f, z.outline);
            if (zoom >= 0.55f) {
                float lx = sx((z.minX + z.maxX) / 2f);
                float ly = sy((z.minZ + z.maxZ) / 2f);
                if (lx > 0 && lx < width && ly > 0 && ly < height) {
                    Gfx.textS(g, z.name, lx, ly, 7.6f, FTheme.alpha(z.outline, 220), 1, true, 0.4f);
                }
            }
        }
    }

    private void drawRoute(GuiGraphics g, Minecraft mc, float t) {
        if (!GpsNav.active || !GpsNav.dim.equals(GpsData.dimOf(mc))) return;
        List<double[]> path = GpsNav.route.path(mc.player.getX(), mc.player.getZ(), GpsNav.x, GpsNav.z);
        int rc = GpsPrefs.routeColor();
        int dashes = 0;
        for (int i = 0; i + 1 < path.size(); i++) {
            float ax = sx(path.get(i)[0]);
            float ay = sy(path.get(i)[1]);
            float bx = sx(path.get(i + 1)[0]);
            float by = sy(path.get(i + 1)[1]);
            if ((ax < -40 && bx < -40) || (ax > width + 40 && bx > width + 40)) continue;
            if ((ay < -40 && by < -40) || (ay > height + 40 && by > height + 40)) continue;
            glowBuf.add(ax, ay, bx, by);
            mainBuf.add(ax, ay, bx, by);
            float len = (float) Math.hypot(bx - ax, by - ay);
            if (len < 1f || dashes > 1500) continue;
            float ux = (bx - ax) / len;
            float uy = (by - ay) / len;
            float off = (Motion0.on() ? (t * 36f) % 18f : 0f);
            int n = 0;
            for (float d = -off; d < len && n < 400; d += 18f, n++) {
                float d0 = Math.max(0f, d);
                float d1 = Math.min(len, d + 10f);
                if (d1 <= d0) continue;
                dashBuf.add(ax + ux * d0, ay + uy * d0, ax + ux * d1, ay + uy * d1);
                dashes++;
            }
        }
        glowBuf.flush(g, 9f, FTheme.alpha(rc, 70));
        mainBuf.flush(g, 5.5f, rc);
        dashBuf.flush(g, 2.6f, FTheme.mix(rc, 0xFFFFFFFF, 0.72f));
        if (GpsNav.route.roads()) {
            for (RoadRouteProvider.Step st : RoadRouteProvider.I.steps()) {
                if (st.turn == 9) continue;
                float x = sx(st.x);
                float y = sy(st.z);
                if (x < 0 || y < 0 || x > width || y > height) continue;
                Gfx.disc(g, x, y, 4.2f, 0xFF0B0E14);
                Gfx.disc(g, x, y, 2.8f, FTheme.mix(rc, 0xFFFFFFFF, 0.6f));
            }
        }
    }

    private GpsData.Loc drawMarkers(GuiGraphics g, Minecraft mc, int mx, int my, float t) {
        float u0 = Math.max(3.4f, Math.min(5.2f, 2.9f + zoom * 0.9f));
        GpsData.Loc hover = null;
        float bd = 15f * 15f;
        boolean onMap = !blocked(mx, my);
        for (GpsData.Loc l : shown) {
            float x = sx(l.x);
            float y = sy(l.z);
            if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
            if (onMap) {
                float d = (x - mx) * (x - mx) + (y - my) * (y - my);
                if (d < bd) {
                    bd = d;
                    hover = l;
                }
            }
        }
        GpsData.Loc sel = selected;
        for (GpsData.Loc l : shown) {
            if (sel != null && l.id.equals(sel.id)) continue;
            float x = sx(l.x);
            float y = sy(l.z);
            if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
            boolean hv = l == hover;
            float u = u0 * l.size / 100f * (hv ? 1.16f : 1f);
            GpsIcons.pin(g, l.icon, x, y, u, l.color, 1f, GpsNav.isTarget(l.id));
            if (zoom >= 2.2f || hv) Gfx.textS(g, clip(l.name, 96f, 6f, true), x, y + u * 1.6f + 7f, 6f, 0xFFEFF2F7, 1, true, 0.3f);
        }
        if (GpsPrefs.layerOn("waypoints")) {
            String wdim = GpsData.dimOf(mc);
            for (GpsWps.Wp w : GpsWps.all()) {
                if (!w.enabled || !w.dim.equals(wdim) || GpsNav.isTarget("wp:" + w.id)) continue;
                if (sel != null && sel.id.equals("wp:" + w.id)) continue;
                float x = sx(w.x);
                float y = sy(w.z);
                if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
                GpsIcons.pin(g, w.icon, x, y, u0 * 0.95f, w.color, 1f, false);
                if ("pin".equals(w.icon) && !w.label.isEmpty()) {
                    Gfx.textS(g, w.label, x, y - u0 * 0.55f + 2.6f, 6.4f, 0xFF0A1220, 1, true, 0f);
                }
                if (zoom >= 1.2f) Gfx.textS(g, clip(w.name, 110f, 7f, true), x, y + u0 * 1.3f + 8f, 7f, 0xFFEFF2F7, 1, true, 0.3f);
            }
        }
        if (sel != null) {
            float x = sx(sel.x);
            float y = sy(sel.z);
            float ph = (t % 1.6f) / 1.6f;
            if (!Motion0.on()) ph = 0f;
            Gfx.ring(g, x, y, u0 * 1.4f + ph * 12f, u0 * 1.4f + 1.4f + ph * 12f,
                FTheme.fade(sel.color, 0.75f * (1f - ph)), FTheme.fade(sel.color, 0.75f * (1f - ph)));
            GpsIcons.pin(g, sel.icon, x, y, u0 * 1.25f, sel.color, 1f, true);
            Gfx.textS(g, clip(sel.name, 150f, 8f, true), x, y + u0 * 1.7f + 9f, 8f, 0xFFFFFFFF, 1, true, 0.3f);
        }
        if (GpsNav.active && GpsNav.dim.equals(GpsData.dimOf(mc))) {
            float x = sx(GpsNav.x);
            float y = sy(GpsNav.z);
            boolean listed = false;
            for (GpsData.Loc l : shown) if (l.id.equals(GpsNav.id)) listed = true;
            if (!listed && (sel == null || !sel.id.equals(GpsNav.id))) GpsIcons.pin(g, "pin", x, y, u0 * 1.1f, GpsNav.color, 1f, true);
            if (x < 18 || y < 18 || x > width - 18 || y > height - 18) {
                float ex = Math.max(24f, Math.min(width - 24f, x));
                float ey = Math.max(24f, Math.min(height - 24f, y));
                double ang = Math.atan2(x - mapCx, -(y - mapCy));
                GpsIcons.arrow(g, ex, ey, 10f, ang, GpsNav.color, 0xFF0B0E14);
            }
        }
        return hover;
    }

    private void drawPlayer(GuiGraphics g, Minecraft mc, float t) {
        float x = sx(mc.player.getX());
        float y = sy(mc.player.getZ());
        if (x < -20 || y < -20 || x > width + 20 || y > height + 20) return;
        Gfx.textS(g, mc.player.getName().getString(), x, y - 14f, 6.8f, 0xFFFFFFFF, 1, true, 0.3f);
        float ph = Motion0.on() ? (t % 2f) / 2f : 0f;
        int c = GpsPrefs.accent();
        Gfx.ring(g, x, y, 7f + ph * 11f, 7.9f + ph * 11f, FTheme.fade(c, 0.65f * (1f - ph)), FTheme.fade(c, 0.65f * (1f - ph)));
        Gfx.disc(g, x, y, 8.5f, 0x99000000);
        double ang = Math.PI + Math.toRadians(mc.player.getYRot());
        GpsIcons.arrow(g, x, y, 7.5f, ang, 0xFFFFFFFF, c);
    }

    private void tooltip(GuiGraphics g, GpsData.Loc l, int mx, int my) {
        double d = dist(l.x, l.z);
        String line = l.catName + (d >= 0 && GpsPrefs.showDist ? "  ·  " + GpsNav.fmtDist(d) : "");
        float w = Math.max(Gfx.width(l.name, 9f, true), Gfx.width(line, 7.4f, true)) + 26f;
        float x = Math.min(mx + 14f, width - w - 6f);
        float y = Math.min(my + 14f, height - 46f);
        FTheme.glass(g, x, y, w, 38f, FTheme.R_SM);
        Gfx.rrect(g, x + 7f, y + 9f, 3f, 20f, 1.5f, l.color);
        Gfx.text(g, l.name, x + 14f, y + 16f, 9f, FTheme.TEXT, 0, true, 0f);
        Gfx.text(g, line, x + 14f, y + 29f, 7.4f, FTheme.MUTED, 0, true, 0f);
    }

    private void cursorText(GuiGraphics g, int mx, int my) {
        if (blocked(mx, my)) return;
        String cur = "X " + Math.round(camX + (mx - mapCx) / zoom) + "   Z " + Math.round(camZ + (my - mapCy) / zoom);
        Gfx.textS(g, cur, 20f, height - 10f, 6.8f, 0xFFE6EAF0, 0, true, 0.3f);
    }


    /** Placuta patrata cu iconita locului (contur in culoarea lui). */
    private void tile(GuiGraphics g, GpsData.Loc l, float x, float y, float s) {
        FTheme.panel(g, x, y, s, s, 8f, FTheme.BG2, l.color);
        GpsIcons.listIcon(g, l.icon, x + s / 2f, y + s / 2f, s * 0.62f, l.color, 1f);
    }

    private String zoneNameAt(double x, double z) {
        String dim = GpsData.dimOf(Minecraft.getInstance());
        for (GpsData.Zone zn : GpsData.zones) {
            if (!zn.enabled || !zn.dim.equals(dim) || zn.px.length < 3) continue;
            if (x < zn.minX || x > zn.maxX || z < zn.minZ || z > zn.maxZ) continue;
            boolean in = false;
            for (int i = 0, j = zn.px.length - 1; i < zn.px.length; j = i++) {
                if ((zn.pz[i] > z) != (zn.pz[j] > z)
                    && x < (zn.px[j] - zn.px[i]) * (z - zn.pz[i]) / (zn.pz[j] - zn.pz[i]) + zn.px[i]) {
                    in = !in;
                }
            }
            if (in) return zn.name;
        }
        return "";
    }

    // ------------------------------------------------------------------ bara laterala (SERVER / PERSONAL / FAVORITE / RECENTE)

    private boolean sideOpen = true;
    private float sideT = 1f;
    private float sbScroll;
    private float sbContentH;
    private float sbViewH;
    private float sbTop;
    private boolean serverOpen = true;
    private boolean personalOpen = true;
    private boolean favOpen;
    private boolean recentOpen;
    private final java.util.Set<String> closedGroups = new java.util.HashSet<>();
    private final float[] slider = new float[4];
    private boolean sliderDrag;

    private float sideW() {
        float full = Math.max(150f, Math.min(192f, width * 0.18f));
        return 14f + (full - 14f) * FTheme.ease(sideT);
    }

    private static String dimLabel(String dim) {
        if (dim.endsWith("the_nether")) return "Nether";
        if (dim.endsWith("the_end")) return "End";
        return "Overworld";
    }

    /** Inregistreaza un click doar pe partea vizibila a unui rand dintr-o lista derulabila. */
    private void hitV(float x, float y, float w, float h, float vTop, float vBot, Runnable run) {
        float y0 = Math.max(y, vTop);
        float y1 = Math.min(y + h, vBot);
        if (y1 - y0 < 1f) return;
        hit((int) x, (int) y0, (int) w, (int) (y1 - y0), run);
    }

    private void pickRow(GpsData.Loc l) {
        long now = System.currentTimeMillis();
        boolean dbl = l.id.equals(lastClickId) && now - lastClickAt < 380L;
        select(l, true);
        lastClickId = l.id;
        lastClickAt = now;
        if (dbl) {
            lastClickAt = 0L;
            if (!GpsNav.isTarget(l.id)) navTo(l);
        }
    }

    private void dragSlider(double mx) {
        if (slider[2] <= 0f) return;
        float t = (float) Math.max(0.0, Math.min(1.0, (mx - slider[0]) / slider[2]));
        float z = (float) Math.exp(Math.log(GpsScreen.ZOOM_MIN) + t * (Math.log(GpsScreen.ZOOM_MAX) - Math.log(GpsScreen.ZOOM_MIN)));
        zoomBy(z / zoom, mapCx, mapCy);
    }

    private void sidebar(GuiGraphics g, Minecraft mc, int mx, int my) {
        float w = sideW();
        float H = height;
        Gfx.rrect(g, 0, 0, w, H, 0, FTheme.alpha(FTheme.BG, 238));
        Gfx.rrect(g, w - 1f, 0, 1f, H, 0, FTheme.LINE);
        zone(0, 0, w, H);
        if (sideT < 0.5f) {
            iconBtn(g, "sb-open", "chev-right", Math.max(0f, w / 2f - 10f), 10f, 20f, false, mx, my, () -> sideOpen = true);
            sbViewH = 0f;
            return;
        }
        float a = Math.max(0f, (sideT - 0.5f) / 0.5f);
        float prevA = Gfx.alpha;
        Gfx.alpha = prevA * a;
        float x = 10f;
        float iw = w - 20f;
        Gfx.rrect(g, x, 12f, 24f, 24f, 8f, FTheme.accent);
        FUi.icon(g, "nav", x + 12f, 24f, 12f, 0xFFFFFFFF);
        tx(g, "FLOWCITY", x + 32f, 22f, 8.4f, FTheme.TEXT);
        tx(g, "GPS", x + 32f, 33f, 6.6f, FTheme.accent);
        iconBtn(g, "sb-close", "chev-left", w - 30f, 14f, 20f, false, mx, my, () -> sideOpen = false);
        float sy = 46f;
        input(g, "q", "Caută…", x, sy, iw, 26f, 40, mx, my);
        hit((int) x, (int) sy, (int) iw, 26, () -> focusField("q", 40));
        String zn = zoneNameAt(mc.player.getX(), mc.player.getZ());
        String zl = zn.isEmpty() ? dimLabel(GpsData.dimOf(mc)) : zn;
        t(g, clip(zl, iw, 6.6f, true), x + 2f, sy + 40f, 6.6f, zn.isEmpty() ? FTheme.FAINT : FTheme.GOLD);

        float footH = 138f;
        float bottom = H - footH;
        Gfx.rrect(g, 0, bottom - 1f, w - 1f, 1f, 0, FTheme.LINE);
        sbFooter(g, x, iw, bottom + 8f, mx, my);

        float top = sy + 48f;
        sbTop = top;
        sbViewH = Math.max(20f, bottom - top - 4f);
        Ui.scissor(0, Math.round(top), Math.round(w - 1f), Math.round(sbViewH));
        float vTop = top;
        float vBot = top + sbViewH;
        float y = top - sbScroll;
        try {
            boolean searching = !text("q").trim().isEmpty();
            y = sbSection(g, "SERVER", serverOpen, () -> serverOpen = !serverOpen, x, y, iw, vTop, vBot, mx, my);
            if (serverOpen) {
                Map<String, List<GpsData.Loc>> by = new LinkedHashMap<>();
                for (GpsData.Loc l : bar) {
                    String gr = l.group == null || l.group.isEmpty() ? "ALTELE" : l.group;
                    by.computeIfAbsent(gr, k -> new ArrayList<>()).add(l);
                }
                if (by.isEmpty()) {
                    t(g, searching ? "Niciun rezultat" : "Nicio locație", x + 4f, y + 11f, 6.4f, FTheme.FAINT);
                    y += 16f;
                }
                List<String> names = new ArrayList<>();
                for (String gn : GpsData.groups) if (by.containsKey(gn)) names.add(gn);
                for (String gn : by.keySet()) if (!names.contains(gn)) names.add(gn);
                for (String gn : names) {
                    List<GpsData.Loc> ls = by.get(gn);
                    boolean open = searching || !closedGroups.contains(gn);
                    y = sbGroup(g, gn, ls, open, x, y, iw, vTop, vBot, mx, my);
                    if (!open) continue;
                    for (GpsData.Loc l : ls) y = sbRow(g, l, x, y, iw, vTop, vBot, mx, my);
                    y += 2f;
                }
            }
            y += 4f;
            y = sbSection(g, "PERSONAL", personalOpen, () -> personalOpen = !personalOpen, x, y, iw, vTop, vBot, mx, my);
            if (personalOpen) {
                List<GpsData.Loc> es = new ArrayList<>();
                for (GpsWps.Wp wp : GpsWps.mine) es.add(pseudoWp(wp));
                for (GpsWps.Wp wp : GpsWps.shared) es.add(pseudoWp(wp));
                if (es.isEmpty()) {
                    t(g, "Niciun marker (Shift + clic dr.)", x + 4f, y + 11f, 6f, FTheme.FAINT);
                    y += 16f;
                }
                for (GpsData.Loc l : es) y = sbRow(g, l, x, y, iw, vTop, vBot, mx, my);
            }
            y += 4f;
            y = sbSection(g, "FAVORITE", favOpen, () -> favOpen = !favOpen, x, y, iw, vTop, vBot, mx, my);
            if (favOpen) {
                List<GpsData.Loc> es = favLocs();
                if (es.isEmpty()) {
                    t(g, "Nicio favorită (tasta F)", x + 4f, y + 11f, 6f, FTheme.FAINT);
                    y += 16f;
                }
                for (GpsData.Loc l : es) y = sbRow(g, l, x, y, iw, vTop, vBot, mx, my);
            }
            y += 4f;
            y = sbSection(g, "RECENTE", recentOpen, () -> recentOpen = !recentOpen, x, y, iw, vTop, vBot, mx, my);
            if (recentOpen) {
                String dim = GpsData.dimOf(mc);
                int n = 0;
                for (GpsPrefs.Hist h : GpsPrefs.history) {
                    if (!h.dim.equals(dim)) continue;
                    y = sbRow(g, pseudoHist(h), x, y, iw, vTop, vBot, mx, my);
                    n++;
                }
                if (n == 0) {
                    t(g, "Nicio destinație recentă", x + 4f, y + 11f, 6f, FTheme.FAINT);
                    y += 16f;
                }
            }
        } finally {
            Ui.endScissor();
        }
        sbContentH = y + sbScroll - top + 4f;
        sbScroll = Math.max(0f, Math.min(Math.max(0f, sbContentH - sbViewH), sbScroll));
        if (sbContentH > sbViewH) {
            float bh = Math.max(14f, sbViewH * sbViewH / sbContentH);
            float by = top + (sbViewH - bh) * (sbScroll / Math.max(1f, sbContentH - sbViewH));
            Gfx.rrect(g, w - 4f, by, 2f, bh, 1f, FTheme.alpha(0xFFFFFF, 50));
        }
        Gfx.alpha = prevA;
    }

    private float sbSection(GuiGraphics g, String title, boolean open, Runnable toggle, float x, float y, float w,
                            float vTop, float vBot, int mx, int my) {
        float h = 20f;
        boolean vis = y >= vTop - 2f && y + h <= vBot + 2f;
        boolean hov = vis && inr(mx, my, x, y, w, h);
        FTheme.caption(g, title, x + 2f, y + 14f, hov ? FTheme.GOLD : FTheme.accent);
        FUi.icon(g, open ? "chev-down" : "chev-right", x + w - 8f, y + 10f, 7f, hov ? FTheme.TEXT : FTheme.MUTED);
        if (vis) hitV(x, y, w, h, vTop, vBot, toggle);
        return y + h;
    }

    private float sbGroup(GuiGraphics g, String grp, List<GpsData.Loc> ls, boolean open, float x, float y, float w,
                          float vTop, float vBot, int mx, int my) {
        float h = 17f;
        boolean vis = y >= vTop - 2f && y + h <= vBot + 2f;
        boolean hov = vis && inr(mx, my, x, y, w, h);
        int gc = GpsIcons.groupColor(grp, ls.isEmpty() ? 0xFF8A93A2 : 0xFF000000 | ls.get(0).color);
        Gfx.rrect(g, x + 3f, y + h / 2f - 2.5f, 5f, 5f, 1.5f, gc);
        t(g, clip((open ? "" : "▸ ") + grp, w - 34f, 6.2f, true), x + 13f, y + 11.5f, 6.2f, hov ? FTheme.TEXT : FTheme.MUTED);
        tr(g, String.valueOf(ls.size()), x + w - 4f, y + 11.5f, 6f, FTheme.FAINT);
        if (vis) {
            hitV(x, y, w, h, vTop, vBot, () -> {
                if (!closedGroups.remove(grp)) closedGroups.add(grp);
            });
        }
        return y + h;
    }

    private float sbRow(GuiGraphics g, GpsData.Loc l, float x, float y, float w, float vTop, float vBot, int mx, int my) {
        float h = 22f;
        float next = y + h + 2f;
        if (y + h < vTop || y > vBot) return next;
        boolean inView = my >= vTop && my < vBot;
        boolean hov = inView && inr(mx, my, x, y, w, h);
        boolean sel = selected != null && selected.id.equals(l.id);
        boolean tgt = GpsNav.isTarget(l.id);
        float ht = FUi.hot("sb" + l.id, hov);
        Gfx.rrect(g, x, y, w, h, 6f, sel ? FTheme.alpha(FTheme.accent, 50) : FTheme.mix(FTheme.alpha(0xFFFFFF, 6), FTheme.alpha(0xFFFFFF, 22), ht));
        Gfx.rrect(g, x, y + 4f, 2.5f, h - 8f, 1.2f, l.color);
        GpsIcons.listIcon(g, l.icon, x + 15f, y + h / 2f, 12f, l.color, 1f);
        tx(g, clip(l.name, w - 40f - (tgt ? 8f : 0f), 6.8f, true), x + 26f, y + 14.5f, 6.8f, sel ? 0xFFFFFFFF : FTheme.TEXT);
        if (tgt) Gfx.disc(g, x + w - 8f, y + h / 2f, 2.4f, FTheme.accent);
        hitV(x, y, w, h, vTop, vBot, () -> pickRow(l));
        return next;
    }

    private void sbFooter(GuiGraphics g, float x, float w, float y, int mx, int my) {
        FTheme.caption(g, "SETĂRI HARTĂ", x + 2f, y + 6f, FTheme.FAINT);
        float ry = y + 14f;
        iconBtn(g, "sb-zo", "minus", x, ry, 22f, false, mx, my, () -> zoomBy(1f / 1.25f, mapCx, mapCy));
        iconBtn(g, "sb-zi", "plus", x + w - 22f, ry, 22f, false, mx, my, () -> zoomBy(1.25f, mapCx, mapCy));
        slider[0] = x + 30f;
        slider[1] = ry + 4f;
        slider[2] = w - 60f;
        slider[3] = 14f;
        float tt = (float) ((Math.log(zoom) - Math.log(GpsScreen.ZOOM_MIN)) / (Math.log(GpsScreen.ZOOM_MAX) - Math.log(GpsScreen.ZOOM_MIN)));
        tt = Math.max(0f, Math.min(1f, tt));
        float ty = slider[1] + 5.5f;
        Gfx.rrect(g, slider[0], ty, slider[2], 3f, 1.5f, FTheme.LINE);
        Gfx.rrect(g, slider[0], ty, slider[2] * tt, 3f, 1.5f, FTheme.accent);
        boolean hs = inr(mx, my, slider[0] - 4f, slider[1] - 3f, slider[2] + 8f, slider[3] + 6f);
        Gfx.disc(g, slider[0] + slider[2] * tt, ty + 1.5f, hs || sliderDrag ? 6f : 5f, 0xFFFFFFFF);
        hit((int) (slider[0] - 4f), (int) (slider[1] - 3f), (int) (slider[2] + 8f), (int) (slider[3] + 6f), () -> {
            sliderDrag = true;
            dragSlider(mx);
        });
        tc(g, String.format(java.util.Locale.ROOT, "%.2fx", zoom), x + w / 2f, ry + 36f, 6.2f, FTheme.MUTED);
        float cx = x;
        float cy = ry + 44f;
        boolean zonesOn = GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault;
        String[] ids = {"sf-z", "sf-g", "sf-m", "sf-n"};
        String[] lb = {"Zone", "Grilă", "Minimap", "GPS"};
        boolean[] on = {zonesOn, GpsPrefs.grid, MiniMapSettings.enabled, GpsNav.active};
        Runnable[] act = {
            () -> {
                GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
                GpsPrefs.save();
            },
            () -> {
                GpsPrefs.grid = !GpsPrefs.grid;
                GpsPrefs.save();
            },
            () -> {
                MiniMapSettings.enabled = !MiniMapSettings.enabled;
                MiniMapSettings.save();
            },
            () -> {
                if (GpsNav.active) {
                    GpsNav.clear();
                    say("Navigare anulată");
                } else if (selected != null) {
                    navTo(selected);
                } else {
                    say("Alege întâi o destinație.");
                }
            }
        };
        for (int i = 0; i < 4; i++) {
            float cw = FUi.chipWidth(lb[i], 20f, false);
            if (cx + cw > x + w) {
                cx = x;
                cy += 25f;
            }
            cx += chipAt(g, ids[i], lb[i], cx, cy, 20f, on[i], mx, my, act[i]);
        }
    }

    // ------------------------------------------------------------------ banda de sus, butoane peste harta

    private void topBanner(GuiGraphics g, Minecraft mc) {
        float y = 14f;
        float cxm = mapCx;
        if (GpsPrefs.showCoords) {
            String co = "X " + Math.round(mc.player.getX()) + "   Y " + Math.round(mc.player.getY()) + "   Z " + Math.round(mc.player.getZ());
            float w = Gfx.width(co, 7.4f, true) + 30f;
            float x = cxm - w / 2f;
            FTheme.glass(g, x, y, w, 26f, FTheme.R_SM);
            zone(x, y, w, 26f);
            tc(g, co, cxm, y + 17f, 7.4f, FTheme.TEXT);
            y += 32f;
        }
        if (!GpsNav.active) return;
        double d = GpsNav.travelDistance(mc);
        String line = "GPS: " + GpsNav.name.toUpperCase(java.util.Locale.ROOT);
        if (d >= 0) line += "  ·  " + GpsNav.fmtDist(d);
        RoadRouteProvider.Step nx = RoadRouteProvider.I.next();
        if (nx != null && nx.turn != 9 && d >= 0) line += "  ·  " + nx.text();
        if (!GpsNav.route.roads()) line += "  ·  linie dreaptă";
        float maxW = Math.max(120f, width - sideW() - 230f);
        float w = Math.min(maxW, Gfx.width(line, 7.2f, true) + 34f);
        float x = cxm - w / 2f;
        FTheme.glass(g, x, y, w, 28f, FTheme.R_SM);
        zone(x, y, w, 28f);
        Gfx.rrect(g, x + 8f, y + 7f, 3f, 14f, 1.5f, GpsNav.color);
        tx(g, clip(line, w - 34f, 7.2f, true), x + 18f, y + 18.5f, 7.2f, FTheme.TEXT);
    }

    private void mapButtons(GuiGraphics g, Minecraft mc, int mx, int my) {
        float bw = 92f;
        float bh = 26f;
        float x = width - 14f - bw;
        float y = 14f;
        zone(x - 2f, 12f, bw + 4f, 4 * bh + 3 * 6f + 4f);
        btn(g, "mb-c", "Centru", "target", x, y, bw, bh, FUi.SOFT, true, mx, my, this::centerOnPlayer);
        y += bh + 6f;
        btn(g, "mb-l", "Straturi", "layers", x, y, bw, bh, layersOpen ? FUi.PRIMARY : FUi.SOFT, true, mx, my, () -> layersOpen = !layersOpen);
        y += bh + 6f;
        btn(g, "mb-m", "Meniu", "list", x, y, bw, bh, FUi.SOFT, true, mx, my, () -> {
            menuOpen = true;
            layersOpen = false;
        });
        y += bh + 6f;
        btn(g, "mb-a", "Tot", "expand", x, y, bw, bh, FUi.SOFT, true, mx, my, this::fitAll);
        float by = height - 14f - bh;
        boolean zonesOn = GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault;
        zone(x - 2f, by - 2f, bw + 4f, bh + 4f);
        btn(g, "mb-z", "Zone: " + (zonesOn ? "ON" : "OFF"), "shield", x, by, bw, bh, zonesOn ? FUi.PRIMARY : FUi.SOFT, true, mx, my, () -> {
            GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
            GpsPrefs.save();
        });
        if (GpsData.admin) {
            by -= bh + 6f;
            zone(x - 2f, by - 2f, bw + 4f, bh + 4f);
            btn(g, "mb-e", "Admin edit", "pencil", x, by, bw, bh, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new MapEditorScreen(camX, camZ, zoom)));
        }
        if (GpsNav.active) {
            float cw = 124f;
            float cx = sideW() + 14f;
            float cy = height - 14f - 30f;
            zone(cx - 2f, cy - 2f, cw + 4f, 34f);
            btn(g, "mb-x", "Anulare GPS", "close", cx, cy, cw, 30f, FUi.DANGER, true, mx, my, () -> {
                GpsNav.clear();
                say("Navigare anulată");
            });
        }
    }

    private void popovers(GuiGraphics g, int mx, int my) {
        if (!layersOpen) return;
        float w = 250f;
        float x = Math.max(sideW() + 8f, width - 14f - 92f - 8f - w);
        int n = GpsScreen.LAYERS.length;
        float h = 40f + n * 26f;
        float y = 14f + 26f + 6f;
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        FTheme.caption(g, "STRATURI HARTĂ", x + 16, y + 24, FTheme.FAINT);
        for (int i = 0; i < n; i++) {
            final String id = GpsScreen.LAYERS[i][0];
            float yy = y + 36f + i * 26f;
            t(g, GpsScreen.LAYERS[i][1], x + 16, yy + 13, 7.4f, FTheme.TEXT);
            FUi.toggle(g, "ly" + id, x + w - 16 - 34, yy + 1, GpsPrefs.layerOn(id), mx, my);
            hit((int) (x + w - 54), (int) yy, 40, 22, () -> {
                GpsPrefs.toggleLayer(id);
                GpsPrefs.save();
                dirty = true;
            });
        }
    }

    // ------------------------------------------------------------------ sertarul MENIU (Acasă / Locații / Favorite / Rute recente / Setări)

    private boolean menuOpen;
    private float menuT;
    private int mpage;
    private final float[] mscroll = new float[5];
    private float mContentH;
    private float mvTop;
    private float mvBot;
    private float mvH;
    private static final String[] M_NAME = {"Acasă", "Locații", "Favorite", "Rute recente", "Setări"};
    private static final String[] M_ICON = {"home", "pin", "star-line", "route", "gear"};
    private static final String[] M_SUB = {
        "Privire de ansamblu asupra navigației tale",
        "Toate punctele de interes de pe server",
        "Locurile pe care le-ai salvat",
        "Waypoint-urile tale și ultimele destinații",
        "Personalizează harta, navigarea și minimapul"
    };

    private float railW() {
        return Math.max(120f, Math.min(168f, width * 0.17f));
    }

    private float drawerW() {
        return railW() + Math.max(230f, Math.min(430f, width - railW() - 30f));
    }

    private void drawer(GuiGraphics g, Minecraft mc, int mx, int my) {
        if (menuT < 0.02f) return;
        float e = FTheme.ease(menuT);
        float prevA = Gfx.alpha;
        Gfx.alpha = prevA * e;
        Gfx.rrect(g, 0, 0, width, height, 0, FTheme.alpha(0x05070B, (int) (190 * e)));
        float rw = railW();
        float total = drawerW();
        float cw = total - rw;
        zone(0, 0, total, height);

        // bara de pagini
        Gfx.rrect(g, 0, 0, rw, height, 0, FTheme.BG2);
        Gfx.rrect(g, rw - 1f, 0, 1f, height, 0, FTheme.LINE);
        Gfx.rrect(g, 14f, 16f, 22f, 22f, 7f, FTheme.accent);
        FUi.icon(g, "nav", 25f, 27f, 11f, 0xFFFFFFFF);
        tx(g, "FLOWCITY", 44f, 25f, 8.4f, FTheme.TEXT);
        tx(g, "GPS", 44f, 35f, 6.6f, FTheme.accent);
        float y = 54f;
        for (int i = 0; i < M_NAME.length; i++) {
            final int pi = i;
            boolean act = mpage == i;
            boolean hov = inr(mx, my, 6f, y, rw - 12f, 32f);
            float ht = FUi.hot("mr" + i, hov);
            if (act) {
                Gfx.rrect(g, 6f, y, rw - 12f, 32f, 8f, FTheme.alpha(FTheme.accent, 44));
                Gfx.rrect(g, 6f, y + 8f, 2.5f, 16f, 1.2f, FTheme.accent);
            } else if (ht > 0.01f) {
                Gfx.rrect(g, 6f, y, rw - 12f, 32f, 8f, FTheme.alpha(0xFFFFFF, (int) (18 * ht)));
            }
            FUi.icon(g, M_ICON[i], 22f, y + 16f, 12f, act ? FTheme.accent : FTheme.mix(FTheme.MUTED, FTheme.TEXT, ht));
            tx(g, M_NAME[i], 38f, y + 19f, 7.8f, act ? FTheme.TEXT : FTheme.mix(FTheme.MUTED, FTheme.TEXT, ht));
            if (i == 2 && !GpsPrefs.fav.isEmpty()) tr(g, String.valueOf(GpsPrefs.fav.size()), rw - 16f, y + 19f, 6.6f, FTheme.MUTED);
            hit(6, (int) y, (int) (rw - 12f), 32, () -> {
                mpage = pi;
                if (pi == 1) catFilter = "";
            });
            y += 34f;
        }
        float by = height - 12f - 26f;
        if (GpsData.admin) {
            btn(g, "mr-ed", "Editor hartă", "pencil", 8f, by, rw - 16f, 24f, FUi.SOFT, true, mx, my,
                () -> mc.setScreen(new MapEditorScreen(camX, camZ, zoom)));
            by -= 28f;
        }
        btn(g, "mr-cl", "GPS clasic", "list", 8f, by, rw - 16f, 24f, FUi.SOFT, true, mx, my, () -> mc.setScreen(new GpsScreen()));
        by -= 28f;
        btn(g, "mr-wm", "World Map", "compass", 8f, by, rw - 16f, 24f, FUi.SOFT, true, mx, my, () -> mc.setScreen(new WorldMapScreen()));
        by -= 28f;
        btn(g, "mr-fs", "Setări FlowCity", "gear", 8f, by, rw - 16f, 24f, FUi.SOFT, true, mx, my,
            () -> mc.setScreen(new ro.solarstudios.flowcity.client.ui.FlowSettingsScreen(this)));
        by -= 28f;
        btn(g, "mr-mm", "Minimap", "layers", 8f, by, rw - 16f, 24f, FUi.SOFT, true, mx, my, () -> mc.setScreen(new MiniMapSettingsScreen()));

        // pagina
        Gfx.rrect(g, rw, 0, cw, height, 0, FTheme.BG);
        Gfx.rrect(g, total - 1f, 0, 1f, height, 0, FTheme.LINE);
        float headH = 52f;
        mvTop = headH;
        mvBot = height;
        mvH = height - headH;
        float x = rw + 16f;
        float w = cw - 32f - 6f;
        Ui.scissor(Math.round(rw), Math.round(headH), Math.round(cw - 1f), Math.round(mvH));
        float y0 = headH + 12f - mscroll[mpage];
        float yEnd;
        try {
            switch (mpage) {
                case 1:
                    yEnd = pageLocations(g, x, y0, w, mx, my);
                    break;
                case 2:
                    yEnd = pageFavorites(g, x, y0, w, mx, my);
                    break;
                case 3:
                    yEnd = pageRoutes(g, mc, x, y0, w, mx, my);
                    break;
                case 4:
                    yEnd = pageSettings(g, mc, x, y0, w, mx, my);
                    break;
                default:
                    yEnd = pageHome(g, mc, x, y0, w, mx, my);
                    break;
            }
        } finally {
            Ui.endScissor();
        }
        mContentH = yEnd + mscroll[mpage] - headH + 12f;
        mscroll[mpage] = Math.max(0f, Math.min(Math.max(0f, mContentH - mvH), mscroll[mpage]));
        if (mContentH > mvH) {
            float bh = Math.max(20f, mvH * mvH / mContentH);
            float bt = headH + (mvH - bh) * (mscroll[mpage] / Math.max(1f, mContentH - mvH));
            Gfx.rrect(g, total - 5f, bt, 2.5f, bh, 1.2f, FTheme.alpha(0xFFFFFF, 50));
        }
        // antet
        Gfx.rrect(g, rw, 0, cw - 1f, headH, 0, FTheme.alpha(FTheme.BG, 244));
        Gfx.rrect(g, rw, headH - 1f, cw - 1f, 1f, 0, FTheme.LINE);
        hit((int) rw, 0, (int) cw, (int) headH, () -> { });
        tx(g, M_NAME[mpage], x, 25f, 12.5f, FTheme.TEXT);
        t(g, clip(M_SUB[mpage], cw - 90f, 6.6f, false), x + 1f, 40f, 6.6f, FTheme.MUTED);
        iconBtn(g, "mr-x", "close", total - 40f, 14f, 24f, false, mx, my, () -> menuOpen = false);
        Gfx.alpha = prevA;
    }

    private boolean vis(float y, float h) {
        return y + h >= mvTop && y <= mvBot;
    }

    private float cap(GuiGraphics g, String text, float x, float y) {
        if (vis(y, 16f)) FTheme.caption(g, text, x, y + 10f, FTheme.FAINT);
        return y + 20f;
    }

    private float pgRow(GuiGraphics g, String id, GpsData.Loc l, float x, float y, float w, int mx, int my) {
        float h = 44f;
        if (!vis(y, h)) return y + h + 4f;
        boolean hov = my > mvTop && inr(mx, my, x, y, w, h);
        boolean sel = selected != null && selected.id.equals(l.id);
        float ht = FUi.hot(id, hov);
        FTheme.panel(g, x, y, w, h, 10f, sel ? FTheme.alpha(FTheme.accent, 36) : FTheme.mix(FTheme.BG2, 0xFF1B2333, ht), sel ? FTheme.accent : FTheme.LINE);
        tile(g, l, x + 8f, y + 8f, 28f);
        String d = distText(l.x, l.z);
        float right = canFav(l) ? 82f : 50f;
        tx(g, clip(l.name, w - 52f - right, 7.8f, true), x + 46f, y + 19f, 7.8f, FTheme.TEXT);
        t(g, clip(l.catName + (d.isEmpty() ? "" : "  ·  " + d), w - 52f - right, 6.2f, false), x + 46f, y + 32f, 6.2f, FTheme.MUTED);
        hitV(x, y, w, h, mvTop, mvBot, () -> {
            select(l, true);
            menuOpen = false;
        });
        float bx = x + w - 32f;
        boolean target = GpsNav.isTarget(l.id);
        boolean hn = my > mvTop && inr(mx, my, bx, y + 11f, 22f, 22f);
        float nt = FUi.hot(id + "n", hn);
        Gfx.rrect(g, bx, y + 11f, 22f, 22f, 11f, target ? FTheme.DANGER : FTheme.mix(FTheme.alpha(FTheme.accent, 70), FTheme.accent, nt));
        FUi.icon(g, target ? "close" : "nav", bx + 11f, y + 22f, 11f, 0xFFFFFFFF);
        hitV(bx, y + 11f, 22f, 22f, mvTop, mvBot, () -> navTo(l));
        if (canFav(l)) {
            float fx = bx - 28f;
            boolean fav = GpsPrefs.fav.contains(l.id);
            FUi.icon(g, fav ? "star" : "star-line", fx + 11f, y + 22f, 11f, fav ? FTheme.GOLD : FTheme.FAINT);
            hitV(fx, y + 11f, 22f, 22f, mvTop, mvBot, () -> toggleFav(l));
        }
        return y + h + 4f;
    }

    private float wpRow(GuiGraphics g, GpsWps.Wp wp, float x, float y, float w, int mx, int my) {
        GpsData.Loc l = pseudoWp(wp);
        float h = 44f;
        if (!vis(y, h)) return y + h + 4f;
        boolean hov = my > mvTop && inr(mx, my, x, y, w, h);
        boolean sel = selected != null && selected.id.equals(l.id);
        float ht = FUi.hot("wr" + wp.id, hov);
        FTheme.panel(g, x, y, w, h, 10f, sel ? FTheme.alpha(FTheme.accent, 36) : FTheme.mix(FTheme.BG2, 0xFF1B2333, ht), sel ? FTheme.accent : FTheme.LINE);
        tile(g, l, x + 8f, y + 8f, 28f);
        String d = distText(l.x, l.z);
        boolean canEdit = !wp.shared || GpsData.admin;
        float right = canEdit ? 108f : 44f;
        tx(g, clip(wp.name, w - 52f - right, 7.8f, true), x + 46f, y + 19f, 7.8f, FTheme.TEXT);
        t(g, clip(Math.round(wp.x) + ", " + Math.round(wp.z) + (d.isEmpty() ? "" : "  ·  " + d), w - 52f - right, 6.2f, false), x + 46f, y + 32f, 6.2f, FTheme.MUTED);
        hitV(x, y, w, h, mvTop, mvBot, () -> {
            select(l, true);
            menuOpen = false;
        });
        float bx = x + w - 32f;
        boolean target = GpsNav.isTarget(l.id);
        Gfx.rrect(g, bx, y + 11f, 22f, 22f, 11f, target ? FTheme.DANGER : FTheme.accent);
        FUi.icon(g, target ? "close" : "nav", bx + 11f, y + 22f, 11f, 0xFFFFFFFF);
        hitV(bx, y + 11f, 22f, 22f, mvTop, mvBot, () -> navTo(l));
        if (canEdit) {
            float ex = bx - 28f;
            FUi.icon(g, "pencil", ex + 11f, y + 22f, 11f, FTheme.MUTED);
            hitV(ex, y + 11f, 22f, 22f, mvTop, mvBot, () -> openWpEdit(wp));
            float dx = ex - 26f;
            FUi.icon(g, "trash", dx + 11f, y + 22f, 11f, FTheme.DANGER);
            hitV(dx, y + 11f, 22f, 22f, mvTop, mvBot, () -> {
                GpsWps.delete(wp);
                if (selected != null && selected.id.equals(l.id)) selected = null;
                say("Waypoint șters");
            });
        }
        return y + h + 4f;
    }

    private float emptyNote(GuiGraphics g, String msg, float x, float y, float w) {
        if (vis(y, 20f)) t(g, clip(msg, w, 7f, false), x + 2f, y + 14f, 7f, FTheme.FAINT);
        return y + 26f;
    }

    private float pageHome(GuiGraphics g, Minecraft mc, float x, float y, float w, int mx, int my) {
        y = cap(g, "NAVIGARE", x, y);
        float ch = 72f;
        if (vis(y, ch)) {
            card(g, x, y, w, ch);
            if (GpsNav.active) {
                Gfx.rrect(g, x + 12f, y + 14f, 3f, 28f, 1.5f, GpsNav.color);
                tx(g, clip(GpsNav.name, w - 40f, 9f, true), x + 24f, y + 26f, 9f, FTheme.TEXT);
                double d = GpsNav.distance(mc);
                String sub = d < 0 ? "Altă dimensiune" : GpsNav.fmtDist(d) + "  ·  " + GpsNav.fmtEta(GpsNav.etaSeconds(mc));
                t(g, clip(sub, w - 40f, 7f, false), x + 24f, y + 40f, 7f, FTheme.MUTED);
                btn(g, "mh-v", "Vezi pe hartă", "target", x + 12f, y + 46f, (w - 32f) / 2f, 20f, FUi.SOFT, true, mx, my, () -> {
                    tgtX = GpsNav.x;
                    tgtZ = GpsNav.z;
                    anim = true;
                    menuOpen = false;
                });
                btn(g, "mh-x", "Anulează", "close", x + 20f + (w - 32f) / 2f, y + 46f, (w - 32f) / 2f, 20f, FUi.DANGER, true, mx, my, () -> {
                    GpsNav.clear();
                    say("Navigare anulată");
                });
            } else {
                tx(g, "Nicio destinație activă", x + 16f, y + 30f, 8.6f, FTheme.TEXT);
                t(g, "Alege un loc din Locații sau de pe hartă.", x + 16f, y + 46f, 7f, FTheme.MUTED);
            }
        }
        y += ch + 10f;
        y = cap(g, "POZIȚIA TA", x, y);
        ch = 76f;
        if (vis(y, ch)) {
            card(g, x, y, w, ch);
            String zn = zoneNameAt(mc.player.getX(), mc.player.getZ());
            tx(g, "X " + Math.round(mc.player.getX()) + "   Y " + Math.round(mc.player.getY()) + "   Z " + Math.round(mc.player.getZ()), x + 16f, y + 24f, 8.8f, FTheme.accent);
            t(g, zn.isEmpty() ? dimLabel(GpsData.dimOf(mc)) : zn, x + 16f, y + 38f, 7f, FTheme.MUTED);
            float bw = (w - 32f - 12f) / 3f;
            btn(g, "mh-w", "Waypoint", "plus", x + 16f, y + 46f, bw, 22f, FUi.PRIMARY, true, mx, my, () -> {
                menuOpen = false;
                openWpAdd(mc.player.getX(), mc.player.getZ());
            });
            btn(g, "mh-c", "Centrează", "target", x + 22f + bw, y + 46f, bw, 22f, FUi.SOFT, true, mx, my, () -> {
                centerOnPlayer();
                menuOpen = false;
            });
            btn(g, "mh-mm", "Minimap", "layers", x + 28f + 2 * bw, y + 46f, bw, 22f, FUi.SOFT, true, mx, my,
                () -> mc.setScreen(new MiniMapSettingsScreen()));
        }
        y += ch + 10f;
        y = cap(g, "FAVORITE", x, y);
        List<GpsData.Loc> fav = favLocs();
        if (fav.isEmpty()) y = emptyNote(g, "Nicio favorită. Apasă ☆ pe o locație.", x, y, w);
        for (int i = 0; i < fav.size() && i < 4; i++) y = pgRow(g, "hf" + i, fav.get(i), x, y, w, mx, my);
        y += 6f;
        y = cap(g, "DESTINAȚII RECENTE", x, y);
        String dim = GpsData.dimOf(mc);
        int n = 0;
        for (GpsPrefs.Hist h : GpsPrefs.history) {
            if (!h.dim.equals(dim) || n >= 4) continue;
            y = pgRow(g, "hh" + n, pseudoHist(h), x, y, w, mx, my);
            n++;
        }
        if (n == 0) y = emptyNote(g, "Încă nu ai navigat nicăieri.", x, y, w);
        return y;
    }

    private float pageLocations(GuiGraphics g, float x, float y, float w, int mx, int my) {
        Map<GpsData.Cat, Integer> counts = catCounts();
        List<GpsData.Cat> cats = new ArrayList<>(counts.keySet());
        boolean known = catFilter.isEmpty();
        for (GpsData.Cat c : cats) if (c.id.equals(catFilter)) known = true;
        if (!known) catFilter = "";
        float ch = 22f;
        float cx = x;
        float cy = y;
        List<String[]> chips = new ArrayList<>();
        chips.add(new String[] {"", "Toate"});
        for (GpsData.Cat c : cats) chips.add(new String[] {c.id, c.name + " " + counts.get(c)});
        for (String[] c : chips) {
            float cw = FUi.chipWidth(c[1], ch, false);
            if (cx + cw > x + w && cx > x) {
                cx = x;
                cy += ch + 5f;
            }
            final String id = c[0];
            if (vis(cy, ch)) {
                cx += chipAt(g, "lc" + id, c[1], cx, cy, ch, catFilter.equals(id), mx, my, () -> catFilter = id);
            } else {
                cx += cw + 5f;
            }
        }
        y = cy + ch + 12f;
        int n = 0;
        for (GpsData.Loc l : bar) {
            if (!catFilter.isEmpty() && !l.cat.equals(catFilter)) continue;
            y = pgRow(g, "lr" + n, l, x, y, w, mx, my);
            n++;
        }
        if (n == 0) y = emptyNote(g, "Nicio locație în această categorie.", x, y, w);
        return y;
    }

    private float pageFavorites(GuiGraphics g, float x, float y, float w, int mx, int my) {
        List<GpsData.Loc> fav = favLocs();
        if (fav.isEmpty()) return emptyNote(g, "Nicio favorită încă. Apasă ☆ pe o locație ca s-o salvezi aici.", x, y, w);
        for (int i = 0; i < fav.size(); i++) y = pgRow(g, "fv" + i, fav.get(i), x, y, w, mx, my);
        return y;
    }

    private float pageRoutes(GuiGraphics g, Minecraft mc, float x, float y, float w, int mx, int my) {
        if (vis(y, 28f)) {
            btn(g, "rt-add", "Waypoint la poziția mea", "plus", x, y, Math.min(w, 220f), 26f, FUi.PRIMARY, true, mx, my, () -> {
                menuOpen = false;
                openWpAdd(mc.player.getX(), mc.player.getZ());
            });
        }
        y += 36f;
        y = cap(g, "WAYPOINT-URILE TALE  " + GpsWps.mine.size() + " / " + GpsWps.max, x, y);
        if (GpsWps.mine.isEmpty()) y = emptyNote(g, "Niciun waypoint. Shift + clic dreapta pe hartă.", x, y, w);
        for (GpsWps.Wp wp : GpsWps.mine) y = wpRow(g, wp, x, y, w, mx, my);
        if (!GpsWps.shared.isEmpty()) {
            y += 6f;
            y = cap(g, "PARTAJATE DE SERVER", x, y);
            for (GpsWps.Wp wp : GpsWps.shared) y = wpRow(g, wp, x, y, w, mx, my);
        }
        y += 6f;
        y = cap(g, "DESTINAȚII RECENTE", x, y);
        String dim = GpsData.dimOf(mc);
        int n = 0;
        for (GpsPrefs.Hist h : GpsPrefs.history) {
            if (!h.dim.equals(dim)) continue;
            y = pgRow(g, "rh" + n, pseudoHist(h), x, y, w, mx, my);
            n++;
        }
        if (n == 0) y = emptyNote(g, "Încă nu ai navigat nicăieri.", x, y, w);
        return y;
    }

    // ---- setari

    private float toggleRow(GuiGraphics g, String id, String title, String sub, boolean on, float x, float y, float w, int mx, int my, Runnable run) {
        float h = 40f;
        if (vis(y, h)) {
            card(g, x, y, w, h);
            tx(g, clip(title, w - 80f, 7.8f, true), x + 14f, y + 17f, 7.8f, FTheme.TEXT);
            t(g, clip(sub, w - 80f, 6.2f, false), x + 14f, y + 30f, 6.2f, FTheme.MUTED);
            FUi.toggle(g, "tg" + id, x + w - 14f - 34f, y + 9f, on, mx, my);
            hitV(x, y, w, h, mvTop, mvBot, run);
        }
        return y + h + 5f;
    }

    private float stepRow(GuiGraphics g, String id, String title, String value, float x, float y, float w, int mx, int my, Runnable dec, Runnable inc) {
        float h = 40f;
        if (vis(y, h)) {
            card(g, x, y, w, h);
            tx(g, clip(title, w - 150f, 7.8f, true), x + 14f, y + 24f, 7.8f, FTheme.TEXT);
            iconBtn(g, "st" + id + "m", "minus", x + w - 112f, y + 8f, 24f, false, mx, my, dec);
            tc(g, value, x + w - 66f, y + 24f, 7.4f, FTheme.TEXT);
            iconBtn(g, "st" + id + "p", "plus", x + w - 38f, y + 8f, 24f, false, mx, my, inc);
        }
        return y + h + 5f;
    }

    private float swatchRow(GuiGraphics g, String id, String title, String sub, int[] cols, int sel, float x, float y, float w, int mx, int my,
                            java.util.function.IntConsumer pick) {
        float h = 44f;
        if (vis(y, h)) {
            card(g, x, y, w, h);
            tx(g, title, x + 14f, y + 19f, 7.8f, FTheme.TEXT);
            t(g, sub, x + 14f, y + 32f, 6.2f, FTheme.MUTED);
            float bs = 18f;
            float bx = x + w - 14f - cols.length * (bs + 7f) + 7f;
            for (int i = 0; i < cols.length; i++) {
                final int idx = i;
                float cx = bx + i * (bs + 7f) + bs / 2f;
                float cy = y + h / 2f;
                if (i == sel) Gfx.ring(g, cx, cy, bs / 2f + 2f, bs / 2f + 3.6f, cols[i], cols[i]);
                Gfx.disc(g, cx, cy, bs / 2f, cols[i]);
                hitV(cx - bs / 2f - 2f, cy - bs / 2f - 2f, bs + 4f, bs + 4f, mvTop, mvBot, () -> pick.accept(idx));
            }
        }
        return y + h + 5f;
    }

    private float pageSettings(GuiGraphics g, Minecraft mc, float x, float y, float w, int mx, int my) {
        y = cap(g, "ASPECT", x, y);
        y = swatchRow(g, "ac", "Culoare de accent", "Folosită în toată harta", GpsPrefs.ACCENTS, GpsPrefs.accentIdx, x, y, w, mx, my, i -> {
            GpsPrefs.accentIdx = i;
            GpsPrefs.save();
        });
        y = swatchRow(g, "rc", "Culoare traseu", GpsPrefs.ROUTE_NAMES[GpsPrefs.routeIdx], GpsPrefs.ROUTE_COLORS, GpsPrefs.routeIdx, x, y, w, mx, my, i -> {
            GpsPrefs.routeIdx = i;
            GpsPrefs.save();
        });
        y += 6f;
        y = cap(g, "HARTĂ", x, y);
        y = toggleRow(g, "z", "Zone RP pe hartă", "Zonele legale și ilegale, colorate",
            GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault, x, y, w, mx, my, () -> {
                GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
                GpsPrefs.save();
            });
        y = toggleRow(g, "g", "Grilă de coordonate", "Linii ajutătoare peste hartă", GpsPrefs.grid, x, y, w, mx, my, () -> {
            GpsPrefs.grid = !GpsPrefs.grid;
            GpsPrefs.save();
        });
        y = toggleRow(g, "wp", "Waypoint-uri pe hartă", "Punctele tale și cele ale serverului", GpsPrefs.layerOn("waypoints"), x, y, w, mx, my, () -> {
            GpsPrefs.toggleLayer("waypoints");
            GpsPrefs.save();
        });
        y = toggleRow(g, "co", "Afișează coordonatele", "În banda de sus a hărții", GpsPrefs.showCoords, x, y, w, mx, my, () -> {
            GpsPrefs.showCoords = !GpsPrefs.showCoords;
            GpsPrefs.save();
        });
        y = toggleRow(g, "di", "Afișează distanțele", "Pe carduri și în liste", GpsPrefs.showDist, x, y, w, mx, my, () -> {
            GpsPrefs.showDist = !GpsPrefs.showDist;
            GpsPrefs.save();
        });
        final float z0 = GpsPrefs.zoom > 0f ? GpsPrefs.zoom : (float) GpsData.defaultZoom;
        y = stepRow(g, "zm", "Zoom implicit", String.format(java.util.Locale.ROOT, "%.1fx", z0), x, y, w, mx, my,
            () -> setDefaultZoom(z0 / 1.2f), () -> setDefaultZoom(z0 * 1.2f));
        y += 6f;
        y = cap(g, "NAVIGARE", x, y);
        y = toggleRow(g, "hud", "Săgeata GPS pe ecran", "Indicatorul care te ghidează în timpul jocului", GpsPrefs.hudOn, x, y, w, mx, my, () -> {
            GpsPrefs.hudOn = !GpsPrefs.hudOn;
            GpsPrefs.save();
        });
        y = toggleRow(g, "no", "Notificare la sosire", "Mesaj când ajungi la destinație", GpsPrefs.notify, x, y, w, mx, my, () -> {
            GpsPrefs.notify = !GpsPrefs.notify;
            GpsPrefs.save();
        });
        y = toggleRow(g, "sn", "Sunete la viraje", "Anunț scurt înainte de fiecare viraj", GpsPrefs.navSound, x, y, w, mx, my, () -> {
            GpsPrefs.navSound = !GpsPrefs.navSound;
            GpsPrefs.save();
        });
        y = toggleRow(g, "ps", "Sunet la alegerea destinației", "Un clic scurt la confirmare", GpsPrefs.pickSound, x, y, w, mx, my, () -> {
            GpsPrefs.pickSound = !GpsPrefs.pickSound;
            GpsPrefs.save();
        });
        y = toggleRow(g, "kl", "Păstrează ultima destinație", "Rămâne activă și după reconectare", GpsPrefs.keepLast, x, y, w, mx, my, () -> {
            GpsPrefs.keepLast = !GpsPrefs.keepLast;
            GpsPrefs.save();
        });
        y += 6f;
        y = cap(g, "WAYPOINT-URI", x, y);
        if (vis(y, 28f)) {
            float bw = (w - 8f) / 2f;
            btn(g, "wx", "Exportă", "send", x, y, bw, 26f, FUi.SOFT, true, mx, my, () -> {
                try {
                    say("Exportate " + GpsWps.exportMine() + " waypoint-uri");
                } catch (java.io.IOException e) {
                    say("Export eșuat: " + e.getMessage());
                }
            });
            btn(g, "wi", "Importă", "plus", x + bw + 8f, y, bw, 26f, FUi.SOFT, true, mx, my, () -> {
                try {
                    int[] r = GpsWps.importMine();
                    say("Importate " + r[0] + (r[1] > 0 ? ", sărite " + r[1] : ""));
                } catch (java.io.IOException e) {
                    say("Import eșuat: " + e.getMessage());
                }
            });
        }
        y += 32f;
        if (vis(y, 14f)) t(g, "Fișiere în flowcity/waypoints-export.json și waypoints-import.json", x + 2f, y + 8f, 6f, FTheme.FAINT);
        y += 20f;
        y = cap(g, "MINIMAP", x, y);
        y = toggleRow(g, "mm", "Minimap pornit", "Harta mică din colțul ecranului", MiniMapSettings.enabled, x, y, w, mx, my, () -> {
            MiniMapSettings.enabled = !MiniMapSettings.enabled;
            MiniMapSettings.save();
        });
        y = toggleRow(g, "mw", "Waypoint pe minimap", "Destinația apare și pe minimap", MiniMapSettings.showWaypoint, x, y, w, mx, my, () -> {
            MiniMapSettings.showWaypoint = !MiniMapSettings.showWaypoint;
            MiniMapSettings.save();
        });
        y = stepRow(g, "ms", "Dimensiune minimap", MiniMapSettings.size + " px", x, y, w, mx, my, () -> setMiniSize(-16), () -> setMiniSize(16));
        y += 6f;
        y = cap(g, "CATEGORII PE HARTĂ", x, y);
        float ch = 22f;
        float cx = x;
        float cy = y;
        for (GpsData.Cat c : GpsData.cats) {
            if (!c.enabled) continue;
            boolean on = !MiniMapSettings.hiddenCats.contains(c.id);
            float cw = FUi.chipWidth(c.name, ch, false);
            if (cx + cw > x + w && cx > x) {
                cx = x;
                cy += ch + 5f;
            }
            final String id = c.id;
            if (vis(cy, ch)) {
                cx += chipAt(g, "cc" + id, c.name, cx, cy, ch, on, mx, my, () -> {
                    if (!MiniMapSettings.hiddenCats.remove(id)) MiniMapSettings.hiddenCats.add(id);
                    MiniMapSettings.save();
                    dirty = true;
                });
            } else {
                cx += cw + 5f;
            }
        }
        y = cy + ch + 12f;
        y = cap(g, "STRATURI", x, y);
        cx = x;
        cy = y;
        for (String[] ly : GpsScreen.LAYERS) {
            boolean on = GpsPrefs.layerOn(ly[0]);
            float cw = FUi.chipWidth(ly[1], ch, false);
            if (cx + cw > x + w && cx > x) {
                cx = x;
                cy += ch + 5f;
            }
            final String id = ly[0];
            if (vis(cy, ch)) {
                cx += chipAt(g, "sl" + id, ly[1], cx, cy, ch, on, mx, my, () -> {
                    GpsPrefs.toggleLayer(id);
                    GpsPrefs.save();
                    dirty = true;
                });
            } else {
                cx += cw + 5f;
            }
        }
        y = cy + ch + 14f;
        if (vis(y, 30f)) {
            btn(g, "rst", "Resetează setările GPS", "trash", x, y, Math.min(230f, w), 28f, FUi.DANGER, true, mx, my, () -> {
                GpsPrefs.resetSettings();
                zoom = (float) GpsData.defaultZoom;
                dirty = true;
                say("Setările GPS au fost resetate");
            });
        }
        y += 34f;
        if (vis(y, 14f)) t(g, "Favoritele, waypoint-urile și istoricul rămân.", x + 2f, y + 6f, 6.2f, FTheme.FAINT);
        return y + 16f;
    }

    private void setDefaultZoom(float z) {
        GpsPrefs.zoom = Math.max(0.3f, Math.min(6f, z));
        zoom = GpsPrefs.zoom;
        GpsPrefs.save();
    }

    private void setMiniSize(int d) {
        MiniMapSettings.size = Math.max(MiniMapSettings.SIZE_MIN, Math.min(MiniMapSettings.SIZE_MAX, MiniMapSettings.size + d));
        MiniMapSettings.save();
    }

    // ------------------------------------------------------------------ cardul locului ales (pe harta, langa marker)

    private void detail(GuiGraphics g, int mx, int my) {
        if (detailT < 0.02f || selected == null) return;
        GpsData.Loc l = selected;
        float w = Math.min(226f, width * 0.3f);
        float e = FTheme.ease(detailT);
        boolean admin = GpsData.admin && !PIN.equals(l.id) && !l.id.startsWith("wp:") && !l.id.startsWith("h:");
        boolean isWp = l.id.startsWith("wp:");
        boolean isPin = PIN.equals(l.id);
        List<String> desc = wrap(l.desc == null ? "" : l.desc, 6.8f, w - 28f, 2);
        float h = 60f + desc.size() * 10f + 40f + 36f + (admin ? 32f : 0f) + (isWp || isPin ? 32f : 0f);
        float px = sx(l.x);
        float py = sy(l.z);
        float limitR = width - 12f;
        float sideR = sideW() + 8f;
        float x = px - w - 24f;
        if (x < sideR) x = px + 24f;
        x = Math.max(sideR, Math.min(limitR - w, x));
        float y = Math.max(14f, Math.min(height - h - 14f, py - h / 2f));
        if (px < sideW() || px > width || py < 0 || py > height) {
            x = width - w - 120f;
            y = 14f;
        }
        x += (1f - e) * 12f;
        Gfx.alpha = Math.max(0.02f, e);
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        Gfx.rrect(g, x + 12, y + 12, 32, 32, 9f, l.color);
        GpsIcons.glyph(g, l.icon, x + 28, y + 28, 8.4f, 0xFF14161A, l.color, 1f);
        tx(g, clip(l.name, w - 100f, 9.2f, true), x + 52, y + 26, 9.2f, FTheme.TEXT);
        t(g, clip(l.catName.isEmpty() ? "Punct" : l.catName, w - 100f, 6.4f, false), x + 52, y + 38, 6.4f, FTheme.MUTED);
        iconBtn(g, "gd-x", "close", x + w - 30, y + 10, 18, false, mx, my, () -> selected = null);
        float yy = y + 54f;
        for (String s : desc) {
            t(g, s, x + 14, yy + 6, 6.8f, FTheme.MUTED);
            yy += 10f;
        }
        yy += 6f;
        t(g, "Distanță", x + 14, yy + 6, 7f, FTheme.MUTED);
        tr(g, distText(l.x, l.z).isEmpty() ? "—" : distText(l.x, l.z), x + w - 14, yy + 6, 7.4f, FTheme.TEXT);
        yy += 15f;
        t(g, "Coordonate", x + 14, yy + 6, 7f, FTheme.MUTED);
        tr(g, Math.round(l.x) + ", " + Math.round(l.z), x + w - 14, yy + 6, 7.4f, FTheme.TEXT);
        yy += 18f;
        boolean target = GpsNav.isTarget(l.id);
        final GpsData.Loc fl = l;
        float bw = w - 28f;
        float side = 28f;
        int extra = canFav(l) ? 2 : 1;
        float navW = bw - extra * (side + 6f);
        btn(g, "gd-nav", target ? "Anulează" : "Navighează", target ? "close" : "nav", x + 14, yy, navW, 28f,
            target ? FUi.DANGER : FUi.PRIMARY, true, mx, my, () -> navTo(fl));
        float bx = x + 14 + navW + 6f;
        if (canFav(l)) {
            boolean fav = GpsPrefs.fav.contains(l.id);
            iconBtn(g, "gd-fav", fav ? "star" : "star-line", bx, yy, side, fav, mx, my, () -> toggleFav(fl));
            bx += side + 6f;
        }
        iconBtn(g, "gd-ct", "target", bx, yy, side, false, mx, my, () -> select(fl, true));
        yy += 36f;
        if (isPin || isWp) {
            if (isPin) {
                btn(g, "gd-wp", "Salvează ca waypoint", "plus", x + 14, yy, bw, 26, FUi.SOFT, true, mx, my, () -> openWpAdd(fl.x, fl.z));
            } else {
                final String wid = l.id.substring(3);
                float hw2 = (bw - 6f) / 2f;
                btn(g, "gd-wed", "Editează", "pencil", x + 14, yy, hw2, 26, FUi.SOFT, true, mx, my, () -> {
                    for (GpsWps.Wp w0 : GpsWps.all()) if (w0.id.equals(wid)) openWpEdit(w0);
                });
                btn(g, "gd-del", "Șterge", "trash", x + 20 + hw2, yy, hw2, 26, FUi.DANGER, true, mx, my, () -> {
                    for (GpsWps.Wp w0 : GpsWps.all()) {
                        if (w0.id.equals(wid)) {
                            GpsWps.delete(w0);
                            say("Waypoint șters");
                            selected = null;
                            return;
                        }
                    }
                });
            }
            yy += 32f;
        }
        if (admin) {
            float hw = (bw - 6f) / 2f;
            btn(g, "gd-edit", "Editează", "pencil", x + 14, yy, hw, 26, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new MapEditorScreen(camX, camZ, zoom, MapEditorScreen.TAB_LOC, fl.id)));
            btn(g, "gd-tp", "Teleport", "send", x + 20 + hw, yy, hw, 26, FUi.SOFT, true, mx, my, () -> teleport(fl));
        }
        Gfx.alpha = 1f;
    }

    private List<String> wrap(String text, float size, float maxW, int maxLines) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (Gfx.width(next, size, false) > maxW && line.length() > 0) {
                out.add(line.toString());
                if (out.size() >= maxLines) return out;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (line.length() > 0 && out.size() < maxLines) out.add(line.toString());
        return out;
    }

    private void field(GuiGraphics g, String id, float x, float y, float w, float h, int max) {
        boolean f = focused(id);
        FTheme.panel(g, x, y, w, h, 8f, FTheme.BG, f ? FTheme.accent : FTheme.LINE);
        boolean caret = f && (System.currentTimeMillis() / 500) % 2 == 0;
        t(g, clip(text(id), w - 20f, 7.6f, false) + (caret ? "|" : ""), x + 9, y + h / 2f + 3f, 7.6f, FTheme.TEXT);
        hit((int) x, (int) y, (int) w, (int) h, () -> focusField(id, max));
    }

    private void wpDialog(GuiGraphics g, int mx, int my) {
        wpX = parseNum(text("wpx"), wpX);
        wpY = parseNum(text("wpy"), wpY);
        wpZ = parseNum(text("wpz"), wpZ);
        hit(0, 0, width, height, () -> { });
        Gfx.rrect(g, 0, 0, width, height, 0, FTheme.alpha(0x05070B, 170));
        // previzualizare pe harta
        float ppx = sx(wpX);
        float ppy = sy(wpZ);
        if (ppx > -20 && ppy > -20 && ppx < width + 20 && ppy < height + 20) {
            GpsIcons.pin(g, wpIcon, ppx, ppy, 5.2f, wpColor, 1f, true);
            String nm = text("wpn").trim();
            if (!nm.isEmpty()) {
                float nw = Gfx.width(nm, 7f, true) + 12f;
                Gfx.rrect(g, ppx - nw / 2f, ppy - 34f, nw, 14f, 4f, wpColor);
                tc(g, nm, ppx, ppy - 24f, 7f, 0xFF14161A);
            }
        }
        float w = Math.min(440f, width - 24f);
        float h = 368f;
        float x = (width - w) / 2f;
        float y = Math.max(4f, (height - h) / 2f);
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        tx(g, wpEditId.isEmpty() ? "Waypoint nou" : "Editează waypoint", x + 20, y + 28, 11.5f, FTheme.TEXT);
        t(g, "X " + Math.round(wpX) + " · Y " + Math.round(wpY) + " · Z " + Math.round(wpZ), x + 21, y + 42, 6.8f, FTheme.MUTED);
        iconBtn(g, "wp-x", "close", x + w - 38, y + 14, 22, false, mx, my, () -> {
            wpAdd = false;
            blur();
        });
        FTheme.divider(g, x + 16, y + 52, w - 32);
        float pad = 20f;
        FTheme.caption(g, "NUME", x + pad, y + 70, FTheme.FAINT);
        field(g, "wpn", x + pad, y + 76, w - 2 * pad, 26, 32);
        // iconita
        String[] icons = GpsIcons.WAYPOINT_SET;
        FTheme.caption(g, "ICONIȚĂ", x + pad, y + 120, FTheme.FAINT);
        int cols = 12;
        float gap = 4f;
        float cell = (w - 2 * pad - (cols - 1) * gap) / cols;
        float gy = y + 126f;
        for (int i = 0; i < icons.length; i++) {
            final String ic = icons[i];
            float cx = x + pad + (i % cols) * (cell + gap);
            float cy = gy + (i / cols) * (cell + gap);
            boolean sel = ic.equals(wpIcon);
            boolean hov = inr(mx, my, cx, cy, cell, cell);
            float ht = FUi.hot("wi" + i, hov);
            FTheme.panel(g, cx, cy, cell, cell, 7f, sel ? FTheme.alpha(FTheme.accent, 60) : FTheme.mix(FTheme.BG2, 0xFF2A3350, ht),
                sel ? FTheme.accent : FTheme.LINE);
            GpsIcons.glyph(g, ic, cx + cell / 2f, cy + cell / 2f, cell * 0.34f, sel ? wpColor : 0xFFD4D8E0, FTheme.BG2, 1f);
            hit((int) cx, (int) cy, (int) cell, (int) cell, () -> wpIcon = ic);
        }
        // culoare
        float colY = gy + 2 * (cell + gap) + 18f;
        FTheme.caption(g, "CULOARE", x + pad, colY, FTheme.FAINT);
        float sw = Math.min(30f, (w - 2 * pad) / 8f);
        for (int i = 0; i < WP_COLORS.length; i++) {
            final int col = WP_COLORS[i];
            float cx = x + pad + i * sw + sw / 2f - 2f;
            float cy = colY + 17f;
            Gfx.disc(g, cx, cy, 8f, col);
            if (col == wpColor) Gfx.ring(g, cx, cy, 10f, 11.6f, 0xFFFFFFFF, 0xFFFFFFFF);
            hit((int) (cx - 11), (int) (cy - 11), 22, 22, () -> wpColor = col);
        }
        // coordonate
        float fy = colY + 44f;
        float fw = (w - 2 * pad - 16f) / 3f;
        String[] ids = {"wpx", "wpy", "wpz"};
        String[] lb = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            float fx = x + pad + i * (fw + 8f);
            FTheme.caption(g, lb[i], fx, fy, FTheme.FAINT);
            field(g, ids[i], fx, fy + 6f, fw, 26, 10);
        }
        // optiuni
        float oy = fy + 46f;
        float half = (w - 2 * pad) / 2f;
        t(g, "Vizibil pe hartă", x + pad, oy + 14, 7.2f, FTheme.TEXT);
        FUi.toggle(g, "wp-en", x + pad + half - 50, oy + 2, wpEnabled, mx, my);
        hit((int) (x + pad + half - 52), (int) oy, 40, 22, () -> wpEnabled = !wpEnabled);
        t(g, "Partajat cu toți", x + pad + half + 8, oy + 14, 7.2f, FTheme.TEXT);
        FUi.toggle(g, "wp-sh", x + w - pad - 34, oy + 2, wpShared, mx, my);
        hit((int) (x + w - pad - 36), (int) oy, 40, 22, () -> wpShared = !wpShared);
        // butoane
        float by = y + h - 44f;
        btn(g, "wp-me", "Poziția mea", "target", x + pad, by, 112, 28, FUi.SOFT, true, mx, my, () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            setText("wpx", String.valueOf(Math.round(mc.player.getX())));
            setText("wpy", String.valueOf(Math.round(mc.player.getY())));
            setText("wpz", String.valueOf(Math.round(mc.player.getZ())));
        });
        btn(g, "wp-ok", "Salvează", "check", x + w - pad - 112, by, 112, 28, FUi.PRIMARY, true, mx, my, this::saveWp);
        btn(g, "wp-no", "Anulează", null, x + w - pad - 112 - 8 - 92, by, 92, 28, FUi.SOFT, true, mx, my, () -> {
            wpAdd = false;
            blur();
        });
    }

    /** Animatiile GPS-ului respecta setarea globala de miscare. */
    private static final class Motion0 {
        static boolean on() {
            return !ro.solarstudios.flowcity.client.ui.Motion.still();
        }
    }
}
