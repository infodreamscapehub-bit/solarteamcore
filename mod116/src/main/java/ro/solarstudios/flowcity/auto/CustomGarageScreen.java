package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FLOWCITY CUSTOM GARAGE: atelier cu masina in centru, categorii laterale (VISUAL / PERFORMANCE / SERVICES / EXTRAS) si bara de
 * actiuni jos. Apar doar optiunile pe care vehiculul ales le suporta REAL (capabilitatile vin din modul de vehicule); efectele de
 * performanta afisate sunt valorile reale ale modului (multiplicator de putere, viteza maxima adaugata, aderenta rotilor).
 */
public final class CustomGarageScreen extends FScreen {
    private static final int W = 720;
    private static final int H = 430;
    private static final int[] SWATCH = {0xF5F5F5, 0x151515, 0x9CA3AF, 0xDC2626, 0xF97316, 0xEAB308, 0x16A34A, 0x0D9488, 0x2563EB, 0x1E3A8A, 0x7C3AED, 0xDB2777};
    private static final String[] CATS = {"VISUAL", "PERFORMANCE", "SERVICES", "EXTRAS"};
    private static final String[] SHORT = {"VISUAL", "PERF.", "SERVICE", "EXTRA"};
    private static final int AMBER = 0xFFF59E0B;

    private int cat;
    private String sel = "";
    private int carScroll;
    private int color = -1;
    private int rim = -1;
    private String engine = "";
    private String wheels = "";
    private final Map<String, String> cosm = new LinkedHashMap<>();
    private boolean compare;
    private boolean card;
    private boolean dirty;
    private long reqAt;
    private float yaw = 215f;
    private float pitch = 8f;
    private float zoom = 1f;
    private boolean drag;
    private long lastAnim = System.currentTimeMillis();
    private boolean showOrders;
    private int oScroll;

    public CustomGarageScreen() {
        super("Custom Garage", W, H);
    }

    private JsonObject car() {
        for (JsonElement e : TuneClient.data == null ? new JsonArray() : TuneClient.data.getAsJsonArray("cars")) if (AutoClient.s(e.getAsJsonObject(), "vuuid").equals(sel)) return e.getAsJsonObject();
        return null;
    }

    private JsonObject caps() {
        return AutoClient.obj(car(), "caps");
    }

    private JsonObject state() {
        return AutoClient.obj(car(), "state");
    }

    private void select(JsonObject c) {
        sel = AutoClient.s(c, "vuuid");
        reset();
        TuneClient.quote = null;
        TuneClient.report = null;
        yaw = 215f;
        zoom = 1f;
    }

    private void reset() {
        JsonObject st = state();
        color = st.has("color") ? (int) AutoClient.d(st, "color") & 0xFFFFFF : -1;
        rim = st.has("rim") ? (int) AutoClient.d(st, "rim") & 0xFFFFFF : -1;
        engine = AutoClient.s(st, "engine");
        wheels = AutoClient.s(st, "wheels");
        cosm.clear();
        compare = false;
        dirty = true;
    }

    private JsonObject config() {
        JsonObject c = new JsonObject();
        if (color >= 0) c.addProperty("color", color);
        if (rim >= 0) c.addProperty("rim", rim);
        if (!engine.isEmpty()) c.addProperty("engine", engine);
        if (!wheels.isEmpty()) c.addProperty("wheels", wheels);
        JsonObject cs = new JsonObject();
        for (Map.Entry<String, String> e : cosm.entrySet()) cs.addProperty(e.getKey(), e.getValue());
        c.add("cosm", cs);
        return c;
    }

    private boolean changed() {
        JsonObject st = state();
        if (color >= 0 && st.has("color") && (color & 0xFFFFFF) != ((int) AutoClient.d(st, "color") & 0xFFFFFF)) return true;
        if (rim >= 0 && (!st.has("rim") || (rim & 0xFFFFFF) != ((int) AutoClient.d(st, "rim") & 0xFFFFFF))) return true;
        if (!engine.isEmpty() && !engine.equals(AutoClient.s(st, "engine"))) return true;
        if (!wheels.isEmpty() && !wheels.equals(AutoClient.s(st, "wheels"))) return true;
        for (String v : cosm.values()) if (!v.isEmpty()) return true;
        return false;
    }

    private JsonObject req() {
        JsonObject b = new JsonObject();
        b.addProperty("vuuid", sel);
        b.add("config", config());
        return b;
    }

