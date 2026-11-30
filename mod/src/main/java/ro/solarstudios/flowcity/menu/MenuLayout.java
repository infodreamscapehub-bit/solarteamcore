package ro.solarstudios.flowcity.menu;

/**
 * Asezarea meniului principal in functie de dimensiunea ecranului (in pixeli GUI, deci tine cont de scara interfetei).
 * Logica pura, testata pentru 16:9, 16:10 si 21:9 la scarile 1-4. Zonele nu se suprapun si raman in ecran; panoul de
 * stiri dispare cand nu mai incape (inaltime 0), nu se taie.
 */
public final class MenuLayout {
    public static final int BUTTONS = 4;

    public static final class Rect {
        public final int x;
        public final int y;
        public final int w;
        public final int h;

        public Rect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = Math.max(0, w);
            this.h = Math.max(0, h);
        }

        public int right() {
            return x + w;
        }

        public int bottom() {
            return y + h;
        }

        public boolean empty() {
            return w <= 0 || h <= 0;
        }

        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }

        public boolean intersects(Rect o) {
            if (empty() || o.empty()) return false;
            return x < o.right() && o.x < right() && y < o.bottom() && o.y < bottom();
        }

        @Override
        public String toString() {
            return "[" + x + "," + y + " " + w + "x" + h + "]";
        }
    }

    public int width;
    public int height;
    public int margin;
    public Rect logo;
    /** Zona antetului din stanga (logo + titlu). */
    public Rect header;
    public Rect[] buttons = new Rect[BUTTONS];
    public Rect gear;
    public Rect status;
    public Rect news;
    public Rect greeting;
    public Rect bar;
    public Rect dialog;

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static MenuLayout compute(int w, int h) {
        MenuLayout l = new MenuLayout();
        l.width = w;
        l.height = h;
        int m = clamp(w / 40, 8, 36);
        l.margin = m;
        int barH = clamp(h / 28, 14, 20);
        l.bar = new Rect(0, h - barH, w, barH);

        int gap = 12;
        int avail = w - 2 * m - gap;
        int leftW = clamp(w * 26 / 100, 150, 290);
        int rightW = clamp(w * 27 / 100, 168, 270);
        if (leftW + rightW > avail) {
            leftW = (int) (avail * 0.46);
            rightW = avail - leftW;
        }

        int logoS = clamp(h / 9, 26, 60);
        l.logo = new Rect(m, m, logoS, logoS);
        l.header = new Rect(m, m, leftW, logoS);

        int btnH = clamp(h / 13, 22, 34);
        int bg = clamp(btnH / 4, 5, 9);
        int total = BUTTONS * btnH + (BUTTONS - 1) * bg;
        int top = l.header.bottom() + 14;
        int bottom = l.bar.y - 8;
        int y0 = (top + bottom) / 2 - total / 2 + 8;
        y0 = Math.max(top, y0);
        if (y0 + total > bottom) y0 = Math.max(l.header.bottom() + 4, bottom - total);
        for (int i = 0; i < BUTTONS; i++) l.buttons[i] = new Rect(m, y0 + i * (btnH + bg), leftW, btnH);

        int rx = w - m - rightW;
        int gearS = 18;
        l.gear = new Rect(w - m - gearS, m, gearS, gearS);

        int py = m + gearS + 8;
        int limit = l.bar.y - 8;
        int avH = Math.max(0, limit - py);
        int statusH = 88;
        int greetH = 44;
        int pg = 6;
        int newsMin = 60;
        int newsH = avH - statusH - greetH - 2 * pg;
        if (newsH >= newsMin) {
            newsH = Math.min(newsH, 170);
            l.status = new Rect(rx, py, rightW, statusH);
            l.news = new Rect(rx, py + statusH + pg, rightW, newsH);
            l.greeting = new Rect(rx, l.news.bottom() + pg, rightW, greetH);
        } else if (avH >= statusH + greetH + pg) {
            l.status = new Rect(rx, py, rightW, statusH);
            l.news = new Rect(rx, py + statusH + pg, rightW, 0);
            l.greeting = new Rect(rx, py + statusH + pg, rightW, greetH);
        } else if (avH >= statusH) {
            l.status = new Rect(rx, py, rightW, statusH);
            l.news = new Rect(rx, py, rightW, 0);
            l.greeting = new Rect(rx, py, rightW, 0);
        } else {
            l.status = new Rect(rx, py, rightW, 0);
            l.news = new Rect(rx, py, rightW, 0);
            l.greeting = new Rect(rx, py, rightW, 0);
        }

        int dw = clamp(w * 40 / 100, 220, 340);
        int dh = 112;
        l.dialog = new Rect((w - dw) / 2, Math.max(0, (h - dh) / 2), Math.min(dw, w), Math.min(dh, h));
        return l;
    }
}
