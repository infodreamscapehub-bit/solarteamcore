package ro.solarstudios.flowcity.bridge.kits;

import static org.junit.jupiter.api.Assertions.*;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KitRulesTest {
    static final ZoneId Z = ZoneId.of("UTC");

    private static long ms(int y, int mo, int d, int h) {
        return ZonedDateTime.of(y, mo, d, h, 0, 0, 0, Z).toInstant().toEpochMilli();
    }

    @Test
    void dailyResetsAtFixedHour() {
        KitDef d = new KitDef();
        d.cd = KitDef.Cd.DAILY;
        d.resetHour = 6;
        long last = ms(2026, 11, 10, 9);
        assertEquals(ms(2026, 11, 11, 6), KitRules.nextAvailable(d, last, Z));
        long early = ms(2026, 11, 10, 3);
        assertEquals(ms(2026, 11, 10, 6), KitRules.nextAvailable(d, early, Z));
    }

    @Test
    void weeklyResetsOnChosenWeekday() {
        KitDef d = new KitDef();
        d.cd = KitDef.Cd.WEEKLY;
        d.weekday = 1; // luni
        d.resetHour = 6;
        long last = ms(2026, 11, 11, 12); // miercuri
        assertEquals(ms(2026, 11, 16, 6), KitRules.nextAvailable(d, last, Z));
        long monday = ms(2026, 11, 9, 8); // luni dupa ora de reset
        assertEquals(ms(2026, 11, 16, 6), KitRules.nextAvailable(d, monday, Z));
    }

    @Test
    void onceNeverExpiresAndFreshIsAvailable() {
        KitDef d = new KitDef();
        d.cd = KitDef.Cd.ONCE;
        assertEquals(0, KitRules.nextAvailable(d, 0, Z));
        assertEquals(Long.MAX_VALUE, KitRules.remaining(d, 5, 10, Z));
    }

    @Test
    void hoursCooldown() {
        KitDef d = new KitDef();
        d.cd = KitDef.Cd.HOURS;
        d.hours = 2;
        assertEquals(3_600_000L, KitRules.remaining(d, 0 + 1000, 1000 + 3_600_000L, Z));
        assertEquals(0, KitRules.remaining(d, 1000, 1000 + 2 * 3_600_000L, Z));
    }

    @Test
    void accessRulesCoverUuidPermissionJobAndRank() {
        KitDef d = new KitDef();
        KitRules.Subject s = new KitRules.Subject();
        s.uuid = UUID.randomUUID();
        s.perm = p -> false;
        assertNull(KitRules.denied(d, s));
        d.uuids.add(UUID.randomUUID().toString());
        assertNotNull(KitRules.denied(d, s));
        d.uuids.add(s.uuid.toString().toUpperCase());
        assertNull(KitRules.denied(d, s));
        d.permission = "x.y";
        assertNotNull(KitRules.denied(d, s));
        Set<String> has = new HashSet<>(Arrays.asList("x.y"));
        s.perm = has::contains;
        assertNull(KitRules.denied(d, s));
        d.jobs.add("farmer");
        assertNotNull(KitRules.denied(d, s));
        s.job = "farmer";
        d.minLevel = 3;
        assertNotNull(KitRules.denied(d, s));
        s.jobLevel = 3;
        assertNull(KitRules.denied(d, s));
        d.rankMin = 2;
        d.rankMax = 3;
        assertNotNull(KitRules.denied(d, s));
        s.rank = 2;
        assertNull(KitRules.denied(d, s));
        s.rank = 4;
        assertNotNull(KitRules.denied(d, s));
    }

    @Test
    void slotMath() {
        List<int[]> st = new ArrayList<>();
        st.add(new int[] {130, 64});
        st.add(new int[] {1, 1});
        assertEquals(4, KitRules.slotsNeeded(st));
    }

    @Test
    void defaultKitsAreValidAndComplete() {
        List<KitDef> all = KitDefaults.all();
        Set<String> ids = new HashSet<>();
        for (KitDef d : all) {
            assertNull(d.problem(), d.id);
            assertTrue(ids.add(d.id), "duplicat " + d.id);
            for (KitItem k : d.items) {
                if (KitItem.FCITEM.equals(k.type)) assertTrue(k.id.matches("[a-z0-9_]+"), k.id);
                else assertTrue(k.id.startsWith("@") || k.id.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+"), k.id);
            }
        }
        for (String need : new String[] {"starter", "daily", "weekly", "community", "discord", "special_event", "premium", "police_recruit", "police_officer",
            "police_supervisor", "police_command", "ems_basic", "ems_advanced", "ems_command", "fire_recruit", "firefighter", "fire_senior", "fire_chief",
            "mechanic", "electrician", "farmer", "taxi", "cnn", "new_citizen", "veteran", "event_reward", "season_reward", "founder"}) {
            assertTrue(ids.contains(need), need);
        }
        for (KitDef d : all) if ("founder".equals(d.id)) assertFalse(d.enabled);
    }

    @Test
    void policeAndDepartmentKitsCarryFlowCityEquipment() {
        java.util.Map<String, java.util.List<String>> fc = new java.util.HashMap<>();
        for (KitDef d : KitDefaults.all()) {
            java.util.List<String> l = new ArrayList<>();
            for (KitItem k : d.items) if (KitItem.FCITEM.equals(k.type)) l.add(k.id);
            fc.put(d.id, l);
        }
        assertEquals(java.util.Arrays.asList("radio", "bodycam"), fc.get("police_recruit"));
        for (String id : new String[] {"police_officer", "police_supervisor", "police_command"}) {
            assertEquals(java.util.Arrays.asList("radio", "catuse", "bodycam"), fc.get(id), id);
        }
        for (String id : new String[] {"ems_basic", "ems_advanced", "ems_command", "fire_recruit", "firefighter", "fire_senior", "fire_chief", "mechanic", "taxi", "cnn"}) {
            assertEquals(java.util.Collections.singletonList("radio"), fc.get(id), id);
        }
        assertTrue(fc.get("starter").isEmpty());
    }

    @Test
    void kitJsonRoundTrip() {
        for (KitDef d : KitDefaults.all()) {
            KitDef b = KitDef.fromJson(d.toJson());
            assertEquals(d.toJson().toString(), b.toJson().toString(), d.id);
        }
    }

    @Test
    void invalidAmountsAreClamped() {
        KitItem k = new KitItem(KitItem.GUN, "tacz:glock_17", 99);
        k.clamp();
        assertEquals(16, k.count);
        KitItem z = new KitItem(KitItem.ITEM, "minecraft:bread", -4);
        z.clamp();
        assertEquals(1, z.count);
    }
}
