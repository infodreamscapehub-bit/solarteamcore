package ro.solarstudios.flowcity.bridge.notify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio;

class NotifyRulesTest {
    private final UUID u = UUID.randomUUID();

    // ------------------------------------------------------------------ limitare de ritm

    @Test
    void rateLimiterDropsLowPriorityAfterBurst() {
        NotifyRules.RateLimiter r = new NotifyRules.RateLimiter(2, 3);
        long t = 1000;
        assertTrue(r.allow(u, Prio.NORMAL, t));
        assertTrue(r.allow(u, Prio.NORMAL, t));
        assertTrue(r.allow(u, Prio.NORMAL, t));
        assertFalse(r.allow(u, Prio.NORMAL, t));
        assertFalse(r.allow(u, Prio.LOW, t));
        assertEquals(2, r.limitedCount());
    }

    @Test
    void rateLimiterRefillsOverTime() {
        NotifyRules.RateLimiter r = new NotifyRules.RateLimiter(2, 2);
        assertTrue(r.allow(u, Prio.NORMAL, 0));
        assertTrue(r.allow(u, Prio.NORMAL, 0));
        assertFalse(r.allow(u, Prio.NORMAL, 0));
        assertTrue(r.allow(u, Prio.NORMAL, 600)); // ~1.2 jetoane
        assertFalse(r.allow(u, Prio.NORMAL, 600));
    }

    @Test
    void importantAndCriticalAreNeverDropped() {
        NotifyRules.RateLimiter r = new NotifyRules.RateLimiter(1, 1);
        for (int i = 0; i < 20; i++) {
            assertTrue(r.allow(u, Prio.IMPORTANT, 0));
            assertTrue(r.allow(u, Prio.HIGH, 0));
            assertTrue(r.allow(u, Prio.CRITICAL, 0));
        }
        assertEquals(0, r.limitedCount());
    }

    @Test
    void rateLimiterIsPerPlayer() {
        NotifyRules.RateLimiter r = new NotifyRules.RateLimiter(1, 1);
        UUID other = UUID.randomUUID();
        assertTrue(r.allow(u, Prio.NORMAL, 0));
        assertFalse(r.allow(u, Prio.NORMAL, 0));
        assertTrue(r.allow(other, Prio.NORMAL, 0));
    }

    // ------------------------------------------------------------------ grupare

    @Test
    void identicalNotificationsAreGroupedInsideWindow() {
        NotifyRules.Grouper g = new NotifyRules.Grouper(4000);
        String k = NotifyRules.Grouper.key(NotifyCategory.INFO, "Taxi", "Cursa");
        assertNull(g.merge(u, k, 0));
        g.remember(u, k, 7, 0);
        NotifyRules.Grouper.Entry e = g.merge(u, k, 1000);
        assertNotNull(e);
        assertEquals(7, e.id);
        assertEquals(2, e.count);
        assertEquals(3, g.merge(u, k, 2000).count);
    }

    @Test
    void groupingExpiresAndDistinguishesContent() {
        NotifyRules.Grouper g = new NotifyRules.Grouper(1000);
        String k = NotifyRules.Grouper.key(NotifyCategory.INFO, "A", "b");
        g.remember(u, k, 1, 0);
        assertNull(g.merge(u, k, 5000));
        g.remember(u, k, 2, 5000);
        assertNull(g.merge(u, NotifyRules.Grouper.key(NotifyCategory.INFO, "A", "c"), 5100));
        assertNull(g.merge(u, NotifyRules.Grouper.key(NotifyCategory.ERROR, "A", "b"), 5100));
        assertNull(g.merge(UUID.randomUUID(), k, 5100));
    }

    // ------------------------------------------------------------------ retentie

    @Test
    void retentionKeepsOfficialAndDropsTemporarySuccess() {
        long h = 3_600_000L;
        assertEquals(12 * h, NotifyRules.ttlMs(NotifyCategory.SUCCESS, Prio.NORMAL));
        assertEquals(6 * h, NotifyRules.ttlMs(NotifyCategory.BP_XP, Prio.LOW));
        assertEquals(72 * h, NotifyRules.ttlMs(NotifyCategory.INFO, Prio.NORMAL));
        assertEquals(60 * 24 * h, NotifyRules.ttlMs(NotifyCategory.FOUNDER, Prio.HIGH));
        assertTrue(NotifyRules.archived(Prio.IMPORTANT));
        assertFalse(NotifyRules.archived(Prio.NORMAL));
    }

