package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** FAdmin > Dealership Management: catalog, showroom-uri, contracte, achizitii, test drive, audit. Fiecare operatie e verificata si inregistrata de server. */
public final class AutoAdminScreen extends FScreen {
    private static final int W = 700;
    private static final int H = 420;
    private static final String[] TABS = {"CATALOG", "SHOWROOM-URI", "CONTRACTE", "ACHIZIȚII", "TEST DRIVE", "TUNING", "AUDIT"};
    private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM HH:mm");

    private int tab;
    private int scroll;
    private String selKey = "";
    private String selShow = "";

    public AutoAdminScreen() {
        super("Dealership Management", W, H);
    }

    private static void op(String op, JsonObject b) {
        b.addProperty("op", op);
        AutoClient.post("adm.op", b);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = 0xFFFF8A1F;
        top(g, "Dealership Management", "Catalog, showroom-uri, finanțări și audit", mx, my);
        JsonObject a = AutoClient.admin;
        if (a == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            x += chipAt(g, "ad-t" + i, TABS[i], x, 58, 18, tab == i, mx, my, () -> {
                tab = n;
                scroll = 0;
            }) ;
        }
        btn(g, "ad-rl", "REÎNCARCĂ", null, W - 120, 56, 100, 20, FUi.GHOST, true, mx, my, () -> op("reload", new JsonObject()));
        if (!AutoClient.b(a, "modOk")) t(g, "Modul de vehicule nu răspunde: dealerul nou e oprit (se folosește cel clasic).", 18, 92, 7f, FTheme.WARN);
        switch (tab) {
            case 0: catalog(g, a, mx, my); break;
            case 1: showrooms(g, a, mx, my); break;
            case 2: contracts(g, a, mx, my); break;
            case 3: log(g, AutoClient.arr(a, "purchases"), new String[] {"buyerName", "vehicle", "plate", "total", "method"}, mx, my); break;
            case 4: log(g, AutoClient.arr(a, "tests"), new String[] {"player", "vehicle", "seconds", "showroom"}, mx, my); break;
            case 5: tuning(g, a, mx, my); break;
            default: log(g, AutoClient.arr(a, "audit"), new String[] {"actor", "action", "target", "details"}, mx, my); break;
        }
        if (!AutoClient.msg.isEmpty() && System.currentTimeMillis() - AutoClient.msgAt < 8000) t(g, clip(AutoClient.msg, W - 40, 7.4f, true), 18, H - 6, 7.4f, FTheme.OK);
    }

