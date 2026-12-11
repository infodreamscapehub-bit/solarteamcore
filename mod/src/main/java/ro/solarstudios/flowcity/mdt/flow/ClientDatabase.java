package ro.solarstudios.flowcity.mdt.flow;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ro.solarstudios.flowcity.mdt.MdtState;

/**
 * Datele afisate de FlowMDT, construite pe client din JSON-ul MDT-ului FlowCity ({@link MdtState}).
 * Cetatenii apar din lista celor online, a celor cautati si a celor cu mandat; dosarul complet vine cand selectezi pe cineva.
 */
public final class ClientDatabase {
    private ClientDatabase() {}

    private static final Map<UUID, MdtDatabase.Citizen> CITIZENS = new LinkedHashMap<>();
    private static final Map<String, MdtDatabase.PatrolUnit> UNITS = new LinkedHashMap<>();
    private static final List<String> ONLINE_OFFICERS = new ArrayList<>();
    private static final List<MdtDatabase.BackupRequest> BACKUPS = new ArrayList<>();
    private static final Map<UUID, MdtDatabase.Officer> OFFICERS = new LinkedHashMap<>();
    private static final Map<Integer, MdtDatabase.RankConfig> RANKS = new HashMap<>();
    private static boolean admin;

    public static synchronized void clear() {
        CITIZENS.clear();
        UNITS.clear();
        ONLINE_OFFICERS.clear();
        BACKUPS.clear();
        OFFICERS.clear();
        RANKS.clear();
        admin = false;
    }

