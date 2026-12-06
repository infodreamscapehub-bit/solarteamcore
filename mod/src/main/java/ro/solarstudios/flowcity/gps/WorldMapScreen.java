package ro.solarstudios.flowcity.gps;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;

/**
 * World Map: harta lumii pe tot ecranul, in stilul cartografic al meniului de pauza dintr-un joc open-world (design original).
 * Foloseste aceleasi date ca GPS-ul existent: dalele hartii scanate din chunk-uri (GpsMap), drumurile cu nume (RoadNet), zonele si
 * locatiile serverului (GpsData) si waypoint-urile salvate pe server (GpsWps), deci waypoint-urile existente raman. Pastreaza din
 * sistemul GPS: meniul pe click dreapta, dublu click = traseu, traseul si destinatia (GpsNav).
 */
public final class WorldMapScreen extends FlowScreen {
    // paleta plata, fara gradient si fara neon
    private static final int PANEL = 0xEE12161D;
    private static final int LINE = 0xFF2B323D;
    private static final int TEXT = 0xFFE9ECF0;
    private static final int MUTED = 0xFF9BA4B0;
    private static final int FAINT = 0xFF626B77;
    private static final int HOVER = 0xFF1E2530;
    private static final int GOLD = 0xFFE6B94A;
    private static final int BAD = 0xFFD9625A;

    private double camX;
    private double camZ;
    private float zoom;

    private final List<float[]> panels = new ArrayList<>();
    private List<GpsData.Loc> locs = new ArrayList<>();
    private int locFrame = 1000;

    // selectie
    private String selWpId = "";
    private boolean selWpShared;
    private String selLocId = "";

    // interactiune pe harta
    private boolean pressed;
    private double pressX;
    private double pressY;
    private boolean moved;
    private GpsWps.Wp dragWp;
    private double dragWx;
    private double dragWz;
    private String lastClickKey = "";
    private long lastClickAt;
    private int listScroll;
    private float time;

    // meniu click dreapta
    private boolean menuOpen;
    private float menuX;
    private float menuY;
    private final List<String> menuLabels = new ArrayList<>();
    private final List<Runnable> menuActions = new ArrayList<>();

    // editor
    private GpsWps.Wp edit;
    private String editId = "";
    private boolean editNew;
    private int editCat;
    private final EditBox fName = field("Nume waypoint", 32, null);
    private final EditBox fX = field("X", 10, null);
    private final EditBox fY = field("Y", 10, null);
    private final EditBox fZ = field("Z", 10, null);
    private GpsWps.Wp confirmDel;

    public WorldMapScreen() {
        super("World Map", 4000, 4000);
        GpsPrefs.load();
        Minecraft mc = Minecraft.getInstance();
        zoom = WorldMapRules.clampZoom(GpsPrefs.zoom > 0f ? GpsPrefs.zoom : (float) GpsData.defaultZoom);
        if (mc.player != null) {
            camX = mc.player.getX();
            camZ = mc.player.getZ();
        }
        if (!GpsData.loaded) GpsClient.requestConfig();
        if (GpsNav.active && GpsNav.id.startsWith("wp:")) selWpId = GpsNav.id.substring(3);
    }

    public void dataChanged() {
        locFrame = 1000;
    }

    public void say(String msg) {
        toast(msg, false);
    }

    @Override
    protected boolean framed() {
        return false;
    }

    @Override
    protected List<EditBox> fields() {
        List<EditBox> l = new ArrayList<>(4);
        if (edit != null) {
            l.add(fName);
            l.add(fX);
            l.add(fY);
            l.add(fZ);
        }
        return l;
    }

    @Override
    protected void onEnter(EditBox f) {
        saveEdit();
    }

    @Override
    public void removed() {
        GpsPrefs.zoom = zoom;
        GpsPrefs.save();
        GpsMap.flush();
        super.removed();
    }

    // ------------------------------------------------------------------ transformari

    private float sx(double wx) {
        return (float) (width / 2.0 + (wx - camX) * zoom);
    }

    private float sy(double wz) {
        return (float) (height / 2.0 + (wz - camZ) * zoom);
    }

    private double wxOf(double mx) {
        return camX + (mx - width / 2.0) / zoom;
    }

    private double wzOf(double my) {
        return camZ + (my - height / 2.0) / zoom;
    }

    // ------------------------------------------------------------------ date

    private boolean legendOn(String cat) {
        return GpsPrefs.layerOn("wm_" + cat);
    }

    private static boolean canEdit(GpsWps.Wp w) {
        return !w.shared || GpsData.admin;
    }

    private GpsWps.Wp wpById(String id, boolean shared) {
        if (id.isEmpty()) return null;
        for (GpsWps.Wp w : shared ? GpsWps.shared : GpsWps.mine) if (w.id.equals(id)) return w;
        return null;
    }

    private GpsWps.Wp selWp() {
        return wpById(selWpId, selWpShared);
    }

    private GpsData.Loc selLoc() {
        if (selLocId.isEmpty()) return null;
        for (GpsData.Loc l : locs) if (l.id.equals(selLocId)) return l;
        return null;
    }

    private void refreshLocs(Minecraft mc) {
        if (++locFrame < 30) return;
        locFrame = 0;
        String dim = GpsData.dimOf(mc);
        List<GpsData.Loc> out = new ArrayList<>();
        for (GpsData.Loc l : GpsData.all()) {
            if (l.hidden || !l.enabled || !l.dim.equals(dim)) continue;
            out.add(l);
        }
        locs = out;
    }

