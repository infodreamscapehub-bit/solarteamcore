package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;

class MenuLayoutTest {
    /** Rezolutii reale (16:9, 16:10, 21:9, 32:9) la scarile GUI 1..4, in pixeli GUI. */
    private static List<int[]> sizes() {
        int[][] res = {{1920, 1080}, {1920, 1200}, {2560, 1080}, {1366, 768}, {1280, 720}, {3440, 1440}, {854, 480}};
        List<int[]> out = new ArrayList<>();
        for (int[] r : res) {
            for (int s = 1; s <= 4; s++) {
                int w = (int) Math.ceil(r[0] / (double) s);
                int h = (int) Math.ceil(r[1] / (double) s);
                if (w >= 420 && h >= 235) out.add(new int[] {w, h, r[0], r[1], s});
            }
        }
        return out;
    }

    private static List<Rect> all(MenuLayout l) {
        List<Rect> r = new ArrayList<>();
        r.add(l.header);
        for (Rect b : l.buttons) r.add(b);
        r.add(l.gear);
        r.add(l.status);
        r.add(l.news);
        r.add(l.greeting);
        r.add(l.bar);
        return r;
    }

    @Test
    void everythingInsideScreenAndNoOverlap() {
        for (int[] s : sizes()) {
            MenuLayout l = MenuLayout.compute(s[0], s[1]);
            String tag = s[2] + "x" + s[3] + "@" + s[4] + " -> " + s[0] + "x" + s[1];
            List<Rect> rs = all(l);
            for (Rect r : rs) {
                assertTrue(r.x >= 0 && r.y >= 0 && r.right() <= s[0] && r.bottom() <= s[1], "in afara ecranului " + r + " " + tag);
            }
            for (int i = 0; i < rs.size(); i++) {
                for (int j = i + 1; j < rs.size(); j++) {
                    assertFalse(rs.get(i).intersects(rs.get(j)), "suprapunere " + rs.get(i) + " cu " + rs.get(j) + " " + tag);
                }
            }
            assertEquals(4, l.buttons.length);
        }
    }

    @Test
    void buttonsKeepReadableSizeAndOrder() {
        for (int[] s : sizes()) {
            MenuLayout l = MenuLayout.compute(s[0], s[1]);
            for (int i = 0; i < 4; i++) {
                assertTrue(l.buttons[i].w >= 140, "buton prea ingust " + l.buttons[i] + " la " + s[0] + "x" + s[1]);
                assertTrue(l.buttons[i].h >= 22, "buton prea jos la " + s[0] + "x" + s[1]);
                if (i > 0) assertTrue(l.buttons[i].y > l.buttons[i - 1].bottom() - 1);
            }
        }
    }

    @Test
    void statusAndGreetingAlwaysVisibleOnRealScreens() {
        for (int[] s : sizes()) {
            MenuLayout l = MenuLayout.compute(s[0], s[1]);
            assertFalse(l.status.empty(), "status ascuns la " + s[0] + "x" + s[1]);
            assertTrue(l.status.w >= 160, "status ingust la " + s[0] + "x" + s[1]);
        }
    }

    @Test
    void bigScreensShowNews() {
        MenuLayout l = MenuLayout.compute(960, 540);
        assertFalse(l.news.empty());
        assertFalse(l.greeting.empty());
    }

    @Test
    void ultrawideKeepsColumnsAtSidesNotStretched() {
        MenuLayout l = MenuLayout.compute(1280, 540);
        assertTrue(l.buttons[0].w <= 290);
        assertTrue(l.status.w <= 270);
        assertTrue(l.status.x > l.buttons[0].right() + 100);
    }

    @Test
    void tinyScreenNeverThrowsOrOverflows() {
        for (int[] s : new int[][] {{320, 180}, {213, 120}, {200, 100}}) {
            MenuLayout l = MenuLayout.compute(s[0], s[1]);
            assertNotNull(l.dialog);
            assertTrue(l.dialog.right() <= s[0] && l.dialog.bottom() <= s[1]);
        }
    }

    @Test
    void textFitClipsAndWraps() {
        TextFit.Measure m = str -> str.length() * 5f;
        assertEquals("abc", TextFit.clip("abc", 20, m));
        String c = TextFit.clip("abcdefghijkl", 40, m);
        assertTrue(m.width(c) <= 40, c);
        assertTrue(c.endsWith("..."));
        assertEquals("", TextFit.clip("abc", 5, m));
        List<String> w = TextFit.wrap("unu doi trei patru cinci", 60, m);
        for (String line : w) assertTrue(m.width(line) <= 60, line);
        assertEquals("unu doi trei", w.get(0));
        List<String> hard = TextFit.wrap("supercalifragilisticexpialidocious", 50, m);
        for (String line : hard) assertTrue(m.width(line) <= 50, line);
        assertEquals("supercalifragilisticexpialidocious", String.join("", hard));
        assertEquals(3, TextFit.wrap("a\n\nb", 100, m).size());
    }
}
