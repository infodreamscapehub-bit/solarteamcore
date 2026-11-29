package ro.solarstudios.flowcity.notify;

import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Setul de pictograme FlowCity pentru notificari: toate desenate din cod (cercuri, linii, poligoane), in acelasi stil
 * (siluete pline, linii rotunjite, detalii decupate in culoarea insignei). Nu folosesc emoji, litere sau logo-uri existente.
 * Coordonatele glifelor sunt in unitati k = raza/12, cu originea in centrul insignei (glifele incap in +-7).
 */
public final class NotifyIcons {
    private NotifyIcons() {}

    private static final class Pen {
        final GuiGraphics g;
        final float cx;
        final float cy;
        final float k;
        final int ink;
        final int cut;

        Pen(GuiGraphics g, float cx, float cy, float k, int ink, int cut) {
            this.g = g;
            this.cx = cx;
            this.cy = cy;
            this.k = k;
            this.ink = ink;
            this.cut = cut;
        }

        void r(float x, float y, float w, float h, float rad, int c) {
            Gfx.rrect(g, cx + x * k, cy + y * k, w * k, h * k, rad * k, c);
        }

        void l(float x0, float y0, float x1, float y1, float w, int c) {
            Gfx.line(g, cx + x0 * k, cy + y0 * k, cx + x1 * k, cy + y1 * k, w * k, c);
        }

        void d(float x, float y, float rad, int c) {
            Gfx.disc(g, cx + x * k, cy + y * k, rad * k, c);
        }

        void p(int c, float... pts) {
            float[] o = new float[pts.length];
            for (int i = 0; i < pts.length; i += 2) {
                o[i] = cx + pts[i] * k;
                o[i + 1] = cy + pts[i + 1] * k;
            }
            Gfx.poly(g, o, c);
        }

        void ring(float x, float y, float r0, float r1, int c) {
            Gfx.ring(g, cx + x * k, cy + y * k, r0 * k, r1 * k, c, c);
        }

        void star(float x, float y, float rad, int c) {
            float[] pts = new float[20];
            for (int i = 0; i < 10; i++) {
                double a = -Math.PI / 2 + i * Math.PI / 5;
                float rr = (i % 2 == 0) ? rad : rad * 0.42f;
                pts[i * 2] = x + (float) Math.cos(a) * rr;
                pts[i * 2 + 1] = y + (float) Math.sin(a) * rr;
            }
            // poligon stelat desenat din triunghiuri (centru + doua varfuri vecine)
            for (int i = 0; i < 10; i++) {
                int j = (i + 1) % 10;
                p(c, x, y, pts[i * 2], pts[i * 2 + 1], pts[j * 2], pts[j * 2 + 1]);
            }
        }

        void check(float x, float y, float s, float w, int c) {
            l(x - 3.2f * s, y + 0.2f * s, x - 0.9f * s, y + 2.8f * s, w, c);
            l(x - 0.9f * s, y + 2.8f * s, x + 3.6f * s, y - 2.6f * s, w, c);
        }

        void arrow(float x, float y, boolean up, float s, int c) {
            float dir = up ? -1 : 1;
            l(x, y - 3f * s * dir, x, y + 1.5f * s * dir, 1.8f * s, c);
            p(c, x - 3f * s, y + 0.6f * s * dir, x + 3f * s, y + 0.6f * s * dir, x, y + 4.4f * s * dir);
        }

        void car(float yOff, float s) {
            r(-7 * s, yOff + 0.2f * s, 14 * s, 4.6f * s, 1.5f * s, ink);
            p(ink, -4.6f * s, yOff + 0.4f * s, -3f * s, yOff - 3.8f * s, 3f * s, yOff - 3.8f * s, 4.6f * s, yOff + 0.4f * s);
            d(-4 * s, yOff + 5f * s, 2f * s, ink);
            d(4 * s, yOff + 5f * s, 2f * s, ink);
            d(-4 * s, yOff + 5f * s, 0.8f * s, cut);
            d(4 * s, yOff + 5f * s, 0.8f * s, cut);
        }

