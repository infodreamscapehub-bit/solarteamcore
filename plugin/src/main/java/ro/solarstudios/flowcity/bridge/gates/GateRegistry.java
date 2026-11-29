package ro.solarstudios.flowcity.bridge.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Registrul portilor, telecomenzilor si asocierilor. Singura sursa de adevar pentru acces: o telecomanda deschide o poarta DOAR daca serialul
 * ei (emis de server, verificat de framework-ul de iteme) are asocierea cu ID-ul portii in registrul de aici. Nimic din ce trimite clientul
 * (id de poarta, id de telecomanda) nu e crezut fara aceasta verificare. Fara dependente Bukkit, deci testabil.
 */
public final class GateRegistry {
    public enum Assoc { OK, NO_REMOTE, REVOKED, NO_GATE, NOT_OWNER, INCOMPATIBLE, LIMIT, ALREADY, STAFF_ONLY }

    public static final class Ticket {
        public int id;
        public int gate;
        public Gate.Fault fault;
        public long at;
        public String by = "";
        public long doneAt;
        public String doneBy = "";

        public boolean open() {
            return doneAt == 0;
        }
    }

    public static final class Audit {
        public long at;
        public String who;
        public String action;
        public int gate;
        public String detail;
    }

    public static final int AUDIT_MAX = 500;
    public int maxGatesPerRemote = 8;

    private final Map<Integer, Gate> gates = new LinkedHashMap<Integer, Gate>();
    private final Map<String, RemoteRec> remotes = new LinkedHashMap<String, RemoteRec>();
    private final List<Ticket> tickets = new ArrayList<Ticket>();
    private final List<Audit> audit = new ArrayList<Audit>();
    private int nextGate = 1;
    private int nextTicket = 1;
    private boolean dirty;

    // ------------------------------------------------------------------ porti

    public synchronized Gate create(String name, GateType type, String owner, String ownerName, long now) {
        Gate g = new Gate(nextGate++, name, type);
        g.owner = owner == null ? "" : owner;
        g.ownerName = ownerName == null ? "" : ownerName;
        g.createdAt = now;
        gates.put(g.id, g);
        g.log(now, ownerName, "Poartă înregistrată");
        audit(now, ownerName, "CREATE", g.id, type.id + " " + name);
        dirty = true;
        return g;
    }

    public synchronized Gate gate(int id) {
        return gates.get(id);
    }

    public synchronized List<Gate> all() {
        return new ArrayList<Gate>(gates.values());
    }

    public synchronized List<Gate> ownedBy(String uuid) {
        List<Gate> out = new ArrayList<Gate>();
        for (Gate g : gates.values()) if (g.owner.equals(uuid)) out.add(g);
        return out;
    }

    /** Sterge poarta si toate asocierile ei. */
    public synchronized boolean delete(int id, String who, long now) {
        Gate g = gates.remove(id);
        if (g == null) return false;
        for (RemoteRec r : remotes.values()) r.gates.remove(id);
        for (Ticket t : tickets) if (t.gate == id && t.open()) {
            t.doneAt = now;
            t.doneBy = "poartă ștearsă";
        }
        audit(now, who, "DELETE", id, g.name);
        dirty = true;
        return true;
    }

    public boolean isOwner(Gate g, String uuid) {
        return g != null && uuid != null && !g.owner.isEmpty() && g.owner.equals(uuid);
    }

    /** Schimbarea proprietarului: toate telecomenzile/cardurile asociate si toate autorizarile vechi sunt revocate. */
    public synchronized boolean transferOwner(int gateId, String newOwner, String newName, String actor, boolean staff, String actorUuid, long now) {
        Gate g = gates.get(gateId);
        if (g == null || newOwner == null || newOwner.isEmpty()) return false;
        if (!staff && !isOwner(g, actorUuid)) return false;
        String old = g.ownerName;
        g.owner = newOwner;
        g.ownerName = newName == null ? "" : newName;
        g.users.clear();
        g.plates.clear();
        g.carIds.clear();
        for (RemoteRec r : remotes.values()) r.gates.remove(gateId);
        g.log(now, actor, "Proprietar schimbat: " + old + " -> " + g.ownerName + " (accesele vechi revocate)");
        audit(now, actor, "OWNER", gateId, old + " -> " + g.ownerName);
        dirty = true;
        return true;
    }

    // ------------------------------------------------------------------ telecomenzi

    public synchronized RemoteRec registerRemote(String serial, RemoteKind kind, String owner, String ownerName, long now) {
        RemoteRec r = remotes.get(serial);
        if (r != null) return r;
        r = new RemoteRec(serial, kind, owner);
        r.ownerName = ownerName == null ? "" : ownerName;
        r.createdAt = now;
        remotes.put(serial, r);
        dirty = true;
        return r;
    }

