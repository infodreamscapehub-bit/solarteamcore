package ro.solarstudios.flowcity.bridge.police;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PoliceRulesTest {
    private static String rep64() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 64; i++) b.append('a');
        return b.toString();
    }

    @Test
    void batteryDrainsWhileRecording() {
        assertEquals(50.0, PoliceRules.battery(100, 90 * 60_000L, true, 180, 120), 1e-9);
    }

    @Test
    void batteryNeverBelowZeroOrAbove100() {
        assertEquals(0.0, PoliceRules.battery(5, 10 * 3600_000L, true, 180, 120), 1e-9);
        assertEquals(100.0, PoliceRules.battery(99, 10 * 3600_000L, false, 180, 120), 1e-9);
    }

    @Test
    void batteryChargesWhenIdle() {
        assertEquals(60.0, PoliceRules.battery(0, 72 * 60_000L, false, 180, 120), 1e-9);
    }

    @Test
    void invalidInputsLeaveLevelUnchanged() {
        assertEquals(40.0, PoliceRules.battery(40, -5, true, 180, 120), 1e-9);
        assertEquals(40.0, PoliceRules.battery(40, 60_000, true, 0, 120), 1e-9);
        assertEquals(100.0, PoliceRules.battery(250, 0, true, 180, 120), 1e-9);
    }

    @Test
    void minutesLeft() {
        assertEquals(90, PoliceRules.minutesLeft(50, 180));
        assertEquals(0, PoliceRules.minutesLeft(-3, 180));
    }

    @Test
    void storage() {
        assertTrue(PoliceRules.storageFull(100, 100));
        assertFalse(PoliceRules.storageFull(99, 100));
        assertFalse(PoliceRules.storageFull(1_000_000, 0));
    }

    @Test
    void retention() {
        long now = 100L * 86_400_000L;
        assertTrue(PoliceRules.expired(now - 31L * 86_400_000L, now, 30));
        assertFalse(PoliceRules.expired(now - 29L * 86_400_000L, now, 30));
        assertFalse(PoliceRules.expired(1, now, 0));
        assertFalse(PoliceRules.expired(0, now, 30));
    }

    @Test
    void reportValidation() {
        String sha = rep64();
        assertNull(PoliceRules.validateReport("COMPLETE", 1000, 10, 2000, sha));
        assertNull(PoliceRules.validateReport("FAILED", -1, 0, 0, ""));
        assertNotNull(PoliceRules.validateReport("COMPLETE", 1000, 10, 2000, "xyz"));
        assertNotNull(PoliceRules.validateReport("COMPLETE", 1000, 10, 2000, sha.toUpperCase()));
        assertNotNull(PoliceRules.validateReport("COMPLETE", -1, 10, 2000, sha));
        assertNotNull(PoliceRules.validateReport("HACK", 1, 1, 1, sha));
        assertNotNull(PoliceRules.validateReport("COMPLETE", 1, 1, 25L * 3600_000L, sha));
    }
}
