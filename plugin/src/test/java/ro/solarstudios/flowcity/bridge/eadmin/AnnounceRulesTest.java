package ro.solarstudios.flowcity.bridge.eadmin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Cat;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Draft;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Entry;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Prio;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Rights;

class AnnounceRulesTest {
    private final AnnounceRules.Limits l = new AnnounceRules.Limits();

    private Draft ok() {
        Draft d = new Draft();
        d.title = "Restart";
        d.text = "Serverul se repornește în 10 minute.";
        return d;
    }

    @Test
    void anuntValidTrece() {
        assertNull(AnnounceRules.validate(ok(), l));
    }

    @Test
    void titluSiMesajObligatoriiSiLimitate() {
        Draft d = ok();
        d.title = "";
        assertNotNull(AnnounceRules.validate(d, l));
        d = ok();
        d.text = "";
        assertNotNull(AnnounceRules.validate(d, l));
        d = ok();
        d.text = new String(new char[l.textMax + 1]).replace((char) 0, (char) 120);
        assertNotNull(AnnounceRules.validate(d, l));
    }

    @Test
    void durataSiRepetariInLimite() {
        Draft d = ok();
        d.secs = l.secsMin - 1;
        assertNotNull(AnnounceRules.validate(d, l));
        d.secs = l.secsMax + 1;
        assertNotNull(AnnounceRules.validate(d, l));
        d = ok();
        d.repeat = 3;
        d.everyMin = 1;
        assertNotNull(AnnounceRules.validate(d, l));
        d.everyMin = 10;
        assertNull(AnnounceRules.validate(d, l));
    }

    @Test
    void sanitizeTaieCodurileDeCuloare() {
        assertEquals("a b", AnnounceRules.sanitize("a§cb".replace("§c", " "), 50));
        assertFalse(AnnounceRules.sanitize("§4Roșu§r", 50).contains("§"));
        assertEquals(5, AnnounceRules.sanitize("abcdefghij", 5).length());
    }

    @Test
    void permisiunileSeImplica() {
        Rights r = AnnounceRules.rights(false, false, true, false, false, -1, 3);
        assertTrue(r.broadcast && r.create && r.view);
        assertFalse(r.manage);
        Rights none = AnnounceRules.rights(false, false, false, false, false, -1, 3);
        assertFalse(none.any());
        Rights view = AnnounceRules.rights(true, false, false, false, false, -1, 3);
        assertTrue(view.view);
        assertFalse(view.broadcast);
        Rights mg = AnnounceRules.rights(false, false, false, true, false, -1, 3);
        assertTrue(mg.broadcast && mg.view);
    }

    @Test
    void fondatorulCereNodSiNivel() {
        assertTrue(AnnounceRules.mayAnnounce(true, 4, 3));
        assertFalse(AnnounceRules.mayAnnounce(true, 1, 3));
        assertFalse(AnnounceRules.mayAnnounce(false, 5, 3));
        assertFalse(AnnounceRules.mayAnnounce(true, -1, 3));
    }

    @Test
    void categoriileRestrictionateCerNodSauManage() {
        Rights bc = AnnounceRules.rights(false, false, true, false, false, -1, 3);
        assertTrue(AnnounceRules.canUseCategory(bc, Cat.GENERAL, false, false));
        assertFalse(AnnounceRules.canUseCategory(bc, Cat.POLICE, false, true));
        assertTrue(AnnounceRules.canUseCategory(bc, Cat.POLICE, true, true));
        Rights mg = AnnounceRules.rights(false, false, false, true, false, -1, 3);
        assertTrue(AnnounceRules.canUseCategory(mg, Cat.EMERGENCY, false, true));
        Rights view = AnnounceRules.rights(true, false, false, false, false, -1, 3);
        assertFalse(AnnounceRules.canUseCategory(view, Cat.GENERAL, true, false));
    }

    @Test
    void staffVedeDoarStaff() {
        assertFalse(AnnounceRules.receives(Cat.STAFF, false));
        assertTrue(AnnounceRules.receives(Cat.STAFF, true));
        assertTrue(AnnounceRules.receives(Cat.POLICE, false));
    }

    @Test
    void alertaEsteMereuUrgenta() {
        Draft d = ok();
        d.cat = Cat.EMERGENCY;
        d.prio = Prio.INFO;
        assertEquals(Prio.URGENT, AnnounceRules.effectivePrio(d));
        d.cat = Cat.GENERAL;
        assertEquals(Prio.INFO, AnnounceRules.effectivePrio(d));
    }

    @Test
    void pauzaIntreAnunturi() {
        assertTrue(AnnounceRules.cooldownOk(0, 1000, l));
        assertFalse(AnnounceRules.cooldownOk(1000, 1000 + l.cooldownMs - 1, l));
        assertTrue(AnnounceRules.cooldownOk(1000, 1000 + l.cooldownMs, l));
    }

    @Test
    void programareaSiRepetarileSeEpuizeaza() {
        Entry e = new Entry();
        e.id = 1;
        e.draft = ok();
        e.draft.everyMin = 5;
        e.left = 2;
        e.nextAt = 100;
        List<Entry> pend = new ArrayList<Entry>();
        pend.add(e);
        assertEquals(0, AnnounceRules.due(pend, 50).size());
        assertEquals(1, AnnounceRules.due(pend, 100).size());
        assertEquals(1, pend.size());
        assertEquals(100 + 5 * 60_000L, e.nextAt);
        assertEquals(1, AnnounceRules.due(pend, e.nextAt).size());
        assertTrue(pend.isEmpty());
    }
}
