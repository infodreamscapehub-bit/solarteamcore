package ro.solarstudios.flowcity.payday;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FAdmin > PayDay (Primaria FlowCity). Patru file: AUTOMAT (stare, prag de jucatori, trepte), MANUAL (tinta + suma + motiv, cu
 * previzualizare si confirmare), LIMITE (siguranta pentru platile manuale) si JURNAL. Clientul doar cere: serverul valideaza
 * permisiunea, tinta, suma si limitele, si el vireaza banii.
 */
public final class PaydayAdminScreen extends FScreen {
    private static final int W = 580;
    private static final int H = 340;
    private static final String[] TABS = {"AUTOMAT", "MANUAL", "LIMITE", "JURNAL"};
    private static final String[] KINDS = {"ALL", "GROUP", "PLAYER"};
    private static final String[] KIND_L = {"TOȚI ONLINE", "GRUP", "JUCĂTOR"};

    private int tab;
    private int tierScroll;
    private int groupScroll;
    private int logScroll;
    private int kind;
    private boolean normal;
    private String group = "";
    private long lastPoll;

    PaydayAdminScreen() {
        super("PayDay", W, H);
        setText("pd-amt", "500");
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if ((tab == 0 || tab == 3) && now - lastPoll > 5000) {
            lastPoll = now;
            PaydayClient.adminSend("adm.get", null);
        }
    }

    private static void act(String action, String k, int delta) {
        JsonObject o = new JsonObject();
        o.addProperty("key", k);
        o.addProperty("delta", delta);
        PaydayClient.adminSend(action, o);
    }

