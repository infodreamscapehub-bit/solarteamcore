package ro.solarstudios.flowcity.city;

import java.util.List;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Terminalul Serviciilor Primariei: SERVICII (cerere noua, reinnoire, duplicat, taxa, cerinte) si CERERILE MELE (examene, traseu, stare).
 * Clientul doar cere; serverul valideaza cerintele, taxa (atomic) si toate starile.
 */
public final class CityScreen extends FScreen {
    private static final int W = 600;
    private static final int H = 360;

    private int tab;
    private int sel;
    private int scroll;
    private int appScroll;
    private boolean card;
    private String pendKind = "NEW";
    private String pendText = "";
    private String pendTitle = "";
    private long lastPoll;

    public CityScreen() {
        super("Servicii", W, H);
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (now - lastPoll > 4000) {
            lastPoll = now;
            CityClient.post("wallet.get", null);
        }
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Servicii Primărie", "Permise, autorizații și licențe", mx, my);
        balance(g, card ? "CARD" : "CASH", card ? CityState.bank : CityState.cash, W - 44, 16);
        float x = 18;
        x += chipAt(g, "ct-t0", "SERVICII", x, 58, 18, tab == 0, mx, my, () -> tab = 0);
        chipAt(g, "ct-t1", "CERERILE MELE" + (CityState.apps.isEmpty() ? "" : " (" + openCount() + ")"), x, 58, 18, tab == 1, mx, my, () -> tab = 1);
        if (!CityState.loaded) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
        } else if (tab == 0) {
            services(g, mx, my);
        } else {
            requests(g, mx, my);
        }
        if (!CityState.msg.isEmpty() && System.currentTimeMillis() - CityState.msgAt < 8000) {
            t(g, clip(CityState.msg, W - 40, 7.4f, true), 18, H - 8, 7.4f, CityState.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        drawModal(g, pendTitle, pendText, "Confirmă", "Anulează", false, mx, my);
    }

    private int openCount() {
        int n = 0;
        for (CityState.App a : CityState.apps) if ("PENDING_EXAM".equals(a.state) || "PENDING_APPROVAL".equals(a.state)) n++;
        return n;
    }

    // ------------------------------------------------------------------ SERVICII

    private void services(GuiGraphics g, int mx, int my) {
        List<CityState.Type> ts = CityState.types;
        if (ts.isEmpty()) {
            FUi.empty(g, "layers", "Niciun serviciu configurat", "Administratorul le setează în cityservices.yml", W / 2f, H / 2f, 300);
            return;
        }
        sel = Math.max(0, Math.min(sel, ts.size() - 1));
        float lx = 18;
        float ly = 86;
        float lw = 220;
        int rowH = 44;
        int vis = (H - 20 - (int) ly) / rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ts.size() - vis)));
        for (int i = scroll; i < Math.min(ts.size(), scroll + vis); i++) {
            final int idx = i;
            CityState.Type t = ts.get(i);
            float y = ly + (i - scroll) * rowH;
            boolean on = i == sel;
            FTheme.panel(g, lx, y, lw, rowH - 4, 8f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            int c = CityState.theme(t.theme);
            Gfx.rrect(g, lx + 6, y + 6, 30, 30, 8f, FTheme.alpha(c, 70));
            DocPainter.glyph(g, t.id, lx + 21, y + 20, 22, Gfx.mixArgb(c, 0xFFFFFFFF, 0.6f));
            tx(g, clip(t.name, lw - 52, 7.8f, true), lx + 44, y + 17, 7.8f, FTheme.TEXT);
            CityState.Doc d = CityState.docOfType(t.id);
            if (d != null) pill(g, CityState.statusLabel(d.status), lx + 44, y + 22, CityState.statusColor(d.status));
            else if (CityState.openApp(t.id) != null) pill(g, "CERERE DEPUSĂ", lx + 44, y + 22, 0xFF38BDF8);
            else t(g, CityUi.money(t.fee), lx + 44, y + 32, 6.6f, FTheme.MUTED);
            hit((int) lx, (int) y, (int) lw, rowH - 4, () -> sel = idx);
        }
        FUi.scrollbar(g, lx + lw + 4, ly, vis * rowH, ts.size() * rowH, vis * rowH, scroll * rowH);
        detail(g, ts.get(sel), mx, my);
    }

    private void detail(GuiGraphics g, CityState.Type t, int mx, int my) {
        float x = 256;
        float y = 80;
        float w = W - x - 18;
        float h = H - y - 22;
        FTheme.panel(g, x, y, w, h, 10f, FTheme.BG2, FTheme.LINE);
        tx(g, t.name, x + 14, y + 22, 11f, FTheme.TEXT);
        t(g, t.issuer, x + 14, y + 34, 6.6f, FTheme.MUTED);
        float ty = y + 48;
        for (String ln : CityUi.wrap(t.desc, w - 28, 7f, 2)) {
            t(g, ln, x + 14, ty, 7f, FTheme.MUTED);
            ty += 10;
        }
        // pasii procesului
        float sy = y + 76;
        t(g, "CUM DECURGE", x + 14, sy, 5.6f, FTheme.FAINT);
        String[] steps = {"Taxă", t.theoryQ > 0 ? "Test teoretic (" + t.passPct + "%)" : null, t.practical ? "Examen practic" : null, t.manual ? "Aprobare funcționar" : "Eliberare automată"};
        float sx = x + 14;
        int n = 1;
        for (String s : steps) {
            if (s == null) continue;
            float pw = Gfx.width(s, 6.4f, true) + 24f;
            if (sx + pw > x + w - 10) {
                sx = x + 14;
                sy += 18;
            }
            Gfx.rrect(g, sx, sy + 5, pw, 14, 7f, FTheme.PANEL);
            Gfx.disc(g, sx + 9, sy + 12, 4.5f, FTheme.accent);
            tc(g, String.valueOf(n++), sx + 9, sy + 14.2f, 5.6f, 0xFFFFFFFF);
            t(g, s, sx + 17, sy + 14.4f, 6.4f, FTheme.TEXT);
            sx += pw + 5;
        }
        float iy = sy + 32;
        t(g, "TAXĂ " + CityUi.money(t.fee) + "  ·  REÎNNOIRE " + CityUi.money(t.renewFee) + "  ·  DUPLICAT " + CityUi.money(t.dupFee), x + 14, iy, 6.4f, FTheme.MUTED);
        t(g, "Valabil " + t.validDays + " zile  ·  reînnoire în ultimele " + t.renewWindow + " zile", x + 14, iy + 11, 6.4f, FTheme.MUTED);
        if (!t.requires.isEmpty()) {
            StringBuilder b = new StringBuilder("NECESAR: ");
            for (int i = 0; i < t.requires.size(); i++) b.append(i > 0 ? ", " : "").append(t.requires.get(i));
            t(g, clip(b.toString(), w - 28, 6.4f, true), x + 14, iy + 22, 6.4f, t.missing.isEmpty() ? FTheme.MUTED : FTheme.DANGER);
            if (!t.missing.isEmpty()) t(g, "Îți lipsește: " + String.join(", ", t.missing), x + 14, iy + 32, 6.4f, FTheme.DANGER);
        }
        // plata
        float by = y + h - 66;
        t(g, "PLATĂ", x + 14, by, 5.6f, FTheme.FAINT);
        chipAt(g, "ct-cash", "CASH", x + 14, by + 5, 16, !card, mx, my, () -> card = false);
        float cw = FUi.chipWidth("CARD", 16, false);
        if (CityState.card) chipAt(g, "ct-card", "CARD", x + 14 + FUi.chipWidth("CASH", 16, false) + 5, by + 5, 16, card, mx, my, () -> card = true);
        else {
            t(g, "Card indisponibil (nu ai card bancar)", x + 14 + FUi.chipWidth("CASH", 16, false) + 14, by + 16, 6.2f, FTheme.FAINT);
            card = false;
        }
        // actiuni
        CityState.Doc d = CityState.docOfType(t.id);
        CityState.App open = CityState.openApp(t.id);
        float ay = y + h - 34;
        String st = d == null ? "" : d.status;
        boolean blocked = "REVOKED".equals(st) || "SUSPENDED".equals(st);
        boolean valid = d != null && CityState.valid(d);
        boolean expired = d != null && "EXPIRED".equals(st);
        boolean missing = !t.missing.isEmpty();
        if (open != null) {
            t(g, "Ai deja o cerere deschisă. Continuă în CERERILE MELE.", x + 14, ay + 14, 7f, FTheme.WARN);
            return;
        }
        if (blocked) {
            t(g, "Documentul e " + CityState.statusLabel(st).toLowerCase() + ". Discută cu un funcționar.", x + 14, ay + 14, 7f, FTheme.DANGER);
            return;
        }
        float bx = x + 14;
        if (!valid && !expired) {
            btn(g, "ct-new", "SOLICITĂ · " + CityUi.money(t.fee), null, bx, ay, 150, 22, FUi.PRIMARY, !missing, mx, my, () -> ask(t, "NEW", t.fee));
            bx += 158;
        }
        if (expired) {
            btn(g, "ct-ren", "REÎNNOIEȘTE · " + CityUi.money(t.renewFee), null, bx, ay, 160, 22, FUi.PRIMARY, !missing, mx, my, () -> ask(t, "RENEW", t.renewFee));
            bx += 168;
            btn(g, "ct-new2", "CERERE NOUĂ · " + CityUi.money(t.fee), null, bx, ay, 150, 22, FUi.SOFT, !missing, mx, my, () -> ask(t, "NEW", t.fee));
            bx += 158;
        }
        if (valid) {
            boolean can = d.daysLeft <= t.renewWindow;
            btn(g, "ct-ren", "REÎNNOIEȘTE · " + CityUi.money(t.renewFee), null, bx, ay, 160, 22, FUi.PRIMARY, can, mx, my, () -> ask(t, "RENEW", t.renewFee));
            bx += 168;
            btn(g, "ct-dup", "DUPLICAT · " + CityUi.money(t.dupFee), null, bx, ay, 130, 22, FUi.SOFT, true, mx, my, () -> ask(t, "DUPLICATE", t.dupFee));
            if (!can) t(g, "Reînnoirea se deschide peste " + Math.max(1, d.daysLeft - t.renewWindow) + " zile.", x + 14, ay - 6, 6.2f, FTheme.FAINT);
        }
    }

    private void ask(CityState.Type t, String kind, double fee) {
        final String type = t.id;
        pendTitle = CityUi.kindLabel(kind) + ": " + t.name;
        pendText = "Se retrage taxa de " + CityUi.money(fee) + " (" + (card ? "card" : "cash") + "). Taxa se plătește la depunerea cererii.";
        final String pay = card ? "card" : "cash";
        openModal(() -> CityClient.apply(type, kind, pay));
    }

    // ------------------------------------------------------------------ CERERI

    private void requests(GuiGraphics g, int mx, int my) {
        List<CityState.App> as = CityState.apps;
        if (as.isEmpty()) {
            FUi.empty(g, "flag", "Nicio cerere", "Depune o cerere din fila SERVICII.", W / 2f, H / 2f, 300);
            return;
        }
        float x = 18;
        float y = 86;
        float w = W - 36;
        int rowH = 62;
        int vis = (H - 20 - (int) y) / rowH;
        appScroll = Math.max(0, Math.min(appScroll, Math.max(0, as.size() - vis)));
        for (int i = appScroll; i < Math.min(as.size(), appScroll + vis); i++) {
            CityState.App a = as.get(i);
            float ry = y + (i - appScroll) * rowH;
            FTheme.panel(g, x, ry, w, rowH - 6, 8f, FTheme.BG2, FTheme.LINE);
            tx(g, a.typeName + " · " + CityUi.kindLabel(a.kind), x + 12, ry + 18, 8.6f, FTheme.TEXT);
            pill(g, CityUi.stateLabel(a.state), x + 12, ry + 24, CityUi.stateColor(a.state));
            float sx = x + 12;
            sx += stepChip(g, "Taxă", true, sx, ry + 40);
            if (a.theoryNeeded) sx += stepChip(g, a.theoryScore >= 0 ? "Test " + a.theoryScore + "%" : "Test", a.theoryDone, sx, ry + 40);
            if (a.practicalNeeded) sx += stepChip(g, "Practic", a.practicalDone, sx, ry + 40);
            stepChip(g, "Aprobare", "APPROVED".equals(a.state), sx, ry + 40);
            if (!a.note.isEmpty()) t(g, clip("Motiv: " + a.note, 230, 6.2f, true), x + 150, ry + 33, 6.2f, FTheme.MUTED);
            boolean open = "PENDING_EXAM".equals(a.state) || "PENDING_APPROVAL".equals(a.state);
            float bx = x + w - 12;
            if (open) {
                bx -= 78;
                final String id = a.id;
                final String nm = a.typeName;
                btn(g, "ct-x" + i, "ANULEAZĂ", null, bx, ry + 8, 78, 18, FUi.DANGER, true, mx, my, () -> {
                    pendTitle = "Anulezi cererea?";
                    pendText = nm + ": taxa nu se returnează.";
                    openModal(() -> CityClient.app("cancel", id));
                });
            }
            if ("PENDING_EXAM".equals(a.state)) {
                final String id = a.id;
                if (a.theoryNeeded && !a.theoryDone) {
                    btn(g, "ct-ex" + i, "SUSȚINE TESTUL", null, x + w - 12 - 130, ry + 32, 130, 20, FUi.PRIMARY, true, mx, my, () -> CityClient.app("exam.start", id));
                } else if (a.practicalNeeded && !a.practicalDone) {
                    if (a.routeAvailable) btn(g, "ct-rt" + i, "PORNEȘTE TRASEUL", null, x + w - 12 - 130, ry + 32, 130, 20, FUi.PRIMARY, true, mx, my, () -> {
                        CityClient.app("route.start", id);
                        Minecraft.getInstance().setScreen(null);
                    });
                    else t(g, "Examenul practic: cu un instructor", x + w - 12 - 150, ry + 46, 6.4f, FTheme.WARN);
                }
            } else if ("PENDING_APPROVAL".equals(a.state)) {
                t(g, "Un funcționar îți analizează dosarul", x + w - 12 - 150, ry + 46, 6.4f, FTheme.WARN);
            }
        }
        FUi.scrollbar(g, x + w + 3, y, vis * rowH, as.size() * rowH, vis * rowH, appScroll * rowH);
    }

    private float stepChip(GuiGraphics g, String label, boolean done, float x, float y) {
        float w = Gfx.width(label, 6f, true) + 22f;
        Gfx.rrect(g, x, y, w, 13, 6.5f, done ? FTheme.alpha(FTheme.OK, 38) : FTheme.PANEL);
        if (done) FUi.icon(g, "check", x + 8, y + 6.5f, 7, FTheme.OK);
        else Gfx.disc(g, x + 8, y + 6.5f, 2.2f, FTheme.FAINT);
        t(g, label, x + 15, y + 9.2f, 6f, done ? FTheme.OK : FTheme.MUTED);
        return w + 4;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int d = (int) Math.signum(delta);
        if (tab == 0) scroll -= d;
        else appScroll -= d;
        return true;
    }
}
