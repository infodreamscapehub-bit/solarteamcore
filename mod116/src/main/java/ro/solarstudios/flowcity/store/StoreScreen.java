package ro.solarstudios.flowcity.store;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Ecranul magazinului. Fiecare tip are paleta si aspectul lui: piata = grila, haine = lookbook cu previzualizare, electronice/piese = lista tehnica,
 * armurarie = banner de autorizatie. Cosul e local, dar stocul, pretul final si documentele cerute sunt verificate de server la plata.
 */
public final class StoreScreen extends FScreen {
    private static final int W = 640;
    private static final int H = 380;

    private String cat = "";
    private int scroll;
    private String selected = "";
    private boolean manage;
    private String mgProd = "";

    public StoreScreen() {
        super("Magazin", W, H);
    }

    private static int accentOf(String type) {
        switch (type) {
            case "haine": return 0xFFE879A9;
            case "electronice": return 0xFF38BDF8;
            case "bricolaj": return 0xFFF59E0B;
            case "agro": return 0xFF84CC16;
            case "piese": return 0xFFEF4444;
            case "sport": return 0xFF22D3EE;
            case "armurarie": return 0xFFA3A3A3;
            default: return 0xFF4ADE80;
        }
    }

    private static boolean listMode(String type) {
        return "electronice".equals(type) || "piese".equals(type) || "bricolaj".equals(type) || "armurarie".equals(type);
    }

