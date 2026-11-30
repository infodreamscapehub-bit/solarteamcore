package ro.solarstudios.flowcity.kits;

import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Forme si culori proprii meniului de kituri FlowCity (bleumarin, cyan + portocaliu, colturi taiate). Doar desen, fara logica. */
final class KitUi {
    private KitUi() {}

    static final int NAVY = 0xFF08111F;
    static final int NAVY2 = 0xFF0D1A2E;
    static final int NAVY3 = 0xFF132340;
    static final int CYAN = 0xFF22D3EE;
    static final int ORANGE = 0xFFFF8A2A;
    static final int RED = 0xFFE5484D;
    static final int TEXT = 0xFFF2F7FF;
    static final int MUTED = 0xFF8FA3BF;
    static final int FAINT = 0xFF56677F;
    static final int GOLD = 0xFFF5B942;
    static final int VIOLET = 0xFFA78BFA;

    /** Dreptunghi cu doua colturi taiate (stanga-jos si dreapta-sus): forma "FlowCity". */
    static void cut(GuiGraphics g, float x, float y, float w, float h, float c, int color) {
        Gfx.poly(g, new float[] {x, y, x + w - c, y, x + w, y + c, x + w, y + h, x + c, y + h, x, y + h - c}, color);
    }

    /** Contur de 'lw' pixeli: forma exterioara in culoarea liniei, apoi cea interioara in culoarea de umplere. */
    static void cutBox(GuiGraphics g, float x, float y, float w, float h, float c, int line, int fill, float lw) {
        cut(g, x, y, w, h, c, line);
        cut(g, x + lw, y + lw, w - 2 * lw, h - 2 * lw, Math.max(0.5f, c - lw * 0.6f), fill);
    }

    /** Paralelogram (panou secundar inclinat, estompat, din spatele celui central). */
    static void skew(GuiGraphics g, float x, float y, float w, float h, float k, int color) {
        Gfx.poly(g, new float[] {x + k, y, x + w + k, y, x + w - k, y + h, x - k, y + h}, color);
    }

    static int a(int argb, int alpha) {
        return FTheme.alpha(argb, Math.max(0, Math.min(255, alpha)));
    }

    static int rarityColor(String r) {
        if ("legendary".equals(r)) return GOLD;
        if ("epic".equals(r)) return VIOLET;
        if ("rare".equals(r)) return CYAN;
        return MUTED;
    }

    static String rarityLabel(String r) {
        if ("legendary".equals(r)) return "LEGENDAR";
        if ("epic".equals(r)) return "EPIC";
        if ("rare".equals(r)) return "RAR";
        return "COMUN";
    }

    /** Sigla FlowCity (proprie): doua benzi inclinate, cyan + portocaliu. */
    static void logo(GuiGraphics g, float x, float y, float s) {
        Gfx.poly(g, new float[] {x + s * 0.18f, y, x + s * 0.78f, y, x + s * 0.62f, y + s * 0.34f, x + s * 0.02f, y + s * 0.34f}, CYAN);
        Gfx.poly(g, new float[] {x + s * 0.38f, y + s * 0.44f, x + s * 0.98f, y + s * 0.44f, x + s * 0.82f, y + s * 0.78f, x + s * 0.22f, y + s * 0.78f}, ORANGE);
    }
}
