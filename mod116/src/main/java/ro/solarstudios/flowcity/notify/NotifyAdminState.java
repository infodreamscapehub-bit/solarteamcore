package ro.solarstudios.flowcity.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** Datele ecranului de administrare (FAdmin > Notificari): jurnal, erori, statistici si limite. Vin de la server, doar pentru staff. */
public final class NotifyAdminState {
    private NotifyAdminState() {}

    public static final class Entry {
        public long ts;
        public String who = "";
        public String cat = "";
        public String title = "";
        public String out = "";
    }

    public static final List<Entry> log = new ArrayList<>();
    public static final List<Entry> errors = new ArrayList<>();
    public static long sent;
    public static long grouped;
    public static long limited;
    public static long quiet;
    public static double perSecond = 4;
    public static double burst = 8;
    public static long window = 4000;
    public static boolean loaded;

    private static void entries(JsonObject d, String key, List<Entry> out) {
        out.clear();
        if (!d.has(key) || !d.get(key).isJsonArray()) return;
        JsonArray a = d.getAsJsonArray(key);
        for (JsonElement e : a) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            Entry n = new Entry();
            n.ts = o.has("ts") ? o.get("ts").getAsLong() : 0;
            n.who = o.has("who") ? o.get("who").getAsString() : "";
            n.cat = o.has("cat") ? o.get("cat").getAsString() : "";
            n.title = o.has("title") ? o.get("title").getAsString() : "";
            n.out = o.has("out") ? o.get("out").getAsString() : "";
            out.add(n);
        }
    }

    public static void apply(JsonObject d) {
        NotifyCatalog.apply(d);
        entries(d, "log", log);
        entries(d, "errors", errors);
        if (d.has("stats") && d.get("stats").isJsonObject()) {
            JsonObject s = d.getAsJsonObject("stats");
            sent = s.has("sent") ? s.get("sent").getAsLong() : 0;
            grouped = s.has("grouped") ? s.get("grouped").getAsLong() : 0;
            limited = s.has("limited") ? s.get("limited").getAsLong() : 0;
            quiet = s.has("quiet") ? s.get("quiet").getAsLong() : 0;
            perSecond = s.has("perSecond") ? s.get("perSecond").getAsDouble() : 4;
            burst = s.has("burst") ? s.get("burst").getAsDouble() : 8;
            window = s.has("window") ? s.get("window").getAsLong() : 4000;
        }
        loaded = true;
    }
}
