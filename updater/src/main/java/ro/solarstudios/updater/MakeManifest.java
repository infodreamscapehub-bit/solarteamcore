package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** --make-manifest: scaneaza un folder mods/ si produce flowcity-modpack.json + raport de probleme. Nu inventeaza URL-uri/licente. */
public final class MakeManifest {
    private MakeManifest() {}

    public static final class Result {
        public Manifest manifest;
        public final List<String> warnings = new ArrayList<>();
        public final List<String> errors = new ArrayList<>();
    }

    public static Result scan(Path modsDir, String packVersion, String mcVersion, String loaderVersion) throws IOException {
        Result r = new Result();
        Manifest m = new Manifest();
        m.manifestVersion = Manifest.SUPPORTED;
        m.packId = "flowcity";
        m.name = "FlowCity";
        m.version = packVersion;
        m.minecraftVersion = mcVersion;
        m.loader = "forge";
        m.loaderVersion = loaderVersion;
        m.minimumAcceptedVersion = packVersion;
        r.manifest = m;
        List<Path> jars = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(modsDir, "*.jar")) {
            for (Path p : ds) if (Files.isRegularFile(p)) jars.add(p);
        }
        jars.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
        if (jars.isEmpty()) r.errors.add("niciun .jar in " + modsDir);
        Map<String, List<ModInfo>> byId = new TreeMap<>();
        List<ModInfo> infos = new ArrayList<>();
        java.util.Set<String> provided = new java.util.HashSet<>();
        for (Path j : jars) {
            ModInfo mi;
            try {
                mi = ModInfo.read(j);
            } catch (IOException | RuntimeException e) {
                r.errors.add(j.getFileName() + ": jar ilizibil (" + e.getMessage() + ")");
                continue;
            }
            infos.add(mi);
            if (mi.fabric && !mi.hasModsToml) r.errors.add(mi.file + ": mod Fabric/Quilt, nu merge pe Forge");
            else if ("neoforge".equals(mi.modLoader)) r.errors.add(mi.file + ": mod NeoForge, nu merge pe Forge 1.20.1");
            else if (!mi.hasModsToml) r.warnings.add(mi.file + ": fara META-INF/mods.toml (librarie sau jar necunoscut?)");
            for (String id : mi.modIds) {
                byId.computeIfAbsent(id, k -> new ArrayList<>()).add(mi);
                provided.add(id);
            }
            provided.addAll(mi.nestedIds);
        }
        for (Map.Entry<String, List<ModInfo>> e : byId.entrySet()) {
            if (e.getValue().size() > 1) {
                StringBuilder b = new StringBuilder();
                for (ModInfo x : e.getValue()) b.append(b.length() == 0 ? "" : ", ").append(x.file).append(" (").append(x.version).append(')');
                r.errors.add("mod duplicat '" + e.getKey() + "' / mai multe versiuni: " + b);
            }
        }
        for (ModInfo mi : infos) {
            for (String dep : mi.requires) {
                if (!provided.contains(dep)) r.warnings.add(mi.file + ": lipseste dependenta obligatorie '" + dep + "' (poate fi furnizata de alt mecanism, verifica)");
            }
        }
        for (ModInfo mi : infos) {
            Manifest.Component c = new Manifest.Component();
            c.id = mi.primaryId().isEmpty() ? mi.file.replaceAll("(?i)\\.jar$", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_") : mi.primaryId();
            c.name = c.id;
            c.file = "mods/" + mi.file;
            c.version = mi.version;
            c.type = mi.hasModsToml ? "mod" : "library";
            c.sha256 = Hashes.sha256(modsDir.resolve(mi.file));
            c.required = true;
            c.downloadUrl = "";
            c.license = "";
            c.source = "";
            if (c.id.startsWith("flowcity")) {
                c.license = "proprietar FlowCity";
            } else {
                r.warnings.add(mi.file + ": completeaza downloadUrl (GitHub releases / Modrinth / CurseForge) si license; nu le inventez");
            }
            if (c.version.isEmpty()) r.warnings.add(mi.file + ": versiune necunoscuta");
            m.components.add(c);
        }
        // id-uri identice (duplicate) nu pot ramane in manifest cu acelasi id+fisier; fisierele sunt diferite deci raman, dar raportul le semnaleaza
        return r;
    }

    public static String toJson(Manifest m) {
        return Json.write(m.toMap());
    }

    public static void write(Path out, Manifest m) throws IOException {
        Path parent = out.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.write(out, toJson(m).getBytes(StandardCharsets.UTF_8));
    }

    /** Exemplu de raport lizibil pentru consola. */
    public static String report(Result r) {
        StringBuilder b = new StringBuilder();
        b.append("Componente: ").append(r.manifest.components.size()).append('\n');
        for (String e : r.errors) b.append("EROARE: ").append(e).append('\n');
        for (String w : r.warnings) b.append("AVERTISMENT: ").append(w).append('\n');
        if (r.errors.isEmpty() && r.warnings.isEmpty()) b.append("Fara probleme.\n");
        return b.toString();
    }

}