    private void catalog(GuiGraphics g, JsonObject a, int mx, int my) {
        JsonArray cat = AutoClient.arr(a, "catalog");
        float y0 = 104;
        int rows = 12;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, cat.size() - rows)));
        for (int r = 0; r < rows && scroll + r < cat.size(); r++) {
            final JsonObject c = cat.get(scroll + r).getAsJsonObject();
            float y = y0 + r * 24;
            boolean on = AutoClient.s(c, "key").equals(selKey);
            Gfx.rrect(g, 18, y, 400, 22, 7f, on ? FTheme.alpha(FTheme.accent, 52) : FTheme.BG2);
            t(g, clip(AutoClient.s(c, "name"), 170, 7.4f, true), 26, y + 14, 7.4f, AutoClient.b(c, "real") ? FTheme.TEXT : FTheme.FAINT);
            t(g, AutoClient.s(c, "category"), 200, y + 14, 6.4f, FTheme.MUTED);
            tr(g, lei(AutoClient.d(c, "price")), 340, y + 14, 7f, FTheme.TEXT);
            tr(g, "stoc " + (int) AutoClient.d(c, "stock"), 404, y + 14, 6.4f, FTheme.FAINT);
            if (!AutoClient.b(c, "enabled")) pill(g, "OPRIT", 410 - 70, y + 5, FTheme.WARN);
            hit(18, (int) y, 400, 22, () -> {
                selKey = AutoClient.s(c, "key");
                setText("price", FScreen.num(AutoClient.d(c, "price")).replace(".", ""));
                setText("stock", String.valueOf((int) AutoClient.d(c, "stock")));
            });
        }
        if (selKey.isEmpty()) {
            FUi.empty(g, "layers", "Alege un vehicul", "Prețul, stocul și starea se modifică aici.", 560, 220, 240);
            return;
        }
        float x = 436;
        tx(g, selKey, x, 118, 10f, FTheme.TEXT);
        t(g, "PREȚ (lei)", x, 142, 6f, FTheme.FAINT);
        input(g, "price", "Preț", x, 148, 120, 18, 9, mx, my);
        t(g, "STOC IMPLICIT", x, 184, 6f, FTheme.FAINT);
        input(g, "stock", "Stoc", x, 190, 120, 18, 5, mx, my);
        btn(g, "ad-save", "SALVEAZĂ", null, x, 218, 120, 20, FUi.PRIMARY, true, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("key", selKey);
            b.addProperty("price", parse(text("price")));
            b.addProperty("stock", (int) parse(text("stock")));
            op("catalog.set", b);
        });
        for (JsonElement e : AutoClient.arr(a, "catalog")) {
            JsonObject c = e.getAsJsonObject();
            if (!AutoClient.s(c, "key").equals(selKey)) continue;
            final boolean en = AutoClient.b(c, "enabled");
            btn(g, "ad-en", en ? "DEZACTIVEAZĂ" : "ACTIVEAZĂ", null, x, 244, 120, 20, FUi.SOFT, true, mx, my, () -> {
                JsonObject b = new JsonObject();
                b.addProperty("key", selKey);
                b.addProperty("enabled", !en);
                op("catalog.set", b);
            });
        }
        btn(g, "ad-rm", "SCOATE DIN CATALOG", null, x, 270, 160, 20, FUi.DANGER, true, mx, my, () -> openModal(() -> {
            JsonObject b = new JsonObject();
            b.addProperty("key", selKey);
            op("catalog.remove", b);
            selKey = "";
        }));
        drawModal(g, "Scoți vehiculul?", "Dispare din toate showroom-urile.", "SCOATE", "ANULEAZĂ", true, mx, my);
    }

    private static double parse(String s) {
        try {
            return Double.parseDouble(s.trim().replace(".", "").replace(",", "."));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void showrooms(GuiGraphics g, JsonObject a, int mx, int my) {
        JsonArray srs = AutoClient.arr(a, "showrooms");
        float y = 104;
        for (int i = 0; i < srs.size() && i < 8; i++) {
            final JsonObject s = srs.get(i).getAsJsonObject();
            final String id = AutoClient.s(s, "id");
            boolean on = id.equals(selShow);
            Gfx.rrect(g, 18, y, 400, 36, 8f, on ? FTheme.alpha(FTheme.accent, 52) : FTheme.BG2);
            t(g, AutoClient.s(s, "name") + "  (" + id + ")", 26, y + 14, 8f, FTheme.TEXT);
            t(g, "garaj " + (int) AutoClient.d(s, "garage") + "  ·  rază " + (int) AutoClient.d(s, "radius") + "  ·  stoc " + (int) AutoClient.d(s, "stock")
                + "  ·  test drive " + (AutoClient.b(s, "td") ? "setat" : "—") + "/" + (AutoClient.b(s, "ret") ? "retur setat" : "—"), 26, y + 28, 6.4f, FTheme.MUTED);
            if (!AutoClient.b(s, "enabled")) pill(g, "OPRIT", 360, y + 6, FTheme.WARN);
            hit(18, (int) y, 400, 36, () -> selShow = id);
            y += 42;
        }
        if (selShow.isEmpty()) {
            FUi.empty(g, "pin", "Alege un showroom", "Pozițiile se setează de unde stai tu în joc.", 560, 220, 240);
            return;
        }
        float x = 436;
        tx(g, selShow, x, 118, 10f, FTheme.TEXT);
        btn(g, "ad-s1", "ACTIVEAZĂ / OPREȘTE", null, x, 130, 200, 20, FUi.SOFT, true, mx, my, () -> {
            boolean cur = false;
            for (JsonElement e : AutoClient.arr(AutoClient.admin, "showrooms")) if (AutoClient.s(e.getAsJsonObject(), "id").equals(selShow)) cur = AutoClient.b(e.getAsJsonObject(), "enabled");
            JsonObject b = new JsonObject();
            b.addProperty("id", selShow);
            b.addProperty("enabled", !cur);
            op("showroom.set", b);
        });
        btn(g, "ad-s2", "PUNCT START TEST DRIVE (aici)", null, x, 156, 220, 20, FUi.SOFT, true, mx, my, () -> pos("td"));
        btn(g, "ad-s3", "PUNCT RETURNARE (aici)", null, x, 182, 220, 20, FUi.SOFT, true, mx, my, () -> pos("ret"));
        t(g, "STOC IMPLICIT", x, 224, 6f, FTheme.FAINT);
        input(g, "sstock", "Stoc", x, 230, 100, 18, 5, mx, my);
        btn(g, "ad-s4", "SALVEAZĂ STOC", null, x + 108, 229, 112, 20, FUi.PRIMARY, true, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("id", selShow);
            b.addProperty("stock", (int) parse(text("sstock")));
            op("showroom.set", b);
        });
    }

    private void tuning(GuiGraphics g, JsonObject a, int mx, int my) {
        JsonObject pr = AutoClient.obj(a, "prices");
        t(g, "PREȚURI OPȚIUNI (lei)", 18, 100, 6f, FTheme.FAINT);
        String[] keys = {"paint", "rim", "cosmetic", "engine.iron", "engine.gold", "engine.diamond", "engine.netherite", "wheels.standard", "wheels.sports", "wheels.off_road"};
        String[] lab = {"Vopsea", "Culoare jante", "Accesoriu", "Motor IRON", "Motor GOLD", "Motor DIAMOND", "Motor NETHERITE", "Roți standard", "Roți sport", "Roți off-road"};
        for (int i = 0; i < keys.length; i++) {
            final String k = keys[i];
            float y = 108 + i * 24;
            boolean on = k.equals(selKey);
            Gfx.rrect(g, 18, y, 300, 22, 7f, on ? FTheme.alpha(FTheme.accent, 52) : FTheme.BG2);
            t(g, lab[i], 26, y + 14, 7.2f, FTheme.TEXT);
            tr(g, lei(AutoClient.d(pr, k)), 310, y + 14, 7f, FTheme.GOLD);
            hit(18, (int) y, 300, 22, () -> {
                selKey = k;
                setText("tprice", String.valueOf((long) AutoClient.d(AutoClient.obj(AutoClient.admin, "prices"), k)));
            });
        }
        if (!selKey.isEmpty() && selKey.matches("paint|rim|cosmetic|engine\\..*|wheels\\..*")) {
            input(g, "tprice", "Preț nou", 336, 108, 120, 18, 9, mx, my);
            btn(g, "ad-tp", "SALVEAZĂ PREȚ", null, 336, 132, 120, 20, FUi.PRIMARY, true, mx, my, () -> {
                JsonObject b = new JsonObject();
                b.addProperty("key", selKey);
                b.addProperty("value", parse(text("tprice")));
                op("price.set", b);
            });
        }
        t(g, "COMENZI MECANIC", 480, 100, 6f, FTheme.FAINT);
        JsonArray ords = AutoClient.arr(a, "orders");
        float y = 108;
        for (int i = ords.size() - 1; i >= 0 && y < 380; i--) {
            final JsonObject o = ords.get(i).getAsJsonObject();
            String st = AutoClient.s(o, "status");
            Gfx.rrect(g, 480, y, 202, 28, 6f, FTheme.BG2);
            t(g, AutoClient.s(o, "id") + " " + clip(AutoClient.s(o, "customerName"), 70, 6.6f, true), 486, y + 11, 6.6f, FTheme.TEXT);
            t(g, st + "  " + lei(AutoClient.d(o, "total")), 486, y + 22, 6f, FTheme.MUTED);
            if ("PENDING".equals(st) || "TAKEN".equals(st) || "INVOICED".equals(st)) {
                btn(g, "ad-oc" + i, "ANULEAZĂ", null, 620, y + 6, 56, 16, FUi.DANGER, true, mx, my, () -> {
                    JsonObject b = new JsonObject();
                    b.addProperty("id", AutoClient.s(o, "id"));
                    op("order.cancel", b);
                });
            }
            y += 32;
        }
    }

    private void pos(String kind) {
        JsonObject b = new JsonObject();
        b.addProperty("id", selShow);
        b.addProperty("kind", kind);
        op("showroom.pos", b);
    }

    private void contracts(GuiGraphics g, JsonObject a, int mx, int my) {
        JsonArray cs = AutoClient.arr(a, "contracts");
        float y = 104;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, cs.size() - 10)));
        for (int i = scroll; i < cs.size() && i < scroll + 10; i++) {
            final JsonObject c = cs.get(i).getAsJsonObject();
            Gfx.rrect(g, 18, y, W - 36, 28, 7f, FTheme.BG2);
            t(g, AutoClient.s(c, "id") + "  " + clip(AutoClient.s(c, "vehicle"), 140, 7.2f, true), 26, y + 12, 7.2f, FTheme.TEXT);
            t(g, "total " + lei(AutoClient.d(c, "total")) + " · " + (int) AutoClient.d(c, "months") + " rate · rate restante: " + (int) AutoClient.d(c, "missed"), 26, y + 23, 6.2f, FTheme.MUTED);
            String st = AutoClient.s(c, "status");
            pill(g, st, W - 260, y + 8, "DEFAULT".equals(st) ? FTheme.DANGER : "PAID".equals(st) ? FTheme.OK : FTheme.SKY);
            if (!"PAID".equals(st)) {
                btn(g, "ad-f" + i, "ȘTERGE DATORIA", null, W - 150, y + 4, 120, 20, FUi.DANGER, true, mx, my, () -> {
                    JsonObject b = new JsonObject();
                    b.addProperty("id", AutoClient.s(c, "id"));
                    op("contract.forgive", b);
                });
            }
            y += 30;
        }
        if (cs.size() == 0) FUi.empty(g, "layers", "Niciun contract", "", W / 2f, 220, 240);
    }

    private void log(GuiGraphics g, JsonArray arr, String[] cols, int mx, int my) {
        float y = 104;
        int rows = 13;
        int n = arr.size();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, n - rows)));
        if (n == 0) FUi.empty(g, "clock", "Nimic încă", "", W / 2f, 220, 240);
        for (int r = 0; r < rows && scroll + r < n; r++) {
            JsonObject o = arr.get(n - 1 - (scroll + r)).getAsJsonObject();
            Gfx.rrect(g, 18, y, W - 36, 20, 6f, r % 2 == 0 ? FTheme.BG2 : FTheme.PANEL);
            t(g, DATE.format(new Date((long) AutoClient.d(o, "ts"))), 26, y + 13, 6.4f, FTheme.FAINT);
            float x = 90;
            for (String c : cols) {
                String v = AutoClient.s(o, c);
                t(g, clip(v, 120, 6.8f, true), x, y + 13, 6.8f, FTheme.TEXT);
                x += 130;
            }
            y += 22;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
    }
}
