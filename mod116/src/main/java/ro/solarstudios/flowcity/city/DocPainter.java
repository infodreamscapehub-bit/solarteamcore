package ro.solarstudios.flowcity.city;

import java.text.SimpleDateFormat;
import java.util.Date;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Deseneaza cardul unui document, cu un design propriu pentru fiecare tip (culoare, motiv, pictograma), procedural (fara texturi).
 * Datele vin intotdeauna de la server; aici nu se calculeaza nimic de valabilitate.
 */
public final class DocPainter {
    private DocPainter() {}

    public static final float RATIO = 1.62f;
    private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM.yyyy");

    public static String date(long ms) {
        return ms <= 0 ? "-" : DATE.format(new Date(ms));
    }

    public static float height(float w) {
        return w / RATIO;
    }

    public static void card(GuiGraphics g, CityState.Doc d, float x, float y, float w, boolean selected) {
        float h = height(w);
        float s = w / 300f;
        int base = CityState.theme(d.theme);
        int top = Gfx.mixArgb(0xFF10141B, base, 0.55f);
        int bot = Gfx.mixArgb(0xFF0B0E13, base, 0.16f);
        boolean ok = CityState.valid(d);
        if (selected) Gfx.rrect(g, x - 2f, y - 2f, w + 4f, h + 4f, 12f * s, FTheme.accent);
        FTheme.shadow(g, x, y, w, h, 8f * s);
        Gfx.rrect(g, x, y, w, h, 10f * s, top, bot);
        pattern(g, d.type, x, y, w, h, s, base);
        // banda de sus
        Gfx.rrect(g, x, y, w, 20f * s, 10f * s, Gfx.mixArgb(base, 0xFF000000, 0.25f));
        Gfx.rrect(g, x, y + 10f * s, w, 10f * s, 0, Gfx.mixArgb(base, 0xFF000000, 0.25f));
        FScreen.tx(g, up(d.issuer), x + 12f * s, y + 13.2f * s, Math.max(4.6f, 6.2f * s), 0xFFFFFFFF);
        // pictograma
        glyph(g, d.type, x + w - 34f * s, y + 52f * s, 36f * s, Gfx.mixArgb(base, 0xFFFFFFFF, 0.55f));
        FScreen.tx(g, FScreen.clip(d.name, w - 100f * s, Math.max(6f, 12.5f * s), true), x + 12f * s, y + 40f * s, Math.max(6f, 12.5f * s), 0xFFFFFFFF);
        // date
        float ly = y + h - 46f * s;
        label(g, "TITULAR", x + 12f * s, ly, s);
        FScreen.tx(g, FScreen.clip(d.owner, w * 0.45f, Math.max(5f, 8.6f * s), true), x + 12f * s, ly + 11f * s, Math.max(5f, 8.6f * s), 0xFFFFFFFF);
        label(g, "SERIE", x + 12f * s, ly + 21f * s, s);
        FScreen.tx(g, d.serie, x + 12f * s, ly + 32f * s, Math.max(5f, 7.6f * s), 0xFFE5E7EB);
        label(g, "ID", x + w * 0.50f, ly + 21f * s, s);
        FScreen.tx(g, d.id, x + w * 0.50f, ly + 32f * s, Math.max(5f, 7.6f * s), 0xFFE5E7EB);
        label(g, "VALABIL PÂNĂ LA", x + w - 12f * s - Gfx.width("VALABIL PÂNĂ LA", Math.max(3.8f, 4.8f * s), true), ly, s);
        FScreen.tr(g, date(d.expires), x + w - 12f * s, ly + 11f * s, Math.max(5f, 8.6f * s), ok ? 0xFFFFFFFF : 0xFFFCA5A5);
        float pw = Gfx.width(CityState.statusLabel(d.status), 5.4f, true) + 10f;
        FScreen.pill(g, CityState.statusLabel(d.status), x + w - 12f * s - pw, y + h - 18f * s, CityState.statusColor(d.status));
        if (!ok) { // peste documentul nevalabil: voal + stampila
            Gfx.rrect(g, x, y, w, h, 10f * s, 0x66000000);
            int c = CityState.statusColor(d.status);
            Gfx.line(g, x + w * 0.18f, y + h * 0.72f, x + w * 0.82f, y + h * 0.34f, 2.2f * s, Gfx.fade(c, 0.5f));
            FScreen.tc(g, CityState.statusLabel(d.status), x + w / 2f, y + h / 2f + 4f * s, Math.max(7f, 15f * s), c);
        }
    }

