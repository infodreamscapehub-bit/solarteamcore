package ro.solarstudios.flowcity.city;

import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FAdmin > Permise: CERERI (aproba / respinge cu motiv, nota examen practic), DOCUMENTE (suspenda / revoca / reactiveaza cu motiv),
 * TAXE (taxe, valabilitate, aprobare), VERIFICARE si JURNAL. Serverul re-verifica drepturile la fiecare operatie si scrie in jurnal.
 */
public final class CityAdminScreen extends FScreen {
    private static final int W = 640;
    private static final int H = 380;
    private static final String[] TABS = {"CERERI", "DOCUMENTE", "TAXE", "VERIFICARE", "JURNAL"};
    private static final SimpleDateFormat DT = new SimpleDateFormat("dd.MM HH:mm");

    private int tab;
    private int sel;
    private int scroll;
    private long lastPoll;
    private String pendTitle = "";
    private String pendText = "";

    public CityAdminScreen() {
        super("Permise", W, H);
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (now - lastPoll > 6000 && (tab == 0 || tab == 1 || tab == 4)) {
            lastPoll = now;
            CityClient.post("adm.get", null);
        }
    }

    private static JsonObject o(String k, String v) {
        JsonObject j = new JsonObject();
        j.addProperty(k, v);
        return j;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Permise și licențe", "Cereri, documente emise, taxe și verificare", mx, my);
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            x += chipAt(g, "ca-t" + i, TABS[i], x, 58, 18, tab == i, mx, my, () -> {
                tab = idx;
                sel = 0;
                scroll = 0;
            });
        }
        if (!CityState.admLoaded) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        switch (tab) {
            case 0: apps(g, mx, my); break;
            case 1: docs(g, mx, my); break;
            case 2: types(g, mx, my); break;
            case 3: verify(g, mx, my); break;
            default: audit(g); break;
        }
        if (!CityState.msg.isEmpty() && System.currentTimeMillis() - CityState.msgAt < 8000) {
            t(g, clip(CityState.msg, W - 40, 7.4f, true), 18, H - 6, 7.4f, CityState.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        drawModal(g, pendTitle, pendText, "Confirmă", "Anulează", true, mx, my);
    }

    private void confirm(String title, String text, Runnable run) {
        pendTitle = title;
        pendText = text;
        openModal(run);
    }

    // ------------------------------------------------------------------ CERERI

    private void apps(GuiGraphics g, int mx, int my) {
        List<CityState.App> as = CityState.admApps;
        if (as.isEmpty()) {
            FUi.empty(g, "flag", "Nicio cerere", "Cererile apar aici.", W / 2f, H / 2f, 300);
            return;
        }
        sel = Math.max(0, Math.min(sel, as.size() - 1));
        listApps(g, as, mx, my);
        CityState.App a = as.get(sel);
        float x = 300;
        float y = 90;
        float w = W - x - 18;
        FTheme.panel(g, x, y, w, H - y - 20, 10f, FTheme.BG2, FTheme.LINE);
        tx(g, a.typeName + " · " + CityUi.kindLabel(a.kind), x + 14, y + 20, 9.4f, FTheme.TEXT);
        t(g, "Solicitant: " + a.owner + "  ·  taxă " + CityUi.money(a.fee), x + 14, y + 33, 6.8f, FTheme.MUTED);
        pill(g, CityUi.stateLabel(a.state), x + 14, y + 40, CityUi.stateColor(a.state));
        t(g, "Test: " + (!a.theoryNeeded ? "nu se cere" : a.theoryDone ? "promovat " + a.theoryScore + "%" : a.theoryScore >= 0 ? "picat " + a.theoryScore + "%" : "nesusținut"), x + 14, y + 68, 6.8f, FTheme.MUTED);
        t(g, "Practic: " + (!a.practicalNeeded ? "nu se cere" : a.practicalDone ? "trecut" : "netrecut"), x + 14, y + 79, 6.8f, FTheme.MUTED);
        t(g, "Depusă: " + DocPainter.date(a.created), x + 14, y + 90, 6.8f, FTheme.MUTED);
        input(g, "ad-reason", "Motiv (obligatoriu la respingere)", x + 14, y + 104, w - 28, 22, 120, mx, my);
        final String id = a.id;
        final String reason = text("ad-reason").trim();
        float by = y + 138;
        if ("PENDING_APPROVAL".equals(a.state)) {
            btn(g, "ad-ok", "APROBĂ", null, x + 14, by, 100, 22, FUi.PRIMARY, true, mx, my, () -> confirm("Aprobi cererea?", a.owner + " primește " + a.typeName + ".", () -> decide(id, true, reason)));
            btn(g, "ad-no", "RESPINGE", null, x + 122, by, 100, 22, FUi.DANGER, !reason.isEmpty(), mx, my, () -> confirm("Respingi cererea?", "Se returnează parțial taxa. Motiv: " + reason, () -> decide(id, false, reason)));
        } else if ("PENDING_EXAM".equals(a.state)) {
            if (a.practicalNeeded && !a.practicalDone && (a.theoryDone || !a.theoryNeeded)) {
                btn(g, "ad-pp", "PRACTIC TRECUT", null, x + 14, by, 120, 22, FUi.PRIMARY, true, mx, my, () -> practical(id, true, reason));
                btn(g, "ad-pf", "PRACTIC PICAT", null, x + 142, by, 110, 22, FUi.DANGER, true, mx, my, () -> practical(id, false, reason));
            }
            btn(g, "ad-no2", "RESPINGE", null, x + 14, by + 28, 100, 22, FUi.DANGER, !reason.isEmpty(), mx, my, () -> confirm("Respingi cererea?", "Motiv: " + reason, () -> decide(id, false, reason)));
        } else if (!a.note.isEmpty()) {
            t(g, clip("Motiv: " + a.note, w - 28, 6.8f, true), x + 14, by + 12, 6.8f, FTheme.MUTED);
        }
    }

    private void listApps(GuiGraphics g, List<CityState.App> as, int mx, int my) {
        float lx = 18;
        float ly = 88;
        int rowH = 34;
        int vis = (H - 20 - (int) ly) / rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, as.size() - vis)));
        for (int i = scroll; i < Math.min(as.size(), scroll + vis); i++) {
            final int idx = i;
            CityState.App a = as.get(i);
            float y = ly + (i - scroll) * rowH;
            boolean on = i == sel;
            FTheme.panel(g, lx, y, 266, rowH - 4, 8f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            tx(g, clip(a.owner + " · " + a.typeName, 170, 7.2f, true), lx + 8, y + 12, 7.2f, FTheme.TEXT);
            t(g, CityUi.kindLabel(a.kind), lx + 8, y + 24, 6f, FTheme.MUTED);
            pill(g, CityUi.stateLabel(a.state), lx + 190, y + 8, CityUi.stateColor(a.state));
            hit((int) lx, (int) y, 266, rowH - 4, () -> sel = idx);
        }
        FUi.scrollbar(g, lx + 270, ly, vis * rowH, as.size() * rowH, vis * rowH, scroll * rowH);
    }

    private void decide(String id, boolean ok, String reason) {
        JsonObject j = o("app", id);
        j.addProperty("ok", ok);
        j.addProperty("reason", reason);
        CityClient.post("adm.decide", j);
        setText("ad-reason", "");
    }

    private void practical(String id, boolean pass, String reason) {
        JsonObject j = o("app", id);
        j.addProperty("pass", pass);
        j.addProperty("reason", reason);
        CityClient.post("adm.practical", j);
    }

    // ------------------------------------------------------------------ DOCUMENTE

    private void docs(GuiGraphics g, int mx, int my) {
        List<CityState.Doc> ds = CityState.admDocs;
        if (ds.isEmpty()) {
            FUi.empty(g, "layers", "Niciun document emis", "", W / 2f, H / 2f, 300);
            return;
        }
        sel = Math.max(0, Math.min(sel, ds.size() - 1));
        float lx = 18;
        float ly = 88;
        int rowH = 34;
        int vis = (H - 20 - (int) ly) / rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ds.size() - vis)));
        for (int i = scroll; i < Math.min(ds.size(), scroll + vis); i++) {
            final int idx = i;
            CityState.Doc d = ds.get(i);
            float y = ly + (i - scroll) * rowH;
            boolean on = i == sel;
            FTheme.panel(g, lx, y, 266, rowH - 4, 8f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            tx(g, clip(d.owner + " · " + d.name, 170, 7.2f, true), lx + 8, y + 12, 7.2f, FTheme.TEXT);
            t(g, d.id + "  " + d.serie, lx + 8, y + 24, 6f, FTheme.MUTED);
            Gfx.disc(g, lx + 252, y + 14, 4, CityState.statusColor(d.status));
            hit((int) lx, (int) y, 266, rowH - 4, () -> sel = idx);
        }
        FUi.scrollbar(g, lx + 270, ly, vis * rowH, ds.size() * rowH, vis * rowH, scroll * rowH);
        CityState.Doc d = ds.get(sel);
        float x = 300;
        float y = 88;
        float cw = W - x - 18;
        DocPainter.card(g, d, x, y, Math.min(cw, 250), false);
        float iy = y + DocPainter.height(Math.min(cw, 250)) + 14;
        input(g, "ad-reason", "Motiv (obligatoriu)", x, iy, cw, 22, 120, mx, my);
        final String id = d.id;
        final String reason = text("ad-reason").trim();
        boolean valid = CityState.valid(d);
        btn(g, "ad-sus", "SUSPENDĂ", null, x, iy + 30, 94, 22, FUi.SOFT, valid && !reason.isEmpty(), mx, my,
            () -> confirm("Suspenzi documentul?", d.name + " · " + d.owner + ". Motiv: " + reason, () -> lic(id, "suspend", reason)));
        btn(g, "ad-rev", "REVOCĂ", null, x + 100, iy + 30, 94, 22, FUi.DANGER, !"REVOKED".equals(d.status) && !reason.isEmpty(), mx, my,
            () -> confirm("Revoci documentul?", d.name + " · " + d.owner + ". Motiv: " + reason, () -> lic(id, "revoke", reason)));
        btn(g, "ad-rea", "REACTIVEAZĂ", null, x + 200, iy + 30, 104, 22, FUi.PRIMARY, "SUSPENDED".equals(d.status) || "REVOKED".equals(d.status), mx, my,
            () -> lic(id, "reinstate", reason));
    }

    private void lic(String id, String act, String reason) {
        JsonObject j = o("id", id);
        j.addProperty("act", act);
        j.addProperty("reason", reason);
        CityClient.post("adm.lic", j);
        setText("ad-reason", "");
    }

    // ------------------------------------------------------------------ TAXE

    private void types(GuiGraphics g, int mx, int my) {
        List<CityState.Type> ts = CityState.admTypes;
        float x = 18;
        float y = 88;
        t(g, "TIP", x + 6, y, 5.6f, FTheme.FAINT);
        t(g, "TAXĂ", x + 190, y, 5.6f, FTheme.FAINT);
        t(g, "REÎNNOIRE", x + 280, y, 5.6f, FTheme.FAINT);
        t(g, "DUPLICAT", x + 370, y, 5.6f, FTheme.FAINT);
        t(g, "ZILE", x + 460, y, 5.6f, FTheme.FAINT);
        t(g, "APROBARE", x + 530, y, 5.6f, FTheme.FAINT);
        for (int i = 0; i < ts.size(); i++) {
            final CityState.Type t0 = ts.get(i);
            float ry = y + 8 + i * 40;
            FTheme.panel(g, x, ry, W - 36, 36, 8f, FTheme.BG2, FTheme.LINE);
            tx(g, clip(t0.name, 170, 7.6f, true), x + 8, ry + 22, 7.6f, FTheme.TEXT);
            if (!t0.canEdit) {
                t(g, "doar citire", x + 190, ry + 22, 6.4f, FTheme.FAINT);
                continue;
            }
            stepper(g, "ty-f" + i, x + 170, ry + 8, FScreen.num(t0.fee), 34, () -> def(t0, -50, 0, 0, 0, false), () -> def(t0, 50, 0, 0, 0, false), mx, my);
            stepper(g, "ty-r" + i, x + 262, ry + 8, FScreen.num(t0.renewFee), 34, () -> def(t0, 0, -50, 0, 0, false), () -> def(t0, 0, 50, 0, 0, false), mx, my);
            stepper(g, "ty-d" + i, x + 352, ry + 8, FScreen.num(t0.dupFee), 34, () -> def(t0, 0, 0, -25, 0, false), () -> def(t0, 0, 0, 25, 0, false), mx, my);
            stepper(g, "ty-v" + i, x + 442, ry + 8, String.valueOf(t0.validDays), 26, () -> def(t0, 0, 0, 0, -5, false), () -> def(t0, 0, 0, 0, 5, false), mx, my);
            FUi.toggle(g, "ty-a" + i, x + 530, ry + 9, t0.manual, mx, my);
            hit((int) x + 528, (int) ry + 6, 40, 24, () -> def(t0, 0, 0, 0, 0, true));
            t(g, t0.manual ? "manual" : "auto", x + 566, ry + 21, 6.2f, FTheme.MUTED);
        }
    }

    private float stepper(GuiGraphics g, String id, float x, float y, String value, float vw, Runnable minus, Runnable plus, int mx, int my) {
        btn(g, id + "m", "-", null, x, y, 17, 17, FUi.SOFT, true, mx, my, minus);
        tc(g, value, x + 17 + vw / 2f, y + 12.6f, 7.4f, FTheme.TEXT);
        btn(g, id + "p", "+", null, x + 17 + vw, y, 17, 17, FUi.SOFT, true, mx, my, plus);
        return 34 + vw;
    }

    private void def(CityState.Type t0, double df, double dr, double dd, int dv, boolean flip) {
        JsonObject j = o("id", t0.id);
        j.addProperty("fee", Math.max(0, t0.fee + df));
        j.addProperty("renewFee", Math.max(0, t0.renewFee + dr));
        j.addProperty("duplicateFee", Math.max(0, t0.dupFee + dd));
        j.addProperty("validDays", Math.max(1, t0.validDays + dv));
        j.addProperty("approval", (flip ? !t0.manual : t0.manual) ? "MANUAL" : "AUTO");
        CityClient.post("adm.def", j);
    }

    // ------------------------------------------------------------------ VERIFICARE + JURNAL

    private void verify(GuiGraphics g, int mx, int my) {
        FUi.empty(g, "search", "Verificare documente", "Caută după ID, serie sau nume. Fiecare căutare intră în jurnal.", W / 2f, H / 2f - 20, 360);
        btn(g, "ca-vopen", "DESCHIDE VERIFICAREA", null, W / 2f - 85, H / 2f + 30, 170, 24, FUi.PRIMARY, true, mx, my, CityClient::openVerify);
    }

    private void audit(GuiGraphics g) {
        List<CityState.Audit> as = CityState.admAudit;
        if (as.isEmpty()) {
            FUi.empty(g, "clock", "Jurnal gol", "", W / 2f, H / 2f, 300);
            return;
        }
        float y = 88;
        int rowH = 22;
        int vis = (H - 20 - (int) y) / rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, as.size() - vis)));
        for (int i = scroll; i < Math.min(as.size(), scroll + vis); i++) {
            CityState.Audit a = as.get(i);
            float ry = y + (i - scroll) * rowH;
            t(g, DT.format(new Date(a.at)), 22, ry + 12, 6.2f, FTheme.FAINT);
            t(g, clip(a.by, 90, 6.8f, true), 86, ry + 12, 6.8f, FTheme.TEXT);
            t(g, clip(a.action, 110, 6.8f, true), 180, ry + 12, 6.8f, FTheme.WARN);
            t(g, clip(a.target, 70, 6.4f, true), 296, ry + 12, 6.4f, FTheme.MUTED);
            t(g, clip(a.reason, W - 400, 6.4f, true), 370, ry + 12, 6.4f, FTheme.MUTED);
        }
        FUi.scrollbar(g, W - 14, y, vis * rowH, as.size() * rowH, vis * rowH, scroll * rowH);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta) * (tab == 4 ? 2 : 1);
        return true;
    }
}
