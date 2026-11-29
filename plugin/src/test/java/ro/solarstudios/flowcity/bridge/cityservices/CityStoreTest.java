package ro.solarstudios.flowcity.bridge.cityservices;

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
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.AppState;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Approval;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Def;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Kind;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.License;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Status;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Stored;

class CityStoreTest {
    static final long D = CityRules.DAY;
    static final long T0 = 1_700_000_000_000L;

    /** Economie falsa: tine solduri si numara taxele. */
    static final class Bank implements CityStore.Ledger {
        final Map<UUID, Double> bal = new HashMap<>();

        @Override
        public boolean charge(UUID who, double amount) {
            double b = bal.getOrDefault(who, 0.0);
            if (b + 1e-9 < amount) return false;
            bal.put(who, b - amount);
            return true;
        }

        @Override
        public void refund(UUID who, double amount) {
            bal.put(who, bal.getOrDefault(who, 0.0) + amount);
        }
    }

    CityStore st;
    Bank bank;
    UUID u = UUID.randomUUID();

    static Def def(String id, double fee) {
        Def d = new Def();
        d.id = id;
        d.name = id;
        d.code = id.substring(0, 2).toUpperCase();
        d.fee = fee;
        d.renewFee = fee / 2;
        d.duplicateFee = 10;
        d.validDays = 30;
        d.warnDays = 5;
        d.renewWindowDays = 10;
        return d;
    }

    @BeforeEach
    void init() {
        st = new CityStore();
        Map<String, Def> m = new LinkedHashMap<>();
        Def buletin = def("buletin", 50);
        Def permis = def("permis_auto", 200);
        permis.theoryQuestions = 5;
        permis.theoryPassPct = 80;
        permis.practical = true;
        permis.requires.add("buletin");
        Def arma = def("port_arma", 500);
        arma.approval = Approval.MANUAL;
        arma.requires.add("buletin");
        arma.cooldownHours = 24;
        m.put(buletin.id, buletin);
        m.put(permis.id, permis);
        m.put(arma.id, arma);
        st.setDefs(m);
        bank = new Bank();
        bank.bal.put(u, 10_000.0);
    }

    CityStore.Result apply(String type, Kind k, long now) {
        return st.submit(u, "Ion", type, k, now, bank);
    }

    // ------------------------------------------------------------------ taxe atomice

    @Test
    void feeIsNotChargedWhenPlayerCannotPay() {
        bank.bal.put(u, 10.0);
        CityStore.Result r = apply("buletin", Kind.NEW, T0);
        assertFalse(r.ok);
        assertEquals("no_money", r.code);
        assertEquals(10.0, bank.bal.get(u), 1e-9);
        assertNull(st.openApp(u, "buletin"));
        assertTrue(st.allApps().isEmpty()); // nicio cerere "fantoma"
    }

    @Test
    void feeChargedExactlyOnceAndApplicationRecorded() {
        CityStore.Result r = apply("buletin", Kind.NEW, T0);
        assertTrue(r.ok);
        assertEquals(9950.0, bank.bal.get(u), 1e-9);
        assertNotNull(r.license); // buletinul n-are examen/aprobare -> emis direct
        assertEquals(1, st.allApps().size());
    }

    @Test
    void rejectedPreconditionNeverCharges() {
        apply("buletin", Kind.NEW, T0);
        double before = bank.bal.get(u);
        assertEquals("already_valid", apply("buletin", Kind.NEW, T0 + D).code);
        assertEquals("no_license", apply("permis_auto", Kind.RENEW, T0).code);
        assertEquals(before, bank.bal.get(u), 1e-9);
    }

    @Test
    void doubleSubmitWhileOpenIsRejectedWithoutSecondCharge() {
        apply("buletin", Kind.NEW, T0);
        apply("port_arma", Kind.NEW, T0);
        double after = bank.bal.get(u);
        assertEquals("already_open", apply("port_arma", Kind.NEW, T0).code);
        assertEquals(after, bank.bal.get(u), 1e-9);
    }

    @Test
    void rejectRefundsConfiguredPercentOnly() {
        st.setRefundPct(50);
        apply("buletin", Kind.NEW, T0);
        CityStore.Result r = apply("port_arma", Kind.NEW, T0);
        assertEquals(AppState.PENDING_APPROVAL, r.app.state);
        double before = bank.bal.get(u);
        assertEquals("reason_required", st.reject(r.app.id, "politist", " ", T0, bank).code);
        assertEquals(before, bank.bal.get(u), 1e-9);
        assertTrue(st.reject(r.app.id, "politist", "dosar incomplet", T0, bank).ok);
        assertEquals(before + 250.0, bank.bal.get(u), 1e-9);
        assertEquals("bad_state", st.reject(r.app.id, "politist", "iar", T0, bank).code); // fara dubla returnare
    }

