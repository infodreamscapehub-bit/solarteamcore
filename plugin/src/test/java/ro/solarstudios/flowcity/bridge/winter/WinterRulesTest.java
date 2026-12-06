package ro.solarstudios.flowcity.bridge.winter;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WinterRulesTest {
    @Test
    void adventDays() {
        assertEquals(5, WinterRules.adventDay(LocalDate.of(2026, 12, 5)));
        assertEquals(24, WinterRules.adventDay(LocalDate.of(2026, 12, 24)));
        assertEquals(0, WinterRules.adventDay(LocalDate.of(2026, 12, 25)));
        assertEquals(0, WinterRules.adventDay(LocalDate.of(2026, 11, 30)));
    }

    @Test
    void claimChecks() {
        assertNull(WinterRules.claimCheck(5, 5, false, false));
        assertNotNull(WinterRules.claimCheck(5, 5, false, true));
        assertNotNull(WinterRules.claimCheck(6, 5, false, false));
        assertNotNull(WinterRules.claimCheck(4, 5, false, false));
        assertNull(WinterRules.claimCheck(4, 5, true, false));
        assertNotNull(WinterRules.claimCheck(4, 0, true, false));
        assertNotNull(WinterRules.claimCheck(0, 5, true, false));
        assertNotNull(WinterRules.claimCheck(25, 5, true, false));
    }

    @Test
    void snowModes() {
        assertTrue(WinterRules.snowOn("on", LocalDate.of(2026, 7, 1)));
        assertFalse(WinterRules.snowOn("off", LocalDate.of(2026, 12, 1)));
        assertTrue(WinterRules.snowOn("auto", LocalDate.of(2026, 1, 15)));
        assertFalse(WinterRules.snowOn("auto", LocalDate.of(2026, 6, 15)));
    }

    @Test
    void warmthDrainsAndRecovers() {
        assertEquals(96, WinterRules.nextWarmth(100, true, true, false, false, 0, 4, 8), 1e-9);
        assertEquals(97.6, WinterRules.nextWarmth(100, true, true, false, false, 2, 4, 8), 1e-9);
        assertEquals(99.2, WinterRules.nextWarmth(100, true, true, false, false, 4, 4, 8), 1e-9);
        assertEquals(100, WinterRules.nextWarmth(96, true, true, true, false, 0, 4, 8), 1e-9);
        assertEquals(100, WinterRules.nextWarmth(96, true, true, false, true, 0, 4, 8), 1e-9);
        assertEquals(0, WinterRules.nextWarmth(2, true, true, false, false, 0, 4, 8), 1e-9);
        assertEquals(50, WinterRules.nextWarmth(42, false, true, false, false, 0, 4, 8), 1e-9);
    }
}