    @Override
    public void tick() {
        super.tick();
        if (StoreClient.receipt != null && System.currentTimeMillis() - StoreClient.receipt.get("at").getAsLong() > 3_600_000L) StoreClient.receipt = null;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        JsonObject cat0 = StoreClient.catalog;
        shell(g);
        if (cat0 == null) {
            top(g, "Magazin", "", mx, my);
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        JsonObject st = cat0.getAsJsonObject("store");
        String type = StoreClient.s(st, "type");
        int ac = accentOf(type);
        FTheme.accent = ac;
        top(g, StoreClient.s(st, "title"), StoreClient.s(st, "tagline"), mx, my);
        balance(g, "CASH", StoreClient.d(cat0, "cash"), W - 44, 16);
        boolean canManage = StoreClient.b(st, "canManage");
        float tx0 = 18;
        List<String> cats = new ArrayList<>();
        for (com.google.gson.JsonElement e : StoreClient.arr(st, "cats")) cats.add(e.getAsString());
        if (!manage) {
            tx0 += chipAt(g, "st-all", "TOATE", tx0, 58, 18, cat.isEmpty(), mx, my, () -> {
                cat = "";
                scroll = 0;
            }) + 4;
            for (int i = 0; i < cats.size(); i++) {
                final String c = cats.get(i);
                if (tx0 > 330) break;
                tx0 += chipAt(g, "st-c" + i, c.toUpperCase(Locale.ROOT), tx0, 58, 18, c.equals(cat), mx, my, () -> {
                    cat = c;
                    scroll = 0;
                }) + 4;
            }
        }
        if (canManage) {
            chipAt(g, "st-mg", manage ? "← CATALOG" : "GESTIUNE", W - 130, 58, 18, manage, mx, my, () -> manage = !manage);
        }
        if (!manage) input(g, "st-q", "Caută...", 356, 56, 130, 20, 24, mx, my);
        if (!StoreClient.s(st, "type").isEmpty() && StoreClient.arr(st, "requires").size() > 0 && !manage) {
            StringBuilder b = new StringBuilder("Necesită: ");
            for (int i = 0; i < StoreClient.arr(st, "requires").size(); i++) b.append(i > 0 ? ", " : "").append(StoreClient.arr(st, "requires").get(i).getAsString());
            Gfx.rrect(g, 18, 82, W - 36 - 200, 16, 6f, FTheme.alpha(0xFFEF4444, 40));
            t(g, clip(b.toString() + " (valabil, de la Servicii Primărie)", W - 36 - 214, 6.6f, true), 26, 93.5f, 6.6f, 0xFFFCA5A5);
        }
        if (manage) manage(g, cat0, st, mx, my);
        else if (StoreClient.receipt != null) receipt(g, mx, my);
        else catalog(g, cat0, st, type, ac, mx, my);
        if (!StoreClient.msg.isEmpty() && System.currentTimeMillis() - StoreClient.msgAt < 8000) {
            t(g, clip(StoreClient.msg, W - 40, 7.4f, true), 18, H - 8, 7.4f, StoreClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
    }

    private List<JsonObject> visible(JsonObject cat0) {
        String q = text("st-q") == null ? "" : text("st-q").trim().toLowerCase(Locale.ROOT);
        List<JsonObject> out = new ArrayList<>();
        for (com.google.gson.JsonElement e : StoreClient.arr(cat0, "products")) {
            JsonObject p = e.getAsJsonObject();
            if (!StoreClient.b(p, "enabled")) continue;
            if (!cat.isEmpty() && !cat.equals(StoreClient.s(p, "cat"))) continue;
            if (!q.isEmpty()) {
                boolean hit = StoreClient.s(p, "name").toLowerCase(Locale.ROOT).contains(q);
                for (com.google.gson.JsonElement tg : StoreClient.arr(p, "tags")) if (tg.getAsString().toLowerCase(Locale.ROOT).contains(q)) hit = true;
                if (!hit) continue;
            }
            out.add(p);
        }
        return out;
    }

    private void catalog(GuiGraphics g, JsonObject cat0, JsonObject st, String type, int ac, int mx, int my) {
        List<JsonObject> ps = visible(cat0);
        boolean list = listMode(type);
        float gx = 18;
        float gy = StoreClient.arr(st, "requires").size() > 0 ? 104 : 84;
        float gw = W - 36 - 206;
        float gh = H - gy - 18;
        int cols = list ? 1 : 3;
        float cw = (gw - (cols - 1) * 8) / cols;
        float ch = list ? 40 : 66;
        int rows = Math.max(1, (int) (gh / (ch + 8)));
        int totalRows = (ps.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, totalRows - rows)));
        if (ps.isEmpty()) FUi.empty(g, "layers", "Niciun produs", "Schimbă categoria sau căutarea.", gx + gw / 2f, gy + 60, 240);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = (scroll + r) * cols + c;
                if (i >= ps.size()) break;
                final JsonObject p = ps.get(i);
                float x = gx + c * (cw + 8);
                float y = gy + r * (ch + 8);
                boolean on = StoreClient.s(p, "id").equals(selected);
                boolean locked = StoreClient.b(p, "locked");
                int stock = (int) StoreClient.d(p, "stock");
                FTheme.panel(g, x, y, cw, ch, 9f, on ? FTheme.PANEL : FTheme.BG2, on ? ac : FTheme.LINE);
                float lw = list ? 40 : cw;
                if ("haine".equals(type)) {
                    int col = parseColor(StoreClient.s(p, "color"), ac);
                    Gfx.rrect(g, x + 6, y + 6, 26, ch - 12, 7f, FTheme.alpha(col, 120));
                    garment(g, StoreClient.s(p, "slot"), x + 19, y + ch / 2f, 20, Gfx.mixArgb(col, 0xFFFFFFFF, 0.25f));
                } else {
                    Gfx.rrect(g, x + 6, y + 6, 26, 26, 7f, FTheme.alpha(ac, 60));
                    tc(g, StoreClient.s(p, "name").substring(0, 1).toUpperCase(Locale.ROOT), x + 19, y + 24, 11f, Gfx.mixArgb(ac, 0xFFFFFFFF, 0.5f));
                }
                float nx = x + 38;
                tx(g, clip(StoreClient.s(p, "name"), cw - 46, 7.4f, true), nx, y + 16, 7.4f, locked ? FTheme.MUTED : FTheme.TEXT);
                t(g, lei(StoreClient.d(p, "price")), nx, y + 29, 7.6f, locked ? FTheme.FAINT : ac);
                if (stock == 0) pill(g, "EPUIZAT", nx, y + (list ? 31 : 36), FTheme.DANGER);
                else if (locked) pill(g, "NECESITĂ DOCUMENT", nx, y + (list ? 31 : 36), FTheme.WARN);
                else t(g, stock < 0 ? "disponibil" : "stoc " + stock, nx, y + (list ? 38 : 48), 6f, FTheme.FAINT);
                if (!list) {
                    for (String ln : CartText.wrap(StoreClient.s(p, "desc"), cw - 12, 1)) t(g, ln, x + 8, y + ch - 6, 5.8f, FTheme.FAINT);
                }
                hit((int) x, (int) y, (int) cw, (int) ch, () -> selected = StoreClient.s(p, "id"));
                if (list) {
                    final String pid = StoreClient.s(p, "id");
                    btn(g, "st-add" + i, "+ COȘ", null, x + cw - 64, y + 10, 54, 20, FUi.SOFT, stock != 0 && !locked, mx, my, () -> add(pid, 1));
                }
            }
        }
        FUi.scrollbar(g, gx + gw + 2, gy, rows * (ch + 8), totalRows * (ch + 8), rows * (ch + 8), scroll * (ch + 8));
        side(g, ps, type, ac, mx, my);
    }

    private void add(String id, int q) {
        int cur = StoreClient.cart.getOrDefault(id, 0) + q;
        if (cur <= 0) StoreClient.cart.remove(id);
        else StoreClient.cart.put(id, Math.min(64, cur));
    }

    private JsonObject find(String id) {
        if (StoreClient.catalog == null) return null;
        for (com.google.gson.JsonElement e : StoreClient.arr(StoreClient.catalog, "products")) {
            if (StoreClient.s(e.getAsJsonObject(), "id").equals(id)) return e.getAsJsonObject();
        }
        return null;
    }

    private void side(GuiGraphics g, List<JsonObject> ps, String type, int ac, int mx, int my) {
        float x = W - 18 - 190;
        float y = 84;
        float w = 190;
        float h = H - y - 18;
        FTheme.panel(g, x, y, w, h, 10f, FTheme.BG2, FTheme.LINE);
        float cy = y + 14;
        JsonObject sel = find(selected);
        if (sel != null) {
            tx(g, clip(StoreClient.s(sel, "name"), w - 20, 8.4f, true), x + 10, cy + 4, 8.4f, FTheme.TEXT);
            if ("haine".equals(type)) {
                paperDoll(g, sel, x + w / 2f, cy + 38, ac);
                cy += 78;
            } else {
                for (String ln : CartText.wrap(StoreClient.s(sel, "desc"), w - 20, 3)) {
                    t(g, ln, x + 10, cy + 14, 6.4f, FTheme.MUTED);
                    cy += 9;
                }
                cy += 8;
            }
            boolean locked = StoreClient.b(sel, "locked");
            int stock = (int) StoreClient.d(sel, "stock");
            if (locked) {
                for (String ln : CartText.wrap(StoreClient.s(sel, "lockReason"), w - 20, 3)) {
                    t(g, ln, x + 10, cy + 8, 6.2f, 0xFFFCA5A5);
                    cy += 8.5f;
                }
            } else {
                final String pid = StoreClient.s(sel, "id");
                btn(g, "st-addsel", "ADAUGĂ ÎN COȘ", null, x + 10, cy + 4, w - 20, 18, FUi.PRIMARY, stock != 0, mx, my, () -> add(pid, 1));
            }
            cy += 30;
        } else {
            t(g, "Alege un produs.", x + 10, cy + 6, 6.8f, FTheme.FAINT);
            cy += 24;
        }
        t(g, "COȘ", x + 10, cy, 5.6f, FTheme.FAINT);
        cy += 6;
        double total = 0;
        int shown = 0;
        for (java.util.Map.Entry<String, Integer> e : new ArrayList<>(StoreClient.cart.entrySet())) {
            JsonObject p = find(e.getKey());
            if (p == null) continue;
            double line = StoreClient.d(p, "price") * e.getValue();
            total += line;
            if (shown < 5 && cy + 12 < y + h - 52) {
                final String pid = e.getKey();
                t(g, clip(e.getValue() + "x " + StoreClient.s(p, "name"), w - 78, 6.4f, true), x + 10, cy + 9, 6.4f, FTheme.TEXT);
                t(g, lei(line), x + w - 62, cy + 9, 6.2f, FTheme.MUTED);
                btn(g, "st-m" + shown, "-", null, x + w - 36, cy, 12, 12, FUi.SOFT, true, mx, my, () -> add(pid, -1));
                btn(g, "st-p" + shown, "+", null, x + w - 22, cy, 12, 12, FUi.SOFT, true, mx, my, () -> add(pid, 1));
                cy += 14;
                shown++;
            }
        }
        if (StoreClient.cart.isEmpty()) t(g, "Coșul e gol.", x + 10, cy + 9, 6.4f, FTheme.FAINT);
        float by = y + h - 44;
        tx(g, "TOTAL " + lei(total), x + 10, by, 8.2f, FTheme.TEXT);
        btn(g, "st-pay", "PLĂTEȘTE", null, x + 10, by + 8, w - 20, 24, FUi.PRIMARY, !StoreClient.cart.isEmpty(), mx, my, StoreClient::checkout);
    }

    // ------------------------------------------------------------------ desen procedural al hainelor (2D, fara texturi externe)

    private static int parseColor(String s, int def) {
        if (s == null || s.isEmpty()) return def;
        try {
            return 0xFF000000 | Integer.parseInt(s.replace("#", ""), 16);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static void garment(GuiGraphics g, String slot, float cx, float cy, float s, int col) {
        switch (slot == null ? "" : slot) {
            case "head":
                Gfx.rrect(g, cx - s * 0.45f, cy - s * 0.1f, s * 0.9f, s * 0.4f, s * 0.2f, col);
                Gfx.rrect(g, cx - s * 0.6f, cy + s * 0.2f, s * 1.2f, s * 0.12f, 2f, Gfx.mixArgb(col, 0xFF000000, 0.25f));
                break;
            case "legs":
                Gfx.rrect(g, cx - s * 0.4f, cy - s * 0.5f, s * 0.8f, s * 0.25f, 2f, col);
                Gfx.rrect(g, cx - s * 0.4f, cy - s * 0.25f, s * 0.36f, s * 0.8f, 2f, col);
                Gfx.rrect(g, cx + s * 0.04f, cy - s * 0.25f, s * 0.36f, s * 0.8f, 2f, col);
                break;
            case "feet":
                Gfx.rrect(g, cx - s * 0.55f, cy, s * 0.5f, s * 0.3f, 3f, col);
                Gfx.rrect(g, cx + s * 0.05f, cy, s * 0.5f, s * 0.3f, 3f, col);
                break;
            default:
                Gfx.rrect(g, cx - s * 0.45f, cy - s * 0.4f, s * 0.9f, s * 0.9f, 3f, col);
                Gfx.rrect(g, cx - s * 0.75f, cy - s * 0.4f, s * 0.3f, s * 0.6f, 3f, Gfx.mixArgb(col, 0xFF000000, 0.15f));
                Gfx.rrect(g, cx + s * 0.45f, cy - s * 0.4f, s * 0.3f, s * 0.6f, 3f, Gfx.mixArgb(col, 0xFF000000, 0.15f));
        }
    }

    /** Previzualizare 2D: un manechin simplu pe care se deseneaza piesa aleasa (slot + culoare). Nu e proba 3D pe personaj. */
    private void paperDoll(GuiGraphics g, JsonObject p, float cx, float cy, int ac) {
        int base = 0xFF3A3F4B;
        Gfx.disc(g, cx, cy - 26, 8f, base);
        Gfx.rrect(g, cx - 11, cy - 16, 22, 26, 4f, base);
        Gfx.rrect(g, cx - 17, cy - 15, 6, 22, 3f, base);
        Gfx.rrect(g, cx + 11, cy - 15, 6, 22, 3f, base);
        Gfx.rrect(g, cx - 10, cy + 10, 9, 26, 3f, base);
        Gfx.rrect(g, cx + 1, cy + 10, 9, 26, 3f, base);
        String slot = StoreClient.s(p, "slot");
        int col = parseColor(StoreClient.s(p, "color"), ac);
        switch (slot) {
            case "head":
                garment(g, "head", cx, cy - 31, 18, col);
                break;
            case "legs":
                garment(g, "legs", cx, cy + 16, 22, col);
                break;
            case "feet":
                garment(g, "feet", cx, cy + 30, 18, col);
                break;
            default:
                garment(g, "chest", cx, cy - 4, 22, col);
        }
        tc(g, slot.isEmpty() ? "PIESĂ" : slot.toUpperCase(Locale.ROOT), cx, cy + 50, 5.4f, FTheme.FAINT);
    }

    // ------------------------------------------------------------------ chitanta

    private void receipt(GuiGraphics g, int mx, int my) {
        JsonObject r = StoreClient.receipt;
        float x = 150;
        float y = 90;
        float w = W - 300;
        float h = H - 110;
        FTheme.panel(g, x, y, w, h, 10f, FTheme.PANEL, FTheme.LINE);
        tc(g, "CHITANȚĂ " + StoreClient.s(r, "no"), x + w / 2f, y + 20, 9f, FTheme.TEXT);
        tc(g, StoreClient.s(r, "store") + " · " + new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(r.get("at").getAsLong())), x + w / 2f, y + 32, 6.4f, FTheme.MUTED);
        float ly = y + 50;
        JsonArray lines = StoreClient.arr(r, "lines");
        for (int i = 0; i < Math.min(lines.size(), 8); i++) {
            JsonObject l = lines.get(i).getAsJsonObject();
            t(g, clip((int) StoreClient.d(l, "qty") + "x " + StoreClient.s(l, "name"), w - 110, 6.8f, true), x + 14, ly, 6.8f, FTheme.TEXT);
            t(g, lei(StoreClient.d(l, "total")), x + w - 80, ly, 6.8f, FTheme.MUTED);
            ly += 11;
        }
        tx(g, "TOTAL " + lei(StoreClient.d(r, "total")), x + 14, y + h - 44, 9f, FTheme.TEXT);
        btn(g, "st-rc", "ÎNAPOI LA MAGAZIN", null, x + 14, y + h - 30, w - 28, 22, FUi.PRIMARY, true, mx, my, () -> StoreClient.receipt = null);
    }

    // ------------------------------------------------------------------ gestiune (proprietar / manager)

    private void manage(GuiGraphics g, JsonObject cat0, JsonObject st, int mx, int my) {
        boolean owner = StoreClient.b(st, "isOwner");
        float x = 18;
        float y = 84;
        float w = W - 36;
        t(g, "CASĂ " + lei(StoreClient.d(st, "till")) + "  ·  Proprietar: " + (StoreClient.s(st, "owner").isEmpty() ? "-" : StoreClient.s(st, "owner")) + "  ·  Rol: " + StoreClient.s(st, "role"), x, y + 8, 7f, FTheme.MUTED);
        if (owner) {
            input(g, "st-po", "Sumă retragere", W - 18 - 170, y - 2, 90, 18, 10, mx, my);
            btn(g, "st-pob", "RETRAGE", null, W - 18 - 74, y - 2, 74, 18, FUi.SOFT, true, mx, my, () -> {
                try {
                    StoreClient.payout(Double.parseDouble(text("st-po").replace(',', '.')));
                } catch (NumberFormatException ignored) {
                    StoreClient.msg = "Sumă invalidă.";
                    StoreClient.msgOk = false;
                    StoreClient.msgAt = System.currentTimeMillis();
                }
            });
        }
        List<JsonObject> ps = new ArrayList<>();
        for (com.google.gson.JsonElement e : StoreClient.arr(cat0, "products")) ps.add(e.getAsJsonObject());
        int rowH = 22;
        int vis = (int) ((H - 20 - (y + 20)) / rowH) - 3;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ps.size() - vis)));
        t(g, "PRODUS", x + 8, y + 26, 5.6f, FTheme.FAINT);
        t(g, "STOC", x + 250, y + 26, 5.6f, FTheme.FAINT);
        t(g, "ACHIZIȚIE", x + 300, y + 26, 5.6f, FTheme.FAINT);
        t(g, "VÂNZARE", x + 370, y + 26, 5.6f, FTheme.FAINT);
        for (int i = scroll; i < Math.min(ps.size(), scroll + vis); i++) {
            final JsonObject p = ps.get(i);
            float ry = y + 30 + (i - scroll) * rowH;
            boolean on = StoreClient.s(p, "id").equals(mgProd);
            FTheme.panel(g, x, ry, w, rowH - 3, 6f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            t(g, clip(StoreClient.s(p, "name"), 230, 6.8f, true), x + 8, ry + 12, 6.8f, FTheme.TEXT);
            int qty = (int) StoreClient.d(p, "qty");
            boolean low = qty >= 0 && qty <= (int) StoreClient.d(p, "min");
            t(g, qty < 0 ? "∞" : String.valueOf(qty), x + 250, ry + 12, 6.8f, low ? FTheme.WARN : FTheme.MUTED);
            t(g, lei(StoreClient.d(p, "buy")), x + 300, ry + 12, 6.8f, FTheme.MUTED);
            t(g, lei(StoreClient.d(p, "price")), x + 370, ry + 12, 6.8f, FTheme.TEXT);
            hit((int) x, (int) ry, (int) (w - 0), rowH - 3, () -> mgProd = StoreClient.s(p, "id"));
        }
        float by = H - 46;
        t(g, mgProd.isEmpty() ? "Alege un produs pentru reaprovizionare / preț." : "Produs: " + mgProd, x, by - 2, 6.6f, FTheme.MUTED);
        input(g, "st-rq", "Cantitate", x, by + 2, 70, 18, 5, mx, my);
        btn(g, "st-rqb", "REAPROVIZIONEAZĂ (din casă)", null, x + 76, by + 2, 170, 18, FUi.PRIMARY, !mgProd.isEmpty(), mx, my, () -> {
            try {
                StoreClient.restock(mgProd, Integer.parseInt(text("st-rq").trim()));
            } catch (NumberFormatException ignored) {
                StoreClient.msg = "Cantitate invalidă.";
                StoreClient.msgOk = false;
                StoreClient.msgAt = System.currentTimeMillis();
            }
        });
        input(g, "st-pr", "Preț nou", x + 262, by + 2, 80, 18, 10, mx, my);
        btn(g, "st-prb", "SETEAZĂ PREȚ", null, x + 348, by + 2, 110, 18, FUi.SOFT, !mgProd.isEmpty(), mx, my, () -> {
            try {
                StoreClient.price(mgProd, Double.parseDouble(text("st-pr").replace(',', '.')));
            } catch (NumberFormatException ignored) {
                StoreClient.msg = "Preț invalid.";
                StoreClient.msgOk = false;
                StoreClient.msgAt = System.currentTimeMillis();
            }
        });
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }

    /** Ajutor minimal pentru incadrarea textului pe linii. */
    private static final class CartText {
        static List<String> wrap(String s, float max, int lines) {
            List<String> out = new ArrayList<>();
            if (s == null || s.isEmpty()) return out;
            StringBuilder cur = new StringBuilder();
            for (String word : s.split(" ")) {
                String next = cur.length() == 0 ? word : cur + " " + word;
                if (Gfx.width(next, 6f, true) > max && cur.length() > 0) {
                    out.add(cur.toString());
                    cur = new StringBuilder(word);
                    if (out.size() >= lines) return out;
                } else {
                    cur = new StringBuilder(next);
                }
            }
            if (cur.length() > 0 && out.size() < lines) out.add(cur.toString());
            return out;
        }
    }
}