    public synchronized RemoteRec remote(String serial) {
        return serial == null ? null : remotes.get(serial);
    }

    public synchronized List<RemoteRec> remotesOf(int gateId) {
        List<RemoteRec> out = new ArrayList<RemoteRec>();
        for (RemoteRec r : remotes.values()) if (r.gates.contains(gateId) && !r.revoked) out.add(r);
        return out;
    }

    public synchronized List<Gate> gatesOf(String serial) {
        List<Gate> out = new ArrayList<Gate>();
        RemoteRec r = remotes.get(serial);
        if (r == null) return out;
        for (int id : r.gates) {
            Gate g = gates.get(id);
            if (g != null) out.add(g);
        }
        return out;
    }

    /** Revoca o telecomanda/un card (serial anulat, de ex. furt/duplicat): pierde toate asocierile. */
    public synchronized void revokeRemote(String serial, String who, long now) {
        RemoteRec r = remotes.get(serial);
        if (r == null) return;
        r.revoked = true;
        for (int id : new ArrayList<Integer>(r.gates)) {
            Gate g = gates.get(id);
            if (g != null) g.log(now, who, "Telecomandă revocată: " + shortSerial(serial));
        }
        r.gates.clear();
        audit(now, who, "REVOKE_REMOTE", 0, serial);
        dirty = true;
    }

    public static String shortSerial(String s) {
        return s == null ? "" : (s.length() > 8 ? s.substring(s.length() - 8) : s);
    }

    /** Asociaza o telecomanda cu o poarta. Doar proprietarul portii (sau staff) poate; tipul telecomenzii trebuie sa fie compatibil. */
    public synchronized Assoc associate(String serial, int gateId, String actorUuid, String actorName, boolean staff, long now) {
        RemoteRec r = remotes.get(serial);
        if (r == null) return Assoc.NO_REMOTE;
        if (r.revoked) return Assoc.REVOKED;
        Gate g = gates.get(gateId);
        if (g == null) return Assoc.NO_GATE;
        if (!staff && !isOwner(g, actorUuid)) return Assoc.NOT_OWNER;
        if (!g.type.accepts(r.kind)) return Assoc.INCOMPATIBLE;
        if (r.gates.contains(gateId)) return Assoc.ALREADY;
        if (r.gates.size() >= maxGatesPerRemote) return Assoc.LIMIT;
        r.gates.add(gateId);
        g.log(now, actorName, "Asociat " + r.kind.label + " " + shortSerial(serial));
        audit(now, actorName, "ASSOC", gateId, r.kind.name() + " " + shortSerial(serial));
        dirty = true;
        return Assoc.OK;
    }

    /** Sterge asocierea: proprietarul portii, proprietarul telecomenzii (renunta la ea) sau staff. */
    public synchronized Assoc dissociate(String serial, int gateId, String actorUuid, String actorName, boolean staff, long now) {
        RemoteRec r = remotes.get(serial);
        if (r == null) return Assoc.NO_REMOTE;
        Gate g = gates.get(gateId);
        if (g == null) return Assoc.NO_GATE;
        if (!staff && !isOwner(g, actorUuid) && !(actorUuid != null && actorUuid.equals(r.owner))) return Assoc.NOT_OWNER;
        if (!r.gates.remove(gateId)) return Assoc.NO_REMOTE;
        g.log(now, actorName, "Asociere ștearsă: " + shortSerial(serial));
        audit(now, actorName, "DISSOC", gateId, shortSerial(serial));
        dirty = true;
        return Assoc.OK;
    }

    /**
     * Duplicare autorizata: noua telecomanda primeste asocierile vechii, DAR doar pentru portile al caror proprietar e cel care cere duplicatul
     * (nimeni nu poate copia accesul la poarta altcuiva). Intoarce cate asocieri s-au copiat.
     */
    public synchronized int duplicateAssociations(String fromSerial, String toSerial, String actorUuid, String actorName, boolean staff, long now) {
        RemoteRec from = remotes.get(fromSerial);
        RemoteRec to = remotes.get(toSerial);
        if (from == null || to == null || from.revoked || to.revoked || from.kind != to.kind || fromSerial.equals(toSerial)) return 0;
        int n = 0;
        for (int id : new ArrayList<Integer>(from.gates)) {
            Gate g = gates.get(id);
            if (g == null || (!staff && !isOwner(g, actorUuid))) continue;
            if (to.gates.size() >= maxGatesPerRemote) break;
            if (to.gates.add(id)) {
                n++;
                g.log(now, actorName, "Duplicat telecomandă " + shortSerial(toSerial));
                audit(now, actorName, "DUPLICATE", id, shortSerial(fromSerial) + " -> " + shortSerial(toSerial));
            }
        }
        if (n > 0) dirty = true;
        return n;
    }