        void megaphone(float dx, float dy, float s) {
            p(ink, dx - 6.5f * s, dy - 2.4f * s, dx - 1f * s, dy - 2.4f * s, dx + 5.5f * s, dy - 6f * s, dx + 5.5f * s, dy + 6f * s, dx - 1f * s, dy + 2.4f * s, dx - 6.5f * s, dy + 2.4f * s);
            r(dx - 5f * s, dy + 2.2f * s, 3f * s, 4.8f * s, 0.8f * s, ink);
            r(dx + 6f * s, dy - 1f * s, 1.8f * s, 2f * s, 0.8f * s, ink);
        }

        void wrench(float dx, float dy, float s) {
            l(dx - 5 * s, dy + 5 * s, dx + 3 * s, dy - 3 * s, 2.8f * s, ink);
            d(dx + 4 * s, dy - 4 * s, 3.5f * s, ink);
            d(dx + 5.6f * s, dy - 5.6f * s, 1.6f * s, cut);
        }

        void gift(float dx, float dy, float s) {
            r(dx - 6 * s, dy - 1 * s, 12 * s, 7.5f * s, 1 * s, ink);
            r(dx - 7 * s, dy - 4 * s, 14 * s, 3.4f * s, 1 * s, ink);
            l(dx, dy - 4 * s, dx, dy + 6.5f * s, 1.6f * s, cut);
            d(dx - 2.2f * s, dy - 5.6f * s, 1.8f * s, ink);
            d(dx + 2.2f * s, dy - 5.6f * s, 1.8f * s, ink);
        }

        void briefcase(float dx, float dy, float s) {
            r(dx - 6 * s, dy - 3 * s, 12 * s, 9 * s, 2 * s, ink);
            r(dx - 2.6f * s, dy - 6.2f * s, 5.2f * s, 3.6f * s, 1.4f * s, ink);
            l(dx - 6 * s, dy + 1.2f * s, dx + 6 * s, dy + 1.2f * s, 1 * s, cut);
        }
    }

    /** Scanteie in 4 colturi (efecte scurte la intrare, Battle Pass). */
    public static void sparkle(GuiGraphics g, float x, float y, float r, int color) {
        if (r < 0.4f) return;
        Gfx.poly(g, new float[] {x, y - r, x + r * 0.28f, y, x, y + r, x - r * 0.28f, y}, color);
        Gfx.poly(g, new float[] {x - r, y, x, y - r * 0.28f, x + r, y, x, y + r * 0.28f}, color);
    }

