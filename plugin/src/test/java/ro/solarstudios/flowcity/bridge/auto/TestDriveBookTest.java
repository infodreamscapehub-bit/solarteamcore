package ro.solarstudios.flowcity.bridge.auto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TestDriveBookTest {
    @Test
    void oneActivePerPlayer() {
        TestDriveBook b = new TestDriveBook();
        assertNull(b.canStart("p", 0, 60, true, false));
        b.start("p", "sports_car", 0, 120);
        assertNotNull(b.canStart("p", 10, 60, true, false));
        assertNull(b.canStart("q", 10, 60, true, false));
    }

    @Test
    void expiresAndFreesThePlayer() {
        TestDriveBook b = new TestDriveBook();
        TestDriveBook.Td t = b.start("p", "sports_car", 1000, 120);
        assertEquals(1000 + 120_000, t.endsAt);
        assertTrue(b.expire(1000 + 119_000).isEmpty());
        List<TestDriveBook.Td> ended = b.expire(1000 + 120_000);
        assertEquals(1, ended.size());
        assertEquals("EXPIRED", ended.get(0).status);
        assertEquals(0, b.activeCount());
        assertNull(b.get("p"));
    }

    @Test
    void cooldownAfterEnd() {
        TestDriveBook b = new TestDriveBook();
        b.start("p", "v", 0, 60);
        b.end("p", 60_000, "ENDED");
        assertNotNull(b.canStart("p", 61_000, 300, true, false));
        assertNull(b.canStart("p", 61_000 + 300_000, 300, true, false));
    }

    @Test
    void requiresLicenseAndNotInVehicle() {
        TestDriveBook b = new TestDriveBook();
        assertNotNull(b.canStart("p", 0, 0, false, false));
        assertNotNull(b.canStart("p", 0, 0, true, true));
    }

    @Test
    void minimumDurationIsEnforced() {
        TestDriveBook b = new TestDriveBook();
        TestDriveBook.Td t = b.start("p", "v", 0, 1);
        assertTrue(t.endsAt >= 10_000);
    }

    @Test
    void historyKeepsEndedTests() {
        TestDriveBook b = new TestDriveBook();
        b.start("p", "v", 0, 60);
        b.end("p", 5000, "ENDED");
        assertEquals(1, b.history().size());
        assertEquals(0, b.activeCount());
        assertNull(b.end("p", 6000, "ENDED"));
    }
}