    private static String catOf(GpsData.Loc l) {
        return WorldMapRules.catOfLoc(l.cat, l.icon, GpsData.locLayer(l));
    }

    private List<GpsWps.Wp> visibleWps(Minecraft mc) {
        String dim = GpsData.dimOf(mc);
        List<GpsWps.Wp> out = new ArrayList<>();
        for (GpsWps.Wp w : GpsWps.all()) {
            if (w.enabled && w.dim.equals(dim) && legendOn(WorldMapRules.catOfIcon(w.icon))) out.add(w);
        }
        return out;
    }

    private double dist(double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? -1 : Math.hypot(x - mc.player.getX(), z - mc.player.getZ());
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void draw(GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        panels.clear();
        time += 0.05f;
        refreshLocs(mc);
        boolean modal = edit != null || menuOpen || confirmDel != null;
        int hx = modal ? -9999 : mx;
        int hy = modal ? -9999 : my;

        drawMap(g, mc, hx, hy);
        drawTitle(g, hx, hy);
        drawRoutePill(g, mc, hx, hy);
        drawSelected(g, mc, hx, hy);
        drawSaved(g, mc, hx, hy);
        drawLegend(g, mc, hx, hy);
        drawControls(g, hx, hy);
        // coordonatele cursorului
        if (!modal || edit == null) {
            String co = "X " + Math.round(wxOf(mx)) + "   Z " + Math.round(wzOf(my));
            Gfx.textS(g, co, 16, height - 12, 7.6f, MUTED, 0, true, 0.2f);
        }
        if (confirmDel != null) drawConfirm(g, mx, my);
        else if (edit != null) drawEditor(g, mx, my);
        else if (menuOpen) drawMenu(g, mx, my);
        else drawHoverTip(g, mc, mx, my);
    }

    private void drawMap(GuiGraphics g, Minecraft mc, int mx, int my) {
        Gfx.rrect(g, 0, 0, width, height, 0, 0xFF0F1823);
        GpsMap.draw(g, camX, camZ, zoom, width / 2f, height / 2f, width, height, 1f);
        // un singur strat translucid care uneste culorile terenului (aspect de harta tiparita)
        Gfx.rrect(g, 0, 0, width, height, 0, 0x2A1B2A40);
        if (GpsPrefs.showZones != null ? GpsPrefs.showZones : GpsData.showZonesDefault) drawZones(g, mc);
        if (GpsPrefs.layerOn("roads") && RoadNet.hasRoads()) {
            float w = Math.max(1.4f, Math.min(4.2f, zoom * 1.7f));
            // contur inchis + miez deschis: drumurile se citesc pe orice teren
            RoadDraw.network(g, RoadNet.live, camX, camZ, zoom, width / 2f, height / 2f, width, height, 0xDD141A24, w + 2.2f, false, null);
            RoadDraw.network(g, RoadNet.live, camX, camZ, zoom, width / 2f, height / 2f, width, height, 0xFFEDE8D8, w, false, null);
            RoadDraw.names(g, RoadNet.live, camX, camZ, zoom, width / 2f, height / 2f, width, height);
        }
        drawRoute(g, mc);
        drawMarkers(g, mc);
        drawPlayer(g, mc);
    }

    private void drawZones(GuiGraphics g, Minecraft mc) {
        String dim = GpsData.dimOf(mc);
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
                Gfx.line(g, sx(z.px[i]), sy(z.pz[i]), sx(z.px[i + 1]), sy(z.pz[i + 1]), 1.3f, z.outline);
            }
            if (z.px.length > 1) {
                Gfx.line(g, sx(z.px[z.px.length - 1]), sy(z.pz[z.pz.length - 1]), sx(z.px[0]), sy(z.pz[0]), 1.3f, z.outline);
            }
            // numele cartierului, cu litere majuscule distantate, direct pe harta
            if (zoom >= 0.22f && zoom <= 3f) {
                float lx = sx((z.minX + z.maxX) / 2f);
                float ly = sy((z.minZ + z.maxZ) / 2f);
                if (lx > 0 && lx < width && ly > 0 && ly < height) {
                    Gfx.textS(g, z.name.toUpperCase(java.util.Locale.ROOT), lx, ly, 8.4f, 0xCCF2F4F7, 1, true, 1.6f);
                }
            }
        }
    }

    private void drawRoute(GuiGraphics g, Minecraft mc) {
        if (!GpsNav.active || !GpsNav.dim.equals(GpsData.dimOf(mc))) return;
        List<double[]> path = GpsNav.route.path(mc.player.getX(), mc.player.getZ(), GpsNav.x, GpsNav.z);
        int rc = GpsPrefs.routeColor();
        for (int i = 0; i + 1 < path.size(); i++) {
            float ax = sx(path.get(i)[0]);
            float ay = sy(path.get(i)[1]);
            float bx = sx(path.get(i + 1)[0]);
            float by = sy(path.get(i + 1)[1]);
            if ((ax < -40 && bx < -40) || (ax > width + 40 && bx > width + 40)) continue;
            if ((ay < -40 && by < -40) || (ay > height + 40 && by > height + 40)) continue;
            Gfx.line(g, ax, ay, bx, by, 6.5f, 0xDD141A24);
            Gfx.line(g, ax, ay, bx, by, 4f, rc);
        }
    }

    private void drawMarkers(GuiGraphics g, Minecraft mc) {
        float u = Math.max(3.4f, Math.min(5.2f, 2.9f + zoom * 0.9f));
        GpsData.Loc sl = selLoc();
        for (GpsData.Loc l : locs) {
            if (!legendOn(catOf(l))) continue;
            float x = sx(l.x);
            float y = sy(l.z);
            if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
            float uu = u * l.size / 100f;
            GpsIcons.pin(g, l.icon, x, y, uu, l.color, 1f, GpsNav.isTarget(l.id) || l == sl);
            if (zoom >= 1.0f || l == sl) Gfx.textS(g, clip(l.name, 6.6f, 100f), x, y + uu * 1.6f + 7.5f, 6.6f, 0xFFF2F4F7, 1, true, 0.2f);
        }
        GpsWps.Wp sw = selWp();
        for (GpsWps.Wp w : visibleWps(mc)) {
            if (dragWp == w && moved) continue;
            float x = sx(w.x);
            float y = sy(w.z);
            if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
            boolean sel = w == sw;
            if (sel) {
                float ph = (time % 1.6f) / 1.6f;
                Gfx.ring(g, x, y, u * 1.5f + ph * 10f, u * 1.5f + 1.2f + ph * 10f, Gfx.fade(w.color, 0.7f * (1f - ph)), Gfx.fade(w.color, 0.7f * (1f - ph)));
            }
            GpsIcons.pin(g, w.icon, x, y, u * (sel ? 1.2f : 0.95f), w.color, 1f, sel || GpsNav.isTarget("wp:" + w.id));
            if (zoom >= 0.7f || sel) Gfx.textS(g, clip(w.name, 7f, 120f), x, y + u * 1.5f + 8f, 7f, 0xFFFFFFFF, 1, true, 0.2f);
        }
        if (dragWp != null && moved) {
            float x = (float) pressCurX;
            float y = (float) pressCurY;
            GpsIcons.pin(g, dragWp.icon, x, y, u * 1.2f, dragWp.color, 0.9f, true);
        }
        if (GpsNav.active && GpsNav.dim.equals(GpsData.dimOf(mc)) && !GpsNav.id.startsWith("wp:")) {
            boolean listed = false;
            for (GpsData.Loc l : locs) if (l.id.equals(GpsNav.id)) listed = true;
            if (!listed) GpsIcons.pin(g, "pin", sx(GpsNav.x), sy(GpsNav.z), u * 1.1f, GpsNav.color, 1f, true);
        }
    }

    private double pressCurX;
    private double pressCurY;

    private void drawPlayer(GuiGraphics g, Minecraft mc) {
        float x = sx(mc.player.getX());
        float y = sy(mc.player.getZ());
        if (x < -20 || y < -20 || x > width + 20 || y > height + 20) return;
        Gfx.disc(g, x, y, 9f, 0xAA0E131A);
        double ang = Math.PI + Math.toRadians(mc.player.getYRot());
        GpsIcons.arrow(g, x, y, 7f, ang, 0xFFFFFFFF, GOLD);
    }

    // ------------------------------------------------------------------ panouri

    private void panel(GuiGraphics g, float x, float y, float w, float h) {
        Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 3f, LINE);
        Gfx.rrect(g, x, y, w, h, 3f, PANEL);
        panels.add(new float[] {x - 1, y - 1, w + 2, h + 2});
    }

    private static boolean in(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void hitF(float x, float y, float w, float h, Runnable r) {
        hit(Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)), r);
    }

    /** Buton plat: text, fundal care se aprinde la hover. */
    private void btn(GuiGraphics g, String label, float x, float y, float w, float h, int mx, int my, boolean on, int fg, Runnable r) {
        boolean hv = on && in(mx, my, x, y, w, h);
        Gfx.rrect(g, x, y, w, h, 2.5f, hv ? 0xFF2A3341 : (on ? HOVER : 0xFF171C24));
        Gfx.text(g, label, x + w / 2f, y + h / 2f + 2.8f, 7.6f, on ? fg : FAINT, 1, true, 0.3f);
        if (on) hitF(x, y, w, h, r);
    }

    private void drawTitle(GuiGraphics g, int mx, int my) {
        panel(g, 14, 14, 188, 24);
        Gfx.text(g, "FLOWCITY", 24, 30, 9f, TEXT, 0, true, 1.6f);
        Gfx.text(g, "HARTA", 88, 30, 7.6f, FAINT, 0, true, 1.4f);
        btn(g, "X", 14 + 188 - 26, 16, 22, 20, mx, my, true, MUTED, this::onClose);
    }

    private void drawRoutePill(GuiGraphics g, Minecraft mc, int mx, int my) {
        if (!GpsNav.active) return;
        double d = GpsNav.distance(mc);
        String t = "GPS  " + GpsNav.name + (d >= 0 ? "  -  " + GpsNav.fmtDist(d) : "");
        float w = Math.min(width - 460f, Gfx.width(t, 8f, true) + 100f);
        if (w < 150f) return;
        float x = (width - w) / 2f;
        panel(g, x, 14, w, 24);
        Gfx.text(g, clip(t, 8f, w - 96f), x + 10, 30, 8f, TEXT, 0, true, 0.2f);
        btn(g, "OPREȘTE", x + w - 76, 16, 70, 20, mx, my, true, BAD, GpsNav::clear);
    }

    private void drawSelected(GuiGraphics g, Minecraft mc, int mx, int my) {
        GpsWps.Wp w = selWp();
        GpsData.Loc l = w == null ? selLoc() : null;
        if (w == null && l == null) return;
        String name = w != null ? w.name : l.name;
        double x = w != null ? w.x : l.x;
        double z = w != null ? w.z : l.z;
        int color = w != null ? w.color : l.color;
        String icon = w != null ? w.icon : l.icon;
        String cat = w != null ? WorldMapRules.catOfIcon(w.icon) : catOf(l);
        String catName = WorldMapRules.CAT_NAMES[WorldMapRules.indexOf(cat)];
        float px = 14;
        float py = 46;
        float pw = 262;
        float ph = 84;
        panel(g, px, py, pw, ph);
        GpsIcons.pin(g, icon, px + 22, py + 24, 4.6f, color, 1f, false);
        Gfx.text(g, clip(name, 10.4f, pw - 60f), px + 42, py + 22, 10.4f, TEXT, 0, true, 0.1f);
        String yTxt = w != null ? "   Y " + Math.round(w.y) : "";
        Gfx.text(g, "X " + Math.round(x) + yTxt + "   Z " + Math.round(z), px + 42, py + 36, 7.8f, MUTED, 0, true, 0.2f);
        double d = dist(x, z);
        Gfx.text(g, catName + (d >= 0 ? "  -  " + GpsNav.fmtDist(d) : "") + (w != null && w.shared ? "  -  partajat" : ""), px + 42, py + 48, 7.4f, FAINT, 0, true, 0.2f);
        float by = py + ph - 26;
        final String id = w != null ? "wp:" + w.id : l.id;
        final String nm = name;
        final double fx = x;
        final double fz = z;
        final int fc = color;
        boolean isTarget = GpsNav.isTarget(id);
        btn(g, isTarget ? "OPREȘTE GPS" : "GPS", px + 8, by, 70, 20, mx, my, true, GOLD, () -> {
            if (isTarget) GpsNav.clear();
            else GpsNav.set(id, nm, fx, fz, GpsData.dimOf(Minecraft.getInstance()), fc);
        });
        if (w != null && canEdit(w)) {
            final GpsWps.Wp fw = w;
            btn(g, "EDITEAZĂ", px + 82, by, 62, 20, mx, my, true, TEXT, () -> openEdit(fw));
            btn(g, w.enabled ? "ASCUNDE" : "AFIȘEAZĂ", px + 148, by, 58, 20, mx, my, true, TEXT, () -> toggleWp(fw));
            btn(g, "ȘTERGE", px + 210, by, 46, 20, mx, my, true, BAD, () -> confirmDel = fw);
        }
    }

    private void drawSaved(GuiGraphics g, Minecraft mc, int mx, int my) {
        List<GpsWps.Wp> all = GpsWps.all();
        int rows = Math.min(11, Math.max(1, all.size()));
        float pw = 204;
        float ph = 38 + rows * 17 + 8;
        float px = width - 14 - pw;
        float py = 14;
        panel(g, px, py, pw, ph);
        Gfx.text(g, "LOCAȚII SALVATE", px + 10, py + 17, 8f, TEXT, 0, true, 1.2f);
        Gfx.text(g, String.valueOf(all.size()), px + pw - 10, py + 17, 7.6f, FAINT, 2, true, 0f);
        btn(g, "+ WAYPOINT AICI", px + 8, py + 22, pw - 16, 14, mx, my, true, GOLD, this::newHere);
        int maxScroll = Math.max(0, all.size() - rows);
        listScroll = Math.max(0, Math.min(maxScroll, listScroll));
        if (all.isEmpty()) Gfx.text(g, "Niciun waypoint salvat.", px + 10, py + 38 + 12, 7.6f, FAINT, 0, true, 0f);
        for (int i = 0; i < rows && i + listScroll < all.size(); i++) {
            final GpsWps.Wp w = all.get(i + listScroll);
            float ry = py + 38 + i * 17;
            boolean sel = w.id.equals(selWpId) && w.shared == selWpShared;
            boolean hv = in(mx, my, px + 4, ry, pw - 8, 16);
            if (sel || hv) Gfx.rrect(g, px + 4, ry, pw - 8, 16, 2.5f, sel ? 0xFF2A3341 : HOVER);
            Gfx.disc(g, px + 16, ry + 8, 4.4f, w.enabled ? w.color : 0xFF3A414C);
            Gfx.text(g, clip(w.name, 7.6f, pw - 70f), px + 26, ry + 11, 7.6f, w.enabled ? TEXT : FAINT, 0, true, 0f);
            hitF(px + 4, ry, pw - 34, 16, () -> {
                selWpId = w.id;
                selWpShared = w.shared;
                selLocId = "";
                camX = w.x;
                camZ = w.z;
            });
            if (canEdit(w)) {
                // ochiul: afiseaza / ascunde pe harta
                float ex = px + pw - 22;
                Gfx.rrect(g, ex, ry + 3, 14, 10, 5f, w.enabled ? 0xFF8FA0B5 : 0xFF343B46);
                Gfx.disc(g, ex + (w.enabled ? 9f : 5f), ry + 8, 3f, 0xFF12161D);
                hitF(ex - 2, ry, 18, 16, () -> toggleWp(w));
            }
        }
        if (all.size() > rows) {
            float th = rows * 17;
            float bh = Math.max(14f, th * rows / all.size());
            float by = py + 38 + (th - bh) * (maxScroll == 0 ? 0 : (float) listScroll / maxScroll);
            Gfx.rrect(g, px + pw - 4, by, 2, bh, 1f, 0xFF3A414C);
        }
    }

    private void drawLegend(GuiGraphics g, Minecraft mc, int mx, int my) {
        int[] counts = new int[WorldMapRules.CAT_IDS.length];
        for (GpsData.Loc l : locs) counts[WorldMapRules.indexOf(catOf(l))]++;
        String dim = GpsData.dimOf(mc);
        for (GpsWps.Wp w : GpsWps.all()) if (w.enabled && w.dim.equals(dim)) counts[WorldMapRules.indexOf(WorldMapRules.catOfIcon(w.icon))]++;
        float pw = 152;
        float ph = 26 + WorldMapRules.CAT_IDS.length * 16 + 6;
        float px = 14;
        float py = height - 30 - ph;
        panel(g, px, py, pw, ph);
        Gfx.text(g, "LEGENDĂ", px + 10, py + 16, 8f, TEXT, 0, true, 1.2f);
        for (int i = 0; i < WorldMapRules.CAT_IDS.length; i++) {
            final String id = WorldMapRules.CAT_IDS[i];
            float ry = py + 22 + i * 16;
            boolean on = legendOn(id);
            if (in(mx, my, px + 4, ry, pw - 8, 15)) Gfx.rrect(g, px + 4, ry, pw - 8, 15, 2.5f, HOVER);
            Gfx.disc(g, px + 17, ry + 7.5f, 4.6f, on ? WorldMapRules.CAT_COLORS[i] : 0xFF3A414C);
            Gfx.text(g, WorldMapRules.CAT_NAMES[i], px + 28, ry + 10.5f, 7.8f, on ? TEXT : FAINT, 0, true, 0f);
            Gfx.text(g, String.valueOf(counts[i]), px + pw - 12, ry + 10.5f, 7.2f, FAINT, 2, true, 0f);
            hitF(px + 4, ry, pw - 8, 15, () -> GpsPrefs.toggleLayer("wm_" + id));
        }
    }

    private void drawControls(GuiGraphics g, int mx, int my) {
        float y = height - 14 - 26;
        float x = width - 14 - 26;
        panels.add(new float[] {x - 2, y - 2, 30, 30});
        btn(g, "+", x, y, 26, 26, mx, my, true, TEXT, () -> zoomAt(width / 2.0, height / 2.0, 1.25f));
        x -= 30;
        panels.add(new float[] {x - 2, y - 2, 30, 30});
        btn(g, "-", x, y, 26, 26, mx, my, true, TEXT, () -> zoomAt(width / 2.0, height / 2.0, 0.8f));
        x -= 30;
        panels.add(new float[] {x - 2, y - 2, 30, 30});
        btn(g, "◎", x, y, 26, 26, mx, my, true, GOLD, this::centerOnPlayer);
        x -= 92;
        panels.add(new float[] {x - 2, y - 2, 90, 30});
        btn(g, "HARTA EGK", x, y, 88, 26, mx, my, true, MUTED, () -> Minecraft.getInstance().setScreen(new GpsScreen()));
    }

    private void drawHoverTip(GuiGraphics g, Minecraft mc, int mx, int my) {
        for (float[] p : panels) if (in(mx, my, p[0], p[1], p[2], p[3])) return;
        Object o = pick(mc, mx, my);
        if (o == null) return;
        String name = o instanceof GpsWps.Wp ? ((GpsWps.Wp) o).name : ((GpsData.Loc) o).name;
        float w = Gfx.width(name, 8f, true) + 16f;
        float x = Math.min(mx + 14f, width - w - 6f);
        float y = Math.min(my + 14f, height - 30f);
        Gfx.rrect(g, x - 1, y - 1, w + 2, 22, 3f, LINE);
        Gfx.rrect(g, x, y, w, 20, 3f, PANEL);
        Gfx.text(g, name, x + 8, y + 14, 8f, TEXT, 0, true, 0f);
    }

    private String clip(String s, float size, float maxW) {
        if (Gfx.width(s, size, true) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Gfx.width(t + "…", size, true) > maxW) t = t.substring(0, t.length() - 1);
        return t + "…";
    }

    // ------------------------------------------------------------------ meniu click dreapta

    private void drawMenu(GuiGraphics g, int mx, int my) {
        float w = 176;
        float h = menuLabels.size() * 18 + 8;
        float x = Math.max(4, Math.min(menuX, width - w - 4));
        float y = Math.max(4, Math.min(menuY, height - h - 4));
        hitF(0, 0, width, height, () -> menuOpen = false);
        Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 3f, LINE);
        Gfx.rrect(g, x, y, w, h, 3f, PANEL);
        for (int i = 0; i < menuLabels.size(); i++) {
            final int idx = i;
            float ry = y + 4 + i * 18;
            if (in(mx, my, x + 3, ry, w - 6, 17)) Gfx.rrect(g, x + 3, ry, w - 6, 17, 2.5f, 0xFF2A3341);
            Gfx.text(g, menuLabels.get(i), x + 12, ry + 12, 8f, TEXT, 0, true, 0f);
            hitF(x + 3, ry, w - 6, 17, () -> {
                menuOpen = false;
                menuActions.get(idx).run();
            });
        }
    }

    private void openMenu(Minecraft mc, double mx, double my) {
        menuLabels.clear();
        menuActions.clear();
        menuX = (float) mx;
        menuY = (float) my;
        final double wx = wxOf(mx);
        final double wz = wzOf(my);
        Object o = pick(mc, mx, my);
        final String dim = GpsData.dimOf(mc);
        if (o instanceof GpsWps.Wp) {
            final GpsWps.Wp w = (GpsWps.Wp) o;
            selWpId = w.id;
            selWpShared = w.shared;
            selLocId = "";
            add("Traseu GPS", () -> GpsNav.set("wp:" + w.id, w.name, w.x, w.z, dim, w.color));
            if (canEdit(w)) {
                add("Editează", () -> openEdit(w));
                add(w.enabled ? "Dezactivează" : "Activează", () -> toggleWp(w));
                add("Șterge", () -> confirmDel = w);
            }
        } else if (o instanceof GpsData.Loc) {
            final GpsData.Loc l = (GpsData.Loc) o;
            selLocId = l.id;
            selWpId = "";
            add("Traseu GPS", () -> GpsNav.set(l.id, l.name, l.x, l.z, dim, l.color));
            add("Waypoint aici", () -> openNew(l.x, mc.player.getY(), l.z));
        } else {
            add("Traseu GPS aici", () -> GpsNav.set("", "Punct pe hartă", wx, wz, dim, GOLD));
            add("Waypoint nou aici", () -> openNew(wx, mc.player.getY(), wz));
        }
        if (GpsNav.active) add("Oprește GPS", GpsNav::clear);
        add("Centrează pe mine", this::centerOnPlayer);
        menuOpen = true;
    }

    private void add(String label, Runnable r) {
        menuLabels.add(label);
        menuActions.add(r);
    }

    // ------------------------------------------------------------------ waypoint-uri

    private void toggleWp(GpsWps.Wp w) {
        w.enabled = !w.enabled;
        GpsWps.save(w);
    }

    private void newHere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) openNew(mc.player.getX(), mc.player.getY(), mc.player.getZ());
    }

    private void openNew(double x, double y, double z) {
        if (GpsWps.mine.size() >= GpsWps.max) {
            toast("Ai atins limita de " + GpsWps.max + " waypoint-uri.", true);
            return;
        }
        edit = new GpsWps.Wp();
        edit.name = "Waypoint " + (GpsWps.mine.size() + 1);
        edit.x = Math.round(x);
        edit.y = Math.round(y);
        edit.z = Math.round(z);
        edit.dim = GpsData.dimOf(Minecraft.getInstance());
        edit.color = WorldMapRules.CAT_COLORS[0];
        edit.icon = "pin";
        editId = "";
        editNew = true;
        editCat = 0;
        fillFields();
    }

    private void openEdit(GpsWps.Wp src) {
        edit = new GpsWps.Wp();
        edit.id = src.id;
        edit.name = src.name;
        edit.x = src.x;
        edit.y = src.y;
        edit.z = src.z;
        edit.dim = src.dim;
        edit.color = src.color;
        edit.icon = src.icon;
        edit.label = src.label;
        edit.enabled = src.enabled;
        edit.shared = src.shared;
        editId = src.id;
        editNew = false;
        editCat = WorldMapRules.indexOf(WorldMapRules.catOfIcon(src.icon));
        fillFields();
    }

    private void fillFields() {
        fName.setValue(edit.name);
        fX.setValue(String.valueOf(Math.round(edit.x)));
        fY.setValue(String.valueOf(Math.round(edit.y)));
        fZ.setValue(String.valueOf(Math.round(edit.z)));
        focus(fName, true);
    }

    private void closeEdit() {
        edit = null;
        for (EditBox f : new EditBox[] {fName, fX, fY, fZ}) focus(f, false);
    }

    private void saveEdit() {
        if (edit == null) return;
        String n = fName.getValue().trim();
        if (n.isEmpty()) {
            toast("Pune un nume waypoint-ului.", true);
            return;
        }
        Double x = WorldMapRules.parseCoord(fX.getValue());
        Double y = WorldMapRules.parseCoord(fY.getValue());
        Double z = WorldMapRules.parseCoord(fZ.getValue());
        if (x == null || y == null || z == null) {
            toast("Coordonate invalide.", true);
            return;
        }
        GpsWps.save(editId, n, x, y, z, edit.dim, edit.color, edit.icon, edit.label, edit.enabled, edit.shared);
        toast(editNew ? "Waypoint salvat." : "Waypoint actualizat.", false);
        closeEdit();
    }

    private void drawEditor(GuiGraphics g, int mx, int my) {
        Gfx.rrect(g, 0, 0, width, height, 0, 0x99080A0E);
        hitF(0, 0, width, height, () -> {});
        float w = 372;
        float h = 316;
        float x = (width - w) / 2f;
        float y = (height - h) / 2f;
        Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 4f, LINE);
        Gfx.rrect(g, x, y, w, h, 4f, 0xFF12161D);
        hitF(x, y, w, h, () -> {});
        float cx = x + 16;
        float cw = w - 32;
        Gfx.text(g, editNew ? "WAYPOINT NOU" : "EDITARE WAYPOINT", cx, y + 24, 9.4f, TEXT, 0, true, 1.4f);
        // nume
        Gfx.text(g, "Nume", cx, y + 44, 7.2f, FAINT, 0, true, 0.6f);
        drawField(g, fName, Math.round(cx), Math.round(y + 50), Math.round(cw), 18, mx, my);
        // categorie
        Gfx.text(g, "Categorie", cx, y + 86, 7.2f, FAINT, 0, true, 0.6f);
        float chx = cx;
        for (int i = 0; i < WorldMapRules.CAT_IDS.length; i++) {
            final int ci = i;
            float cwid = (cw - 5 * 4) / 6f;
            boolean sel = i == editCat;
            boolean hv = in(mx, my, chx, y + 92, cwid, 18);
            Gfx.rrect(g, chx, y + 92, cwid, 18, 2.5f, sel ? 0xFF2F3947 : (hv ? HOVER : 0xFF171C24));
            if (sel) Gfx.rrect(g, chx + 2, y + 108, cwid - 4, 2, 1f, WorldMapRules.CAT_COLORS[i]);
            Gfx.text(g, WorldMapRules.CAT_NAMES[i], chx + cwid / 2f, y + 104, 7f, sel ? TEXT : MUTED, 1, true, 0f);
            hitF(chx, y + 92, cwid, 18, () -> {
                editCat = ci;
                if (!java.util.Arrays.asList(WorldMapRules.CAT_ICONS[ci]).contains(edit.icon)) edit.icon = WorldMapRules.CAT_ICONS[ci][0];
                edit.color = WorldMapRules.CAT_COLORS[ci];
            });
            chx += cwid + 4;
        }
        // iconita
        Gfx.text(g, "Iconiță", cx, y + 126, 7.2f, FAINT, 0, true, 0.6f);
        String[] icons = WorldMapRules.CAT_ICONS[editCat];
        for (int i = 0; i < icons.length; i++) {
            final String ic = icons[i];
            float ix = cx + (i % 12) * 26.4f;
            float iy = y + 132 + (i / 12) * 28;
            boolean sel = ic.equals(edit.icon);
            boolean hv = in(mx, my, ix, iy, 24, 24);
            Gfx.rrect(g, ix, iy, 24, 24, 2.5f, sel ? 0xFF2F3947 : (hv ? HOVER : 0xFF171C24));
            if (sel) Gfx.rrect(g, ix + 3, iy + 21, 18, 2, 1f, edit.color);
            GpsIcons.listIcon(g, ic, ix + 12, iy + 11, 18f, sel ? edit.color : 0xFF9BA4B0, 1f);
            hitF(ix, iy, 24, 24, () -> edit.icon = ic);
        }
        // culoare
        Gfx.text(g, "Culoare", cx, y + 194, 7.2f, FAINT, 0, true, 0.6f);
        for (int i = 0; i < GpsWps.PALETTE.length; i++) {
            final int col = GpsWps.PALETTE[i];
            float sx0 = cx + (i % 16) * 21.4f;
            float sy0 = y + 200;
            boolean sel = (col & 0xFFFFFF) == (edit.color & 0xFFFFFF);
            Gfx.rrect(g, sx0 - (sel ? 1.5f : 0f), sy0 - (sel ? 1.5f : 0f), sel ? 20f : 17f, sel ? 20f : 17f, 2f, sel ? 0xFFFFFFFF : 0xFF2B323D);
            Gfx.rrect(g, sx0, sy0, 17, 17, 2f, col);
            hitF(sx0, sy0, 18, 18, () -> edit.color = col);
        }
        // coordonate
        Gfx.text(g, "Coordonate", cx, y + 236, 7.2f, FAINT, 0, true, 0.6f);
        float fw = (cw - 16) / 3f;
        drawField(g, fX, Math.round(cx), Math.round(y + 242), Math.round(fw), 18, mx, my);
        drawField(g, fY, Math.round(cx + fw + 8), Math.round(y + 242), Math.round(fw), 18, mx, my);
        drawField(g, fZ, Math.round(cx + (fw + 8) * 2), Math.round(y + 242), Math.round(fw), 18, mx, my);
        // activ + butoane
        boolean en = edit.enabled;
        Gfx.rrect(g, cx, y + 274, 14, 14, 2.5f, en ? GOLD : 0xFF2B323D);
        Gfx.text(g, "Activ pe hartă", cx + 22, y + 285, 7.8f, TEXT, 0, true, 0f);
        hitF(cx, y + 272, 120, 18, () -> edit.enabled = !edit.enabled);
        float by = y + h - 28;
        btn(g, "SALVEAZĂ", x + w - 16 - 84, by - 2, 84, 22, mx, my, true, GOLD, this::saveEdit);
        btn(g, "ANULEAZĂ", x + w - 16 - 84 - 4 - 78, by - 2, 78, 22, mx, my, true, TEXT, this::closeEdit);
        if (!editNew) {
            final GpsWps.Wp target = wpById(editId, edit.shared);
            btn(g, "ȘTERGE", x + w - 16 - 84 - 4 - 78 - 4 - 62, by - 2, 62, 22, mx, my, target != null, BAD, () -> {
                confirmDel = target;
                closeEdit();
            });
        }
    }

    private void drawConfirm(GuiGraphics g, int mx, int my) {
        Gfx.rrect(g, 0, 0, width, height, 0, 0x99080A0E);
        hitF(0, 0, width, height, () -> {});
        float w = 300;
        float h = 96;
        float x = (width - w) / 2f;
        float y = (height - h) / 2f;
        Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 4f, LINE);
        Gfx.rrect(g, x, y, w, h, 4f, 0xFF12161D);
        hitF(x, y, w, h, () -> {});
        Gfx.text(g, "ȘTERGI WAYPOINT-UL?", x + 16, y + 26, 9f, TEXT, 0, true, 1.2f);
        Gfx.text(g, clip(confirmDel.name, 8.4f, w - 32f), x + 16, y + 46, 8.4f, MUTED, 0, true, 0f);
        final GpsWps.Wp d = confirmDel;
        btn(g, "DA, ȘTERGE", x + 16, y + h - 30, 110, 22, mx, my, true, BAD, () -> {
            GpsWps.delete(d);
            if (d.id.equals(selWpId)) selWpId = "";
            confirmDel = null;
            toast("Waypoint șters.", false);
        });
        btn(g, "ANULEAZĂ", x + w - 16 - 90, y + h - 30, 90, 22, mx, my, true, TEXT, () -> confirmDel = null);
    }

    // ------------------------------------------------------------------ comenzi harta

    private void zoomAt(double mx, double my, float factor) {
        double bx = wxOf(mx);
        double bz = wzOf(my);
        zoom = WorldMapRules.clampZoom(zoom * factor);
        camX = bx - (mx - width / 2.0) / zoom;
        camZ = bz - (my - height / 2.0) / zoom;
    }

    private void centerOnPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        camX = mc.player.getX();
        camZ = mc.player.getZ();
    }

    /** Waypoint-ul sau locatia de sub cursor (cel mai apropiat in 12 px), sau null. */
    private Object pick(Minecraft mc, double mx, double my) {
        Object best = null;
        float bd = 12f * 12f;
        for (GpsWps.Wp w : visibleWps(mc)) {
            float d = (float) ((sx(w.x) - mx) * (sx(w.x) - mx) + (sy(w.z) - my) * (sy(w.z) - my));
            if (d < bd) {
                bd = d;
                best = w;
            }
        }
        for (GpsData.Loc l : locs) {
            if (!legendOn(catOf(l))) continue;
            float d = (float) ((sx(l.x) - mx) * (sx(l.x) - mx) + (sy(l.z) - my) * (sy(l.z) - my));
            if (d < bd) {
                bd = d;
                best = l;
            }
        }
        return best;
    }

    private boolean overPanel(double mx, double my) {
        for (float[] p : panels) if (in(mx, my, p[0], p[1], p[2], p[3])) return true;
        return false;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Minecraft mc = Minecraft.getInstance();
        if (button == 1) {
            if (menuOpen) {
                menuOpen = false;
                return true;
            }
            if (edit != null || confirmDel != null || overPanel(mx, my)) return true;
            openMenu(mc, mx, my);
            return true;
        }
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (super.mouseClicked(mx, my, button)) return true;
        if (edit != null || confirmDel != null || menuOpen || overPanel(mx, my)) return true;
        pressed = true;
        moved = false;
        pressX = mx;
        pressY = my;
        pressCurX = mx;
        pressCurY = my;
        dragWp = null;
        Object o = pick(mc, mx, my);
        if (o instanceof GpsWps.Wp && canEdit((GpsWps.Wp) o)) dragWp = (GpsWps.Wp) o;
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && pressed) {
            pressCurX = mx;
            pressCurY = my;
            if (!moved && Math.hypot(mx - pressX, my - pressY) > 4) moved = true;
            if (moved && dragWp == null) {
                camX -= dx / zoom;
                camZ -= dy / zoom;
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && pressed) {
            pressed = false;
            Minecraft mc = Minecraft.getInstance();
            if (dragWp != null && moved) {
                // drag & drop: mutam waypoint-ul la locul unde a fost lasat si salvam
                GpsWps.Wp w = dragWp;
                w.x = Math.round(wxOf(mx));
                w.z = Math.round(wzOf(my));
                GpsWps.save(w);
                selWpId = w.id;
                selWpShared = w.shared;
                selLocId = "";
                toast("Waypoint mutat: " + Math.round(w.x) + ", " + Math.round(w.z), false);
            } else if (!moved) {
                Object o = pick(mc, mx, my);
                long now = System.currentTimeMillis();
                if (o instanceof GpsWps.Wp) {
                    GpsWps.Wp w = (GpsWps.Wp) o;
                    selWpId = w.id;
                    selWpShared = w.shared;
                    selLocId = "";
                    if (dbl("wp:" + w.id, now)) GpsNav.set("wp:" + w.id, w.name, w.x, w.z, GpsData.dimOf(mc), w.color);
                } else if (o instanceof GpsData.Loc) {
                    GpsData.Loc l = (GpsData.Loc) o;
                    selLocId = l.id;
                    selWpId = "";
                    if (dbl(l.id, now)) GpsNav.set(l.id, l.name, l.x, l.z, GpsData.dimOf(mc), l.color);
                } else {
                    selWpId = "";
                    selLocId = "";
                    lastClickKey = "";
                }
            }
            dragWp = null;
            moved = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    /** Dublu click pe acelasi punct (sub 350 ms) = traseu. */
    private boolean dbl(String key, long now) {
        boolean d = key.equals(lastClickKey) && now - lastClickAt < 350;
        lastClickKey = d ? "" : key;
        lastClickAt = now;
        return d;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (edit != null || confirmDel != null || menuOpen) return true;
        if (overPanel(mx, my)) {
            listScroll -= (int) Math.signum(delta);
            return true;
        }
        zoomAt(mx, my, delta > 0 ? 1.2f : 1f / 1.2f);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        for (EditBox f : fields()) if (f.isFocused()) return super.keyPressed(key, scan, mods);
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (menuOpen) menuOpen = false;
            else if (confirmDel != null) confirmDel = null;
            else if (edit != null) closeEdit();
            else onClose();
            return true;
        }
        if (edit != null || confirmDel != null) return super.keyPressed(key, scan, mods);
        GpsWps.Wp w = selWp();
        switch (key) {
            case GLFW.GLFW_KEY_C: centerOnPlayer(); return true;
            case GLFW.GLFW_KEY_EQUAL:
            case GLFW.GLFW_KEY_KP_ADD: zoomAt(width / 2.0, height / 2.0, 1.25f); return true;
            case GLFW.GLFW_KEY_MINUS:
            case GLFW.GLFW_KEY_KP_SUBTRACT: zoomAt(width / 2.0, height / 2.0, 0.8f); return true;
            case GLFW.GLFW_KEY_DELETE:
                if (w != null && canEdit(w)) confirmDel = w;
                return true;
            case GLFW.GLFW_KEY_F2:
            case GLFW.GLFW_KEY_ENTER:
                if (w != null && canEdit(w)) openEdit(w);
                return true;
            default: return super.keyPressed(key, scan, mods);
        }
    }
}
