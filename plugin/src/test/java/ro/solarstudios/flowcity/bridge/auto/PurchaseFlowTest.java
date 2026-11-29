package ro.solarstudios.flowcity.bridge.auto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PurchaseFlowTest {
    /** Port de test: tine stoc, bani si garaj in memorie si poate esua oriunde. */
    static class Fake implements PurchaseFlow.Ports {
        int stock = 1;
        double money = 1000;
        int cars;
        int records;
        boolean failDeliver;
        boolean failRecord;
        boolean failRollback;
        final Set<String> done = new HashSet<>();
        final List<String> log = new ArrayList<>();

        public boolean idemDone(String key) {
            return done.contains(key);
        }

        public boolean reserveStock(String s, String v) {
            if (stock <= 0) return false;
            stock--;
            log.add("reserve");
            return true;
        }

        public void releaseStock(String s, String v) {
            stock++;
            log.add("release");
        }

        public boolean charge(double a, String m) {
            if (money < a) return false;
            money -= a;
            log.add("charge");
            return true;
        }

        public void refund(double a, String m) {
            money += a;
            log.add("refund");
        }

        public boolean deliver() {
            if (failDeliver) return false;
            cars++;
            log.add("deliver");
            return true;
        }

        public void rollbackDelivery() {
            if (failRollback) throw new IllegalStateException("x");
            cars--;
            log.add("rollback");
        }

        public void record() {
            if (failRecord) throw new IllegalStateException("db");
            records++;
            done.add("k1");
            log.add("record");
        }
    }

    @Test
    void happyPath() {
        Fake f = new Fake();
        PurchaseFlow.Result r = PurchaseFlow.run("k1", "s", "v", 400, "card", f);
        assertTrue(r.ok);
        assertEquals(600, f.money, 0.001);
        assertEquals(1, f.cars);
        assertEquals(1, f.records);
        assertEquals(0, f.stock);
    }

    @Test
    void insufficientFundsRestoresStockAndDoesNotDeliver() {
        Fake f = new Fake();
        f.money = 100;
        PurchaseFlow.Result r = PurchaseFlow.run("k2", "s", "v", 400, "cash", f);
        assertFalse(r.ok);
        assertEquals("FUNDS", r.code);
        assertEquals(100, f.money, 0.001);
        assertEquals(0, f.cars);
        assertEquals(1, f.stock);
    }

    @Test
    void outOfStockTakesNoMoney() {
        Fake f = new Fake();
        f.stock = 0;
        PurchaseFlow.Result r = PurchaseFlow.run("k3", "s", "v", 400, "cash", f);
        assertEquals("STOCK", r.code);
        assertEquals(1000, f.money, 0.001);
    }

    @Test
    void deliveryFailureRefundsAndReleases() {
        Fake f = new Fake();
        f.failDeliver = true;
        PurchaseFlow.Result r = PurchaseFlow.run("k4", "s", "v", 400, "cash", f);
        assertFalse(r.ok);
        assertEquals(1000, f.money, 0.001);
        assertEquals(0, f.cars);
        assertEquals(1, f.stock);
        assertEquals(0, f.records);
    }

    @Test
    void recordFailureRollsBackCarMoneyAndStock() {
        Fake f = new Fake();
        f.failRecord = true;
        PurchaseFlow.Result r = PurchaseFlow.run("k5", "s", "v", 400, "card", f);
        assertFalse(r.ok);
        assertEquals(1000, f.money, 0.001);
        assertEquals(0, f.cars);
        assertEquals(1, f.stock);
        assertTrue(f.log.indexOf("rollback") < f.log.indexOf("refund"));
    }

    @Test
    void failedRollbackStillRefundsMoney() {
        Fake f = new Fake();
        f.failRecord = true;
        f.failRollback = true;
        PurchaseFlow.Result r = PurchaseFlow.run("k6", "s", "v", 400, "card", f);
        assertFalse(r.ok);
        assertEquals(1000, f.money, 0.001);
    }

    @Test
    void sameOrderTwiceIsChargedOnce() {
        Fake f = new Fake();
        f.stock = 5;
        assertTrue(PurchaseFlow.run("k1", "s", "v", 400, "card", f).ok);
        PurchaseFlow.Result again = PurchaseFlow.run("k1", "s", "v", 400, "card", f);
        assertTrue(again.duplicate);
        assertEquals(600, f.money, 0.001);
        assertEquals(1, f.cars);
        assertEquals(4, f.stock);
    }

    @Test
    void concurrentSameKeyIsRejected() {
        final Fake f = new Fake() {
            @Override
            public boolean deliver() {
                // in timpul livrarii, aceeasi comanda mai sosete o data
                PurchaseFlow.Result inner = PurchaseFlow.run("kz", "s", "v", 400, "card", this);
                assertTrue(inner.duplicate);
                assertEquals("BUSY", inner.code);
                return super.deliver();
            }
        };
        assertTrue(PurchaseFlow.run("kz", "s", "v", 400, "card", f).ok);
        assertEquals(600, f.money, 0.001);
        assertEquals(1, f.cars);
    }

    @Test
    void freeVehicleIsNotCharged() {
        Fake f = new Fake();
        assertTrue(PurchaseFlow.run("k7", "s", "v", 0, "cash", f).ok);
        assertEquals(1000, f.money, 0.001);
    }
}