    /** Este serialul asociat cu poarta (si valid)? Singura verificare de acces prin telecomanda. */
    public synchronized boolean linked(String serial, int gateId) {
        RemoteRec r = remotes.get(serial);
        return r != null && !r.revoked && r.gates.contains(gateId) && gates.containsKey(gateId);
    }

    public synchronized boolean drain(String serial, int amount, long now) {
        RemoteRec r = remotes.get(serial);
        if (r == null) return false;
        r.battery = Math.max(0, r.battery - amount);
        r.lastUse = now;
        r.uses++;
        dirty = true;
        return true;
    }

    public synchronized void recharge(String serial) {
        RemoteRec r = remotes.get(serial);
        if (r != null) {
            r.battery = 100;
            dirty = true;
        }
    }

    // ------------------------------------------------------------------ defectiuni / tichete

    public synchronized Ticket raise(int gateId, Gate.Fault f, String by, long now, Gate.TimingOverride t) {
        Gate g = gates.get(gateId);
        if (g == null || !g.raise(f, now, t)) return null;
        Ticket tk = new Ticket();
        tk.id = nextTicket++;
        tk.gate = gateId;
        tk.fault = f;
        tk.at = now;
        tk.by = by == null ? "" : by;
        tickets.add(tk);
        g.log(now, by, "Defecțiune: " + f.label);
        audit(now, by, "FAULT", gateId, f.name());
        dirty = true;
        return tk;
    }

    /** Repara o defectiune si inchide tichetul. */
    public synchronized boolean repair(int gateId, Gate.Fault f, String by, long now) {
        Gate g = gates.get(gateId);
        if (g == null || !g.repair(f)) return false;
        for (Ticket t : tickets) if (t.gate == gateId && t.fault == f && t.open()) {
            t.doneAt = now;
            t.doneBy = by;
        }
        g.log(now, by, "Reparat: " + f.label);
        audit(now, by, "REPAIR", gateId, f.name());
        dirty = true;
        return true;
    }

    public synchronized List<Ticket> openTickets() {
        List<Ticket> out = new ArrayList<Ticket>();
        for (Ticket t : tickets) if (t.open()) out.add(t);
        return out;
    }

    public synchronized Ticket ticketFor(int gateId, Gate.Fault f) {
        for (Ticket t : tickets) if (t.gate == gateId && t.fault == f && t.open()) return t;
        return null;
    }

    /** Defectiune aleatorie rara: {@code chance} = probabilitatea (0..1) per poarta si per verificare. */
    public synchronized List<Ticket> randomFaults(Random rnd, double chance, long now, Gate.TimingOverride t) {
        List<Ticket> out = new ArrayList<Ticket>();
        for (Gate g : new ArrayList<Gate>(gates.values())) {
            if (!g.faults.isEmpty() || rnd.nextDouble() >= chance) continue;
            Gate.Fault f = Gate.Fault.values()[rnd.nextInt(Gate.Fault.values().length)];
            Ticket tk = raise(g.id, f, "sistem", now, t);
            if (tk != null) out.add(tk);
        }
        return out;
    }

    // ------------------------------------------------------------------ jurnal

    public synchronized void audit(long now, String who, String action, int gate, String detail) {
        Audit a = new Audit();
        a.at = now;
        a.who = who == null ? "" : who;
        a.action = action;
        a.gate = gate;
        a.detail = detail == null ? "" : detail;
        audit.add(a);
        while (audit.size() > AUDIT_MAX) audit.remove(0);
        dirty = true;
    }

    public synchronized List<Audit> recentAudit(int n) {
        int from = Math.max(0, audit.size() - n);
        List<Audit> out = new ArrayList<Audit>(audit.subList(from, audit.size()));
        Collections.reverse(out);
        return out;
    }

    public synchronized boolean dirty() {
        return dirty;
    }

    // ------------------------------------------------------------------ persistenta

