package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.menu.content.MenuContent;
import ro.solarstudios.flowcity.menu.hub.HubLayout;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;

class MenuContentTest {
    @Test
    void parseIsTolerantAndSorts() {
        String j = "{\"news\":[{\"title\":\"A\",\"date\":\"2026-01-01\"},{\"title\":\"B\",\"date\":\"2026-02-01\"},"
            + "{\"title\":\"P\",\"date\":\"2025-01-01\",\"pinned\":true},{}],"
            + "\"changelog\":[{\"version\":\"1.9.0\"},{\"version\":\"1.10.0\"}]}";
        MenuContent c = MenuContent.parse(j);
        assertEquals("P", c.news.get(0).title);
        assertEquals("B", c.news.get(1).title);
        assertEquals(3, c.news.size());
        assertEquals("1.10.0", c.changelog.get(0).version);
    }

    @Test
    void garbageGivesEmptyContent() {
        MenuContent c = MenuContent.parse("nu e json");
        assertNotNull(c);
        assertTrue(c.news.isEmpty());
    }

    @Test
    void versionsCompareNumerically() {
        assertTrue(MenuContent.compareVersions("1.10.0", "1.9.2") > 0);
        assertEquals(0, MenuContent.compareVersions("1.0", "1.0.0"));
    }

    @Test
    void onlyHttpUrlsAreSafe() {
        assertTrue(MenuContent.safeUrl("https://example.com"));
        assertFalse(MenuContent.safeUrl("file:///etc/passwd"));
        assertFalse(MenuContent.safeUrl("javascript:alert(1)"));
    }

    @Test
    void hubLayoutFitsScreens() {
        int[][] sizes = {{427, 240}, {640, 360}, {960, 540}, {1280, 720}, {1920, 1080}, {800, 450}};
        for (int[] s : sizes) {
            for (boolean r : new boolean[] {false, true}) {
                HubLayout l = HubLayout.compute(s[0], s[1], r);
                for (Rect n : l.nav) {
                    assertTrue(n.x >= 0 && n.right() <= l.side.right(), "nav x " + s[0]);
                    assertTrue(n.y >= 0 && n.bottom() <= l.bar.y, "nav y " + s[0] + "x" + s[1]);
                }
                assertTrue(l.content.right() <= s[0] && l.content.w > 0 && l.content.h > 0);
                assertTrue(l.dialog.right() <= s[0] && l.dialog.bottom() <= s[1]);
            }
        }
    }
}
