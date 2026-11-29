package ro.solarstudios.flowcity.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NotifyQueueTest {
    private static NotifyQueue.Item item(String pos, int prio, String title, long dur) {
        NotifyQueue.Item i = new NotifyQueue.Item();
        i.pos = pos;
        i.prio = prio;
        i.title = title;
        i.cat = "INFO";
        i.dur = dur;
        return i;
    }

    @Test
    void capacityLimitsVisibleItemsAndRestWait() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        for (int i = 0; i < 7; i++) q.offer(item("RIGHT", NotifyQueue.NORMAL, "t" + i, 5000), 0);
        q.update(0);
        assertEquals(4, q.active("RIGHT").size());
        assertEquals(3, q.pending().size());
    }

    @Test
    void pendingPromotedInPriorityThenArrivalOrder() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.setCapacity("RIGHT", 1);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "prima", 1000), 0);
        q.update(0);
        q.offer(item("RIGHT", NotifyQueue.LOW, "low", 1000), 10);
        q.offer(item("RIGHT", NotifyQueue.IMPORTANT, "importanta", 1000), 20);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "normala", 1000), 30);
        q.update(1000); // prima expira
        q.update(1400); // iese complet
        q.update(1400);
        assertEquals("importanta", q.active("RIGHT").get(0).title);
    }

    @Test
    void identicalNotificationsMergeIntoCounter() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "Taxi", 4000), 0);
        q.update(0);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "Taxi", 4000), 1000);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "Taxi", 4000), 2000);
        assertEquals(1, q.active("RIGHT").size());
        assertEquals(3, q.active("RIGHT").get(0).cnt);
        assertEquals(0, q.pending().size());
        // contorul prelungeste timpul de afisare
        q.update(5000);
        assertFalse(q.active("RIGHT").get(0).leaving);
    }

    @Test
    void sameKeyReplacesOldContent() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        NotifyQueue.Item a = item("COMPACT", NotifyQueue.IMPORTANT, "Combustibil 20%", 3000);
        a.key = "fuel";
        q.offer(a, 0);
        q.update(0);
        NotifyQueue.Item b = item("COMPACT", NotifyQueue.IMPORTANT, "Combustibil 10%", 3000);
        b.key = "fuel";
        q.offer(b, 500);
        assertEquals(1, q.active("COMPACT").size());
        assertEquals("Combustibil 10%", q.active("COMPACT").get(0).title);
    }

    @Test
    void topNeverOverlapsAndCriticalPreempts() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("TOP", NotifyQueue.HIGH, "live", 10000), 0);
        q.offer(item("TOP", NotifyQueue.NORMAL, "comunitate", 5000), 0);
        q.update(0);
        assertEquals(1, q.active("TOP").size());
        assertEquals("live", q.active("TOP").get(0).title);
        // o alerta critica cere locul: cea veche iese, apoi intra alerta
        q.offer(item("TOP", NotifyQueue.CRITICAL, "urgenta", 8000), 100);
        q.update(100);
        assertTrue(q.active("TOP").get(0).leaving);
        assertEquals(1, q.active("TOP").size()); // nu se suprapun: alerta asteapta sa termine iesirea
        q.update(450);
        q.update(450);
        assertEquals("urgenta", q.active("TOP").get(0).title);
        assertFalse(q.active("TOP").get(0).leaving);
    }

    @Test
    void highPriorityEvictsWeakestWhenStackIsFull() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("RIGHT", NotifyQueue.LOW, "slaba", 9000), 0);
        for (int i = 0; i < 3; i++) q.offer(item("RIGHT", NotifyQueue.NORMAL, "n" + i, 9000), 0);
        q.update(0);
        q.offer(item("RIGHT", NotifyQueue.HIGH, "urgenta", 9000), 50);
        q.update(50);
        boolean weakLeaving = false;
        boolean highShown = false;
        for (NotifyQueue.Item i : q.active("RIGHT")) {
            if (i.title.equals("slaba")) weakLeaving = i.leaving;
            if (i.title.equals("urgenta")) highShown = true;
        }
        assertTrue(weakLeaving);
        assertTrue(highShown);
    }

    @Test
    void staleNonImportantItemsAreDroppedButImportantOnesWait() {
        NotifyQueue q = new NotifyQueue(2000, 300, 24);
        q.setCapacity("LEFT", 1);
        q.offer(item("LEFT", NotifyQueue.NORMAL, "ocupa", 60000), 0);
        q.update(0);
        q.offer(item("LEFT", NotifyQueue.NORMAL, "uitata", 1000), 10);
        q.offer(item("LEFT", NotifyQueue.IMPORTANT, "ramane", 1000), 10);
        q.update(5000);
        assertEquals(1, q.pending().size());
        assertEquals("ramane", q.pending().get(0).title);
        assertEquals(1, q.dropped());
    }

    @Test
    void pendingQueueIsCappedAndKeepsMostImportant() {
        NotifyQueue q = new NotifyQueue(60000, 300, 3);
        q.setCapacity("RIGHT", 1);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "a", 9000), 0);
        q.update(0);
        for (int i = 0; i < 6; i++) q.offer(item("RIGHT", NotifyQueue.LOW, "low" + i, 9000), i);
        q.offer(item("RIGHT", NotifyQueue.CRITICAL, "critica", 9000), 10);
        assertTrue(q.pending().size() <= 3);
        boolean found = false;
        for (NotifyQueue.Item i : q.pending()) found |= i.title.equals("critica");
        assertTrue(found || q.active("RIGHT").stream().anyMatch(i -> i.title.equals("critica")));
    }

    @Test
    void dismissClosesCenterAlert() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("CENTER", NotifyQueue.IMPORTANT, "confirma", 15000), 0);
        q.update(0);
        q.dismiss("CENTER", 100);
        assertTrue(q.active("CENTER").get(0).leaving);
        q.update(500);
        assertEquals(0, q.active("CENTER").size());
    }

    @Test
    void itemsExpireAfterDurationPlusExit() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "x", 1000), 0);
        q.update(0);
        q.update(1000);
        assertEquals(1, q.active("RIGHT").size());
        q.update(1300);
        assertEquals(0, q.active("RIGHT").size());
    }

    @Test
    void serverCountUpdatesExistingNotification() {
        NotifyQueue q = new NotifyQueue(20000, 300, 24);
        q.offer(item("RIGHT", NotifyQueue.NORMAL, "Taxi", 4000), 0);
        q.update(0);
        assertTrue(q.setCount(item("RIGHT", NotifyQueue.NORMAL, "Taxi", 4000), 5, 1500));
        assertEquals(5, q.active("RIGHT").get(0).cnt);
        assertFalse(q.setCount(item("RIGHT", NotifyQueue.NORMAL, "Altceva", 4000), 2, 1500));
    }
}
