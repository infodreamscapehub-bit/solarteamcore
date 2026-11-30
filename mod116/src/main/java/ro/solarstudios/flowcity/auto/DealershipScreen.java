package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Dealerul premium: catalog cu filtre, previzualizare (3D real pe 1.20.1, ilustratie pe 1.16.5), configurator, comparare, favorite,
 * oferta, achizitie (numerar/card/finantare), test drive si contractele de finantare. Clientul doar afiseaza si trimite intentia:
 * pretul final, stocul, conditiile si plata sunt decise de server.
 */
public final class DealershipScreen extends FScreen {
    private static final int W = 700;
    private static final int H = 420;
    private static final int[] SWATCH = {0xF5F5F5, 0x151515, 0x9CA3AF, 0xDC2626, 0xF97316, 0xEAB308, 0x16A34A, 0x0D9488, 0x2563EB, 0x1E3A8A, 0x7C3AED, 0xDB2777};

    private int tab;
    private String cat = "";
    private boolean favOnly;
    private String sel = "";
    private String cmp = "";
    private boolean compare;
    private int scroll;
    private int cScroll;
    private int color = -1;
    private String engine = "";
    private String wheels = "";
    private boolean finance;
    private int months = 12;
    private boolean card;
    private float yaw = 200f;
    private float pitch = 8f;
    private float zoom = 1f;
    private boolean drag;
    private boolean dirty = true;
    private long reqAt;
    private String idem = UUID.randomUUID().toString();
    private long lastAnim = System.currentTimeMillis();

    public DealershipScreen() {
        super("Dealer", W, H);
    }

    private JsonObject cur() {
        for (JsonElement e : AutoClient.arr(AutoClient.data, "vehicles")) if (AutoClient.s(e.getAsJsonObject(), "key").equals(sel)) return e.getAsJsonObject();
        return null;
    }

    private JsonObject byKey(String k) {
        for (JsonElement e : AutoClient.arr(AutoClient.data, "vehicles")) if (AutoClient.s(e.getAsJsonObject(), "key").equals(k)) return e.getAsJsonObject();
        return null;
    }

    private Set<String> favs() {
        Set<String> s = new HashSet<>();
        for (JsonElement e : AutoClient.arr(AutoClient.data, "favs")) s.add(e.getAsString());
        return s;
    }

    private void select(JsonObject v) {
        sel = AutoClient.s(v, "key");
        JsonObject caps = AutoClient.obj(v, "caps");
        color = caps.has("color") ? (int) AutoClient.d(caps, "color") & 0xFFFFFF : -1;
        engine = AutoClient.s(v, "baseEngine");
        wheels = AutoClient.s(v, "baseWheels");
        setText("plate", "");
        AutoClient.quote = null;
        compare = false;
        dirty = true;
        yaw = 200f;
        zoom = 1f;
    }

    private JsonObject config() {
        JsonObject c = new JsonObject();
        if (color >= 0) c.addProperty("color", color);
        if (!engine.isEmpty()) c.addProperty("engine", engine);
        if (!wheels.isEmpty()) c.addProperty("wheels", wheels);
        String pl = text("plate").trim().toUpperCase(Locale.ROOT);
        if (!pl.isEmpty()) c.addProperty("plate", pl);
        return c;
    }

