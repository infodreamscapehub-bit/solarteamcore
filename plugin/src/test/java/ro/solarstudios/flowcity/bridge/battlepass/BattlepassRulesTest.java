package ro.solarstudios.flowcity.bridge.battlepass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.battlepass.BattlepassRules.State;

class BattlepassRulesTest {
    @Test
    void nivelulSeCalculeazaDinXpSiNuDepasesteMaximul() {
        assertEquals(0, BattlepassRules.levelOf(99, 100, 30));
        assertEquals(1, BattlepassRules.levelOf(100, 100, 30));
        assertEquals(30, BattlepassRules.levelOf(999_999, 100, 30));
        assertEquals(0, BattlepassRules.levelOf(-5, 100, 30));
    }

    @Test
    void starileNivelului() {
        assertEquals(State.LOCKED, BattlepassRules.stateOf(9, 5, true, false, false, false));
        assertEquals(State.IN_PROGRESS, BattlepassRules.stateOf(6, 5, true, false, false, false));
        assertEquals(State.COMPLETED, BattlepassRules.stateOf(3, 5, false, false, false, false));
        assertEquals(State.CLAIMABLE, BattlepassRules.stateOf(3, 5, true, false, false, false));
        assertEquals(State.CLAIMED, BattlepassRules.stateOf(3, 5, true, false, false, true));
        // traseul premium ramane blocat fara pass
        assertEquals(State.LOCKED, BattlepassRules.stateOf(3, 5, true, true, false, false));
        assertEquals(State.CLAIMABLE, BattlepassRules.stateOf(3, 5, true, true, true, false));
    }

    @Test
    void revendicareaTuturorNuDubleazaNiciodata() {
        boolean[] free = new boolean[11];
        boolean[] prem = new boolean[11];
        free[1] = free[3] = free[5] = true;
        prem[3] = prem[5] = true;
        Set<Integer> cf = new HashSet<Integer>();
        Set<Integer> cp = new HashSet<Integer>();
        List<int[]> first = BattlepassRules.claimable(4, 10, true, free, prem, cf, cp);
        // nivelul 5 nu e atins; free 1,3 + premium 3
        assertEquals(3, first.size());
        for (int[] c : first) (c[1] == 0 ? cf : cp).add(c[0]);
        assertTrue(BattlepassRules.claimable(4, 10, true, free, prem, cf, cp).isEmpty());
        // dupa nivelul 5 apar doar cele noi
        List<int[]> next = BattlepassRules.claimable(5, 10, true, free, prem, cf, cp);
        assertEquals(2, next.size());
    }

    @Test
    void faraPremiumNuSeIauRecompenselePremium() {
        boolean[] free = new boolean[6];
        boolean[] prem = new boolean[6];
        prem[2] = true;
        assertTrue(BattlepassRules.claimable(5, 5, false, free, prem, new HashSet<Integer>(), new HashSet<Integer>()).isEmpty());
        assertEquals(1, BattlepassRules.claimable(5, 5, true, free, prem, new HashSet<Integer>(), new HashSet<Integer>()).size());
    }

    @Test
    void misiunileSeReseteazaLaSchimbareaZileiSiSaptamanii() {
        LocalDate lun = LocalDate.of(2026, 11, 23);
        LocalDate dum = LocalDate.of(2026, 11, 29);
        LocalDate lun2 = LocalDate.of(2026, 11, 30);
        assertFalse(BattlepassRules.needsReset(BattlepassRules.dayKey(lun), BattlepassRules.dayKey(lun)));
        assertTrue(BattlepassRules.needsReset(BattlepassRules.dayKey(lun), BattlepassRules.dayKey(lun.plusDays(1))));
        assertEquals(BattlepassRules.weekKey(lun), BattlepassRules.weekKey(dum));
        assertTrue(BattlepassRules.needsReset(BattlepassRules.weekKey(dum), BattlepassRules.weekKey(lun2)));
        assertTrue(BattlepassRules.needsReset(null, "2026-11-28"));
    }

