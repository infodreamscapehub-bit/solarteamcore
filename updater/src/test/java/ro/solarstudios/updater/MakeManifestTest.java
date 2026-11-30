package ro.solarstudios.updater;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MakeManifestTest {
    @TempDir Path mods;

    @Test
    void scansHashesAndLeavesUrlBlank() throws Exception {
        byte[] a = TestUtil.jar("moda", "1.2.3");
        Files.write(mods.resolve("a.jar"), a);
        MakeManifest.Result r = MakeManifest.scan(mods, "1.0.0", "1.20.1", "47.2.20");
        assertEquals(1, r.manifest.components.size());
        Manifest.Component c = r.manifest.components.get(0);
        assertEquals("moda", c.id);
        assertEquals("1.2.3", c.version);
        assertEquals("mods/a.jar", c.file);
        assertEquals(Hashes.sha256(a), c.sha256);
        assertEquals("", c.downloadUrl);
        assertEquals("", c.license);
        assertTrue(r.warnings.stream().anyMatch(w -> w.contains("downloadUrl")));
        Manifest back = Manifest.parse(MakeManifest.toJson(r.manifest));
        assertEquals(1, back.components.size());
    }

    @Test
    void detectsDuplicatesMissingDepsAndWrongLoader() throws Exception {
        Files.write(mods.resolve("a-1.jar"), TestUtil.jar("moda", "1"));
        Files.write(mods.resolve("a-2.jar"), TestUtil.jar("moda", "2"));
        Files.write(mods.resolve("b.jar"), TestUtil.jar("modb", "1", "geckolib"));
        Files.write(mods.resolve("fab.jar"), TestUtil.zip("fabric.mod.json", "{}"));
        MakeManifest.Result r = MakeManifest.scan(mods, "1.0.0", "1.20.1", "47.2.20");
        assertTrue(r.errors.stream().anyMatch(e -> e.contains("duplicat") && e.contains("moda")));
        assertTrue(r.errors.stream().anyMatch(e -> e.contains("Fabric")));
        assertTrue(r.warnings.stream().anyMatch(w -> w.contains("geckolib")));
    }

    @Test
    void depProvidedByAnotherJarIsNotFlagged() throws Exception {
        Files.write(mods.resolve("b.jar"), TestUtil.jar("modb", "1", "moda"));
        Files.write(mods.resolve("a.jar"), TestUtil.jar("moda", "1"));
        MakeManifest.Result r = MakeManifest.scan(mods, "1.0.0", "1.20.1", "47.2.20");
        assertTrue(r.warnings.stream().noneMatch(w -> w.contains("lipseste dependenta")));
        assertTrue(r.errors.isEmpty());
    }

    @Test
    void cliMakeManifestSignVerifyEndToEnd() throws Exception {
        Files.write(mods.resolve("a.jar"), TestUtil.jar("moda", "1"));
        Path work = Files.createTempDirectory("fcu");
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        java.io.PrintStream ps = new java.io.PrintStream(o);
        assertEquals(0, Main.run(new String[] {"--keygen", work.toString()}, ps, ps));
        Path mf = work.resolve("flowcity-modpack.json");
        assertEquals(0, Main.run(new String[] {"--make-manifest", mods.toString(), "--out", mf.toString()}, ps, ps));
        assertEquals(0, Main.run(new String[] {"--sign", mf.toString(), "--key", work.resolve("flowcity-signing-private.key").toString()}, ps, ps));
        String pub = Files.readString(work.resolve("flowcity-pubkey.txt")).trim();
        assertTrue(ManifestLoader.fromFile(mf, pub, false).signed);
        Files.writeString(mf, Files.readString(mf).replace("1.0.0", "6.6.6"));
        assertThrows(java.io.IOException.class, () -> ManifestLoader.fromFile(mf, pub, false));
    }
}
