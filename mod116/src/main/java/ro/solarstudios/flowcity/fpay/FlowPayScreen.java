package ro.solarstudios.flowcity.fpay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FLOWCITY PAY: aplicatia bancara din telefon. Ecranul doar afiseaza starea primita de la server si trimite cereri
 * (PIN, sume, destinatari); serverul valideaza tot si muta banii. Numerele complete de card si PIN-urile nu sunt
 * niciodata afisate sau pastrate aici.
 */
public final class FlowPayScreen extends FScreen {
    private enum Page { HOME, SEND, REQUEST, PAYMENTS, QR, BILLS, REC, CARDS, TX, STATS, SAVINGS, SECURITY, WALLET, RECEIPT, HISTORY }

    private static final int W = 300;
    private static final int H = 420;
    private static final int GREEN = 0xFF22C55E;

    private Page page = Page.HOME;
    private final List<Page> back = new ArrayList<>();
    private int scroll;
    private boolean hide;
    private String toast = "";
    private boolean toastOk;
    private long toastAt;

    // PIN pad
    private boolean pinOpen;
    private String pinTitle = "";
    private final StringBuilder pinBuf = new StringBuilder();
    private Consumer<String> pinDone;

    // fluxuri
    private String idem = UUID.randomUUID().toString();
    private boolean checked;
    private JsonObject receipt;
    private final Set<String> billSel = new HashSet<>();
    private int cardSel;
    private float flip;
    private boolean flipped;
    private String txKind = "";
    private String txDir = "";
    private String txPeriod = "ALL";
    private boolean txAsc;
    private boolean txByAmount;
    private int txPage;
    private String statPeriod = "30d";
    private String newCardType = "SECUNDAR";
    private String recvCode = "";
    private boolean confirmBig;

    public FlowPayScreen() {
        super("FLOWCITY PAY", W, H);
    }

    // ------------------------------------------------------------------ date

