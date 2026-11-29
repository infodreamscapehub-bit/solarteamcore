package ro.solarstudios.flowcity.store;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** FAdmin > Magazine: Store / Product / Stock / Business / Employees / Transactions + jurnal. Serverul re-verifica drepturile si scrie in jurnal. */
public final class StoreAdminScreen extends FScreen {
    private static final int W = 660;
    private static final int H = 390;
    private static final String[] TABS = {"MAGAZINE", "PRODUSE", "STOC", "AFACERE", "ANGAJAȚI", "TRANZACȚII", "JURNAL"};
    private static final SimpleDateFormat DT = new SimpleDateFormat("dd.MM HH:mm");

    private int tab;
    private int scroll;
    private String store = "";
    private String prod = "";
    private long lastPoll;

    public StoreAdminScreen() {
        super("Magazine", W, H);
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (now - lastPoll > 6000) {
            lastPoll = now;
            JsonObject o = new JsonObject();
            o.addProperty("id", store);
            StoreClient.post("adm.store", o);
        }
    }

    private void op(String o, String k1, String v1, String k2, String v2, String k3, String v3) {
        if (store.isEmpty()) return;
        StoreClient.adm(store, o, k1, v1, k2, v2, k3, v3);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Magazine", "Stocuri, afaceri, angajați și tranzacții", mx, my);
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            x += chipAt(g, "sa-t" + i, TABS[i], x, 58, 18, tab == i, mx, my, () -> {
                tab = ti;
                scroll = 0;
            }) + 4;
        }
        JsonObject a = StoreClient.admin;
        if (a == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        if (tab == 6) rows(g, StoreClient.arr(a, "audit"), false);
        else if (tab == 0 || store.isEmpty()) stores(g, a, mx, my);
        else {
            JsonObject d = a.has("detail") ? a.getAsJsonObject("detail") : null;
            t(g, "Magazin: " + StoreClient.s(d, "title") + "  ·  casă " + lei(StoreClient.d(d, "till")) + "  ·  proprietar " + (StoreClient.s(d, "owner").isEmpty() ? "-" : StoreClient.s(d, "owner")), 18, 96, 7f, FTheme.MUTED);
            if (tab == 1 || tab == 2) products(g, d, mx, my);
            else if (tab == 3) business(g, d, mx, my);
            else if (tab == 4) staff(g, d, mx, my);
            else rows(g, d == null ? new JsonArray() : StoreClient.arr(d, "txs"), true);
        }
        if (!StoreClient.msg.isEmpty() && System.currentTimeMillis() - StoreClient.msgAt < 8000) {
            t(g, clip(StoreClient.msg, W - 40, 7.4f, true), 18, H - 8, 7.4f, StoreClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
    }

    private void stores(GuiGraphics g, JsonObject a, int mx, int my) {
        JsonArray ss = StoreClient.arr(a, "stores");
        for (int i = 0; i < ss.size(); i++) {
            final JsonObject s = ss.get(i).getAsJsonObject();
            float y = 86 + i * 34;
            if (y > H - 40) break;
            boolean on = StoreClient.s(s, "id").equals(store);
            FTheme.panel(g, 18, y, W - 36, 30, 8f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            tx(g, StoreClient.s(s, "title"), 28, y + 13, 8f, FTheme.TEXT);
            t(g, StoreClient.s(s, "type") + "  ·  proprietar " + (StoreClient.s(s, "owner").isEmpty() ? "-" : StoreClient.s(s, "owner")) + "  ·  " + (int) StoreClient.d(s, "staff") + " angajați", 28, y + 24, 6.2f, FTheme.MUTED);
            t(g, "casă " + lei(StoreClient.d(s, "till")) + "  ·  vânzări " + lei(StoreClient.d(s, "sales")), W - 230, y + 13, 6.8f, FTheme.TEXT);
            if (StoreClient.d(s, "low") > 0) pill(g, (int) StoreClient.d(s, "low") + " STOC MIC", W - 120, y + 16, FTheme.WARN);
            hit(18, (int) y, W - 36, 30, () -> {
                store = StoreClient.s(s, "id");
                JsonObject o = new JsonObject();
                o.addProperty("id", store);
                StoreClient.post("adm.store", o);
                if (tab == 0) tab = 1;
            });
        }
    }

    private void products(GuiGraphics g, JsonObject d, int mx, int my) {
        if (d == null) return;
        JsonArray ps = StoreClient.arr(d, "products");
        int rowH = 20;
        int vis = (H - 150 - 100) / rowH + 3;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ps.size() - vis)));
        for (int i = scroll; i < Math.min(ps.size(), scroll + vis); i++) {
            final JsonObject p = ps.get(i).getAsJsonObject();
            float y = 104 + (i - scroll) * rowH;
            boolean on = StoreClient.s(p, "id").equals(prod);
            FTheme.panel(g, 18, y, W - 36, rowH - 3, 6f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            t(g, clip(StoreClient.s(p, "name"), 220, 6.8f, true), 26, y + 11, 6.8f, StoreClient.b(p, "enabled") ? FTheme.TEXT : FTheme.FAINT);
            t(g, StoreClient.s(p, "cat"), 250, y + 11, 6.2f, FTheme.MUTED);
            t(g, "stoc " + (int) StoreClient.d(p, "qty") + " (min " + (int) StoreClient.d(p, "min") + ")", 350, y + 11, 6.4f, FTheme.MUTED);
            t(g, "ach " + lei(StoreClient.d(p, "buy")) + "  vân " + lei(StoreClient.d(p, "sell")), 470, y + 11, 6.4f, FTheme.TEXT);
            hit(18, (int) y, W - 36, rowH - 3, () -> prod = StoreClient.s(p, "id"));
        }
        float by = H - 62;
        if (tab == 1) {
            input(g, "sa-pr", "Preț vânzare", 18, by, 80, 18, 10, mx, my);
            btn(g, "sa-prb", "SETEAZĂ PREȚ", null, 104, by, 100, 18, FUi.SOFT, !prod.isEmpty(), mx, my, () -> op("product", "id", prod, "price", text("sa-pr").replace(',', '.'), null, null));
            btn(g, "sa-en", "ACTIV/INACTIV", null, 210, by, 100, 18, FUi.GHOST, !prod.isEmpty(), mx, my, () -> op("product", "id", prod, "enabled", String.valueOf(!enabledOf(d, prod)), null, null));
            input(g, "sa-nn", "Produs nou: nume", 330, by, 110, 18, 40, mx, my);
            input(g, "sa-ni", "ns:item", 444, by, 80, 18, 60, mx, my);
            input(g, "sa-np", "preț", 528, by, 44, 18, 10, mx, my);
            btn(g, "sa-nb", "ADAUGĂ", null, 576, by, 66, 18, FUi.PRIMARY, true, mx, my, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("store", store);
                o.addProperty("op", "newproduct");
                o.addProperty("name", text("sa-nn"));
                o.addProperty("item", text("sa-ni"));
                try {
                    o.addProperty("price", Double.parseDouble(text("sa-np").replace(',', '.')));
                } catch (NumberFormatException e) {
                    o.addProperty("price", 0);
                }
                o.addProperty("stock", 20);
                StoreClient.post("adm.op", o);
            });
        } else {
            input(g, "sa-sq", "Cantitate", 18, by, 70, 18, 6, mx, my);
            btn(g, "sa-rs", "REAPROV. (din casă)", null, 94, by, 130, 18, FUi.PRIMARY, !prod.isEmpty(), mx, my, () -> op("restock", "id", prod, "qty", text("sa-sq"), "fromTill", "true"));
            btn(g, "sa-rs2", "ADAUGĂ GRATUIT", null, 230, by, 120, 18, FUi.SOFT, !prod.isEmpty(), mx, my, () -> op("restock", "id", prod, "qty", text("sa-sq"), "fromTill", "false"));
            input(g, "sa-st", "Stoc exact", 370, by, 70, 18, 6, mx, my);
            btn(g, "sa-stb", "SETEAZĂ STOC", null, 446, by, 110, 18, FUi.GHOST, !prod.isEmpty(), mx, my, () -> op("product", "id", prod, "stock", text("sa-st"), null, null));
            input(g, "sa-mn", "Minim", 562, by, 40, 18, 4, mx, my);
            btn(g, "sa-mnb", "OK", null, 606, by, 36, 18, FUi.GHOST, !prod.isEmpty(), mx, my, () -> op("product", "id", prod, "min", text("sa-mn"), null, null));
        }
    }