    private static int luma(int c) {
        return (((c >> 16) & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + (c & 0xFF) * 114) / 1000;
    }

    /** Insigna rotunda (halou + disc cu degrade) cu glifa categoriei. r = raza discului. */
    public static void badge(GuiGraphics g, String key, float cx, float cy, float r, int color, float alpha) {
        Gfx.disc(g, cx, cy, r + 5, Gfx.fade(color & 0x00FFFFFF | 0x40000000, alpha), color & 0x00FFFFFF, 0, 0);
        Gfx.disc(g, cx, cy, r, Gfx.fade(Gfx.mixArgb(color | 0xFF000000, 0xFFFFFFFF, 0.25f), alpha),
            Gfx.fade(Gfx.mixArgb(color | 0xFF000000, 0xFF000000, 0.28f), alpha), -r * 0.22f, -r * 0.3f);
        glyph(g, key, cx, cy, r, color, alpha);
    }

    /** Doar glifa (fara insigna), pe fundal colorat: ink e alb sau negru dupa luminozitatea culorii. */
    public static void glyph(GuiGraphics g, String key, float cx, float cy, float r, int color, float alpha) {
        int ink = Gfx.fade(luma(color) > 150 ? 0xFF14161A : 0xFFFFFFFF, alpha);
        int cut = Gfx.fade(Gfx.mixArgb(color | 0xFF000000, 0xFF000000, 0.5f), alpha);
        Pen p = new Pen(g, cx, cy, r / 12f, ink, cut);
        draw(p, key == null ? "info" : key);
    }

    private static void draw(Pen p, String key) {
        int ink = p.ink;
        int cut = p.cut;
        switch (key) {
            case "check":
                p.check(0.6f, 0f, 1.35f, 2.4f, ink);
                break;
            case "cross":
                p.l(-4, -4, 4, 4, 2.4f, ink);
                p.l(4, -4, -4, 4, 2.4f, ink);
                break;
            case "warn":
                p.p(ink, 0, -6.8f, 6.8f, 5.4f, -6.8f, 5.4f);
                p.l(0, -2.6f, 0, 1.6f, 1.8f, cut);
                p.d(0, 3.8f, 1f, cut);
                break;
            case "question":
                Gfx.text(p.g, "?", p.cx, p.cy + 4.6f * p.k, 13f * p.k, ink, 1, true, 0f);
                break;
            case "wallet":
                p.r(-6.5f, -4, 13, 10, 2, ink);
                p.r(0.5f, -0.8f, 6, 4, 1.2f, cut);
                p.d(2.8f, 1.2f, 0.9f, ink);
                p.l(-4.5f, -4.4f, 2.5f, -6.4f, 1.6f, ink);
                break;
            case "bill-in":
            case "bill-out": {
                boolean in = key.equals("bill-in");
                p.r(-6.5f, 0.2f, 13, 7, 1.2f, ink);
                p.d(0, 3.7f, 1.8f, cut);
                p.arrow(0, in ? -4.4f : -3.6f, !in, 1f, ink);
                break;
            }
            case "transfer-in":
            case "transfer-out": {
                boolean in = key.equals("transfer-in");
                p.l(-6, 6, 6, 6, 2, ink);
                p.arrow(0, in ? -2.4f : 0f, !in, 1.25f, ink);
                break;
            }
            case "card":
                p.r(-7, -4.6f, 14, 9.6f, 1.8f, ink);
                p.r(-7, -2.2f, 14, 2.6f, 0, cut);
                p.r(-5.2f, 1.8f, 4, 1.8f, 0.6f, cut);
                break;
            case "bank":
                p.p(ink, 0, -6.4f, 6.6f, -2.6f, -6.6f, -2.6f);
                for (int i = -1; i <= 1; i++) p.r(i * 3.6f - 0.9f, -1.8f, 1.8f, 5.4f, 0.6f, ink);
                p.r(-6.4f, 3.8f, 12.8f, 2.2f, 0.8f, ink);
                break;
            case "briefcase":
                p.briefcase(0, 0, 1f);
                break;
            case "briefcase-plus":
                p.briefcase(-1.2f, 1f, 0.82f);
                p.l(5.2f, -7f, 5.2f, -2.2f, 1.6f, ink);
                p.l(2.8f, -4.6f, 7.6f, -4.6f, 1.6f, ink);
                break;
            case "flag":
                p.l(-4, -6.5f, -4, 6.5f, 1.8f, ink);
                p.p(ink, -3.4f, -6.2f, 6.4f, -3f, -3.4f, 0.4f);
                break;
            case "star":
                p.star(0, 0.6f, 7.4f, ink);
                break;
            case "star-up":
                p.star(-1.2f, 1f, 6.2f, ink);
                p.arrow(5.4f, -4.6f, true, 0.8f, ink);
                break;
            case "car":
                p.car(0f, 1f);
                break;
            case "car-in":
            case "car-out":
                p.car(2.2f, 0.82f);
                p.arrow(5.2f, -4.8f, key.equals("car-out"), 0.8f, ink);
                break;
            case "car-x":
                p.car(2.2f, 0.82f);
                p.l(3, -7, 7, -3, 1.7f, ink);
                p.l(7, -7, 3, -3, 1.7f, ink);
                break;
            case "garage":
                p.p(ink, -7.2f, -1f, 0, -7f, 7.2f, -1f);
                p.r(-5.6f, -1f, 11.2f, 8f, 0.6f, ink);
                p.r(-3.4f, 1.6f, 6.8f, 5.4f, 0.4f, cut);
                p.l(-3.4f, 3.4f, 3.4f, 3.4f, 0.8f, ink);
                p.l(-3.4f, 5.2f, 3.4f, 5.2f, 0.8f, ink);
                break;
            case "key":
                p.d(-3.6f, 0f, 3.4f, ink);
                p.d(-3.6f, 0f, 1.4f, cut);
                p.l(-0.4f, 0f, 6.6f, 0f, 2.2f, ink);
                p.l(4.2f, 0f, 4.2f, 3.2f, 1.8f, ink);
                p.l(6.6f, 0f, 6.6f, 2.2f, 1.8f, ink);
                break;
            case "wrench":
                p.wrench(0, 0, 1f);
                break;
            case "wrench-check":
                p.wrench(-1.4f, 0.6f, 0.8f);
                p.check(4.8f, 4.4f, 0.9f, 1.6f, ink);
                break;
            case "fuel":
                p.r(-5, -6.2f, 7.4f, 12.4f, 1.2f, ink);
                p.r(-3.4f, -4.6f, 4.2f, 3.6f, 0.5f, cut);
                p.l(2.4f, -2.2f, 5.6f, -2.2f, 1.5f, ink);
                p.l(5.6f, -2.2f, 5.6f, 3f, 1.5f, ink);
                p.d(5.6f, 4.2f, 1.3f, ink);
                p.r(-6.4f, 5.2f, 10.2f, 1.8f, 0.7f, ink);
                break;
            case "belt":
                p.l(-4.4f, -6.2f, 3.4f, 3.2f, 2.8f, ink);
                p.r(1.6f, 1.4f, 4.6f, 4.4f, 1.1f, ink);
                p.r(2.8f, 2.6f, 2.2f, 2f, 0.4f, cut);
                break;
            case "radio":
                p.r(-7, -3, 14, 9.4f, 1.8f, ink);
                p.l(3.2f, -3, 6.2f, -7, 1.2f, ink);
                p.d(-2.6f, 1.7f, 2.7f, cut);
                p.d(-2.6f, 1.7f, 1f, ink);
                p.d(3.8f, 0f, 1.2f, cut);
                p.l(2.4f, 3.4f, 5.4f, 3.4f, 1.2f, cut);
                break;
            case "pin":
                p.d(0, -1.8f, 4.8f, ink);
                p.p(ink, -3.9f, 1.2f, 3.9f, 1.2f, 0, 7.4f);
                p.d(0, -1.8f, 1.9f, cut);
                break;
            case "gift":
                p.gift(0, 0.4f, 1f);
                break;
            case "gift-check":
                p.gift(-1.2f, 0f, 0.8f);
                p.check(4.8f, 4.6f, 0.9f, 1.6f, ink);
                break;
            case "calendar":
                p.r(-6.6f, -5, 13.2f, 12, 1.6f, ink);
                p.r(-5, -1.2f, 10, 6.8f, 0.6f, cut);
                p.l(-3, -7, -3, -3.4f, 1.6f, ink);
                p.l(3, -7, 3, -3.4f, 1.6f, ink);
                p.d(0, 2.4f, 1.7f, ink);
                break;
            case "unlock":
                p.r(-5, 0, 10, 7, 1.4f, ink);
                p.l(-3, 0, -3, -4.2f, 1.8f, ink);
                p.l(-3, -4.2f, 3, -4.2f, 1.8f, ink);
                p.l(3, -4.2f, 3, -2f, 1.8f, ink);
                p.d(0, 3.2f, 1.2f, cut);
                break;
            case "megaphone":
                p.megaphone(-0.6f, 0f, 1f);
                break;
            case "megaphone-badge":
                p.megaphone(-1.8f, 1.4f, 0.82f);
                p.star(5.2f, -4.8f, 3.2f, ink);
                break;
            case "news":
                p.r(-5.5f, -5, 11, 2, 1, ink);
                p.r(-5.5f, -1, 11, 2, 1, ink);
                p.r(-5.5f, 3, 7, 2, 1, ink);
                break;
            case "trophy":
                p.p(ink, -5, -6.4f, 5, -6.4f, 4, 0.4f, -4, 0.4f);
                p.l(-5, -5, -7, -3, 1.4f, ink);
                p.l(5, -5, 7, -3, 1.4f, ink);
                p.l(0, 0.4f, 0, 4.2f, 2f, ink);
                p.r(-4, 4.2f, 8, 2.4f, 0.8f, ink);
                break;
            case "play":
                p.ring(0, 0, 6f, 7.6f, ink);
                p.p(ink, -2.4f, -3.6f, 4f, 0, -2.4f, 3.6f);
                break;
            case "shield":
                p.p(ink, -6, -6, 6, -6, 6, 0.8f, 0, 7.4f, -6, 0.8f);
                p.l(-2.6f, -1.2f, -0.4f, 1.8f, 1.7f, cut);
                p.l(-0.4f, 1.8f, 3.2f, -3.4f, 1.7f, cut);
                break;
            case "medcross":
                p.r(-2.3f, -6.8f, 4.6f, 13.6f, 1f, ink);
                p.r(-6.8f, -2.3f, 13.6f, 4.6f, 1f, ink);
                break;
            case "flame":
                p.p(ink, 0, -7.6f, 3.6f, -2.4f, 5.2f, 1.6f, 2.8f, 6.6f, -2.8f, 6.6f, -5.2f, 1.6f, -3.6f, -2.4f);
                p.p(cut, 0, 1.2f, 2.2f, 3.6f, 1.4f, 5.6f, -1.4f, 5.6f, -2.2f, 3.6f);
                break;
            case "siren":
                p.p(ink, -5, 5, -5, -0.8f, -3.4f, -4.8f, 3.4f, -4.8f, 5, -0.8f, 5, 5);
                p.r(-6.6f, 5, 13.2f, 2.2f, 0.8f, ink);
                p.l(-2.2f, -0.6f, -2.2f, -3f, 1.3f, cut);
                p.l(0, -7.6f, 0, -6.2f, 1.4f, ink);
                p.l(-6, -5.6f, -5, -4.6f, 1.4f, ink);
                p.l(6, -5.6f, 5, -4.6f, 1.4f, ink);
                break;
            case "doc":
                p.r(-4.6f, -6.6f, 9.2f, 13.2f, 1.2f, ink);
                p.l(-2.5f, -2.4f, 2.5f, -2.4f, 1.2f, cut);
                p.l(-2.5f, 0.6f, 2.5f, 0.6f, 1.2f, cut);
                p.l(-2.5f, 3.6f, 0.6f, 3.6f, 1.2f, cut);
                break;
            case "bell":
                p.d(0, -1.6f, 4.8f, ink);
                p.p(ink, -4.8f, -1.6f, 4.8f, -1.6f, 6.6f, 3.8f, -6.6f, 3.8f);
                p.d(0, 5.6f, 1.5f, ink);
                p.d(0, -6.6f, 1.2f, ink);
                break;
            case "gear":
                p.ring(0, 0, 2.6f, 5.4f, ink);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    p.l((float) Math.cos(a) * 4.8f, (float) Math.sin(a) * 4.8f, (float) Math.cos(a) * 7.2f, (float) Math.sin(a) * 7.2f, 2.5f, ink);
                }
                break;
            case "update":
                p.p(ink, -4.8f, 0.4f, 4.8f, 0.4f, 0, -6.4f);
                p.l(0, 0, 0, 5.4f, 2.4f, ink);
                p.l(-5, 7.2f, 5, 7.2f, 1.6f, ink);
                break;
            case "clock":
                p.ring(0, 0, 5.2f, 7.2f, ink);
                p.l(0, 0, 0, -4f, 1.6f, ink);
                p.l(0, 0, 3.2f, 1.6f, 1.6f, ink);
                break;
            case "sync":
                p.l(-5.2f, -2.6f, 3.4f, -2.6f, 1.8f, ink);
                p.p(ink, 2.4f, -5.8f, 6.6f, -2.6f, 2.4f, 0.6f);
                p.l(5.2f, 2.6f, -3.4f, 2.6f, 1.8f, ink);
                p.p(ink, -2.4f, -0.6f, -6.6f, 2.6f, -2.4f, 5.8f);
                break;
            case "plug":
                p.r(-3.6f, -1.2f, 7.2f, 6.2f, 1.2f, ink);
                p.l(-1.8f, -6.2f, -1.8f, -1, 1.7f, ink);
                p.l(1.8f, -6.2f, 1.8f, -1, 1.7f, ink);
                p.l(0, 4.6f, 0, 7.4f, 1.8f, ink);
                break;
            default: // info
                p.d(0, -5f, 1.5f, ink);
                p.l(0, -1.4f, 0, 6f, 2.4f, ink);
                break;
        }
    }
}
