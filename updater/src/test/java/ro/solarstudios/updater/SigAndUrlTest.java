package ro.solarstudios.updater;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class SigAndUrlTest {
    private static final byte[] A = {1, 2, 3};

    private static byte[] mf() {
        return TestUtil.manifestJson("1.0.0", TestUtil.comp("a", "mods/a.jar", A, "")).getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void goodSignatureAccepted() throws Exception {
        String[] k = Sig.generate();
        String sig = Sig.sign(mf(), k[1]);
        ManifestLoader.Loaded l = ManifestLoader.fromBytes(mf(), sig, k[0], false);
        assertTrue(l.signed);
    }

    @Test
    void badOrTamperedSignatureRejected() throws Exception {
        String[] k = Sig.generate();
        String[] other = Sig.generate();
        String sig = Sig.sign(mf(), k[1]);
        assertThrows(IOException.class, () -> ManifestLoader.fromBytes(mf(), sig, other[0], false)); // cheie gresita
        byte[] tampered = new String(mf(), StandardCharsets.UTF_8).replace("1.0.0", "9.9.9").getBytes(StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> ManifestLoader.fromBytes(tampered, sig, k[0], false));
        assertFalse(Sig.verify(mf(), "!!notbase64!!", k[0]));
    }

    @Test
    void unsignedRefusedByDefault() {
        assertThrows(IOException.class, () -> ManifestLoader.fromBytes(mf(), null, "x", false));
        assertThrows(IOException.class, () -> ManifestLoader.fromBytes(mf(), "", "x", false));
    }

    @Test
    void unsignedAllowedOnlyWithFlag() throws Exception {
        ManifestLoader.Loaded l = ManifestLoader.fromBytes(mf(), null, "x", true);
        assertFalse(l.signed);
    }

    @Test
    void urlAllowlist() {
        assertTrue(UrlPolicy.allowed("https://github.com/infodreamscapehub-bit/solarteamcore/releases/download/latest/x.jar"));
        assertTrue(UrlPolicy.allowed("https://cdn.modrinth.com/data/abc/versions/1/x.jar"));
        assertTrue(UrlPolicy.allowed("https://edge.forgecdn.net/files/1/2/x.jar"));
        assertFalse(UrlPolicy.allowed("http://cdn.modrinth.com/x.jar"));
        assertFalse(UrlPolicy.allowed("https://github.com/someoneelse/repo/releases/download/x/y.jar"));
        assertFalse(UrlPolicy.allowed("https://github.com/infodreamscapehub-bit/solarteamcore/raw/main/x.jar"));
        assertFalse(UrlPolicy.allowed("https://evil.example/x.jar"));
        assertFalse(UrlPolicy.allowed("https://cdn.modrinth.com.evil.example/x.jar"));
        assertFalse(UrlPolicy.allowed("https://user:pw@cdn.modrinth.com/x.jar"));
        assertFalse(UrlPolicy.allowed("https://cdn.modrinth.com:8443/x.jar"));
        assertTrue(UrlPolicy.redirectAllowed("https://objects.githubusercontent.com/abc"));
        assertFalse(UrlPolicy.redirectAllowed("https://objects.githubusercontent.com.evil.io/abc"));
        assertFalse(UrlPolicy.redirectAllowed("http://objects.githubusercontent.com/abc"));
    }
}
