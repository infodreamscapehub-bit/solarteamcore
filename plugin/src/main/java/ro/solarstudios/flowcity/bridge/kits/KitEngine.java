package ro.solarstudios.flowcity.bridge.kits;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Algoritmul de revendicare. Toate deciziile se iau aici, pe server, in acelasi tick (fara pauze intre verificare si acordare):
 * UUID-ul vine din conexiune, accesul si cooldown-ul din {@link KitRules}, itemele se acorda atomic prin {@link Delivery}.
 * Jurnalul de scriere inainte (revendicarea se salveaza ca PENDING INAINTE de livrare) face ca o cadere de server sa nu poata
 * produce o a doua livrare: la repornire un PENDING ramane consumat (cooldown activ) pana cand un admin il reseteaza.
 */
public final class KitEngine {
    /** Interfata spre lumea reala (mod/Bukkit); in teste e inlocuita cu o simulare. */
    public interface Delivery {
        /** Cheia randului -> motivul pentru care nu poate fi livrat (rand lipsa din registru etc.); harta goala = totul disponibil; null = modul nu raspunde. */
        Map<String, String> scan(List<KitItem> rows);

        /** Acorda atomic tot continutul (itemi): fie toti, fie nimic. Nu atinge banii. */
        GiveResult give(UUID u, KitDef.Bundle b);

        boolean credit(UUID u, int money, String why);

        /** Item FlowCity cu serial (FCITEM): null = poate fi emis, altfel motivul. Implicit: orice id e acceptat. */
        default String fcMissing(String id) {
            return null;
        }
    }

    public static final class GiveResult {
        public boolean ok;
        /** OK | FULL | MISSING | OFFLINE | ERR */
        public String code = "ERR";
        public String msg = "";
        public List<String> lines = new ArrayList<>();

        public static GiveResult ok(List<String> lines) {
            GiveResult g = new GiveResult();
            g.ok = true;
            g.code = "OK";
            g.lines = lines;
            return g;
        }

        public static GiveResult fail(String code, String msg) {
            GiveResult g = new GiveResult();
            g.code = code;
            g.msg = msg;
            return g;
        }
    }

    public static final class Result {
        public boolean ok;
        /** OK | STORED | DUPLICATE | COOLDOWN | DENIED | FULL | UNAVAILABLE | DISABLED | BUSY | NOKIT | ERROR */
        public String code = "ERROR";
        public String msg = "";
        public String kit = "";
        public String op = "";
        public long remaining;
        public List<String> lines = new ArrayList<>();

        static Result of(String code, boolean ok, String msg, String kit, String op) {
            Result r = new Result();
            r.code = code;
            r.ok = ok;
            r.msg = msg;
            r.kit = kit;
            r.op = op;
            return r;
        }