    // ------------------------------------------------------------------ cerinte + flux

    @Test
    void requirementsMustBeValid() {
        assertEquals("missing:buletin", apply("permis_auto", Kind.NEW, T0).code);
        apply("buletin", Kind.NEW, T0);
        assertTrue(apply("permis_auto", Kind.NEW, T0).ok);
        // buletinul expira -> cerinta nu mai e indeplinita
        st.reject(st.openApp(u, "permis_auto").id, "x", "test", T0, bank);
        assertEquals("missing:buletin", apply("permis_auto", Kind.NEW, T0 + 40 * D).code);
    }

    @Test
    void noticesSkipOfflineOwnersWithoutMarkingThem() {
        apply("buletin", Kind.NEW, T0);
        assertEquals(0, st.dueNotices(T0 + 26 * D, x -> false).size());
        assertEquals(1, st.dueNotices(T0 + 26 * D, x -> true).size()); // inca neanuntat -> il primeste cand intra
    }

    @Test
    void externalDocumentCanSatisfyRequirement() {
        Map<String, Def> m = new LinkedHashMap<>();
        Def d = def("licenta_x", 10);
        d.requires.add("buletin_extern");
        m.put(d.id, d);
        st.setDefs(m);
        assertEquals("missing:buletin_extern", apply("licenta_x", Kind.NEW, T0).code);
        st.setExternal((o, t) -> o.equals(u) && t.equals("buletin_extern"));
        assertTrue(apply("licenta_x", Kind.NEW, T0).ok);
    }

    @Test
    void examFlowTheoryThenPracticalThenIssue() {
        apply("buletin", Kind.NEW, T0);
        CityStore.Result r = apply("permis_auto", Kind.NEW, T0);
        assertEquals(AppState.PENDING_EXAM, r.app.state);
        assertEquals("failed", st.recordTheory(r.app.id, 60, T0).code);
        assertFalse(r.app.theoryDone);
        assertNull(st.licenseOf(u, "permis_auto"));
        assertTrue(st.recordTheory(r.app.id, 80, T0).ok);
        assertTrue(r.app.theoryDone);
        assertNull(st.licenseOf(u, "permis_auto")); // lipseste practicul
        CityStore.Result fin = st.recordPractical(r.app.id, true, T0);
        assertNotNull(fin.license);
        assertEquals(AppState.APPROVED, r.app.state);
        assertTrue(st.valid(u, "permis_auto", T0 + D));
    }

    @Test
    void manualApprovalWaitsForStaff() {
        apply("buletin", Kind.NEW, T0);
        CityStore.Result r = apply("port_arma", Kind.NEW, T0);
        assertNull(r.license);
        assertFalse(st.valid(u, "port_arma", T0));
        assertEquals(Status.PENDING, st.statusOf(u, "port_arma", T0));
        assertTrue(st.approve(r.app.id, "politist", "ok", T0).ok);
        assertTrue(st.valid(u, "port_arma", T0));
    }

    @Test
    void failedApplicationCooldown() {
        apply("buletin", Kind.NEW, T0);
        CityStore.Result r = apply("port_arma", Kind.NEW, T0);
        st.reject(r.app.id, "p", "nu", T0, bank);
        assertEquals("cooldown", apply("port_arma", Kind.NEW, T0 + D / 2).code);
        assertTrue(apply("port_arma", Kind.NEW, T0 + 2 * D).ok);
    }

    // ------------------------------------------------------------------ expirare / reinnoire

    @Test
    void statusTransitionsActiveExpiringExpired() {
        License l = apply("buletin", Kind.NEW, T0).license;
        assertEquals(Status.ACTIVE, CityRules.status(l, T0 + 10 * D, 5));
        assertEquals(Status.EXPIRING, CityRules.status(l, T0 + 26 * D, 5));
        assertEquals(Status.EXPIRED, CityRules.status(l, T0 + 30 * D, 5));
        assertEquals(4, CityRules.daysLeft(l, T0 + 26 * D) - 0);
    }

    @Test
    void renewOnlyInWindowAndKeepsRemainingDays() {
        License l = apply("buletin", Kind.NEW, T0).license;
        assertEquals("too_early", apply("buletin", Kind.RENEW, T0 + 5 * D).code);
        long now = T0 + 25 * D; // 5 zile ramase
        assertTrue(apply("buletin", Kind.RENEW, now).ok);
        assertEquals(T0 + 60 * D, l.expires); // 30 + 30, fara zile pierdute
        assertEquals(1, l.renewals);
    }

    @Test
    void renewAfterExpiryStartsFromNow() {
        License l = apply("buletin", Kind.NEW, T0).license;
        long now = T0 + 50 * D;
        assertTrue(apply("buletin", Kind.RENEW, now).ok);
        assertEquals(now + 30 * D, l.expires);
        assertEquals(Status.ACTIVE, CityRules.status(l, now, 5));
    }

