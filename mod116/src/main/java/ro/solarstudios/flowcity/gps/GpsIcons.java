package ro.solarstudios.flowcity.gps;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Iconitele GPS: biblioteca vectoriala FlowCity (GpsIconLib) + iconitele serverului; marcaj de harta = disc colorat + glifa. */
public final class GpsIcons {
    private GpsIcons() {}

    private static final int DARK = 0xFF0A1626;
    /** Fundalul randurilor din bara (decupajele iconitelor de lista iau culoarea lui). */
    public static final int ROW_BG = 0xFF0F1216;

    /** Biblioteca iconitelor incluse in mod (GpsIconLib, generata de tools/gps_icons.py): id -> forme normalizate. */
    private static final Map<String, GpsData.CIcon> LIB = new LinkedHashMap<>();
    private static final Map<String, Integer> LIB_COLOR = new HashMap<>();
    private static final Map<String, String> LIB_GROUP = new HashMap<>();
    private static final Map<String, Integer> GROUP_COLOR = new LinkedHashMap<>();

    /** {id, nume, grup}: toate iconitele bibliotecii, in ordinea grupurilor. */
    public static final String[][] BUILTIN;
    /** Iconitele oferite pentru markerele personale (waypoint-uri): cele PERSONAL + cateva uzuale. */
    public static final String[] WAYPOINT_SET = {
        "pin", "flag", "star", "favorite", "my_home", "my_car", "meetup", "home", "shop", "fuel", "garage", "repair",
        "restaurant", "bar", "park", "beach", "fisher", "miner", "jobs", "event", "spawn", "info", "danger", "illegal"
    };
    /** Grupurile bibliotecii, in ordinea afisarii (filtrul din EDITOR HARTA > ICONITE). */
    public static final String[] LIB_CATEGORIES;

    static {
        String[][] meta = GpsIconLib.META;
        BUILTIN = new String[meta.length][];
        for (int i = 0; i < meta.length; i++) {
            BUILTIN[i] = new String[] {meta[i][0], meta[i][1], meta[i][2]};
            LIB_COLOR.put(meta[i][0], GpsData.color(meta[i][3], 0xFF4DA3FF));
            LIB_GROUP.put(meta[i][0], meta[i][2]);
            try {
                JsonObject o = new JsonObject();
                o.addProperty("id", meta[i][0]);
                o.addProperty("name", meta[i][1]);
                o.addProperty("category", meta[i][2]);
                o.add("shapes", new Gson().fromJson(GpsIconLib.SHAPES[i], JsonArray.class));
                GpsData.CIcon ci = GpsData.parseIconJson(o);
                if (ci != null) LIB.put(ci.id, ci);
            } catch (RuntimeException ignored) {
                // o iconita stricata nu trebuie sa opreasca restul bibliotecii
            }
        }
        LIB_CATEGORIES = new String[GpsIconLib.GROUPS.length];
        for (int i = 0; i < GpsIconLib.GROUPS.length; i++) {
            LIB_CATEGORIES[i] = GpsIconLib.GROUPS[i][0];
            GROUP_COLOR.put(GpsIconLib.GROUPS[i][0], GpsData.color(GpsIconLib.GROUPS[i][1], 0xFF4DA3FF));
        }
    }

    /** Exista in biblioteca? */
    public static boolean known(String id) {
        return id != null && LIB.containsKey(id);
    }

    /** Culoarea implicita a iconitei (nuanta din grupul ei); def daca nu e in biblioteca. */
    public static int defaultColor(String id, int def) {
        Integer c = id == null ? null : LIB_COLOR.get(id);
        return c == null ? def : c;
    }

    /** Grupul iconitei din biblioteca ("" daca nu e). */
    public static String groupOf(String id) {
        String g = id == null ? null : LIB_GROUP.get(id);
        return g == null ? "" : g;
    }

    /** Culoarea unui grup al bibliotecii (sau def). */
    public static int groupColor(String group, int def) {
        if (group == null) return def;
        Integer c = GROUP_COLOR.get(group);
        if (c == null) c = GROUP_COLOR.get(group.toUpperCase(java.util.Locale.ROOT));
        return c == null ? def : c;
    }

    /** Iconita potrivita pentru un nume de categorie (ex. „Farmacie" -> pharmacy); null daca nu gasim. */
    public static String suggest(String name) {
        String n = GpsData.norm(name == null ? "" : name).trim();
        if (n.isEmpty()) return null;
        String partial = null;
        for (String[] b : BUILTIN) {
            String bn = GpsData.norm(b[1]);
            if (bn.equals(n) || b[0].equals(n)) return b[0];
            if (partial == null) {
                for (String part : bn.split("[ /]+")) {
                    if (part.length() >= 4 && (n.contains(part) || part.contains(n) && n.length() >= 4)) {
                        partial = b[0];
                        break;
                    }
                }
            }
        }
        return partial;
    }

