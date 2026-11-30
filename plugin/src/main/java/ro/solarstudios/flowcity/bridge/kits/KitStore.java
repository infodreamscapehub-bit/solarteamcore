package ro.solarstudios.flowcity.bridge.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistenta kiturilor, in fisiere JSON scrise atomic (fisier temporar + mutare): definitiile kiturilor, revendicarile si cooldown-urile
 * pe UUID, operatiile deja procesate (ID de operatiune), istoricul si depozitul de revendicare (livrari amanate cand inventarul e plin).
 * Totul se citeste din nou la pornire, deci un restart nu reseteaza cooldown-urile si nu permite revendicari duble.
 */
public final class KitStore {
    public static final int MAX_HISTORY = 4000;
    private static final int MAX_OPS_PER_PLAYER = 64;

    /** O revendicare a unui kit de catre un jucator. */
    public static final class Claim {
        public long last;
        public int count;
        public String op = "";
        /** DELIVERED | STORED | PENDING (inceput dar neconfirmat, ex. cadere de server). */
        public String status = "DELIVERED";
    }

    /** O livrare amanata: continutul ramane in depozit pana cand jucatorul are loc. */
    public static final class Pending {
        public String id = "";
        public String kit = "";
        public long ts;
        public KitDef.Bundle bundle = new KitDef.Bundle();
    }

    private final Path defsFile;
    private final Path dataFile;
    private final Map<String, KitDef> defs = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Claim>> claims = new HashMap<>();
    private final Map<UUID, LinkedHashSet<String>> ops = new HashMap<>();
    private final Map<UUID, List<Pending>> storage = new HashMap<>();
    private final List<JsonObject> history = new ArrayList<>();

    public KitStore(Path dir) {
        this.defsFile = dir.resolve("kits-defs.json");
        this.dataFile = dir.resolve("kits-data.json");
    }

    // ------------------------------------------------------------------ definitii

    public synchronized boolean hasDefs() {
        return !defs.isEmpty();
    }

    public synchronized List<KitDef> kits() {
        List<KitDef> l = new ArrayList<>(defs.values());
        l.sort((a, b) -> a.order != b.order ? Integer.compare(a.order, b.order) : a.name.compareToIgnoreCase(b.name));
        return l;
    }

    public synchronized KitDef kit(String id) {
        return id == null ? null : defs.get(id);
    }

    public synchronized void putKit(KitDef d) {
        defs.put(d.id, d);
    }

    public synchronized boolean removeKit(String id) {
        return defs.remove(id) != null;
    }

    // ------------------------------------------------------------------ revendicari

    public synchronized Claim claim(UUID u, String kit) {
        Map<String, Claim> m = claims.get(u);
        return m == null ? null : m.get(kit);
    }

    public synchronized void recordClaim(UUID u, String kit, long ts, String op, String status) {
        Claim c = claims.computeIfAbsent(u, k -> new HashMap<>()).computeIfAbsent(kit, k -> new Claim());
        c.last = ts;
        c.count++;
        c.op = op;
        c.status = status;
        rememberOp(u, op);
    }

    public synchronized void setStatus(UUID u, String kit, String status) {
        Claim c = claim(u, kit);
        if (c != null) c.status = status;
    }

    /** Anuleaza o revendicare inceputa (livrarea a esuat): cooldown-ul nu se consuma. */
    public synchronized void rollbackClaim(UUID u, String kit, String op, long prevLast, int prevCount, String prevOp, String prevStatus) {
        Map<String, Claim> m = claims.get(u);
        if (m == null) return;
        Claim c = m.get(kit);
        if (c == null || !op.equals(c.op)) return;
        if (prevCount <= 0) {
            m.remove(kit);
        } else {
            c.last = prevLast;
            c.count = prevCount;
            c.op = prevOp;
            c.status = prevStatus;
        }
        LinkedHashSet<String> s = ops.get(u);
        if (s != null) s.remove(op);
    }

    /** Resetare administrativa a cooldown-ului unui jucator pentru un kit. */
    public synchronized boolean resetCooldown(UUID u, String kit) {
        Map<String, Claim> m = claims.get(u);
        return m != null && m.remove(kit) != null;
    }

