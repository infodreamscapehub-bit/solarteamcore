package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Operatiile folosite de CLI si de fereastra: verify / update / repair / rollback. */
public final class Actions {
    private final Installer inst;
    private final Fetcher fetcher;
    private final Path gameDir;
    private final String pubKey;
    private final boolean allowUnsigned;
    private final String manifestUrl;

    public Actions(Path gameDir, Installer inst, Fetcher fetcher, String pubKey, boolean allowUnsigned, String manifestUrl) {
        this.gameDir = gameDir;
        this.inst = inst;
        this.fetcher = fetcher;
        this.pubKey = pubKey;
        this.allowUnsigned = allowUnsigned;
        this.manifestUrl = manifestUrl;
    }

    public Path localManifest() {
        return gameDir.resolve("flowcity").resolve("flowcity-modpack.json");
    }

    private ManifestLoader.Loaded remote() throws IOException {
        if (manifestUrl.startsWith("https://")) return ManifestLoader.fromUrl(fetcher, manifestUrl, pubKey, allowUnsigned);
        return ManifestLoader.fromFile(Path.of(manifestUrl), pubKey, allowUnsigned);
    }

    private ManifestLoader.Loaded local() throws IOException {
        if (!Files.isRegularFile(localManifest())) throw new IOException("nu exista manifest local (" + localManifest() + ") - fa mai intai UPDATE");
        return ManifestLoader.fromFile(localManifest(), pubKey, allowUnsigned);
    }

    private void saveLocal(ManifestLoader.Loaded l) throws IOException {
        Files.createDirectories(localManifest().getParent());
        Files.write(localManifest(), l.raw);
        Path sig = localManifest().resolveSibling("flowcity-modpack.json.sig");
        if (l.signature != null && !l.signature.trim().isEmpty()) Files.write(sig, l.signature.trim().getBytes(StandardCharsets.UTF_8));
        else Files.deleteIfExists(sig);
    }

    /** VERIFY FILES: manifest local daca exista, altfel cel de pe retea. Nu modifica nimic. */
    public Installer.Report verify(Set<String> optional) throws IOException {
        ManifestLoader.Loaded l = Files.isRegularFile(localManifest()) ? local() : remote();
        return inst.verify(l.manifest, optional);
    }

    /** UPDATE: ia manifestul semnat de pe retea, instaleaza ce lipseste/difera, salveaza manifestul local. */
    public int update(Set<String> optional, boolean allowDowngrade) throws IOException {
        ManifestLoader.Loaded l = remote();
        int n = inst.install(l.manifest, optional, allowDowngrade);
        saveLocal(l);
        return n;
    }

    /** REPAIR: reface fisierele dupa manifestul local (versiunea deja instalata), fara a trece la alta versiune. */
    public int repair(Set<String> optional) throws IOException {
        ManifestLoader.Loaded l = local();
        return inst.install(l.manifest, optional, true);
    }

    public String rollback() throws IOException {
        return inst.rollback();
    }
}
