package ro.solarstudios.flowcity.bridge.auto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FinancingTest {
    private final Financing.Terms t = new Financing.Terms();

    @Test
    void checkRules() {
        assertNull(Financing.check(10000, 1000, 6, t));
        assertNotNull(Financing.check(10000, 500, 6, t), "avans sub minim");
        assertNotNull(Financing.check(10000, 1000, 2, t), "prea putine rate");
        assertNotNull(Financing.check(10000, 1000, 25, t), "prea multe rate");
        assertNotNull(Financing.check(10000, 10000, 6, t), "avans = pret");
        assertNotNull(Financing.check(0, 0, 6, t));
    }

    @Test
    void planSumsExactly() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 10000, 2000, 7, 0, t);
        assertEquals(8000, c.financed, 0.001);
        assertEquals(8000 * 0.008 * 7, c.interest, 0.01);
        double sum = 0;
        for (Financing.Installment i : c.items) sum += i.amount;
        assertEquals(c.total, sum, 0.011);
        assertEquals(7, c.items.size());
        assertEquals(t.intervalMs * 3, c.items.get(2).due);
    }

    private static Financing.Debit bank(final double[] balance, final Set<String> keys) {
        return (amount, key) -> {
            if (keys.contains(key)) return true; // idempotent
            if (balance[0] < amount) return false;
            balance[0] -= amount;
            keys.add(key);
            return true;
        };
    }

    @Test
    void paysInstallmentsWhenDue() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 3000, 300, 3, 0, t);
        double[] bal = {100000};
        Set<String> keys = new HashSet<>();
        List<Financing.Event> ev = Financing.process(c, t.intervalMs, bank(bal, keys), t);
        assertEquals(1, ev.size());
        assertEquals("PAID", ev.get(0).kind);
        assertEquals(Financing.ACTIVE, c.status);
        Financing.process(c, t.intervalMs * 3, bank(bal, keys), t);
        assertEquals(Financing.PAID, c.status);
        assertEquals(0, c.remaining(), 0.001);
    }

    @Test
    void processingTwiceDoesNotDoubleCharge() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 3000, 300, 3, 0, t);
        double[] bal = {100000};
        Set<String> keys = new HashSet<>();
        Financing.process(c, t.intervalMs, bank(bal, keys), t);
        double after = bal[0];
        Financing.process(c, t.intervalMs, bank(bal, keys), t);
        assertEquals(after, bal[0], 0.001);
    }

    @Test
    void lateThenDefaultAfterMissed() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 3000, 300, 6, 0, t);
        double[] bal = {0};
        Set<String> keys = new HashSet<>();
        long now = t.intervalMs;
        List<Financing.Event> ev = Financing.process(c, now, bank(bal, keys), t);
        assertEquals("LATE", ev.get(0).kind);
        assertEquals(Financing.LATE, c.status);
        // nu numara aceeasi rata de doua ori
        Financing.process(c, now + 1000, bank(bal, keys), t);
        assertEquals(1, c.missed);
        Financing.process(c, t.intervalMs * 2, bank(bal, keys), t);
        ev = Financing.process(c, t.intervalMs * 3, bank(bal, keys), t);
        assertEquals(Financing.DEFAULT, c.status);
        assertTrue(Financing.blocksTransfer(c));
    }

    @Test
    void lateFeeAppliedOnceAfterGrace() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 3000, 300, 3, 0, t);
        double[] bal = {0};
        Set<String> keys = new HashSet<>();
        long after = t.intervalMs + t.graceHours * 3600_000L + 1;
        Financing.process(c, after, bank(bal, keys), t);
        double fee = c.items.get(0).fee;
        assertTrue(fee > 0);
        Financing.process(c, after + 5000, bank(bal, keys), t);
        assertEquals(fee, c.items.get(0).fee, 0.0001);
    }

    @Test
    void paidContractDoesNotBlockTransfer() {
        Financing.Contract c = Financing.create("c1", "v", "p", "x", 3000, 300, 3, 0, t);
        Financing.process(c, t.intervalMs * 3, bank(new double[] {1e9}, new HashSet<String>()), t);
        assertFalse(Financing.blocksTransfer(c));
        assertFalse(Financing.blocksTransfer(null));
    }
}
