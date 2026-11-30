package ro.solarstudios.flowcity.menu;

import java.util.List;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Paleta si elementele comune ale meniului FlowCity: sticla discreta, accent cyan + portocaliu, text Inter. */
public final class MenuUi {
    private MenuUi() {}

    public static final int CYAN = 0xFF38C8E8;
    public static final int ORANGE = 0xFFFF8A3D;
    public static final int TEXT = 0xFFEAF2FA;
    public static final int MUTED = 0xFF9DB0C4;
    public static final int FAINT = 0xFF63768B;
    public static final int GOOD = 0xFF5FD38D;
    public static final int BAD = 0xFFF0584C;
    public static final int WARN = 0xFFE9A23B;
    public static final int GLASS = 0xB00A1420;
    public static final int GLASS_HI = 0xC8142234;
    public static final int EDGE = 0x2CFFFFFF;

    public static boolean inside(double mx, double my, double x, double y, double w, double h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Masura pentru TextFit: latimea reala a textului Inter la marimea data. */
    public static TextFit.Measure measure(float size, boolean xl) {
        return s -> Gfx.width(s, size, xl);
    }

    public static String clip(String s, float size, boolean xl, float maxW) {
        return TextFit.clip(s, maxW, measure(size, xl));
    }

    public static List<String> wrap(String s, float size, float maxW) {
        return TextFit.wrap(s, maxW, measure(size, false));
    }

    /** Panou de sticla: fundal translucid, margine fina, linie de accent sus. */
    public static void glass(GuiGraphics g, float x, float y, float w, float h, int accent) {
        if (w <= 0 || h <= 0) return;
        Gfx.rrect(g, x, y, w, h, 5f, GLASS_HI, GLASS);
        Gfx.rrect(g, x, y, w, 1f, 0f, EDGE);
        Gfx.rrect(g, x, y + h - 1f, w, 1f, 0f, 0x14FFFFFF);
        if (accent != 0) Gfx.rrect(g, x + 10f, y, Math.min(34f, w - 20f), 1.5f, 0f, accent);
    }

    /** Buton plat: rand discret, accent la hover/selectat; primary = bara portocalie, danger = rosu. */
    public static void button(GuiGraphics g, String label, float x, float y, float w, float h, boolean enabled, boolean hot,
                              boolean primary, int accent) {
        int bg = !enabled ? 0x60101A28 : (hot ? 0xDC1D3248 : 0xA00E1826);
        Gfx.rrect(g, x, y, w, h, 4f, bg);
        Gfx.rrect(g, x, y, w, 1f, 0f, hot && enabled ? 0x40FFFFFF : EDGE);
        int bar = !enabled ? 0x30FFFFFF : accent;
        Gfx.rrect(g, x, y + 3f, hot && enabled ? 3f : 2f, h - 6f, 0f, bar);
        float size = Math.max(6.6f, Math.min(8.6f, h * 0.3f));
        int fg = !enabled ? FAINT : (hot ? 0xFFFFFFFF : (primary ? TEXT : 0xFFCBD7E4));
        Gfx.text(g, clip(label, size, true, w - 24f), x + 14f, y + h / 2f + size * 0.36f, size, fg, 0, true, 0.8f);
    }

    /** Ceva mic si mut: eticheta de panou. */
    public static void label(GuiGraphics g, String s, float x, float y) {
        Gfx.text(g, s, x, y, 6f, FAINT, 0, true, 1.4f);
    }
}
