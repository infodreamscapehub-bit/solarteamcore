package ro.solarstudios.flowcity.bridge.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * O poarta inregistrata (id permanent). Starea fizica (CLOSED/OPENING/OPEN/CLOSING) e separata de blocaj si defectiuni; {@link #display()}
 * le combina in cele 6 stari din specificatie: CLOSED, OPENING, OPEN, CLOSING, LOCKED, FAULTY. Logica e fara dependente Bukkit (testabila).
 */
public final class Gate {
    public enum Motion { CLOSED, OPENING, OPEN, CLOSING }

    public enum State { CLOSED, OPENING, OPEN, CLOSING, LOCKED, FAULTY }

    public enum Fault {
        MOTOR("Motor defect"), POWER("Pană de curent"), FUSE("Siguranță arsă"), CONTROL("Sistem de control defect");

        public final String label;

        Fault(String label) {
            this.label = label;
        }
    }

    /** Cum e comandata poarta: determina ce verificari se aplica. */
    public enum Via { REMOTE, CARD, VEHICLE, INSIDE, INTERCOM, OWNER_GUI, ADMIN, ELECTRICIAN, MANUAL }

    public enum Deny { NONE, FAULT, LOCKED, SCHEDULE, EMERGENCY, BUSY, NO_ACCESS }

    public static final class Hist {
        public long at;
        public String who;
        public String what;

        public Hist(long at, String who, String what) {
            this.at = at;
            this.who = who;
            this.what = what;
        }
    }

    public static final int HISTORY_MAX = 60;

    public final int id;
    public String name;
    public GateType type;
    public String owner = "";
    public String ownerName = "";
    public String world = "";
    /** Celulele corpului portii: {x,y,z}. */
    public final List<int[]> blocks = new ArrayList<int[]>();
    /** Panourile de control (cititor de card + interfon): {x,y,z}. */
    public final List<int[]> panels = new ArrayList<int[]>();
    public String faction = "";
    public String house = "";
    /** Directia (cardinala, dx/dz) spre INTERIOR: partea proprietatii. Folosita pentru "deschidere din interior" si vehicule care ies. */
    public int ix;
    public int iz;
    public Motion motion = Motion.CLOSED;
    public long since;
    public boolean locked;
    public boolean emergency;
    public String emergencyBy = "";
    public final EnumSet<Fault> faults = EnumSet.noneOf(Fault.class);
    public long faultSince;
    /** 0 = fara inchidere automata. */
    public int autoCloseSec;
    public boolean insideOpen = true;
    public Schedule schedule = new Schedule();
    /** Persoane autorizate (UUID) sa deschida prin card/vehicul fara a fi proprietar. */
    public final Set<String> users = new LinkedHashSet<String>();
    public final Set<String> plates = new LinkedHashSet<String>();
    public final Set<Integer> carIds = new LinkedHashSet<Integer>();
    public final List<Hist> history = new ArrayList<Hist>();
    public long createdAt;

    public Gate(int id, String name, GateType type) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.autoCloseSec = type.autoCloseSec;
    }

    // ------------------------------------------------------------------ stare

    public State display() {
        if (!faults.isEmpty()) return State.FAULTY;
        if (locked && motion == Motion.CLOSED) return State.LOCKED;
        return State.valueOf(motion.name());
    }

    public boolean moving() {
        return motion == Motion.OPENING || motion == Motion.CLOSING;
    }

    public long durationMs(Motion m, TimingOverride t) {
        long base = m == Motion.OPENING ? type.openMs : type.closeMs;
        return t == null ? base : t.ms(type, m == Motion.OPENING, base);
    }

    /** Suprascriere durate (din gates.yml). */
    public interface TimingOverride {
        long ms(GateType t, boolean opening, long def);
    }

    /** Progresul animatiei 0..1 pentru miscare; 0 inchis, 1 deschis. */
    public float progress(long now, TimingOverride t) {
        switch (motion) {
            case CLOSED:
                return 0f;
            case OPEN:
                return 1f;
            case OPENING: {
                long d = Math.max(1, durationMs(Motion.OPENING, t));
                return clamp((now - since) / (float) d);
            }
            default: {
                long d = Math.max(1, durationMs(Motion.CLOSING, t));
                return 1f - clamp((now - since) / (float) d);
            }
        }
    }

    private static float clamp(float f) {
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }

    // ------------------------------------------------------------------ acces

    /**
     * Poate fi comandata poarta acum? Ordinea: miscare in curs, defectiuni (ocolite de admin/electrician/manual), blocaj (doar owner/admin),
     * mod de urgenta (doar manual/admin/electrician/owner), program (doar pentru telecomanda/card/vehicul).
     */
    public Deny check(Via via, boolean ownerOrStaff, int dayOfWeek, int minuteOfDay) {
        boolean privileged = via == Via.ADMIN || via == Via.ELECTRICIAN || via == Via.MANUAL;
        if (!faults.isEmpty() && !privileged) return Deny.FAULT;
        if (!faults.isEmpty() && privileged && via != Via.ADMIN) {
            // electrician/manual: numai cu mod de urgenta (motorul decuplat) cand poarta e defecta
            if (!emergency) return Deny.FAULT;
        }
        if (emergency && !(privileged || via == Via.OWNER_GUI)) return Deny.EMERGENCY;
        if (locked && !(via == Via.OWNER_GUI || via == Via.ADMIN)) return Deny.LOCKED;
        if ((via == Via.REMOTE || via == Via.CARD || via == Via.VEHICLE) && !ownerOrStaff && !schedule.allows(dayOfWeek, minuteOfDay)) return Deny.SCHEDULE;
        if (moving() && via != Via.ADMIN) return Deny.BUSY;
        return Deny.NONE;
    }

    /** Comanda de tip "comuta": CLOSED -> deschide, OPEN -> inchide. Intoarce noua miscare sau null daca nu e posibil. */
    public Motion toggle(long now) {
        if (motion == Motion.CLOSED) return begin(Motion.OPENING, now);
        if (motion == Motion.OPEN) return begin(Motion.CLOSING, now);
        return null;
    }

    public Motion open(long now) {
        return motion == Motion.CLOSED ? begin(Motion.OPENING, now) : null;
    }

    public Motion close(long now) {
        return motion == Motion.OPEN ? begin(Motion.CLOSING, now) : null;
    }

    private Motion begin(Motion m, long now) {
        motion = m;
        since = now;
        return m;
    }

    /** Forteaza starea (admin): fara animatie. */
    public void force(Motion m, long now) {
        motion = m;
        since = now;
    }

    public enum Tick { NONE, OPENED, CLOSED, AUTOCLOSE }

    /** Avanseaza automatul. {@code occupied} = ceva (jucator/vehicul) in calea portii: nu se inchide automat. */
    public Tick tick(long now, TimingOverride t, boolean occupied) {
        // defecta si nu in mod manual: poarta nu se misca (in modul de urgenta motorul e decuplat si se misca de mana)
        if (!faults.isEmpty() && !emergency) return Tick.NONE;
        switch (motion) {
            case OPENING:
                if (now - since >= durationMs(Motion.OPENING, t)) {
                    motion = Motion.OPEN;
                    since = now;
                    return Tick.OPENED;
                }
                return Tick.NONE;
            case CLOSING:
                if (now - since >= durationMs(Motion.CLOSING, t)) {
                    motion = Motion.CLOSED;
                    since = now;
                    return Tick.CLOSED;
                }
                return Tick.NONE;
            case OPEN:
                if (autoCloseSec > 0 && !emergency && now - since >= autoCloseSec * 1000L && !occupied) {
                    motion = Motion.CLOSING;
                    since = now;
                    return Tick.AUTOCLOSE;
                }
                return Tick.NONE;
            default:
                return Tick.NONE;
        }
    }

    // ------------------------------------------------------------------ defectiuni

    /** Aparitia unei defectiuni: poarta ramane in pozitia cea mai apropiata (fara animatie), nu se mai misca pana la reparatie. */
    public boolean raise(Fault f, long now, TimingOverride t) {
        if (faults.contains(f)) return false;
        if (moving()) {
            motion = progress(now, t) >= 0.5f ? Motion.OPEN : Motion.CLOSED;
            since = now;
        }
        if (faults.isEmpty()) faultSince = now;
        faults.add(f);
        return true;
    }

    public boolean repair(Fault f) {
        return faults.remove(f);
    }

    public void repairAll() {
        faults.clear();
    }

    // ------------------------------------------------------------------ vehicule

    /** Vehiculul e autorizat dupa ID-ul permanent al masinii din garajul FlowCity / placuta / proprietar / factiune - NICIODATA dupa UUID-ul entitatii. */
    public boolean vehicleAllowed(int carId, String plate, String carOwner, String carFaction) {
        if (carId > 0 && carIds.contains(carId)) return true;
        String pl = normPlate(plate);
        if (!pl.isEmpty()) for (String p : plates) if (normPlate(p).equals(pl)) return true;
        if (carOwner != null && !carOwner.isEmpty() && (carOwner.equals(owner) || users.contains(carOwner))) return true;
        return !faction.isEmpty() && carFaction != null && faction.equalsIgnoreCase(carFaction);
    }

    public static String normPlate(String s) {
        return s == null ? "" : s.replaceAll("[^A-Za-z0-9]", "").toUpperCase(java.util.Locale.ROOT);
    }

    // ------------------------------------------------------------------ istoric

    public void log(long now, String who, String what) {
        history.add(new Hist(now, who == null ? "" : who, what));
        while (history.size() > HISTORY_MAX) history.remove(0);
    }

    /** Punctul (x,z) e pe partea interioara a portii (fata de centrul ei)? Fara directie setata = nu se poate sti. */
    public boolean onInsideSide(double x, double z) {
        if (ix == 0 && iz == 0) return false;
        int[] c = center();
        return (x - (c[0] + 0.5)) * ix + (z - (c[2] + 0.5)) * iz > 0;
    }

    public int[] center() {
        if (blocks.isEmpty()) return new int[] {0, 0, 0};
        long sx = 0, sy = 0, sz = 0;
        for (int[] b : blocks) {
            sx += b[0];
            sy += b[1];
            sz += b[2];
        }
        return new int[] {(int) (sx / blocks.size()), (int) (sy / blocks.size()), (int) (sz / blocks.size())};
    }

    // ------------------------------------------------------------------ JSON

    private static JsonArray cells(List<int[]> l) {
        JsonArray a = new JsonArray();
        for (int[] b : l) {
            JsonArray c = new JsonArray();
            c.add(b[0]);
            c.add(b[1]);
            c.add(b[2]);
            a.add(c);
        }
        return a;
    }

    private static void readCells(JsonObject o, String k, List<int[]> out) {
        if (!o.has(k)) return;
        for (JsonElement e : o.getAsJsonArray(k)) {
            JsonArray c = e.getAsJsonArray();
            out.add(new int[] {c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()});
        }
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("name", name);
        o.addProperty("type", type.id);
        o.addProperty("owner", owner);
        o.addProperty("ownerName", ownerName);
        o.addProperty("world", world);
        o.add("blocks", cells(blocks));
        o.add("panels", cells(panels));
        o.addProperty("faction", faction);
        o.addProperty("house", house);
        o.addProperty("ix", ix);
        o.addProperty("iz", iz);
        o.addProperty("motion", motion.name());
        o.addProperty("since", since);
        o.addProperty("locked", locked);
        o.addProperty("emergency", emergency);
        o.addProperty("emergencyBy", emergencyBy);
        JsonArray f = new JsonArray();
        for (Fault x : faults) f.add(x.name());
        o.add("faults", f);
        o.addProperty("faultSince", faultSince);
        o.addProperty("autoClose", autoCloseSec);
        o.addProperty("insideOpen", insideOpen);
        o.add("schedule", schedule.toJson());
        JsonArray u = new JsonArray();
        for (String s : users) u.add(s);
        o.add("users", u);
        JsonArray p = new JsonArray();
        for (String s : plates) p.add(s);
        o.add("plates", p);
        JsonArray c = new JsonArray();
        for (int i : carIds) c.add(i);
        o.add("cars", c);
        JsonArray h = new JsonArray();
        for (Hist x : history) {
            JsonObject j = new JsonObject();
            j.addProperty("at", x.at);
            j.addProperty("who", x.who);
            j.addProperty("what", x.what);
            h.add(j);
        }
        o.add("history", h);
        o.addProperty("createdAt", createdAt);
        return o;
    }

    public static Gate fromJson(JsonObject o) {
        GateType t = GateType.parse(o.get("type").getAsString());
        if (t == null) t = GateType.CASA;
        Gate g = new Gate(o.get("id").getAsInt(), o.get("name").getAsString(), t);
        g.owner = str(o, "owner");
        g.ownerName = str(o, "ownerName");
        g.world = str(o, "world");
        readCells(o, "blocks", g.blocks);
        readCells(o, "panels", g.panels);
        g.faction = str(o, "faction");
        g.house = str(o, "house");
        g.ix = o.has("ix") ? o.get("ix").getAsInt() : 0;
        g.iz = o.has("iz") ? o.get("iz").getAsInt() : 0;
        try {
            g.motion = Motion.valueOf(str(o, "motion"));
        } catch (IllegalArgumentException e) {
            g.motion = Motion.CLOSED;
        }
        // dupa restart nu pastram o miscare la jumatate: se termina la pozitia finala
        if (g.motion == Motion.OPENING) g.motion = Motion.OPEN;
        if (g.motion == Motion.CLOSING) g.motion = Motion.CLOSED;
        g.since = lng(o, "since");
        g.locked = bool(o, "locked");
        g.emergency = bool(o, "emergency");
        g.emergencyBy = str(o, "emergencyBy");
        if (o.has("faults")) for (JsonElement e : o.getAsJsonArray("faults")) {
            try {
                g.faults.add(Fault.valueOf(e.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // defectiune necunoscuta (versiune mai noua)
            }
        }
        g.faultSince = lng(o, "faultSince");
        g.autoCloseSec = o.has("autoClose") ? o.get("autoClose").getAsInt() : t.autoCloseSec;
        g.insideOpen = !o.has("insideOpen") || o.get("insideOpen").getAsBoolean();
        g.schedule = Schedule.fromJson(o.has("schedule") ? o.getAsJsonObject("schedule") : null);
        if (o.has("users")) for (JsonElement e : o.getAsJsonArray("users")) g.users.add(e.getAsString());
        if (o.has("plates")) for (JsonElement e : o.getAsJsonArray("plates")) g.plates.add(e.getAsString());
        if (o.has("cars")) for (JsonElement e : o.getAsJsonArray("cars")) g.carIds.add(e.getAsInt());
        if (o.has("history")) for (JsonElement e : o.getAsJsonArray("history")) {
            JsonObject j = e.getAsJsonObject();
            g.history.add(new Hist(lng(j, "at"), str(j, "who"), str(j, "what")));
        }
        g.createdAt = lng(o, "createdAt");
        return g;
    }

    static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    static long lng(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? 0L : e.getAsLong();
    }

    static boolean bool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && !e.isJsonNull() && e.getAsBoolean();
    }
}
