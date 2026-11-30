package ro.solarstudios.flowcity.client.fadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FAdminLayoutTest {
    @Test
    void contentNeverNegative() {
        int[] r = FAdminLayout.content(0, 0, 100, 50, FAdminLayout.NAV_W);
        assertTrue(r[2] >= 0 && r[3] >= 0);
    }

    @Test
    void contentFitsInside() {
        int[] r = FAdminLayout.content(10, 10, 700, 440, FAdminLayout.NAV_W);
        assertTrue(r[0] + r[2] <= 710 && r[1] + r[3] <= 450);
    }

    @Test
    void coverage() {
        assertTrue(FAdminLayout.coversExactlyOnce(new int[][] {{0, 1}, {2}}, 3));
        assertFalse(FAdminLayout.coversExactlyOnce(new int[][] {{0, 1}, {1, 2}}, 3));
        assertFalse(FAdminLayout.coversExactlyOnce(new int[][] {{0}, {2}}, 3));
    }

    @Test
    void visible() {
        assertEquals(1, FAdminLayout.visibleCount(new int[] {1, 2, 3}, s -> s == 2));
    }

    @Test
    void unreadAndBadge() {
        assertEquals(2, FAdminLayout.unread(new long[] {5, 10, 20}, 7));
        assertEquals("", FAdminLayout.badge(0));
        assertEquals("9+", FAdminLayout.badge(12));
        assertEquals("3", FAdminLayout.badge(3));
    }

    @Test
    void navWidth() {
        assertEquals(FAdminLayout.NAV_W, FAdminLayout.navWidth(0));
        assertEquals(FAdminLayout.NAV_W_MIN, FAdminLayout.navWidth(5));
    }
}