    private static boolean enabledOf(JsonObject d, String id) {
        for (com.google.gson.JsonElement e : StoreClient.arr(d, "products")) {
            if (StoreClient.s(e.getAsJsonObject(), "id").equals(id)) return StoreClient.b(e.getAsJsonObject(), "enabled");
        }
        return true;
    }

    private void business(GuiGraphics g, JsonObject d, int mx, int my) {
        input(g, "sa-ow", "Nume jucător proprietar (gol = fără)", 18, 120, 220, 20, 16, mx, my);
        btn(g, "sa-owb", "SETEAZĂ PROPRIETAR", null, 246, 120, 160, 20, FUi.PRIMARY, true, mx, my, () -> op("owner", "name", text("sa-ow"), null, null, null, null));
        input(g, "sa-po", "Sumă către proprietar", 18, 156, 220, 20, 10, mx, my);
        btn(g, "sa-pob", "PLĂTEȘTE DIN CASĂ", null, 246, 156, 160, 20, FUi.SOFT, true, mx, my, () -> op("payout", "amount", text("sa-po").replace(',', '.'), null, null, null, null));
        btn(g, "sa-pay", "RULEAZĂ SALARIILE ACUM", null, 18, 192, 220, 20, FUi.GHOST, true, mx, my, () -> op("payroll", null, null, null, null, null, null));
    }

