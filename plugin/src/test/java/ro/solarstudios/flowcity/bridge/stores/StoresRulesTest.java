package ro.solarstudios.flowcity.bridge.stores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class StoresRulesTest {
    static Map<String, Integer> one(String p, int n) {
        Map<String, Integer> m = new HashMap<>();
        m.put(p, n);
        return m;
    }

    static StockBook book() {
        StockBook b = new StockBook();
        b.define("paine", 10, 2, 5, 3);
        b.define("lapte", 4, 3, 7, 1);
        b.define("apa", StockBook.UNLIMITED, 1, 2, 0);
        return b;
    }

    // ------------------------------------------------------------------ stoc

    @Test
    void concurrentBuyersNeverOversell() throws Exception {
        final StockBook b = book();
        int threads = 40;
        final CountDownLatch go = new CountDownLatch(1);
        final CountDownLatch done = new CountDownLatch(threads);
        final AtomicInteger ok = new AtomicInteger();
        final List<StockBook.Reservation> won = java.util.Collections.synchronizedList(new ArrayList<StockBook.Reservation>());
        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                try {
                    go.await();
                    StockBook.Reservation r = b.reserve(one("paine", 1));
                    if (r != null) {
                        ok.incrementAndGet();
                        won.add(r);
                    }
                } catch (InterruptedException ignored) {
                    // ignorat
                } finally {
                    done.countDown();
                }
            }).start();
        }
        go.countDown();
        done.await();
        assertEquals(10, ok.get()); // exact cat era in stoc
        assertEquals(0, b.available("paine"));
        for (StockBook.Reservation r : won) assertTrue(b.commit(r, 1L, "x"));
        assertEquals(0, b.entry("paine").qty); // nu a coborat sub 0
    }

    @Test
    void reservationIsAllOrNothing() {
        StockBook b = book();
        Map<String, Integer> want = new HashMap<>();
        want.put("paine", 2);
        want.put("lapte", 9); // nu ajunge
        assertNull(b.reserve(want));
        assertEquals(10, b.available("paine")); // nimic nu a ramas blocat
        assertEquals(4, b.available("lapte"));
    }

    @Test
    void commitOnlyOnceNoDuplication() {
        StockBook b = book();
        StockBook.Reservation r = b.reserve(one("paine", 3));
        assertTrue(b.commit(r, 1L, "ana"));
        assertFalse(b.commit(r, 2L, "ana")); // a doua confirmare nu scade din nou
        assertFalse(b.release(r)); // nici eliberare dupa confirmare
        assertEquals(7, b.entry("paine").qty);
        assertEquals(1, b.history().size());
    }

    @Test
    void releaseReturnsReservedStockOnce() {
        StockBook b = book();
        StockBook.Reservation r = b.reserve(one("paine", 10));
        assertEquals(0, b.available("paine"));
        assertTrue(b.release(r));
        assertFalse(b.release(r));
        assertEquals(10, b.available("paine"));
        assertFalse(b.commit(r, 1L, "x")); // eliberata -> nu se mai poate confirma
        assertEquals(10, b.entry("paine").qty);
    }

    @Test
    void rejectsBadQuantitiesAndUnknownProducts() {
        StockBook b = book();
        assertNull(b.reserve(one("paine", 0)));
        assertNull(b.reserve(one("paine", -3)));
        assertNull(b.reserve(one("nu_exista", 1)));
        assertNull(b.reserve(new HashMap<String, Integer>()));
    }

    @Test
    void unlimitedStockStillSells() {
        StockBook b = book();
        assertNotNull(b.reserve(one("apa", 500)));
        assertTrue(b.commit(b.reserve(one("apa", 5)), 1L, "x"));
        assertTrue(b.entry("apa").unlimited());
        assertEquals(-1, b.restock("apa", 5, 1, 1L, "x")); // nu se reaproviziona un stoc nelimitat
    }

    @Test
    void restockTracksPurchasePriceAndHistory() {
        StockBook b = book();
        assertEquals(15, b.restock("paine", 5, 2.5, 100L, "mihai"));
        assertEquals(2.5, b.entry("paine").buyPrice, 1e-9);
        assertEquals(-1, b.restock("paine", 0, 2, 1L, "x"));
        assertEquals(-1, b.restock("paine", 5, -1, 1L, "x"));
        StockBook.Move m = b.history().get(0);
        assertEquals("RESTOCK", m.kind);
        assertEquals(5, m.delta);
    }

    @Test
    void adjustCannotGoBelowReserved() {
        StockBook b = book();
        b.reserve(one("paine", 6));
        assertFalse(b.setQty("paine", 4, 1L, "adm"));
        assertTrue(b.setQty("paine", 6, 1L, "adm"));
        assertEquals(0, b.available("paine"));
    }

    @Test
    void lowStockList() {
        StockBook b = book();
        assertEquals(0, b.low().size());
        b.commit(b.reserve(one("paine", 8)), 1L, "x");
        assertEquals(1, b.low().size());
        assertEquals("paine", b.low().get(0).product);
    }

    @Test
    void priceChangeValidated() {
        StockBook b = book();
        assertFalse(b.setSellPrice("paine", 0, 1L, "x"));
        assertFalse(b.setSellPrice("paine", -4, 1L, "x"));
        assertTrue(b.setSellPrice("paine", 6.499, 1L, "x"));
        assertEquals(6.5, b.entry("paine").sellPrice, 1e-9);
    }

    // ------------------------------------------------------------------ casa, facturi, angajati

    @Test
    void salesFillTillAndNumberInvoices() {
        StoreBooks s = new StoreBooks("market");
        StoreBooks.Invoice a = s.sale(1L, "Ion", 50, "2 x paine");
        StoreBooks.Invoice b = s.sale(2L, "Ana", 25.5, "1 x lapte");
        assertEquals("MARKET-00001", a.no);
        assertEquals("MARKET-00002", b.no);
        assertEquals(75.5, s.till(), 1e-9);
        assertNull(s.sale(3L, "x", 0, "nimic"));
        assertEquals(75.5, s.totalSales(), 1e-9);
    }

    @Test
    void tillNeverGoesNegative() {
        StoreBooks s = new StoreBooks("m");
        s.sale(1L, "a", 100, "x");
        assertFalse(s.withdraw(2L, 100.01, "boss"));
        assertTrue(s.withdraw(2L, 100, "boss"));
        assertEquals(0, s.till(), 1e-9);
        assertFalse(s.spend(3L, 1, "RESTOCK", "x"));
    }

    @Test
    void payrollPaysOnlyWhatTheTillHoldsAndCarriesDebt() {
        StoreBooks s = new StoreBooks("m");
        UUID owner = UUID.randomUUID();
        UUID e1 = UUID.randomUUID();
        UUID e2 = UUID.randomUUID();
        s.setOwner(owner, "Boss");
        assertTrue(s.hire(e1, "Ana", StoreBooks.Role.EMPLOYEE, 100));
        assertTrue(s.hire(e2, "Dan", StoreBooks.Role.MANAGER, 100));
        s.sale(1L, "x", 150, "vanzare");
        Map<UUID, Double> paid = s.payroll(10L);
        assertEquals(100.0, paid.get(e1), 1e-9);
        assertEquals(50.0, paid.get(e2), 1e-9); // restul ramane restanta
        assertEquals(0, s.till(), 1e-9);
        s.sale(2L, "y", 200, "vanzare");
        Map<UUID, Double> next = s.payroll(20L);
        assertEquals(100.0, next.get(e1), 1e-9);
        assertEquals(100.0, next.get(e2), 1e-9); // 50 restanta + 100 nou = 150, dar casa a avut doar 200-100
        assertTrue(s.till() >= 0);
    }

    @Test
    void ownerRoleAndStaffRules() {
        StoreBooks s = new StoreBooks("m");
        UUID o = UUID.randomUUID();
        UUID e = UUID.randomUUID();
        s.setOwner(o, "Boss");
        assertEquals(StoreBooks.Role.OWNER, s.roleOf(o));
        assertTrue(s.canManage(o));
        assertTrue(s.hire(e, "Ana", StoreBooks.Role.EMPLOYEE, 10));
        assertFalse(s.canManage(e));
        assertFalse(s.hire(o, "Boss", StoreBooks.Role.EMPLOYEE, 10)); // proprietarul nu se retrogradeaza prin angajare
        assertFalse(s.hire(e, "Ana", StoreBooks.Role.OWNER, 10));
        assertFalse(s.hire(e, "Ana", StoreBooks.Role.EMPLOYEE, -5));
        assertFalse(s.fire(o));
        assertTrue(s.fire(e));
        assertNull(s.roleOf(e));
        UUID n = UUID.randomUUID();
        s.setOwner(n, "Nou");
        assertEquals(StoreBooks.Role.MANAGER, s.roleOf(o)); // vechiul proprietar devine manager
    }
}
