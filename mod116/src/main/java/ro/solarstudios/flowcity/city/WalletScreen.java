package ro.solarstudios.flowcity.city;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FLOWCITY WALLET: documentele jucatorului (permise, autorizatii, licente) ca un portofel de carduri, fiecare cu designul lui,
 * stare, valabilitate si istoric. Se deschide din telefon (aplicatia Wallet) sau din FLOWCITY PAY. Totul vine de la server.
 */
public final class WalletScreen extends FScreen {
    private static final int W = 560;
    private static final int H = 360;
    private static final SimpleDateFormat DT = new SimpleDateFormat("dd.MM.yy HH:mm");

    private int sel;
    private int scroll;
    private long lastPoll;

    public WalletScreen() {
        super("Wallet", W, H);
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (now - lastPoll > 5000) {
            lastPoll = now;
            CityClient.send("wallet.get", null);
        }
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Wallet", "Documentele tale oficiale", mx, my);
        List<CityState.Doc> docs = CityState.docs;
        if (!CityState.loaded) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        if (docs.isEmpty()) {
            FUi.empty(g, "layers", "Nu ai niciun document", "Depune o cerere la Servicii Primărie.", W / 2f, H / 2f - 10, 300);
            btn(g, "wl-go", "DESCHIDE SERVICII", null, W / 2f - 75, H / 2f + 40, 150, 22, FUi.PRIMARY, true, mx, my, CityClient::openTerminal);
            return;
        }
        sel = Math.max(0, Math.min(sel, docs.size() - 1));
        float cw = 250;
        float ch = DocPainter.height(cw);
        float peek = 44;
        float x = 20;
        float y0 = 66 - scroll;
        float total = peek * (docs.size() - 1) + ch;
        float y = y0;
        for (int i = 0; i < docs.size(); i++) {
            final int idx = i;
            CityState.Doc d = docs.get(i);
            boolean on = i == sel;
            DocPainter.card(g, d, x, y, cw, on);
            float vis = on ? ch : peek;
            if (y + vis > 60 && y < H - 8) hit((int) x, (int) Math.max(60, y), (int) cw, (int) Math.min(vis, H - 8 - y), () -> sel = idx);
            y += on ? ch + 10 : peek;
        }
        total += 10;
        int max = (int) Math.max(0, total - (H - 80));
        scroll = Math.max(0, Math.min(scroll, max));
        detail(g, docs.get(sel), mx, my);
    }

    private void detail(GuiGraphics g, CityState.Doc d, int mx, int my) {
        float x = 290;
        float y = 66;
        float w = W - x - 18;
        float h = H - y - 18;
        FTheme.panel(g, x, y, w, h, 10f, FTheme.BG2, FTheme.LINE);
        int c = CityState.statusColor(d.status);
        Gfx.rrect(g, x + 10, y + 10, w - 20, 40, 8f, FTheme.alpha(c, 34));
        tx(g, CityState.statusLabel(d.status), x + 22, y + 28, 11f, c);
        String sub;
        if (CityState.valid(d)) sub = "Mai ai " + d.daysLeft + (d.daysLeft == 1 ? " zi" : " zile") + " de valabilitate";
        else if ("EXPIRED".equals(d.status)) sub = "Expirat la " + DocPainter.date(d.expires) + ". Reînnoiește-l.";
        else sub = d.reason.isEmpty() ? "Contactează un funcționar." : "Motiv: " + d.reason;
        t(g, clip(sub, w - 44, 6.8f, true), x + 22, y + 42, 6.8f, FTheme.MUTED);
        float ry = y + 66;
        t(g, "EMIS", x + 14, ry, 5.6f, FTheme.FAINT);
        t(g, DocPainter.date(d.issued), x + 14, ry + 10, 7.6f, FTheme.TEXT);
        t(g, "REÎNNOIRI", x + 100, ry, 5.6f, FTheme.FAINT);
        t(g, String.valueOf(d.renewals), x + 100, ry + 10, 7.6f, FTheme.TEXT);
        t(g, "DUPLICATE", x + 170, ry, 5.6f, FTheme.FAINT);
        t(g, String.valueOf(d.duplicates), x + 170, ry + 10, 7.6f, FTheme.TEXT);
        t(g, "ISTORIC", x + 14, ry + 32, 5.6f, FTheme.FAINT);
        float hy = ry + 42;
        int shown = 0;
        for (CityState.Hist hh : d.history) {
            if (shown >= 5 || hy > y + h - 54) break;
            t(g, DT.format(new Date(hh.at)), x + 14, hy + 7, 6.2f, FTheme.FAINT);
            t(g, CityState.actionLabel(hh.action), x + 74, hy + 7, 6.8f, FTheme.TEXT);
            t(g, clip(hh.by, 90, 6.2f, true), x + 130, hy + 7, 6.2f, FTheme.MUTED);
            hy += 12;
            shown++;
        }
        final String id = d.id;
        btn(g, "wl-show", "ARATĂ CELOR DIN JUR", null, x + 14, y + h - 34, 130, 22, FUi.SOFT, CityState.valid(d), mx, my, () -> CityClient.show(id));
        btn(g, "wl-svc", "REÎNNOIEȘTE / DUPLICAT", null, x + 152, y + h - 34, w - 166, 22, FUi.PRIMARY, true, mx, my, CityClient::openTerminal);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta) * 24;
        return true;
    }
}
