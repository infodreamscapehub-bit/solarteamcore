package ro.solarstudios.flowcity.bridge.medical;

import static org.junit.jupiter.api.Assertions.*;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MedicalRulesTest {
    @Test
    void bloodTypesNormalize() {
        assertEquals("O+", MedicalRules.blood("0+"));
        assertEquals("AB-", MedicalRules.blood(" ab- "));
        assertNull(MedicalRules.blood("C+"));
        assertNull(MedicalRules.blood(null));
    }

    @Test
    void compatibilityFollowsTheStandardTable() {
        assertTrue(MedicalRules.canDonateTo("O-", "AB+"));
        assertTrue(MedicalRules.canDonateTo("A+", "AB+"));
        assertFalse(MedicalRules.canDonateTo("A+", "O+"));
        assertFalse(MedicalRules.canDonateTo("B+", "B-"));
        assertTrue(MedicalRules.canDonateTo("B-", "B+"));
        assertEquals(8, MedicalRules.donorsFor("AB+").size());
        assertEquals(1, MedicalRules.donorsFor("O-").size());
    }

    @Test
    void cooldownCountsDown() {
        long now = 1_000_000_000L;
        assertEquals(0, MedicalRules.cooldownLeft(0, now, 72));
        assertEquals(3_600_000L, MedicalRules.cooldownLeft(now - 71 * 3_600_000L, now, 72));
        assertEquals(0, MedicalRules.cooldownLeft(now - 80 * 3_600_000L, now, 72));
    }

    @Test
    void slotsSkipPastAndFullOnes() {
        ZoneId z = ZoneId.of("UTC");
        long now = java.time.ZonedDateTime.of(2026, 1, 5, 9, 10, 0, 0, z).toInstant().toEpochMilli();
        List<Long> s = MedicalRules.slots(now, 8, 12, 30, 4, 15, z, null, 2);
        assertEquals(4, s.size());
        long first = java.time.ZonedDateTime.of(2026, 1, 5, 9, 30, 0, 0, z).toInstant().toEpochMilli();
        assertEquals(first, (long) s.get(0));
        Map<Long, Integer> taken = new HashMap<>();
        taken.put(first, 2);
        List<Long> s2 = MedicalRules.slots(now, 8, 12, 30, 4, 15, z, taken, 2);
        assertFalse(s2.contains(first));
        assertEquals(4, s2.size());
    }

    @Test
    void slotsRollOverToTheNextDay() {
        ZoneId z = ZoneId.of("UTC");
        long now = java.time.ZonedDateTime.of(2026, 1, 5, 23, 0, 0, 0, z).toInstant().toEpochMilli();
        List<Long> s = MedicalRules.slots(now, 8, 10, 60, 2, 0, z, null, 1);
        long next = java.time.ZonedDateTime.of(2026, 1, 6, 8, 0, 0, 0, z).toInstant().toEpochMilli();
        assertEquals(next, (long) s.get(0));
    }

    @Test
    void cleanStripsControlAndColorCodes() {
        assertEquals("abc", MedicalRules.clean(" a§bc\n ", 10));
        assertEquals("ab", MedicalRules.clean("abcdef", 2));
    }

    @Test
    void statuses() {
        assertTrue(MedicalRules.apptStatus("confirmed"));
        assertFalse(MedicalRules.apptStatus("x"));
        assertTrue(MedicalRules.callStatus("in drum"));
    }

    @Test
    void within() {
        assertTrue(MedicalRules.within(1, 0, 1, 2));
        assertFalse(MedicalRules.within(3, 0, 3, 2));
    }
}
