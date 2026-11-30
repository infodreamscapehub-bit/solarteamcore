package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModpackManifestTest {
    // sha256("hello") 
    private static final String HELLO = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";

    private static String json(String sha) {
        return "{\"name\":\"FlowCity\",\"version\":\"1.2\",\"components\":["
            + "{\"id\":\"core\",\"file\":\"mods/core.jar\",\"sha256\":\"" + sha + "\"},"
            + "{\"id\":\"opt\",\"file\":\"mods/opt.jar\",\"required\":false},"
            + "{\"id\":\"evil\",\"file\":\"../outside.jar\"}]}";
    }

    @Test
    void parsesRequiredOptionalSplit() {
        ModpackManifest m = ModpackManifest.parse(json(HELLO));
        assertNotNull(m);
        assertEquals("1.2", m.version);
        assertEquals(3, m.entries.size());
        assertEquals(2, m.requiredCount());
        assertEquals(1, m.optionalCount());
    }

    @Test
    void invalidManifestIsNull() {
        assertNull(ModpackManifest.parse("x"));
        assertNull(ModpackManifest.parse("{\"components\":[]}"));
    }

    @Test
    void sha256OfKnownContent(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("a.txt");
        Files.write(f, "hello".getBytes(StandardCharsets.UTF_8));
        assertEquals(HELLO, ModpackManifest.sha256(f.toFile()));
    }

    @Test
    void verifyDetectsOkMismatchMissingAndUnsafe(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("mods"));
        Files.write(dir.resolve("mods/core.jar"), "hello".getBytes(StandardCharsets.UTF_8));
        ModpackManifest.Result ok = ModpackManifest.parse(json(HELLO)).verify(dir.toFile());
        assertEquals(1, ok.count(ModpackManifest.Status.OK));
        assertEquals(1, ok.count(ModpackManifest.Status.OPTIONAL_ABSENT));
        assertEquals(1, ok.count(ModpackManifest.Status.UNSAFE_PATH));
        assertFalse(ok.ok()); // calea nesigura e o problema

        ModpackManifest.Result bad = ModpackManifest.parse(json("00" + HELLO.substring(2))).verify(dir.toFile());
        assertEquals(1, bad.count(ModpackManifest.Status.MISMATCH));

        File gone = new File(dir.toFile(), "mods/core.jar");
        assertTrue(gone.delete());
        assertEquals(1, ModpackManifest.parse(json(HELLO)).verify(dir.toFile()).count(ModpackManifest.Status.MISSING));
    }

    @Test
    void declaredDependencyCheck() {
        List<String> missing = ModpackManifest.missingMandatory(Arrays.asList("forge", "minecraft", "x"), id -> !id.equals("x"));
        assertEquals(Arrays.asList("x"), missing);
    }
}
