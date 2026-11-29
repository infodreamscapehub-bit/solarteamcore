package ro.solarstudios.flowcity.announce;

import java.util.List;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Aspectul benzii pe tipuri. Nu e un singur sablon recolorat: fiecare familie de tipuri are alta geometrie si alta animatie:
 * LIVE (card cu thumbnail, indicator LIVE, buton de deschidere, banda cu creator/platforma/ora), FOUNDER (placa aurie cu insigna si luciu),
 * EMERGENCY (benzi de avertizare in miscare + puls), MENTENANTA/UPDATE (pictograma rotitoare, margine de santier), EVENIMENTE (bloc de
 * calendar / raze / trofeu), STIRI/COMUNITATE/SOCIAL (pictograma + bara de accent). Animatiile se opresc daca serverul le dezactiveaza
 * (b.anim = false). Zero imagini: totul din forme (Gfx), in afara de thumbnail si iconitele oficiale primite de la server.
 */
final class AnnounceStyle {
    private AnnounceStyle() {}

    private static final int DARK = 0xFF14161B;
    private static final int PANEL_TOP = 0x16181D;
    private static final int PANEL_BOT = 0x0A0B0E;

    // ---- identitate per tip ----

    static boolean live(String kind) {
        return "YOUTUBE_LIVE".equals(kind) || "TIKTOK_LIVE".equals(kind) || "TWITCH_LIVE".equals(kind) || "KICK_LIVE".equals(kind);
    }

    static int accent(String kind) {
        switch (kind) {
            case "YOUTUBE_LIVE":
                return 0xFFFF4D43;
            case "TIKTOK_LIVE":
                return 0xFF25F4EE;
            case "TWITCH_LIVE":
                return 0xFF9B6BFF;
            case "KICK_LIVE":
                return 0xFF53FC18;
            case "FOUNDER":
                return 0xFFE9B949;
            case "COMMUNITY":
                return 0xFFFF8A1F;
            case "IMPORTANT_NEWS":
                return 0xFFFACC15;
            case "UPCOMING_EVENT":
            case "EVENT_STARTING":
            case "EVENT_RESULTS":
                return 0xFFEC4899;
            case "SERVER_UPDATE":
                return 0xFF38BDF8;
            case "MAINTENANCE":
                return 0xFFF59E0B;
            case "EMERGENCY":
                return 0xFFEF4444;
            case "SOCIAL_MEDIA":
                return 0xFF60A5FA;
            default:
                return AnnounceHud.ORANGE;
        }
    }

    static String tag(AnnounceHud.Banner b) {
        switch (b.kind) {
            case "YOUTUBE_LIVE":
                return "YOUTUBE";
            case "TIKTOK_LIVE":
                return "TIKTOK";
            case "TWITCH_LIVE":
                return "TWITCH";
            case "KICK_LIVE":
                return "KICK";
            case "FOUNDER":
                return "FONDATORII FLOWCITY";
            case "COMMUNITY":
                return "COMUNITATE";
            case "IMPORTANT_NEWS":
                return "ȘTIRE IMPORTANTĂ";
            case "UPCOMING_EVENT":
                return "ÎN CURÂND";
            case "EVENT_STARTING":
                return "ÎNCEPE ACUM";
            case "EVENT_RESULTS":
                return "REZULTATE";
            case "SERVER_UPDATE":
                return "UPDATE SERVER";
            case "MAINTENANCE":
                return "MENTENANȚĂ";
            case "EMERGENCY":
                return "ALERTĂ DE URGENȚĂ";
            case "SOCIAL_MEDIA":
                return "SOCIAL MEDIA";
            default:
                return "ANUNȚ";
        }
    }

    /** Inaltimea benzii (px GUI), inclusiv banda de sub panou la LIVE. */
    static float height(AnnounceHud.Banner b) {
        switch (b.kind) {
            case "YOUTUBE_LIVE":
            case "TIKTOK_LIVE":
            case "TWITCH_LIVE":
            case "KICK_LIVE":
                return 86f;
            case "FOUNDER":
                return 56f;
            case "EMERGENCY":
                return 62f;
            case "SERVER_UPDATE":
            case "MAINTENANCE":
                return 50f;
            case "UPCOMING_EVENT":
            case "EVENT_STARTING":
            case "EVENT_RESULTS":
                return 52f;
            case "COMMUNITY":
            case "IMPORTANT_NEWS":
            case "SOCIAL_MEDIA":
                return 48f;
            default:
                return AnnounceHud.H;
        }
    }

