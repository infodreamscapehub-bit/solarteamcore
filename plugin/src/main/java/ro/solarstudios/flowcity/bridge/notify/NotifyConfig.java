package ro.solarstudios.flowcity.bridge.notify;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Configurarea notificarilor pe categorii (modificata din FAdmin > Notificari, salvata in notify-config.json):
 * activ/oprit, pozitie, prioritate, durata, sunet si volum. Pune doar DIFERENTELE fata de {@link NotifyCategory}.
 */
public final class NotifyConfig {
    public static final List<String> SOUNDS = Arrays.asList("notify", "message", "money", "alert", "payday", "ring", "none");

    /** Valorile efective ale unei categorii (implicit + suprascrieri). */
    public static final class Eff {
        public final NotifyCategory cat;
        public boolean enabled = true;
        public NotifyCategory.Pos pos;
        public NotifyCategory.Prio prio;
        public int durMs;
        public String sound;
        public float vol = 1f;

        Eff(NotifyCategory c) {
            this.cat = c;
            this.pos = c.pos;
            this.prio = c.prio;
            this.durMs = c.durMs;
            this.sound = c.sound;
        }
    }

    private final Map<NotifyCategory, Eff> eff = new EnumMap<>(NotifyCategory.class);
    public double ratePerSecond = 4;
    public double rateBurst = 8;
    public long groupWindowMs = 4000;

    public NotifyConfig() {
        for (NotifyCategory c : NotifyCategory.values()) eff.put(c, new Eff(c));
    }

    public Eff get(NotifyCategory c) {
        return eff.get(c);
    }

    /** Modifica un camp; intoarce null la succes sau mesajul de eroare. Categoriile obligatorii nu pot fi dezactivate sau coborate. */
    public String set(NotifyCategory c, String field, String value) {
        Eff e = eff.get(c);
        if (e == null || field == null || value == null) return "Cerere invalida.";
        try {
            switch (field) {
                case "enabled": {
                    boolean on = value.equalsIgnoreCase("true") || value.equals("1");
                    if (!on && c.mandatory()) return "Alerta obligatorie nu poate fi dezactivata.";
                    e.enabled = on;
                    return null;
                }
                case "pos": {
                    NotifyCategory.Pos p = NotifyCategory.Pos.valueOf(value.toUpperCase(Locale.ROOT));
                    e.pos = p;
                    return null;
                }
                case "prio": {
                    NotifyCategory.Prio p = NotifyCategory.Prio.valueOf(value.toUpperCase(Locale.ROOT));
                    if (c.mandatory() && !p.atLeast(NotifyCategory.Prio.CRITICAL)) return "Alerta obligatorie ramane CRITICAL.";
                    e.prio = p;
                    return null;
                }
                case "ms": {
                    int ms = Integer.parseInt(value.trim());
                    e.durMs = Math.max(1500, Math.min(30000, ms));
                    return null;
                }
                case "sound": {
                    String s = value.toLowerCase(Locale.ROOT);
                    if (!SOUNDS.contains(s)) return "Sunet necunoscut.";
                    e.sound = s;
                    return null;
                }
                case "vol": {
                    float v = Float.parseFloat(value.trim());
                    e.vol = Math.max(0f, Math.min(1f, v));
                    return null;
                }
                default:
                    return "Camp necunoscut.";
            }
        } catch (IllegalArgumentException ex) {
            return "Valoare invalida.";
        }
    }

    public void reset(NotifyCategory c) {
        eff.put(c, new Eff(c));
    }

    // ------------------------------------------------------------------ JSON

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public String toJson() {
        JsonObject root = new JsonObject();
        JsonObject cats = new JsonObject();
        for (NotifyCategory c : NotifyCategory.values()) {
            Eff e = eff.get(c);
            JsonObject d = new JsonObject();
            if (!e.enabled) d.addProperty("enabled", false);
            if (e.pos != c.pos) d.addProperty("pos", e.pos.name());
            if (e.prio != c.prio) d.addProperty("prio", e.prio.name());
            if (e.durMs != c.durMs) d.addProperty("ms", e.durMs);
            if (!e.sound.equals(c.sound)) d.addProperty("sound", e.sound);
            if (e.vol != 1f) d.addProperty("vol", e.vol);
            if (d.size() > 0) cats.add(c.name(), d);
        }
        root.add("categories", cats);
        JsonObject rate = new JsonObject();
        rate.addProperty("perSecond", ratePerSecond);
        rate.addProperty("burst", rateBurst);
        rate.addProperty("groupWindowMs", groupWindowMs);
        root.add("limits", rate);
        return GSON.toJson(root);
    }

    public static NotifyConfig fromJson(String json) {
        NotifyConfig cfg = new NotifyConfig();
        if (json == null || json.trim().isEmpty()) return cfg;
        try {
            JsonElement el = new JsonParser().parse(json);
            if (!el.isJsonObject()) return cfg;
            JsonObject root = el.getAsJsonObject();
            if (root.has("categories") && root.get("categories").isJsonObject()) {
                for (Map.Entry<String, JsonElement> en : root.getAsJsonObject("categories").entrySet()) {
                    NotifyCategory c = NotifyCategory.parse(en.getKey());
                    if (c == null || !en.getValue().isJsonObject()) continue;
                    for (Map.Entry<String, JsonElement> f : en.getValue().getAsJsonObject().entrySet()) {
                        if (f.getValue().isJsonPrimitive()) cfg.set(c, f.getKey(), f.getValue().getAsString());
                    }
                }
            }
            if (root.has("limits") && root.get("limits").isJsonObject()) {
                JsonObject l = root.getAsJsonObject("limits");
                if (l.has("perSecond")) cfg.ratePerSecond = Math.max(0.5, Math.min(50, l.get("perSecond").getAsDouble()));
                if (l.has("burst")) cfg.rateBurst = Math.max(1, Math.min(100, l.get("burst").getAsDouble()));
                if (l.has("groupWindowMs")) cfg.groupWindowMs = Math.max(500, Math.min(30000, l.get("groupWindowMs").getAsLong()));
            }
        } catch (RuntimeException e) {
            return new NotifyConfig();
        }
        return cfg;
    }
}
