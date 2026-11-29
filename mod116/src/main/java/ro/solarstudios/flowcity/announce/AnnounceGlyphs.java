package ro.solarstudios.flowcity.announce;

import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Pictogramele anunturilor, ORIGINALE (desenate din forme, fara imagini si fara logo-uri de marca): un simbol generic per platforma
 * (video, nota muzicala, controller, fulger) si cate unul per tip de anunt. Logo-urile oficiale ale platformelor nu sunt recreate aici:
 * le pune ownerul in announce-icons/ pe server, iar clientul le foloseste in locul acestor simboluri (vezi AnnounceImages).
 * Toate pictogramele sunt centrate in (cx, cy), "s" = semi-latimea aproximativa.
 */
final class AnnounceGlyphs {
    private AnnounceGlyphs() {}

    private static final int DARK = 0xFF14161B;

    private static int rgb(int argb, int a) {
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Simbolul generic al unei platforme de transmisiune. */
    static void platform(GuiGraphics g, String platform, float cx, float cy, float s, int col) {
        switch (platform == null ? "" : platform) {
            case "YOUTUBE":
                Gfx.ring(g, cx, cy, s * 0.72f, s, col, col);
                Gfx.poly(g, new float[] {cx - s * 0.26f, cy - s * 0.44f, cx - s * 0.26f, cy + s * 0.44f, cx + s * 0.5f, cy}, col);
                break;
            case "TIKTOK":
                Gfx.disc(g, cx - s * 0.32f, cy + s * 0.55f, s * 0.38f, col);
                Gfx.rrect(g, cx - s * 0.02f, cy - s * 0.9f, s * 0.22f, s * 1.55f, 0.5f, col);
                Gfx.poly(g, new float[] {cx + s * 0.18f, cy - s * 0.9f, cx + s * 0.78f, cy - s * 0.5f, cx + s * 0.18f, cy - s * 0.1f}, col);
                break;
            case "TWITCH":
                Gfx.rrect(g, cx - s, cy - s * 0.52f, s * 2f, s * 1.04f, s * 0.42f, col);
                Gfx.rrect(g, cx - s * 0.92f, cy + s * 0.2f, s * 0.5f, s * 0.78f, s * 0.2f, col);
                Gfx.rrect(g, cx + s * 0.42f, cy + s * 0.2f, s * 0.5f, s * 0.78f, s * 0.2f, col);
                Gfx.rrect(g, cx - s * 0.68f, cy - s * 0.12f, s * 0.5f, s * 0.16f, 0.3f, DARK);
                Gfx.rrect(g, cx - s * 0.51f, cy - s * 0.3f, s * 0.16f, s * 0.5f, 0.3f, DARK);
                Gfx.disc(g, cx + s * 0.35f, cy - s * 0.12f, s * 0.12f, DARK);
                Gfx.disc(g, cx + s * 0.62f, cy + s * 0.08f, s * 0.12f, DARK);
                break;
            case "KICK":
                Gfx.poly(g, new float[] {cx + s * 0.2f, cy - s, cx - s * 0.62f, cy + s * 0.2f, cx + s * 0.1f, cy + s * 0.2f}, col);
                Gfx.poly(g, new float[] {cx - s * 0.1f, cy - s * 0.2f, cx + s * 0.62f, cy - s * 0.2f, cx - s * 0.2f, cy + s}, col);
                break;
            default:
                bubble(g, cx, cy, s, col);
                break;
        }
    }

    /** Pictograma unui tip de anunt (cheia = numele tipului din server). */
    static void kind(GuiGraphics g, String kind, float cx, float cy, float s, int col, double t, boolean anim) {
        float rot = anim ? (float) ((t * 40.0) % 360.0) : 0f;
        switch (kind == null ? "" : kind) {
            case "FOUNDER":
                megaphone(g, cx, cy, s, col);
                break;
            case "COMMUNITY":
                people(g, cx, cy, s, col);
                break;
            case "IMPORTANT_NEWS":
                newspaper(g, cx, cy, s, col);
                break;
            case "UPCOMING_EVENT":
                calendar(g, cx, cy, s, col);
                break;
            case "EVENT_STARTING":
                burst(g, cx, cy, s, col, rot);
                break;
            case "EVENT_RESULTS":
                trophy(g, cx, cy, s, col);
                break;
            case "SERVER_UPDATE":
                update(g, cx, cy, s, col, rot * 3f);
                break;
            case "MAINTENANCE":
                gear(g, cx, cy, s, col, rot);
                break;
            case "EMERGENCY":
                alert(g, cx, cy, s, col);
                break;
            case "SOCIAL_MEDIA":
                bubble(g, cx, cy, s, col);
                break;
            case "YOUTUBE_LIVE":
                platform(g, "YOUTUBE", cx, cy, s, col);
                break;
            case "TIKTOK_LIVE":
                platform(g, "TIKTOK", cx, cy, s, col);
                break;
            case "TWITCH_LIVE":
                platform(g, "TWITCH", cx, cy, s, col);
                break;
            case "KICK_LIVE":
                platform(g, "KICK", cx, cy, s, col);
                break;
            default:
                bubble(g, cx, cy, s, col);
                break;
        }
    }

    static void megaphone(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.poly(g, new float[] {cx - s * 0.9f, cy - s * 0.3f, cx - s * 0.2f, cy - s * 0.3f, cx - s * 0.2f, cy + s * 0.3f, cx - s * 0.9f, cy + s * 0.3f}, col);
        Gfx.poly(g, new float[] {cx - s * 0.2f, cy - s * 0.3f, cx + s * 0.7f, cy - s * 0.9f, cx + s * 0.7f, cy + s * 0.9f, cx - s * 0.2f, cy + s * 0.3f}, col);
        Gfx.rrect(g, cx - s * 0.7f, cy + s * 0.3f, s * 0.3f, s * 0.62f, 0.6f, col);
        Gfx.line(g, cx + s * 0.95f, cy - s * 0.35f, cx + s * 1.15f, cy - s * 0.5f, Math.max(1f, s * 0.14f), col);
        Gfx.line(g, cx + s * 0.95f, cy + s * 0.35f, cx + s * 1.15f, cy + s * 0.5f, Math.max(1f, s * 0.14f), col);
    }

    static void people(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.disc(g, cx, cy - s * 0.42f, s * 0.34f, col);
        Gfx.poly(g, new float[] {cx - s * 0.62f, cy + s * 0.9f, cx - s * 0.42f, cy + s * 0.15f, cx + s * 0.42f, cy + s * 0.15f, cx + s * 0.62f, cy + s * 0.9f}, col);
        int dim = rgb(col, 150);
        Gfx.disc(g, cx - s * 0.85f, cy - s * 0.2f, s * 0.24f, dim);
        Gfx.disc(g, cx + s * 0.85f, cy - s * 0.2f, s * 0.24f, dim);
        Gfx.poly(g, new float[] {cx - s * 1.1f, cy + s * 0.7f, cx - s * 1.0f, cy + s * 0.2f, cx - s * 0.7f, cy + s * 0.2f, cx - s * 0.7f, cy + s * 0.7f}, dim);
        Gfx.poly(g, new float[] {cx + s * 1.1f, cy + s * 0.7f, cx + s * 1.0f, cy + s * 0.2f, cx + s * 0.7f, cy + s * 0.2f, cx + s * 0.7f, cy + s * 0.7f}, dim);
    }

    static void newspaper(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.rrect(g, cx - s * 0.95f, cy - s * 0.8f, s * 1.9f, s * 1.6f, s * 0.2f, col);
        Gfx.rrect(g, cx - s * 0.7f, cy - s * 0.55f, s * 0.7f, s * 0.55f, 0.5f, DARK);
        Gfx.rrect(g, cx + s * 0.1f, cy - s * 0.55f, s * 0.6f, s * 0.14f, 0.3f, DARK);
        Gfx.rrect(g, cx + s * 0.1f, cy - s * 0.27f, s * 0.6f, s * 0.14f, 0.3f, DARK);
        Gfx.rrect(g, cx - s * 0.7f, cy + s * 0.15f, s * 1.4f, s * 0.14f, 0.3f, DARK);
        Gfx.rrect(g, cx - s * 0.7f, cy + s * 0.43f, s * 1.0f, s * 0.14f, 0.3f, DARK);
    }

    static void calendar(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.rrect(g, cx - s * 0.9f, cy - s * 0.78f, s * 1.8f, s * 1.7f, s * 0.2f, rgb(col, 70));
        Gfx.rrect(g, cx - s * 0.9f, cy - s * 0.78f, s * 1.8f, s * 0.55f, s * 0.2f, col);
        Gfx.rrect(g, cx - s * 0.55f, cy - s * 1.0f, s * 0.2f, s * 0.46f, 0.5f, col);
        Gfx.rrect(g, cx + s * 0.35f, cy - s * 1.0f, s * 0.2f, s * 0.46f, 0.5f, col);
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 3; c++) Gfx.rrect(g, cx - s * 0.62f + c * s * 0.5f, cy + s * 0.05f + r * s * 0.42f, s * 0.3f, s * 0.26f, 0.4f, col);
        }
    }

    static void burst(GuiGraphics g, float cx, float cy, float s, int col, float rot) {
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(rot + i * 45.0);
            float x0 = cx + (float) Math.cos(a) * s * 0.55f;
            float y0 = cy + (float) Math.sin(a) * s * 0.55f;
            float x1 = cx + (float) Math.cos(a) * s * (i % 2 == 0 ? 1.05f : 0.85f);
            float y1 = cy + (float) Math.sin(a) * s * (i % 2 == 0 ? 1.05f : 0.85f);
            Gfx.line(g, x0, y0, x1, y1, Math.max(1.1f, s * 0.16f), col);
        }
        Gfx.disc(g, cx, cy, s * 0.36f, col);
    }

    static void trophy(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.poly(g, new float[] {cx - s * 0.7f, cy - s * 0.85f, cx + s * 0.7f, cy - s * 0.85f, cx + s * 0.48f, cy + s * 0.15f, cx - s * 0.48f, cy + s * 0.15f}, col);
        FUi.arcStroke(g, cx - s * 0.72f, cy - s * 0.45f, s * 0.3f, 180f, 360f, Math.max(1f, s * 0.14f), col);
        FUi.arcStroke(g, cx + s * 0.72f, cy - s * 0.45f, s * 0.3f, 0f, 180f, Math.max(1f, s * 0.14f), col);
        Gfx.rrect(g, cx - s * 0.13f, cy + s * 0.15f, s * 0.26f, s * 0.42f, 0.4f, col);
        Gfx.rrect(g, cx - s * 0.5f, cy + s * 0.57f, s * 1.0f, s * 0.26f, s * 0.1f, col);
    }

    static void update(GuiGraphics g, float cx, float cy, float s, int col, float rot) {
        float w = Math.max(1.3f, s * 0.2f);
        float a0 = rot;
        float a1 = rot + 290f;
        FUi.arcStroke(g, cx, cy, s * 0.72f, a0, a1, w, col);
        double a = Math.toRadians(a1 - 90.0);
        float ex = cx + (float) Math.cos(a) * s * 0.72f;
        float ey = cy + (float) Math.sin(a) * s * 0.72f;
        // varful sagetii, orientat pe tangenta
        double tg = a + Math.PI / 2.0;
        float tx = (float) Math.cos(tg), ty = (float) Math.sin(tg);
        float nx = -ty, ny = tx;
        Gfx.poly(g, new float[] {ex + tx * s * 0.5f, ey + ty * s * 0.5f, ex + nx * s * 0.42f, ey + ny * s * 0.42f, ex - nx * s * 0.42f, ey - ny * s * 0.42f}, col);
    }

    static void gear(GuiGraphics g, float cx, float cy, float s, int col, float rot) {
        float w = Math.max(1.2f, s * 0.3f);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(rot + i * 45.0);
            Gfx.line(g, cx + (float) Math.cos(a) * s * 0.62f, cy + (float) Math.sin(a) * s * 0.62f,
                cx + (float) Math.cos(a) * s * 1.0f, cy + (float) Math.sin(a) * s * 1.0f, w, col);
        }
        FUi.ringStroke(g, cx, cy, s * 0.55f, Math.max(1.4f, s * 0.3f), col);
        Gfx.disc(g, cx, cy, s * 0.18f, col);
    }

    static void alert(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.poly(g, new float[] {cx, cy - s, cx + s, cy + s * 0.8f, cx - s, cy + s * 0.8f}, col);
        Gfx.rrect(g, cx - s * 0.08f, cy - s * 0.35f, s * 0.16f, s * 0.6f, 0.4f, DARK);
        Gfx.disc(g, cx, cy + s * 0.5f, s * 0.1f, DARK);
    }

    static void bubble(GuiGraphics g, float cx, float cy, float s, int col) {
        Gfx.rrect(g, cx - s, cy - s * 0.78f, s * 2f, s * 1.4f, s * 0.45f, col);
        Gfx.poly(g, new float[] {cx - s * 0.5f, cy + s * 0.5f, cx - s * 0.1f, cy + s * 0.5f, cx - s * 0.62f, cy + s}, col);
        for (int i = -1; i <= 1; i++) Gfx.disc(g, cx + i * s * 0.42f, cy - s * 0.08f, s * 0.12f, DARK);
    }
}
