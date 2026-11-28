package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Prio;

class LiveQueueTest {
    @Test
    void primulAnuntPornesteImediat() {
        LiveQueue q = new LiveQueue(3);
        LiveQueue.Step s = q.submit(1, Prio.INFO, 8, 0);
        assertNotNull(s.show);
        assertEquals(1, q.active().id);
        assertEquals(8, s.secsLeft);
    }

    @Test
    void urmatorulAsteaptaSiPornesteLaExpirare() {
        LiveQueue q = new LiveQueue(3);
        q.submit(1, Prio.INFO, 5, 0);
        assertNull(q.submit(2, Prio.INFO, 5, 100).show);
        assertEquals(1, q.queued());
        assertNull(q.tick(4000).show);
        LiveQueue.Step s = q.tick(5000);
        assertEquals(2, s.show.id);
        assertEquals(0, q.queued());
        LiveQueue.Step end = q.tick(10_000);
        assertTrue(end.stopScreens);
        assertNull(q.active());
    }

    @Test
    void prioritateaOrdoneazaCoada() {
        LiveQueue q = new LiveQueue(5);
        q.submit(1, Prio.INFO, 5, 0);
        q.submit(2, Prio.INFO, 5, 0);
        q.submit(3, Prio.IMPORTANT, 5, 0);
        assertEquals(3, q.tick(5000).show.id);
        assertEquals(2, q.tick(10_000).show.id);
    }

    @Test
    void urgentaTrecePesteActivSiReiaDupa() {
        LiveQueue q = new LiveQueue(5);
        q.submit(1, Prio.INFO, 10, 0);
        LiveQueue.Step s = q.submit(2, Prio.URGENT, 5, 4000);
        assertEquals(2, s.show.id);
        assertEquals(1, q.queued());
        LiveQueue.Step n = q.tick(9000);
        assertEquals(1, n.show.id);
        assertTrue(n.secsLeft >= 3);
    }

    @Test
    void coadaPlinaRefuzaDarUrgentaIntra() {
        LiveQueue q = new LiveQueue(1);
        q.submit(1, Prio.INFO, 10, 0);
        assertNotNull(q.submit(2, Prio.INFO, 5, 0));
        assertNull(q.submit(3, Prio.INFO, 5, 0));
        assertNotNull(q.submit(4, Prio.URGENT, 5, 0));
    }

    @Test
    void oprireaScoateActivulSiPornesteUrmatorul() {
        LiveQueue q = new LiveQueue(3);
        q.submit(1, Prio.INFO, 10, 0);
        q.submit(2, Prio.INFO, 10, 0);
        LiveQueue.Step s = q.stopActive(1000);
        assertEquals(2, s.show.id);
        LiveQueue.Step e = q.stopActive(2000);
        assertTrue(e.stopScreens);
        assertFalse(q.stopActive(3000).stopScreens);
    }

    @Test
    void oprireaTotalaGolesteTot() {
        LiveQueue q = new LiveQueue(3);
        q.submit(1, Prio.INFO, 10, 0);
        q.submit(2, Prio.INFO, 10, 0);
        assertTrue(q.stopAll().stopScreens);
        assertNull(q.active());
        assertEquals(0, q.queued());
        assertFalse(q.stopAll().stopScreens);
    }
}
