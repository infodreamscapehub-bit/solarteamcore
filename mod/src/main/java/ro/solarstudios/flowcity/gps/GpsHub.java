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
    private int tab;
    private String catFilter = "";
    private final int[] page = new int[4];
    private int perPage = 8;
    private boolean catsOpen;
    private boolean panelOpen = true;
    private boolean layersOpen;
    private boolean moreOpen;
    private float panelT = 1f;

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
    private float listX;
    private float listY;
    private float listW;
    private float listH;
    /** Marginea stanga a coloanei din dreapta (sau latimea ecranului daca lista e inchisa). */
    private float rightEdge;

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
        GpsWps.save("", name, wpX, wpY, wpZ, GpsData.dimOf(Minecraft.getInstance()), wpColor, wpIcon, "", wpEnabled, wpShared);
        wpAdd = false;
        blur();
        say("Waypoint salvat");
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
            page[tab] = 0;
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
            if (layersOpen || moreOpen) {
                layersOpen = false;
                moreOpen = false;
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
        if (button == 1 && !blocked(mx, my) && !wpAdd) {
            setPin(mx, my);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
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
        if (panelOpen && listW > 0 && mx >= listX && mx < listX + listW && my >= listY && my < listY + listH) {
            page[tab] += delta < 0 ? 1 : -1;
            return true;
        }
        if (!blocked(mx, my)) zoomBy(delta > 0 ? 1.18f : 1f / 1.18f, (float) mx, (float) my);
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (!focused("q") && !wpAdd && Character.isLetterOrDigit(c) && "cfmCFM".indexOf(c) < 0) {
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
            if (layersOpen || moreOpen) {
                layersOpen = false;
                moreOpen = false;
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
        panelT = FTheme.to(panelT, panelOpen ? 1f : 0f, dt, 12f);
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

        float rpW = rightW();
        rightEdge = panelOpen ? width - 16f - rpW : width - 16f - 32f;
        float mapW = panelOpen ? width - rpW - 32f : width;
        mapCx = mapW / 2f;
        mapCy = height / 2f;

        drawMap(g, mc, mx, my, t, open);

        // panouri plutitoare (ordinea conteaza: ultimul inregistrat prinde click-ul)
        zonesCard(g, mx, my);
        coordBar(g, mc);
        listPanel(g, mx, my);
        detail(g, mx, my);
        navBanner(g, mc, mx, my);
        controls(g, mx, my);
        hints(g, mx, my);
        searchBox(g, mx, my);
        popovers(g, mx, my);
        if (wpAdd) wpDialog(g, mx, my);
    }

    private float rightW() {
        return Math.min(270f, Math.max(200f, width * 0.28f));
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

    private void drawGrid(GuiGraphics g) {
        int stepW = zoom >= 2.4f ? 16 : (zoom >= 1f ? 64 : 256);
        int c = FTheme.alpha(0xFFFFFF, 10);
        double x0 = Math.floor((camX - mapCx / zoom) / stepW) * stepW;
        for (double x = x0; sx(x) < width + stepW; x += stepW) {
            float px = sx(x);
            if (px >= 0 && px <= width) Gfx.rrect(g, px, 0, 1f, height, 0, c);
        }
        double z0 = Math.floor((camZ - mapCy / zoom) / stepW) * stepW;
        for (double z = z0; sy(z) < height + stepW; z += stepW) {
            float py = sy(z);
            if (py >= 0 && py <= height) Gfx.rrect(g, 0, py, width, 1f, 0, c);
        }
    }

    private void drawZones(GuiGraphics g) {
        String dim = GpsData.dimOf(Minecraft.getInstance());
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.enabled || !z.dim.equals(dim) || z.tris.length < 6) continue;
            if (!GpsPrefs.layerOn(GpsData.zoneLayer(z))) continue;
            if (sx(z.maxX) < 0 || sx(z.minX) > width || sy(z.maxZ) < 0 || sy(z.minZ) > height) continue;
            float[] tri = new float[6];
            for (int i = 0; i + 5 < z.tris.length; i += 6) {
                for (int k = 0; k < 3; k++) {
                    tri[k * 2] = sx(z.tris[i + k * 2]);
                    tri[k * 2 + 1] = sy(z.tris[i + k * 2 + 1]);
                }
                Gfx.poly(g, tri, z.color);
            }
            for (int i = 0; i + 1 < z.px.length; i++) {
                Gfx.line(g, sx(z.px[i]), sy(z.pz[i]), sx(z.px[i + 1]), sy(z.pz[i + 1]), 1.6f, z.outline);
            }
            if (z.px.length > 1) {
                Gfx.line(g, sx(z.px[z.px.length - 1]), sy(z.pz[z.pz.length - 1]), sx(z.px[0]), sy(z.pz[0]), 1.6f, z.outline);
            }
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
        int glow = FTheme.alpha(rc, 70);
        for (int i = 0; i + 1 < path.size(); i++) {
            float ax = sx(path.get(i)[0]);
            float ay = sy(path.get(i)[1]);
            float bx = sx(path.get(i + 1)[0]);
            float by = sy(path.get(i + 1)[1]);
            if ((ax < -40 && bx < -40) || (ax > width + 40 && bx > width + 40)) continue;
            if ((ay < -40 && by < -40) || (ay > height + 40 && by > height + 40)) continue;
            Gfx.line(g, ax, ay, bx, by, 9f, glow);
            Gfx.line(g, ax, ay, bx, by, 5.5f, rc);
            float len = (float) Math.hypot(bx - ax, by - ay);
            if (len < 1f) continue;
            float ux = (bx - ax) / len;
            float uy = (by - ay) / len;
            float off = (Motion0.on() ? (t * 36f) % 18f : 0f);
            int n = 0;
            for (float d = -off; d < len && n < 400; d += 18f, n++) {
                float d0 = Math.max(0f, d);
                float d1 = Math.min(len, d + 10f);
                if (d1 <= d0) continue;
                Gfx.line(g, ax + ux * d0, ay + uy * d0, ax + ux * d1, ay + uy * d1, 2.6f, FTheme.mix(rc, 0xFFFFFFFF, 0.72f));
            }
        }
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

    // ------------------------------------------------------------------ stanga sus: cautare + zone

    private float leftW() {
        return Math.min(250f, Math.max(180f, width * 0.26f));
    }

    private void searchBox(GuiGraphics g, int mx, int my) {
        float x = 16f;
        float y = 16f;
        float w = leftW();
        float h = 32f;
        input(g, "q", "Caută un loc…", x, y, w, h, 40, mx, my);
        zone(x, y, w, h);
        hit((int) x, (int) y, (int) w, (int) h, () -> focusField("q", 40));
        if (!focused("q") && text("q").isEmpty()) return;
        List<GpsData.Loc> rows = bar;
        int n = Math.min(6, rows.size());
        float rh = 38f;
        float rh2 = Math.max(46f, n * rh + 12f);
        float ry = y + h + 6f;
        FTheme.glass(g, x, ry, w, rh2, FTheme.R_MD);
        zone(x, ry, w, rh2);
        if (n == 0) {
            t(g, text("q").isEmpty() ? "Începe să scrii pentru a căuta." : "Nimic găsit pentru „" + clip(text("q"), w - 100f, 7f, false) + "”.", x + 14, ry + 28, 7f, FTheme.MUTED);
            return;
        }
        for (int i = 0; i < n; i++) {
            final GpsData.Loc l = rows.get(i);
            float yy = ry + 6f + i * rh;
            boolean hov = inr(mx, my, x + 6, yy, w - 12, rh - 2);
            float ht = FUi.hot("sr" + i, hov);
            Gfx.rrect(g, x + 6, yy, w - 12, rh - 2, 8f, FTheme.mix(0x00000000, FTheme.alpha(0xFFFFFF, 18), ht));
            tile(g, l, x + 12, yy + 4f, 28f);
            tx(g, clip(l.name, w - 130f, 7.8f, true), x + 48, yy + 14, 7.8f, FTheme.TEXT);
            t(g, clip(l.catName, w - 130f, 6.2f, false), x + 48, yy + 26, 6.2f, FTheme.MUTED);
            tr(g, distText(l.x, l.z), x + w - 14, yy + 20, 6.8f, FTheme.MUTED);
            hit((int) (x + 6), (int) yy, (int) (w - 12), (int) (rh - 2), () -> {
                select(l, true);
                GpsPrefs.addSearch(text("q"));
                setText("q", "");
                blur();
                dirty = true;
            });
        }
    }

    /** Placuta patrata cu iconita locului (contur in culoarea lui). */
    private void tile(GuiGraphics g, GpsData.Loc l, float x, float y, float s) {
        FTheme.panel(g, x, y, s, s, 8f, FTheme.BG2, l.color);
        GpsIcons.listIcon(g, l.icon, x + s / 2f, y + s / 2f, s * 0.62f, l.color, 1f);
    }

    private void zonesCard(GuiGraphics g, int mx, int my) {
        float x = 16f;
        float y = 56f;
        float w = leftW();
        float h = 88f;
        String dim = GpsData.dimOf(Minecraft.getInstance());
        int legal = 0;
        int illegal = 0;
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.enabled || !z.dim.equals(dim)) continue;
            if (z.legal) legal++;
            else illegal++;
        }
        boolean on = GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault;
        FTheme.glass(g, x, y, w, h, FTheme.R_MD);
        zone(x, y, w, h);
        FTheme.caption(g, "ZONE", x + 14, y + 22, FTheme.FAINT);
        FUi.toggle(g, "gz-t", x + w - 14 - 34, y + 10, on, mx, my);
        hit((int) (x + w - 54), (int) (y + 8), 40, 22, () -> {
            GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
            GpsPrefs.save();
        });
        legendRow(g, "Zonă legală", legal, FTheme.OK, x + 14, y + 38, w - 28);
        legendRow(g, "Zonă ilegală", illegal, FTheme.DANGER, x + 14, y + 62, w - 28);
    }

    private void legendRow(GuiGraphics g, String label, int n, int col, float x, float y, float w) {
        FTheme.panel(g, x, y + 1, 18, 11, 3f, FTheme.alpha(col, 80), col);
        t(g, label, x + 28, y + 10, 7.4f, FTheme.TEXT);
        tr(g, String.valueOf(n), x + w, y + 10, 6.6f, FTheme.MUTED);
    }

    // ------------------------------------------------------------------ sus la mijloc: coordonate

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

    private void coordBar(GuiGraphics g, Minecraft mc) {
        String xz = "X " + Math.round(mc.player.getX()) + "   Z " + Math.round(mc.player.getZ());
        String zn = zoneNameAt(mc.player.getX(), mc.player.getZ());
        float w = 44f + Gfx.width(xz, 7.6f, true) + (zn.isEmpty() ? 0f : Gfx.width(zn, 6.8f, false) + 18f) + 14f;
        float x = Math.max(16f + leftW() + 10f, Math.min(mapCx - w / 2f, rightEdge - w - 10f));
        if (x + w > rightEdge - 6f && panelOpen) return;
        float y = 16f;
        FTheme.glass(g, x, y, w, 32f, FTheme.R_MD);
        zone(x, y, w, 32f);
        tx(g, "N", x + 14, y + 20, 8.4f, FTheme.GOLD);
        Gfx.rrect(g, x + 28, y + 9, 1f, 14f, 0f, FTheme.LINE);
        tx(g, xz, x + 38, y + 20, 7.6f, FTheme.TEXT);
        if (!zn.isEmpty()) t(g, zn, x + 46 + Gfx.width(xz, 7.6f, true), y + 20, 6.8f, FTheme.MUTED);
    }

    // ------------------------------------------------------------------ dreapta: lista de locuri

    private static final String[] TAB_TITLE = {"Locuri", "Favorite", "Waypoint-uri", "Recente"};
    private static final String[] TAB_ICON = {"pin", "star", "flag", "clock"};

    private List<Object> rowsFor() {
        List<Object> rows = new ArrayList<>();
        if (tab == 0) {
            for (GpsData.Loc l : bar) if (catFilter.isEmpty() || l.cat.equals(catFilter)) rows.add(l);
        } else if (tab == 1) {
            rows.addAll(favLocs());
        } else if (tab == 2) {
            String dim = GpsData.dimOf(Minecraft.getInstance());
            for (GpsWps.Wp w : GpsWps.all()) if (w.dim.equals(dim)) rows.add(w);
        } else {
            rows.addAll(GpsPrefs.history);
        }
        return rows;
    }

    private void listPanel(GuiGraphics g, int mx, int my) {
        float w = rightW();
        float x = width - 16f - w;
        float y = 16f;
        float h = height - 32f;
        if (!panelOpen) {
            iconBtn(g, "gp-open", "list", width - 16f - 32f, 16f, 32f, false, mx, my, () -> panelOpen = true);
            ui.add(new float[] {width - 48f, 16f, 32f, 32f});
            listX = listY = listW = listH = 0;
            return;
        }
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        List<Object> rows = rowsFor();
        tx(g, TAB_TITLE[tab], x + 16, y + 28, 10.5f, FTheme.TEXT);
        String cnt = rows.size() + (tab == 0 ? " pe hartă" : "");
        tr(g, cnt, x + w - 44, y + 27, 6.4f, FTheme.MUTED);
        iconBtn(g, "gp-close", "chev-right", x + w - 32, y + 12, 20, false, mx, my, () -> panelOpen = false);
        // file
        float tw = (w - 28f - 12f) / 4f;
        for (int i = 0; i < 4; i++) {
            final int ti = i;
            float bx = x + 14f + i * (tw + 4f);
            boolean hov = inr(mx, my, bx, y + 40f, tw, 24f);
            float ht = FUi.hot("gt" + i, hov);
            int fill = tab == i ? FTheme.alpha(FTheme.accent, 70) : FTheme.mix(FTheme.alpha(0xFFFFFF, 8), FTheme.alpha(0xFFFFFF, 22), ht);
            Gfx.rrect(g, bx, y + 40f, tw, 24f, 8f, fill);
            FUi.icon(g, TAB_ICON[i], bx + tw / 2f, y + 52f, 11f, tab == i ? FTheme.TEXT : FTheme.MUTED);
            hit((int) bx, (int) (y + 40f), (int) tw, 24, () -> {
                tab = ti;
                page[ti] = 0;
            });
        }
        float top = y + 74f;
        if (tab == 0) top = categoryChips(g, x, top, w, mx, my);
        float rh = 42f;
        float footH = 40f;
        listX = x + 6f;
        listY = top;
        listW = w - 12f;
        listH = y + h - footH - top - 2f;
        perPage = Math.max(1, (int) (listH / rh));
        int pages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        page[tab] = Math.max(0, Math.min(pages - 1, page[tab]));
        if (rows.isEmpty()) {
            String m = tab == 1 ? "Nicio favorită. Apasă ☆ pe o locație."
                : tab == 2 ? "Niciun waypoint în această dimensiune."
                : tab == 3 ? "Încă nu ai navigat nicăieri." : "Nicio locație în această categorie.";
            tc(g, clip(m, listW - 20f, 7f, false), listX + listW / 2f, listY + 30f, 7f, FTheme.FAINT);
        }
        int from = page[tab] * perPage;
        for (int i = from; i < rows.size() && i < from + perPage; i++) {
            Object o = rows.get(i);
            GpsData.Loc l = o instanceof GpsData.Loc ? (GpsData.Loc) o : o instanceof GpsWps.Wp ? pseudoWp((GpsWps.Wp) o) : pseudoHist((GpsPrefs.Hist) o);
            row(g, i, l, listX + 2f, listY + (i - from) * rh, listW - 4f, rh - 3f, mx, my);
        }
        // paginare
        float fy = y + h - footH;
        Gfx.rrect(g, x + 12, fy, w - 24, 1f, 0f, FTheme.LINE);
        final int pg = pages;
        iconBtn(g, "gp-pv", "chev-left", x + 14, fy + 8, 26, false, mx, my, () -> page[tab] = Math.max(0, page[tab] - 1));
        iconBtn(g, "gp-nx", "chev-right", x + w - 40, fy + 8, 26, false, mx, my, () -> page[tab] = Math.min(pg - 1, page[tab] + 1));
        tc(g, (page[tab] + 1) + " / " + pages, x + w / 2f, fy + 25f, 7.4f, FTheme.TEXT);
    }

    private float categoryChips(GuiGraphics g, float x, float top, float w, int mx, int my) {
        Map<GpsData.Cat, Integer> counts = catCounts();
        List<GpsData.Cat> cats = new ArrayList<>(counts.keySet());
        boolean known = catFilter.isEmpty();
        for (GpsData.Cat c : cats) if (c.id.equals(catFilter)) known = true;
        if (!known) catFilter = "";
        float ch = 20f;
        float cx = x + 14f;
        float cy = top;
        float maxX = x + w - 14f;
        int row = 0;
        List<String[]> chips = new ArrayList<>();
        chips.add(new String[] {"", "Toate"});
        for (GpsData.Cat c : cats) chips.add(new String[] {c.id, c.name});
        boolean overflow = false;
        for (String[] c : chips) {
            float cw = FUi.chipWidth(c[1], ch, false);
            if (cx + cw > maxX && cx > x + 14f) {
                row++;
                cx = x + 14f;
                cy += ch + 5f;
                if (!catsOpen && row >= 2) {
                    overflow = true;
                    break;
                }
            }
            final String id = c[0];
            cx += chipAt(g, "gc" + id, c[1], cx, cy, ch, catFilter.equals(id), mx, my, () -> {
                catFilter = id;
                page[0] = 0;
            });
        }
        if (overflow || (catsOpen && chips.size() > 1 && row >= 2)) {
            String lbl = catsOpen ? "Mai puține ▴" : "Mai multe ▾";
            float cw = FUi.chipWidth(lbl, ch, false);
            if (cx + cw > maxX && cx > x + 14f) {
                cx = x + 14f;
                cy += ch + 5f;
            }
            chipAt(g, "gc-more", lbl, cx, cy, ch, false, mx, my, () -> catsOpen = !catsOpen);
        }
        return cy + ch + 10f;
    }

    private void row(GuiGraphics g, int i, GpsData.Loc l, float x, float y, float w, float h, int mx, int my) {
        boolean hov = inr(mx, my, x, y, w, h);
        boolean sel = selected != null && selected.id.equals(l.id);
        float ht = FUi.hot("gr" + tab + "_" + (i % 64), hov);
        int fill = sel ? FTheme.alpha(FTheme.accent, 46) : FTheme.mix(FTheme.alpha(0xFFFFFF, 0), FTheme.alpha(0xFFFFFF, 20), ht);
        Gfx.rrect(g, x, y, w, h, 9f, fill);
        tile(g, l, x + 7, y + (h - 28f) / 2f, 28f);
        boolean target = GpsNav.isTarget(l.id);
        String d = distText(l.x, l.z);
        float room = w - 52f - Math.max(34f, Gfx.width(d, 6.6f, false) + 6f);
        tx(g, clip(l.name, room, 7.8f, true), x + 44, y + 17, 7.8f, FTheme.TEXT);
        t(g, clip(target ? "Destinație activă" : l.catName, room, 6.2f, false), x + 44, y + 29, 6.2f, target ? FTheme.GOLD : FTheme.MUTED);
        if (!d.isEmpty()) tr(g, d, x + w - 8, y + h / 2f + 3f, 6.6f, FTheme.MUTED);
        final GpsData.Loc fl = l;
        hit((int) x, (int) y, (int) w, (int) h, () -> {
            long now = System.currentTimeMillis();
            boolean dbl = fl.id.equals(lastClickId) && now - lastClickAt < 380L;
            select(fl, true);
            lastClickId = fl.id;
            lastClickAt = now;
            if (dbl) {
                lastClickAt = 0L;
                if (!GpsNav.isTarget(fl.id)) navTo(fl);
            }
        });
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
        float limitR = panelOpen ? width - 16f - rightW() - 10f : width - 12f;
        float x = px - w - 24f;
        if (x < 12f) x = px + 24f;
        x = Math.max(12f, Math.min(limitR - w, x));
        float y = Math.max(56f, Math.min(height - h - 60f, py - h / 2f));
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
                btn(g, "gd-del", "Șterge waypoint-ul", "trash", x + 14, yy, bw, 26, FUi.DANGER, true, mx, my, () -> {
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

    // ------------------------------------------------------------------ navigare activa

    private void navBanner(GuiGraphics g, Minecraft mc, int mx, int my) {
        if (!GpsNav.active) return;
        float w = Math.min(360f, Math.max(220f, rightEdge - 32f));
        float h = 46f;
        float x = Math.max(12f, mapCx - w / 2f);
        float y = height - 16f - 36f - 10f - h;
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        Gfx.rrect(g, x + 14, y + 12, 22, 22, 11f, GpsNav.color);
        FUi.icon(g, "nav", x + 25, y + 23, 11f, 0xFFFFFFFF);
        tx(g, clip(GpsNav.name, w - 170f, 8.6f, true), x + 46, y + 20, 8.6f, FTheme.TEXT);
        double d = GpsNav.distance(mc);
        String sub = d < 0 ? "Altă dimensiune" : GpsNav.fmtDist(d) + "  ·  " + GpsNav.fmtEta(GpsNav.etaSeconds(mc));
        t(g, clip(sub, w - 170f, 6.8f, false), x + 46, y + 33, 6.8f, FTheme.MUTED);
        btn(g, "gb-focus", "Vezi", "target", x + w - 134, y + 9, 64, 28, FUi.SOFT, true, mx, my, () -> {
            tgtX = GpsNav.x;
            tgtZ = GpsNav.z;
            anim = true;
        });
        iconBtn(g, "gb-x", "close", x + w - 60, y + 9, 28, false, mx, my, () -> {
            GpsNav.clear();
            say("Navigare anulată");
        });
    }

    // ------------------------------------------------------------------ jos: controale, taste, scara

    private float ctlLeft;

    private void controls(GuiGraphics g, int mx, int my) {
        float s = 30f;
        float h = 36f;
        float y = height - 16f - h;
        float right = panelOpen ? rightEdge - 12f : width - 16f;
        // grup 2: straturi si unelte
        float w2 = 5 * s + 4 * 2f + 12f;
        float x2 = right - w2;
        FTheme.glass(g, x2, y, w2, h, FTheme.R_MD);
        zone(x2, y, w2, h);
        float cx = x2 + 6f;
        float cy = y + 3f;
        boolean zonesOn = GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault;
        iconBtn(g, "gc-zn", "shield", cx, cy, s, zonesOn, mx, my, () -> {
            GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
            GpsPrefs.save();
        });
        cx += s + 2f;
        iconBtn(g, "gc-ly", "layers", cx, cy, s, layersOpen, mx, my, () -> {
            layersOpen = !layersOpen;
            moreOpen = false;
        });
        cx += s + 2f;
        iconBtn(g, "gc-gr", "grid", cx, cy, s, GpsPrefs.grid, mx, my, () -> {
            GpsPrefs.grid = !GpsPrefs.grid;
            GpsPrefs.save();
        });
        cx += s + 2f;
        iconBtn(g, "gc-all", "expand", cx, cy, s, false, mx, my, this::fitAll);
        cx += s + 2f;
        iconBtn(g, "gc-mo", "gear", cx, cy, s, moreOpen, mx, my, () -> {
            moreOpen = !moreOpen;
            layersOpen = false;
        });
        // grup 1: zoom + centrare
        float w1 = 3 * s + 2 * 2f + 12f + 38f;
        float x1 = x2 - 8f - w1;
        FTheme.glass(g, x1, y, w1, h, FTheme.R_MD);
        zone(x1, y, w1, h);
        cx = x1 + 6f;
        iconBtn(g, "gc-zo", "minus", cx, cy, s, false, mx, my, () -> zoomBy(1f / 1.3f, mapCx, mapCy));
        cx += s + 2f;
        tc(g, Math.round(zoom * 100f) + "%", cx + 17f, y + 22f, 6.8f, FTheme.TEXT);
        cx += 34f;
        iconBtn(g, "gc-zi", "plus", cx, cy, s, false, mx, my, () -> zoomBy(1.3f, mapCx, mapCy));
        cx += s + 2f;
        iconBtn(g, "gc-me", "target", cx, cy, s, false, mx, my, this::centerOnPlayer);
        ctlLeft = x1;
        ctlRight = x2 + w2;
    }

    private float ctlRight;

    private static float[] niceScale(float zoom) {
        int[] steps = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000};
        int pick = steps[0];
        for (int st : steps) if (st * zoom <= 110f) pick = st;
        return new float[] {pick, pick * zoom};
    }

    private void hints(GuiGraphics g, int mx, int my) {
        float y = height - 16f - 36f;
        float x = 16f;
        String[][] items = new String[4][];
        items[0] = new String[] {keyName(GpsClient.mapSearch), "caută"};
        items[1] = new String[] {keyName(GpsClient.mapSetGps), "navighează"};
        items[2] = new String[] {"Spațiu", "centrează"};
        items[3] = new String[] {keyName(GpsClient.mapFav), "favorit"};
        float limit = ctlLeft - 120f;
        float total = 10f;
        int cnt = 0;
        for (String[] it : items) {
            float iw = Gfx.width(it[0], 6.4f, true) + 12f + 6f + Gfx.width(it[1], 6.6f, false) + 12f;
            if (16f + total + iw > limit) break;
            total += iw;
            cnt++;
        }
        float endX = 16f;
        if (cnt > 0) {
            FTheme.glass(g, x, y, total + 4f, 36f, FTheme.R_MD);
            zone(x, y, total + 4f, 36f);
            float cx = x + 12f;
            for (int i = 0; i < cnt; i++) {
                String[] it = items[i];
                float kw = Gfx.width(it[0], 6.4f, true) + 12f;
                FTheme.panel(g, cx, y + 9f, kw, 18f, 5f, FTheme.BG2, FTheme.LINE);
                tc(g, it[0], cx + kw / 2f, y + 21f, 6.4f, FTheme.TEXT);
                cx += kw + 6f;
                t(g, it[1], cx, y + 21f, 6.6f, FTheme.MUTED);
                cx += Gfx.width(it[1], 6.6f, false) + 12f;
            }
            endX = x + total + 4f;
        }
        // scara
        float[] sc = niceScale(zoom);
        float bx = endX + 14f;
        if (bx + sc[1] + 6f < ctlLeft) {
            String lbl = sc[0] >= 1000 ? (sc[0] / 1000f) + " km" : (int) sc[0] + " m";
            Gfx.textS(g, lbl, bx, y + 14f, 6.6f, 0xFFF4F1EA, 0, true, 0.3f);
            Gfx.rrect(g, bx, y + 26f, sc[1], 2f, 0f, 0xFFF4F1EA);
            Gfx.rrect(g, bx, y + 21f, 2f, 7f, 0f, 0xFFF4F1EA);
            Gfx.rrect(g, bx + sc[1] - 2f, y + 21f, 2f, 7f, 0f, 0xFFF4F1EA);
        }
    }

    private static String keyName(net.minecraft.client.KeyMapping km) {
        if (km == null) return "?";
        String s = km.getTranslatedKeyMessage().getString();
        return s.length() > 8 ? s.substring(0, 8) : s;
    }

    private void popovers(GuiGraphics g, int mx, int my) {
        float w = 250f;
        float x = Math.max(12f, ctlRight - w);
        if (layersOpen) {
            int n = GpsScreen.LAYERS.length;
            float h = 40f + n * 26f;
            float y = height - 16f - 36f - 8f - h;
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
        if (moreOpen) {
            int items = GpsData.admin ? 5 : 4;
            float h = 24f + items * 34f;
            float y = height - 16f - 36f - 8f - h;
            FTheme.glass(g, x, y, w, h, FTheme.R_LG);
            zone(x, y, w, h);
            float yy = y + 12f;
            btn(g, "gm-mm", "Setări minimap", "map", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new MiniMapSettingsScreen()));
            yy += 34f;
            btn(g, "gm-fs", "Setări FlowCity", "gear", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new ro.solarstudios.flowcity.client.ui.FlowSettingsScreen(this)));
            yy += 34f;
            btn(g, "gm-wm", "World Map", "compass", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new WorldMapScreen()));
            yy += 34f;
            btn(g, "gm-cl", "GPS clasic (vechi)", "list", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new GpsScreen()));
            yy += 34f;
            if (GpsData.admin) {
                btn(g, "gm-ed", "Editor hartă (admin)", "pencil", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                    () -> Minecraft.getInstance().setScreen(new MapEditorScreen(camX, camZ, zoom)));
            }
        }
    }

    // ------------------------------------------------------------------ waypoint nou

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
        tx(g, "Waypoint nou", x + 20, y + 28, 11.5f, FTheme.TEXT);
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
