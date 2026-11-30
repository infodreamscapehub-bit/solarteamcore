package ro.solarstudios.flowcity.client.fadmin;

import java.util.function.IntPredicate;

/** Logica pura (fara desen) a cadrului FAdmin: geometrie, categorii vizibile, notificari necitite. Testata unitar. */
public final class FAdminLayout {
    public static final int HEADER_H = 30;
    public static final int STATUS_H = 14;
    public static final int NAV_W = 128;
    public static final int NAV_W_MIN = 34;

    private FAdminLayout() {
    }

    /** {x, y, w, h} al zonei de continut in interiorul ferestrei (px,py,pw,ph). Niciodata dimensiuni negative. */
    public static int[] content(int px, int py, int pw, int ph, int navW) {
        int x = px + navW + 14;
        int y = py + HEADER_H + 10;
        int w = Math.max(0, pw - navW - 28);
        int h = Math.max(0, ph - HEADER_H - STATUS_H - 20);
        return new int[] {x, y, w, h};
    }

    /** Cate sectiuni dintr-o categorie sunt permise. */
    public static int visibleCount(int[] sections, IntPredicate allowed) {
        int n = 0;
        for (int s : sections) if (allowed.test(s)) n++;
        return n;
    }

    /** Fiecare sectiune 0..count-1 apare in exact o categorie. */
    public static boolean coversExactlyOnce(int[][] cats, int count) {
        int[] seen = new int[count];
        for (int[] c : cats) for (int s : c) {
            if (s < 0 || s >= count) return false;
            seen[s]++;
        }
        for (int v : seen) if (v != 1) return false;
        return true;
    }

    /** Notificari mai noi decat momentul ultimei citiri. */
    public static int unread(long[] timestamps, long readUpTo) {
        int n = 0;
        for (long t : timestamps) if (t > readUpTo) n++;
        return n;
    }

    public static String badge(int n) {
        return n <= 0 ? "" : n > 9 ? "9+" : String.valueOf(n);
    }

    /** Latimea animata a barii laterale (0 = deschisa, 1 = ingustata). */
    public static int navWidth(float collapsed) {
        float c = Math.max(0f, Math.min(1f, collapsed));
        return Math.round(NAV_W + (NAV_W_MIN - NAV_W) * c);
    }
}