    // ---- utilitare ----

    private static int c(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    private static float pulse(AnnounceHud.Banner b, double t, double speed) {
        return b.anim ? 0.5f + 0.5f * (float) Math.sin(t * speed) : 1f;
    }

    private static void body(GuiGraphics g, float x, float y, float w, float h, int a, float r) {
        Gfx.rrect(g, x - 1, y + 2, w + 2, h + 2, r + 1, (a * 80 / 255) << 24);
        Gfx.rrect(g, x, y, w, h, r, ((a * 0xEE / 255) << 24) | PANEL_TOP, ((a * 0xF2 / 255) << 24) | PANEL_BOT);
    }

    private static float pill(GuiGraphics g, String s, float x, float y, int fill, int fg, int a) {
        float w = Gfx.width(s, 5.8f, true) + 1f * s.length() + 10f;
        Gfx.rrect(g, x, y, w, 11f, 5.5f, c(a * 70 / 255, fill));
        Gfx.text(g, s, x + 5f, y + 8f, 5.8f, c(a, fg), 0, true, 1f);
        return w;
    }

    private static void progress(GuiGraphics g, float x, float y, float w, float h, float prog, int a, int col) {
        float bw = (w - 16f) * Math.max(0f, Math.min(1f, 1f - prog));
        Gfx.rrect(g, x + 8, y + h - 4, w - 16f, 1.6f, 0.8f, ((a * 40 / 255) << 24) | 0xFFFFFF);
        Gfx.rrect(g, x + 8, y + h - 4, bw, 1.6f, 0.8f, c(a, col));
    }

    /** Titlu pe un rand si mesaj pe un rand, taiate la latimea data. */
    private static void texts(GuiGraphics g, AnnounceHud.Banner b, float x, float titleY, float msgY, float w, float titleSize, int a, int titleCol) {
        List<String> tl = AnnounceHud.wrap(b.title, titleSize, w, 1);
        if (!tl.isEmpty()) Gfx.text(g, tl.get(0), x, titleY, titleSize, c(a, titleCol), 0, true, 0f);
        List<String> ml = AnnounceHud.wrap(b.text, 7f, w, 1);
        if (!ml.isEmpty()) Gfx.text(g, ml.get(0), x, msgY, 7f, c(a, 0xD7DBE3), 0);
    }

    /** Benzi diagonale (avertizare) intre y0 si y1, deplasate cu {@code shift} px; capetele se taie la [x0, x1]. */
    private static void hazard(GuiGraphics g, float x0, float x1, float y0, float y1, float shift, int a, int col, int bg) {
        Gfx.rrect(g, x0, y0, x1 - x0, y1 - y0, 0, c(a, bg));
        float period = 16f;
        float h = y1 - y0;
        for (float sx = x0 - h - period + (shift % period); sx < x1; sx += period) {
            float xa = sx, xb = sx + period / 2f, xc = sx + period / 2f + h, xd = sx + h;
            float[] p = {clamp(xa, x0, x1), y1, clamp(xb, x0, x1), y1, clamp(xc, x0, x1), y0, clamp(xd, x0, x1), y0};
            // trapezul ramane convex dupa taiere; ignoram bucatile degenerate
            if (p[0] == p[2] && p[4] == p[6]) continue;
            Gfx.poly(g, p, c(a, col));
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void platformMark(GuiGraphics g, AnnounceHud.Banner b, float cx, float cy, float s, int col, int a, double t) {
        AnnounceImages.Tex icon = AnnounceImages.icon(b.platform);
        if (icon != null) {
            int sz = Math.round(s * 2f);
            g.blit(icon.rl, Math.round(cx - sz / 2f), Math.round(cy - sz / 2f), sz, sz, 0f, 0f, icon.w, icon.h, icon.w, icon.h);
        } else {
            AnnounceGlyphs.platform(g, b.platform, cx, cy, s, c(a, col));
        }
    }

    // ---- desen ----

    static void draw(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, float alpha, float progress, double t) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        switch (b.kind) {
            case "YOUTUBE_LIVE":
            case "TIKTOK_LIVE":
            case "TWITCH_LIVE":
            case "KICK_LIVE":
                drawLive(g, b, x, y, w, a, alpha, progress, t);
                break;
            case "FOUNDER":
                drawFounder(g, b, x, y, w, a, progress, t);
                break;
            case "EMERGENCY":
                drawAlert(g, b, x, y, w, a, progress, t);
                break;
            case "SERVER_UPDATE":
            case "MAINTENANCE":
                drawStatus(g, b, x, y, w, a, progress, t);
                break;
            case "UPCOMING_EVENT":
            case "EVENT_STARTING":
            case "EVENT_RESULTS":
                drawEvent(g, b, x, y, w, a, progress, t);
                break;
            default:
                drawNews(g, b, x, y, w, a, progress, t);
                break;
        }
    }

    private static void drawLive(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float alpha, float progress, double t) {
        final float ph = 68f;
        int ac = accent(b.kind);
        float pulse = pulse(b, t, 3.4);
        body(g, x, y, w, ph, a, 9);
        // marginea de accent a platformei
        Gfx.rrect(g, x + 1, y + 10, 2.2f, ph - 20, 1.1f, c(a, ac));
        // zona thumbnail 16:9
        float bx = x + 9, by = y + 7, bw = 96, bh = 54;
        AnnounceImages.Tex th = b.hasThumb ? AnnounceImages.thumb(b.id) : null;
        Gfx.rrect(g, bx, by, bw, bh, 5, c(a, 0x0C0D11));
        if (th != null) {
            g.blit(th.rl, Math.round(bx), Math.round(by), Math.round(bw), Math.round(bh), 0f, 0f, th.w, th.h, th.w, th.h);
            // colturi rotunjite false: o rama subtire acopera marginile
            Gfx.rrect(g, bx, by + bh - 18, bw, 18, 0, 0x00000000, c(a * 150 / 255, 0x000000));
            if (a < 250) Gfx.rrect(g, bx, by, bw, bh, 0, ((255 - a) << 24) | PANEL_TOP);
        } else {
            Gfx.rrect(g, bx, by, bw, bh, 5, c(a * 60 / 255, ac), c(a * 20 / 255, ac));
            platformMark(g, b, bx + bw / 2f, by + bh / 2f + 1, 13f, ac, a, t);
        }
        // indicator pe thumbnail: LIVE (confirmat) sau STREAM (neconfirmat) - nu pretindem LIVE fara confirmare
        float px = bx + 5, py = by + 5;
        if (b.live) {
            float pw = Gfx.width("LIVE", 6f, true) + 4f + 14f;
            Gfx.rrect(g, px, py, pw, 11f, 5.5f, c(a, 0xE02424));
            Gfx.disc(g, px + 6.5f, py + 5.5f, 2.2f + 0.8f * pulse, c(a, 0xFFFFFF));
            Gfx.text(g, "LIVE", px + 12f, py + 8.2f, 6f, c(a, 0xFFFFFF), 0, true, 1.2f);
        } else {
            float pw = Gfx.width("STREAM", 6f, true) + 6f + 10f;
            Gfx.rrect(g, px, py, pw, 11f, 5.5f, c(a * 200 / 255, 0x3A3F4A));
            Gfx.text(g, "STREAM", px + 5f, py + 8.2f, 6f, c(a, 0xFFFFFF), 0, true, 1f);
        }
        if (th != null) platformMark(g, b, bx + bw - 11, by + 11, 6.5f, 0xFFFFFF, a, t);
        // texte
        float tx = x + 118;
        boolean btn = !b.url.isEmpty();
        float tw = w - 118f - (btn ? 118f : 14f);
        String plat = b.platform.isEmpty() ? "TRANSMISIUNE" : tag(b);
        Gfx.text(g, plat, tx, y + 17, 6.2f, c(a, ac), 0, true, 1.3f);
        if (!b.game.isEmpty()) Gfx.text(g, "· " + b.game, tx + Gfx.width(plat, 6.2f, true) + 12f, y + 17, 6.2f, c(a, 0x9AA3B2), 0);
        Gfx.text(g, clip(b.creator, tw, 10.5f, true), tx, y + 31, 10.5f, c(a, 0xFFFFFF), 0, true, 0f);
        List<String> tl = AnnounceHud.wrap(b.title, 7.6f, tw, 1);
        if (!tl.isEmpty()) Gfx.text(g, tl.get(0), tx, y + 43, 7.6f, c(a, 0xE6E9EF), 0);
        List<String> ml = AnnounceHud.wrap(b.text, 6.8f, tw, 1);
        if (!ml.isEmpty()) Gfx.text(g, ml.get(0), tx, y + 54, 6.8f, c(a, 0x9AA3B2), 0);
        if (btn) {
            float bw2 = 104, bh2 = 18;
            float bx2 = x + w - 10 - bw2, by2 = y + (ph - bh2) / 2f;
            float hot = pulse(b, t, 4.0);
            Gfx.rrect(g, bx2, by2, bw2, bh2, 6, c(a, ac));
            Gfx.rrect(g, bx2, by2, bw2, bh2 / 2f, 6, c(a * (40 + (int) (30 * hot)) / 255, 0xFFFFFF), 0);
            Gfx.text(g, "OPEN STREAM", bx2 + 8, by2 + 12f, 6.8f, c(a, DARK), 0, true, 0.6f);
            Gfx.rrect(g, bx2 + bw2 - 22, by2 + 3, 17, 12, 4, c(a * 70 / 255, 0x000000));
            Gfx.text(g, AnnounceClient.keyName(), bx2 + bw2 - 13.5f, by2 + 12f, 6.6f, c(a, DARK), 1, true, 0f);
        }
        progress(g, x, y, w, ph, progress, a, ac);
        // banda de sub panou: creator, platforma, ora publicarii, indicator animat
        float sy = y + ph + 3;
        float sw = w - 16;
        Gfx.rrect(g, x + 8, sy, sw, 14, 7, ((a * 0xD0 / 255) << 24) | 0x0E0F13);
        Gfx.disc(g, x + 18, sy + 7, 2.2f + (b.live ? 0.9f * pulse : 0f), c(a, b.live ? 0xEF4444 : 0x6B7280));
        String strip = b.creator + "  ·  " + (b.platform.isEmpty() ? "stream" : tag(b)) + "  ·  " + b.timeStr + (b.live ? "  ·  ÎN DIRECT" : "");
        Gfx.text(g, clip(strip, sw - 28, 6.2f, false), x + 26, sy + 9.5f, 6.2f, c(a, 0xB4BBC8), 0);
    }

    private static void drawFounder(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float progress, double t) {
        float h = 56f;
        int gold = 0xE9B949;
        body(g, x, y, w, h, a, 10);
        // chenar auriu
        Gfx.rrect(g, x, y, w, 1.6f, 0, c(a, gold));
        Gfx.rrect(g, x, y + h - 1.6f, w, 1.6f, 0, c(a * 170 / 255, 0xB8862B));
        // insigna: disc auriu cu megafon
        float cx = x + 30, cy = y + h / 2f - 1;
        Gfx.disc(g, cx, cy, 20.5f, c(a * 60 / 255, gold));
        Gfx.disc(g, cx, cy, 17f, c(a, gold), c(a, 0xB8862B), 0, 0);
        AnnounceGlyphs.megaphone(g, cx - 0.5f, cy, 9.5f, c(a, DARK));
        float tx = x + 60;
        float tw = w - 60f - 14f;
        Gfx.text(g, tag(b), tx, y + 14, 6.2f, c(a, gold), 0, true, 1.6f);
        Gfx.text(g, b.from.isEmpty() ? "" : b.from, x + w - 12, y + 14, 6.0f, c(a, 0x9AA3B2), 2, false, 0f);
        texts(g, b, tx, y + 29, y + 41, tw, 11f, a, 0xFFFFFF);
        // luciu care trece peste placa (doar cu animatii)
        if (b.anim) {
            float k = (float) ((t * 0.32) % 2.0) - 0.4f;
            float sx = x + k * w;
            float[] p = {clamp(sx, x + 4, x + w - 4), y + h - 2, clamp(sx + 26, x + 4, x + w - 4), y + h - 2, clamp(sx + 46, x + 4, x + w - 4), y + 2, clamp(sx + 20, x + 4, x + w - 4), y + 2};
            if (p[2] > p[0] || p[4] > p[6]) Gfx.poly(g, p, c(a * 26 / 255, 0xFFFFFF));
        }
        progress(g, x, y, w, h, progress, a, gold);
    }

    private static void drawAlert(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float progress, double t) {
        float h = 62f;
        float pulse = pulse(b, t, 7.0);
        Gfx.rrect(g, x - 1, y + 2, w + 2, h + 2, 8, (a * 90 / 255) << 24);
        Gfx.rrect(g, x, y, w, h, 7, ((a * 0xF0 / 255) << 24) | 0x1C0C0E, ((a * 0xF4 / 255) << 24) | 0x0C0506);
        float shift = b.anim ? (float) (t * 26.0) : 0f;
        hazard(g, x + 4, x + w - 4, y + 3, y + 10, shift, a, 0xEF4444, 0x0C0506);
        hazard(g, x + 4, x + w - 4, y + h - 10, y + h - 3, -shift, a, 0xEF4444, 0x0C0506);
        // contur pulsat
        int edge = c((int) (a * (0.35f + 0.5f * pulse)), 0xEF4444);
        Gfx.rrect(g, x, y + 12, 1.6f, h - 24, 0.8f, edge);
        Gfx.rrect(g, x + w - 1.6f, y + 12, 1.6f, h - 24, 0.8f, edge);
        float cx = x + 30, cy = y + h / 2f;
        Gfx.disc(g, cx, cy, 14 + 2 * pulse, c((int) (a * 0.20f * pulse), 0xEF4444));
        AnnounceGlyphs.alert(g, cx, cy, 11f, c(a, 0xEF4444));
        float tx = x + 58;
        float tw = w - 58f - 14f;
        Gfx.text(g, tag(b), tx, y + 24, 6.6f, c((int) (a * (0.7f + 0.3f * pulse)), 0xFF6B6B), 0, true, 1.8f);
        texts(g, b, tx, y + 38, y + 49, tw, 11f, a, 0xFFFFFF);
        progress(g, x, y + 7, w, h, progress, a, 0xEF4444);
    }

    private static void drawStatus(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float progress, double t) {
        float h = 50f;
        boolean maint = "MAINTENANCE".equals(b.kind);
        int ac = accent(b.kind);
        body(g, x, y, w, h, a, 8);
        float ix = x + 8;
        if (maint) {
            // margine de santier pe stanga
            hazard(g, x + 3, x + 11, y + 6, y + h - 6, 0f, a, 0xF59E0B, 0x15130C);
            ix = x + 16;
        } else {
            Gfx.rrect(g, x + 3, y + 8, 2.4f, h - 16, 1.2f, c(a, ac));
        }
        Gfx.rrect(g, ix, y + 6, 38, h - 12, 7, c(a * 40 / 255, ac));
        AnnounceGlyphs.kind(g, b.kind, ix + 19, y + h / 2f, 10f, c(a, ac), t, b.anim);
        float tx = ix + 48;
        float tw = w - (tx - x) - 14f;
        float tg = pill(g, tag(b), tx, y + 7, ac, ac, a);
        if (!b.from.isEmpty()) Gfx.text(g, b.from, x + w - 12, y + 15, 6.0f, c(a, 0x9AA3B2), 2, false, 0f);
        texts(g, b, tx, y + 30, y + 41, tw, 9.5f, a, 0xFFFFFF);
        progress(g, x, y, w, h, progress, a, ac);
    }

    private static void drawEvent(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float progress, double t) {
        float h = 52f;
        int ac = accent(b.kind);
        boolean now = "EVENT_STARTING".equals(b.kind);
        boolean res = "EVENT_RESULTS".equals(b.kind);
        float pulse = pulse(b, t, 5.2);
        body(g, x, y, w, h, a, 9);
        // bloc pictograma (cu raze pentru "incepe acum", auriu pentru rezultate)
        int bc = res ? 0xE9B949 : ac;
        float bx = x + 7, by = y + 6, bw = 44, bh = h - 12;
        Gfx.rrect(g, bx, by, bw, bh, 8, c(a * (now ? (45 + (int) (35 * pulse)) : 40) / 255, bc), c(a * 18 / 255, bc));
        AnnounceGlyphs.kind(g, b.kind, bx + bw / 2f, by + bh / 2f, 10.5f, c(a, bc), t, b.anim);
        float tx = x + 62;
        float tw = w - 62f - 14f;
        float pw = pill(g, tag(b), tx, y + 8, now ? 0xEF4444 : bc, now ? 0xFF8A80 : bc, a);
        if (now) Gfx.disc(g, tx + pw + 7, y + 13.5f, 2f + 1.3f * pulse, c(a, 0xEF4444));
        if (!b.from.isEmpty()) Gfx.text(g, b.from, x + w - 12, y + 16, 6.0f, c(a, 0x9AA3B2), 2, false, 0f);
        texts(g, b, tx, y + 31, y + 42, tw, 9.5f, a, 0xFFFFFF);
        progress(g, x, y, w, h, progress, a, bc);
    }

    private static void drawNews(GuiGraphics g, AnnounceHud.Banner b, float x, float y, float w, int a, float progress, double t) {
        float h = 48f;
        int ac = accent(b.kind);
        boolean imp = "IMPORTANT_NEWS".equals(b.kind);
        boolean soc = "SOCIAL_MEDIA".equals(b.kind);
        float pulse = pulse(b, t, 3.6);
        body(g, x, y, w, h, a, 8);
        if (imp) {
            Gfx.rrect(g, x + 8, y, w - 16, 2.4f, 1.2f, c((int) (a * (0.6f + 0.4f * pulse)), ac));
        } else {
            Gfx.rrect(g, x, y + 8, 3, h - 16, 1.5f, c(a, ac));
        }
        float cx = x + 27, cy = y + h / 2f + (imp ? 1 : 0);
        Gfx.disc(g, cx, cy, 17f, c(a * 36 / 255, ac));
        AnnounceGlyphs.kind(g, b.kind, cx, cy, 9f, c(a, ac), t, b.anim);
        float tx = x + 54;
        float tw = w - 54f - 14f;
        float pw = pill(g, tag(b), tx, y + 6, ac, ac, a);
        if (imp) Gfx.disc(g, tx + pw + 7, y + 11.5f, 2f + 1.2f * pulse, c(a, ac));
        if (soc && !b.url.isEmpty()) {
            String dom = domain(b.url);
            Gfx.text(g, dom + "  [" + AnnounceClient.keyName() + "] DESCHIDE", x + w - 12, y + 14, 6.0f, c(a, ac), 2, true, 0.4f);
        } else if (!b.from.isEmpty()) {
            Gfx.text(g, b.from, x + w - 12, y + 14, 6.0f, c(a, 0x9AA3B2), 2, false, 0f);
        }
        texts(g, b, tx, y + 29, y + 40, tw, 9f, a, 0xFFFFFF);
        progress(g, x, y, w, h, progress, a, ac);
    }

    static String domain(String url) {
        String u = url;
        int i = u.indexOf("://");
        if (i >= 0) u = u.substring(i + 3);
        int s = u.indexOf('/');
        if (s >= 0) u = u.substring(0, s);
        if (u.startsWith("www.")) u = u.substring(4);
        return u;
    }

    static String clip(String s, float max, float size, boolean xl) {
        if (Gfx.width(s, size, xl) <= max) return s;
        String t = s;
        while (t.length() > 1 && Gfx.width(t + "...", size, xl) > max) t = t.substring(0, t.length() - 1);
        return t + "...";
    }
}
