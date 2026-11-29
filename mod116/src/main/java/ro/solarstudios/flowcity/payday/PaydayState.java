package ro.solarstudios.flowcity.payday;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** Datele ecranului FAdmin > PayDay. Vin de la server, doar pentru staff (flowcity.payday.admin). */
public final class PaydayState {
    private PaydayState() {}

    public static final class Tier {
        public int min;
        public String mult = "x1";
        public int flat;
        public String label = "";
    }

    public static final class Group {
        public String key = "";
        public int salary;
    }

    public static final class Entry {
        public long ts;
        public String type = "";
        public String by = "";
        public String target = "";
        public int n;
        public long total;
        public String note = "";
    }

    public static boolean loaded;
    public static boolean autoOn;
    public static int minPlayers = 5;
    public static int interval = 60;
    public static int left;
    public static int active;
    public static int online;
    public static boolean ready;
    public static String tierText = "";
    public static String mult = "x1";
    public static int needActive = 10;
    public static int retry = 5;
    public static long maxPer = 5000;
    public static long maxTotal = 100000;
    public static final List<Tier> tiers = new ArrayList<>();
    public static final List<Group> groups = new ArrayList<>();
    public static final List<Entry> log = new ArrayList<>();

    /** Ultimul raspuns al serverului la o actiune (afisat o scurta perioada). */
    public static String msg = "";
    public static boolean msgOk = true;
    public static long msgAt;

    /** Previzualizarea platii manuale: valida doar cat timp formularul nu s-a schimbat. */
    public static boolean previewOk;
    public static String previewKey = "";
    public static String pendingKey = "";
    public static int pCount;
    public static long pTotal;
    public static long pMax;
    public static final List<String> pNames = new ArrayList<>();

    private static String s(JsonObject o, String k, String d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : d;
    }

    private static long l(JsonObject o, String k, long d) {
        try {
            return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsLong() : d;
        } catch (RuntimeException e) {
            return d;
        }
    }

    private static boolean b(JsonObject o, String k, boolean d) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsBoolean() : d;
    }

    public static void apply(JsonObject d) {
        if (d.has("auto") && d.get("auto").isJsonObject()) {
            JsonObject a = d.getAsJsonObject("auto");
            autoOn = b(a, "enabled", false);
            minPlayers = (int) l(a, "minPlayers", 5);
            interval = (int) l(a, "interval", 60);
            left = (int) l(a, "left", 0);
            active = (int) l(a, "active", 0);
            online = (int) l(a, "online", 0);
            ready = b(a, "ready", false);
            tierText = s(a, "tier", "");
            mult = s(a, "mult", "x1");
            needActive = (int) l(a, "needActive", 10);
            retry = (int) l(a, "retry", 5);
        }
        tiers.clear();
        if (d.has("tiers") && d.get("tiers").isJsonArray()) {
            for (JsonElement e : d.getAsJsonArray("tiers")) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                Tier t = new Tier();
                t.min = (int) l(o, "min", 0);
                t.mult = s(o, "mult", "x1");
                t.flat = (int) l(o, "flat", 0);
                t.label = s(o, "label", "");
                tiers.add(t);
            }
        }
        if (d.has("manual") && d.get("manual").isJsonObject()) {
            JsonObject m = d.getAsJsonObject("manual");
            maxPer = l(m, "maxPer", 5000);
            maxTotal = l(m, "maxTotal", 100000);
        }
        groups.clear();
        if (d.has("groups") && d.get("groups").isJsonArray()) {
            for (JsonElement e : d.getAsJsonArray("groups")) {
                if (!e.isJsonObject()) continue;
                Group g = new Group();
                g.key = s(e.getAsJsonObject(), "key", "");
                g.salary = (int) l(e.getAsJsonObject(), "salary", 0);
                groups.add(g);
            }
        }
        log.clear();
        if (d.has("log") && d.get("log").isJsonArray()) {
            JsonArray a = d.getAsJsonArray("log");
            for (JsonElement e : a) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                Entry x = new Entry();
                x.ts = l(o, "ts", 0);
                x.type = s(o, "type", "");
                x.by = s(o, "by", "");
                x.target = s(o, "target", "");
                x.n = (int) l(o, "n", 0);
                x.total = l(o, "total", 0);
                x.note = s(o, "note", "");
                log.add(x);
            }
        }
        if (d.has("result") && d.get("result").isJsonObject()) {
            JsonObject r = d.getAsJsonObject("result");
            msg = s(r, "msg", "");
            msgOk = b(r, "ok", true);
            msgAt = System.currentTimeMillis();
            boolean sent = b(r, "send", false);
            if (sent) {
                previewOk = false;
            } else if (b(r, "ok", false) && r.has("count")) {
                previewOk = true;
                previewKey = pendingKey;
                pCount = (int) l(r, "count", 0);
                pTotal = l(r, "total", 0);
                pMax = l(r, "max", 0);
                pNames.clear();
                if (r.has("names") && r.get("names").isJsonArray()) {
                    for (JsonElement e : r.getAsJsonArray("names")) pNames.add(e.getAsString());
                }
            } else if (!sent) {
                previewOk = false;
            }
        }
        loaded = true;
    }
}