    @Test
    void expiredDocumentGrantsNothing() {
        apply("buletin", Kind.NEW, T0);
        assertTrue(st.valid(u, "buletin", T0 + 29 * D));
        assertFalse(st.valid(u, "buletin", T0 + 30 * D));
    }

    @Test
    void noticesAreSentOncePerLevel() {
        apply("buletin", Kind.NEW, T0);
        assertEquals(0, st.dueNotices(T0 + 5 * D, x -> true).size());
        assertEquals(1, st.dueNotices(T0 + 26 * D, x -> true).size());
        assertEquals(0, st.dueNotices(T0 + 27 * D, x -> true).size());
        assertEquals(1, st.dueNotices(T0 + 31 * D, x -> true).size());
        assertEquals(0, st.dueNotices(T0 + 32 * D, x -> true).size());
    }

    // ------------------------------------------------------------------ suspendare / revocare / duplicat

    @Test
    void suspendRevokeNeedReasonAndBlockGrants() {
        License l = apply("buletin", Kind.NEW, T0).license;
        assertEquals("reason_required", st.setStored(l.id, Stored.SUSPENDED, "adm", "", T0).code);
        assertTrue(st.setStored(l.id, Stored.SUSPENDED, "adm", "control", T0).ok);
        assertFalse(st.valid(u, "buletin", T0));
        assertEquals("suspended", apply("buletin", Kind.RENEW, T0 + 25 * D).code);
        assertTrue(st.setStored(l.id, Stored.ACTIVE, "adm", "", T0).ok);
        assertTrue(st.valid(u, "buletin", T0));
        assertTrue(st.setStored(l.id, Stored.REVOKED, "adm", "frauda", T0).ok);
        assertEquals("revoked", apply("buletin", Kind.NEW, T0).code);
        assertFalse(st.audit().isEmpty());
    }

    @Test
    void duplicateChangesSerieAndKeepsExpiry() {
        License l = apply("buletin", Kind.NEW, T0).license;
        String old = l.serie;
        long exp = l.expires;
        assertTrue(apply("buletin", Kind.DUPLICATE, T0 + D).ok);
        assertFalse(old.equals(l.serie));
        assertEquals(exp, l.expires);
        assertEquals(1, l.duplicates);
        assertEquals(2, l.history.size());
    }

    @Test
    void idsAreUniqueAndBoundToOwner() {
        UUID other = UUID.randomUUID();
        bank.bal.put(other, 1000.0);
        License a = apply("buletin", Kind.NEW, T0).license;
        License b = st.submit(other, "Maria", "buletin", Kind.NEW, T0, bank).license;
        assertFalse(a.id.equals(b.id));
        assertEquals(u, a.owner);
        assertEquals(other, b.owner);
        assertEquals(1, st.licensesOf(u).size());
    }

    // ------------------------------------------------------------------ examen + traseu

    @Test
    void gradingCountsMissingAsWrong() {
        assertEquals(60, CityRules.scorePct(new int[] {1, 2, 3}, new int[] {1, 2, 3, 0, 0}));
        assertEquals(0, CityRules.scorePct(null, new int[] {1}));
        assertEquals(100, CityRules.scorePct(new int[] {0, 1}, new int[] {0, 1}));
        assertTrue(CityRules.passed(70, 70));
        assertFalse(CityRules.passed(69, 70));
    }

    @Test
    void pickIsDistinctAndBounded() {
        int[] p = CityRules.pick(10, 4, new Random(1));
        assertEquals(4, p.length);
        assertEquals(4, Arrays.stream(p).distinct().count());
        assertEquals(3, CityRules.pick(3, 9, new Random(2)).length);
    }

    @Test
    void routeNeedsOrderAndTime() {
        List<CityRules.Checkpoint> pts = new ArrayList<>();
        pts.add(new CityRules.Checkpoint("w", 0, 64, 0, 5));
        pts.add(new CityRules.Checkpoint("w", 100, 64, 0, 5));
        CityRules.Route r = new CityRules.Route(pts, 0, 60_000);
        assertFalse(r.update("w", 100, 64, 0, 1000)); // punctul 2 inainte de 1: nu conteaza
        assertTrue(r.update("w", 1, 64, 1, 2000));
        assertFalse(r.done());
        assertTrue(r.update("w", 100, 64, 1, 3000));
        assertTrue(r.done());
        CityRules.Route slow = new CityRules.Route(pts, 0, 1000);
        assertFalse(slow.update("w", 0, 64, 0, 5000));
        assertTrue(slow.expired(5000));
        assertFalse(new CityRules.Route(pts, 0, 1000).update("nether", 0, 64, 0, 10));
    }
}