    /** Glifa trebuie inchisa la culoare pe fundaluri deschise (galben, nisip), alba in rest. */
    public static int inkFor(int color) {
        float r = ((color >> 16) & 255) / 255f;
        float gg = ((color >> 8) & 255) / 255f;
        float b = (color & 255) / 255f;
        float lum = 0.2126f * r + 0.7152f * gg + 0.0722f * b;
        return lum > 0.6f ? 0xFF14161A : 0xFFFFFFFF;
    }

    /**
     * Marcaj de harta (acelasi in GPS, editor, minimap): disc in culoarea categoriei, contur fin inchis pentru orice teren,
     * glifa alba (sau inchisa pe culori deschise) cu decupaje in culoarea discului. r = raza discului.
     */
    public static void marker(GuiGraphics g, String icon, float cx, float cy, float r, int color, float alpha, boolean hot) {
        int col = 0xFF000000 | color;
        GpsData.CIcon ic = icon == null ? null : LIB.get(icon);
        if (ic == null && icon != null) ic = GpsData.customIcons.get(icon);
        if (ic != null && ic.colored) {
            // ilustratie colorata: disc deschis, inel in culoarea categoriei, pictograma cu culorile ei in interior
            float ring = Math.max(1.3f, r * 0.18f);
            float ri = r - ring + 1f;
            Gfx.disc(g, cx, cy + 0.6f, r + 1.4f, Gfx.fade(0x55000000, alpha));
            Gfx.disc(g, cx, cy, r + 1f, Gfx.fade(col, alpha));
            Gfx.disc(g, cx, cy, ri, Gfx.fade(0xFFCFD8E3, alpha));
            if (hot) Gfx.ring(g, cx, cy, r + 1.8f, r + 3f, Gfx.fade(0xFFFFFFFF, alpha * 0.95f), Gfx.fade(0xFFFFFFFF, alpha * 0.95f));
            custom(g, ic, cx, cy, ri * 0.9f, col, col, alpha);
            return;
        }
        Gfx.disc(g, cx, cy + 0.6f, r + 1.4f, Gfx.fade(0x55000000, alpha));
        Gfx.disc(g, cx, cy, r + 1f, Gfx.fade(0xF0101216, alpha));
        Gfx.disc(g, cx, cy, r, Gfx.fade(col, alpha));
        if (hot) Gfx.ring(g, cx, cy, r + 1.8f, r + 3f, Gfx.fade(0xFFFFFFFF, alpha * 0.95f), Gfx.fade(0xFFFFFFFF, alpha * 0.95f));
        glyph(g, icon, cx, cy, r * 0.58f, Gfx.fade(inkFor(col), alpha), Gfx.fade(col, alpha), alpha);
    }

    /** Insemn (editor, liste mari): acelasi stil ca marcajul de harta. */
    public static void badge(GuiGraphics g, String icon, float cx, float cy, float r, int color, float alpha, boolean hot) {
        marker(g, icon, cx, cy, r, color, alpha, hot);
    }

    /** Marcaj de harta dupa unitatea glifei u (compatibil cu apelurile vechi): discul are raza ~1.45u. */
    public static void pin(GuiGraphics g, String icon, float cx, float cy, float u, int color, float alpha, boolean hot) {
        marker(g, icon, cx, cy, Math.max(3.2f, u * 1.45f), color, alpha, hot);
    }

    /** Varianta mica de lista: glifa in culoarea categoriei pe fundalul randului (size = latura). */
    public static void listIcon(GuiGraphics g, String icon, float cx, float cy, float size, int color, float alpha) {
        GpsData.CIcon ic = icon == null ? null : LIB.get(icon);
        if (ic == null && icon != null) ic = GpsData.customIcons.get(icon);
        if (ic != null && ic.colored) {
            custom(g, ic, cx, cy, size * 0.46f, 0xFF000000 | color, 0xFF000000 | color, alpha);
            return;
        }
        glyph(g, icon, cx, cy, size * 0.44f, Gfx.fade(0xFF000000 | color, alpha), Gfx.fade(ROW_BG, alpha), alpha);
    }

    /** Pin in forma de picatura: varful la (x, y), r = raza capului. Contur inchis + gaura centrala. */
    public static void drop(GuiGraphics g, float x, float y, float r, int fill, int hole, float alpha) {
        for (int pass = 0; pass < 2; pass++) {
            float rr = pass == 0 ? r + 1f : r;
            float cy = y - r * 2.05f;
            int col = pass == 0 ? Gfx.fade(0xFF050B14, alpha) : Gfx.fade(fill, alpha);
            float ty = pass == 0 ? y + 1.2f : y;
            Gfx.disc(g, x, cy, rr, col);
            Gfx.poly(g, new float[] {x - rr * 0.86f, cy + rr * 0.5f, x + rr * 0.86f, cy + rr * 0.5f, x, ty}, col);
        }
        Gfx.disc(g, x, y - r * 2.05f, r * 0.4f, Gfx.fade(hole, alpha));
    }