    public synchronized boolean hasOp(UUID u, String op) {
        LinkedHashSet<String> s = ops.get(u);
        return s != null && s.contains(op);
    }

    private void rememberOp(UUID u, String op) {
        LinkedHashSet<String> s = ops.computeIfAbsent(u, k -> new LinkedHashSet<>());
        s.add(op);
        while (s.size() > MAX_OPS_PER_PLAYER) {
            String first = s.iterator().next();
            s.remove(first);
        }
    }

    public synchronized int totalClaims(UUID u) {
        Map<String, Claim> m = claims.get(u);
        int n = 0;
        if (m != null) for (Claim c : m.values()) n += c.count;
        return n;
    }

    // ------------------------------------------------------------------ depozit

    public synchronized void addPending(UUID u, Pending p) {
        storage.computeIfAbsent(u, k -> new ArrayList<>()).add(p);
    }

    public synchronized List<Pending> pending(UUID u) {
        List<Pending> l = storage.get(u);
        return l == null ? new ArrayList<Pending>() : new ArrayList<>(l);
    }

    public synchronized boolean removePending(UUID u, String id) {
        List<Pending> l = storage.get(u);
        if (l == null) return false;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).id.equals(id)) {
                l.remove(i);
                if (l.isEmpty()) storage.remove(u);
                return true;
            }
        }
        return false;
    }

    public synchronized int pendingCount() {
        int n = 0;
        for (List<Pending> l : storage.values()) n += l.size();
        return n;
    }

    // ------------------------------------------------------------------ istoric

    public synchronized void addHistory(JsonObject e) {
        history.add(0, e);
        if (history.size() > MAX_HISTORY) history.subList(MAX_HISTORY, history.size()).clear();
    }

    /** Istoric filtrat dupa kit si/sau jucator (UUID), cele mai noi intai. */
    public synchronized List<JsonObject> history(String kit, String uuid, int offset, int limit) {
        List<JsonObject> out = new ArrayList<>();
        int skipped = 0;
        for (JsonObject e : history) {
            if (kit != null && !kit.isEmpty() && !kit.equals(str(e, "kit"))) continue;
            if (uuid != null && !uuid.isEmpty() && !uuid.equals(str(e, "uuid"))) continue;
            if (skipped++ < offset) continue;
            out.add(e);
            if (out.size() >= limit) break;
        }
        return out;
    }

    public synchronized int historySize() {
        return history.size();
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    // ------------------------------------------------------------------ fisiere

    public synchronized void save() throws IOException {
        JsonArray da = new JsonArray();
        for (KitDef d : defs.values()) da.add(d.toJson());
        JsonObject dj = new JsonObject();
        dj.add("kits", da);
        write(defsFile, dj);

        JsonObject o = new JsonObject();
        JsonObject cj = new JsonObject();
        for (Map.Entry<UUID, Map<String, Claim>> e : claims.entrySet()) {
            JsonObject pj = new JsonObject();
            for (Map.Entry<String, Claim> k : e.getValue().entrySet()) {
                JsonObject c = new JsonObject();
                c.addProperty("last", k.getValue().last);
                c.addProperty("n", k.getValue().count);
                c.addProperty("op", k.getValue().op);
                c.addProperty("st", k.getValue().status);
                pj.add(k.getKey(), c);
            }
            cj.add(e.getKey().toString(), pj);
        }
        o.add("claims", cj);
        JsonObject oj = new JsonObject();
        for (Map.Entry<UUID, LinkedHashSet<String>> e : ops.entrySet()) {
            JsonArray a = new JsonArray();
            for (String s : e.getValue()) a.add(new com.google.gson.JsonPrimitive(s));
            oj.add(e.getKey().toString(), a);
        }
        o.add("ops", oj);
        JsonObject sj = new JsonObject();
        for (Map.Entry<UUID, List<Pending>> e : storage.entrySet()) {
            JsonArray a = new JsonArray();
            for (Pending p : e.getValue()) {
                JsonObject pj = new JsonObject();
                pj.addProperty("id", p.id);
                pj.addProperty("kit", p.kit);
                pj.addProperty("ts", p.ts);
                pj.add("bundle", p.bundle.toJson());
                a.add(pj);
            }
            sj.add(e.getKey().toString(), a);
        }
        o.add("storage", sj);
        JsonArray ha = new JsonArray();
        for (JsonObject h : history) ha.add(h);
        o.add("history", ha);
        write(dataFile, o);
    }

    private static void write(Path file, JsonObject o) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(tmp, o.toString().getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public synchronized void load() throws IOException {
        defs.clear();
        claims.clear();
        ops.clear();
        storage.clear();
        history.clear();
        if (Files.exists(defsFile)) {
            JsonObject dj = parse(defsFile);
            if (dj.has("kits")) {
                for (JsonElement e : dj.getAsJsonArray("kits")) {
                    if (!e.isJsonObject()) continue;
                    KitDef d = KitDef.fromJson(e.getAsJsonObject());
                    if (KitDef.validId(d.id)) defs.put(d.id, d);
                }
            }
        }
        if (!Files.exists(dataFile)) return;
        JsonObject o = parse(dataFile);
        if (o.has("claims")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("claims").entrySet()) {
                UUID u = uuid(e.getKey());
                if (u == null || !e.getValue().isJsonObject()) continue;
                Map<String, Claim> m = new HashMap<>();
                for (Map.Entry<String, JsonElement> k : e.getValue().getAsJsonObject().entrySet()) {
                    JsonObject c = k.getValue().getAsJsonObject();
                    Claim cl = new Claim();
                    cl.last = c.has("last") ? c.get("last").getAsLong() : 0;
                    cl.count = c.has("n") ? c.get("n").getAsInt() : 1;
                    cl.op = str(c, "op");
                    cl.status = c.has("st") ? c.get("st").getAsString() : "DELIVERED";
                    m.put(k.getKey(), cl);
                }
                claims.put(u, m);
            }
        }
        if (o.has("ops")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("ops").entrySet()) {
                UUID u = uuid(e.getKey());
                if (u == null) continue;
                LinkedHashSet<String> s = new LinkedHashSet<>();
                for (JsonElement x : e.getValue().getAsJsonArray()) s.add(x.getAsString());
                ops.put(u, s);
            }
        }
        if (o.has("storage")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("storage").entrySet()) {
                UUID u = uuid(e.getKey());
                if (u == null) continue;
                List<Pending> l = new ArrayList<>();
                for (JsonElement x : e.getValue().getAsJsonArray()) {
                    JsonObject pj = x.getAsJsonObject();
                    Pending p = new Pending();
                    p.id = str(pj, "id");
                    p.kit = str(pj, "kit");
                    p.ts = pj.has("ts") ? pj.get("ts").getAsLong() : 0;
                    p.bundle = KitDef.Bundle.fromJson(pj.getAsJsonObject("bundle"));
                    l.add(p);
                }
                if (!l.isEmpty()) storage.put(u, l);
            }
        }
        if (o.has("history")) for (JsonElement e : o.getAsJsonArray("history")) if (e.isJsonObject()) history.add(e.getAsJsonObject());
    }

    /** Revendicari ramase PENDING dupa o cadere de server: nu stim daca livrarea s-a facut, deci cooldown-ul ramane consumat. */
    public synchronized List<String[]> uncertain() {
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<UUID, Map<String, Claim>> e : claims.entrySet()) {
            for (Map.Entry<String, Claim> k : e.getValue().entrySet()) {
                if ("PENDING".equals(k.getValue().status)) out.add(new String[] {e.getKey().toString(), k.getKey(), k.getValue().op});
            }
        }
        return out;
    }

    private static JsonObject parse(Path f) throws IOException {
        JsonElement e = new JsonParser().parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
        return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Pentru teste: setul de ID-uri de operatiuni al unui jucator. */
    public synchronized Set<String> opsOf(UUID u) {
        LinkedHashSet<String> s = ops.get(u);
        return s == null ? new LinkedHashSet<String>() : new LinkedHashSet<>(s);
    }
}
