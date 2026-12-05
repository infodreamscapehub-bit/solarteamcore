package ro.solarstudios.flowcity.menu.hub;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuUi;

/** Elementele de interfata comune paginilor: decupare, toggle, slider, bara de derulare, chip, iconite. */
public final class Ui {
    private Ui() {}

    /** Fereastra de decupare (scissor) in coordonate logice; se inchide cu {@link #clipEnd}. scale = scara meniului. */
    public static void clip(GuiGraphics g, float scale, float x, float y, float w, float h) {
        g.flush();
        Minecraft mc = Minecraft.getInstance();
        double gs = mc.getWindow().getGuiScale() * scale;
        int fbH = mc.getWindow().getHeight();
        int px = (int) Math.floor(x * gs);
        int pw = (int) Math.ceil(w * gs);
        int ph = (int) Math.ceil(h * gs);
        int py = fbH - (int) Math.ceil((y + h) * gs);
        RenderSystem.enableScissor(Math.max(0, px), Math.max(0, py), Math.max(0, pw), Math.max(0, ph));
    }

    public static void clipEnd(GuiGraphics g) {
        g.flush();
        RenderSystem.disableScissor();
    }

    public static int withAlpha(int argb, float a) {
        int al = Math.round(((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** Intrerupator: pastila cu bila; on = accent. */
    public static void toggle(GuiGraphics g, float x, float y, boolean on, float anim, boolean hot) {
        float w = 28f;
        float h = 14f;
        int track = Gfx.mixArgb(0xFF1B2A3D, MenuUi.CYAN, anim * 0.85f);
        Gfx.rrect(g, x, y, w, h, 7f, hot ? Gfx.mixArgb(track, 0xFFFFFFFF, 0.12f) : track);
        Gfx.disc(g, x + 7f + (w - 14f) * anim, y + h / 2f, 5f, on ? 0xFFFFFFFF : 0xFF9DB0C4);
    }

    /** Slider orizontal 0..1. */
    public static void slider(GuiGraphics g, float x, float y, float w, float frac, boolean hot) {
        Gfx.rrect(g, x, y + 5f, w, 4f, 2f, 0xFF1B2A3D);
        Gfx.rrect(g, x, y + 5f, Math.max(4f, w * frac), 4f, 2f, MenuUi.CYAN);
        Gfx.disc(g, x + w * frac, y + 7f, hot ? 6f : 5f, 0xFFFFFFFF);
    }

    /** Etichetă colorată (categorie / stare) cu fundal discret. Returnează lățimea. */
    public static float chip(GuiGraphics g, String s, float x, float y, int color) {
        float size = 5.4f;
        float tw = Gfx.width(s, size, true) + 0.8f * (s.length() - 1);
        float w = tw + 12f;
        Gfx.rrect(g, x, y, w, 11f, 3f, withAlpha(color, 0.18f));
        Gfx.rrect(g, x, y, 2f, 11f, 0f, color);
        Gfx.text(g, s, x + 7f, y + 7.9f, size, color, 0, true, 0.8f);
        return w;
    }

    /** Bara de derulare verticala (decor + pozitia); offset/max in pixeli. */
    public static void scrollbar(GuiGraphics g, float x, float y, float h, float offset, float max, float viewport) {
        if (max <= 0f) return;
        Gfx.rrect(g, x, y, 3f, h, 1.5f, 0x20FFFFFF);
        float th = Math.max(18f, h * viewport / (viewport + max));
        float ty = y + (h - th) * Math.max(0f, Math.min(1f, offset / max));
        Gfx.rrect(g, x, ty, 3f, th, 1.5f, 0x70FFFFFF);
    }

    // ------------------------------------------------------------------ iconite (desenate din forme, fara texturi)

    public static void icon(GuiGraphics g, int kind, float cx, float cy, int c) {
        switch (kind) {
            case 0: // home
                Gfx.poly(g, new float[] {cx - 6f, cy - 0.5f, cx, cy - 6f, cx + 6f, cy - 0.5f}, c);
                Gfx.rrect(g, cx - 4.2f, cy - 0.5f, 8.4f, 6.3f, 0.8f, c);
                Gfx.rrect(g, cx - 1.2f, cy + 2f, 2.4f, 3.8f, 0f, 0xFF0A1420);
                break;
            case 1: // play
                Gfx.poly(g, new float[] {cx - 3.6f, cy - 5.2f, cx + 5.4f, cy, cx - 3.6f, cy + 5.2f}, c);
                break;
            case 2: // news
                Gfx.rrect(g, cx - 6f, cy - 5f, 12f, 10f, 1.5f, c);
                Gfx.rrect(g, cx - 4f, cy - 3f, 5f, 3f, 0f, 0xFF0A1420);
                Gfx.rrect(g, cx - 4f, cy + 1f, 8f, 1.2f, 0f, 0xFF0A1420);
                Gfx.rrect(g, cx + 2f, cy - 3f, 2f, 1.2f, 0f, 0xFF0A1420);
                Gfx.rrect(g, cx + 2f, cy - 0.8f, 2f, 1.2f, 0f, 0xFF0A1420);
                break;
            case 3: // changelog (cronologie)
                Gfx.rrect(g, cx - 4.6f, cy - 6f, 1.4f, 12f, 0f, c);
                for (int i = 0; i < 3; i++) {
                    Gfx.disc(g, cx - 3.9f, cy - 4.2f + i * 4.2f, 1.9f, c);
                    Gfx.rrect(g, cx - 0.8f, cy - 4.9f + i * 4.2f, 6.2f, 1.4f, 0.7f, c);
                }
                break;
            case 4: // settings
                Gfx.ring(g, cx, cy, 2.6f, 4.4f, c, c);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4.0;
                    float ca = (float) Math.cos(a);
                    float sa = (float) Math.sin(a);
                    Gfx.line(g, cx + ca * 4.4f, cy + sa * 4.4f, cx + ca * 6.4f, cy + sa * 6.4f, 1.8f, c);
                }
                break;
            case 5: // discord (balon cu doi ochi)
                Gfx.rrect(g, cx - 6.4f, cy - 4.4f, 12.8f, 9f, 3.2f, c);
                Gfx.poly(g, new float[] {cx - 3.2f, cy + 3.5f, cx - 4.8f, cy + 6.3f, cx - 0.5f, cy + 4.4f}, c);
                Gfx.disc(g, cx - 2.2f, cy - 0.2f, 1.3f, 0xFF0A1420);
                Gfx.disc(g, cx + 2.2f, cy - 0.2f, 1.3f, 0xFF0A1420);
                break;
            default: // power
                Gfx.ring(g, cx, cy + 0.6f, 3.7f, 5.2f, c, c);
                Gfx.rrect(g, cx - 3f, cy - 6.6f, 6f, 5.4f, 0f, 0xFF0A1420);
                Gfx.rrect(g, cx - 0.8f, cy - 6.4f, 1.6f, 6.4f, 0.8f, c);
                break;
        }
    }

    /** "2026-12-05" -> "05.12.2026"; orice altceva ramane neschimbat. */
    public static String date(String d) {
        if (d != null && d.matches("\\d{4}-\\d{2}-\\d{2}.*")) return d.substring(8, 10) + "." + d.substring(5, 7) + "." + d.substring(0, 4);
        return d == null ? "" : d;
    }

    /** "acum 3 min" pentru un moment in trecut (ms). */
    public static String ago(long at) {
        if (at <= 0) return "niciodată";
        long s = Math.max(0, (System.currentTimeMillis() - at) / 1000);
        if (s < 60) return "acum câteva secunde";
        if (s < 3600) return "acum " + (s / 60) + " min";
        return "acum " + (s / 3600) + " h";
    }
}
