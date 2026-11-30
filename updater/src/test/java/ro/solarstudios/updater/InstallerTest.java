package ro.solarstudios.updater;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InstallerTest {
    @TempDir Path game;
    private final Set<String> none = new HashSet<>();

    private Installer inst(TestUtil.FakeFetcher f, boolean running) {
        return new Installer(game, f, null, () -> running);
    }

    private Manifest mf(String v, String... comps) throws Exception {
        return Manifest.parse(TestUtil.manifestJson(v, comps));
    }

    @Test
    void installsMissingAndVerifies() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", a);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", a, TestUtil.GH + "a.jar"));
        assertEquals(1, inst(f, false).install(m, none, false));
        assertArrayEquals(a, Files.readAllBytes(game.resolve("mods/a.jar")));
        assertEquals("1.0.0", inst(f, false).installedVersion());
        assertTrue(inst(f, false).verify(m, none).ok());
        // a doua rulare: nimic de facut, niciun download
        int before = f.downloads;
        assertEquals(0, inst(f, false).install(m, none, false));
        assertEquals(before, f.downloads);
    }

    @Test
    void wrongHashChangesNothing() throws Exception {
        byte[] good = TestUtil.jar("moda", "1.0");
        byte[] bad = TestUtil.jar("moda", "EVIL");
        Files.createDirectories(game.resolve("mods"));
        byte[] old = TestUtil.jar("moda", "0.9");
        Files.write(game.resolve("mods/a.jar"), old);
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", bad);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", good, TestUtil.GH + "a.jar"));
        IOException e = assertThrows(IOException.class, () -> inst(f, false).install(m, none, false));
        assertTrue(e.getMessage().contains("SHA-256"));
        assertArrayEquals(old, Files.readAllBytes(game.resolve("mods/a.jar")));
        assertTrue(inst(f, false).availableBackups().isEmpty());
    }

    @Test
    void missingFileWithoutUrlFails() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0");
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", a, ""));
        assertThrows(IOException.class, () -> inst(new TestUtil.FakeFetcher(), false).install(m, none, false));
        assertFalse(Files.exists(game.resolve("mods/a.jar")));
    }

    @Test
    void failedDownloadOfSecondFileTouchesNothing() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0"), b = TestUtil.jar("modb", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", a); // b lipseste (404)
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", a, TestUtil.GH + "a.jar"), TestUtil.comp("modb", "mods/b.jar", b, TestUtil.GH + "b.jar"));
        assertThrows(IOException.class, () -> inst(f, false).install(m, none, false));
        assertFalse(Files.exists(game.resolve("mods/a.jar")));
    }

    @Test
    void autoRollbackWhenApplyFails() throws Exception {
        byte[] oldA = TestUtil.jar("moda", "0.9");
        Files.createDirectories(game.resolve("mods"));
        Files.write(game.resolve("mods/a.jar"), oldA);
        Files.write(game.resolve("blocker"), new byte[] {1}); // "blocker" e fisier => nu se poate crea blocker/x.jar
        byte[] newA = TestUtil.jar("moda", "1.0"), b = TestUtil.jar("modb", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", newA);
        f.files.put(TestUtil.GH + "b.jar", b);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", newA, TestUtil.GH + "a.jar"), TestUtil.comp("modb", "blocker/b.jar", b, TestUtil.GH + "b.jar"));
        IOException e = assertThrows(IOException.class, () -> inst(f, false).install(m, none, false));
        assertTrue(e.getMessage().contains("revenit automat"));
        assertArrayEquals(oldA, Files.readAllBytes(game.resolve("mods/a.jar")));
    }

    @Test
    void manualRollbackRestoresAndRemovesAdded() throws Exception {
        byte[] oldA = TestUtil.jar("moda", "0.9");
        Files.createDirectories(game.resolve("mods"));
        Files.write(game.resolve("mods/a.jar"), oldA);
        byte[] newA = TestUtil.jar("moda", "1.0"), b = TestUtil.jar("modb", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", newA);
        f.files.put(TestUtil.GH + "b.jar", b);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", newA, TestUtil.GH + "a.jar"), TestUtil.comp("modb", "mods/b.jar", b, TestUtil.GH + "b.jar"));
        assertEquals(2, inst(f, false).install(m, none, false));
        assertArrayEquals(newA, Files.readAllBytes(game.resolve("mods/a.jar")));
        inst(f, false).rollback();
        assertArrayEquals(oldA, Files.readAllBytes(game.resolve("mods/a.jar")));
        assertFalse(Files.exists(game.resolve("mods/b.jar")));
        assertThrows(IOException.class, () -> inst(f, false).rollback()); // nu mai e nimic de derulat
    }

    @Test
    void oldVersionOfSameModMovedToBackupNoDuplicates() throws Exception {
        Files.createDirectories(game.resolve("mods"));
        byte[] oldA = TestUtil.jar("moda", "0.9");
        Files.write(game.resolve("mods/a-0.9.jar"), oldA);
        byte[] newA = TestUtil.jar("moda", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", newA);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a-1.0.jar", newA, TestUtil.GH + "a.jar"));
        inst(f, false).install(m, none, false);
        assertTrue(Files.exists(game.resolve("mods/a-1.0.jar")));
        assertFalse(Files.exists(game.resolve("mods/a-0.9.jar")));
        inst(f, false).rollback();
        assertTrue(Files.exists(game.resolve("mods/a-0.9.jar")));
        assertFalse(Files.exists(game.resolve("mods/a-1.0.jar")));
    }

    @Test
    void refusesWhileMinecraftRunning() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", a);
        Manifest m = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", a, TestUtil.GH + "a.jar"));
        IOException e = assertThrows(IOException.class, () -> inst(f, true).install(m, none, false));
        assertTrue(e.getMessage().contains("Minecraft"));
        assertThrows(IOException.class, () -> inst(f, true).rollback());
        assertFalse(Files.exists(game.resolve("mods/a.jar")));
    }

    @Test
    void personalConfigKeptUnlessOverwrite() throws Exception {
        byte[] cfg = "default=1\n".getBytes();
        Files.createDirectories(game.resolve("config"));
        Files.write(game.resolve("config/x.toml"), "mine=2\n".getBytes());
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "x.toml", cfg);
        String c = TestUtil.comp("cfg", "config/x.toml", cfg, TestUtil.GH + "x.toml").replace("{\"id\"", "{\"type\":\"config\",\"id\"");
        Manifest m = mf("1.0.0", c);
        assertEquals(0, inst(f, false).install(m, none, false));
        assertEquals("mine=2\n", new String(Files.readAllBytes(game.resolve("config/x.toml"))));
        Manifest m2 = mf("1.0.0", c.replace("{\"type\":\"config\"", "{\"overwrite\":true,\"type\":\"config\""));
        assertEquals(1, inst(f, false).install(m2, none, false));
        assertEquals("default=1\n", new String(Files.readAllBytes(game.resolve("config/x.toml"))));
        inst(f, false).rollback();
        assertEquals("mine=2\n", new String(Files.readAllBytes(game.resolve("config/x.toml"))));
    }

    @Test
    void downgradeRefusedUnlessAllowed() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0");
        TestUtil.FakeFetcher f = new TestUtil.FakeFetcher();
        f.files.put(TestUtil.GH + "a.jar", a);
        Manifest hi = mf("2.0.0", TestUtil.comp("moda", "mods/a.jar", a, TestUtil.GH + "a.jar"));
        inst(f, false).install(hi, none, false);
        Manifest lo = mf("1.0.0", TestUtil.comp("moda", "mods/a.jar", a, TestUtil.GH + "a.jar"));
        assertThrows(IOException.class, () -> inst(f, false).install(lo, none, false));
        assertEquals(0, inst(f, false).install(lo, none, true));
    }

    @Test
    void verifyReportsMissingMismatchOptional() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.0"), b = TestUtil.jar("modb", "1.0"), c = TestUtil.jar("modc", "1.0");
        Files.createDirectories(game.resolve("mods"));
        Files.write(game.resolve("mods/a.jar"), a);
        Files.write(game.resolve("mods/b.jar"), "tampered".getBytes());
        String opt = TestUtil.comp("modc", "mods/c.jar", c, "").replace("{\"id\"", "{\"required\":false,\"id\"");
        Manifest m = mf("1", TestUtil.comp("moda", "mods/a.jar", a, ""), TestUtil.comp("modb", "mods/b.jar", b, ""), opt);
        Installer.Report r = inst(new TestUtil.FakeFetcher(), false).verify(m, Collections.emptySet());
        assertEquals(1, r.count(Installer.Status.OK));
        assertEquals(1, r.count(Installer.Status.MISMATCH));
        assertEquals(1, r.count(Installer.Status.OPTIONAL_ABSENT));
        assertFalse(r.ok());
    }
}