        public JsonObject toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("ok", ok);
            o.addProperty("code", code);
            o.addProperty("msg", msg);
            o.addProperty("kit", kit);
            o.addProperty("op", op);
            o.addProperty("remaining", remaining == Long.MAX_VALUE ? -1 : remaining);
            com.google.gson.JsonArray a = new com.google.gson.JsonArray();
            for (String l : lines) a.add(new com.google.gson.JsonPrimitive(l));
            o.add("lines", a);
            return o;
        }
    }

    /** Disponibilitatea unui kit pentru lista din meniu. */
    public static final class Status {
        public String state = "READY";
        public String reason = "";
        public long remaining;
    }

    private final KitStore store;
    private final Delivery delivery;
    private final ZoneId zone;
    private final LongSupplier clock;
    private final Set<UUID> busy = new HashSet<>();
    private final Map<UUID, Long> lastTry = new HashMap<>();
    private final Map<String, Long> scanAt = new HashMap<>();
    private final Map<String, String> scanCache = new HashMap<>();
    private volatile String fullDefault = "store";
    private volatile long minGapMs = 700;
    private volatile int maxStored = 20;
    private volatile boolean scanOk = true;

    public KitEngine(KitStore store, Delivery delivery, ZoneId zone, LongSupplier clock) {
        this.store = store;
        this.delivery = delivery;
        this.zone = zone;
        this.clock = clock;
    }

    public void configure(String fullInventoryDefault, long minGapMs, int maxStored) {
        this.fullDefault = "deny".equalsIgnoreCase(fullInventoryDefault) ? "deny" : "store";
        this.minGapMs = Math.max(0, minGapMs);
        this.maxStored = Math.max(1, maxStored);
    }

    public KitStore store() {
        return store;
    }

    public boolean modReachable() {
        return scanOk;
    }

    // ------------------------------------------------------------------ disponibilitate (registre reale)

    /** null = toate randurile exista in registrul real; altfel motivul (ex. "Rucsac: modul Useful Backpacks nu e instalat"). */
    public String unavailable(KitDef d) {
        List<KitItem> rows = new ArrayList<>();
        for (KitItem k : d.items) {
            if (k.isModStack()) {
                rows.add(k);
            } else {
                String why = delivery.fcMissing(k.id);
                if (why != null) return why;
            }
        }
        if (rows.isEmpty()) return null;
        long now = clock.getAsLong();
        StringBuilder sig = new StringBuilder();
        for (KitItem k : rows) sig.append(k.key()).append(';');
        String key = sig.toString();
        Long at = scanAt.get(key);
        if (at == null || now - at > 30_000) {
            Map<String, String> miss = delivery.scan(rows);
            scanOk = miss != null;
            String res;
            if (miss == null) res = "Serverul de moduri nu răspunde.";
            else if (miss.isEmpty()) res = "";
            else res = describe(miss);
            scanCache.put(key, res);
            scanAt.put(key, now);
        }
        String r = scanCache.get(key);
        return r == null || r.isEmpty() ? null : r;
    }

    private static String describe(Map<String, String> miss) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (Map.Entry<String, String> e : miss.entrySet()) {
            if (n++ > 0) b.append("; ");
            b.append(e.getValue());
            if (n >= 3) break;
        }
        if (miss.size() > 3) b.append(" (+").append(miss.size() - 3).append(")");
        return b.toString();
    }

    /** Sterge memoria disponibilitatii (dupa editari in FAdmin sau reload). */
    public void invalidate() {
        scanAt.clear();
        scanCache.clear();
    }

    public Status status(KitDef d, KitRules.Subject s) {
        Status st = new Status();
        if (!d.enabled) {
            st.state = "DISABLED";
            st.reason = "Kit dezactivat de administrator.";
            return st;
        }
        String den = KitRules.denied(d, s);
        if (den != null) {
            st.state = "LOCKED";
            st.reason = den;
            return st;
        }
        String un = unavailable(d);
        if (un != null) {
            st.state = "UNAVAILABLE";
            st.reason = un;
            return st;
        }
        KitStore.Claim c = s.uuid == null ? null : store.claim(s.uuid, d.id);
        long rem = KitRules.remaining(d, c == null ? 0 : c.last, clock.getAsLong(), zone);
        if (rem > 0) {
            st.state = rem == Long.MAX_VALUE ? "CLAIMED" : "COOLDOWN";
            st.remaining = rem;
            st.reason = rem == Long.MAX_VALUE ? "Deja revendicat (o singură dată)." : "Disponibil peste " + KitRules.format(rem) + ".";
        }
        return st;
    }

    // ------------------------------------------------------------------ revendicare

    public Result claim(KitRules.Subject s, String kitId, String op, String playerName) {
        if (op == null || op.length() < 8 || op.length() > 48) return Result.of("ERROR", false, "Cerere invalidă.", kitId, "");
        if (s.uuid == null) return Result.of("ERROR", false, "Jucător necunoscut.", kitId, op);
        UUID u = s.uuid;
        if (store.hasOp(u, op)) {
            Result r = Result.of("DUPLICATE", false, "Cererea a fost deja procesată.", kitId, op);
            return r;
        }
        long now = clock.getAsLong();
        Long last = lastTry.get(u);
        if (last != null && now - last < minGapMs || busy.contains(u)) {
            return Result.of("BUSY", false, "Prea repede. Așteaptă o clipă.", kitId, op);
        }
        lastTry.put(u, now);
        busy.add(u);
        try {
            return doClaim(s, kitId, op, playerName, now);
        } finally {
            busy.remove(u);
        }
    }

    private Result doClaim(KitRules.Subject s, String kitId, String op, String playerName, long now) {
        UUID u = s.uuid;
        KitDef d = store.kit(kitId);
        if (d == null) return Result.of("NOKIT", false, "Kitul nu există.", kitId, op);
        if (!d.enabled) return Result.of("DISABLED", false, "Kit dezactivat.", kitId, op);
        String den = KitRules.denied(d, s);
        if (den != null) return Result.of("DENIED", false, den, kitId, op);
        String un = unavailable(d);
        if (un != null) return Result.of("UNAVAILABLE", false, "Indisponibil: " + un, kitId, op);
        KitStore.Claim prev = store.claim(u, kitId);
        long rem = KitRules.remaining(d, prev == null ? 0 : prev.last, now, zone);
        if (rem > 0) {
            Result r = Result.of("COOLDOWN", false, rem == Long.MAX_VALUE ? "Ai revendicat deja acest kit." : "Poți revendica din nou peste " + KitRules.format(rem) + ".", kitId, op);
            r.remaining = rem;
            return r;
        }
        long pLast = prev == null ? 0 : prev.last;
        int pCount = prev == null ? 0 : prev.count;
        String pOp = prev == null ? "" : prev.op;
        String pStatus = prev == null ? "DELIVERED" : prev.status;
        KitDef.Bundle b = d.bundle();

        // scriere inainte: revendicarea e consemnata INAINTE de livrare
        store.recordClaim(u, kitId, now, op, "PENDING");
        if (!persist()) {
            store.rollbackClaim(u, kitId, op, pLast, pCount, pOp, pStatus);
            return Result.of("ERROR", false, "Nu pot salva datele kiturilor. Încearcă mai târziu.", kitId, op);
        }
        GiveResult g = b.items.isEmpty() ? GiveResult.ok(new ArrayList<String>()) : delivery.give(u, b);
        Result out;
        if (g.ok) {
            String note = "";
            if (d.money > 0 && !delivery.credit(u, d.money, "Kit " + d.name)) note = "banii nu au putut fi virați";
            store.setStatus(u, kitId, "DELIVERED");
            out = Result.of("OK", true, "Kit primit: " + d.name + ".", kitId, op);
            out.lines = g.lines;
            if (d.money > 0 && note.isEmpty()) out.lines.add("$" + d.money + " în contul bancar");
            if (!note.isEmpty()) out.msg += " (" + note + ")";
            history(u, playerName, d, op, "DELIVERED", note);
        } else if ("FULL".equals(g.code) && storeAllowed(d)) {
            if (store.pending(u).size() >= maxStored) {
                store.rollbackClaim(u, kitId, op, pLast, pCount, pOp, pStatus);
                persist();
                return Result.of("FULL", false, "Inventar plin și depozitul de revendicare e plin. Eliberează loc.", kitId, op);
            }
            if (d.money > 0) delivery.credit(u, d.money, "Kit " + d.name);
            KitStore.Pending p = new KitStore.Pending();
            p.id = "p" + Long.toString(now, 36) + Integer.toString(Math.abs(op.hashCode()), 36);
            p.kit = kitId;
            p.ts = now;
            p.bundle = b;
            p.bundle.money = 0;
            store.addPending(u, p);
            store.setStatus(u, kitId, "STORED");
            out = Result.of("STORED", true, "Inventar plin: kitul e în depozitul de revendicare. Eliberează loc și ia-l din meniu.", kitId, op);
            history(u, playerName, d, op, "STORED", "inventar plin");
        } else {
            store.rollbackClaim(u, kitId, op, pLast, pCount, pOp, pStatus);
            persist();
            String code = "FULL".equals(g.code) ? "FULL" : "MISSING".equals(g.code) ? "UNAVAILABLE" : "ERROR";
            return Result.of(code, false, "FULL".equals(g.code) ? "Inventar plin. Fă loc și încearcă din nou." : g.msg.isEmpty() ? "Livrarea a eșuat." : g.msg, kitId, op);
        }
        if (!persist()) out.msg += " (atenție: salvarea a eșuat)";
        return out;
    }

    private boolean storeAllowed(KitDef d) {
        String p = d.fullInventory.isEmpty() ? fullDefault : d.fullInventory;
        return "store".equals(p);
    }

    /** Ridica din depozit un kit amanat (cand jucatorul are acum loc). */
    public Result collect(UUID u, String playerName, String pendingId) {
        if (u == null) return Result.of("ERROR", false, "Jucător necunoscut.", "", pendingId);
        long now = clock.getAsLong();
        Long last = lastTry.get(u);
        if (last != null && now - last < minGapMs || busy.contains(u)) return Result.of("BUSY", false, "Prea repede.", "", pendingId);
        lastTry.put(u, now);
        busy.add(u);
        try {
            KitStore.Pending target = null;
            for (KitStore.Pending p : store.pending(u)) if (p.id.equals(pendingId)) target = p;
            if (target == null) return Result.of("DUPLICATE", false, "Livrarea nu mai există în depozit.", "", pendingId);
            // scoatem INAINTE de livrare (la cadere, jucatorul pierde kitul cel mult; nu il primeste de doua ori)
            store.removePending(u, pendingId);
            if (!persist()) {
                store.addPending(u, target);
                return Result.of("ERROR", false, "Nu pot salva datele. Încearcă mai târziu.", target.kit, pendingId);
            }
            GiveResult g = delivery.give(u, target.bundle);
            if (!g.ok) {
                store.addPending(u, target);
                persist();
                return Result.of("FULL".equals(g.code) ? "FULL" : "ERROR", false, "FULL".equals(g.code) ? "Tot nu ai loc în inventar." : g.msg, target.kit, pendingId);
            }
            store.setStatus(u, target.kit, "DELIVERED");
            JsonObject h = new JsonObject();
            h.addProperty("uuid", u.toString());
            h.addProperty("name", playerName == null ? "" : playerName);
            h.addProperty("kit", target.kit);
            h.addProperty("op", pendingId);
            h.addProperty("ts", now);
            h.addProperty("status", "COLLECTED");
            h.addProperty("note", "din depozit");
            store.addHistory(h);
            persist();
            Result r = Result.of("OK", true, "Ai ridicat kitul din depozit: " + target.bundle.name + ".", target.kit, pendingId);
            r.lines = g.lines;
            return r;
        } finally {
            busy.remove(u);
        }
    }

    /** Reset administrativ al cooldown-ului, cu motiv obligatoriu (intra in istoric). */
    public boolean adminReset(UUID u, String playerName, String kitId, String admin, String reason) {
        if (reason == null || reason.trim().isEmpty()) return false;
        boolean had = store.resetCooldown(u, kitId);
        JsonObject h = new JsonObject();
        h.addProperty("uuid", u.toString());
        h.addProperty("name", playerName == null ? "" : playerName);
        h.addProperty("kit", kitId);
        h.addProperty("op", "reset");
        h.addProperty("ts", clock.getAsLong());
        h.addProperty("status", "RESET");
        h.addProperty("note", (admin == null ? "" : admin) + ": " + reason.trim() + (had ? "" : " (nu era activ)"));
        store.addHistory(h);
        persist();
        return had;
    }

    private void history(UUID u, String name, KitDef d, String op, String status, String note) {
        JsonObject h = new JsonObject();
        h.addProperty("uuid", u.toString());
        h.addProperty("name", name == null ? "" : name);
        h.addProperty("kit", d.id);
        h.addProperty("op", op);
        h.addProperty("ts", clock.getAsLong());
        h.addProperty("status", status);
        h.addProperty("items", d.items.size());
        if (!note.isEmpty()) h.addProperty("note", note);
        store.addHistory(h);
    }

    private boolean persist() {
        try {
            store.save();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