    private void touch() {
        dirty = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (TuneClient.applied) {
            TuneClient.applied = false;
            // datele masinii s-au reinoit (open): starea reala devine noua baza
            reset();
        }
        if (dirty && !sel.isEmpty() && System.currentTimeMillis() - reqAt > 300) {
            dirty = false;
            reqAt = System.currentTimeMillis();
            if (changed()) TuneClient.post("quote", req());
            else TuneClient.quote = null;
        }
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        JsonObject d = TuneClient.data;
        FTheme.accent = AMBER;
        top(g, "Custom Garage", "Tuning, service și inspecție pe vehiculele tale", mx, my);
        if (d == null) return;
        balance(g, "CASH", AutoClient.d(d, "money"), W - 44, 16);
        JsonArray cars = d.getAsJsonArray("cars");
        if (cars == null || cars.size() == 0) {
            FUi.empty(g, "layers", "Nu ai vehicule în garaj", "Parchează o mașină în garaj ca s-o aduci la atelier.", W / 2f, H / 2f, 320);
            return;
        }
        if (car() == null) select(cars.get(0).getAsJsonObject());
        rail(g, cars, mx, my);
        stage(g, mx, my);
        side(g, d, mx, my);
        bar(g, d, mx, my);
        if (TuneClient.invoice != null) invoice(g, mx, my);
        if (!TuneClient.msg.isEmpty() && System.currentTimeMillis() - TuneClient.msgAt < 9000) {
            t(g, clip(TuneClient.msg, W - 40, 7.4f, true), 18, H - 6, 7.4f, TuneClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        drawModal(g, "Resetezi modificările?", "Revii la starea actuală a vehiculului.", "RESETEAZĂ", "RENUNȚĂ", false, mx, my);
    }

    // ------------------------------------------------------------------ stanga: masinile mele

    private void rail(GuiGraphics g, JsonArray cars, int mx, int my) {
        float x = 18;
        float y = 62;
        t(g, "VEHICULELE TALE", x, y + 6, 6f, FTheme.FAINT);
        int rows = 7;
        carScroll = Math.max(0, Math.min(carScroll, Math.max(0, cars.size() - rows)));
        for (int i = 0; i < rows && carScroll + i < cars.size(); i++) {
            final JsonObject c = cars.get(carScroll + i).getAsJsonObject();
            float cy = y + 14 + i * 40;
            boolean on = AutoClient.s(c, "vuuid").equals(sel);
            Gfx.rrect(g, x, cy, 150, 36, 8f, on ? FTheme.alpha(AMBER, 56) : FTheme.BG2);
            t(g, clip(AutoClient.s(c, "name"), 130, 7.6f, true), x + 8, cy + 14, 7.6f, FTheme.TEXT);
            t(g, AutoClient.s(c, "plate"), x + 8, cy + 27, 6.4f, FTheme.MUTED);
            if (AutoClient.b(c, "out")) pill(g, "ÎN LUME", x + 96, cy + 4, FTheme.WARN);
            hit((int) x, (int) cy, 150, 36, () -> select(c));
        }
        boolean mech = AutoClient.b(TuneClient.data, "mechanic");
        btn(g, "cg-ord", mech ? "COMENZI (MECANIC)" : "COMENZILE MELE", null, x, H - 54, 150, 20, FUi.SOFT, true, mx, my, () -> {
            showOrders = !showOrders;
            TuneClient.post("orders", null);
        });
    }

    // ------------------------------------------------------------------ centru: masina

    private void stage(GuiGraphics g, int mx, int my) {
        JsonObject c = car();
        if (c == null) return;
        float x = 180;
        float y = 62;
        float w = 330;
        float h = 250;
        Gfx.rrect(g, x, y, w, h, 12f, FTheme.BG2);
        long now = System.currentTimeMillis();
        if (!drag) yaw += (now - lastAnim) * 0.01f;
        lastAnim = now;
        boolean real = VehiclePreview.draw(g, AutoClient.s(c, "type"), caps(), config(), x, y, w, h - 14, yaw, pitch, zoom);
        if (!real) {
            float cx = x + w / 2f;
            float cy = y + h * 0.5f;
            int rgb = color >= 0 ? color : 0x9CA3AF;
            Gfx.rrect(g, cx - 70, cy - 16, 140, 30, 11f, 0xFF000000 | rgb);
            Gfx.rrect(g, cx - 42, cy - 38, 80, 26, 9f, FTheme.alpha(0xFF000000 | rgb, 210));
            Gfx.rrect(g, cx - 54, cy + 6, 24, 24, 12f, 0xFF0E1116);
            Gfx.rrect(g, cx + 30, cy + 6, 24, 24, 12f, 0xFF0E1116);
            t(g, "Previzualizarea 3D e disponibilă pe 1.20.1", x + 10, y + h - 20, 6f, FTheme.FAINT);
        }
        tx(g, AutoClient.s(c, "name"), x + 12, y + 20, 10f, FTheme.TEXT);
        t(g, AutoClient.s(c, "plate") + "  ·  " + FScreen.num(AutoClient.d(c, "odometerKm")) + " km", x + 12, y + 32, 6.8f, FTheme.MUTED);
        hit((int) x, (int) y, (int) w, (int) h, () -> drag = true);
        // stare reala
        JsonObject st = state();
        float by = y + h + 10;
        double mh = AutoClient.d(st, "maxHealth");
        double hp = AutoClient.d(st, "health");
        double ec = AutoClient.d(st, "energyCap");
        double en = AutoClient.d(st, "energy");
        bar2(g, "CAROSERIE", mh > 0 ? hp / mh : 0, mh > 0, x, by, 156, FTheme.OK);
        bar2(g, "COMBUSTIBIL", ec > 0 ? en / ec : 0, ec > 0, x + 174, by, 156, AMBER);
        String itp = AutoClient.d(c, "itpUntil") > System.currentTimeMillis() ? "ITP valabil" : "ITP expirat";
        String rca = AutoClient.d(c, "insUntil") > System.currentTimeMillis() ? "RCA valabil" : "RCA expirat";
        pill(g, itp, x, by + 28, AutoClient.d(c, "itpUntil") > System.currentTimeMillis() ? FTheme.OK : FTheme.DANGER);
        pill(g, rca, x + 74, by + 28, AutoClient.d(c, "insUntil") > System.currentTimeMillis() ? FTheme.OK : FTheme.DANGER);
    }

    private void bar2(GuiGraphics g, String label, double frac, boolean known, float x, float y, float w, int col) {
        t(g, label, x, y + 6, 5.8f, FTheme.FAINT);
        Gfx.rrect(g, x, y + 10, w, 6f, 3f, FTheme.PANEL);
        if (known) Gfx.rrect(g, x, y + 10, Math.max(4f, (float) (w * Math.max(0, Math.min(1, frac)))), 6f, 3f, col);
        tr(g, known ? Math.round(frac * 100) + "%" : "—", x + w, y + 6, 5.8f, FTheme.MUTED);
    }

    // ------------------------------------------------------------------ dreapta: categorii + optiuni

    private boolean supports(int i) {
        JsonObject c = caps();
        switch (i) {
            case 0: return AutoClient.b(c, "canPaint") || AutoClient.b(c, "canWheels") || (c.has("cosmetics") && c.getAsJsonObject("cosmetics").size() > 0);
            case 1: return (AutoClient.b(c, "hasEngine") && AutoClient.arr(c, "tiers").size() > 1) || (AutoClient.b(c, "canWheels") && AutoClient.arr(c, "wheelTypes").size() > 1);
            default: return true;
        }
    }

    private void side(GuiGraphics g, JsonObject d, int mx, int my) {
        float x = 524;
        float y = 62;
        float w = W - x - 18;
        float tx0 = x;
        for (int i = 0; i < CATS.length; i++) {
            if (!supports(i)) continue;
            final int n = i;
            tx0 += chipAt(g, "cg-c" + i, SHORT[i], tx0, y, 16, cat == i && !showOrders, mx, my, () -> {
                cat = n;
                showOrders = false;
            });
        }
        t(g, showOrders ? "COMENZI" : CATS[cat], x, y + 32, 7f, FTheme.MUTED);
        if (!supports(cat)) cat = 2;
        JsonObject c = caps();
        float cy = y + 42;
        if (showOrders) {
            orders(g, x, cy, w, mx, my);
            return;
        }
        if (cat == 0) visual(g, d, c, x, cy, w, mx, my);
        else if (cat == 1) performance(g, d, c, x, cy, w, mx, my);
        else if (cat == 2) services(g, d, x, cy, w, mx, my);
        else extras(g, d, x, cy, w, mx, my);
    }

    private void swatches(GuiGraphics g, String label, int cur, float x, float y, boolean rimMode, int mx, int my) {
        t(g, label, x, y, 6f, FTheme.FAINT);
        for (int i = 0; i < SWATCH.length; i++) {
            final int c = SWATCH[i];
            float sx = x + (i % 6) * 29;
            float sy = y + 6 + (i / 6) * 22;
            boolean on = cur >= 0 && (cur & 0xFFFFFF) == c;
            Gfx.rrect(g, sx - 2, sy - 2, 24, 18, 6f, on ? FTheme.TEXT : FTheme.LINE);
            Gfx.rrect(g, sx, sy, 20, 14, 5f, 0xFF000000 | c);
            hit((int) sx, (int) sy, 20, 14, () -> {
                if (rimMode) rim = c;
                else color = c;
                touch();
            });
        }
    }

    private void visual(GuiGraphics g, JsonObject d, JsonObject c, float x, float y, float w, int mx, int my) {
        JsonObject opt = AutoClient.obj(d, "opt");
        if (AutoClient.b(c, "canPaint")) {
            swatches(g, "VOPSEA  ·  " + FScreen.lei(AutoClient.d(opt, "paint")), color, x, y, false, mx, my);
            y += 56;
        }
        if (AutoClient.b(c, "canWheels")) {
            swatches(g, "JANTE  ·  " + FScreen.lei(AutoClient.d(opt, "rim")), rim, x, y, true, mx, my);
            y += 56;
        }
        if (c.has("cosmetics")) {
            for (Map.Entry<String, JsonElement> e : c.getAsJsonObject("cosmetics").entrySet()) {
                if (y > 270) break;
                final String slot = e.getKey();
                JsonArray models = e.getValue().getAsJsonArray();
                t(g, clip(slot.substring(slot.indexOf(':') + 1).replace('_', ' ').toUpperCase(Locale.ROOT), w, 6f, true) + "  ·  " + FScreen.lei(AutoClient.d(opt, "cosmetic")), x, y, 6f, FTheme.FAINT);
                float cx = x;
                String cur = cosm.getOrDefault(slot, "");
                cx += chipAt(g, "cg-k0" + slot, "FĂRĂ", cx, y + 5, 14, cur.isEmpty(), mx, my, () -> {
                    cosm.remove(slot);
                    touch();
                });
                for (JsonElement m : models) {
                    final String model = m.getAsString();
                    String lb = model.substring(model.indexOf(':') + 1).replace('_', ' ').toUpperCase(Locale.ROOT);
                    if (cx + FUi.chipWidth(lb, 14, false) > x + w) break;
                    cx += chipAt(g, "cg-k" + slot + model, lb, cx, y + 5, 14, model.equals(cur), mx, my, () -> {
                        cosm.put(slot, model);
                        touch();
                    });
                }
                y += 30;
            }
        }
    }

    private void performance(GuiGraphics g, JsonObject d, JsonObject c, float x, float y, float w, int mx, int my) {
        JsonObject opt = AutoClient.obj(d, "opt");
        JsonArray tiers = AutoClient.arr(c, "tiers");
        if (AutoClient.b(c, "hasEngine") && tiers.size() > 1) {
            t(g, "MOTOR", x, y, 6f, FTheme.FAINT);
            double basePow = 1;
            for (JsonElement e : tiers) if (AutoClient.s(e.getAsJsonObject(), "name").equals(AutoClient.s(state(), "engine"))) basePow = Math.max(0.01, AutoClient.d(e.getAsJsonObject(), "power"));
            for (JsonElement e : tiers) {
                final JsonObject t = e.getAsJsonObject();
                final String n = AutoClient.s(t, "name");
                float cy = y + 6;
                boolean on = n.equals(engine);
                Gfx.rrect(g, x, cy, w, 32, 7f, on ? FTheme.alpha(AMBER, 60) : FTheme.BG2);
                t(g, n.toUpperCase(Locale.ROOT) + "  nivel " + UpgradeLevel.of(n), x + 8, cy + 13, 7.4f, FTheme.TEXT);
                t(g, "putere ×" + String.format(Locale.US, "%.2f", AutoClient.d(t, "power")) + "  ·  viteză max +" + String.format(Locale.US, "%.1f", AutoClient.d(t, "addSpeed")), x + 8, cy + 25, 6f, FTheme.MUTED);
                tr(g, FScreen.lei(AutoClient.d(AutoClient.obj(opt, "engine"), n)), x + w - 8, cy + 13, 6.6f, FTheme.GOLD);
                if (compare && !n.equals(AutoClient.s(state(), "engine"))) tr(g, (AutoClient.d(t, "power") >= basePow ? "+" : "") + Math.round((AutoClient.d(t, "power") / basePow - 1) * 100) + "% putere", x + w - 8, cy + 25, 6f, AutoClient.d(t, "power") >= basePow ? FTheme.OK : FTheme.DANGER);
                hit((int) x, (int) cy, (int) w, 32, () -> {
                    engine = n;
                    touch();
                });
                y += 36;
            }
            y += 8;
        }
        JsonArray wts = AutoClient.arr(c, "wheelTypes");
        if (AutoClient.b(c, "canWheels") && wts.size() > 1) {
            t(g, "ROȚI / ANVELOPE", x, y, 6f, FTheme.FAINT);
            for (JsonElement e : wts) {
                final JsonObject t = e.getAsJsonObject();
                final String n = AutoClient.s(t, "id");
                float cy = y + 6;
                boolean on = n.equals(wheels);
                Gfx.rrect(g, x, cy, w, 32, 7f, on ? FTheme.alpha(AMBER, 60) : FTheme.BG2);
                t(g, n.replace('_', ' ').toUpperCase(Locale.ROOT), x + 8, cy + 13, 7.4f, FTheme.TEXT);
                t(g, "șosea " + pct(AutoClient.d(t, "road")) + "  ·  pământ " + pct(AutoClient.d(t, "dirt")) + "  ·  zăpadă " + pct(AutoClient.d(t, "snow")), x + 8, cy + 25, 6f, FTheme.MUTED);
                tr(g, FScreen.lei(AutoClient.d(AutoClient.obj(opt, "wheels"), n)), x + w - 8, cy + 13, 6.6f, FTheme.GOLD);
                hit((int) x, (int) cy, (int) w, 32, () -> {
                    wheels = n;
                    touch();
                });
                y += 36;
            }
        }
        if (AutoClient.b(d, "advancedNeedsMechanic") && engineChanged()) {
            t(g, "Motorul se montează doar de un mecanic: se creează o comandă.", x, Math.min(y + 12, 330), 6.2f, FTheme.WARN);
        }
    }

    private boolean engineChanged() {
        return !engine.isEmpty() && !engine.equals(AutoClient.s(state(), "engine"));
    }

    private static String pct(double v) {
        return Math.round(v * 100) + "%";
    }

    /** Nivelul afisat al treptei: pozitia in ordinea reala a modului. */
    private static final class UpgradeLevel {
        static int of(String tier) {
            String[] o = {"iron", "gold", "diamond", "netherite"};
            for (int i = 0; i < o.length; i++) if (o[i].equals(tier)) return i + 1;
            return 0;
        }
    }

    private void services(GuiGraphics g, JsonObject d, float x, float y, float w, int mx, int my) {
        JsonObject st = state();
        double mh = AutoClient.d(st, "maxHealth");
        double hp = AutoClient.d(st, "health");
        boolean canRepair = mh > 0 && hp < mh - 0.01 && !AutoClient.b(car(), "out");
        double missing = mh > 0 ? (mh - hp) / mh * 100.0 : 0;
        double price = missing * AutoClient.d(d, "repairPerPercent") * (1 + AutoClient.d(d, "taxPct") / 100.0);
        Gfx.rrect(g, x, y, w, 56, 8f, FTheme.BG2);
        t(g, "REPARAȚIE CAROSERIE", x + 8, y + 14, 7.4f, FTheme.TEXT);
        t(g, mh > 0 ? "Uzură " + Math.round(missing) + "%  ·  cost cu taxe " + FScreen.lei(Math.round(price)) : "Vehiculul nu raportează uzura.", x + 8, y + 27, 6.2f, FTheme.MUTED);
        btn(g, "cg-rep", "REPARĂ", null, x + 8, y + 32, 90, 18, FUi.PRIMARY, canRepair, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("vuuid", sel);
            b.addProperty("method", card ? "card" : "cash");
            TuneClient.post("repair", b);
        });
        y += 64;
        Gfx.rrect(g, x, y, w, 56, 8f, FTheme.BG2);
        t(g, "INSPECȚIE TEHNICĂ", x + 8, y + 14, 7.4f, FTheme.TEXT);
        t(g, "Raport digital: stare, motor, roți, ITP/RCA, istoric.  " + FScreen.lei(AutoClient.d(d, "diagnosticsFee")), x + 8, y + 27, 6f, FTheme.MUTED);
        btn(g, "cg-ins", "SOLICITĂ RAPORT", null, x + 8, y + 32, 120, 18, FUi.SOFT, true, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("vuuid", sel);
            b.addProperty("method", card ? "card" : "cash");
            TuneClient.post("inspect", b);
        });
        y += 64;
        JsonObject rp = TuneClient.report;
        if (rp != null && AutoClient.s(AutoClient.obj(rp, "car"), "vuuid").equals(sel)) {
            JsonObject rc = AutoClient.obj(rp, "car");
            JsonObject rs = AutoClient.obj(rc, "state");
            card(g, x, y, w, 100);
            t(g, "RAPORT · " + AutoClient.s(rc, "plate"), x + 8, y + 14, 7f, FTheme.TEXT);
            t(g, "Motor: " + (AutoClient.s(rs, "engine").isEmpty() ? "n/a" : AutoClient.s(rs, "engine")) + "  ·  Roți: " + (AutoClient.s(rs, "wheels").isEmpty() ? "n/a" : AutoClient.s(rs, "wheels")), x + 8, y + 28, 6.4f, FTheme.MUTED);
            t(g, "Caroserie " + Math.round(AutoClient.d(rs, "health")) + "/" + Math.round(AutoClient.d(rs, "maxHealth")) + "  ·  " + FScreen.num(AutoClient.d(rc, "odometerKm")) + " km", x + 8, y + 40, 6.4f, FTheme.MUTED);
            int row = 0;
            for (JsonElement e : AutoClient.arr(rp, "history")) {
                if (row >= 4) break;
                JsonObject h = e.getAsJsonObject();
                t(g, clip(AutoClient.s(h, "kind") + ": " + AutoClient.s(h, "text"), w - 16, 6f, true), x + 8, y + 56 + row * 10, 6f, FTheme.FAINT);
                row++;
            }
        }
    }

