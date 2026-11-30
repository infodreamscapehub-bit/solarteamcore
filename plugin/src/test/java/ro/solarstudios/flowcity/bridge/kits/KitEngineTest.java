package ro.solarstudios.flowcity.bridge.kits;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KitEngineTest {
    /** Lumea simulata: inventar cu N sloturi libere, registru cu id-uri cunoscute, banca. */
    static final class FakeWorld implements KitEngine.Delivery {
        int freeSlots = 36;
        final Map<String, Integer> given = new HashMap<>();
        int money;
        int giveCalls;
        boolean modUp = true;
        final List<String> registry = new ArrayList<>();
        final List<String> fcKnown = new ArrayList<>();

        @Override
        public String fcMissing(String id) {
            return fcKnown.contains(id) ? null : "Item FlowCity necunoscut: " + id;
        }

        @Override
        public Map<String, String> scan(List<KitItem> rows) {
            if (!modUp) return null;
            Map<String, String> miss = new HashMap<>();
            for (KitItem k : rows) {
                if (k.isToken() || !registry.contains(k.id)) miss.put(k.key(), k.id.startsWith("@") ? "Rucsac: modul nu e instalat" : "Item inexistent: " + k.id);
            }
            return miss;
        }

        @Override
        public KitEngine.GiveResult give(UUID u, KitDef.Bundle b) {
            giveCalls++;
            if (b.items.size() > freeSlots) return KitEngine.GiveResult.fail("FULL", "plin");
            freeSlots -= b.items.size();
            List<String> lines = new ArrayList<>();
            for (KitItem k : b.items) {
                given.merge(k.id, k.count, Integer::sum);
                lines.add(k.count + "x " + k.id);
            }
            return KitEngine.GiveResult.ok(lines);
        }

        @Override
        public boolean credit(UUID u, int m, String why) {
            money += m;
            return true;
        }
    }

    @TempDir Path dir;
    FakeWorld world;
    KitStore store;
    KitEngine engine;
    AtomicLong now;
    UUID u = UUID.randomUUID();
    KitRules.Subject subj;

    @BeforeEach
    void setUp() {
        world = new FakeWorld();
        world.registry.add("minecraft:bread");
        world.registry.add("minecraft:diamond");
        world.registry.add("tacz:glock_17");
        world.registry.add("tacz:9mm");
        now = new AtomicLong(1_700_000_000_000L);
        store = new KitStore(dir);
        engine = new KitEngine(store, world, ZoneId.of("UTC"), now::get);
        engine.configure("store", 0, 5);
        subj = new KitRules.Subject();
        subj.uuid = u;
        subj.name = "Test";
        subj.perm = p -> true;
        KitDef d = new KitDef();
        d.id = "starter";
        d.name = "Starter";
        d.cd = KitDef.Cd.HOURS;
        d.hours = 24;
        d.items.add(new KitItem(KitItem.ITEM, "minecraft:bread", 8));
        d.items.add(new KitItem(KitItem.GUN, "tacz:glock_17", 1));
        d.items.add(new KitItem(KitItem.AMMO, "tacz:9mm", 60));
        d.money = 250;
        d.sanitize();
        store.putKit(d);
    }

    private KitEngine.Result claim(String op) {
        return engine.claim(subj, "starter", op, "Test");
    }

    @Test
    void claimGrantsItemsAndMoneyOnce() {
        KitEngine.Result r = claim("op-00000001");
        assertTrue(r.ok, r.msg);
        assertEquals("OK", r.code);
        assertEquals(8, (int) world.given.get("minecraft:bread"));
        assertEquals(250, world.money);
        assertEquals(1, store.claim(u, "starter").count);
    }

    @Test
    void duplicateOperationIdIsIgnored() {
        assertTrue(claim("op-00000001").ok);
        now.addAndGet(60 * 3_600_000L); // cooldown trecut, dar acelasi op => replay
        KitEngine.Result r = claim("op-00000001");
        assertEquals("DUPLICATE", r.code);
        assertEquals(1, world.giveCalls);
    }

    @Test
    void cooldownBlocksUntilItExpires() {
        assertTrue(claim("op-00000001").ok);
        now.addAndGet(3_600_000L);
        KitEngine.Result r = claim("op-00000002");
        assertEquals("COOLDOWN", r.code);
        assertTrue(r.remaining > 22 * 3_600_000L);
        now.addAndGet(24 * 3_600_000L);
        assertTrue(claim("op-00000003").ok);
        assertEquals(2, store.claim(u, "starter").count);
    }

    @Test
    void cooldownSurvivesRestart() throws Exception {
        assertTrue(claim("op-00000001").ok);
        KitStore again = new KitStore(dir);
        again.load();
        KitEngine e2 = new KitEngine(again, world, ZoneId.of("UTC"), now::get);
        e2.configure("store", 0, 5);
        assertEquals("COOLDOWN", e2.claim(subj, "starter", "op-00000009", "Test").code);
        assertEquals(1, world.giveCalls);
        assertTrue(again.hasOp(u, "op-00000001"));
    }

    @Test
    void fullInventoryGoesToStorageWithoutDuplication() {
        world.freeSlots = 1;
        KitEngine.Result r = claim("op-00000001");
        assertEquals("STORED", r.code);
        assertTrue(r.ok);
        assertEquals(0, world.given.size());
        assertEquals(250, world.money);
        assertEquals(1, store.pending(u).size());
        // jucatorul face loc
        world.freeSlots = 10;
        KitStore.Pending p = store.pending(u).get(0);
        KitEngine.Result c = engine.collect(u, "Test", p.id);
        assertEquals("OK", c.code, c.msg);
        assertEquals(8, (int) world.given.get("minecraft:bread"));
        assertEquals(0, store.pending(u).size());
        // a doua ridicare nu da nimic
        assertEquals("DUPLICATE", engine.collect(u, "Test", p.id).code);
        assertEquals(8, (int) world.given.get("minecraft:bread"));
        assertEquals(250, world.money); // banii nu se platesc de doua ori
    }

    @Test
    void denyPolicyRollsBackAndKeepsCooldownFree() {
        engine.configure("deny", 0, 5);
        world.freeSlots = 0;
        KitEngine.Result r = claim("op-00000001");
        assertEquals("FULL", r.code);
        assertNull(store.claim(u, "starter"));
        world.freeSlots = 10;
        assertTrue(claim("op-00000002").ok);
    }

    @Test
    void missingRegistryItemMakesKitUnavailableAndNotClaimable() {
        KitDef d = store.kit("starter");
        d.items.add(new KitItem(KitItem.ITEM, "@backpack.small", 1));
        engine.invalidate();
        KitEngine.Status st = engine.status(d, subj);
        assertEquals("UNAVAILABLE", st.state);
        KitEngine.Result r = claim("op-00000001");
        assertEquals("UNAVAILABLE", r.code);
        assertEquals(0, world.giveCalls);
        assertNull(store.claim(u, "starter"));
    }

    @Test
    void unreachableModBlocksClaim() {
        world.modUp = false;
        assertEquals("UNAVAILABLE", claim("op-00000001").code);
    }

    @Test
    void deniedWithoutPermissionAndRank() {
        KitDef d = store.kit("starter");
        d.permission = "flowcity.kit.starter";
        subj.perm = p -> false;
        assertEquals("DENIED", claim("op-00000001").code);
        subj.perm = p -> true;
        d.rankMin = 2;
        subj.rank = 1;
        assertEquals("DENIED", claim("op-00000002").code);
        subj.rank = 3;
        assertTrue(claim("op-00000003").ok);
    }

    @Test
    void rapidClicksAreThrottled() {
        engine.configure("store", 700, 5);
        assertTrue(claim("op-00000001").ok);
        assertEquals("BUSY", claim("op-00000002").code);
        assertEquals(1, world.giveCalls);
    }

    @Test
    void storageIsCapped() {
        world.freeSlots = 0;
        engine.configure("store", 0, 1);
        KitDef d = store.kit("starter");
        d.cd = KitDef.Cd.HOURS;
        d.hours = 1;
        assertEquals("STORED", claim("op-00000001").code);
        now.addAndGet(2 * 3_600_000L);
        assertEquals("FULL", claim("op-00000002").code);
        assertEquals(1, store.pending(u).size());
    }

    @Test
    void adminResetNeedsReasonAndFreesTheKit() {
        assertTrue(claim("op-00000001").ok);
        assertFalse(engine.adminReset(u, "Test", "starter", "admin", " "));
        assertEquals("COOLDOWN", claim("op-00000002").code);
        assertTrue(engine.adminReset(u, "Test", "starter", "admin", "bug"));
        assertTrue(claim("op-00000003").ok);
        boolean sawReset = false;
        for (com.google.gson.JsonObject h : store.history("starter", "", 0, 50)) if ("RESET".equals(h.get("status").getAsString())) sawReset = true;
        assertTrue(sawReset);
    }

    @Test
    void uncertainPendingClaimStaysConsumedAfterCrash() throws Exception {
        store.recordClaim(u, "starter", now.get(), "op-crash0001", "PENDING"); // cadere intre scriere si livrare
        store.save();
        KitStore again = new KitStore(dir);
        again.load();
        assertEquals(1, again.uncertain().size());
        KitEngine e2 = new KitEngine(again, world, ZoneId.of("UTC"), now::get);
        e2.configure("store", 0, 5);
        assertEquals("COOLDOWN", e2.claim(subj, "starter", "op-00000009", "Test").code);
        assertEquals(0, world.giveCalls);
    }

    @Test
    void storeFileIsWrittenAtomically() throws Exception {
        assertTrue(claim("op-00000001").ok);
        assertTrue(Files.exists(dir.resolve("kits-data.json")));
        assertFalse(Files.exists(dir.resolve("kits-data.json.tmp")));
    }

    private KitDef fcKit() {
        KitDef d = new KitDef();
        d.id = "police_fc";
        d.name = "Politie FC";
        d.cd = KitDef.Cd.HOURS;
        d.hours = 24;
        d.items.add(new KitItem(KitItem.ITEM, "minecraft:bread", 2));
        d.items.add(new KitItem(KitItem.FCITEM, "Radio", 1));
        d.items.add(new KitItem(KitItem.FCITEM, "catuse", 1));
        d.sanitize();
        store.putKit(d);
        return d;
    }

    @Test
    void fcItemRowsAreNormalizedAndDelivered() {
        world.fcKnown.add("radio");
        world.fcKnown.add("catuse");
        fcKit();
        assertEquals("radio", store.kit("police_fc").items.get(1).id, "id-ul FlowCity e cu litere mici");
        KitEngine.Result r = engine.claim(subj, "police_fc", "op-fc000001", "Test");
        assertTrue(r.ok, r.msg);
        assertEquals(1, (int) world.given.get("radio"));
        assertEquals(1, (int) world.given.get("catuse"));
    }

    @Test
    void unknownFcItemMakesKitUnavailableAndGrantsNothing() {
        world.fcKnown.add("radio");
        fcKit();
        KitEngine.Result r = engine.claim(subj, "police_fc", "op-fc000002", "Test");
        assertEquals("UNAVAILABLE", r.code);
        assertEquals(0, world.giveCalls);
        assertNull(store.claim(u, "police_fc"), "cooldown-ul nu se consuma");
    }

    @Test
    void fullInventoryKeepsFcRowsInStorageWithoutSerials() {
        world.fcKnown.add("radio");
        world.fcKnown.add("catuse");
        fcKit();
        world.freeSlots = 0;
        KitEngine.Result r = engine.claim(subj, "police_fc", "op-fc000003", "Test");
        assertEquals("STORED", r.code);
        KitStore.Pending p = store.pending(u).get(0);
        int fcRows = 0;
        for (KitItem k : p.bundle.items) if (KitItem.FCITEM.equals(k.type)) fcRows++;
        assertEquals(2, fcRows, "in depozit raman doar randurile; seriale se emit abia la livrare");
        world.freeSlots = 10;
        KitEngine.Result c = engine.collect(u, "Test", p.id);
        assertTrue(c.ok, c.msg);
        assertEquals(1, (int) world.given.get("radio"));
    }
}