    /** Doar simbolul (fara insemn), u = unitate (simbolul acopera aprox. +-1u); decupajele iau culoarea inchisa implicita. */
    public static void glyph(GuiGraphics g, String icon, float cx, float cy, float u, int col, float alpha) {
        glyph(g, icon, cx, cy, u, col, Gfx.fade(DARK, alpha), alpha);
    }

    /** Simbolul cu culoarea decupajelor data (cut): biblioteca modului, apoi iconitele serverului, apoi marcajul generic. */
    public static void glyph(GuiGraphics g, String icon, float cx, float cy, float u, int col, int cut, float alpha) {
        GpsData.CIcon ci = icon == null ? null : LIB.get(icon);
        if (ci == null && icon != null) ci = GpsData.customIcons.get(icon);
        if (ci == null) ci = LIB.get("pin");
        if (ci != null) custom(g, ci, cx, cy, u, col, cut, alpha);
    }

    /** Deseneaza o iconita personalizata (forme normalizate in -1..1, scalate cu u). */
    public static void custom(GuiGraphics g, GpsData.CIcon ci, float cx, float cy, float u, int col, int dk) {
        custom(g, ci, cx, cy, u, col, dk, 1f);
    }

    /** Ca mai sus; formele cu culoare proprie (iconitele colorate) isi pastreaza culoarea, atenuata cu alpha. */
    public static void custom(GuiGraphics g, GpsData.CIcon ci, float cx, float cy, float u, int col, int dk, float alpha) {
        for (GpsData.Shape sh : ci.shapes) {
            int c = sh.color != 0 ? Gfx.fade(sh.color, alpha) : sh.dark ? dk : col;
            float[] p = sh.p;
            switch (sh.t) {
                case "poly": {
                    float[] t = sh.tris;
                    for (int i = 0; i + 5 < t.length; i += 6) {
                        Gfx.poly(g, new float[] {cx + t[i] * u, cy + t[i + 1] * u, cx + t[i + 2] * u, cy + t[i + 3] * u, cx + t[i + 4] * u, cy + t[i + 5] * u}, c);
                    }
                    break;
                }
                case "line":
                    if (p.length >= 4) Gfx.line(g, cx + p[0] * u, cy + p[1] * u, cx + p[2] * u, cy + p[3] * u, Math.max(1f, sh.w * u), c);
                    break;
                case "circle":
                    if (p.length >= 2) Gfx.disc(g, cx + p[0] * u, cy + p[1] * u, Math.max(0.5f, sh.r * u), c);
                    break;
                case "ring":
                    if (p.length >= 2) Gfx.ring(g, cx + p[0] * u, cy + p[1] * u, Math.max(0f, (sh.r - sh.w / 2f) * u), (sh.r + sh.w / 2f) * u, c, c);
                    break;
                case "rect":
                    if (p.length >= 4) Gfx.rrect(g, cx + p[0] * u, cy + p[1] * u, p[2] * u, p[3] * u, 0f, c);
                    break;
                default:
                    break;
            }
        }
    }

    /** Sageata de directie (varf spre unghiul ang, in radiani; 0 = in sus pe ecran), cu contur. */
    public static void arrow(GuiGraphics g, float cx, float cy, float size, double ang, int fill, int edge) {
        float ux = (float) Math.sin(ang);
        float uy = (float) -Math.cos(ang);
        float px = -uy;
        float py = ux;
        float[] outer = {cx + ux * size * 1.15f, cy + uy * size * 1.15f, cx - ux * size * 0.8f + px * size * 0.85f, cy - uy * size * 0.8f + py * size * 0.85f, cx - ux * size * 0.25f, cy - uy * size * 0.25f, cx - ux * size * 0.8f - px * size * 0.85f, cy - uy * size * 0.8f - py * size * 0.85f};
        Gfx.poly(g, outer, edge);
        float s = 0.72f;
        float[] inner = {cx + ux * size * 1.15f * s, cy + uy * size * 1.15f * s, cx - ux * size * 0.8f * s + px * size * 0.85f * s, cy - uy * size * 0.8f * s + py * size * 0.85f * s, cx - ux * size * 0.25f * s, cy - uy * size * 0.25f * s, cx - ux * size * 0.8f * s - px * size * 0.85f * s, cy - uy * size * 0.8f * s - py * size * 0.85f * s};
        Gfx.poly(g, inner, fill);
    }
}
