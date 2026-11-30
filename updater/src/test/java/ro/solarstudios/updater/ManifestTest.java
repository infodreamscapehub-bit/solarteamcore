package ro.solarstudios.updater;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ManifestTest {
    private static final byte[] A = {1, 2, 3};

    @Test
    void parsesValid() throws Exception {
        Manifest m = Manifest.parse(TestUtil.manifestJson("1.2.0", TestUtil.comp("a", "mods/a.jar", A, TestUtil.GH + "a.jar")));
        assertEquals("1.2.0", m.version);
        assertEquals(1, m.components.size());
        assertEquals("mod", m.components.get(0).type);
        assertTrue(m.components.get(0).required);
    }

    @Test
    void roundTripJson() throws Exception {
        Manifest m = Manifest.parse(TestUtil.manifestJson("1.2.0", TestUtil.comp("a", "mods/a.jar", A, "")));
        Manifest m2 = Manifest.parse(Json.write(m.toMap()));
        assertEquals(m.components.get(0).sha256, m2.components.get(0).sha256);
    }

    @Test
    void rejectsBadHash() {
        String j = TestUtil.manifestJson("1", "{\"id\":\"a\",\"file\":\"mods/a.jar\",\"sha256\":\"xyz\"}");
        assertThrows(Manifest.ParseException.class, () -> Manifest.parse(j));
    }

    @Test
    void rejectsUnsafePaths() {
        for (String f : new String[] {"../evil.jar", "mods/../../x", "/etc/passwd", "C:/Windows/x.dll", "mods//a.jar"}) {
            String j = TestUtil.manifestJson("1", TestUtil.comp("a", f, A, ""));
            assertThrows(Manifest.ParseException.class, () -> Manifest.parse(j), f);
        }
    }

    @Test
    void rejectsDuplicatesAndBadUrl() {
        String c = TestUtil.comp("a", "mods/a.jar", A, "");
        assertThrows(Manifest.ParseException.class, () -> Manifest.parse(TestUtil.manifestJson("1", c, c)));
        assertThrows(Manifest.ParseException.class,
                () -> Manifest.parse(TestUtil.manifestJson("1", TestUtil.comp("a", "mods/a.jar", A, "http://github.com/x"))));
        assertThrows(Manifest.ParseException.class,
                () -> Manifest.parse(TestUtil.manifestJson("1", TestUtil.comp("a", "mods/a.jar", A, "https://evil.example/a.jar"))));
    }

    @Test
    void rejectsUnknownManifestVersionAndGarbage() {
        assertThrows(Manifest.ParseException.class, () -> Manifest.parse("not json"));
        assertThrows(Manifest.ParseException.class, () -> Manifest.parse(TestUtil.manifestJson("1").replace("\"manifestVersion\":1", "\"manifestVersion\":7")));
        assertThrows(Manifest.ParseException.class, () -> Manifest.parse(TestUtil.manifestJson("1")));
    }

    @Test
    void compareVersions() {
        assertTrue(Manifest.compareVersions("1.10.0", "1.9.9") > 0);
        assertEquals(0, Manifest.compareVersions("1.0", "1.0.0"));
        assertTrue(Manifest.compareVersions("1.0.0", "1.0.1") < 0);
    }
}