    public synchronized JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("version", 1);
        o.addProperty("nextGate", nextGate);
        o.addProperty("nextTicket", nextTicket);
        JsonArray ga = new JsonArray();
        for (Gate g : gates.values()) ga.add(g.toJson());
        o.add("gates", ga);
        JsonArray ra = new JsonArray();
        for (RemoteRec r : remotes.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("serial", r.serial);
            j.addProperty("kind", r.kind.name());
            j.addProperty("owner", r.owner);
            j.addProperty("ownerName", r.ownerName);
            j.addProperty("battery", r.battery);
            j.addProperty("createdAt", r.createdAt);
            j.addProperty("lastUse", r.lastUse);
            j.addProperty("uses", r.uses);
            j.addProperty("revoked", r.revoked);
            JsonArray gs = new JsonArray();
            for (int id : r.gates) gs.add(id);
            j.add("gates", gs);
            ra.add(j);
        }
        o.add("remotes", ra);
        JsonArray ta = new JsonArray();
        for (Ticket t : tickets) {
            JsonObject j = new JsonObject();
            j.addProperty("id", t.id);
            j.addProperty("gate", t.gate);
            j.addProperty("fault", t.fault.name());
            j.addProperty("at", t.at);
            j.addProperty("by", t.by);
            j.addProperty("doneAt", t.doneAt);
            j.addProperty("doneBy", t.doneBy);
            ta.add(j);
        }
        o.add("tickets", ta);
        JsonArray aa = new JsonArray();
        for (Audit a : audit) {
            JsonObject j = new JsonObject();
            j.addProperty("at", a.at);
            j.addProperty("who", a.who);
            j.addProperty("action", a.action);
            j.addProperty("gate", a.gate);
            j.addProperty("detail", a.detail);
            aa.add(j);
        }
        o.add("audit", aa);
        return o;
    }

    public static GateRegistry fromJson(JsonObject o) {
        GateRegistry r = new GateRegistry();
        r.nextGate = o.has("nextGate") ? o.get("nextGate").getAsInt() : 1;
        r.nextTicket = o.has("nextTicket") ? o.get("nextTicket").getAsInt() : 1;
        if (o.has("gates")) for (JsonElement e : o.getAsJsonArray("gates")) {
            Gate g = Gate.fromJson(e.getAsJsonObject());
            r.gates.put(g.id, g);
            r.nextGate = Math.max(r.nextGate, g.id + 1);
        }
        if (o.has("remotes")) for (JsonElement e : o.getAsJsonArray("remotes")) {
            JsonObject j = e.getAsJsonObject();
            RemoteKind k = RemoteKind.parse(Gate.str(j, "kind"));
            if (k == null) continue;
            RemoteRec rr = new RemoteRec(Gate.str(j, "serial"), k, Gate.str(j, "owner"));
            rr.ownerName = Gate.str(j, "ownerName");
            rr.battery = j.has("battery") ? j.get("battery").getAsInt() : 100;
            rr.createdAt = Gate.lng(j, "createdAt");
            rr.lastUse = Gate.lng(j, "lastUse");
            rr.uses = j.has("uses") ? j.get("uses").getAsInt() : 0;
            rr.revoked = Gate.bool(j, "revoked");
            if (j.has("gates")) for (JsonElement x : j.getAsJsonArray("gates")) rr.gates.add(x.getAsInt());
            r.remotes.put(rr.serial, rr);
        }
        if (o.has("tickets")) for (JsonElement e : o.getAsJsonArray("tickets")) {
            JsonObject j = e.getAsJsonObject();
            Ticket t = new Ticket();
            t.id = j.get("id").getAsInt();
            t.gate = j.get("gate").getAsInt();
            try {
                t.fault = Gate.Fault.valueOf(Gate.str(j, "fault"));
            } catch (IllegalArgumentException ex) {
                continue;
            }
            t.at = Gate.lng(j, "at");
            t.by = Gate.str(j, "by");
            t.doneAt = Gate.lng(j, "doneAt");
            t.doneBy = Gate.str(j, "doneBy");
            r.tickets.add(t);
            r.nextTicket = Math.max(r.nextTicket, t.id + 1);
        }
        if (o.has("audit")) for (JsonElement e : o.getAsJsonArray("audit")) {
            JsonObject j = e.getAsJsonObject();
            Audit a = new Audit();
            a.at = Gate.lng(j, "at");
            a.who = Gate.str(j, "who");
            a.action = Gate.str(j, "action");
            a.gate = j.has("gate") ? j.get("gate").getAsInt() : 0;
            a.detail = Gate.str(j, "detail");
            r.audit.add(a);
        }
        r.dirty = false;
        return r;
    }

    /** Scrie atomic (fisier temporar + mutare), ca un crash sa nu lase fisierul pe jumatate scris. */
    public synchronized void save(File f) throws IOException {
        File dir = f.getAbsoluteFile().getParentFile();
        if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("nu pot crea " + dir);
        File tmp = new File(f.getPath() + ".tmp");
        Files.write(tmp.toPath(), toJson().toString().getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicUnsupported) {
            Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        dirty = false;
    }

    public static GateRegistry load(File f) throws IOException {
        if (!f.isFile()) return new GateRegistry();
        String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        return fromJson(new JsonParser().parse(s).getAsJsonObject());
    }
}