    private static void label(GuiGraphics g, String s, float x, float y, float sc) {
        FScreen.t(g, s, x, y, Math.max(3.8f, 4.8f * sc), 0xFF9CA3AF);
    }

    private static String up(String s) {
        return s == null ? "" : s.toUpperCase();
    }

    /** Motiv de fundal specific tipului: nu e acelasi cadru cu alta culoare, ci o textura diferita. */
    private static void pattern(GuiGraphics g, String type, float x, float y, float w, float h, float s, int base) {
        int c = Gfx.fade(Gfx.mixArgb(base, 0xFFFFFFFF, 0.5f), 0.07f);
        switch (type) {
            case "permis_auto": // linii de drum
                for (int i = 0; i < 6; i++) Gfx.line(g, x + w * 0.3f + i * 22f * s, y + h, x + w * 0.55f + i * 22f * s, y + 24f * s, 1.4f * s, c);
                break;
            case "permis_moto": // dungi diagonale
                for (int i = -2; i < 12; i++) Gfx.line(g, x + i * 28f * s, y + h, x + i * 28f * s + 60f * s, y + 22f * s, 2.4f * s, c);
                break;
            case "port_arma": // grila de siguranta
                for (int i = 1; i < 9; i++) Gfx.line(g, x, y + i * h / 9f, x + w, y + i * h / 9f, 0.8f * s, c);
                for (int i = 1; i < 14; i++) Gfx.line(g, x + i * w / 14f, y + 20f * s, x + i * w / 14f, y + h, 0.8f * s, c);
                break;
            case "permis_vanatoare": // cercuri concentrice
                for (int i = 1; i < 5; i++) Gfx.ring(g, x + w * 0.78f, y + h * 0.55f, i * 22f * s, i * 22f * s + 1.2f * s, c, c);
                break;
            case "licenta_afaceri":
            case "licenta_comert": // randuri de caramizi
                for (int r = 0; r < 7; r++) {
                    float yy = y + 24f * s + r * 17f * s;
                    Gfx.line(g, x, yy, x + w, yy, 0.8f * s, c);
                    for (int k = 0; k < 8; k++) Gfx.line(g, x + (k * 44f + (r % 2) * 22f) * s, yy, x + (k * 44f + (r % 2) * 22f) * s, yy + 17f * s, 0.8f * s, c);
                }
                break;
            default:
                for (int i = 0; i < 5; i++) Gfx.ring(g, x + w * 0.2f, y + h * 0.7f, i * 18f * s, i * 18f * s + 1f * s, c, c);
        }
    }