    private static JsonObject st() {
        return FlowPayClient.state;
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
        return new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.ROOT).format(new Date(ts));
    }

    private static String day(long ts) {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(new Date(ts));
    }

    void onState() {}

    void onResult(JsonObject r) {
        toast = s(r, "msg");
        toastOk = FlowPayClient.jbool(r, "ok", false);
        toastAt = System.currentTimeMillis();
        String act = s(r, "act");
        if (toastOk && r.has("receipt")) {
            receipt = r.getAsJsonObject("receipt");
            idem = UUID.randomUUID().toString();
            checked = false;
            confirmBig = false;
            go(Page.RECEIPT);
        } else if (toastOk && r.has("receipts") && arr(r, "receipts").size() > 0) {
            receipt = arr(r, "receipts").get(0).getAsJsonObject();
            billSel.clear();
            go(Page.RECEIPT);
        } else if (act.equals("send") && FlowPayClient.jbool(r, "needConfirm", false)) {
            confirmBig = true;
        } else if (act.equals("sec.logout") && toastOk) {
            onClose();
        }
        if (toastOk && act.equals("pin.set")) FlowPayClient.call("refresh", null);
    }

    private void go(Page p) {
        if (p != page) back.add(page);
        page = p;
        scroll = 0;
    }

    private void goBack() {
        if (pinOpen) {
            pinOpen = false;
            return;
        }
        if (back.isEmpty()) {
            onClose();
            return;
        }
        page = back.remove(back.size() - 1);
        scroll = 0;
    }

    private void ask(String title, Consumer<String> done) {
        pinOpen = true;
        pinTitle = title;
        pinBuf.setLength(0);
        pinDone = done;
    }

    private void call(String action, JsonObject o) {
        FlowPayClient.call(action, o);
    }

    private static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof Number) o.addProperty((String) kv[i], (Number) v);
            else if (v instanceof Boolean) o.addProperty((String) kv[i], (Boolean) v);
            else if (v instanceof JsonElement) o.add((String) kv[i], (JsonElement) v);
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

    // ------------------------------------------------------------------ cadru

    @Override
    protected void init() {
        FlowPayClient.call("refresh", null);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        if (!FlowPayClient.jbool(st(), "hasPin", false) && st().has("name")) {
            setupPage(g, mx, my);
        } else {
            header(g, mx, my);
            switch (page) {
                case HOME: home(g, mx, my); break;
                case SEND: send(g, mx, my); break;
                case REQUEST: request(g, mx, my); break;
                case PAYMENTS: payments(g, mx, my); break;
                case QR: qr(g, mx, my); break;
                case BILLS: bills(g, mx, my); break;
                case REC: rec(g, mx, my); break;
                case CARDS: cards(g, mx, my); break;
                case TX: txScreen(g, mx, my); break;
                case STATS: stats(g, mx, my); break;
                case SAVINGS: savings(g, mx, my); break;
                case SECURITY: security(g, mx, my); break;
                case WALLET: wallet(g, mx, my); break;
                case RECEIPT: receipt(g, mx, my); break;
                default: history(g, mx, my); break;
            }
        }
        if (!toast.isEmpty() && System.currentTimeMillis() - toastAt < 4500) {
            FUi.message(g, toastOk ? FUi.MSG_OK : FUi.MSG_ERROR, toast, 14, H - 36, W - 28);
        }
        if (pinOpen) pinPad(g, mx, my);
    }

    private String title() {
        switch (page) {
            case HOME: return "FLOWCITY PAY";
            case SEND: return "Trimite bani";
            case REQUEST: return "Cere bani";
            case PAYMENTS: return "Plăți";
            case QR: return "Cod de plată";
            case BILLS: return "Facturi";
            case REC: return "Plăți recurente";
            case CARDS: return "Carduri";
            case TX: return "Tranzacții";
            case STATS: return "Cheltuieli";
            case SAVINGS: return "Economii";
            case SECURITY: return "Securitate";
            case WALLET: return "Documentele mele";
            case RECEIPT: return "Chitanță";
            default: return "Istoric acces";
        }
    }

    private void header(GuiGraphics g, int mx, int my) {
        if (page != Page.HOME) iconBtn(g, "fp-back", "chev-left", 12, 14, 20, false, mx, my, this::goBack);
        tx(g, title(), page == Page.HOME ? 18 : 40, 30, 12f, FTheme.TEXT);
        iconBtn(g, "fp-close", "close", W - 32, 14, 18, false, mx, my, this::onClose);
        if (page == Page.HOME) iconBtn(g, "fp-sec", "shield", W - 56, 14, 18, false, mx, my, () -> go(Page.SECURITY));
        FTheme.divider(g, 16, 44, W - 32);
    }

    private void setupPage(GuiGraphics g, int mx, int my) {
        tx(g, "FLOWCITY PAY", 18, 30, 12f, FTheme.TEXT);
        FTheme.divider(g, 16, 44, W - 32);
        FUi.icon(g, "lock", W / 2f, 120, 40, FTheme.accent);
        tc(g, "Alege un PIN de 4-6 cifre", W / 2f, 170, 10f, FTheme.TEXT);
        tc(g, "Îl vei folosi la fiecare plată. Nu îl da nimănui.", W / 2f, 184, 6.6f, FTheme.MUTED);
        btn(g, "fp-setpin", "SETEAZĂ PIN", "lock", 70, 210, W - 140, 24, FUi.PRIMARY, true, mx, my,
            () -> ask("Alege PIN-ul", p1 -> ask("Confirmă PIN-ul", p2 -> {
                if (p1.equals(p2)) call("pin.set", obj("pin", p1));
                else {
                    toast = "PIN-urile nu coincid.";
                    toastOk = false;
                    toastAt = System.currentTimeMillis();
                }
            })));
        iconBtn(g, "fp-close", "close", W - 32, 14, 18, false, mx, my, this::onClose);
    }

    // ------------------------------------------------------------------ HOME

    private void home(GuiGraphics g, int mx, int my) {
        JsonObject s = st();
        t(g, "Bună, " + s(s, "name"), 18, 62, 8.4f, FTheme.MUTED);
        t(g, "FLOWCITY ID  #" + (int) d(s, "flowId"), W - 18 - Gfx.width("FLOWCITY ID  #" + (int) d(s, "flowId"), 6.4f, true), 62, 6.4f, FTheme.FAINT);
        // card sold
        FTheme.panel(g, 14, 70, W - 28, 92, 14f, FTheme.GLASS_HI, FTheme.LINE);
        Gfx.rrect(g, 14, 70, 5, 92, 2.5f, FTheme.accent);
        t(g, "SOLD DISPONIBIL", 30, 90, 6.2f, FTheme.MUTED);
        tx(g, hide ? "*****" : money(d(s, "balance")), 30, 114, 16f, FTheme.TEXT);
        double saved = d(s, "saved");
        t(g, "Total: " + (hide ? "*****" : money(d(s, "balance") + saved)) + (saved > 0 ? "  (economii " + (hide ? "*****" : money(saved)) + ")" : ""), 30, 130, 6.6f, FTheme.FAINT);
        String mc = "Niciun card activ";
        for (JsonElement e : arr(s, "cards")) {
            JsonObject c = e.getAsJsonObject();
            if (s(c, "status").equals("ACTIVE")) {
                mc = s(c, "type") + "  " + s(c, "masked");
                break;
            }
        }
        t(g, mc, 30, 150, 6.8f, FTheme.MUTED);
        iconBtn(g, "fp-eye", "eye", W - 44, 78, 20, hide, mx, my, () -> hide = !hide);
        // actiuni rapide
        String[][] acts = {{"TRIMITE", "send"}, {"CERE", "plus"}, {"PLĂȚI", "list"}, {"CARDURI", "card"}, {"TRANZACȚII", "clock"}, {"DOCUMENTE", "user"}};
        Page[] tg = {Page.SEND, Page.REQUEST, Page.PAYMENTS, Page.CARDS, Page.TX, Page.WALLET};
        float bw = (W - 28 - 12) / 3f;
        for (int i = 0; i < 6; i++) {
            float x = 14 + (i % 3) * (bw + 6);
            float y = 172 + (i / 3) * 52;
            final Page target = tg[i];
            boolean hov = FUi.card(g, "fp-q" + i, x, y, bw, 46, true, mx, my);
            FUi.icon(g, acts[i][1], x + bw / 2f, y + 17, 13, hov ? FTheme.accent : FTheme.TEXT);
            tc(g, acts[i][0], x + bw / 2f, y + 36, 6.2f, FTheme.MUTED);
            hit((int) x, (int) y, (int) bw, 46, () -> {
                if (target == Page.TX) FlowPayClient.call("tx.list", obj("page", 0));
                if (target == Page.WALLET && walletOpen()) return;
                go(target);
            });
        }
        // linkuri secundare
        float cx = 14;
        cx += chipAt(g, "fp-l1", "Cheltuieli", cx, 280, 16, false, mx, my, () -> {
            FlowPayClient.call("stats", obj("period", statPeriod));
            go(Page.STATS);
        });
        cx += chipAt(g, "fp-l2", "Economii", cx, 280, 16, false, mx, my, () -> go(Page.SAVINGS));
        chipAt(g, "fp-l3", "Cod de plată", cx, 280, 16, false, mx, my, () -> go(Page.QR));
        // ultimele tranzactii
        tx(g, "ULTIMELE TRANZACȚII", 18, 312, 7f, FTheme.TEXT);
        JsonArray rec = arr(s, "recent");
        if (rec.size() == 0) FUi.empty(g, "clock", "Nicio tranzacție", "Plățile tale apar aici.", W / 2f, 360, 200);
        for (int i = 0; i < Math.min(5, rec.size()); i++) txRow(g, rec.get(i).getAsJsonObject(), 14, 318 + i * 19, W - 28, mx, my, true);
    }

    private void txRow(GuiGraphics g, JsonObject t, float x, float y, float w, int mx, int my, boolean compact) {
        boolean out = s(t, "dir").equals("OUT");
        double a = d(t, "amount");
        int col = out ? FTheme.TEXT : GREEN;
        String label = s(t, "kind").equals("INTEREST") ? "Dobândă" : s(t, "other");
        t(g, FScreen.clip(label, w - 110, 7.4f, false), x + 4, y + 12, 7.4f, FTheme.TEXT);
        t(g, date((long) d(t, "ts")).substring(0, compact ? 10 : 16) + "  " + kindLabel(s(t, "kind")), x + 4, y + 20, 5.4f, FTheme.FAINT);
        tr(g, (out ? "-" : "+") + money(a), x + w - 4, y + 13, 7.4f, col);
        final JsonObject tt = t;
        hit((int) x, (int) y, (int) w, 18, () -> {
            receipt = tt;
            go(Page.RECEIPT);
        });
    }

    private static String kindLabel(String k) {
        switch (k) {
            case "SEND": return "Transfer";
            case "QR": return "Cod de plată";
            case "BILL": return "Factură";
            case "RECURRING": return "Recurent";
            case "REQUEST": return "Cerere";
            case "INTEREST": return "Dobândă";
            case "GOAL_IN": return "Economii";
            case "GOAL_OUT": return "Din economii";
            default: return k;
        }
    }

    // ------------------------------------------------------------------ TRIMITE

    private void send(GuiGraphics g, int mx, int my) {
        JsonObject s = st();
        input(g, "to", "Nume sau FLOWCITY ID", 14, 54, W - 28 - 70, 22, 24, mx, my);
        btn(g, "fp-chk", "VERIFICĂ", null, W - 14 - 64, 54, 64, 22, FUi.GHOST, !text("to").trim().isEmpty(), mx, my, () -> {
            FlowPayClient.lookup = null;
            call("send.lookup", obj("q", text("to").trim()));
            checked = true;
        });
        float y = 84;
        JsonObject lk = FlowPayClient.lookup;
        if (checked && lk != null) {
            if (FlowPayClient.jbool(lk, "found", false)) {
                FUi.message(g, FUi.MSG_OK, "Destinatar: " + s(lk, "name") + "  (ID #" + (int) d(lk, "flowId") + ")", 14, y, W - 28);
                btn(g, "fp-fav", "FAVORIT", "star", W - 14 - 70, y + 30, 70, 16, FUi.GHOST, true, mx, my, () -> call("fav.add", obj("q", s(lk, "uuid"))));
            } else {
                FUi.message(g, FUi.MSG_ERROR, s(lk, "msg"), 14, y, W - 28);
            }
        }
        y = 124;
        // favorite si recente
        float cx = 14;
        JsonArray fav = arr(s, "favs");
        if (fav.size() > 0) t(g, "FAVORITE", 16, y + 2, 5.8f, FTheme.FAINT);
        for (int i = 0; i < Math.min(4, fav.size()); i++) {
            JsonObject f = fav.get(i).getAsJsonObject();
            String nm = s(f, "alias").isEmpty() ? s(f, "name") : s(f, "alias");
            final String name = s(f, "name");
            cx += chipAt(g, "fp-fv" + i, FScreen.clip(nm, 60, 6.4f, false), cx, y + 6, 16, false, mx, my, () -> setText("to", name));
        }
        y += 28;
        cx = 14;
        JsonArray rcs = arr(s, "recents");
        if (rcs.size() > 0) t(g, "RECENTE", 16, y + 2, 5.8f, FTheme.FAINT);
        for (int i = 0; i < Math.min(4, rcs.size()); i++) {
            JsonObject f = rcs.get(i).getAsJsonObject();
            final String name = s(f, "name");
            cx += chipAt(g, "fp-rc" + i, FScreen.clip(name, 60, 6.4f, false), cx, y + 6, 16, false, mx, my, () -> setText("to", name));
        }
        y += 34;
        input(g, "amt", "Sumă (lei)", 14, y, 120, 22, 10, mx, my);
        input(g, "note", "Mesaj (opțional)", 14 + 126, y, W - 28 - 126, 22, 60, mx, my);
        y += 34;
        double amt = parse(text("amt"));
        t(g, "Limită per tranzacție: " + money(d(s, "perTx")) + "   Zilnic rămas: " + money(Math.max(0, d(s, "daily") - d(s, "spentToday"))), 16, y, 6f, FTheme.FAINT);
        y += 14;
        boolean ok = checked && lk != null && FlowPayClient.jbool(lk, "found", false) && amt > 0;
        btn(g, "fp-send", "PREVIZUALIZARE", "send", 14, y, W - 28, 26, FUi.PRIMARY, ok, mx, my, () -> openModal(() -> {
            JsonObject o = obj("to", s(lk, "uuid"), "amount", amt, "note", text("note"), "idem", idem, "confirm", confirmBig);
            ask("PIN pentru transfer", pin -> {
                o.addProperty("pin", pin);
                call("send", o);
            });
        }));
        if (confirmBig) {
            FUi.message(g, FUi.MSG_INFO, "Transfer mare: apasă din nou pentru confirmare.", 14, y + 32, W - 28);
        }
        if (modalActive() && ok) {
            drawModal(g, "Confirmă transferul", money(amt) + " către " + s(lk, "name"), "CONTINUĂ", "ANULEAZĂ", false, mx, my);
        }
    }

    // ------------------------------------------------------------------ CERE BANI

    private void request(GuiGraphics g, int mx, int my) {
        JsonObject s = st();
        input(g, "rto", "De la (nume sau ID)", 14, 54, W - 28, 22, 24, mx, my);
        input(g, "ramt", "Sumă (lei)", 14, 82, 110, 22, 10, mx, my);
        input(g, "rnote", "Motiv", 130, 82, W - 144, 22, 60, mx, my);
        btn(g, "fp-rq", "TRIMITE CEREREA", "plus", 14, 110, W - 28, 24, FUi.PRIMARY, !text("rto").isEmpty() && parse(text("ramt")) > 0, mx, my,
            () -> call("req.create", obj("to", text("rto").trim(), "amount", parse(text("ramt")), "note", text("rnote"))));
        float y = 148;
        tx(g, "CERERI PRIMITE", 18, y, 7f, FTheme.TEXT);
        y += 6;
        JsonArray in = arr(s, "reqIn");
        int shown = 0;
        for (JsonElement e : in) {
            JsonObject r = e.getAsJsonObject();
            String stt = s(r, "status");
            if (!stt.equals("PENDING") && !stt.equals("POSTPONED")) continue;
            if (shown >= 3) break;
            FUi.card(g, "fp-rin" + shown, 14, y, W - 28, 44, false, mx, my);
            t(g, s(r, "requesterName") + " cere " + money(d(r, "amount")), 22, y + 14, 7.4f, FTheme.TEXT);
            t(g, FScreen.clip(s(r, "note"), W - 60, 6f, false) + (stt.equals("POSTPONED") ? "  (amânată)" : ""), 22, y + 23, 6f, FTheme.MUTED);
            final String id = s(r, "id");
            btn(g, "fp-ra" + shown, "ACCEPT", null, 22, y + 28, 70, 13, FUi.PRIMARY, true, mx, my, () -> ask("PIN pentru plată", pin -> call("req.answer", obj("id", id, "a", "ACCEPT", "pin", pin))));
            btn(g, "fp-rr" + shown, "REFUZ", null, 98, y + 28, 60, 13, FUi.DANGER, true, mx, my, () -> call("req.answer", obj("id", id, "a", "REJECT")));
            btn(g, "fp-rp" + shown, "MAI TÂRZIU", null, 164, y + 28, 72, 13, FUi.GHOST, true, mx, my, () -> call("req.answer", obj("id", id, "a", "POSTPONE")));
            y += 50;
            shown++;
        }
        if (shown == 0) t(g, "Nicio cerere deschisă.", 18, y + 12, 7f, FTheme.FAINT);
        y = Math.max(y + 20, 306);
        tx(g, "CERERI TRIMISE", 18, y, 7f, FTheme.TEXT);
        int n = 0;
        for (JsonElement e : arr(s, "reqOut")) {
            if (n >= 4) break;
            JsonObject r = e.getAsJsonObject();
            t(g, FScreen.clip(s(r, "payerName") + "  " + money(d(r, "amount")), W - 110, 7f, false), 18, y + 14 + n * 14, 7f, FTheme.MUTED);
            FScreen.pill(g, statusRo(s(r, "status")), W - 18 - 64, y + 5 + n * 14, FTheme.accent);
            n++;
        }
    }

    /** Deschide Portofelul Serviciilor Oras daca modulul exista in acest build (reflexie: fara dependenta de compilare). */
    private static boolean walletOpen() {
        try {
            Class.forName("ro.solarstudios.flowcity.city.CityClient").getMethod("openWallet").invoke(null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static String statusRo(String st) {
        switch (st) {
            case "PENDING": return "ÎN AȘTEPTARE";
            case "ACCEPTED": return "ACCEPTATĂ";
            case "REJECTED": return "REFUZATĂ";
            case "POSTPONED": return "AMÂNATĂ";
            case "EXPIRED": return "EXPIRATĂ";
            case "UNPAID": return "NEPLĂTITĂ";
            case "PAID": return "PLĂTITĂ";
            case "OVERDUE": return "RESTANTĂ";
            case "CANCELLED": return "ANULATĂ";
            case "ACTIVE": return "ACTIV";
            case "INACTIVE": return "INACTIV";
            case "TEMP_BLOCKED": return "BLOCAT TEMP.";
            case "BLOCKED": return "BLOCAT";
            case "LOST": return "PIERDUT";
            case "EXPIRED_CARD": return "EXPIRAT";
            default: return st;
        }
    }

    // ------------------------------------------------------------------ PLATI

    private void payments(GuiGraphics g, int mx, int my) {
        String[][] items = {{"Facturi", "Plătește facturile emise pe numele tău", "list"}, {"Plăți recurente", "Transparente, le oprești oricând", "clock"},
            {"Cod de plată", "Primești sau plătești cu un cod sigur", "send"}, {"Cheltuieli", "Analiză pe date reale", "grid"}, {"Economii", "Obiective și dobândă", "star"}};
        for (int i = 0; i < items.length; i++) {
            float y = 54 + i * 50;
            final int k = i;
            boolean hov = FUi.card(g, "fp-pm" + i, 14, y, W - 28, 44, true, mx, my);
            FUi.icon(g, items[i][2], 34, y + 22, 14, hov ? FTheme.accent : FTheme.TEXT);
            tx(g, items[i][0], 52, y + 19, 8.6f, FTheme.TEXT);
            t(g, items[i][1], 52, y + 32, 6.2f, FTheme.MUTED);
            hit(14, (int) y, W - 28, 44, () -> {
                switch (k) {
                    case 0: go(Page.BILLS); break;
                    case 1: go(Page.REC); break;
                    case 2: go(Page.QR); break;
                    case 3:
                        FlowPayClient.call("stats", obj("period", statPeriod));
                        go(Page.STATS);
                        break;
                    default: go(Page.SAVINGS);
                }
            });
        }
    }

    // ------------------------------------------------------------------ COD DE PLATA

    private void qr(GuiGraphics g, int mx, int my) {
        tx(g, "PRIMEȘTE", 18, 62, 7f, FTheme.TEXT);
        input(g, "qamt", "Sumă (opțional)", 14, 68, 130, 22, 10, mx, my);
        btn(g, "fp-qmk", "GENEREAZĂ COD", null, 150, 68, W - 164, 22, FUi.PRIMARY, true, mx, my, () -> call("qr.make", obj("amount", parse(text("qamt")))));
        JsonObject q = FlowPayClient.qr;
        if (q != null && System.currentTimeMillis() < (long) d(q, "exp")) {
            String code = s(q, "code");
            FTheme.panel(g, 14, 98, W - 28, 112, 12f, FTheme.BG2, FTheme.LINE);
            // model vizual derivat din cod (decor); codul text este cel care se partajeaza
            int h = code.hashCode();
            for (int r = 0; r < 9; r++)
                for (int c = 0; c < 9; c++) {
                    long bits = (h * 31L + r * 17L + c * 7L) * 2654435761L;
                    if (((bits >> 7) & 3) != 0 || (r % 8 == 0 && c % 8 == 0)) Gfx.rrect(g, 28 + c * 8, 108 + r * 8, 7, 7, 1.5f, FTheme.TEXT);
                }
            tx(g, code, 112, 134, 11f, FTheme.TEXT);
            t(g, d(q, "amount") > 0 ? "Sumă fixă: " + money(d(q, "amount")) : "Plătitorul alege suma", 112, 150, 6.6f, FTheme.MUTED);
            t(g, "Expiră la " + date((long) d(q, "exp")).substring(11), 112, 162, 6.2f, FTheme.FAINT);
            btn(g, "fp-share", "PARTAJEAZĂ CODUL", "send", 112, 172, W - 14 - 112 - 14, 18, FUi.GHOST, true, mx, my, () -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(code);
                toast = "Cod copiat. Trimite-l celui care plătește.";
                toastOk = true;
                toastAt = System.currentTimeMillis();
            });
            t(g, "Codul nu conține datele tale; expiră singur.", 20, 202, 5.8f, FTheme.FAINT);
        }
        tx(g, "PLĂTEȘTE CU COD", 18, 232, 7f, FTheme.TEXT);
        input(g, "qcode", "FCP-XXXXXXXXXX", 14, 238, W - 28 - 70, 22, 14, mx, my);
        btn(g, "fp-qr", "VERIFICĂ", null, W - 14 - 64, 238, 64, 22, FUi.GHOST, text("qcode").length() >= 6, mx, my, () -> {
            FlowPayClient.qrInfo = null;
            call("qr.resolve", obj("code", text("qcode").trim().toUpperCase(Locale.ROOT)));
            recvCode = text("qcode").trim().toUpperCase(Locale.ROOT);
        });
        JsonObject qi = FlowPayClient.qrInfo;
        if (qi != null) {
            if (FlowPayClient.jbool(qi, "found", false)) {
                double fixed = d(qi, "amount");
                FUi.message(g, FUi.MSG_OK, "Plătești lui " + s(qi, "name") + (fixed > 0 ? ": " + money(fixed) : ""), 14, 266, W - 28);
                if (fixed <= 0) input(g, "qpay", "Sumă (lei)", 14, 298, 120, 22, 10, mx, my);
                double amt = fixed > 0 ? fixed : parse(text("qpay"));
                btn(g, "fp-qpay", "PLĂTEȘTE", "send", 14, 328, W - 28, 26, FUi.PRIMARY, amt > 0, mx, my, () -> ask("PIN pentru plată", pin ->
                    call("qr.pay", obj("code", recvCode, "amount", amt, "pin", pin, "idem", idem))));
            } else {
                FUi.message(g, FUi.MSG_ERROR, s(qi, "msg"), 14, 266, W - 28);
            }
        }
    }

    // ------------------------------------------------------------------ FACTURI

    private void bills(GuiGraphics g, int mx, int my) {
        JsonArray b = arr(st(), "bills");
        List<JsonObject> list = new ArrayList<>();
        for (JsonElement e : b) list.add(e.getAsJsonObject());
        list.sort((x, y) -> Long.compare((long) d(y, "created"), (long) d(x, "created")));
        if (list.isEmpty()) {
            FUi.empty(g, "list", "Nicio factură", "Facturile emise pe numele tău apar aici.", W / 2f, 200, 220);
            return;
        }
        int vis = 6;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - vis)));
        double total = 0;
        for (int i = scroll; i < Math.min(list.size(), scroll + vis); i++) {
            JsonObject x = list.get(i);
            float y = 52 + (i - scroll) * 44;
            String stt = s(x, "status");
            boolean payable = stt.equals("UNPAID") || stt.equals("OVERDUE");
            FUi.card(g, "fp-b" + i, 14, y, W - 28, 40, false, mx, my);
            boolean sel = billSel.contains(s(x, "id"));
            if (payable) {
                Gfx.rrect(g, 22, y + 13, 14, 14, 3f, sel ? FTheme.accent : FTheme.PANEL);
                if (sel) FUi.icon(g, "check", 29, y + 20, 9, FTheme.TEXT);
                final String id = s(x, "id");
                hit(18, (int) y, 24, 40, () -> {
                    if (!billSel.remove(id)) billSel.add(id);
                });
            }
            t(g, s(x, "category") + "  #" + s(x, "number"), 44, y + 16, 7.6f, FTheme.TEXT);
            t(g, "Scadență " + day((long) d(x, "due")), 44, y + 28, 6f, FTheme.MUTED);
            tr(g, money(d(x, "amount")), W - 24, y + 16, 7.6f, FTheme.TEXT);
            FScreen.pill(g, statusRo(stt), W - 24 - 62, y + 22, stt.equals("PAID") ? GREEN : stt.equals("OVERDUE") ? FTheme.DANGER : stt.equals("CANCELLED") ? FTheme.FAINT : FTheme.WARN);
        }
        for (JsonObject x : list) if (billSel.contains(s(x, "id"))) total += d(x, "amount");
        FUi.scrollbar(g, W - 10, 52, vis * 44, list.size() * 44, vis * 44, scroll * 44);
        final double tot = total;
        btn(g, "fp-bpay", billSel.isEmpty() ? "ALEGE FACTURI" : "PLĂTEȘTE " + billSel.size() + " (" + money(total) + ")", "check", 14, H - 70, W - 28, 26, FUi.PRIMARY, !billSel.isEmpty(), mx, my, () -> {
            JsonArray ids = new JsonArray();
            for (String id : billSel) ids.add(id);
            ask("PIN pentru facturi " + money(tot), pin -> call("bill.pay", obj("ids", ids, "pin", pin)));
        });
    }

    // ------------------------------------------------------------------ RECURENTE

    private void rec(GuiGraphics g, int mx, int my) {
        JsonArray r = arr(st(), "rec");
        t(g, "Plățile recurente sunt vizibile aici și le poți opri oricând.", 16, 60, 6.2f, FTheme.MUTED);
        float y = 68;
        for (int i = 0; i < Math.min(4, r.size()); i++) {
            JsonObject x = r.get(i).getAsJsonObject();
            FUi.card(g, "fp-r" + i, 14, y, W - 28, 38, false, mx, my);
            boolean on = FlowPayClient.jbool(x, "active", true);
            t(g, s(x, "toName") + "  " + money(d(x, "amount")), 22, y + 15, 7.6f, FTheme.TEXT);
            t(g, "la " + (int) d(x, "days") + " zile · următoarea " + day((long) d(x, "next")), 22, y + 27, 6f, FTheme.MUTED);
            final String id = s(x, "id");
            FUi.toggle(g, "fp-rt" + i, W - 70, y + 9, on, mx, my);
            hit(W - 72, (int) y + 6, 40, 22, () -> call("rec.act", obj("id", id, "a", "TOGGLE")));
            iconBtn(g, "fp-rd" + i, "trash", W - 36, y + 9, 18, false, mx, my, () -> call("rec.act", obj("id", id, "a", "DELETE")));
            y += 42;
        }
        if (r.size() == 0) t(g, "Nicio plată recurentă.", 18, y + 14, 7f, FTheme.FAINT);
        y = 244;
        tx(g, "PLATĂ RECURENTĂ NOUĂ", 18, y, 7f, FTheme.TEXT);
        input(g, "cto", "Către (nume/ID)", 14, y + 6, W - 28, 22, 24, mx, my);
        input(g, "camt", "Sumă", 14, y + 34, 90, 22, 10, mx, my);
        input(g, "cday", "La câte zile", 110, y + 34, 90, 22, 3, mx, my);
        btn(g, "fp-rnew", "CREEAZĂ", "plus", 206, y + 34, W - 14 - 206, 22, FUi.PRIMARY, !text("cto").isEmpty() && parse(text("camt")) > 0, mx, my,
            () -> ask("PIN pentru plata recurentă", pin -> call("rec.create", obj("to", text("cto").trim(), "amount", parse(text("camt")), "days", (int) parse(text("cday").isEmpty() ? "7" : text("cday")), "pin", pin))));
        t(g, "Prima plată are loc după intervalul ales, nu imediat.", 16, y + 70, 5.8f, FTheme.FAINT);
    }

    // ------------------------------------------------------------------ CARDURI

    private void cards(GuiGraphics g, int mx, int my) {
        JsonArray cs = arr(st(), "cards");
        if (cardSel >= cs.size()) cardSel = Math.max(0, cs.size() - 1);
        flip = FTheme.to(flip, flipped ? 1f : 0f, 0.016f, 9f);
        if (cs.size() == 0) {
            FUi.empty(g, "card", "Niciun card", "Emite un card nou mai jos.", W / 2f, 110, 200);
        } else {
            JsonObject c = cs.get(cardSel).getAsJsonObject();
            float k = Math.abs((float) Math.cos(flip * Math.PI)); // animatie de intoarcere
            float cw = (W - 40) * Math.max(0.06f, k);
            float cx = W / 2f - cw / 2f;
            String stt = s(c, "status");
            int col = s(c, "type").equals("PREMIUM") ? FTheme.GOLD : s(c, "type").equals("VIRTUAL") ? FTheme.SKY : FTheme.accent;
            Gfx.rrect(g, cx, 54, cw, 100, 12f, FTheme.mix(FTheme.PANEL, col, 0.35f));
            FTheme.panel(g, cx, 54, cw, 100, 12f, FTheme.alpha(col, 40), FTheme.alpha(col, 120));
            if (k > 0.4f) {
                if (flip < 0.5f) {
                    tx(g, "FLOWCITY", cx + 14, 74, 8f, FTheme.TEXT);
                    tr(g, s(c, "type"), cx + cw - 14, 74, 6.6f, FTheme.MUTED);
                    tx(g, s(c, "masked"), cx + 14, 112, 10f, FTheme.TEXT);
                    t(g, s(c, "holder"), cx + 14, 140, 7f, FTheme.TEXT);
                    tr(g, "EXP " + new SimpleDateFormat("MM/yy", Locale.ROOT).format(new Date((long) d(c, "expiry"))), cx + cw - 14, 140, 7f, FTheme.MUTED);
                } else {
                    t(g, "STATUS", cx + 14, 76, 6f, FTheme.MUTED);
                    tx(g, statusRo(stt.equals("EXPIRED") ? "EXPIRED_CARD" : stt), cx + 14, 90, 9f, FTheme.TEXT);
                    t(g, "LIMITĂ CARD", cx + 14, 108, 6f, FTheme.MUTED);
                    tx(g, d(c, "limit") > 0 ? money(d(c, "limit")) : "fără limită", cx + 14, 122, 8f, FTheme.TEXT);
                    t(g, "PIN card: " + (FlowPayClient.jbool(c, "hasPin", false) ? "setat" : "nesetat"), cx + 14, 142, 6.4f, FTheme.MUTED);
                }
            }
            hit(14, 54, W - 28, 100, () -> flipped = !flipped);
            t(g, "Apasă cardul pentru a-l întoarce. Numărul complet nu este afișat niciodată.", 16, 166, 5.8f, FTheme.FAINT);
            // selector
            float x = 14;
            for (int i = 0; i < cs.size(); i++) {
                final int ii = i;
                x += chipAt(g, "fp-cs" + i, "Card " + (i + 1), x, 172, 14, i == cardSel, mx, my, () -> {
                    cardSel = ii;
                    flipped = false;
                });
            }
            // actiuni
            String id = s(c, "id");
            float y = 194;
            float bw = (W - 28 - 6) / 2f;
            int n = 0;
            if (stt.equals("INACTIVE")) y = actBtn(g, n++, "ACTIVEAZĂ", FUi.PRIMARY, y, bw, mx, my, () -> ask("PIN pentru activare", pin -> call("card.act", obj("id", id, "a", "ACTIVATE", "pin", pin))));
            if (stt.equals("ACTIVE")) y = actBtn(g, n++, "BLOCARE TEMPORARĂ", FUi.GHOST, y, bw, mx, my, () -> call("card.act", obj("id", id, "a", "TEMP_BLOCK")));
            if (stt.equals("TEMP_BLOCKED")) y = actBtn(g, n++, "DEBLOCHEAZĂ", FUi.PRIMARY, y, bw, mx, my, () -> ask("PIN pentru deblocare", pin -> call("card.act", obj("id", id, "a", "UNBLOCK", "pin", pin))));
            boolean dead = stt.equals("BLOCKED") || stt.equals("LOST");
            if (!dead && !stt.equals("EXPIRED")) y = actBtn(g, n++, "BLOCARE DEFINITIVĂ", FUi.DANGER, y, bw, mx, my, () -> call("card.act", obj("id", id, "a", "BLOCK")));
            if (!stt.equals("LOST")) y = actBtn(g, n++, "RAPORTEAZĂ PIERDUT", FUi.DANGER, y, bw, mx, my, () -> call("card.act", obj("id", id, "a", "LOST")));
            if (dead || stt.equals("EXPIRED")) y = actBtn(g, n++, "COMANDĂ CARD NOU", FUi.PRIMARY, y, bw, mx, my, () -> ask("PIN pentru card nou", pin -> call("card.act", obj("id", id, "a", "REORDER", "pin", pin))));
            y = actBtn(g, n++, "SCHIMBĂ PIN CARD", FUi.GHOST, y, bw, mx, my, () -> ask("PIN cont", pin -> ask("PIN nou card", np -> call("card.act", obj("id", id, "a", "CHANGE_PIN", "pin", pin, "newPin", np)))));
            y = actBtn(g, n++, "LIMITĂ CARD", FUi.GHOST, y, bw, mx, my, () -> ask("PIN pentru limită", pin ->
                call("card.act", obj("id", id, "a", "LIMIT", "pin", pin, "limit", parse(text("clim"))))));
            input(g, "clim", "Limită card (0 = fără)", 14, 194 + ((n + 1) / 2) * 22 + 2, W - 28, 20, 10, mx, my);
        }
        // card nou
        float y = H - 76;
        FTheme.divider(g, 16, y - 6, W - 32);
        float x = 14;
        for (String ty : new String[] {"PRINCIPAL", "SECUNDAR", "PREMIUM", "VIRTUAL"}) {
            x += chipAt(g, "fp-nt" + ty, ty.substring(0, 1) + ty.substring(1).toLowerCase(Locale.ROOT), x, y, 14, newCardType.equals(ty), mx, my, () -> newCardType = ty);
        }
        btn(g, "fp-cnew", "CARD NOU", "plus", 14, y + 20, W - 28, 22, FUi.PRIMARY, true, mx, my, () -> ask("PIN pentru card nou", pin -> call("card.new", obj("type", newCardType, "pin", pin))));
    }

    private float actBtn(GuiGraphics g, int n, String label, int style, float y0, float bw, int mx, int my, Runnable a) {
        float x = 14 + (n % 2) * (bw + 6);
        float y = 194 + (n / 2) * 22;
        btn(g, "fp-ca" + n, label, null, x, y, bw, 18, style, true, mx, my, a);
        return y0;
    }

    // ------------------------------------------------------------------ TRANZACTII

    private void txScreen(GuiGraphics g, int mx, int my) {
        input(g, "tq", "Caută (nume, mesaj, ID)", 14, 52, W - 28 - 64, 20, 30, mx, my);
        btn(g, "fp-tgo", "CAUTĂ", null, W - 14 - 58, 52, 58, 20, FUi.GHOST, true, mx, my, () -> {
            txPage = 0;
            query();
        });
        float x = 14;
        for (String[] k : new String[][] {{"", "Toate"}, {"SEND", "Transfer"}, {"QR", "Cod"}, {"BILL", "Facturi"}, {"RECURRING", "Recurente"}}) {
            x += chipAt(g, "fp-tk" + k[0], k[1], x, 78, 14, txKind.equals(k[0]), mx, my, () -> {
                txKind = k[0];
                txPage = 0;
                query();
            });
        }
        x = 14;
        for (String[] k : new String[][] {{"", "Orice"}, {"IN", "Primite"}, {"OUT", "Trimise"}}) {
            x += chipAt(g, "fp-td" + k[0], k[1], x, 96, 14, txDir.equals(k[0]), mx, my, () -> {
                txDir = k[0];
                txPage = 0;
                query();
            });
        }
        x += 10;
        for (String[] k : new String[][] {{"ALL", "Tot"}, {"24h", "24h"}, {"7d", "7z"}, {"30d", "30z"}}) {
            x += chipAt(g, "fp-tp" + k[0], k[1], x, 96, 14, txPeriod.equals(k[0]), mx, my, () -> {
                txPeriod = k[0];
                txPage = 0;
                query();
            });
        }
        x = 14;
        x += chipAt(g, "fp-ts1", txByAmount ? "Sortare: sumă" : "Sortare: dată", x, 114, 14, false, mx, my, () -> {
            txByAmount = !txByAmount;
            query();
        });
        chipAt(g, "fp-ts2", txAsc ? "Crescător" : "Descrescător", x, 114, 14, false, mx, my, () -> {
            txAsc = !txAsc;
            query();
        });
        JsonObject l = FlowPayClient.txList;
        JsonArray items = arr(l, "items");
        if (items.size() == 0) FUi.empty(g, "clock", "Nicio tranzacție", "Schimbă filtrele sau perioada.", W / 2f, 230, 220);
        for (int i = 0; i < items.size(); i++) txRow(g, items.get(i).getAsJsonObject(), 14, 134 + i * 19, W - 28, mx, my, false);
        int total = (int) d(l, "total");
        int size = Math.max(1, (int) d(l, "size"));
        int pages = Math.max(1, (total + size - 1) / size);
        t(g, total + " tranzacții", 18, H - 30, 6.4f, FTheme.FAINT);
        iconBtn(g, "fp-tpp", "chev-left", W - 90, H - 40, 18, false, mx, my, () -> {
            if (txPage > 0) {
                txPage--;
                query();
            }
        });
        tc(g, (txPage + 1) + "/" + pages, W - 52, H - 27, 7f, FTheme.TEXT);
        iconBtn(g, "fp-tpn", "chev-right", W - 34, H - 40, 18, false, mx, my, () -> {
            if (txPage + 1 < pages) {
                txPage++;
                query();
            }
        });
    }

    private void query() {
        long now = System.currentTimeMillis();
        long from = txPeriod.equals("24h") ? now - 86_400_000L : txPeriod.equals("7d") ? now - 7 * 86_400_000L : txPeriod.equals("30d") ? now - 30 * 86_400_000L : 0;
        call("tx.list", obj("q", text("tq"), "kind", txKind, "dir", txDir, "from", from, "sort", txAsc ? "ASC" : "DESC", "by", txByAmount ? "AMOUNT" : "TS", "page", txPage, "size", 15));
    }

    // ------------------------------------------------------------------ CHELTUIELI

    private void stats(GuiGraphics g, int mx, int my) {
        float x = 14;
        for (String[] k : new String[][] {{"24h", "24 ore"}, {"7d", "7 zile"}, {"30d", "30 zile"}, {"season", "Sezon"}}) {
            x += chipAt(g, "fp-sp" + k[0], k[1], x, 54, 16, statPeriod.equals(k[0]), mx, my, () -> {
                statPeriod = k[0];
                FlowPayClient.call("stats", obj("period", k[0]));
            });
        }
        JsonObject st = FlowPayClient.stats;
        if (st == null) {
            FUi.loading(g, W / 2f, 200, System.currentTimeMillis() / 400f, FTheme.accent);
            return;
        }
        double in = d(st, "in");
        double out = d(st, "out");
        FTheme.panel(g, 14, 78, (W - 34) / 2f, 48, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "INTRĂRI", 24, 96, 6f, FTheme.MUTED);
        tx(g, money(in), 24, 114, 9f, GREEN);
        FTheme.panel(g, 20 + (W - 34) / 2f, 78, (W - 34) / 2f, 48, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "CHELTUIELI", 30 + (W - 34) / 2f, 96, 6f, FTheme.MUTED);
        tx(g, money(out), 30 + (W - 34) / 2f, 114, 9f, FTheme.TEXT);
        tx(g, "PE CATEGORII", 18, 148, 7f, FTheme.TEXT);
        float y = 160;
        JsonObject cats = st.has("cats") ? st.getAsJsonObject("cats") : new JsonObject();
        if (cats.size() == 0) t(g, "Nicio cheltuială în această perioadă.", 18, y + 12, 7f, FTheme.FAINT);
        for (java.util.Map.Entry<String, JsonElement> e : cats.entrySet()) {
            if (y > H - 50) break;
            double v = e.getValue().getAsDouble();
            FUi.progress(g, catRo(e.getKey()), money(v), 18, y + 8, W - 36, out > 0 ? (float) (v / out) : 0f, FTheme.accent);
            y += 24;
        }
    }

    private static String catRo(String c) {
        if (c.startsWith("BILL:")) return "Facturi - " + c.substring(5);
        switch (c) {
            case "TRANSFER": return "Transferuri";
            case "QR": return "Coduri de plată";
            case "RECURRING": return "Recurente";
            case "SAVINGS": return "Economii";
            case "INTEREST": return "Dobândă";
            default: return c;
        }
    }

    // ------------------------------------------------------------------ ECONOMII

    private void savings(GuiGraphics g, int mx, int my) {
        JsonObject s = st();
        double rate = d(s, "interestRate");
        t(g, "Dobândă: " + String.format(Locale.US, "%.2f", rate * 100) + "% la fiecare " + (int) d(s, "interestHours") + " ore, calculată de server.", 16, 62, 6.2f, FTheme.MUTED);
        JsonArray gs = arr(s, "goals");
        float y = 68;
        for (int i = 0; i < Math.min(3, gs.size()); i++) {
            JsonObject x = gs.get(i).getAsJsonObject();
            FTheme.panel(g, 14, y, W - 28, 62, 10f, FTheme.BG2, FTheme.LINE);
            tx(g, s(x, "name"), 24, y + 15, 8.2f, FTheme.TEXT);
            FUi.progress(g, 24, y + 22, W - 48, 5, (float) (d(x, "saved") / Math.max(1, d(x, "target"))), FTheme.accent);
            t(g, money(d(x, "saved")) + " / " + money(d(x, "target")), 24, y + 38, 6.4f, FTheme.MUTED);
            final String id = s(x, "id");
            btn(g, "fp-gi" + i, "+ PUNE", null, 24, y + 43, 56, 14, FUi.PRIMARY, true, mx, my, () -> ask("PIN pentru economii", pin -> call("goal.move", obj("id", id, "dir", "IN", "amount", parse(text("gamt")), "pin", pin, "idem", UUID.randomUUID().toString()))));
            btn(g, "fp-go" + i, "- SCOATE", null, 86, y + 43, 62, 14, FUi.GHOST, true, mx, my, () -> ask("PIN pentru economii", pin -> call("goal.move", obj("id", id, "dir", "OUT", "amount", parse(text("gamt")), "pin", pin))));
            iconBtn(g, "fp-gd" + i, "trash", W - 38, y + 40, 18, false, mx, my, () -> call("goal.del", obj("id", id)));
            y += 68;
        }
        if (gs.size() == 0) t(g, "Niciun obiectiv. Creează unul mai jos.", 18, y + 14, 7f, FTheme.FAINT);
        y = 290;
        input(g, "gamt", "Sumă pentru PUNE / SCOATE", 14, y, W - 28, 20, 10, mx, my);
        input(g, "gname", "Nume obiectiv nou", 14, y + 26, 130, 20, 24, mx, my);
        input(g, "gtar", "Țintă", 150, y + 26, 70, 20, 10, mx, my);
        btn(g, "fp-gnew", "CREEAZĂ", "plus", 226, y + 26, W - 14 - 226, 20, FUi.PRIMARY, !text("gname").isEmpty() && parse(text("gtar")) > 0, mx, my,
            () -> call("goal.create", obj("name", text("gname"), "target", parse(text("gtar")))));
    }

    // ------------------------------------------------------------------ SECURITATE

    private void security(GuiGraphics g, int mx, int my) {
        JsonObject s = st();
        btn(g, "fp-pinch", "SCHIMBĂ PIN-UL", "lock", 14, 54, W - 28, 24, FUi.GHOST, true, mx, my, () -> ask("PIN actual", old -> ask("PIN nou", np -> ask("Confirmă PIN nou", c -> {
            if (np.equals(c)) call("pin.change", obj("old", old, "pin", np));
            else {
                toast = "PIN-urile nu coincid.";
                toastOk = false;
                toastAt = System.currentTimeMillis();
            }
        }))));
        tx(g, "LIMITE", 18, 96, 7f, FTheme.TEXT);
        t(g, "Per tranzacție: " + money(d(s, "perTx")) + "   Pe zi: " + money(d(s, "daily")), 18, 110, 6.6f, FTheme.MUTED);
        t(g, "Cheltuit în ultimele 24 h: " + money(d(s, "spentToday")), 18, 122, 6.6f, FTheme.MUTED);
        input(g, "lpt", "Nouă limită / tranzacție", 14, 130, 130, 20, 10, mx, my);
        input(g, "lday", "Nouă limită / zi", 150, 130, W - 164, 20, 10, mx, my);
        btn(g, "fp-lim", "SALVEAZĂ LIMITELE", null, 14, 156, W - 28, 20, FUi.PRIMARY, true, mx, my, () -> ask("PIN pentru limite", pin ->
            call("sec.limits", obj("pin", pin, "perTx", text("lpt").isEmpty() ? d(s, "perTx") : parse(text("lpt")), "daily", text("lday").isEmpty() ? d(s, "daily") : parse(text("lday"))))));
        t(g, "Transferurile de la " + money(d(s, "bigConfirm")) + " cer o confirmare suplimentară.", 18, 192, 6.2f, FTheme.FAINT);
        int active = 0;
        for (JsonElement e : arr(s, "cards")) if (s(e.getAsJsonObject(), "status").equals("ACTIVE")) active++;
        tx(g, "CARDURI ACTIVE: " + active, 18, 214, 7f, FTheme.TEXT);
        btn(g, "fp-sc", "GESTIONEAZĂ / BLOCHEAZĂ CARDURI", "card", 14, 222, W - 28, 22, FUi.GHOST, true, mx, my, () -> go(Page.CARDS));
        btn(g, "fp-hist", "ISTORIC DE ACCES", "clock", 14, 250, W - 28, 22, FUi.GHOST, true, mx, my, () -> {
            FlowPayClient.history = null;
            call("sec.history", null);
            go(Page.HISTORY);
        });
        btn(g, "fp-out", "IEȘI DIN APLICAȚIE", "lock", 14, 278, W - 28, 22, FUi.DANGER, true, mx, my, () -> call("sec.logout", null));
        t(g, "Autentificarea se face doar prin PIN. Nu există biometrie în joc.", 18, 316, 6f, FTheme.FAINT);
        if (FlowPayClient.jbool(s, "admin", false)) {
            btn(g, "fp-adm", "FLOWCITY BANK (ADMIN)", "gear", 14, 330, W - 28, 22, FUi.GHOST, true, mx, my, () -> Minecraft.getInstance().setScreen(new FlowPayAdminScreen()));
        }
    }

    private void history(GuiGraphics g, int mx, int my) {
        JsonArray h = arr(FlowPayClient.history, "history");
        if (FlowPayClient.history == null) {
            FUi.loading(g, W / 2f, 200, System.currentTimeMillis() / 400f, FTheme.accent);
            return;
        }
        int vis = 17;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, h.size() - vis)));
        for (int i = scroll; i < Math.min(h.size(), scroll + vis); i++) {
            JsonObject x = h.get(i).getAsJsonObject();
            float y = 54 + (i - scroll) * 20;
            t(g, date((long) d(x, "ts")), 18, y + 12, 6.4f, FTheme.MUTED);
            t(g, s(x, "action") + (s(x, "details").isEmpty() ? "" : " · " + FScreen.clip(s(x, "details"), 100, 6.4f, false)), 100, y + 12, 6.4f, FTheme.TEXT);
        }
        if (h.size() == 0) t(g, "Fără evenimente.", 18, 70, 7f, FTheme.FAINT);
    }

    // ------------------------------------------------------------------ DOCUMENTE (portofel)

    private void wallet(GuiGraphics g, int mx, int my) {
        FUi.empty(g, "user", "În curând", "Portofelul cu documentele tale (buletin, permis, autorizații) apare după ce Serviciile Oraș sunt active în acest build. Nu există încă nicio funcție aici.", W / 2f, 190, 230);
        btn(g, "fp-wl", "ÎNCEARCĂ DIN NOU", null, 70, 250, W - 140, 22, FUi.GHOST, true, mx, my, () -> {
            if (walletOpen()) return;
            toast = "Portofelul nu este încă disponibil.";
            toastOk = false;
            toastAt = System.currentTimeMillis();
        });
    }

    // ------------------------------------------------------------------ CHITANTA

    private void receipt(GuiGraphics g, int mx, int my) {
        JsonObject r = receipt;
        if (r == null) return;
        FTheme.panel(g, 14, 54, W - 28, 250, 14f, FTheme.BG2, FTheme.LINE);
        FUi.icon(g, "check", W / 2f, 80, 22, GREEN);
        tc(g, "Operațiune reușită", W / 2f, 108, 9f, FTheme.TEXT);
        tc(g, money(d(r, "amount")), W / 2f, 130, 14f, FTheme.TEXT);
        String[][] rows = {{"Tip", kindLabel(s(r, "kind"))}, {"De la", r.has("fromName") ? s(r, "fromName") : s(r, "other")}, {"Către", r.has("toName") ? s(r, "toName") : ""},
            {"Mesaj", s(r, "note")}, {"Dată", date((long) d(r, "ts"))}, {"Stare", s(r, "status")}, {"ID tranzacție", s(r, "id")}};
        float y = 150;
        for (String[] row : rows) {
            if (row[1].isEmpty()) continue;
            t(g, row[0], 24, y + 8, 6.4f, FTheme.MUTED);
            tr(g, FScreen.clip(row[1], 190, 6.6f, false), W - 24, y + 8, 6.6f, FTheme.TEXT);
            y += 17;
        }
        if (r.has("balanceAfter")) {
            t(g, "Sold după operațiune", 24, y + 8, 6.4f, FTheme.MUTED);
            tr(g, money(d(r, "balanceAfter")), W - 24, y + 8, 6.6f, FTheme.TEXT);
        }
        btn(g, "fp-rok", "ÎNCHIDE", null, 14, 312, W - 28, 24, FUi.PRIMARY, true, mx, my, () -> {
            back.clear();
            page = Page.HOME;
            FlowPayClient.call("refresh", null);
        });
    }

    // ------------------------------------------------------------------ PIN pad

    private void pinPad(GuiGraphics g, int mx, int my) {
        hit(0, 0, W, H, () -> {});
        FUi.scrim(g, 0, 0, W, H, 1f);
        float x = 40;
        float y = 90;
        float w = W - 80;
        FTheme.shadow(g, x, y, w, 250, 14f);
        FTheme.panel(g, x, y, w, 250, 14f, FTheme.PANEL, FTheme.LINE);
        tc(g, pinTitle, W / 2f, y + 22, 8.6f, FTheme.TEXT);
        for (int i = 0; i < 6; i++) {
            float dx = W / 2f - 45 + i * 18;
            Gfx.rrect(g, dx, y + 34, 10, 10, 5f, i < pinBuf.length() ? FTheme.accent : FTheme.alpha(0xFFFFFF, 24));
        }
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "OK"};
        float bw = (w - 40) / 3f;
        for (int i = 0; i < 12; i++) {
            float kx = x + 10 + (i % 3) * (bw + 10);
            float ky = y + 56 + (i / 3) * 34;
            final String k = keys[i];
            btn(g, "fp-k" + i, k, null, kx, ky, bw, 28, k.equals("OK") ? FUi.PRIMARY : FUi.GHOST, true, mx, my, () -> pinKey(k));
        }
        btn(g, "fp-pc", "ANULEAZĂ", null, x + 10, y + 56 + 4 * 34 - 2, w - 20, 16, FUi.GHOST, true, mx, my, () -> pinOpen = false);
    }

    private void pinKey(String k) {
        if (k.equals("<")) {
            if (pinBuf.length() > 0) pinBuf.setLength(pinBuf.length() - 1);
        } else if (k.equals("OK")) {
            if (pinBuf.length() >= 4) {
                String pin = pinBuf.toString();
                pinBuf.setLength(0);
                pinOpen = false;
                Consumer<String> d = pinDone;
                if (d != null) d.accept(pin);
            }
        } else if (pinBuf.length() < 6) {
            pinBuf.append(k);
        }
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (pinOpen) {
            if (c >= '0' && c <= '9') pinKey(String.valueOf(c));
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (pinOpen) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) pinKey("<");
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) pinKey("OK");
            else if (key == GLFW.GLFW_KEY_ESCAPE) pinOpen = false;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }
}
