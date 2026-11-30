package ro.solarstudios.flowcity.bridge.kits;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ro.solarstudios.flowcity.bridge.items.Serials;

class FcGrantTest {
    /** Lumea simulata cu registrul REAL de seriale ({@link Serials}) si un inventar cu sloturi limitate. */
    static final class World implements FcGrant.Port {
        final Serials serials;
        final List<FcGrant.Minted> inv = new ArrayList<>();
        int slots;
        final Set<String> known = new HashSet<>();
        boolean throwOnPlace;

        World(Serials s, int slots) {
            this.serials = s;
            this.slots = slots;
            known.add("radio");
            known.add("catuse");
            known.add("bodycam");
        }

        @Override
        public FcGrant.Minted mint(UUID owner, String id) {
            if (!known.contains(id)) return null;
            String ser = serials.issue(id, owner, -1, 1L);
            return new FcGrant.Minted(id, ser, null, id);
        }

        @Override
        public boolean place(UUID owner, FcGrant.Minted m) {
            if (throwOnPlace) throw new IllegalStateException("boom");
            if (inv.size() >= slots) return false;
            inv.add(m);
            return true;
        }

        @Override
        public void remove(UUID owner, FcGrant.Minted m) {
            inv.removeIf(x -> x.serial.equals(m.serial));
        }

        @Override
        public void forget(String serial) {
            serials.forget(serial);
        }

        @Override
        public boolean has(UUID owner, String id) {
            for (FcGrant.Minted m : inv) if (m.itemId.equals(id) && serials.validate(m.serial, id) == Serials.Check.OK) return true;
            return false;
        }
    }

    static List<KitItem> rows(String... ids) {
        List<KitItem> l = new ArrayList<>();
        for (String id : ids) l.add(new KitItem(KitItem.FCITEM, id, 1));
        return l;
    }

    @TempDir Path dir;
    UUID u = UUID.randomUUID();

    Serials serials() {
        return new Serials(new File(dir.toFile(), "serials.tsv"));
    }

    @Test
    void emitereaProduceSerialeUniceValideInregistrate() {
        Serials s = serials();
        World w = new World(s, 10);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio", "catuse", "bodycam"));
        assertTrue(o.ok);
        assertEquals(3, w.inv.size());
        Set<String> uniq = new HashSet<>();
        for (FcGrant.Minted m : w.inv) {
            assertTrue(uniq.add(m.serial));
            assertEquals(Serials.Check.OK, s.validate(m.serial, m.itemId), "serialul e inregistrat ca la /fcitem give");
        }
        assertEquals(3, s.size());
    }

    @Test
    void inventarPlinAnuleazaTotSiNuConsumaSeriale() {
        Serials s = serials();
        World w = new World(s, 2);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio", "catuse", "bodycam"));
        assertFalse(o.ok);
        assertEquals("FULL", o.code);
        assertTrue(w.inv.isEmpty(), "ce s-a pus deja e scos");
        assertEquals(0, s.size(), "nici un serial nu ramane (nici revocat)");
    }

    @Test
    void itemInexistentAnuleazaTot() {
        Serials s = serials();
        World w = new World(s, 10);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio", "nuexista"));
        assertFalse(o.ok);
        assertEquals("MISSING", o.code);
        assertTrue(w.inv.isEmpty());
        assertEquals(0, s.size());
    }

    @Test
    void exceptiaLaPlasareAnuleazaTot() {
        Serials s = serials();
        World w = new World(s, 10);
        w.throwOnPlace = true;
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio"));
        assertFalse(o.ok);
        assertEquals("ERR", o.code);
        assertEquals(0, s.size());
    }

    @Test
    void jucatorulCuItemValidNuPrimesteUnDublura() {
        Serials s = serials();
        World w = new World(s, 10);
        assertTrue(FcGrant.grant(w, u, rows("radio")).ok);
        FcGrant.Outcome o2 = FcGrant.grant(w, u, rows("radio", "catuse"));
        assertTrue(o2.ok);
        assertEquals(java.util.Collections.singletonList("radio"), o2.skipped);
        assertEquals(1, o2.placed.size());
        assertEquals(3 - 1, w.inv.size());
        assertEquals(2, s.size(), "o singura statie emisa");
    }

    @Test
    void serialRevocatNuBlocheazaUnItemNou() {
        Serials s = serials();
        World w = new World(s, 10);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio"));
        s.revoke(o.placed.get(0).serial);
        FcGrant.Outcome o2 = FcGrant.grant(w, u, rows("radio"));
        assertTrue(o2.ok);
        assertTrue(o2.skipped.isEmpty());
        assertEquals(1, o2.placed.size());
    }

    @Test
    void rollbackulExplicitSterge() {
        Serials s = serials();
        World w = new World(s, 10);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("radio", "bodycam"));
        assertTrue(o.ok);
        FcGrant.rollback(w, u, o);
        assertTrue(w.inv.isEmpty());
        assertEquals(0, s.size());
        FcGrant.rollback(w, u, o);
        assertEquals(0, s.size());
    }

    @Test
    void serialeleSupravietuiescRepornirii() {
        Serials s = serials();
        World w = new World(s, 10);
        FcGrant.Outcome o = FcGrant.grant(w, u, rows("catuse"));
        String serial = o.placed.get(0).serial;
        Serials reloaded = serials();
        assertEquals(Serials.Check.OK, reloaded.validate(serial, "catuse"));
        FcGrant.rollback(w, u, o);
        assertEquals(Serials.Check.UNKNOWN, serials().validate(serial, "catuse"));
    }
}
