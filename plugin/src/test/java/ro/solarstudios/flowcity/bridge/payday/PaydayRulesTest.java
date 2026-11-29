package ro.solarstudios.flowcity.bridge.payday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.payday.PaydayRules.Tier;

class PaydayRulesTest {
    private static Map<String, Object> tier(Object players, Object mult, Object flat, String label) {
        Map<String, Object> m = new HashMap<>();
        m.put("players", players);
        m.put("multiplier", mult);
        m.put("flat", flat);
        m.put("label", label);
        return m;
    }

    private List<Tier> tiers() {
        return PaydayRules.parseTiers(Arrays.asList(
            tier(30, 1.5, 100, "varf"), tier(5, 1.0, 0, "liniste"), tier(10, 1.15, 0, "activ"), tier(20, 1.3, 50, "plin")));
    }

    // ------------------------------------------------------------------ prag

    @Test
    void thresholdNeedsMinimumActivePlayers() {
        assertFalse(PaydayRules.shouldRun(4, 5));
        assertTrue(PaydayRules.shouldRun(5, 5));
        assertTrue(PaydayRules.shouldRun(40, 5));
        assertTrue(PaydayRules.shouldRun(1, 0)); // prag invalid -> minim 1
    }

    // ------------------------------------------------------------------ trepte

    @Test
    void tiersAreParsedAndSorted() {
        List<Tier> t = tiers();
        assertEquals(4, t.size());
        assertEquals(5, t.get(0).min);
        assertEquals(30, t.get(3).min);
    }

    @Test
    void invalidAndDuplicateTiersAreIgnored() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(tier(0, 1.0, 0, "x"));        // prag invalid
        raw.add(tier(10, -1.0, 0, "x"));      // multiplicator negativ
        raw.add(tier(10, 1.2, -5, "x"));      // suma fixa negativa
        raw.add(tier(10, 1.2, 0, "ok"));
        raw.add(tier(10, 9.0, 0, "dublura")); // acelasi prag
        raw.add(tier("12", "1.4", "7", "text")); // numere ca text
        raw.add(null);
        List<Tier> t = PaydayRules.parseTiers(raw);
        assertEquals(2, t.size());
        assertEquals("ok", t.get(0).label);
        assertEquals(12, t.get(1).min);
        assertEquals(1.4, t.get(1).mult, 1e-9);
        assertEquals(7, t.get(1).flat);
    }

    @Test
    void highestReachedTierWins() {
        List<Tier> t = tiers();
        assertEquals(5, PaydayRules.tierFor(5, t).min);
        assertEquals(5, PaydayRules.tierFor(9, t).min);
        assertEquals(10, PaydayRules.tierFor(10, t).min);
        assertEquals(20, PaydayRules.tierFor(29, t).min);
        assertEquals(30, PaydayRules.tierFor(99, t).min);
    }

    @Test
    void belowFirstTierFallsBackToBase() {
        Tier t = PaydayRules.tierFor(3, tiers());
        assertEquals(0, t.min);
        assertEquals(1.0, t.mult, 1e-9);
        assertEquals(0, t.flat);
        assertEquals(1.0, PaydayRules.tierFor(7, java.util.Collections.<Tier>emptyList()).mult, 1e-9);
    }

    @Test
    void automaticAmountUsesMultiplierAndFlat() {
        List<Tier> t = tiers();
        assertEquals(1000, PaydayRules.automatic(1000, PaydayRules.tierFor(5, t)));
        assertEquals(1150, PaydayRules.automatic(1000, PaydayRules.tierFor(10, t)));
        assertEquals(1350, PaydayRules.automatic(1000, PaydayRules.tierFor(25, t)));
        assertEquals(1600, PaydayRules.automatic(1000, PaydayRules.tierFor(50, t)));
        assertEquals(0, PaydayRules.automatic(-5, PaydayRules.tierFor(5, t)));
    }

    // ------------------------------------------------------------------ impozit

    @Test
    void taxIsRoundedAndNeverExceedsGross() {
        assertEquals(50, PaydayRules.tax(1000, 5));
        assertEquals(0, PaydayRules.tax(1000, 0));
        assertEquals(0, PaydayRules.tax(0, 5));
        assertEquals(1000, PaydayRules.tax(1000, 500)); // procent peste 100 se limiteaza
    }

    // ------------------------------------------------------------------ limite manuale

    @Test
    void manualPaymentLimits() {
        assertNotNull(PaydayRules.checkManual(100, 0, 0, 5000, 100000));          // fara destinatari
        assertNotNull(PaydayRules.checkManual(0, 0, 3, 5000, 100000));            // suma 0
        assertNotNull(PaydayRules.checkManual(-5, 0, 3, 5000, 100000));           // suma negativa
        assertNotNull(PaydayRules.checkManual(5001, 15003, 3, 5000, 100000));     // peste limita pe jucator
        assertNotNull(PaydayRules.checkManual(4000, 120000, 30, 5000, 100000));   // peste limita totala
        assertNull(PaydayRules.checkManual(5000, 100000, 20, 5000, 100000));      // exact la limita
        assertNull(PaydayRules.checkManual(900000, 900000, 1, 0, 0));             // 0 = fara limita
    }

    @Test
    void reasonIsSanitized() {
        assertEquals("Bonus de Craciun", PaydayRules.cleanReason("Bonus de Craciun", 60));
        assertEquals("crosu lrau", PaydayRules.cleanReason("§crosu &lrau", 60));
        assertEquals("abc", PaydayRules.cleanReason("a|b\nc", 60));
        assertEquals("abcde", PaydayRules.cleanReason("abcdefgh", 5));
        assertEquals("", PaydayRules.cleanReason(null, 60));
    }

    // ------------------------------------------------------------------ mesaj chat

    @Test
    void chatLinesFillPlaceholdersAndSkipEmptyOnes() {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("net", "1 150");
        v.put("detail", "Treapta 10+");
        v.put("reason", "");
        List<String> out = PaydayRules.chatLines(Arrays.asList("&6Ai primit &a{net} lei", "&7{detail}", "&7Motiv: {reason}", "&8---"), v);
        assertEquals(3, out.size());
        assertEquals("§6Ai primit §a1 150 lei", out.get(0));
        assertEquals("§7Treapta 10+", out.get(1));
        assertEquals("§8---", out.get(2));
    }

    @Test
    void settingsStepsAreClamped() {
        assertEquals(1, PaydayRules.clamp(-9, 1, 100));
        assertEquals(100, PaydayRules.clamp(500, 1, 100));
        assertEquals(1.2, PaydayRules.stepMult(1.15, 5), 1e-9);
        assertEquals(0.0, PaydayRules.stepMult(0.02, -50), 1e-9);
        assertEquals(20.0, PaydayRules.stepMult(19.98, 50), 1e-9);
    }

    @Test
    void moneyAndMultiplierFormatting() {
        assertEquals("12 345", PaydayRules.money(12345));
        assertEquals("999", PaydayRules.money(999.4));
        assertEquals("-1 000", PaydayRules.money(-1000));
        assertEquals("x1", PaydayRules.mult(1.0));
        assertEquals("x1.15", PaydayRules.mult(1.15));
        assertEquals("x1.5", PaydayRules.mult(1.5));
        assertEquals("x10", PaydayRules.mult(10));
    }
}