    private double down() {
        try {
            return Math.max(0, Double.parseDouble(text("down").trim().replace(".", "").replace(",", ".")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private JsonObject request() {
        JsonObject b = new JsonObject();
        b.addProperty("key", sel);
        b.add("config", config());
        b.addProperty("finance", finance);
        b.addProperty("down", down());
        b.addProperty("months", months);
        return b;
    }

    @Override
    protected void onInputChanged(String id) {
        dirty = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (dirty && !sel.isEmpty() && System.currentTimeMillis() - reqAt > 300) {
            dirty = false;
            reqAt = System.currentTimeMillis();
            AutoClient.post("quote", request());
        }
        if (AutoClient.receipt != null && System.currentTimeMillis() - AutoClient.msgAt > 60_000L) AutoClient.receipt = null;
    }

    private List<JsonObject> visible() {
        String q = text("q").trim().toLowerCase(Locale.ROOT);
        Set<String> fv = favs();
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement e : AutoClient.arr(AutoClient.data, "vehicles")) {
            JsonObject v = e.getAsJsonObject();
            if (!cat.isEmpty() && !cat.equals(AutoClient.s(v, "category"))) continue;
            if (favOnly && !fv.contains(AutoClient.s(v, "key"))) continue;
            if (!q.isEmpty() && !AutoClient.s(v, "name").toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(v);
        }
        return out;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        JsonObject d = AutoClient.data;
        if (d == null) {
            top(g, "Dealer", "", mx, my);
            return;
        }
        FTheme.accent = 0xFF38BDF8;
        top(g, AutoClient.s(AutoClient.obj(d, "showroom"), "name"), "Dealer auto premium", mx, my);
        balance(g, "CASH", AutoClient.d(d, "money"), W - 44, 16);
        float tx = 18;
        tx += chipAt(g, "d-t0", "CATALOG", tx, 58, 18, tab == 0, mx, my, () -> tab = 0) + 2;
        int nc = (int) AutoClient.d(d, "contracts");
        tx += chipAt(g, "d-t1", "CONTRACTE" + (nc > 0 ? " (" + nc + ")" : ""), tx, 58, 18, tab == 1, mx, my, () -> {
            tab = 1;
            AutoClient.post("contracts", null);
        }) + 2;
        if (tab == 0) catalogTab(g, d, mx, my);
        else contractsTab(g, mx, my);
        if (!AutoClient.msg.isEmpty() && System.currentTimeMillis() - AutoClient.msgAt < 9000) {
            t(g, clip(AutoClient.msg, W - 40, 7.4f, true), 18, H - 6, 7.4f, AutoClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        if (AutoClient.receipt != null) receipt(g, mx, my);
        drawModal(g, "Confirmă achiziția", modalText(), "CUMPĂRĂ", "ANULEAZĂ", false, mx, my);
    }

    private String modalText() {
        JsonObject q = AutoClient.quote;
        if (q == null || !AutoClient.b(q, "ok")) return "";
        String how = finance ? "Finanțare " + months + " rate, avans " + lei(down()) : (card ? "Plată cu cardul" : "Plată cash");
        return how + ". Total ofertă: " + lei(AutoClient.d(q, "total")) + ".";
    }

    // ------------------------------------------------------------------ catalog

    private void catalogTab(GuiGraphics g, JsonObject d, int mx, int my) {
        // coloana stanga: filtre + lista
        float lx = 18;
        float ly = 82;
        float x = lx;
        x += chipAt(g, "d-all", "TOATE", x, ly, 16, cat.isEmpty(), mx, my, () -> {
            cat = "";
            scroll = 0;
        }) ;
        for (JsonElement e : AutoClient.arr(d, "categories")) {
            JsonObject c = e.getAsJsonObject();
            final String id = AutoClient.s(c, "id");
            String lb = AutoClient.s(c, "label");
            if (x + FUi.chipWidth(lb, 16, false) > lx + 232) break;
            x += chipAt(g, "d-c" + id, lb, x, ly, 16, id.equals(cat), mx, my, () -> {
                cat = id;
                scroll = 0;
            });
        }
        input(g, "q", "Caută...", lx, ly + 20, 188, 18, 24, mx, my);
        iconBtn(g, "d-fv", "star", lx + 194, ly + 20, 18, favOnly, mx, my, () -> favOnly = !favOnly);
        List<JsonObject> vs = visible();
        float gy = ly + 44;
        float rowH = 38;
        int rows = Math.max(1, (int) ((H - gy - 16) / rowH));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, vs.size() - rows)));
        if (vs.isEmpty()) FUi.empty(g, "layers", "Niciun vehicul", "Schimbă filtrul.", lx + 116, gy + 40, 220);
        Set<String> fv = favs();
        for (int r = 0; r < rows && scroll + r < vs.size(); r++) {
            final JsonObject v = vs.get(scroll + r);
            float y = gy + r * rowH;
            boolean on = AutoClient.s(v, "key").equals(sel);
            boolean cmpOn = AutoClient.s(v, "key").equals(cmp);
            Gfx.rrect(g, lx, y, 232, rowH - 4, 8f, on ? FTheme.alpha(FTheme.accent, 52) : FTheme.BG2);
            int stock = (int) AutoClient.d(v, "stock");
            t(g, clip(AutoClient.s(v, "name"), 150, 8f, true), lx + 8, y + 14, 8f, FTheme.TEXT);
            t(g, lei(AutoClient.d(v, "price")), lx + 8, y + 27, 6.8f, FTheme.MUTED);
            if (fv.contains(AutoClient.s(v, "key"))) pill(g, "FAV", lx + 160, y + 4, FTheme.GOLD);
            if (cmpOn) pill(g, "COMP", lx + 160, y + 18, FTheme.SKY);
            String st = stock == 0 ? "EPUIZAT" : stock < 0 ? "" : stock + " buc";
            if (!st.isEmpty()) tr(g, st, lx + 226, y + 27, 6.4f, stock == 0 ? FTheme.DANGER : FTheme.FAINT);
            hit((int) lx, (int) y, 232, (int) (rowH - 4), () -> select(v));
        }
        JsonObject v = cur();
        if (v == null) {
            FUi.empty(g, "grid", "Alege un vehicul", "Vei vedea previzualizarea și opțiunile reale.", 484, 220, 300);
            return;
        }
        if (compare && byKey(cmp) != null) compareView(g, v, byKey(cmp), mx, my);
        else detail(g, d, v, mx, my);
    }

    private void detail(GuiGraphics g, JsonObject d, JsonObject v, int mx, int my) {
        float rx = 262;
        float pw2 = W - rx - 18;
        JsonObject caps = AutoClient.obj(v, "caps");
        // previzualizare
        float py2 = 82;
        float ph2 = 132;
        Gfx.rrect(g, rx, py2, pw2, ph2, 10f, FTheme.BG2);
        long now = System.currentTimeMillis();
        if (!drag) yaw += (now - lastAnim) * 0.012f;
        lastAnim = now;
        JsonObject pc = config();
        boolean real = VehiclePreview.draw(g, AutoClient.s(v, "entity"), caps, pc, rx, py2, pw2, ph2, yaw, pitch, zoom);
        if (!real) silhouette(g, rx, py2, pw2, ph2, color >= 0 ? color : 0x9CA3AF);
        t(g, real ? "Previzualizare 3D · trage pentru rotire, rotița pentru zoom" : "Previzualizarea 3D e disponibilă pe 1.20.1", rx + 8, py2 + ph2 - 6, 5.8f, FTheme.FAINT);
        hit((int) rx, (int) py2, (int) pw2, (int) ph2, () -> drag = true);
        // nume + specificatii reale
        tx(g, AutoClient.s(v, "name"), rx, 232, 11f, FTheme.TEXT);
        String ed = AutoClient.s(v, "edition");
        if (!ed.isEmpty()) pill(g, ed.toUpperCase(Locale.ROOT), rx + Gfx.width(AutoClient.s(v, "name"), 11f, true) + 8, 222, FTheme.GOLD);
        t(g, clip(AutoClient.s(v, "desc"), pw2, 6.8f, false), rx, 243, 6.8f, FTheme.MUTED);
        float sy = 252;
        StringBuilder st = new StringBuilder();
        if (AutoClient.d(caps, "power") > 0) st.append("Putere ").append(FScreen.num(AutoClient.d(caps, "power") * 100)).append("  ·  ");
        if (AutoClient.d(caps, "seats") > 0) st.append((int) AutoClient.d(caps, "seats")).append(" locuri  ·  ");
        if (AutoClient.d(caps, "energy") > 0) st.append("Rezervor ").append(FScreen.num(AutoClient.d(caps, "energy") / 1000.0)).append(" L  ·  ");
        if (AutoClient.d(caps, "health") > 0) st.append("Rezistență ").append(FScreen.num(AutoClient.d(caps, "health")));
        t(g, clip(st.toString(), pw2, 6.6f, false), rx, sy + 6, 6.6f, FTheme.FAINT);
        // configurator: doar optiunile reale ale vehiculului
        float cy = 270;
        boolean canPaint = AutoClient.b(caps, "canPaint");
        if (canPaint) {
            t(g, "VOPSEA", rx, cy + 7, 6f, FTheme.FAINT);
            for (int i = 0; i < SWATCH.length; i++) {
                final int c = SWATCH[i];
                float sx = rx + 44 + i * 17;
                boolean on = color >= 0 && (color & 0xFFFFFF) == c;
                Gfx.rrect(g, sx - 1.5f, cy - 1.5f, 15, 15, 7.5f, on ? FTheme.TEXT : FTheme.LINE);
                Gfx.rrect(g, sx, cy, 12, 12, 6f, 0xFF000000 | c);
                hit((int) sx, (int) cy, 12, 12, () -> {
                    color = c;
                    dirty = true;
                });
            }
            cy += 20;
        }
        JsonArray tiers = AutoClient.arr(caps, "tiers");
        if (AutoClient.b(caps, "hasEngine") && tiers.size() > 1 && !AutoClient.s(caps, "engineFamily").isEmpty()) {
            t(g, "MOTOR", rx, cy + 12, 6f, FTheme.FAINT);
            float ex = rx + 44;
            for (JsonElement e : tiers) {
                final String n = AutoClient.s(e.getAsJsonObject(), "name");
                double cost = AutoClient.d(AutoClient.obj(AutoClient.obj(v, "opt"), "engine"), n);
                String lb = n.toUpperCase(Locale.ROOT) + (n.equals(AutoClient.s(v, "baseEngine")) ? " · SERIE" : "");
                ex += chipAt(g, "d-e" + n, lb, ex, cy, 16, n.equals(engine), mx, my, () -> {
                    engine = n;
                    dirty = true;
                });
            }
            cy += 20;
        }
        JsonArray wts = AutoClient.arr(caps, "wheelTypes");
        if (AutoClient.b(caps, "canWheels") && wts.size() > 1) {
            t(g, "ROȚI", rx, cy + 12, 6f, FTheme.FAINT);
            float wx = rx + 44;
            for (JsonElement e : wts) {
                final String n = AutoClient.s(e.getAsJsonObject(), "id");
                wx += chipAt(g, "d-w" + n, n.replace('_', ' ').toUpperCase(Locale.ROOT), wx, cy, 16, n.equals(wheels), mx, my, () -> {
                    wheels = n;
                    dirty = true;
                });
            }
            cy += 20;
        }
        if (AutoClient.b(d, "plateCustom")) {
            t(g, "NUMĂR", rx, cy + 12, 6f, FTheme.FAINT);
            input(g, "plate", AutoClient.s(d, "platePrefix") + "-12-ABC (opțional)", rx + 44, cy - 1, 150, 18, 12, mx, my);
            cy += 22;
        }
        // oferta
        JsonObject q = AutoClient.quote;
        float qy = Math.max(cy + 2, 338);
        float qh = H - qy - 18;
        float bw = 170;
        float qw = pw2 - bw - 8;
        Gfx.rrect(g, rx, qy - 2, qw, qh + 4, 8f, FTheme.BG2);
        if (q != null && AutoClient.s(q, "key").equals(sel) && AutoClient.b(q, "ok")) {
            int shown = 0;
            for (JsonElement e : AutoClient.arr(q, "lines")) {
                if (shown >= 4) break;
                JsonArray l = e.getAsJsonArray();
                t(g, clip(l.get(0).getAsString(), qw * 0.6f, 6.4f, false), rx + 8, qy + 8 + shown * 9.5f, 6.4f, FTheme.MUTED);
                tr(g, lei(l.get(1).getAsDouble()), rx + qw - 8, qy + 8 + shown * 9.5f, 6.4f, FTheme.TEXT);
                shown++;
            }
            tx(g, "TOTAL", rx + 8, qy + qh - 3, 8f, FTheme.TEXT);
            tr(g, lei(AutoClient.d(q, "total")), rx + qw - 8, qy + qh - 3, 9f, FTheme.GOLD);
            if (finance && q.has("fin")) {
                JsonObject f = q.getAsJsonObject("fin");
                tr(g, months + " × " + lei(AutoClient.d(f, "installment")), rx + qw - 8, qy + qh - 14, 6.6f, FTheme.SKY);
            }
        } else if (q != null && !AutoClient.b(q, "ok")) {
            t(g, clip(AutoClient.s(q, "msg"), qw - 16, 6.8f, true), rx + 8, qy + 12, 6.8f, FTheme.DANGER);
        } else {
            t(g, "Se calculează oferta...", rx + 8, qy + 12, 6.8f, FTheme.FAINT);
        }
        // finantare
        JsonObject fin = AutoClient.obj(d, "fin");
        if (AutoClient.b(fin, "enabled")) {
            float fx = rx + qw - 150;
            float fy = qy + 2;
            chipAt(g, "d-fin", "FINANȚARE", rx + 8, qy + qh - 18, 14, finance, mx, my, () -> {
                finance = !finance;
                dirty = true;
            });
            if (finance) {
                setIfEmpty("down", FScreen.num(Math.round(AutoClient.d(v, "price") * AutoClient.d(fin, "minDown") / 100.0)));
                input(g, "down", "Avans", rx + 70, qy + qh - 20, 70, 16, 9, mx, my);
                iconBtn(g, "d-m-", "minus", rx + 146, qy + qh - 19, 14, false, mx, my, () -> {
                    months = Math.max((int) AutoClient.d(fin, "minMonths"), months - 1);
                    dirty = true;
                });
                iconBtn(g, "d-m+", "plus", rx + 164, qy + qh - 19, 14, false, mx, my, () -> {
                    months = Math.min((int) AutoClient.d(fin, "maxMonths"), months + 1);
                    dirty = true;
                });
            }
        }
        // actiuni
        float bx = rx + pw2 - bw;
        boolean oos = AutoClient.d(v, "stock") == 0;
        boolean tdOk = AutoClient.b(AutoClient.obj(d, "td"), "enabled");
        btn(g, "d-buy", finance ? "CUMPĂRĂ PE RATE" : "CUMPĂRĂ", null, bx, qy - 2, bw, 22, FUi.PRIMARY, !oos && q != null && AutoClient.b(q, "ok"), mx, my, () -> {
            idem = UUID.randomUUID().toString();
            openModal(() -> {
                JsonObject b = request();
                b.addProperty("method", card ? "card" : "cash");
                b.addProperty("idem", idem);
                AutoClient.post("buy", b);
            });
        });
        if (!finance) {
            chipAt(g, "d-pay0", "CASH", bx, qy + 24, 14, !card, mx, my, () -> card = false);
            if (AutoClient.b(d, "card")) chipAt(g, "d-pay1", "CARD", bx + 46, qy + 24, 14, card, mx, my, () -> card = true);
        }
        btn(g, "d-td", "TEST DRIVE", null, bx, qy + 42, 82, 18, FUi.SOFT, tdOk && !AutoClient.b(AutoClient.obj(d, "td"), "left") && !oos, mx, my, () -> AutoClient.post("td.start", keyOnly()));
        final JsonObject vv = v;
        btn(g, "d-fav", favs().contains(sel) ? "★ FAV" : "☆ FAV", null, bx + 88, qy + 42, 82, 18, FUi.GHOST, true, mx, my, () -> {
            boolean on = !favs().contains(sel);
            JsonObject b = keyOnly();
            b.addProperty("on", on);
            AutoClient.post("fav", b);
            JsonArray a = new JsonArray();
            for (String s : favs()) if (on || !s.equals(sel)) a.add(s);
            if (on) a.add(sel);
            AutoClient.data.add("favs", a);
        });
        btn(g, "d-cmp", cmp.isEmpty() || cmp.equals(sel) ? "MARCHEAZĂ PENTRU COMPARARE" : "COMPARĂ CU " + clip(AutoClient.s(byKey(cmp), "name"), 70, 6f, true).toUpperCase(Locale.ROOT), null, bx, qy + 64, bw, 16, FUi.GHOST, true, mx, my, () -> {
            if (cmp.isEmpty() || cmp.equals(sel)) cmp = sel;
            else compare = true;
        });
        if (vv == null) return;
    }

    private void setIfEmpty(String id, String v) {
        if (text(id).isEmpty() && !focused(id)) setText(id, v);
    }

    private JsonObject keyOnly() {
        JsonObject b = new JsonObject();
        b.addProperty("key", sel);
        return b;
    }

    /** Ilustratie neutra desenata din forme (nu un asset): caroserie + roti, in culoarea aleasa. */
    private static void silhouette(GuiGraphics g, float x, float y, float w, float h, int rgb) {
        float cx = x + w / 2f;
        float cy = y + h * 0.58f;
        Gfx.rrect(g, cx - 58, cy - 14, 116, 24, 9f, 0xFF000000 | rgb);
        Gfx.rrect(g, cx - 34, cy - 30, 66, 22, 8f, FTheme.alpha(0xFF000000 | rgb, 210));
        Gfx.rrect(g, cx - 28, cy - 26, 26, 14, 5f, 0xFF1B2330);
        Gfx.rrect(g, cx + 2, cy - 26, 26, 14, 5f, 0xFF1B2330);
        Gfx.rrect(g, cx - 44, cy + 4, 20, 20, 10f, 0xFF0E1116);
        Gfx.rrect(g, cx + 24, cy + 4, 20, 20, 10f, 0xFF0E1116);
        Gfx.rrect(g, cx - 38, cy + 10, 8, 8, 4f, 0xFF6B7280);
        Gfx.rrect(g, cx + 30, cy + 10, 8, 8, 4f, 0xFF6B7280);
    }

    // ------------------------------------------------------------------ comparare

    private void compareView(GuiGraphics g, JsonObject a, JsonObject b, int mx, int my) {
        float rx = 262;
        float w = W - rx - 18;
        card(g, rx, 82, w, 296);
        String[] rows = {"Preț", "Categorie", "Putere", "Locuri", "Rezervor (L)", "Rezistență", "Trepte motor", "Tipuri roți", "Culoare"};
        float cw = (w - 120) / 2f;
        tx(g, clip(AutoClient.s(a, "name"), cw, 8f, true), rx + 120, 100, 8f, FTheme.TEXT);
        tx(g, clip(AutoClient.s(b, "name"), cw, 8f, true), rx + 120 + cw, 100, 8f, FTheme.SKY);
        for (int i = 0; i < rows.length; i++) {
            float y = 116 + i * 22;
            t(g, rows[i], rx + 12, y + 10, 6.8f, FTheme.MUTED);
            cell(g, a, i, rx + 120, y + 10, cw);
            cell(g, b, i, rx + 120 + cw, y + 10, cw);
            Gfx.rrect(g, rx + 10, y + 17, w - 20, 0.6f, 0f, FTheme.LINE);
        }
        btn(g, "d-cmpx", "ÎNCHIDE COMPARAREA", null, rx + w - 170, 354, 160, 18, FUi.GHOST, true, mx, my, () -> {
            compare = false;
            cmp = "";
        });
    }

    private void cell(GuiGraphics g, JsonObject v, int row, float x, float y, float w) {
        JsonObject c = AutoClient.obj(v, "caps");
        String s;
        switch (row) {
            case 0: s = lei(AutoClient.d(v, "price")); break;
            case 1: s = AutoClient.s(v, "category"); break;
            case 2: s = AutoClient.d(c, "power") > 0 ? num(AutoClient.d(c, "power") * 100) : "-"; break;
            case 3: s = AutoClient.d(c, "seats") > 0 ? num(AutoClient.d(c, "seats")) : "-"; break;
            case 4: s = AutoClient.d(c, "energy") > 0 ? num(AutoClient.d(c, "energy") / 1000.0) : "-"; break;
            case 5: s = AutoClient.d(c, "health") > 0 ? num(AutoClient.d(c, "health")) : "-"; break;
            case 6: s = AutoClient.arr(c, "tiers").size() > 1 ? String.valueOf(AutoClient.arr(c, "tiers").size()) : "fără"; break;
            case 7: s = AutoClient.arr(c, "wheelTypes").size() > 1 ? String.valueOf(AutoClient.arr(c, "wheelTypes").size()) : "fără"; break;
            default: s = AutoClient.b(c, "canPaint") ? "poate fi vopsit" : "fix"; break;
        }
        t(g, clip(s, w - 6, 7f, true), x, y, 7f, FTheme.TEXT);
    }

    // ------------------------------------------------------------------ contracte

    private void contractsTab(GuiGraphics g, int mx, int my) {
        JsonObject c = AutoClient.contracts;
        if (c == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, 200, 300);
            return;
        }
        JsonArray arr = AutoClient.arr(c, "contracts");
        if (arr.size() == 0) {
            FUi.empty(g, "layers", "Niciun contract", "Contractele de finanțare apar aici.", W / 2f, 200, 300);
            return;
        }
        float y = 86;
        cScroll = Math.max(0, Math.min(cScroll, Math.max(0, arr.size() - 3)));
        for (int i = cScroll; i < arr.size() && i < cScroll + 3; i++) {
            final JsonObject k = arr.get(i).getAsJsonObject();
            card(g, 18, y, W - 36, 92);
            tx(g, AutoClient.s(k, "vehicle") + "  ·  " + AutoClient.s(k, "id"), 30, y + 18, 9f, FTheme.TEXT);
            String stt = AutoClient.s(k, "status");
            int sc2 = "PAID".equals(stt) ? FTheme.OK : "DEFAULT".equals(stt) ? FTheme.DANGER : "LATE".equals(stt) ? FTheme.WARN : FTheme.SKY;
            pill(g, stt, W - 100, y + 8, sc2);
            t(g, "Preț " + lei(AutoClient.d(k, "price")) + "   Avans " + lei(AutoClient.d(k, "down")) + "   Dobândă " + lei(AutoClient.d(k, "interest")) + "   Rămas " + lei(AutoClient.d(k, "remaining")), 30, y + 32, 7f, FTheme.MUTED);
            JsonArray its = AutoClient.arr(k, "items");
            float ix = 30;
            for (int n = 0; n < its.size() && n < 24; n++) {
                JsonObject it = its.get(n).getAsJsonObject();
                String s2 = AutoClient.s(it, "status");
                int col = "PAID".equals(s2) ? FTheme.OK : "LATE".equals(s2) ? FTheme.WARN : FTheme.LINE;
                Gfx.rrect(g, ix + (n % 12) * 24, y + 44 + (n / 12) * 14, 20, 10, 3f, col);
            }
            if (!"PAID".equals(stt)) {
                btn(g, "d-po" + i, "ACHITĂ ANTICIPAT", null, W - 190, y + 62, 160, 20, FUi.PRIMARY, true, mx, my, () -> {
                    JsonObject b = new JsonObject();
                    b.addProperty("id", AutoClient.s(k, "id"));
                    AutoClient.post("contract.payoff", b);
                });
            }
            y += 100;
        }
    }

    // ------------------------------------------------------------------ chitanta

    private void receipt(GuiGraphics g, int mx, int my) {
        JsonObject r = AutoClient.obj(AutoClient.receipt, "receipt");
        hit(0, 0, W, H, () -> {});
        Gfx.rrect(g, 0, 0, W, H, 0, FTheme.SCRIM);
        float w = 320;
        float x = (W - w) / 2f;
        float y = 90;
        card(g, x, y, w, 220);
        tc(g, "Achiziție finalizată", x + w / 2f, y + 28, 11f, FTheme.OK);
        String[][] rows = {{"Vehicul", AutoClient.s(r, "vehicle")}, {"Număr", AutoClient.s(r, "plate")}, {"Total", lei(AutoClient.d(r, "total"))}, {"Plătit acum", lei(AutoClient.d(r, "paid"))}, {"Metodă", AutoClient.s(r, "method")}, {"Chitanță", AutoClient.s(r, "id")}, {"Contract", AutoClient.s(r, "contract").isEmpty() ? "-" : AutoClient.s(r, "contract")}};
        for (int i = 0; i < rows.length; i++) {
            t(g, rows[i][0], x + 20, y + 54 + i * 17, 7f, FTheme.MUTED);
            tr(g, rows[i][1], x + w - 20, y + 54 + i * 17, 7.4f, FTheme.TEXT);
        }
        t(g, "Cheia ți-a fost dată la garaj.", x + 20, y + 182, 6.8f, FTheme.FAINT);
        btn(g, "d-rc", "ÎNCHIDE", null, x + w - 110, y + 192, 90, 20, FUi.PRIMARY, true, mx, my, () -> AutoClient.receipt = null);
    }

    // ------------------------------------------------------------------ intrari

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (drag && btn == 0) {
            yaw += (float) dx * 0.9f;
            pitch = Math.max(-25f, Math.min(35f, pitch + (float) dy * 0.4f));
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        drag = false;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (tab == 1) {
            cScroll -= (int) Math.signum(delta);
        } else if (mx > ox + 262 * sc) {
            zoom = Math.max(0.6f, Math.min(2.2f, zoom + (float) delta * 0.1f));
        } else {
            scroll -= (int) Math.signum(delta);
        }
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
        VehiclePreview.clear();
    }
}