    private void extras(GuiGraphics g, JsonObject d, float x, float y, float w, int mx, int my) {
        t(g, "PRESETURI (" + AutoClient.arr(d, "presets").size() + "/" + (int) AutoClient.d(d, "maxPresets") + ")", x, y, 6f, FTheme.FAINT);
        input(g, "pname", "Nume preset", x, y + 6, w - 76, 18, 24, mx, my);
        btn(g, "cg-ps", "SALVEAZĂ", null, x + w - 70, y + 6, 70, 18, FUi.PRIMARY, true, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("name", text("pname"));
            b.addProperty("type", AutoClient.s(car(), "type"));
            b.add("config", config());
            TuneClient.post("preset.save", b);
        });
        float py = y + 32;
        int n = 0;
        for (JsonElement e : AutoClient.arr(d, "presets")) {
            if (n++ >= 8) break;
            final JsonObject p = e.getAsJsonObject();
            boolean fits = AutoClient.s(p, "type").equals(AutoClient.s(car(), "type"));
            Gfx.rrect(g, x, py, w, 24, 7f, FTheme.BG2);
            t(g, clip(AutoClient.s(p, "name"), w - 120, 7f, true), x + 8, py + 15, 7f, fits ? FTheme.TEXT : FTheme.FAINT);
            btn(g, "cg-pl" + n, "ÎNCARCĂ", null, x + w - 112, py + 3, 62, 18, FUi.SOFT, fits, mx, my, () -> loadPreset(p));
            iconBtn(g, "cg-pd" + n, "close", x + w - 44, py + 3, 18, false, mx, my, () -> {
                JsonObject b = new JsonObject();
                b.addProperty("name", AutoClient.s(p, "name"));
                TuneClient.post("preset.del", b);
            });
            py += 28;
        }
        if (n == 0) t(g, "Niciun preset salvat. Configurează mașina și salvează-l aici.", x, py + 10, 6.4f, FTheme.MUTED);
        t(g, "Un preset cuprinde vopsea, jante, motor, roți și accesorii. Se aplică doar pe același model.", x, 330, 5.8f, FTheme.FAINT);
    }

    private void loadPreset(JsonObject p) {
        JsonObject c = AutoClient.obj(p, "config");
        JsonObject caps = caps();
        reset();
        if (c.has("color") && AutoClient.b(caps, "canPaint")) color = (int) AutoClient.d(c, "color");
        if (c.has("rim") && AutoClient.b(caps, "canWheels")) rim = (int) AutoClient.d(c, "rim");
        if (c.has("engine") && AutoClient.b(caps, "hasEngine")) engine = AutoClient.s(c, "engine");
        if (c.has("wheels") && AutoClient.b(caps, "canWheels")) wheels = AutoClient.s(c, "wheels");
        for (Map.Entry<String, JsonElement> e : AutoClient.obj(c, "cosm").entrySet()) cosm.put(e.getKey(), e.getValue().getAsString());
        touch();
    }

    // ------------------------------------------------------------------ comenzi mecanic

    private void orders(GuiGraphics g, float x, float y, float w, int mx, int my) {
        JsonObject o = TuneClient.orders;
        if (o == null) {
            t(g, "Se încarcă...", x, y + 10, 7f, FTheme.MUTED);
            return;
        }
        JsonArray arr = AutoClient.arr(o, "orders");
        if (arr.size() == 0) {
            FUi.empty(g, "layers", "Nicio comandă", "Motorul se montează doar prin mecanic.", x + w / 2f, y + 60, w);
            return;
        }
        boolean mech = AutoClient.b(o, "mechanic");
        oScroll = Math.max(0, Math.min(oScroll, Math.max(0, arr.size() - 4)));
        for (int i = oScroll; i < arr.size() && i < oScroll + 4; i++) {
            final JsonObject r = arr.get(i).getAsJsonObject();
            float cy = y + (i - oScroll) * 64;
            Gfx.rrect(g, x, cy, w, 60, 8f, FTheme.BG2);
            String stt = AutoClient.s(r, "status");
            t(g, AutoClient.s(r, "id") + "  " + clip(AutoClient.s(r, "vehicle"), 90, 7f, true), x + 8, cy + 13, 7f, FTheme.TEXT);
            pill(g, stt, x + w - 74, cy + 4, "PAID".equals(stt) ? FTheme.OK : "CANCELLED".equals(stt) || "EXPIRED".equals(stt) ? FTheme.DANGER : AMBER);
            t(g, clip(AutoClient.s(r, "customerName") + ": " + AutoClient.s(r, "summary"), w - 16, 6f, true), x + 8, cy + 25, 6f, FTheme.MUTED);
            if (AutoClient.d(r, "total") > 0) t(g, "Total " + FScreen.lei(AutoClient.d(r, "total")) + " (manoperă " + FScreen.lei(AutoClient.d(r, "labour")) + ")", x + 8, cy + 36, 6f, FTheme.GOLD);
            final String id = AutoClient.s(r, "id");
            if (mech && "PENDING".equals(stt)) btn(g, "cg-tk" + i, "PRELUARE", null, x + 8, cy + 40, 80, 16, FUi.PRIMARY, true, mx, my, () -> idPost("order.take", id));
            if (mech && "TAKEN".equals(stt)) btn(g, "cg-dn" + i, "FINALIZEAZĂ + FACTURĂ", null, x + 8, cy + 40, 140, 16, FUi.PRIMARY, true, mx, my, () -> idPost("order.done", id));
            if ("INVOICED".equals(stt) && !mech) btn(g, "cg-pay" + i, "CONFIRMĂ ȘI PLĂTEȘTE", null, x + 8, cy + 40, 140, 16, FUi.PRIMARY, true, mx, my, () -> payOrder(id));
            if (stt.equals("PENDING") || stt.equals("TAKEN") || stt.equals("INVOICED")) btn(g, "cg-cx" + i, "ANULEAZĂ", null, x + w - 78, cy + 40, 70, 16, FUi.GHOST, true, mx, my, () -> idPost("order.cancel", id));
        }
    }

    private static void idPost(String act, String id) {
        JsonObject b = new JsonObject();
        b.addProperty("id", id);
        TuneClient.post(act, b);
    }

    private void payOrder(String id) {
        JsonObject b = new JsonObject();
        b.addProperty("id", id);
        b.addProperty("method", card ? "card" : "cash");
        TuneClient.post("order.pay", b);
        TuneClient.invoice = null;
    }

    private void invoice(GuiGraphics g, int mx, int my) {
        JsonObject o = AutoClient.obj(TuneClient.invoice, "order");
        hit(0, 0, W, H, () -> {});
        Gfx.rrect(g, 0, 0, W, H, 0, FTheme.SCRIM);
        float w = 340;
        float x = (W - w) / 2f;
        float y = 80;
        card(g, x, y, w, 250);
        tx(g, "Factură de tuning " + AutoClient.s(o, "id"), x + 18, y + 26, 10f, FTheme.TEXT);
        t(g, AutoClient.s(o, "vehicle") + "  ·  mecanic " + AutoClient.s(o, "mechanicName"), x + 18, y + 40, 6.6f, FTheme.MUTED);
        float ly = y + 60;
        for (JsonElement e : AutoClient.arr(TuneClient.invoice, "lines")) {
            JsonArray l = e.getAsJsonArray();
            t(g, clip(l.get(0).getAsString(), 200, 7f, false), x + 18, ly, 7f, FTheme.TEXT);
            tr(g, FScreen.lei(l.get(1).getAsDouble()), x + w - 18, ly, 7f, FTheme.TEXT);
            ly += 12;
            if (ly > y + 150) break;
        }
        String[][] rows = {{"Piese", FScreen.lei(AutoClient.d(o, "parts"))}, {"Manoperă", FScreen.lei(AutoClient.d(o, "labour"))}, {"Taxe", FScreen.lei(AutoClient.d(o, "tax"))}};
        for (int i = 0; i < rows.length; i++) {
            t(g, rows[i][0], x + 18, y + 168 + i * 12, 7f, FTheme.MUTED);
            tr(g, rows[i][1], x + w - 18, y + 168 + i * 12, 7f, FTheme.TEXT);
        }
        tx(g, "TOTAL", x + 18, y + 218, 9f, FTheme.TEXT);
        tr(g, FScreen.lei(AutoClient.d(o, "total")), x + w - 18, y + 218, 10f, FTheme.GOLD);
        final String id = AutoClient.s(o, "id");
        btn(g, "cg-iv-ok", "CONFIRMĂ ȘI PLĂTEȘTE", null, x + w - 190, y + 226, 172, 20, FUi.PRIMARY, true, mx, my, () -> payOrder(id));
        btn(g, "cg-iv-no", "MAI TÂRZIU", null, x + 18, y + 226, 100, 20, FUi.GHOST, true, mx, my, () -> TuneClient.invoice = null);
    }

    // ------------------------------------------------------------------ jos: actiuni

    private void bar(GuiGraphics g, JsonObject d, int mx, int my) {
        float y = H - 54;
        float x = 180;
        Gfx.rrect(g, x, y, W - x - 18, 40, 10f, FTheme.BG2);
        JsonObject q = TuneClient.quote;
        boolean has = changed();
        boolean ok = has && q != null && AutoClient.b(q, "ok") && AutoClient.s(q, "vuuid").equals(sel);
        if (has && q != null && !AutoClient.b(q, "ok")) {
            t(g, clip(AutoClient.s(q, "msg"), 260, 6.8f, true), x + 12, y + 24, 6.8f, FTheme.DANGER);
        } else if (ok) {
            t(g, "Piese " + FScreen.lei(AutoClient.d(q, "parts")) + "  ·  manoperă " + FScreen.lei(AutoClient.d(q, "labour")) + "  ·  taxe " + FScreen.lei(AutoClient.d(q, "tax")), x + 12, y + 16, 6.4f, FTheme.MUTED);
            tx(g, FScreen.lei(AutoClient.d(q, "total")), x + 12, y + 31, 10f, FTheme.GOLD);
            if (AutoClient.b(q, "mechanic")) pill(g, "NECESITĂ MECANIC", x + 112, y + 21, AMBER);
        } else {
            t(g, has ? "Se calculează..." : "Alege modificările din panoul din dreapta.", x + 12, y + 24, 6.8f, FTheme.FAINT);
        }
        float bx = x + 292;
        chipAt(g, "cg-pm0", "CASH", bx, y + 4, 14, !card, mx, my, () -> card = false);
        if (AutoClient.b(d, "card")) chipAt(g, "cg-pm1", "CARD", bx + 44, y + 4, 14, card, mx, my, () -> card = true);
        final boolean mech = ok && AutoClient.b(q, "mechanic");
        btn(g, "cg-apply", mech ? "TRIMITE COMANDA" : "APLICĂ", null, W - 18 - 100, y + 4, 92, 32, FUi.PRIMARY, ok, mx, my, () -> {
            JsonObject b = req();
            b.addProperty("method", card ? "card" : "cash");
            TuneClient.post("apply", b);
        });
        btn(g, "cg-cmp", compare ? "ASCUNDE" : "COMPARĂ", null, bx - 6, y + 22, 64, 14, FUi.GHOST, true, mx, my, () -> compare = !compare);
        btn(g, "cg-rst", "RESET", null, bx + 62, y + 22, 52, 14, FUi.GHOST, has, mx, my, () -> openModal(this::reset));
        btn(g, "cg-can", "ANULEAZĂ", null, bx + 118, y + 22, 66, 14, FUi.GHOST, has, mx, my, this::reset);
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
        double lx = (mx - ox) / sc;
        if (lx < 170) carScroll -= (int) Math.signum(delta);
        else if (lx < 520) zoom = Math.max(0.6f, Math.min(2.2f, zoom + (float) delta * 0.1f));
        else oScroll -= (int) Math.signum(delta);
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
        VehiclePreview.clear();
    }
}
