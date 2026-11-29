package ro.solarstudios.flowcity.city;

import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Documentul aratat de un alt jucator (sau verificat). Datele sunt construite de server, deci nu pot fi falsificate pe client. */
public final class DocCardScreen extends FScreen {
    private static final int W = 380;
    private static final int H = 290;
    private final CityState.Doc doc;

    DocCardScreen(CityState.Doc doc) {
        super("Document", W, H);
        this.doc = doc;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Document oficial", "Verificat de server", mx, my);
        float cw = 320;
        DocPainter.card(g, doc, (W - cw) / 2f, 66, cw, false);
        int c = CityState.statusColor(doc.status);
        tc(g, CityState.valid(doc) ? "DOCUMENT VALABIL" : "DOCUMENT " + CityState.statusLabel(doc.status), W / 2f, H - 26, 11f, c);
        if (!doc.reason.isEmpty() && !CityState.valid(doc)) tc(g, clip("Motiv: " + doc.reason, W - 40, 6.8f, true), W / 2f, H - 12, 6.8f, FTheme.MUTED);
    }
}
