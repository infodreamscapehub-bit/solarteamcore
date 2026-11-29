package ro.solarstudios.flowcity.bridge.gates;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import ro.solarstudios.flowcity.bridge.gates.GateRegistry.Assoc;

class GatesCoreTest {
    private static final String ANA = "11111111-1111-1111-1111-111111111111";
    private static final String BOB = "22222222-2222-2222-2222-222222222222";
    private static final long T0 = 1_000_000L;

    private static Gate gate(GateRegistry r, GateType t, String owner) {
        Gate g = r.create("Poarta " + t.id, t, owner, "owner", T0);
        g.blocks.add(new int[] {0, 64, 0});
        return g;
    }

    @Test
    void associationRequiresGateOwnerAndCompatibleKind() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        r.registerRemote("S1", RemoteKind.CASA, BOB, "bob", T0);
        // Bob are telecomanda, dar poarta nu e a lui: nu poate asocia
        assertEquals(Assoc.NOT_OWNER, r.associate("S1", g.id, BOB, "bob", false, T0));
        assertFalse(r.linked("S1", g.id));
        assertEquals(Assoc.OK, r.associate("S1", g.id, ANA, "ana", false, T0));
        assertTrue(r.linked("S1", g.id));
        assertEquals(Assoc.ALREADY, r.associate("S1", g.id, ANA, "ana", false, T0));
        // o telecomanda de barieră nu merge la poarta de casă
        r.registerRemote("S2", RemoteKind.BARIERA, ANA, "ana", T0);
        assertEquals(Assoc.INCOMPATIBLE, r.associate("S2", g.id, ANA, "ana", false, T0));
        assertEquals(Assoc.NO_REMOTE, r.associate("NECUNOSCUT", g.id, ANA, "ana", false, T0));
        assertEquals(Assoc.NO_GATE, r.associate("S1", 999, ANA, "ana", false, T0));
    }

    @Test
    void oneRemoteManyGatesAndOneGateManyRemotes() {
        GateRegistry r = new GateRegistry();
        Gate a = gate(r, GateType.CULISANTA, ANA);
        Gate b = gate(r, GateType.BATANTA, ANA);
        r.registerRemote("S1", RemoteKind.GARAJ, ANA, "ana", T0);
        r.registerRemote("S2", RemoteKind.GARAJ, ANA, "ana", T0);
        assertEquals(Assoc.OK, r.associate("S1", a.id, ANA, "ana", false, T0));
        assertEquals(Assoc.OK, r.associate("S1", b.id, ANA, "ana", false, T0));
        assertEquals(Assoc.OK, r.associate("S2", a.id, ANA, "ana", false, T0));
        assertEquals(2, r.gatesOf("S1").size());
        assertEquals(2, r.remotesOf(a.id).size());
        assertEquals(1, r.remotesOf(b.id).size());
    }

    @Test
    void staffOnlyUniversalIsEnforcedByGateTypeAndLimit() {
        GateRegistry r = new GateRegistry();
        r.maxGatesPerRemote = 2;
        r.registerRemote("U", RemoteKind.UNIVERSALA, ANA, "ana", T0);
        Gate a = gate(r, GateType.CASA, ANA);
        Gate b = gate(r, GateType.SECURIZATA, ANA);
        Gate c = gate(r, GateType.FACTIUNE, ANA);
        assertEquals(Assoc.OK, r.associate("U", a.id, ANA, "ana", false, T0));
        assertEquals(Assoc.OK, r.associate("U", b.id, ANA, "ana", false, T0));
        assertEquals(Assoc.LIMIT, r.associate("U", c.id, ANA, "ana", false, T0));
        assertTrue(RemoteKind.UNIVERSALA.staffOnly);
    }

    @Test
    void revokeStopsAccessImmediately() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        r.associate("S1", g.id, ANA, "ana", false, T0);
        // un tert nu poate sterge asocierea
        assertEquals(Assoc.NOT_OWNER, r.dissociate("S1", g.id, BOB, "bob", false, T0));
        assertTrue(r.linked("S1", g.id));
        assertEquals(Assoc.OK, r.dissociate("S1", g.id, ANA, "ana", false, T0));
        assertFalse(r.linked("S1", g.id));
        // revocarea totala a serialului
        r.associate("S1", g.id, ANA, "ana", false, T0);
        r.revokeRemote("S1", "ana", T0);
        assertFalse(r.linked("S1", g.id));
        assertEquals(Assoc.REVOKED, r.associate("S1", g.id, ANA, "ana", false, T0));
    }

    @Test
    void ownerChangeRevokesEveryOldAccess() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        g.users.add(BOB);
        g.plates.add("B-123-ABC");
        g.carIds.add(7);
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        r.associate("S1", g.id, ANA, "ana", false, T0);
        assertFalse(r.transferOwner(g.id, BOB, "bob", "bob", false, BOB, T0)); // doar proprietarul sau staff
        assertTrue(r.transferOwner(g.id, BOB, "bob", "ana", false, ANA, T0));
        assertEquals(BOB, g.owner);
        assertFalse(r.linked("S1", g.id));
        assertTrue(g.users.isEmpty() && g.plates.isEmpty() && g.carIds.isEmpty());
        // fosta proprietara nu mai poate asocia
        assertEquals(Assoc.NOT_OWNER, r.associate("S1", g.id, ANA, "ana", false, T0));
    }

    @Test
    void duplicateOnlyCopiesGatesOfTheRequestingOwner() {
        GateRegistry r = new GateRegistry();
        Gate mine = gate(r, GateType.CASA, ANA);
        Gate foreign = gate(r, GateType.CASA, BOB);
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        r.registerRemote("S2", RemoteKind.CASA, ANA, "ana", T0);
        r.associate("S1", mine.id, ANA, "ana", false, T0);
        r.associate("S1", foreign.id, BOB, "bob", false, T0); // Bob i-a dat acces la poarta lui
        assertEquals(1, r.duplicateAssociations("S1", "S2", ANA, "ana", false, T0));
        assertTrue(r.linked("S2", mine.id));
        assertFalse(r.linked("S2", foreign.id));
        // alt tip de telecomanda: refuzat
        r.registerRemote("S3", RemoteKind.GARAJ, ANA, "ana", T0);
        assertEquals(0, r.duplicateAssociations("S1", "S3", ANA, "ana", false, T0));
        // un serial revocat nu primeste nimic
        r.revokeRemote("S2", "ana", T0);
        assertEquals(0, r.duplicateAssociations("S1", "S2", ANA, "ana", false, T0));
    }

    @Test
    void scheduleSupportsOvernightWindows() {
        Schedule s = new Schedule();
        s.enabled = true;
        s.windows.add(new Schedule.Window(0x1F, 22 * 60, 6 * 60)); // L-V 22:00-06:00
        assertTrue(s.allows(0, 23 * 60));      // luni seara
        assertTrue(s.allows(1, 5 * 60));       // marti dimineata (din seara de luni)
        assertFalse(s.allows(1, 12 * 60));
        assertFalse(s.allows(5, 23 * 60));     // sambata seara: zi neactiva
        assertTrue(s.allows(5, 3 * 60));       // sambata 03:00 apartine serii de vineri
        s.enabled = false;
        assertTrue(s.allows(5, 12 * 60));
        assertEquals(8 * 60 + 30, Schedule.parseHm("08:30", 0));
        assertEquals(77, Schedule.parseHm("xx", 77));
    }

    @Test
    void scheduleAppliesToRemotesButNotOwner() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        g.schedule.enabled = true;
        g.schedule.windows.add(new Schedule.Window(0x7F, 8 * 60, 18 * 60));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.REMOTE, false, 2, 10 * 60));
        assertEquals(Gate.Deny.SCHEDULE, g.check(Gate.Via.REMOTE, false, 2, 20 * 60));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.REMOTE, true, 2, 20 * 60));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.OWNER_GUI, true, 2, 20 * 60));
    }

    @Test
    void lockedAndEmergencyBlockAutomaticAccess() {
        Gate g = new Gate(1, "x", GateType.CULISANTA);
        g.locked = true;
        assertEquals(Gate.Deny.LOCKED, g.check(Gate.Via.REMOTE, true, 0, 0));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.OWNER_GUI, true, 0, 0));
        assertEquals(Gate.State.LOCKED, g.display());
        g.locked = false;
        g.emergency = true;
        assertEquals(Gate.Deny.EMERGENCY, g.check(Gate.Via.REMOTE, true, 0, 0));
        assertEquals(Gate.Deny.EMERGENCY, g.check(Gate.Via.CARD, true, 0, 0));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.MANUAL, true, 0, 0));
        assertEquals(Gate.Deny.NONE, g.check(Gate.Via.ELECTRICIAN, true, 0, 0));
    }

    @Test
    void faultsStopGateAndAreRepairedWithTicket() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        r.associate("S1", g.id, ANA, "ana", false, T0);
        g.open(T0); // OPENING
        GateRegistry.Ticket t = r.raise(g.id, Gate.Fault.MOTOR, "sistem", T0 + 4000, null);
        assertNotNull(t);
        assertEquals(Gate.State.FAULTY, g.display());
        assertEquals(Gate.Motion.OPEN, g.motion); // era la >50%: ramane deschisa
        assertEquals(Gate.Deny.FAULT, g.check(Gate.Via.REMOTE, true, 0, 0));
        assertNull(r.raise(g.id, Gate.Fault.MOTOR, "sistem", T0, null)); // aceeasi defectiune nu se dubleaza
        assertEquals(1, r.openTickets().size());
        // tick-ul nu misca o poarta defecta
        assertEquals(Gate.Tick.NONE, g.tick(T0 + 999_000, null, false));
        assertTrue(r.repair(g.id, Gate.Fault.MOTOR, "electrician", T0 + 5000));
        assertTrue(r.openTickets().isEmpty());
        assertEquals(Gate.Motion.OPEN, g.motion);
        assertFalse(r.repair(g.id, Gate.Fault.MOTOR, "electrician", T0));
    }

    @Test
    void faultDuringClosingSnapsToNearestEnd() {
        Gate g = new Gate(1, "x", GateType.BATANTA);
        g.open(0);
        g.tick(10_000, null, false);
        assertEquals(Gate.Motion.OPEN, g.motion);
        g.close(10_000);
        g.raise(Gate.Fault.POWER, 10_500, null); // 10% din inchidere: revine deschisa
        assertEquals(Gate.Motion.OPEN, g.motion);
    }

    @Test
    void randomFaultsRespectChance() {
        GateRegistry r = new GateRegistry();
        for (int i = 0; i < 20; i++) gate(r, GateType.CASA, ANA);
        assertTrue(r.randomFaults(new Random(1), 0.0, T0, null).isEmpty());
        assertEquals(20, r.randomFaults(new Random(1), 1.0, T0, null).size());
        // o poarta deja defecta nu primeste a doua defectiune aleatorie
        assertTrue(r.randomFaults(new Random(1), 1.0, T0, null).isEmpty());
    }

    @Test
    void motionAndAutoClose() {
        Gate g = new Gate(1, "x", GateType.CASA);
        g.autoCloseSec = 10;
        assertEquals(Gate.Motion.OPENING, g.toggle(0));
        assertEquals(Gate.Deny.BUSY, g.check(Gate.Via.REMOTE, true, 0, 0));
        assertEquals(0.5f, g.progress(3000, null), 0.001f);
        assertEquals(Gate.Tick.NONE, g.tick(3000, null, false));
        assertEquals(Gate.Tick.OPENED, g.tick(6000, null, false));
        // ceva in calea portii: nu se inchide
        assertEquals(Gate.Tick.NONE, g.tick(6000 + 11_000, null, true));
        assertEquals(Gate.Tick.AUTOCLOSE, g.tick(6000 + 11_000, null, false));
        assertEquals(Gate.Motion.CLOSING, g.motion);
        assertEquals(Gate.Tick.CLOSED, g.tick(6000 + 11_000 + 6000, null, false));
        assertEquals(Gate.State.CLOSED, g.display());
    }

    @Test
    void vehicleIsAuthorizedByCarIdPlateOwnerOrFactionNeverEntityUuid() {
        Gate g = new Gate(1, "x", GateType.INDUSTRIALA);
        g.owner = ANA;
        g.carIds.add(42);
        g.plates.add("B 123 ABC");
        g.users.add(BOB);
        g.faction = "politie";
        assertTrue(g.vehicleAllowed(42, "", null, null));
        assertTrue(g.vehicleAllowed(0, "b-123-abc", null, null));
        assertTrue(g.vehicleAllowed(0, "", BOB, null));
        assertTrue(g.vehicleAllowed(0, "", ANA, null));
        assertTrue(g.vehicleAllowed(0, "", null, "Politie"));
        assertFalse(g.vehicleAllowed(43, "B 999 XYZ", "33333333-3333-3333-3333-333333333333", "taxi"));
        assertFalse(g.vehicleAllowed(0, "", null, null));
    }

    @Test
    void persistenceSurvivesRestart() throws IOException {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.SECURIZATA, ANA);
        g.panels.add(new int[] {1, 64, 0});
        g.schedule.enabled = true;
        g.schedule.windows.add(new Schedule.Window(0x03, 60, 120));
        g.users.add(BOB);
        g.plates.add("B1");
        g.carIds.add(5);
        g.locked = true;
        r.registerRemote("S1", RemoteKind.CARD, ANA, "ana", T0);
        r.associate("S1", g.id, ANA, "ana", false, T0);
        r.drain("S1", 30, T0);
        r.raise(g.id, Gate.Fault.FUSE, "sistem", T0, null);
        g.open(T0); // poarta defecta: nu conteaza, dar starea se salveaza
        File f = new File(Files.createTempDirectory("gates").toFile(), "gates.json");
        r.save(f);
        assertFalse(r.dirty());
        assertTrue(f.isFile());
        GateRegistry r2 = GateRegistry.load(f);
        Gate g2 = r2.gate(g.id);
        assertEquals("Poarta securizata", g2.name);
        assertEquals(GateType.SECURIZATA, g2.type);
        assertEquals(ANA, g2.owner);
        assertTrue(g2.locked);
        assertTrue(g2.faults.contains(Gate.Fault.FUSE));
        assertEquals(1, g2.panels.size());
        assertTrue(g2.schedule.enabled);
        assertEquals(1, g2.schedule.windows.size());
        assertTrue(g2.users.contains(BOB) && g2.plates.contains("B1") && g2.carIds.contains(5));
        assertTrue(r2.linked("S1", g.id));
        assertEquals(70, r2.remote("S1").battery);
        assertEquals(1, r2.openTickets().size());
        assertFalse(r2.recentAudit(10).isEmpty());
        // numerotarea continua dupa restart: ID-urile nu se refolosesc
        Gate nou = r2.create("nou", GateType.CASA, ANA, "ana", T0);
        assertTrue(nou.id > g.id);
    }

    @Test
    void movementIsNotRestoredHalfWayAfterRestart() throws IOException {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        g.open(T0);
        File f = new File(Files.createTempDirectory("gates").toFile(), "g.json");
        r.save(f);
        assertEquals(Gate.Motion.OPEN, GateRegistry.load(f).gate(g.id).motion);
    }

    @Test
    void deleteGateRemovesAssociationsAndTickets() {
        GateRegistry r = new GateRegistry();
        Gate g = gate(r, GateType.CASA, ANA);
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        r.associate("S1", g.id, ANA, "ana", false, T0);
        r.raise(g.id, Gate.Fault.POWER, "x", T0, null);
        assertTrue(r.delete(g.id, "admin", T0));
        assertNull(r.gate(g.id));
        assertTrue(r.gatesOf("S1").isEmpty());
        assertTrue(r.openTickets().isEmpty());
        assertFalse(r.delete(g.id, "admin", T0));
    }

    @Test
    void historyIsCapped() {
        Gate g = new Gate(1, "x", GateType.CASA);
        for (int i = 0; i < 200; i++) g.log(i, "x", "e" + i);
        assertEquals(Gate.HISTORY_MAX, g.history.size());
        assertEquals("e199", g.history.get(g.history.size() - 1).what);
    }

    @Test
    void batteryDrainsAndRecharges() {
        GateRegistry r = new GateRegistry();
        r.registerRemote("S1", RemoteKind.CASA, ANA, "ana", T0);
        for (int i = 0; i < 25; i++) r.drain("S1", 5, T0);
        assertEquals(0, r.remote("S1").battery);
        r.recharge("S1");
        assertEquals(100, r.remote("S1").battery);
        assertEquals(25, r.remote("S1").uses);
    }

    @Test
    void everyGateTypeAcceptsCardAndUniversal() {
        List<String> ids = GateType.ids();
        assertEquals(7, ids.size());
        for (GateType t : GateType.values()) {
            assertTrue(t.accepts(RemoteKind.CARD), t.id);
            assertTrue(t.accepts(RemoteKind.UNIVERSALA), t.id);
        }
    }

    @Test
    void geometryAnalysesWidthAxisAndLimits() {
        java.util.List<int[]> bl = new java.util.ArrayList<int[]>();
        for (int x = 10; x < 14; x++) for (int y = 64; y < 66; y++) bl.add(new int[] {x, y, 5});
        GateGeometry g = GateGeometry.of(bl);
        assertEquals('X', g.axis);
        assertEquals(4, g.width);
        assertEquals(2, g.height);
        assertEquals(1, g.thickness);
        assertTrue(g.solid);
        assertNull(g.problem(GateType.CULISANTA));
        assertNotNull(g.problem(GateType.SECURIZATA)); // prea lata (max 3)
        assertNotNull(g.problem(GateType.BARIERA));    // prea inalta (max 1)
        bl.remove(0);
        assertNotNull(GateGeometry.of(bl).problem(GateType.CULISANTA)); // gaura: nu e dreptunghi plin
        java.util.List<int[]> thick = new java.util.ArrayList<int[]>();
        for (int x = 0; x < 3; x++) for (int z = 0; z < 2; z++) thick.add(new int[] {x, 0, z});
        assertNotNull(GateGeometry.of(thick).problem(GateType.CASA));
    }

    @Test
    void floodFillStopsAtLimit() {
        java.util.Set<String> blocks = new java.util.HashSet<String>();
        for (int x = 0; x < 6; x++) blocks.add(x + ",0,0");
        java.util.function.Predicate<int[]> is = c -> blocks.contains(c[0] + "," + c[1] + "," + c[2]);
        assertEquals(6, GateGeometry.floodFill(new int[] {2, 0, 0}, is, 10).size());
        assertNull(GateGeometry.floodFill(new int[] {2, 0, 0}, is, 3));
        assertEquals(0, GateGeometry.floodFill(new int[] {50, 0, 0}, is, 10).size());
    }

    @Test
    void insideSideAndRateLimit() {
        Gate g = new Gate(1, "x", GateType.CASA);
        g.blocks.add(new int[] {10, 64, 10});
        assertFalse(g.onInsideSide(10.5, 20)); // fara directie
        g.iz = 1;
        assertTrue(g.onInsideSide(10.5, 12.0));
        assertFalse(g.onInsideSide(10.5, 8.0));
        RateLimiter rl = new RateLimiter(3, 1000);
        assertTrue(rl.tryAcquire("a", 0));
        assertTrue(rl.tryAcquire("a", 10));
        assertTrue(rl.tryAcquire("a", 20));
        assertFalse(rl.tryAcquire("a", 30));
        assertTrue(rl.tryAcquire("b", 30));
        assertTrue(rl.tryAcquire("a", 1500));
    }
}
