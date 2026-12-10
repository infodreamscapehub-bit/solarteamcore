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
    private int tab;
    private String catFilter = "";
    private final float[] scroll = new float[4];
    private float contentH;
    private boolean panelOpen = true;
    private boolean layersOpen;
    private boolean moreOpen;
    private float panelT = 1f;

    // creare waypoint
    private boolean wpAdd;
    private boolean wpShared;
    private double wpX;
    private double wpZ;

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
        wpAdd = true;
        wpShared = false;
        wpX = x;
        wpZ = z;
        setText("wpn", "");
        focusField("wpn", 32);
    }

    private void saveWp() {
        String name = text("wpn").trim();
        if (name.isEmpty()) {
            say("Scrie un nume pentru waypoint");
            return;
        }
        GpsWps.save("", name, wpX, wpZ, GpsData.dimOf(Minecraft.getInstance()), GpsTheme.GOLD, wpShared);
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
            scroll[tab] = 0f;
        }
    }

    @Override
    protected void onInputEnter(String id) {
        if ("wpn".equals(id)) {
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
        if (panelOpen && mx >= listX && mx < listX + listW && my >= listY && my < listY + listH) {
            scroll[tab] = Math.max(0f, Math.min(Math.max(0f, contentH - listH), scroll[tab] - (float) delta * 40f));
        } else if (!blocked(mx, my)) {
            zoomBy(delta > 0 ? 1.18f : 1f / 1.18f, (float) mx, (float) my);
        }
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (!focused("q") && !focused("wpn") && !wpAdd && Character.isLetterOrDigit(c) && "cfmCFM".indexOf(c) < 0) {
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
        if (focused("q") || focused("wpn") || wpAdd) return super.keyPressed(key, scan, mods);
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
        if (GpsClient.mapCenter != null && GpsClient.mapCenter.matches(key, scan)) {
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

        float panelW = Math.min(318f, width * 0.34f);
        float freeL = panelOpen ? 16f + panelW + 8f : 0f;
        mapCx = freeL + (width - freeL) / 2f;
        mapCy = height / 2f;

        drawMap(g, mc, mx, my, t, open);

        // panouri plutitoare
        searchBox(g, mx, my, panelW);
        panel(g, mx, my, panelW);
        detail(g, mx, my);
        navBanner(g, mc, mx, my);
        controls(g, mx, my);
        popovers(g, mx, my);
        cursorText(g, mx, my);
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

    // ------------------------------------------------------------------ cautare

    private void searchBox(GuiGraphics g, int mx, int my, float panelW) {
        float x = 16f;
        float y = 16f;
        float w = panelW;
        input(g, "q", "Caută locuri, categorii…", x, y, w, 30f, 40, mx, my);
        zone(x, y, w, 30f);
        // input() a inregistrat deja zona campului; zone() de mai sus o suprascrie cu noop, deci o reinregistram
        hit((int) x, (int) y, (int) w, 30, () -> focusField("q", 40));
        boolean showRes = focused("q") || !text("q").isEmpty();
        if (!showRes) return;
        List<GpsData.Loc> rows = bar;
        int n = Math.min(7, rows.size());
        float rh = 38f;
        float h = Math.max(46f, n * rh + 12f);
        float ry = y + 36f;
        FTheme.glass(g, x, ry, w, h, FTheme.R_MD);
        zone(x, ry, w, h);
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
            GpsIcons.pin(g, l.icon, x + 24, yy + (rh - 2) / 2f + 1f, 3.6f, l.color, 1f, false);
            tx(g, clip(l.name, w - 130f, 7.8f, true), x + 42, yy + 14, 7.8f, FTheme.TEXT);
            t(g, clip(l.catName, w - 130f, 6.2f, false), x + 42, yy + 26, 6.2f, FTheme.MUTED);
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

    // ------------------------------------------------------------------ panoul din stanga

    private void panel(GuiGraphics g, int mx, int my, float panelW) {
        float x = 16f;
        float y = 54f;
        float h = height - y - 66f;
        if (!panelOpen) {
            iconBtn(g, "gp-open", "list", x, y, 30, false, mx, my, () -> panelOpen = true);
            ui.add(new float[] {x, y, 30, 30});
            listX = listY = listW = listH = 0;
            return;
        }
        if (focused("q") || !text("q").isEmpty()) {
            listX = listY = listW = listH = 0;
            return;
        }
        float e = FTheme.ease(panelT);
        FTheme.glass(g, x, y, panelW, h, FTheme.R_LG);
        zone(x, y, panelW, h);
        // file
        float cx = x + 12f;
        for (int i = 0; i < 4; i++) {
            final int ti = i;
            cx += chipAt(g, "gt" + i, TABS[i], cx, y + 12f, 22f, tab == i, mx, my, () -> tab = ti);
        }
        iconBtn(g, "gp-close", "chev-left", x + panelW - 30, y + 12f, 20, false, mx, my, () -> panelOpen = false);
        float top = y + 44f;
        if (tab == 0) top = categoryBar(g, x, top, panelW, mx, my);
        else if (tab == 2) {
            btn(g, "gp-addwp", "Waypoint aici", "plus", x + 12, top, panelW - 24, 28, FUi.PRIMARY, true, mx, my, () -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) openWpAdd(mc.player.getX(), mc.player.getZ());
            });
            top += 36f;
        }
        listX = x + 6f;
        listY = top;
        listW = panelW - 12f;
        listH = y + h - top - 8f;
        Ui.scissor(Math.round(listX), Math.round(listY), Math.round(listW), Math.round(listH));
        try {
            list(g, mx, my);
        } finally {
            Ui.endScissor();
        }
        scroll[tab] = Math.max(0f, Math.min(Math.max(0f, contentH - listH), scroll[tab]));
        if (contentH > listH) {
            float th = Math.max(20f, listH * listH / contentH);
            float ty = listY + (listH - th) * (scroll[tab] / Math.max(1f, contentH - listH));
            Gfx.rrect(g, x + panelW - 6f, ty, 2.5f, th, 1.2f, FTheme.alpha(0xFFFFFF, 40));
        }
    }

    private float categoryBar(GuiGraphics g, float x, float top, float panelW, int mx, int my) {
        List<GpsData.Cat> cats = new ArrayList<>();
        Map<GpsData.Cat, Integer> counts = catCounts();
        cats.addAll(counts.keySet());
        int idx = -1;
        for (int i = 0; i < cats.size(); i++) if (cats.get(i).id.equals(catFilter)) idx = i;
        if (idx < 0) catFilter = "";
        String label = idx < 0 ? "Toate categoriile" : cats.get(idx).name + "  ·  " + counts.get(cats.get(idx));
        final int fi = idx;
        final int n = cats.size();
        iconBtn(g, "gc-prev", "chev-left", x + 12, top, 24, false, mx, my, () -> {
            int k = fi - 1;
            catFilter = k < -1 ? (n == 0 ? "" : cats.get(n - 1).id) : (k < 0 ? "" : cats.get(k).id);
            scroll[0] = 0;
        });
        iconBtn(g, "gc-next", "chev-right", x + panelW - 36, top, 24, false, mx, my, () -> {
            int k = fi + 1;
            catFilter = k >= n ? "" : cats.get(k).id;
            scroll[0] = 0;
        });
        FTheme.panel(g, x + 42, top, panelW - 84, 24, 8f, FTheme.BG2, FTheme.LINE);
        if (idx >= 0) Gfx.disc(g, x + 54, top + 12, 3.2f, cats.get(idx).color);
        tc(g, clip(label, panelW - 130f, 7.2f, true), x + panelW / 2f + (idx >= 0 ? 4f : 0f), top + 15.6f, 7.2f, FTheme.TEXT);
        return top + 34f;
    }

    private void list(GuiGraphics g, int mx, int my) {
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
        float rh = 46f;
        contentH = rows.size() * rh + 4f;
        if (rows.isEmpty()) {
            String m = tab == 1 ? "Nicio favorită. Apasă ☆ pe o locație."
                : tab == 2 ? "Niciun waypoint în această dimensiune."
                : tab == 3 ? "Încă nu ai navigat nicăieri." : "Nicio locație în această categorie.";
            tc(g, clip(m, listW - 20f, 7f, false), listX + listW / 2f, listY + 30f, 7f, FTheme.FAINT);
            return;
        }
        float y0 = listY - scroll[tab];
        for (int i = 0; i < rows.size(); i++) {
            float yy = y0 + i * rh;
            if (yy + rh < listY || yy > listY + listH) continue;
            Object o = rows.get(i);
            GpsData.Loc l = o instanceof GpsData.Loc ? (GpsData.Loc) o : o instanceof GpsWps.Wp ? pseudoWp((GpsWps.Wp) o) : pseudoHist((GpsPrefs.Hist) o);
            row(g, i, l, listX + 4f, yy, listW - 14f, rh - 4f, mx, my);
        }
    }

    private void row(GuiGraphics g, int i, GpsData.Loc l, float x, float y, float w, float h, int mx, int my) {
        boolean inList = my >= listY && my < listY + listH;
        boolean hov = inList && inr(mx, my, x, y, w, h);
        boolean sel = selected != null && selected.id.equals(l.id);
        float ht = FUi.hot("gr" + tab + "_" + i, hov);
        int fill = sel ? FTheme.alpha(FTheme.accent, 40) : FTheme.mix(FTheme.alpha(0xFFFFFF, 6), FTheme.alpha(0xFFFFFF, 20), ht);
        Gfx.rrect(g, x, y, w, h, 9f, fill);
        if (sel) Gfx.rrect(g, x, y + 8, 2.5f, h - 16, 1.2f, FTheme.accent);
        GpsIcons.pin(g, l.icon, x + 22, y + h / 2f + 1f, 4f, l.color, 1f, GpsNav.isTarget(l.id));
        float right = canFav(l) ? 64f : 36f;
        tx(g, clip(l.name, w - 50f - right, 7.8f, true), x + 42, y + 17, 7.8f, FTheme.TEXT);
        String d = distText(l.x, l.z);
        t(g, clip(l.catName + (d.isEmpty() ? "" : "  ·  " + d), w - 50f - right, 6.2f, false), x + 42, y + 29, 6.2f, FTheme.MUTED);
        final GpsData.Loc fl = l;
        hit((int) x, (int) y, (int) w, (int) h, () -> select(fl, true));
        float bx = x + w - 30f;
        boolean target = GpsNav.isTarget(l.id);
        boolean hn = inList && inr(mx, my, bx, y + 8, 22, 22);
        float nt = FUi.hot("gn" + tab + "_" + i, hn);
        Gfx.rrect(g, bx, y + 8, 22, 22, 11f, target ? FTheme.DANGER : FTheme.mix(FTheme.alpha(FTheme.accent, 70), FTheme.accent, nt));
        FUi.icon(g, target ? "close" : "nav", bx + 11, y + 19, 11f, 0xFFFFFFFF);
        hit((int) bx, (int) (y + 8), 22, 22, () -> navTo(fl));
        if (canFav(l)) {
            float fx = bx - 26f;
            boolean fav = GpsPrefs.fav.contains(l.id);
            FUi.icon(g, fav ? "star" : "star-line", fx + 11, y + 19, 11f, fav ? FTheme.GOLD : FTheme.FAINT);
            hit((int) fx, (int) (y + 8), 22, 22, () -> toggleFav(fl));
        }
    }

    // ------------------------------------------------------------------ cardul punctului ales

    private void detail(GuiGraphics g, int mx, int my) {
        if (detailT < 0.02f || selected == null) return;
        GpsData.Loc l = selected;
        float w = Math.min(300f, width * 0.3f);
        float e = FTheme.ease(detailT);
        float x = width - 16f - w + (1f - e) * 24f;
        float y = 16f;
        boolean admin = GpsData.admin && !PIN.equals(l.id) && !l.id.startsWith("wp:") && !l.id.startsWith("h:");
        boolean isWp = l.id.startsWith("wp:");
        boolean isPin = PIN.equals(l.id);
        List<String> desc = wrap(l.desc == null ? "" : l.desc, 7f, w - 32f, 3);
        float h = 150f + desc.size() * 11f + (admin ? 34f : 0f) + (isWp || isPin ? 34f : 0f);
        Gfx.alpha = Math.max(0.02f, e);
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        Gfx.rrect(g, x + 16, y + 16, 3.5f, 34, 1.7f, l.color);
        tx(g, clip(l.name, w - 100f, 11f, true), x + 28, y + 30, 11f, FTheme.TEXT);
        pill(g, clip(l.catName.isEmpty() ? "Punct" : l.catName, w - 100f, 6.4f, true), x + 28, y + 36, FTheme.GOLD);
        iconBtn(g, "gd-x", "close", x + w - 34, y + 12, 20, false, mx, my, () -> selected = null);
        float yy = y + 62f;
        for (String s : desc) {
            t(g, s, x + 16, yy + 8, 7f, FTheme.MUTED);
            yy += 11f;
        }
        yy += 6f;
        FTheme.divider(g, x + 16, yy, w - 32);
        yy += 16f;
        FTheme.caption(g, "DISTANȚĂ", x + 16, yy, FTheme.FAINT);
        tr(g, distText(l.x, l.z).isEmpty() ? "—" : distText(l.x, l.z), x + w - 16, yy, 8f, FTheme.TEXT);
        yy += 16f;
        FTheme.caption(g, "COORDONATE", x + 16, yy, FTheme.FAINT);
        tr(g, Math.round(l.x) + ", " + Math.round(l.z), x + w - 16, yy, 8f, FTheme.TEXT);
        yy += 14f;
        boolean target = GpsNav.isTarget(l.id);
        final GpsData.Loc fl = l;
        float bw = w - 32f;
        btn(g, "gd-nav", target ? "Anulează navigarea" : "Navighează", target ? "close" : "nav", x + 16, yy, bw - (canFav(l) ? 40f : 0f), 30,
            target ? FUi.DANGER : FUi.PRIMARY, true, mx, my, () -> navTo(fl));
        if (canFav(l)) {
            boolean fav = GpsPrefs.fav.contains(l.id);
            iconBtn(g, "gd-fav", fav ? "star" : "star-line", x + w - 16 - 30, yy, 30, fav, mx, my, () -> toggleFav(fl));
        }
        yy += 38f;
        if (isPin || isWp) {
            if (isPin) {
                btn(g, "gd-wp", "Salvează ca waypoint", "plus", x + 16, yy, bw, 28, FUi.SOFT, true, mx, my, () -> openWpAdd(fl.x, fl.z));
            } else {
                final String wid = l.id.substring(3);
                btn(g, "gd-del", "Șterge waypoint-ul", "trash", x + 16, yy, bw, 28, FUi.DANGER, true, mx, my, () -> {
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
            yy += 34f;
        }
        if (admin) {
            float hw = (bw - 8f) / 2f;
            btn(g, "gd-edit", "Editează", "pencil", x + 16, yy, hw, 26, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new MapEditorScreen(camX, camZ, zoom, MapEditorScreen.TAB_LOC, fl.id)));
            btn(g, "gd-tp", "Teleport", "send", x + 24 + hw, yy, hw, 26, FUi.SOFT, true, mx, my, () -> teleport(fl));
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
        float w = Math.min(380f, width - 40f);
        float h = 46f;
        float x = (width - w) / 2f;
        float y = height - 16f - 40f - 10f - h;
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

    // ------------------------------------------------------------------ controale + popovere

    private void controls(GuiGraphics g, int mx, int my) {
        float s = 30f;
        int n = 8;
        float w = n * (s + 4f) + 8f + 56f;
        float x = (width - w) / 2f;
        float y = height - 16f - 40f;
        FTheme.glass(g, x, y, w, 40f, 20f);
        zone(x, y, w, 40f);
        float cx = x + 8f;
        float cy = y + 5f;
        iconBtn(g, "gc-zo", "minus", cx, cy, s, false, mx, my, () -> zoomBy(1f / 1.3f, mapCx, mapCy));
        cx += s + 4f;
        tc(g, Math.round(zoom * 100f) + "%", cx + 14, y + 24f, 7.2f, FTheme.TEXT);
        cx += 28f;
        iconBtn(g, "gc-zi", "plus", cx, cy, s, false, mx, my, () -> zoomBy(1.3f, mapCx, mapCy));
        cx += s + 8f;
        iconBtn(g, "gc-me", "target", cx, cy, s, false, mx, my, this::centerOnPlayer);
        cx += s + 4f;
        iconBtn(g, "gc-all", "expand", cx, cy, s, false, mx, my, this::fitAll);
        cx += s + 4f;
        boolean zonesOn = GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault;
        iconBtn(g, "gc-zn", "shield", cx, cy, s, zonesOn, mx, my, () -> {
            GpsPrefs.showZones = !(GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault);
            GpsPrefs.save();
        });
        cx += s + 4f;
        iconBtn(g, "gc-ly", "layers", cx, cy, s, layersOpen, mx, my, () -> {
            layersOpen = !layersOpen;
            moreOpen = false;
        });
        cx += s + 4f;
        iconBtn(g, "gc-gr", "grid", cx, cy, s, GpsPrefs.grid, mx, my, () -> {
            GpsPrefs.grid = !GpsPrefs.grid;
            GpsPrefs.save();
        });
        cx += s + 4f;
        iconBtn(g, "gc-mo", "gear", cx, cy, s, moreOpen, mx, my, () -> {
            moreOpen = !moreOpen;
            layersOpen = false;
        });
    }

    private void popovers(GuiGraphics g, int mx, int my) {
        float w = 250f;
        float x = (width - w) / 2f + 40f;
        if (layersOpen) {
            int n = GpsScreen.LAYERS.length;
            float h = 40f + n * 26f;
            float y = height - 16f - 40f - 8f - h;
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
            float y = height - 16f - 40f - 8f - h;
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
            btn(g, "gm-cl", "GPS clasic", "list", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                () -> Minecraft.getInstance().setScreen(new GpsScreen()));
            yy += 34f;
            if (GpsData.admin) {
                btn(g, "gm-ed", "Editor hartă (admin)", "pencil", x + 12, yy, w - 24, 28, FUi.SOFT, true, mx, my,
                    () -> Minecraft.getInstance().setScreen(new MapEditorScreen(camX, camZ, zoom)));
            }
        }
    }

    // ------------------------------------------------------------------ waypoint nou

    private void wpDialog(GuiGraphics g, int mx, int my) {
        hit(0, 0, width, height, () -> { });
        Gfx.rrect(g, 0, 0, width, height, 0, FTheme.alpha(0x05070B, 170));
        float w = 340f;
        float h = 190f;
        float x = (width - w) / 2f;
        float y = (height - h) / 2f;
        FTheme.glass(g, x, y, w, h, FTheme.R_LG);
        zone(x, y, w, h);
        tx(g, "Waypoint nou", x + 20, y + 32, 12f, FTheme.TEXT);
        t(g, Math.round(wpX) + ", " + Math.round(wpZ), x + 21, y + 46, 7f, FTheme.MUTED);
        FTheme.caption(g, "NUME", x + 20, y + 68, FTheme.FAINT);
        boolean f = focused("wpn");
        FTheme.panel(g, x + 20, y + 74, w - 40, 26, 8f, FTheme.BG, f ? FTheme.accent : FTheme.LINE);
        boolean caret = f && (System.currentTimeMillis() / 500) % 2 == 0;
        String v = text("wpn");
        if (v.isEmpty() && !f) t(g, "ex. Casa mea", x + 30, y + 91, 7.4f, FTheme.FAINT);
        else t(g, clip(v, w - 64f, 7.8f, false) + (caret ? "|" : ""), x + 30, y + 91, 7.8f, FTheme.TEXT);
        hit((int) (x + 20), (int) (y + 74), (int) (w - 40), 26, () -> focusField("wpn", 32));
        t(g, "Partajat cu toți jucătorii", x + 20, y + 124, 7.2f, FTheme.TEXT);
        FUi.toggle(g, "wp-sh", x + w - 20 - 34, y + 111, wpShared, mx, my);
        hit((int) (x + w - 56), (int) (y + 109), 40, 22, () -> wpShared = !wpShared);
        btn(g, "wp-no", "Anulează", null, x + 20, y + h - 42, 110, 28, FUi.SOFT, true, mx, my, () -> {
            wpAdd = false;
            blur();
        });
        btn(g, "wp-ok", "Salvează", "check", x + w - 20 - 130, y + h - 42, 130, 28, FUi.PRIMARY, true, mx, my, this::saveWp);
    }

    /** Animatiile GPS-ului respecta setarea globala de miscare. */
    private static final class Motion0 {
        static boolean on() {
            return !ro.solarstudios.flowcity.client.ui.Motion.still();
        }
    }
}