    private static void tierAct(String key, int i, String f, int delta) {
        JsonObject o = new JsonObject();
        o.addProperty("key", key);
        o.addProperty("i", i);
        o.addProperty("f", f);
        o.addProperty("delta", delta);
        PaydayClient.adminSend("adm.cfg", o);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "PAYDAY · PRIMĂRIA FLOWCITY", "Salarii automate pe praguri de jucători și plăți manuale. Totul se validează pe server.", mx, my);
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            x += chipAt(g, "pd-t" + i, TABS[i], x, 58, 17, tab == i, mx, my, () -> {
                tab = k;
                blur();
            });
        }
        if (!PaydayState.loaded) {
            FUi.loading(g, W / 2f, H / 2f + 20, System.currentTimeMillis() / 1000f, FTheme.accent);
            return;
        }
        switch (tab) {
            case 0: auto(g, mx, my); break;
            case 1: manual(g, mx, my); break;
            case 2: limits(g, mx, my); break;
            default: journal(g, mx, my); break;
        }
        if (!PaydayState.msg.isEmpty() && System.currentTimeMillis() - PaydayState.msgAt < 9000) {
            t(g, clip(PaydayState.msg, W - 40, 7.4f, true), 18, H - 6, 7.4f, PaydayState.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        drawModal(g, "Trimiți PayDay?", modalText(), "Trimite", "Anulează", false, mx, my);
    }

    // ------------------------------------------------------------------ AUTOMAT

    private void auto(GuiGraphics g, int mx, int my) {
        // stare
        float x = 18;
        float y = 84;
        FTheme.panel(g, x - 4, y - 4, 262, 96, 10f, FTheme.BG2, FTheme.LINE);
        tx(g, "PAYDAY AUTOMAT", x + 6, y + 12, 8.6f, FTheme.TEXT);
        String st = !PaydayState.autoOn ? "OPRIT" : (PaydayState.ready ? "ACTIV · următoarea rundă peste " + PaydayState.left + " min"
            : "ÎN AȘTEPTARE · prag neatins");
        t(g, st, x + 6, y + 24, 6.6f, !PaydayState.autoOn ? FTheme.FAINT : (PaydayState.ready ? FTheme.OK : FTheme.WARN));
        FUi.toggle(g, "pd-en", x + 214, y + 2, PaydayState.autoOn, mx, my);
        hit((int) x + 212, (int) y, 40, 22, () -> PaydayClient.adminSend("adm.auto", op("toggle")));
        float frac = PaydayState.minPlayers <= 0 ? 1f : Math.min(1f, PaydayState.active / (float) PaydayState.minPlayers);
        FUi.progress(g, "JUCĂTORI ACTIVI (AFK nu se numără)", PaydayState.active + " / " + PaydayState.minPlayers, x + 6, y + 40, 240, frac,
            PaydayState.ready ? FTheme.OK : FTheme.WARN);
        t(g, clip("Treapta acum: " + PaydayState.tierText, 244, 6.8f, true), x + 6, y + 64, 6.8f, FTheme.MUTED);
        btn(g, "pd-run", "RULEAZĂ ACUM", null, x + 6, y + 70, 110, 17, FUi.PRIMARY, true, mx, my, () -> PaydayClient.adminSend("adm.auto", op("run")));
        t(g, PaydayState.online + " online", x + 214, y + 82, 6.2f, FTheme.FAINT);

        // reglaje
        float ry = 190;
        FTheme.panel(g, x - 4, ry - 4, 262, 140, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "REGLAJE", x + 6, ry + 8, 5.8f, FTheme.FAINT);
        row(g, "pd-min", "Prag jucători activi", String.valueOf(PaydayState.minPlayers), x, ry + 14, "min", 1, mx, my);
        row(g, "pd-int", "Interval rundă (min)", String.valueOf(PaydayState.interval), x, ry + 38, "interval", 5, mx, my);
        row(g, "pd-rty", "Reîncercare dacă sare (min)", String.valueOf(PaydayState.retry), x, ry + 62, "retry", 1, mx, my);
        row(g, "pd-act", "Timp activ necesar (min)", String.valueOf(PaydayState.needActive), x, ry + 86, "active", 5, mx, my);
        t(g, "Sub prag, runda se sare (log în consolă + jurnal).", x + 6, ry + 124, 6f, FTheme.FAINT);

        tiers(g, mx, my);
    }

    private static JsonObject op(String o) {
        JsonObject j = new JsonObject();
        j.addProperty("op", o);
        return j;
    }

    private void row(GuiGraphics g, String id, String label, String value, float x, float y, String key, int step, int mx, int my) {
        t(g, label, x + 6, y + 12, 7f, FTheme.TEXT);
        stepper(g, id, x + 168, y, value, 36, () -> act("adm.cfg", key, -step), () -> act("adm.cfg", key, step), mx, my);
    }

    /** [-] valoare [+] ; intoarce latimea totala. */
    private float stepper(GuiGraphics g, String id, float x, float y, String value, float vw, Runnable minus, Runnable plus, int mx, int my) {
        btn(g, id + "m", "-", null, x, y + 2, 15, 15, FUi.SOFT, true, mx, my, minus);
        tc(g, value, x + 15 + vw / 2f, y + 13.4f, 7.6f, FTheme.TEXT);
        btn(g, id + "p", "+", null, x + 15 + vw, y + 2, 15, 15, FUi.SOFT, true, mx, my, plus);
        return 30 + vw;
    }

    private void tiers(GuiGraphics g, int mx, int my) {
        float x = 296;
        float top = 80;
        float w = W - x - 18;
        FTheme.panel(g, x - 6, top, w + 12, H - top - 12, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "TREPTE (după jucători activi)", x + 4, top + 14, 5.8f, FTheme.FAINT);
        btn(g, "pd-tadd", "+ TREAPTĂ", null, x + w - 78, top + 5, 76, 15, FUi.SOFT, PaydayState.tiers.size() < 12, mx, my, () -> tierAct("tier.add", -1, "", 0));
        float hy = top + 30;
        t(g, "JUCĂTORI ≥", x + 4, hy, 5.4f, FTheme.FAINT);
        t(g, "MULTIPLICATOR", x + 86, hy, 5.4f, FTheme.FAINT);
        t(g, "+ LEI", x + 170, hy, 5.4f, FTheme.FAINT);
        int rowH = 25;
        float ly = top + 36;
        int vis = (int) ((H - 12 - ly - 6) / rowH);
        tierScroll = Math.max(0, Math.min(tierScroll, Math.max(0, PaydayState.tiers.size() - vis)));
        int cur = 0;
        for (PaydayState.Tier t : PaydayState.tiers) if (t.min <= PaydayState.active) cur = t.min;
        for (int i = tierScroll; i < Math.min(PaydayState.tiers.size(), tierScroll + vis); i++) {
            final int idx = i;
            PaydayState.Tier t = PaydayState.tiers.get(i);
            float y = ly + (i - tierScroll) * rowH;
            if (t.min == cur && t.min > 0) Gfx.rrect(g, x - 2, y - 1, w + 4, rowH - 2, 6, FTheme.alpha(FTheme.accent, 38));
            stepper(g, "pd-p" + i, x + 2, y + 1, String.valueOf(t.min), 24, () -> tierAct("tier", idx, "players", -1), () -> tierAct("tier", idx, "players", 1), mx, my);
            stepper(g, "pd-m" + i, x + 84, y + 1, t.mult, 30, () -> tierAct("tier", idx, "mult", -5), () -> tierAct("tier", idx, "mult", 5), mx, my);
            stepper(g, "pd-f" + i, x + 168, y + 1, String.valueOf(t.flat), 26, () -> tierAct("tier", idx, "flat", -10), () -> tierAct("tier", idx, "flat", 10), mx, my);
            iconBtn(g, "pd-d" + i, "trash", x + w - 18, y + 3, 15, false, mx, my, () -> tierAct("tier.del", idx, "", 0));
            if (!t.label.isEmpty()) t(g, clip(t.label, 120, 5.6f, true), x + 6, y + rowH - 3, 5.6f, FTheme.FAINT);
        }
        FUi.scrollbar(g, x + w + 2, ly, vis * rowH, PaydayState.tiers.size() * rowH, vis * rowH, tierScroll * rowH);
    }

    // ------------------------------------------------------------------ MANUAL

    private String amountText() {
        String d = text("pd-amt").replaceAll("[^0-9]", "");
        return d.length() > 9 ? d.substring(0, 9) : d;
    }

    private String targetText() {
        if (kind == 1) return group;
        if (kind == 2) return text("pd-name").trim();
        return "";
    }

    /** Cheia formularului: previzualizarea e valida doar pentru exact aceste valori. */
    private String formKey() {
        return KINDS[kind] + "|" + targetText().toLowerCase() + "|" + (normal ? "normal" : "fixed") + "|" + (normal ? "" : amountText());
    }

    private JsonObject payload(boolean send) {
        JsonObject o = new JsonObject();
        o.addProperty("kind", KINDS[kind]);
        o.addProperty("target", targetText());
        o.addProperty("mode", normal ? "normal" : "fixed");
        long a = 0;
        try {
            a = amountText().isEmpty() ? 0 : Long.parseLong(amountText());
        } catch (NumberFormatException ignored) {
            a = 0;
        }
        o.addProperty("amount", a);
        o.addProperty("reason", text("pd-reason"));
        if (send) o.addProperty("expect", PaydayState.pTotal);
        return o;
    }

    private String modalText() {
        return PaydayState.pCount + " jucători vor primi în total " + FScreen.num(PaydayState.pTotal) + " lei (net), de la Primăria FlowCity. Acțiunea nu se poate anula.";
    }

    private void manual(GuiGraphics g, int mx, int my) {
        float x = 18;
        float y = 88;
        t(g, "ȚINTĂ", x, y, 5.8f, FTheme.FAINT);
        float cx = x;
        for (int i = 0; i < KIND_L.length; i++) {
            final int k = i;
            cx += chipAt(g, "pd-k" + i, KIND_L[i], cx, y + 4, 16, kind == i, mx, my, () -> {
                kind = k;
                blur();
            });
        }
        y += 30;
        if (kind == 1) {
            t(g, group.isEmpty() ? "Alege un grup din lista din dreapta." : "Grup ales: " + group, x, y + 10, 7.2f, group.isEmpty() ? FTheme.WARN : FTheme.TEXT);
        } else if (kind == 2) {
            input(g, "pd-name", "Nume jucător (trebuie să fie online)", x, y, 280, 18, 16, mx, my);
        } else {
            t(g, "Toți jucătorii conectați acum (" + PaydayState.online + ").", x, y + 10, 7.2f, FTheme.MUTED);
        }
        y += 30;
        t(g, "SUMĂ", x, y, 5.8f, FTheme.FAINT);
        cx = x;
        cx += chipAt(g, "pd-fx", "SUMĂ FIXĂ", cx, y + 4, 16, !normal, mx, my, () -> normal = false);
        chipAt(g, "pd-nm", "SALARIUL NORMAL", cx, y + 4, 16, normal, mx, my, () -> normal = true);
        y += 28;
        if (!normal) {
            input(g, "pd-amt", "Suma în lei, pentru fiecare", x, y, 180, 18, 9, mx, my);
            float qx = x + 188;
            int[] q = {100, 500, 1000, 5000};
            for (int i = 0; i < q.length; i++) {
                final int v = q[i];
                qx += chipAt(g, "pd-q" + i, String.valueOf(v), qx, y + 1, 16, false, mx, my, () -> setText("pd-amt", String.valueOf(v))) - 2;
            }
        } else {
            t(g, "Fiecare primește salariul lui obișnuit (grup / grad / job), fără treaptă.", x, y + 12, 7f, FTheme.MUTED);
        }
        y += 30;
        t(g, "MOTIV (opțional, apare în mesaj)", x, y, 5.8f, FTheme.FAINT);
        input(g, "pd-reason", "ex. Bonus de Crăciun", x, y + 4, 280, 18, 60, mx, my);
        y += 34;
        boolean formOk = kind == 0 || (kind == 1 && !group.isEmpty()) || (kind == 2 && !text("pd-name").trim().isEmpty());
        boolean amtOk = normal || !amountText().isEmpty();
        btn(g, "pd-prev", "PREVIZUALIZEAZĂ", "eye", x, y, 136, 20, FUi.SOFT, formOk && amtOk, mx, my, () -> {
            PaydayState.pendingKey = formKey();
            PaydayState.previewOk = false;
            PaydayClient.adminSend("adm.preview", payload(false));
        });
        boolean can = PaydayState.previewOk && PaydayState.previewKey.equals(formKey()) && formOk && amtOk;
        btn(g, "pd-send", "TRIMITE", "send", x + 144, y, 136, 20, FUi.PRIMARY, can, mx, my, () -> openModal(() -> PaydayClient.adminSend("adm.send", payload(true))));

        // dreapta: previzualizare + lista de grupuri
        float rx = 322;
        float rw = W - rx - 18;
        FTheme.panel(g, rx - 6, 80, rw + 12, 104, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "PREVIZUALIZARE", rx + 4, 94, 5.8f, FTheme.FAINT);
        boolean valid = PaydayState.previewOk && PaydayState.previewKey.equals(formKey());
        if (!valid) {
            t(g, "Apasă PREVIZUALIZEAZĂ ca să vezi", rx + 4, 118, 7f, FTheme.MUTED);
            t(g, "cine primește și cât, înainte de trimitere.", rx + 4, 129, 7f, FTheme.MUTED);
        } else {
            tx(g, PaydayState.pCount + " jucători", rx + 4, 118, 11f, FTheme.TEXT);
            t(g, "Total net: " + FScreen.num(PaydayState.pTotal) + " lei · max " + FScreen.num(PaydayState.pMax) + " / jucător", rx + 4, 131, 6.6f, FTheme.MUTED);
            String names = String.join(", ", PaydayState.pNames) + (PaydayState.pCount > PaydayState.pNames.size() ? "…" : "");
            t(g, clip(names, rw - 8, 6.4f, true), rx + 4, 146, 6.4f, FTheme.FAINT);
            t(g, "Limite: " + FScreen.num(PaydayState.maxPer) + " / jucător · " + FScreen.num(PaydayState.maxTotal) + " total", rx + 4, 172, 6f, FTheme.FAINT);
        }
        if (kind == 1) groupList(g, rx, rw, mx, my);
    }

    private void groupList(GuiGraphics g, float rx, float rw, int mx, int my) {
        float top = 192;
        FTheme.panel(g, rx - 6, top, rw + 12, H - top - 12, 10f, FTheme.BG2, FTheme.LINE);
        int rowH = 15;
        int vis = (int) ((H - 12 - top - 10) / rowH);
        groupScroll = Math.max(0, Math.min(groupScroll, Math.max(0, PaydayState.groups.size() - vis)));
        float y = top + 6;
        for (int i = groupScroll; i < Math.min(PaydayState.groups.size(), groupScroll + vis); i++) {
            PaydayState.Group gr = PaydayState.groups.get(i);
            boolean on = gr.key.equals(group);
            if (on) Gfx.rrect(g, rx - 2, y, rw + 4, rowH - 1, 5, FTheme.alpha(FTheme.accent, 46));
            else if (FUi.in(mx, my, rx - 2, y, rw + 4, rowH - 1)) Gfx.rrect(g, rx - 2, y, rw + 4, rowH - 1, 5, FTheme.alpha(0xFFFFFF, 12));
            t(g, gr.key, rx + 4, y + 10, 6.8f, on ? FTheme.TEXT : FTheme.MUTED);
            tr(g, FScreen.num(gr.salary) + " lei", rx + rw - 6, y + 10, 6.4f, FTheme.FAINT);
            final String k = gr.key;
            hit((int) rx - 2, (int) y, (int) rw + 4, rowH - 1, () -> group = k);
            y += rowH;
        }
        FUi.scrollbar(g, rx + rw + 2, top + 6, vis * rowH, PaydayState.groups.size() * rowH, vis * rowH, groupScroll * rowH);
    }

    // ------------------------------------------------------------------ LIMITE

    private void limits(GuiGraphics g, int mx, int my) {
        float x = 18;
        float y = 92;
        tx(g, "LIMITE DE SIGURANȚĂ · PLĂȚI MANUALE", x, y, 9f, FTheme.TEXT);
        t(g, "Serverul refuză orice plată manuală peste aceste limite. 0 = fără limită.", x, y + 11, 6.4f, FTheme.MUTED);
        y += 30;
        FTheme.panel(g, x - 4, y - 4, 360, 74, 10f, FTheme.BG2, FTheme.LINE);
        t(g, "Maxim pe jucător (lei, brut)", x + 6, y + 12, 7f, FTheme.TEXT);
        stepper(g, "pd-lp", x + 200, y, FScreen.num(PaydayState.maxPer), 70, () -> act("adm.cfg", "maxPer", -500), () -> act("adm.cfg", "maxPer", 500), mx, my);
        t(g, "Maxim pe o plată (lei, net, toți)", x + 6, y + 40, 7f, FTheme.TEXT);
        stepper(g, "pd-lt", x + 200, y + 28, FScreen.num(PaydayState.maxTotal), 70, () -> act("adm.cfg", "maxTotal", -10000), () -> act("adm.cfg", "maxTotal", 10000), mx, my);
        t(g, "Rămân active: permisiunea flowcity.payday.admin, previzualizare obligatorie, confirmare și o pauză între plăți.", x, y + 92, 6.2f, FTheme.FAINT);
    }

    // ------------------------------------------------------------------ JURNAL

    private void journal(GuiGraphics g, int mx, int my) {
        float top = 84;
        int rowH = 17;
        int vis = (int) ((H - 12 - top) / rowH);
        logScroll = Math.max(0, Math.min(logScroll, Math.max(0, PaydayState.log.size() - vis)));
        FTheme.panel(g, 14, top - 4, W - 28, H - 12 - top + 4, 10f, FTheme.BG2, FTheme.LINE);
        if (PaydayState.log.isEmpty()) {
            FUi.empty(g, "list", "Nicio plată încă", "Aici apar rundele automate, sărite și plățile manuale.", W / 2f, top + 70, 280);
            return;
        }
        float y = top;
        for (int i = logScroll; i < Math.min(PaydayState.log.size(), logScroll + vis); i++) {
            PaydayState.Entry e = PaydayState.log.get(i);
            t(g, Ui.time(e.ts), 24, y + 11, 6.4f, FTheme.FAINT);
            int col = "SKIP".equals(e.type) ? FTheme.WARN : ("MANUAL".equals(e.type) ? FTheme.accent : ("CONFIG".equals(e.type) ? FTheme.FAINT : FTheme.OK));
            Gfx.rrect(g, 84, y + 3, 44, 11, 5, FTheme.alpha(col, 50));
            tc(g, e.type, 106, y + 11.2f, 5.8f, col);
            t(g, clip(e.by, 64, 6.8f, true), 136, y + 11, 6.8f, FTheme.MUTED);
            t(g, clip(e.target, 78, 6.6f, true), 204, y + 11, 6.6f, FTheme.TEXT);
            String amt = "SKIP".equals(e.type) || "CONFIG".equals(e.type) ? "" : e.n + " × · " + FScreen.num(e.total) + " lei";
            t(g, amt, 286, y + 11, 6.6f, FTheme.OK);
            tr(g, clip(e.note, 150, 6.2f, true), W - 30, y + 11, 6.2f, FTheme.FAINT);
            y += rowH;
        }
        FUi.scrollbar(g, W - 20, top, vis * rowH, PaydayState.log.size() * rowH, vis * rowH, logScroll * rowH);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int d = (int) Math.signum(delta);
        if (tab == 0 && mx > ox + 290 * sc) tierScroll -= d;
        else if (tab == 1 && mx > ox + 316 * sc) groupScroll -= d;
        else if (tab == 3) logScroll -= d * 2;
        return true;
    }
}