    /** Pictograma tipului (centru cx, cy; dimensiune s). */
    public static void glyph(GuiGraphics g, String type, float cx, float cy, float s, int c) {
        float u = s / 36f;
        switch (type) {
            case "permis_auto":
                Gfx.rrect(g, cx - 16f * u, cy - 2f * u, 32f * u, 11f * u, 3f * u, c);
                Gfx.poly(g, new float[] {cx - 9f * u, cy - 2f * u, cx - 5f * u, cy - 9f * u, cx + 6f * u, cy - 9f * u, cx + 11f * u, cy - 2f * u}, c);
                Gfx.disc(g, cx - 9f * u, cy + 10f * u, 4f * u, 0xFF0B0E13);
                Gfx.disc(g, cx + 9f * u, cy + 10f * u, 4f * u, 0xFF0B0E13);
                Gfx.disc(g, cx - 9f * u, cy + 10f * u, 2f * u, c);
                Gfx.disc(g, cx + 9f * u, cy + 10f * u, 2f * u, c);
                break;
            case "permis_moto":
                Gfx.ring(g, cx - 11f * u, cy + 7f * u, 4.5f * u, 6.5f * u, c, c);
                Gfx.ring(g, cx + 11f * u, cy + 7f * u, 4.5f * u, 6.5f * u, c, c);
                Gfx.line(g, cx - 11f * u, cy + 7f * u, cx - 1f * u, cy - 4f * u, 2.4f * u, c);
                Gfx.line(g, cx - 1f * u, cy - 4f * u, cx + 11f * u, cy + 7f * u, 2.4f * u, c);
                Gfx.line(g, cx - 4f * u, cy - 7f * u, cx + 4f * u, cy - 7f * u, 2.4f * u, c);
                Gfx.line(g, cx + 5f * u, cy - 9f * u, cx + 9f * u, cy - 4f * u, 2.4f * u, c);
                break;
            case "port_arma": // insigna / scut administrativ
                Gfx.poly(g, new float[] {cx - 12f * u, cy - 11f * u, cx + 12f * u, cy - 11f * u, cx + 12f * u, cy + 2f * u, cx, cy + 13f * u, cx - 12f * u, cy + 2f * u}, c);
                Gfx.poly(g, new float[] {cx, cy - 7f * u, cx + 2.6f * u, cy - 1.5f * u, cx + 8f * u, cy - 1f * u, cx + 3.6f * u, cy + 2.6f * u, cx + 5f * u, cy + 8f * u, cx, cy + 5f * u, cx - 5f * u, cy + 8f * u,
                    cx - 3.6f * u, cy + 2.6f * u, cx - 8f * u, cy - 1f * u, cx - 2.6f * u, cy - 1.5f * u}, 0xFF0B0E13);
                break;
            case "permis_vanatoare": // frunza + tinta
                Gfx.ring(g, cx, cy, 9f * u, 11f * u, c, c);
                Gfx.ring(g, cx, cy, 3.5f * u, 5f * u, c, c);
                Gfx.line(g, cx - 14f * u, cy, cx - 6f * u, cy, 1.8f * u, c);
                Gfx.line(g, cx + 6f * u, cy, cx + 14f * u, cy, 1.8f * u, c);
                Gfx.line(g, cx, cy - 14f * u, cx, cy - 6f * u, 1.8f * u, c);
                Gfx.line(g, cx, cy + 6f * u, cx, cy + 14f * u, 1.8f * u, c);
                break;
            case "licenta_afaceri":
            case "licenta_comert": // vitrina
                Gfx.rrect(g, cx - 14f * u, cy - 3f * u, 28f * u, 15f * u, 1.5f * u, c);
                for (int i = 0; i < 4; i++) Gfx.poly(g, new float[] {cx - 15f * u + i * 7.5f * u, cy - 3f * u, cx - 15f * u + (i + 1) * 7.5f * u, cy - 3f * u, cx - 14f * u + (i + 1) * 7f * u, cy - 11f * u, cx - 14f * u + i * 7f * u, cy - 11f * u}, i % 2 == 0 ? c : Gfx.mixArgb(c, 0xFF000000, 0.35f));
                Gfx.rrect(g, cx - 3f * u, cy + 3f * u, 6f * u, 9f * u, 1f * u, 0xFF0B0E13);
                break;
            default:
                Gfx.ring(g, cx, cy, 10f * u, 12f * u, c, c);
                Gfx.rrect(g, cx - 5f * u, cy - 1f * u, 10f * u, 2f * u, 1f * u, c);
                Gfx.rrect(g, cx - 1f * u, cy - 5f * u, 2f * u, 10f * u, 1f * u, c);
        }
    }
}
