package ro.solarstudios.flowcity.city;

import java.util.List;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Verificare documente (MDT / politie): cauta dupa ID, serie sau numele jucatorului. Rezultatul vine de la server, cu starea reala
 * (valabil / expirat / suspendat / revocat) si istoricul; clientul nu poate afisa un document care nu exista. Fiecare cautare e in jurnal.
 */
public final class CityVerifyScreen extends FScreen {
    private static final int W = 600;
    private static final int H = 360;
    private int sel;

    public CityVerifyScreen() {
        super("Verificare documente", W, H);
    }

    @Override
    protected void onInputEnter(String id) {
        search();
    }

    private void search() {
        String q = text("cv-q").trim();
        if (q.length() >= 2) CityClient.verify(q);
        sel = 0;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Verificare documente", "MDT · rezultatele sunt confirmate de server", mx, my);
        input(g, "cv-q", "ID, serie sau nume jucător", 18, 60, 380, 22, 40, mx, my);
        btn(g, "cv-go", "VERIFICĂ", null, 406, 60, 100, 22, FUi.PRIMARY, true, mx, my, this::search);
        List<CityState.Doc> rs = CityState.verify;
        if (rs.isEmpty()) {
            String sub = CityState.verifyAt == 0 ? "Introdu un ID (ex. PA-100123), o serie sau numele jucătorului." : "Nu există niciun document pentru \"" + CityState.verifyQ + "\".";
            FUi.empty(g, "search", CityState.verifyAt == 0 ? "Gata de verificare" : "Niciun rezultat", sub, W / 2f, H / 2f + 20, 360);
            return;
        }
        sel = Math.max(0, Math.min(sel, rs.size() - 1));
        float lx = 18;
        float ly = 94;
        int rowH = 38;
        int vis = (H - 14 - (int) ly) / rowH;
        for (int i = 0; i < Math.min(rs.size(), vis); i++) {
            final int idx = i;
            CityState.Doc d = rs.get(i);
            float y = ly + i * rowH;
            boolean on = i == sel;
            FTheme.panel(g, lx, y, 210, rowH - 4, 8f, on ? FTheme.PANEL : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            tx(g, clip(d.name, 190, 7.4f, true), lx + 8, y + 13, 7.4f, FTheme.TEXT);
            t(g, clip(d.owner + " · " + d.id, 120, 6.2f, true), lx + 8, y + 25, 6.2f, FTheme.MUTED);
            Gfx.disc(g, lx + 196, y + 17, 4, CityState.statusColor(d.status));
            hit((int) lx, (int) y, 210, rowH - 4, () -> sel = idx);
        }
        CityState.Doc d = rs.get(sel);
        float x = 244;
        float cw = 300;
        DocPainter.card(g, d, x, 94, cw, false);
        boolean ok = CityState.valid(d);
        int c = CityState.statusColor(d.status);
        float by = 94 + DocPainter.height(cw) + 10;
        Gfx.rrect(g, x, by, cw, 34, 8f, FTheme.alpha(c, 40));
        tx(g, ok ? "DOCUMENT VALABIL" : "DOCUMENT NEVALABIL · " + CityState.statusLabel(d.status), x + 12, by + 15, 9f, c);
        String why = ok ? ("Expiră la " + DocPainter.date(d.expires) + " (" + d.daysLeft + " zile)") : d.reason.isEmpty() ? "Expirat la " + DocPainter.date(d.expires) : d.reason;
        t(g, clip(why, cw - 24, 6.6f, true), x + 12, by + 27, 6.6f, FTheme.MUTED);
        float hy = by + 46;
        t(g, "ISTORIC", x, hy, 5.6f, FTheme.FAINT);
        int n = 0;
        for (CityState.Hist h : d.history) {
            if (n++ >= 4 || hy + 12 * n > H - 10) break;
            t(g, DocPainter.date(h.at) + "  " + CityState.actionLabel(h.action) + "  " + h.by, x, hy + 6 + 11 * n, 6.4f, FTheme.MUTED);
        }
    }
}
