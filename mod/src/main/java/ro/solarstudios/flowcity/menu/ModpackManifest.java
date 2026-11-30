package ro.solarstudios.flowcity.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Manifestul optional flowcity-modpack.json (langa folderul mods): lista componentelor cu fisier si SHA-256. Logica
 * pura: parsare, hash, verificare. Daca fisierul nu exista, meniul verifica doar dependentele declarate de mod.
 */
public final class ModpackManifest {
    public static final class Entry {
        public final String id;
        public final String name;
        public final String file;
        public final String sha256;
        public final boolean required;

        public Entry(String id, String name, String file, String sha256, boolean required) {
            this.id = id == null ? "" : id;
            this.name = name == null || name.isEmpty() ? this.id : name;
            this.file = file == null ? "" : file;
            this.sha256 = sha256 == null ? "" : sha256.trim().toLowerCase(Locale.ROOT);
            this.required = required;
        }
    }

    public String name = "";
    public String version = "";
    public final List<Entry> entries = new ArrayList<>();

    public int requiredCount() {
        int n = 0;
        for (Entry e : entries) if (e.required) n++;
        return n;
    }

    public int optionalCount() {
        return entries.size() - requiredCount();
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    public static ModpackManifest parse(String json) {
        try {
            JsonElement root = new JsonParser().parse(json);
            if (root == null || !root.isJsonObject()) return null;
            JsonObject o = root.getAsJsonObject();
            ModpackManifest m = new ModpackManifest();
            m.name = str(o, "name");
            m.version = str(o, "version");
            JsonElement comps = o.get("components");
            if (comps == null || !comps.isJsonArray()) return null;
            JsonArray arr = comps.getAsJsonArray();
            for (JsonElement e : arr) {
                if (!e.isJsonObject()) continue;
                JsonObject c = e.getAsJsonObject();
                String id = str(c, "id");
                String file = str(c, "file");
                if (id.isEmpty() && file.isEmpty()) continue;
                JsonElement req = c.get("required");
                boolean required = req == null || req.isJsonNull() || !req.isJsonPrimitive() || req.getAsBoolean();
                m.entries.add(new Entry(id, str(c, "name"), file, str(c, "sha256"), required));
            }
            return m.entries.isEmpty() ? null : m;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String sha256(File f) throws IOException {
        try (InputStream in = Files.newInputStream(f.toPath())) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    public enum Status { OK, MISSING, MISMATCH, OPTIONAL_ABSENT, UNVERIFIED, UNSAFE_PATH }

    public static final class Check {
        public final Entry entry;
        public final Status status;

        Check(Entry entry, Status status) {
            this.entry = entry;
            this.status = status;
        }
    }

    public static final class Result {
        public final List<Check> checks = new ArrayList<>();

        public int count(Status s) {
            int n = 0;
            for (Check c : checks) if (c.status == s) n++;
            return n;
        }

        /** Instalare corecta: nimic lipsa / modificat / cu cale nesigura (componentele optionale lipsa nu conteaza). */
        public boolean ok() {
            return count(Status.MISSING) == 0 && count(Status.MISMATCH) == 0 && count(Status.UNSAFE_PATH) == 0;
        }
    }

    /** Verifica fiecare componenta fata de folderul jocului (hash doar cand manifestul il declara). */
    public Result verify(File gameDir) {
        Result r = new Result();
        File root;
        try {
            root = gameDir.getCanonicalFile();
        } catch (IOException e) {
            root = gameDir.getAbsoluteFile();
        }
        for (Entry e : entries) {
            if (e.file.isEmpty()) {
                r.checks.add(new Check(e, Status.UNVERIFIED));
                continue;
            }
            File f = new File(root, e.file);
            try {
                String cp = f.getCanonicalPath();
                if (!cp.startsWith(root.getPath() + File.separator)) {
                    r.checks.add(new Check(e, Status.UNSAFE_PATH));
                    continue;
                }
            } catch (IOException ex) {
                r.checks.add(new Check(e, Status.UNSAFE_PATH));
                continue;
            }
            if (!f.isFile()) {
                r.checks.add(new Check(e, e.required ? Status.MISSING : Status.OPTIONAL_ABSENT));
                continue;
            }
            if (e.sha256.isEmpty()) {
                r.checks.add(new Check(e, Status.UNVERIFIED));
                continue;
            }
            try {
                r.checks.add(new Check(e, sha256(f).equals(e.sha256) ? Status.OK : Status.MISMATCH));
            } catch (IOException ex) {
                r.checks.add(new Check(e, Status.MISSING));
            }
        }
        return r;
    }

    /** Dependentele obligatorii declarate de mod care nu sunt incarcate (fara manifest). */
    public static List<String> missingMandatory(List<String> mandatoryIds, Predicate<String> loaded) {
        List<String> out = new ArrayList<>();
        for (String id : mandatoryIds) if (!loaded.test(id)) out.add(id);
        return out;
    }
}
