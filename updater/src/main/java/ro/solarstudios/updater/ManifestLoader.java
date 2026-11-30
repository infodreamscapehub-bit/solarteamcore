package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Incarca manifestul (URL sau fisier local) si ii verifica semnatura Ed25519. Implicit: nesemnat = respins. */
public final class ManifestLoader {
    public static final String DEFAULT_URL =
            "https://github.com/infodreamscapehub-bit/solarteamcore/releases/latest/download/flowcity-modpack.json";
    public static final int MAX = 4 * 1024 * 1024;

    public static final class Loaded {
        public final Manifest manifest;
        public final byte[] raw;
        public final String signature;
        public final boolean signed;

        Loaded(Manifest m, byte[] raw, String sig, boolean signed) {
            this.manifest = m;
            this.raw = raw;
            this.signature = sig;
            this.signed = signed;
        }
    }

    private ManifestLoader() {}

    public static Loaded fromBytes(byte[] raw, String sigB64, String pubKeyB64, boolean allowUnsigned) throws IOException {
        boolean signed = sigB64 != null && !sigB64.trim().isEmpty() && Sig.verify(raw, sigB64, pubKeyB64);
        if (!signed) {
            if (sigB64 != null && !sigB64.trim().isEmpty()) {
                if (!allowUnsigned) throw new IOException("semnatura manifestului este INVALIDA - actualizare refuzata");
            } else if (!allowUnsigned) {
                throw new IOException("manifest nesemnat - refuzat (foloseste --allow-unsigned doar pentru teste locale)");
            }
        }
        try {
            return new Loaded(Manifest.parse(new String(raw, StandardCharsets.UTF_8)), raw, sigB64, signed);
        } catch (Manifest.ParseException e) {
            throw new IOException("manifest invalid: " + e.getMessage());
        }
    }

    public static Loaded fromUrl(Fetcher f, String url, String pubKey, boolean allowUnsigned) throws IOException {
        byte[] raw = f.fetchBytes(url, MAX);
        String sig = null;
        try {
            sig = new String(f.fetchBytes(url + ".sig", 4096), StandardCharsets.UTF_8);
        } catch (IOException e) {
            if (!allowUnsigned) throw new IOException("lipseste semnatura (" + url + ".sig): " + e.getMessage());
        }
        return fromBytes(raw, sig, pubKey, allowUnsigned);
    }

    public static Loaded fromFile(Path manifest, String pubKey, boolean allowUnsigned) throws IOException {
        byte[] raw = Files.readAllBytes(manifest);
        Path sp = manifest.resolveSibling(manifest.getFileName() + ".sig");
        String sig = Files.isRegularFile(sp) ? new String(Files.readAllBytes(sp), StandardCharsets.UTF_8) : null;
        return fromBytes(raw, sig, pubKey, allowUnsigned);
    }
}
