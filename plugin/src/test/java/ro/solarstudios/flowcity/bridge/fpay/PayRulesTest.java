package ro.solarstudios.flowcity.bridge.fpay;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PayRulesTest {
    @Test
    void amountValidation() {
        assertNull(PayRules.checkAmount(10.5, 1000));
        assertNotNull(PayRules.checkAmount(0, 1000));
        assertNotNull(PayRules.checkAmount(-3, 1000));
        assertNotNull(PayRules.checkAmount(Double.NaN, 1000));
        assertNotNull(PayRules.checkAmount(Double.POSITIVE_INFINITY, 1000));
        assertNotNull(PayRules.checkAmount(1.234, 1000));
        assertNotNull(PayRules.checkAmount(1001, 1000));
        assertNull(PayRules.checkAmount(0.01, 1000));
    }

    @Test
    void limits() {
        assertNull(PayRules.checkLimits(50, 100, 200, 100));
        assertNotNull(PayRules.checkLimits(150, 100, 0, 0));
        assertNotNull(PayRules.checkLimits(50, 0, 200, 160));
        assertNull(PayRules.checkLimits(40, 0, 200, 160));
        assertNull(PayRules.checkLimits(1e6, 0, 0, 0)); // 0 = fara limita
    }

    @Test
    void bigTransferConfirm() {
        assertTrue(PayRules.needsExtraConfirm(5000, 5000));
        assertFalse(PayRules.needsExtraConfirm(4999.99, 5000));
        assertFalse(PayRules.needsExtraConfirm(1e9, 0));
    }

    @Test
    void pinLockout() {
        assertEquals(0L, PayRules.lockAfterFail(2, 5, 1000, 300000));
        assertEquals(301000L, PayRules.lockAfterFail(5, 5, 1000, 300000));
        assertTrue(PayRules.pinLocked(500, 1000));
        assertFalse(PayRules.pinLocked(1000, 1000));
    }

    @Test
    void cardNumbers() {
        for (int i = 0; i < 50; i++) {
            String n = PayRules.newCardNumber();
            assertEquals(16, n.length());
            assertTrue(n.startsWith("9"));
            assertTrue(PayRules.luhnValid(n));
            assertFalse(PayRules.mask(n).contains(n.substring(0, 12)));
            assertTrue(PayRules.mask(n).endsWith(n.substring(12)));
        }
        assertTrue(PayRules.validCardType("PREMIUM"));
        assertFalse(PayRules.validCardType("GOLD"));
    }

    @Test
    void cardUsability() {
        assertTrue(PayRules.cardUsable("ACTIVE", 2000, 1000));
        assertFalse(PayRules.cardUsable("ACTIVE", 1000, 1000));
        assertFalse(PayRules.cardUsable("TEMP_BLOCKED", 2000, 1000));
        assertFalse(PayRules.cardUsable("INACTIVE", 2000, 1000));
    }

    @Test
    void billStatus() {
        assertEquals("UNPAID", PayRules.billStatus("UNPAID", 2000, 1000));
        assertEquals("OVERDUE", PayRules.billStatus("UNPAID", 1000, 2000));
        assertEquals("PAID", PayRules.billStatus("PAID", 1000, 2000));
        assertEquals("CANCELLED", PayRules.billStatus("CANCELLED", 1000, 2000));
        assertTrue(PayRules.billPayable("OVERDUE"));
        assertFalse(PayRules.billPayable("PAID"));
        assertFalse(PayRules.billPayable("CANCELLED"));
    }

    @Test
    void requestsOpen() {
        assertTrue(PayRules.requestOpen("PENDING"));
        assertTrue(PayRules.requestOpen("POSTPONED"));
        assertFalse(PayRules.requestOpen("ACCEPTED"));
        assertFalse(PayRules.requestOpen("REJECTED"));
    }

    @Test
    void interest() {
        assertEquals(0.0, PayRules.interest(1000, 0.01, 0));
        assertEquals(10.0, PayRules.interest(1000, 0.01, 1));
        assertEquals(20.1, PayRules.interest(1000, 0.01, 2));
        assertEquals(0.0, PayRules.interest(-5, 0.01, 3));
        assertEquals(0, PayRules.periodsElapsed(1000, 1500, 1000));
        assertEquals(3, PayRules.periodsElapsed(0, 3500, 1000));
        assertEquals(0, PayRules.periodsElapsed(5000, 1000, 1000));
    }

    @Test
    void recurringAndPeriods() {
        assertEquals(86_400_000L, PayRules.nextRun(0, 1));
        assertEquals(86_400_000L, PayRules.nextRun(0, 0)); // minim 1 zi
        assertEquals(1000 - 86_400_000L, PayRules.periodStart("24h", 1000, 0));
        assertEquals(777L, PayRules.periodStart("season", 1000, 777));
    }

    @Test
    void tokensAreOpaque() {
        String t = PayRules.newToken();
        assertTrue(PayRules.validToken(t));
        assertNotEquals(t, PayRules.newToken());
        assertFalse(PayRules.validToken("FCP-abc"));
        assertFalse(PayRules.validToken(null));
        assertEquals("1,234.50", PayRules.fmt(1234.5));
    }
}
