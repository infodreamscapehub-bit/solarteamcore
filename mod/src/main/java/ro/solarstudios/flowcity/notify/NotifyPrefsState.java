package ro.solarstudios.flowcity.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Preferintele jucatorului pentru notificari (salvate pe server per UUID). */
public final class NotifyPrefsState {
    private NotifyPrefsState() {}

    public static float scale = 1f;
    public static float dur = 1f;
    public static float vol = 1f;
    public static boolean sound = true;
    public static boolean anim = true;
    public static boolean compact = true;
    public static final Set<String> off = new HashSet<>();
    public static final Map<String, Float> groupVol = new HashMap<>();
    public static final Map<String, String> side = new HashMap<>();

    public static void apply(JsonObject o) {
        if (o == null) return;
        scale = o.has("scale") ? o.get("scale").getAsFloat() : 1f;
        dur = o.has("dur") ? o.get("dur").getAsFloat() : 1f;
        vol = o.has("vol") ? o.get("vol").getAsFloat() : 1f;
        sound = !o.has("sound") || o.get("sound").getAsBoolean();
        anim = !o.has("anim") || o.get("anim").getAsBoolean();
        compact = !o.has("compact") || o.get("compact").getAsBoolean();
        off.clear();
        if (o.has("off") && o.get("off").isJsonArray()) for (JsonElement e : o.getAsJsonArray("off")) off.add(e.getAsString());
        groupVol.clear();
        if (o.has("groupVol") && o.get("groupVol").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("groupVol").entrySet()) groupVol.put(e.getKey(), e.getValue().getAsFloat());
        }
        side.clear();
        if (o.has("side") && o.get("side").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("side").entrySet()) side.put(e.getKey(), e.getValue().getAsString());
        }
    }

    public static JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("scale", scale);
        o.addProperty("dur", dur);
        o.addProperty("vol", vol);
        o.addProperty("sound", sound);
        o.addProperty("anim", anim);
        o.addProperty("compact", compact);
        JsonArray a = new JsonArray();
        for (String g : off) a.add(g);
        o.add("off", a);
        JsonObject gv = new JsonObject();
        for (Map.Entry<String, Float> e : groupVol.entrySet()) gv.addProperty(e.getKey(), e.getValue());
        o.add("groupVol", gv);
        JsonObject sd = new JsonObject();
        for (Map.Entry<String, String> e : side.entrySet()) sd.addProperty(e.getKey(), e.getValue());
        o.add("side", sd);
        return o;
    }

    public static void reset() {
        apply(new JsonObject());
    }

    /** Pozitia efectiva a unei categorii: cea din catalog, cu eventuala schimbare stanga/dreapta aleasa de jucator. */
    public static String positionOf(NotifyCatalog.Cat c) {
        if (c.pos.equals("RIGHT") || c.pos.equals("LEFT")) {
            String s = side.get(c.group);
            if (s != null && (s.equals("LEFT") || s.equals("RIGHT"))) return s;
        }
        return c.pos;
    }

    public static boolean wants(NotifyCatalog.Cat c) {
        if (c.mandatory || c.prio >= NotifyQueue.CRITICAL) return true;
        return !off.contains(c.group);
    }

    public static float volumeOf(NotifyCatalog.Cat c) {
        if (!sound) return c.mandatory ? Math.max(0.3f, vol) * c.vol : 0f;
        Float gv = groupVol.get(c.group);
        return vol * c.vol * (gv == null ? 1f : gv);
    }
}
