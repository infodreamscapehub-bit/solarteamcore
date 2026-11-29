package ro.solarstudios.flowcity.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Catalogul categoriilor de notificari primit de la server (pozitii, prioritati, durate, sunete: configurabile din FAdmin). */
public final class NotifyCatalog {
    private NotifyCatalog() {}

    public static final class Cat {
        public String id = "INFO";
        public String group = "INFO";
        public String label = "Informare";
        public String icon = "info";
        public int color = 0x5BA8FF;
        public String pos = "RIGHT";
        public int prio = NotifyQueue.NORMAL;
        public int ms = 4200;
        public String snd = "notify";
        public float pitch = 1f;
        public float vol = 1f;
        public String anim = "SLIDE";
        public boolean enabled = true;
        public boolean mandatory;

        public int argb() {
            return 0xFF000000 | color;
        }
    }

    public static final Map<String, Cat> CATS = new LinkedHashMap<>();
    public static final Map<String, String> GROUPS = new LinkedHashMap<>();
    public static boolean loaded;

    public static int prioOf(String s) {
        switch (s == null ? "" : s) {
            case "LOW": return NotifyQueue.LOW;
            case "IMPORTANT": return NotifyQueue.IMPORTANT;
            case "HIGH": return NotifyQueue.HIGH;
            case "CRITICAL": return NotifyQueue.CRITICAL;
            default: return NotifyQueue.NORMAL;
        }
    }

    public static String prioName(int p) {
        switch (p) {
            case NotifyQueue.LOW: return "LOW";
            case NotifyQueue.IMPORTANT: return "IMPORTANT";
            case NotifyQueue.HIGH: return "HIGH";
            case NotifyQueue.CRITICAL: return "CRITICAL";
            default: return "NORMAL";
        }
    }

    public static void apply(JsonObject d) {
        Map<String, Cat> next = new LinkedHashMap<>();
        if (d.has("cats") && d.get("cats").isJsonArray()) {
            for (JsonElement e : d.getAsJsonArray("cats")) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                Cat c = new Cat();
                c.id = o.has("id") ? o.get("id").getAsString() : "INFO";
                c.group = o.has("g") ? o.get("g").getAsString() : "INFO";
                c.label = o.has("label") ? o.get("label").getAsString() : c.id;
                c.icon = o.has("icon") ? o.get("icon").getAsString() : "info";
                c.color = o.has("col") ? o.get("col").getAsInt() : 0x5BA8FF;
                c.pos = o.has("pos") ? o.get("pos").getAsString() : "RIGHT";
                c.prio = prioOf(o.has("prio") ? o.get("prio").getAsString() : "NORMAL");
                c.ms = o.has("ms") ? o.get("ms").getAsInt() : 4200;
                c.snd = o.has("snd") ? o.get("snd").getAsString() : "notify";
                c.pitch = o.has("pitch") ? o.get("pitch").getAsFloat() : 1f;
                c.vol = o.has("vol") ? o.get("vol").getAsFloat() : 1f;
                c.anim = o.has("anim") ? o.get("anim").getAsString() : "SLIDE";
                c.enabled = !o.has("en") || o.get("en").getAsBoolean();
                c.mandatory = o.has("mand") && o.get("mand").getAsBoolean();
                next.put(c.id, c);
            }
        }
        if (!next.isEmpty()) {
            CATS.clear();
            CATS.putAll(next);
            loaded = true;
        }
        if (d.has("groups") && d.get("groups").isJsonArray()) {
            GROUPS.clear();
            JsonArray a = d.getAsJsonArray("groups");
            for (JsonElement e : a) {
                if (!e.isJsonObject()) continue;
                JsonObject o = e.getAsJsonObject();
                GROUPS.put(o.get("id").getAsString(), o.get("label").getAsString());
            }
        }
    }

    /** Categoria dupa id; inainte de a primi catalogul de la server (sau pentru un id necunoscut) se foloseste una de rezerva. */
    public static Cat get(String id) {
        Cat c = id == null ? null : CATS.get(id);
        return c != null ? c : fallback(id);
    }

    private static Cat fallback(String id) {
        Cat c = new Cat();
        String t = id == null ? "INFO" : id;
        c.id = t;
        switch (t) {
            case "OK": case "SUCCESS":
                c.id = "SUCCESS"; c.group = "SUCCESS"; c.label = "Operațiune reușită"; c.icon = "check"; c.color = 0x4FCB7A; c.anim = "POP"; c.snd = "money"; c.pitch = 1.2f;
                break;
            case "BAD": case "ERROR":
                c.id = "ERROR"; c.group = "ERROR"; c.label = "Operațiune eșuată"; c.icon = "cross"; c.color = 0xE5484D; c.anim = "SNAP"; c.snd = "alert"; c.pitch = 0.9f; c.prio = NotifyQueue.HIGH;
                break;
            case "WARN": case "WARNING":
                c.id = "WARNING"; c.group = "WARNING"; c.label = "Atenționare"; c.icon = "warn"; c.color = 0xF5C451; c.anim = "FLASH"; c.snd = "alert"; c.pitch = 1.2f; c.prio = NotifyQueue.IMPORTANT;
                break;
            case "MONEY":
                c.group = "BANKING"; c.label = "Bani"; c.icon = "wallet"; c.color = 0xF5C451; c.anim = "RISE"; c.snd = "money"; c.pitch = 1f;
                break;
            case "PAYDAY":
                c.group = "BANKING"; c.label = "Salariu"; c.icon = "bank"; c.color = 0x4FCB7A; c.anim = "RISE"; c.snd = "payday"; c.ms = 6200;
                break;
            case "JOB":
                c.group = "JOBS"; c.label = "Job"; c.icon = "briefcase"; c.color = 0xA78BFA; c.snd = "notify"; c.pitch = 1.1f;
                break;
            case "NEWS":
                c.group = "ANNOUNCE"; c.label = "Știri importante"; c.icon = "news"; c.color = 0x5BA8FF; c.pos = "TOP"; c.anim = "DROP"; c.prio = NotifyQueue.IMPORTANT; c.ms = 8000;
                break;
            default:
                break;
        }
        return c;
    }

    /** Categoria pentru un tip vechi (INFO/OK/WARN/BAD/MONEY/JOB/NEWS/PAYDAY). */
    public static Cat legacy(String type) {
        if (type == null) return get("INFO");
        switch (type) {
            case "OK": return get("SUCCESS");
            case "BAD": return get("ERROR");
            case "WARN": return get("WARNING");
            default: return get(type);
        }
    }

    public static List<Cat> inGroup(String group) {
        List<Cat> out = new ArrayList<>();
        for (Cat c : CATS.values()) if (c.group.equals(group)) out.add(c);
        return out;
    }
}