    @Test
    void clipStripsControlCharsAndLimitsLength() {
        assertEquals("a b", NotifyRules.clip("a\n\tb", 10));
        assertEquals("abc", NotifyRules.clip("abcdef", 3));
        assertEquals("", NotifyRules.clip(null, 5));
    }

    // ------------------------------------------------------------------ categorii

    @Test
    void everyCategoryHasSaneDefaults() {
        for (NotifyCategory c : NotifyCategory.values()) {
            assertTrue(c.durMs >= 1500, c.name());
            assertFalse(c.icon.isEmpty(), c.name());
            assertTrue(NotifyConfig.SOUNDS.contains(c.sound), c.name());
            assertTrue((c.color & 0xFF000000) == 0, c.name() + " culoare fara alfa");
        }
    }

    @Test
    void legacyTypesMapToCategories() {
        assertEquals(NotifyCategory.SUCCESS, NotifyCategory.fromLegacy("OK"));
        assertEquals(NotifyCategory.ERROR, NotifyCategory.fromLegacy("BAD"));
        assertEquals(NotifyCategory.WARNING, NotifyCategory.fromLegacy("warn"));
        assertEquals(NotifyCategory.PAYDAY, NotifyCategory.fromLegacy("PAYDAY"));
        assertEquals(NotifyCategory.INFO, NotifyCategory.fromLegacy("necunoscut"));
        assertEquals("PAYDAY", NotifyCategory.PAYDAY.legacyType());
        assertEquals("MONEY", NotifyCategory.BANK_IN.legacyType());
    }

    @Test
    void officialAndLiveCategoriesAreRestrictedAndCriticalAreMandatory() {
        assertTrue(NotifyCategory.FOUNDER.restricted());
        assertTrue(NotifyCategory.LIVE_YOUTUBE.restricted());
        assertTrue(NotifyCategory.SYS_RESTART.restricted());
        assertFalse(NotifyCategory.SUCCESS.restricted());
        assertTrue(NotifyCategory.EMERGENCY.mandatory());
        assertTrue(NotifyCategory.SYS_RESTART.mandatory());
        assertFalse(NotifyCategory.FOUNDER.mandatory());
        assertEquals(NotifyCategory.Pos.TOP, NotifyCategory.LIVE_TWITCH.pos);
        assertEquals(NotifyCategory.Pos.LEFT, NotifyCategory.BP_LEVEL.pos);
        assertEquals(NotifyCategory.Pos.COMPACT, NotifyCategory.HUD_FUEL.pos);
        assertEquals(NotifyCategory.Pos.CENTER, NotifyCategory.CONFIRM.pos);
    }

    // ------------------------------------------------------------------ configurare admin

    @Test
    void configRejectsDisablingMandatoryAlerts() {
        NotifyConfig cfg = new NotifyConfig();
        assertNotNull(cfg.set(NotifyCategory.EMERGENCY, "enabled", "false"));
        assertTrue(cfg.get(NotifyCategory.EMERGENCY).enabled);
        assertNotNull(cfg.set(NotifyCategory.SYS_RESTART, "prio", "LOW"));
        assertNull(cfg.set(NotifyCategory.SUCCESS, "enabled", "false"));
        assertFalse(cfg.get(NotifyCategory.SUCCESS).enabled);
    }

    @Test
    void configClampsAndValidates() {
        NotifyConfig cfg = new NotifyConfig();
        assertNull(cfg.set(NotifyCategory.INFO, "ms", "999999"));
        assertEquals(30000, cfg.get(NotifyCategory.INFO).durMs);
        assertNull(cfg.set(NotifyCategory.INFO, "ms", "10"));
        assertEquals(1500, cfg.get(NotifyCategory.INFO).durMs);
        assertNotNull(cfg.set(NotifyCategory.INFO, "sound", "boom"));
        assertNotNull(cfg.set(NotifyCategory.INFO, "pos", "NOWHERE"));
        assertNotNull(cfg.set(NotifyCategory.INFO, "ms", "abc"));
        assertNull(cfg.set(NotifyCategory.INFO, "vol", "7"));
        assertEquals(1f, cfg.get(NotifyCategory.INFO).vol);
    }

