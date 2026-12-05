package ro.solarstudios.flowcity.menu.hub;

import ro.solarstudios.flowcity.menu.MenuLayout.Rect;

/**
 * Asezarea meniului nou (logica pura, in pixeli GUI logici = ecran / scara meniului): bara laterala cu navigarea,
 * zona paginii, panoul din dreapta (doar pe HOME si doar daca incape), bara de jos si dialogul.
 */
public final class HubLayout {
    public static final int NAV = 7;

    public int width;
    public int height;
    public int margin;
    public Rect side;
    public Rect logo;
    public Rect[] nav = new Rect[NAV];
    public Rect content;
    public Rect right;
    public Rect bar;
    public Rect dialog;

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static HubLayout compute(int w, int h, boolean wantRight) {
        HubLayout l = new HubLayout();
        l.width = w;
        l.height = h;
        int m = clamp(w / 50, 8, 22);
        l.margin = m;
        int barH = clamp(h / 24, 14, 20);
        l.bar = new Rect(0, h - barH, w, barH);

        int sideW = clamp(w * 19 / 100, 150, 220);
        l.side = new Rect(0, 0, sideW, h - barH);

        int logoS = clamp(h / 11, 26, 44);
        l.logo = new Rect(m, m, logoS, logoS);

        // navigare: 5 sus (HOME..SETTINGS), 2 jos (DISCORD, QUIT)
        int top = l.logo.bottom() + 16;
        int bottom = l.side.bottom() - 10;
        int avail = Math.max(1, bottom - top);
        int itemH = clamp((avail - 14) / NAV, 20, 32);
        int gap = Math.max(1, Math.min(4, (avail - NAV * itemH - 8) / (NAV - 1)));
        int x = 10;
        int wI = sideW - 20;
        for (int i = 0; i < 5; i++) l.nav[i] = new Rect(x, top + i * (itemH + gap), wI, itemH);
        l.nav[6] = new Rect(x, bottom - itemH, wI, itemH);
        l.nav[5] = new Rect(x, bottom - 2 * itemH - gap, wI, itemH);

        int cx = sideW + m;
        int cy = m;
        int rightW = 0;
        boolean showRight = wantRight && w - cx - m >= 520;
        if (showRight) rightW = clamp(w * 25 / 100, 190, 250);
        int cw = w - cx - m - (showRight ? rightW + 12 : 0);
        int ch = l.bar.y - cy - 8;
        l.content = new Rect(cx, cy, cw, ch);
        l.right = showRight ? new Rect(w - m - rightW, cy, rightW, ch) : new Rect(w - m, cy, 0, 0);

        int dw = clamp(w * 40 / 100, 230, 340);
        int dh = 116;
        l.dialog = new Rect((w - dw) / 2, Math.max(0, (h - dh) / 2), Math.min(dw, w), Math.min(dh, h));
        return l;
    }
}
