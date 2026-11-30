package ro.solarstudios.updater;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** flowcity-modpack.json (manifestVersion 1): modelul, parsarea si validarea. Vezi MODPACK-UPDATER.md. */
public final class Manifest {
    public static final int SUPPORTED = 1;

    public static final class Component {
        public String id = "";
        public String name = "";
        public String file = "";
        public String version = "";
        public String type = "mod"; // mod | resourcepack | config | library
        public String side = "both"; // client | server | both
        public boolean required = true;
        public boolean overwrite = false; // doar pentru config: inlocuieste un fisier existent (cu backup)
        public String downloadUrl = "";
        public String sha256 = "";
        public String license = "";
        public String source = "";
    }

    public int manifestVersion;
    public String packId = "";
    public String name = "";
    public String version = "";
    public String minecraftVersion = "";
    public String loader = "";
    public String loaderVersion = "";
    public String releaseType = "FULL"; // REQUIRED | OPTIONAL | PATCH | FULL
    public boolean requiresRestart = true;
    public String minimumAcceptedVersion = "";
    public List<String> changelog = new ArrayList<>();
    public List<String> componentsChanged = new ArrayList<>();
    public final List<Component> components = new ArrayList<>();

    public static final class ParseException extends Exception {
        public ParseException(String m) {
            super(m);
        }
    }

    private static final Set<String> TYPES = new LinkedHashSet<>(java.util.Arrays.asList("mod", "resourcepack", "config", "library"));
    private static final Set<String> SIDES = new LinkedHashSet<>(java.util.Arrays.asList("client", "server", "both"));
    private static final Set<String> RELEASES = new LinkedHashSet<>(java.util.Arrays.asList("REQUIRED", "OPTIONAL", "PATCH", "FULL"));

    private static String str(Map<?, ?> m, String k, String def) {
        Object o = m.get(k);
        return o instanceof String ? (String) o : def;
    }

    private static boolean bool(Map<?, ?> m, String k, boolean def) {
        Object o = m.get(k);
        return o instanceof Boolean ? (Boolean) o : def;
    }

