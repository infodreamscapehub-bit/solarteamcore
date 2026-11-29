package ro.solarstudios.flowcity.bridge.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Preferintele unui jucator (salvate per UUID): marime, durata, volum, grupuri dezactivate, pozitia laterala, animatii.
 * Alertele critice obligatorii nu pot fi dezactivate niciodata, nici de jucator, nici printr-un mesaj falsificat.
 */
public final class NotifyPrefs {
    public float scale = 1f;      // 0.8 .. 1.4
    public float dur = 1f;        // 0.5 .. 2.0
    public float vol = 1f;        // 0 .. 1
    public boolean sound = true;
    public boolean anim = true;
    public boolean compact = false;
    public final Set<NotifyCategory.Group> off = EnumSet.noneOf(NotifyCategory.Group.class);
    public final Map<NotifyCategory.Group, Float> groupVol = new EnumMap<>(NotifyCategory.Group.class);
    /** Doar RIGHT <-> LEFT pentru categoriile care implicit sunt pe lateral. */
    public final Map<NotifyCategory.Group, NotifyCategory.Pos> side = new EnumMap<>(NotifyCategory.Group.class);

    private static float clamp(double v, double lo, double hi) {
        return (float) Math.max(lo, Math.min(hi, v));
    }

    public static NotifyPrefs fromJson(JsonObject o) {
        NotifyPrefs p = new NotifyPrefs();
        if (o == null) return p;
        try {
            if (o.has("scale")) p.scale = clamp(o.get("scale").getAsDouble(), 0.8, 1.4);
            if (o.has("dur")) p.dur = clamp(o.get("dur").getAsDouble(), 0.5, 2.0);
            if (o.has("vol")) p.vol = clamp(o.get("vol").getAsDouble(), 0, 1);
            if (o.has("sound")) p.sound = o.get("sound").getAsBoolean();
            if (o.has("anim")) p.anim = o.get("anim").getAsBoolean();
            if (o.has("compact")) p.compact = o.get("compact").getAsBoolean();
            if (o.has("off") && o.get("off").isJsonArray()) {
                for (JsonElement e : o.getAsJsonArray("off")) {
                    try {
                        p.off.add(NotifyCategory.Group.valueOf(e.getAsString().toUpperCase(Locale.ROOT)));
                    } catch (IllegalArgumentException ignored) {
                        // grup necunoscut
                    }
                }
            }
            if (o.has("groupVol") && o.get("groupVol").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("groupVol").entrySet()) {
                    try {
                        p.groupVol.put(NotifyCategory.Group.valueOf(e.getKey().toUpperCase(Locale.ROOT)), clamp(e.getValue().getAsDouble(), 0, 1));
                    } catch (IllegalArgumentException ignored) {
                        // grup necunoscut
                    }
                }
            }
            if (o.has("side") && o.get("side").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("side").entrySet()) {
                    try {
                        NotifyCategory.Pos pos = NotifyCategory.Pos.valueOf(e.getValue().getAsString().toUpperCase(Locale.ROOT));
                        if (pos == NotifyCategory.Pos.LEFT || pos == NotifyCategory.Pos.RIGHT) {
                            p.side.put(NotifyCategory.Group.valueOf(e.getKey().toUpperCase(Locale.ROOT)), pos);
                        }
                    } catch (IllegalArgumentException ignored) {
                        // valoare necunoscuta
                    }
                }
            }
        } catch (RuntimeException e) {
            return new NotifyPrefs();
        }
        return p;
    }

    public static NotifyPrefs fromJson(String json) {
        if (json == null || json.isEmpty()) return new NotifyPrefs();
        try {
            JsonElement e = new JsonParser().parse(json);
            return fromJson(e.isJsonObject() ? e.getAsJsonObject() : null);
        } catch (RuntimeException ex) {
            return new NotifyPrefs();
        }
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("scale", scale);
        o.addProperty("dur", dur);
        o.addProperty("vol", vol);
        o.addProperty("sound", sound);
        o.addProperty("anim", anim);
        o.addProperty("compact", compact);
        JsonArray a = new JsonArray();
        for (NotifyCategory.Group g : off) a.add(g.name());
        o.add("off", a);
        JsonObject gv = new JsonObject();
        for (Map.Entry<NotifyCategory.Group, Float> e : groupVol.entrySet()) gv.addProperty(e.getKey().name(), e.getValue());
        o.add("groupVol", gv);
        JsonObject sd = new JsonObject();
        for (Map.Entry<NotifyCategory.Group, NotifyCategory.Pos> e : side.entrySet()) sd.addProperty(e.getKey().name(), e.getValue().name());
        o.add("side", sd);
        return o;
    }

    /** Jucatorul vrea sa primeasca aceasta categorie (cele obligatorii/critice trec intotdeauna). */
    public boolean wants(NotifyConfig.Eff e) {
        if (e.cat.mandatory() || e.prio == NotifyCategory.Prio.CRITICAL) return true;
        return !off.contains(e.cat.group);
    }
}