    @Test
    void antiFarmingPauzaSiPlafonZilnic() {
        BattlepassRules.AntiFarm af = new BattlepassRules.AntiFarm();
        UUID u = UUID.randomUUID();
        assertTrue(af.allow(u, "taxi", 1000, 60_000, 3, "d1"));
        assertFalse(af.allow(u, "taxi", 2000, 60_000, 3, "d1"));
        assertTrue(af.allow(u, "taxi", 62_000, 60_000, 3, "d1"));
        assertTrue(af.allow(u, "taxi", 130_000, 60_000, 3, "d1"));
        assertFalse(af.allow(u, "taxi", 200_000, 60_000, 3, "d1"));
        // alt tip si alta zi nu sunt afectate
        assertTrue(af.allow(u, "repair", 200_000, 60_000, 3, "d1"));
        assertTrue(af.allow(u, "taxi", 300_000, 60_000, 3, "d2"));
    }

    @Test
    void raritateaSetataCastigaSiAltfelSeDeduce() {
        assertEquals(BattlepassRules.Rarity.MYTHIC, BattlepassRules.rarityOf("mythic", null, "money", 5, 20000));
        assertEquals(BattlepassRules.Rarity.EPIC, BattlepassRules.rarityOf("", null, "fcitem", 1, 20000));
        assertEquals(BattlepassRules.Rarity.RARE, BattlepassRules.rarityOf("", null, "bank", 25000, 20000));
        assertEquals(BattlepassRules.Rarity.UNCOMMON, BattlepassRules.rarityOf("", null, "bank", 6000, 20000));
        assertEquals(BattlepassRules.Rarity.COMMON, BattlepassRules.rarityOf("", null, "money", 500, 20000));
        assertEquals(BattlepassRules.Rarity.RARE, BattlepassRules.rarityOf("necunoscut", Boolean.TRUE, "money", 1, 20000));
        assertTrue(BattlepassRules.isShowy(BattlepassRules.Rarity.EXCLUSIVE));
        assertFalse(BattlepassRules.isShowy(BattlepassRules.Rarity.UNCOMMON));
    }

    @Test
    void sezonulDraftNuSeVedeSiProgresulMergeDoarCandEPublicat() {
        assertFalse(BattlepassRules.playersCanSee(BattlepassRules.SeasonStatus.DRAFT));
        assertTrue(BattlepassRules.playersCanSee(BattlepassRules.SeasonStatus.ARCHIVED));
        assertTrue(BattlepassRules.progressAllowed(BattlepassRules.SeasonStatus.PUBLISHED, true));
        assertFalse(BattlepassRules.progressAllowed(BattlepassRules.SeasonStatus.PUBLISHED, false));
        assertFalse(BattlepassRules.progressAllowed(BattlepassRules.SeasonStatus.ARCHIVED, true));
        assertEquals(BattlepassRules.SeasonStatus.PUBLISHED, BattlepassRules.parseStatus("gunoi"));
    }

    @Test
    void nivelurileSpecialeSeCurata() {
        assertEquals(java.util.Arrays.asList(10, 25, 50), BattlepassRules.parseLevels("50, 10 25 25 999 0", 50));
        assertTrue(BattlepassRules.parseLevels(null, 50).isEmpty());
        assertEquals(java.util.Arrays.asList(4, 5, 6), BattlepassRules.crossed(3, 6));
        assertTrue(BattlepassRules.crossed(6, 6).isEmpty());
    }

    @Test
    void notificareaDeRecompensaNuSeRepeta() {
        assertTrue(BattlepassRules.shouldNotifyReward(0, 3, 1));
        assertFalse(BattlepassRules.shouldNotifyReward(3, 3, 1));
        assertFalse(BattlepassRules.shouldNotifyReward(0, 3, 0));
    }
}