    private static List<String> strList(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<?>) o) if (x instanceof String) out.add((String) x);
        return out;
    }

    /** Parseaza si valideaza structural; arunca ParseException cu motivul exact. */
    public static Manifest parse(String json) throws ParseException {
        Object root;
        try {
            root = Json.parse(json);
        } catch (Json.JsonException e) {
            throw new ParseException("JSON invalid: " + e.getMessage());
        }
        if (!(root instanceof Map)) throw new ParseException("radacina trebuie sa fie obiect");
        Map<?, ?> o = (Map<?, ?>) root;
        Manifest m = new Manifest();
        Object mv = o.get("manifestVersion");
        if (!(mv instanceof Double)) throw new ParseException("manifestVersion lipseste");
        m.manifestVersion = ((Double) mv).intValue();
        if (m.manifestVersion != SUPPORTED) throw new ParseException("manifestVersion " + m.manifestVersion + " nesuportat (cunosc " + SUPPORTED + ")");
        m.packId = str(o, "packId", "");
        if (m.packId.isEmpty()) throw new ParseException("packId lipseste");
        m.name = str(o, "name", m.packId);
        m.version = str(o, "version", "");
        if (m.version.isEmpty()) throw new ParseException("version lipseste");
        m.minecraftVersion = str(o, "minecraftVersion", "");
        m.loader = str(o, "loader", "").toLowerCase(Locale.ROOT);
        m.loaderVersion = str(o, "loaderVersion", "");
        if (m.minecraftVersion.isEmpty() || m.loader.isEmpty()) throw new ParseException("minecraftVersion/loader lipsesc");
        m.releaseType = str(o, "releaseType", "FULL").toUpperCase(Locale.ROOT);
        if (!RELEASES.contains(m.releaseType)) throw new ParseException("releaseType necunoscut: " + m.releaseType);
        m.requiresRestart = bool(o, "requiresRestart", true);
        m.minimumAcceptedVersion = str(o, "minimumAcceptedVersion", "");
        m.changelog = strList(o.get("changelog"));
        m.componentsChanged = strList(o.get("componentsChanged"));
        Object comps = o.get("components");
        if (!(comps instanceof List) || ((List<?>) comps).isEmpty()) throw new ParseException("components lipseste sau e gol");
        Set<String> ids = new LinkedHashSet<>();
        Set<String> files = new LinkedHashSet<>();
        for (Object co : (List<?>) comps) {
            if (!(co instanceof Map)) throw new ParseException("component invalida");
            Map<?, ?> c = (Map<?, ?>) co;
            Component k = new Component();
            k.id = str(c, "id", "");
            k.file = str(c, "file", "").replace('\\', '/');
            if (k.id.isEmpty() || k.file.isEmpty()) throw new ParseException("component fara id/file");
            k.name = str(c, "name", k.id);
            k.version = str(c, "version", "");
            k.type = str(c, "type", "mod").toLowerCase(Locale.ROOT);
            if (!TYPES.contains(k.type)) throw new ParseException(k.id + ": type necunoscut " + k.type);
            k.side = str(c, "side", "both").toLowerCase(Locale.ROOT);
            if (!SIDES.contains(k.side)) throw new ParseException(k.id + ": side necunoscut " + k.side);
            k.required = bool(c, "required", true);
            k.overwrite = bool(c, "overwrite", false);
            k.downloadUrl = str(c, "downloadUrl", "");
            k.sha256 = str(c, "sha256", "").trim().toLowerCase(Locale.ROOT);
            k.license = str(c, "license", "");
            k.source = str(c, "source", "");
            if (!Hashes.isSha256(k.sha256)) throw new ParseException(k.id + ": sha256 lipseste sau e invalid");
            if (!ids.add(k.id + "|" + k.file)) throw new ParseException("componenta duplicata: " + k.id);
            if (!files.add(k.file.toLowerCase(Locale.ROOT))) throw new ParseException("fisier duplicat in manifest: " + k.file);
            if (!k.downloadUrl.isEmpty()) {
                String why = UrlPolicy.reason(k.downloadUrl);
                if (why != null) throw new ParseException(k.id + ": downloadUrl respins (" + why + ")");
            }
            if (safeRelative(k.file) == null) throw new ParseException(k.id + ": cale nesigura '" + k.file + "'");
            m.components.add(k);
        }
        return m;
    }

    /** Cale relativa curata, sau null daca iese din folderul jocului / e absoluta / are caractere interzise. */
    public static String safeRelative(String f) {
        if (f == null || f.isEmpty()) return null;
        String n = f.replace('\\', '/');
        if (n.startsWith("/") || n.matches("^[A-Za-z]:.*") || n.indexOf('\0') >= 0 || n.contains("//")) return null;
        for (String part : n.split("/")) if (part.equals("..") || part.equals(".") || part.isEmpty()) return null;
        return n;
    }

    /** Compara versiuni numerice tip 1.2.3 (segmentele non-numerice se compara ca text). */
    public static int compareVersions(String a, String b) {
        String[] x = a.split("[.\\-+_ ]");
        String[] y = b.split("[.\\-+_ ]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String p = i < x.length ? x[i] : "0";
            String q = i < y.length ? y[i] : "0";
            boolean pn = p.matches("\\d+"), qn = q.matches("\\d+");
            int c;
            if (pn && qn) c = new java.math.BigInteger(p).compareTo(new java.math.BigInteger(q));
            else c = p.compareToIgnoreCase(q);
            if (c != 0) return c < 0 ? -1 : 1;
        }
        return 0;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("manifestVersion", (double) manifestVersion);
        o.put("packId", packId);
        o.put("name", name);
        o.put("version", version);
        o.put("minecraftVersion", minecraftVersion);
        o.put("loader", loader);
        o.put("loaderVersion", loaderVersion);
        o.put("releaseType", releaseType);
        o.put("requiresRestart", requiresRestart);
        o.put("minimumAcceptedVersion", minimumAcceptedVersion);
        o.put("changelog", new ArrayList<Object>(changelog));
        o.put("componentsChanged", new ArrayList<Object>(componentsChanged));
        List<Object> cs = new ArrayList<>();
        for (Component c : components) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.id);
            m.put("name", c.name);
            m.put("file", c.file);
            m.put("version", c.version);
            m.put("type", c.type);
            m.put("side", c.side);
            m.put("required", c.required);
            if (c.overwrite) m.put("overwrite", true);
            m.put("downloadUrl", c.downloadUrl);
            m.put("sha256", c.sha256);
            m.put("license", c.license);
            m.put("source", c.source);
            cs.add(m);
        }
        o.put("components", cs);
        return o;
    }
}