    private static String s(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static double d(JsonObject o, String k) {
        try {
            return o != null && o.has(k) ? o.get(k).getAsDouble() : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static boolean b(JsonObject o, String k) {
        try {
            return o != null && o.has(k) && o.get(k).getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static JsonArray a(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** UUID-ul ofiterului dupa nume (FlowCity trimite doar numele celui care a scris). */
    private static UUID officerByName(String name) {
        for (MdtDatabase.Officer o : OFFICERS.values()) if (o.username.equalsIgnoreCase(name)) return o.uuid;
        return null;
    }

    private static MdtDatabase.Citizen brief(JsonObject x) {
        UUID u = uuid(s(x, "u"));
        if (u == null) return null;
        MdtDatabase.Citizen c = CITIZENS.get(u);
        if (c == null) {
            c = new MdtDatabase.Citizen(u, s(x, "n"));
            CITIZENS.put(u, c);
        }
        c.username = s(x, "n");
        c.wanted = b(x, "w");
        if (x.has("reason")) c.warrantReason = s(x, "reason");
        if (x.has("by")) {
            c.warrantIssuerName = s(x, "by");
            c.warrantIssuerUuid = officerByName(c.warrantIssuerName);
        }
        return c;
    }

    /** Reconstruieste totul din ultimele date primite. */
    public static synchronized void rebuild() {
        JsonObject st = MdtState.state;
        OFFICERS.clear();
        ONLINE_OFFICERS.clear();
        for (JsonElement e : a(st, "officers")) {
            JsonObject x = e.getAsJsonObject();
            UUID u = uuid(s(x, "u"));
            if (u == null) continue;
            OFFICERS.put(u, new MdtDatabase.Officer(u, s(x, "n"), (int) d(x, "rank")));
            if (b(x, "on")) ONLINE_OFFICERS.add(s(x, "n"));
        }
        UNITS.clear();
        for (JsonElement e : a(st, "units")) {
            JsonObject x = e.getAsJsonObject();
            MdtDatabase.PatrolUnit pu = new MdtDatabase.PatrolUnit(s(x, "id"), s(x, "name"), s(x, "type"));
            pu.status = s(x, "status");
            for (JsonElement m : a(x, "members")) {
                String n = m.getAsString();
                pu.memberNames.add(n);
                UUID mu = officerByName(n);
                if (mu != null) pu.memberUuids.add(mu);
            }
            UNITS.put(pu.id, pu);
        }
        BACKUPS.clear();
        long now = System.currentTimeMillis();
        for (JsonElement e : a(st, "backups")) {
            JsonObject x = e.getAsJsonObject();
            MdtDatabase.BackupRequest r = new MdtDatabase.BackupRequest(s(x, "id"), s(x, "name"), (int) d(x, "code"), d(x, "x"), d(x, "y"), d(x, "z"), 0);
            r.timestamp = now - (long) (d(x, "age") * 1000);
            BACKUPS.add(r);
        }
        RANKS.clear();
        for (JsonElement e : a(st, "ranks")) {
            JsonObject x = e.getAsJsonObject();
            int r = (int) d(x, "r");
            RANKS.put(r, new MdtDatabase.RankConfig(r, s(x, "up"), s(x, "down"), s(x, "name")));
        }
        for (int r = 1; r <= 15; r++) RANKS.putIfAbsent(r, new MdtDatabase.RankConfig(r, "", "", "Grad " + r));
        admin = b(st != null && st.has("me") && st.get("me").isJsonObject() ? st.getAsJsonObject("me") : null, "admin");

        for (MdtDatabase.Citizen c : CITIZENS.values()) c.wanted = false;
        for (JsonElement e : a(st, "online")) brief(e.getAsJsonObject());
        for (JsonElement e : a(st, "wanted")) brief(e.getAsJsonObject());
        for (JsonElement e : MdtState.found) brief(e.getAsJsonObject());

        JsonObject det = MdtState.citizen;
        if (det != null) {
            MdtDatabase.Citizen c = brief(det);
            if (c != null) {
                c.detailed = true;
                c.records.clear();
                c.recordIds.clear();
                for (JsonElement e : a(det, "records")) {
                    JsonObject x = e.getAsJsonObject();
                    c.records.add(new MdtDatabase.RecordEntry(s(x, "t"), s(x, "by"), officerByName(s(x, "by")), s(x, "d")));
                    c.recordIds.add((long) d(x, "id"));
                }
                c.fines.clear();
                c.fineIds.clear();
                for (JsonElement e : a(det, "fines")) {
                    JsonObject x = e.getAsJsonObject();
                    MdtDatabase.Fine f = new MdtDatabase.Fine((int) d(x, "a"), s(x, "r"), s(x, "d"), s(x, "by"), officerByName(s(x, "by")));
                    f.paid = b(x, "paid");
                    c.fines.add(f);
                    c.fineIds.add((long) d(x, "id"));
                }
                c.vehicles.clear();
                c.vehicleIds.clear();
                for (JsonElement e : a(det, "vehicles")) {
                    JsonObject x = e.getAsJsonObject();
                    c.vehicles.add(new MdtDatabase.Vehicle(s(x, "m"), s(x, "p"), s(x, "s")));
                    c.vehicleIds.add((long) d(x, "id"));
                }
                c.properties.clear();
                c.propertyIds.clear();
                for (JsonElement e : a(det, "props")) {
                    JsonObject x = e.getAsJsonObject();
                    c.properties.add(s(x, "a"));
                    c.propertyIds.add((long) d(x, "id"));
                }
            }
        }
    }

    public static synchronized Map<UUID, MdtDatabase.Citizen> getCitizens() {
        return new LinkedHashMap<>(CITIZENS);
    }

    public static synchronized Map<String, MdtDatabase.PatrolUnit> getUnits() {
        return new LinkedHashMap<>(UNITS);
    }

    public static synchronized List<String> getOnlineOfficers() {
        return new ArrayList<>(ONLINE_OFFICERS);
    }

    public static synchronized List<MdtDatabase.BackupRequest> getBackupRequests() {
        return new ArrayList<>(BACKUPS);
    }

    public static synchronized Map<UUID, MdtDatabase.Officer> getOfficers() {
        return new LinkedHashMap<>(OFFICERS);
    }

    public static synchronized Map<Integer, MdtDatabase.RankConfig> getRankConfigs() {
        return new HashMap<>(RANKS);
    }

    public static synchronized boolean isAdmin() {
        return admin;
    }
}