    private void staff(GuiGraphics g, JsonObject d, int mx, int my) {
        if (d == null) return;
        JsonArray sf = StoreClient.arr(d, "staff");
        for (int i = 0; i < Math.min(sf.size(), 8); i++) {
            JsonObject s = sf.get(i).getAsJsonObject();
            float y = 106 + i * 20;
            FTheme.panel(g, 18, y, W - 36, 17, 6f, FTheme.BG2, FTheme.LINE);
            t(g, StoreClient.s(s, "name"), 26, y + 11.5f, 7f, FTheme.TEXT);
            t(g, StoreClient.s(s, "role"), 200, y + 11.5f, 6.4f, FTheme.MUTED);
            t(g, "salariu " + lei(StoreClient.d(s, "salary")) + (StoreClient.d(s, "owed") > 0 ? "  ·  restant " + lei(StoreClient.d(s, "owed")) : ""), 300, y + 11.5f, 6.4f, FTheme.TEXT);
            final String nm = StoreClient.s(s, "name");
            btn(g, "sa-f" + i, "CONCEDIAZĂ", null, W - 110, y, 84, 17, FUi.DANGER, true, mx, my, () -> op("fire", "name", nm, null, null, null, null));
        }
        float by = H - 62;
        input(g, "sa-hn", "Jucător", 18, by, 120, 18, 16, mx, my);
        input(g, "sa-hr", "EMPLOYEE/MANAGER", 144, by, 130, 18, 10, mx, my);
        input(g, "sa-hs", "Salariu/oră", 280, by, 80, 18, 10, mx, my);
        btn(g, "sa-hb", "ANGAJEAZĂ", null, 366, by, 100, 18, FUi.PRIMARY, true, mx, my, () -> op("hire", "name", text("sa-hn"), "role", text("sa-hr").isEmpty() ? "EMPLOYEE" : text("sa-hr"), "salary", text("sa-hs").replace(',', '.')));
    }

    private void rows(GuiGraphics g, JsonArray arr, boolean money) {
        int vis = (H - 120 - 20) / 14;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, arr.size() - vis)));
        for (int i = scroll; i < Math.min(arr.size(), scroll + vis); i++) {
            JsonObject r = arr.get(i).getAsJsonObject();
            float y = 112 + (i - scroll) * 14;
            t(g, DT.format(new Date((long) StoreClient.d(r, "at"))), 22, y, 6.2f, FTheme.FAINT);
            if (money) {
                t(g, StoreClient.s(r, "kind"), 90, y, 6.4f, FTheme.MUTED);
                t(g, lei(StoreClient.d(r, "amount")), 170, y, 6.6f, FTheme.TEXT);
                t(g, clip(StoreClient.s(r, "note"), W - 280, 6.2f, true), 250, y, 6.2f, FTheme.MUTED);
            } else {
                t(g, StoreClient.s(r, "by"), 90, y, 6.4f, FTheme.MUTED);
                t(g, StoreClient.s(r, "store"), 170, y, 6.4f, FTheme.MUTED);
                t(g, clip(StoreClient.s(r, "note"), W - 280, 6.2f, true), 250, y, 6.2f, FTheme.TEXT);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }
}