    @Test
    void configRoundTripsOnlyDifferences() {
        NotifyConfig cfg = new NotifyConfig();
        cfg.set(NotifyCategory.SUCCESS, "pos", "LEFT");
        cfg.set(NotifyCategory.SUCCESS, "sound", "none");
        cfg.set(NotifyCategory.ERROR, "enabled", "false");
        cfg.ratePerSecond = 9;
        String json = cfg.toJson();
        assertFalse(json.contains("\"INFO\""));
        NotifyConfig back = NotifyConfig.fromJson(json);
        assertEquals(NotifyCategory.Pos.LEFT, back.get(NotifyCategory.SUCCESS).pos);
        assertEquals("none", back.get(NotifyCategory.SUCCESS).sound);
        assertFalse(back.get(NotifyCategory.ERROR).enabled);
        assertEquals(9, back.ratePerSecond);
        assertEquals(NotifyCategory.Pos.RIGHT, back.get(NotifyCategory.INFO).pos);
    }

    @Test
    void brokenConfigFallsBackToDefaults() {
        NotifyConfig back = NotifyConfig.fromJson("{ nu e json");
        assertEquals(NotifyCategory.SUCCESS.durMs, back.get(NotifyCategory.SUCCESS).durMs);
        assertTrue(NotifyConfig.fromJson("").get(NotifyCategory.ERROR).enabled);
    }

    // ------------------------------------------------------------------ preferinte jucator

    @Test
    void prefsClampValuesAndNeverSilenceCriticalAlerts() {
        JsonObject o = new JsonParser().parse("{\"scale\":9,\"dur\":0.01,\"vol\":-3,\"off\":[\"ANNOUNCE\",\"SYSTEM\",\"SERVICES\",\"INVENTAT\"]}").getAsJsonObject();
        NotifyPrefs p = NotifyPrefs.fromJson(o);
        assertEquals(1.4f, p.scale);
        assertEquals(0.5f, p.dur);
        assertEquals(0f, p.vol);
        NotifyConfig cfg = new NotifyConfig();
        // grupul ANNOUNCE e oprit, dar alerta critica (EMERGENCY, in acelasi grup) trece
        assertFalse(p.wants(cfg.get(NotifyCategory.FOUNDER)));
        assertTrue(p.wants(cfg.get(NotifyCategory.EMERGENCY)));
        assertTrue(p.wants(cfg.get(NotifyCategory.SYS_RESTART)));
        assertTrue(p.wants(cfg.get(NotifyCategory.SUCCESS)));
    }

    @Test
    void prefsOnlyAllowSideSwapAndSurviveGarbage() {
        NotifyPrefs p = NotifyPrefs.fromJson("{\"side\":{\"BANKING\":\"LEFT\",\"JOBS\":\"CENTER\",\"XXX\":\"LEFT\"}}");
        assertEquals(NotifyCategory.Pos.LEFT, p.side.get(NotifyCategory.Group.BANKING));
        assertFalse(p.side.containsKey(NotifyCategory.Group.JOBS));
        NotifyPrefs d = NotifyPrefs.fromJson("nu e json");
        assertEquals(1f, d.scale);
        NotifyPrefs rt = NotifyPrefs.fromJson(p.toJson().toString());
        assertEquals(NotifyCategory.Pos.LEFT, rt.side.get(NotifyCategory.Group.BANKING));
    }

    // ------------------------------------------------------------------ actiuni

    @Test
    void actionsEncodeAndDecode() {
        NotifyAction a = NotifyAction.open("app:bank", "Vezi tranzacția");
        NotifyAction b = NotifyAction.decode(a.encode());
        assertEquals(NotifyAction.OPEN, b.kind);
        assertEquals("app:bank", b.target);
        assertEquals("VEZI TRANZACȚIA", b.label);
        assertEquals("bp.claimall", NotifyAction.decode(NotifyAction.server("bp.claimall", "Ia recompensa").encode()).target);
    }

    @Test
    void actionsRejectUnknownTargetsAndBadUrls() {
        assertThrows(IllegalArgumentException.class, () -> NotifyAction.open("command:op me", "x"));
        assertThrows(IllegalArgumentException.class, () -> NotifyAction.url("javascript:alert(1)", "x"));
        assertThrows(IllegalArgumentException.class, () -> NotifyAction.url("https://a.ro/x y", "x"));
        assertThrows(IllegalArgumentException.class, () -> NotifyAction.url("https://a.ro/x|y", "x"));
        assertEquals("https://youtube.com/live/1", NotifyAction.url("https://youtube.com/live/1", "Open").target);
        assertNull(NotifyAction.decode("OPEN|command:op|X"));
        assertNull(NotifyAction.decode("garbage"));
        assertNull(NotifyAction.decode(""));
    }
}
