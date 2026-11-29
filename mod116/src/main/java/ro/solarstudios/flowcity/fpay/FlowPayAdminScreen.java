package ro.solarstudios.flowcity.fpay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FAdmin &gt; FLOWCITY BANK. Cauta conturi, vede carduri/facturi/tranzactii, blocheaza carduri, emite/anuleaza facturi, seteaza limite,
 * raport cu tranzactii suspecte si istoricul interventiilor. Fiecare interventie cere MOTIV, iar serverul o scrie in audit.
 * NU exista aici nicio modificare de sold: banii se muta doar prin proceduri autorizate si trasabile din alte module.
 */
public final class FlowPayAdminScreen extends FScreen {
    private static final int W = 580;
    private static final int H = 340;
    private static final String[] TABS = {"CONTURI", "RAPORT", "OPERAȚIUNI"};
    private int tab;
    private int scroll;
    private String sel = "";
    private String msg = "";
    private boolean msgOk;
    private long msgAt;

    public FlowPayAdminScreen() {
        super("FLOWCITY BANK", W, H);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new FlowPayAdminScreen());
    }

    @Override
    protected void init() {
        FlowPayClient.call("refresh", null);
    }

    private static String s(JsonObject o, String k) {
        return FlowPayClient.jstr(o, k, "");
    }

    private static double d(JsonObject o, String k) {
        return FlowPayClient.jnum(o, k, 0);
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static String money(double v) {
        String x = String.format(Locale.US, "%,.2f", v);
        return x.replace(',', '#').replace('.', ',').replace('#', '.') + " lei";
    }

    private static String date(long ts) {
        return new SimpleDateFormat("dd.MM.yy HH:mm", Locale.ROOT).format(new Date(ts));
    }

    private static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof Number) o.addProperty((String) kv[i], (Number) v);
            else o.addProperty((String) kv[i], String.valueOf(v));
        }
        return o;
    }

    private static double parse(String t) {
        try {
            return Double.parseDouble(t.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private boolean reasonOk() {
        if (text("reason").trim().length() >= 5) return true;
        msg = "Scrie un motiv (minim 5 caractere) înainte de intervenție.";
        msgOk = false;
        msgAt = System.currentTimeMillis();
        return false;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "FLOWCITY BANK", "Administrare bancară. Fiecare intervenție cere motiv și se înregistrează în audit.", mx, my);
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            x += chipAt(g, "fb-t" + i, TABS[i], x, 58, 17, tab == i, mx, my, () -> {
                tab = k;
                scroll = 0;
                if (k == 1) FlowPayClient.call("adm.report", null);
                if (k == 2) FlowPayClient.call("adm.ops", null);
            });
        }
        if (tab == 0) accounts(g, mx, my);
        else if (tab == 1) report(g, mx, my);
        else ops(g, mx, my);
        if (!msg.isEmpty() && System.currentTimeMillis() - msgAt < 5000) FUi.message(g, msgOk ? FUi.MSG_OK : FUi.MSG_ERROR, msg, 18, H - 34, W - 36);
        FlowPayClient.lastResult = FlowPayClient.lastResult; // rezultatele sosesc prin onResult
    }

    void onResult(JsonObject r) {
        msg = s(r, "msg");
        msgOk = FlowPayClient.jbool(r, "ok", false);
        msgAt = System.currentTimeMillis();
        if (msgOk && !sel.isEmpty()) FlowPayClient.call("adm.view", obj("uuid", sel));
    }

    private long seen;

    @Override
    public void tick() {
        super.tick();
        JsonObject r = FlowPayClient.lastResult;
        if (r != null && r.has("act") && s(r, "act").startsWith("adm.") && FlowPayClient.jbool(r, "ok", true) | !s(r, "msg").isEmpty()) {
            long id = System.identityHashCode(r);
            if (id != seen) {
                seen = id;
                onResult(r);
            }
        }
    }

    // ------------------------------------------------------------------ conturi

    private void accounts(GuiGraphics g, int mx, int my) {
        input(g, "q", "Nume sau FLOWCITY ID", 18, 82, 190, 20, 24, mx, my);
        btn(g, "fb-s", "CAUTĂ", "search", 214, 82, 70, 20, FUi.PRIMARY, true, mx, my, () -> {
            FlowPayClient.admSearch = null;
            FlowPayClient.call("adm.search", obj("q", text("q").trim()));
        });
        JsonArray found = arr(FlowPayClient.admSearch, "items");
        for (JsonElement e : found) {
            JsonObject a = e.getAsJsonObject();
            final String u = s(a, "uuid");
            FUi.card(g, "fb-r", 18, 108, 266, 30, true, mx, my);
            t(g, s(a, "name") + "  #" + (int) d(a, "flowId"), 28, 120, 7.6f, FTheme.TEXT);
            t(g, "Sold " + money(d(a, "balance")) + " · carduri " + (int) d(a, "cards"), 28, 131, 6.2f, FTheme.MUTED);
            hit(18, 108, 266, 30, () -> {
                sel = u;
                FlowPayClient.admView = null;
                FlowPayClient.call("adm.view", obj("uuid", u));
            });
        }
        if (found.size() == 0 && FlowPayClient.admSearch != null) t(g, "Niciun cont găsit.", 20, 124, 7f, FTheme.FAINT);
        JsonObject v = FlowPayClient.admView;
        if (sel.isEmpty() || v == null) {
            t(g, "Caută un jucător pentru a vedea contul, cardurile și facturile.", 20, 170, 7f, FTheme.FAINT);
            return;
        }
        // detaliu
        float x0 = 298;
        FTheme.panel(g, x0 - 8, 76, W - x0 - 6, H - 92, 10f, FTheme.BG2, FTheme.LINE);
        tx(g, s(v, "name") + "  #" + (int) d(v, "flowId"), x0, 94, 9f, FTheme.TEXT);
        t(g, "Sold " + money(d(v, "balance")) + " · limite " + money(d(v, "perTx")) + " / " + money(d(v, "daily")), x0, 106, 6.4f, FTheme.MUTED);
        input(g, "reason", "MOTIV intervenție (obligatoriu)", x0, 112, W - x0 - 18, 18, 100, mx, my);
        float y = 140;
        tx(g, "CARDURI", x0, y, 6.6f, FTheme.TEXT);
        y += 4;
        int i = 0;
        for (JsonElement e : arr(v, "cardList")) {
            if (i >= 4) break;
            JsonObject c = e.getAsJsonObject();
            boolean blocked = s(c, "status").equals("BLOCKED") || s(c, "status").equals("TEMP_BLOCKED") || s(c, "status").equals("LOST");
            t(g, s(c, "type") + " " + s(c, "masked").substring(Math.max(0, s(c, "masked").length() - 4)) + "  " + s(c, "status"), x0, y + 11, 6.6f, FTheme.TEXT);
            final String id = s(c, "id");
            btn(g, "fb-c" + i, blocked ? "DEBLOCHEAZĂ" : "BLOCHEAZĂ", null, W - 18 - 78, y, 78, 14, blocked ? FUi.GHOST : FUi.DANGER, true, mx, my, () -> {
                if (reasonOk()) FlowPayClient.call("adm.card", obj("id", id, "a", blocked ? "UNBLOCK" : "BLOCK", "reason", text("reason")));
            });
            y += 17;
            i++;
        }
        y = Math.max(y, 214) + 6;
        tx(g, "FACTURI", x0, y, 6.6f, FTheme.TEXT);
        y += 4;
        i = 0;
        for (JsonElement e : arr(v, "bills")) {
            if (i >= 3) break;
            JsonObject b = e.getAsJsonObject();
            boolean open = s(b, "status").equals("UNPAID") || s(b, "status").equals("OVERDUE");
            t(g, s(b, "category") + " " + money(d(b, "amount")) + "  " + s(b, "status"), x0, y + 11, 6.4f, FTheme.TEXT);
            final String id = s(b, "id");
            if (open) btn(g, "fb-b" + i, "ANULEAZĂ", null, W - 18 - 70, y, 70, 14, FUi.DANGER, true, mx, my, () -> {
                if (reasonOk()) FlowPayClient.call("adm.billcancel", obj("id", id, "reason", text("reason")));
            });
            y += 17;
            i++;
        }
        y += 6;
        input(g, "bamt", "Sumă", x0, y, 60, 18, 10, mx, my);
        input(g, "bcat", "Categorie", x0 + 64, y, 70, 18, 14, mx, my);
        btn(g, "fb-bn", "EMITE FACTURĂ", null, x0 + 138, y, W - x0 - 18 - 138, 18, FUi.PRIMARY, parse(text("bamt")) > 0, mx, my, () -> {
            if (reasonOk()) FlowPayClient.call("adm.bill", obj("uuid", sel, "amount", parse(text("bamt")), "category", text("bcat").isEmpty() ? "ALTELE" : text("bcat"), "reason", text("reason")));
        });
        y += 24;
        input(g, "lpt", "Limită/tranzacție", x0, y, 80, 18, 10, mx, my);
        input(g, "lday", "Limită/zi", x0 + 84, y, 70, 18, 10, mx, my);
        btn(g, "fb-lim", "SETEAZĂ LIMITE", null, x0 + 158, y, W - x0 - 18 - 158, 18, FUi.GHOST, !text("lpt").isEmpty() || !text("lday").isEmpty(), mx, my, () -> {
            if (reasonOk()) FlowPayClient.call("adm.limits", obj("uuid", sel, "perTx", text("lpt").isEmpty() ? d(v, "perTx") : parse(text("lpt")), "daily", text("lday").isEmpty() ? d(v, "daily") : parse(text("lday")), "reason", text("reason")));
        });
        // tranzactii recente (stanga, sub cautare)
        tx(g, "TRANZACȚII RECENTE", 20, 156, 6.6f, FTheme.TEXT);
        JsonArray tx = arr(v, "tx");
        for (int k = 0; k < Math.min(12, tx.size()); k++) {
            JsonObject t = tx.get(k).getAsJsonObject();
            boolean out = s(t, "dir").equals("OUT");
            t(g, date((long) d(t, "ts")) + "  " + FScreen.clip(s(t, "other"), 70, 6.2f, false), 20, 172 + k * 12, 6.2f, FTheme.MUTED);
            tr(g, (out ? "-" : "+") + money(d(t, "amount")), 284, 172 + k * 12, 6.2f, out ? FTheme.TEXT : 0xFF22C55E);
        }
        t(g, "Nu există modificare directă de sold în acest panou.", 20, H - 44, 6f, FTheme.FAINT);
    }

    // ------------------------------------------------------------------ raport

    private void report(GuiGraphics g, int mx, int my) {
        JsonObject r = FlowPayClient.admReport;
        if (r == null) {
            FUi.loading(g, W / 2f, H / 2f, System.currentTimeMillis() / 400f, FTheme.accent);
            return;
        }
        String[][] cards = {{"TRANZACȚII 24H", String.valueOf((int) d(r, "tx24h"))}, {"VOLUM 24H", money(d(r, "volume24h"))}, {"CONTURI PAY", String.valueOf((int) d(r, "accounts"))},
            {"CARDURI", String.valueOf((int) d(r, "cards"))}, {"FACTURI DESCHISE", String.valueOf((int) d(r, "billsUnpaid"))}};
        float w = (W - 36 - 4 * 6) / 5f;
        for (int i = 0; i < 5; i++) {
            float x = 18 + i * (w + 6);
            FTheme.panel(g, x, 84, w, 40, 10f, FTheme.BG2, FTheme.LINE);
            t(g, cards[i][0], x + 8, 98, 5.6f, FTheme.MUTED);
            tx(g, cards[i][1], x + 8, 116, 8.6f, FTheme.TEXT);
        }
        tx(g, "TRANZACȚII SEMNALATE (ultimele 24 h)", 18, 146, 7f, FTheme.TEXT);
        JsonArray sus = arr(r, "suspicious");
        if (sus.size() == 0) t(g, "Nimic suspect în această perioadă.", 20, 164, 7f, FTheme.FAINT);
        int vis = 10;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, sus.size() - vis)));
        for (int i = scroll; i < Math.min(sus.size(), scroll + vis); i++) {
            JsonObject t = sus.get(i).getAsJsonObject();
            float y = 154 + (i - scroll) * 16;
            t(g, date((long) d(t, "ts")), 20, y + 11, 6.4f, FTheme.MUTED);
            t(g, FScreen.clip(s(t, "fromName") + " -> " + s(t, "toName"), 220, 6.6f, false), 92, y + 11, 6.6f, FTheme.TEXT);
            tr(g, money(d(t, "amount")), 400, y + 11, 6.6f, FTheme.TEXT);
            FScreen.pill(g, s(t, "why").toUpperCase(Locale.ROOT), 410, y + 1, FTheme.WARN);
        }
        btn(g, "fb-rf", "REÎNCARCĂ", null, W - 18 - 80, 58, 80, 18, FUi.GHOST, true, mx, my, () -> FlowPayClient.call("adm.report", null));
    }

    // ------------------------------------------------------------------ operatiuni (audit)

    private void ops(GuiGraphics g, int mx, int my) {
        JsonArray items = arr(FlowPayClient.admOps, "items");
        if (FlowPayClient.admOps == null) {
            FUi.loading(g, W / 2f, H / 2f, System.currentTimeMillis() / 400f, FTheme.accent);
            return;
        }
        tx(g, "ISTORICUL INTERVENȚIILOR ADMINISTRATIVE", 18, 94, 7f, FTheme.TEXT);
        if (items.size() == 0) t(g, "Nicio intervenție înregistrată.", 20, 114, 7f, FTheme.FAINT);
        int vis = 12;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, items.size() - vis)));
        for (int i = scroll; i < Math.min(items.size(), scroll + vis); i++) {
            JsonObject o = items.get(i).getAsJsonObject();
            float y = 100 + (i - scroll) * 18;
            t(g, date((long) d(o, "ts")), 20, y + 12, 6.2f, FTheme.MUTED);
            t(g, s(o, "actorName"), 92, y + 12, 6.4f, FTheme.TEXT);
            t(g, s(o, "action").replace("ADM_", ""), 160, y + 12, 6.4f, FTheme.accent);
            t(g, FScreen.clip(s(o, "reason"), 300, 6.2f, false), 250, y + 12, 6.2f, FTheme.MUTED);
        }
        FUi.scrollbar(g, W - 12, 100, vis * 18, items.size() * 18, vis * 18, scroll * 18);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }
}
