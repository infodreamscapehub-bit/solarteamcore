package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ce poate REALMENTE modifica modul de vehicule pe un anumit vehicul (raportat de mod, citit din proprietatile lui reale).
 * Pluginul nu inventeaza nimic: optiunea care nu apare aici nu exista in interfata si e respinsa de server.
 */
public final class VehCaps {
    public String type = "";
    public String family = "land";
    public boolean canPaint;
    public boolean canWheels;
    public boolean hasEngine;
    public String engineFamily = "";
    public double power;
    public double energy;
    public double health;
    public int seats;
    public int wheelCount;
    /** culoarea implicita a vehiculului nou. */
    public int color = 0xFFFFFF;
    public final List<String> tiers = new ArrayList<>();
    public final Map<String, Double> tierPower = new LinkedHashMap<>();
    public final Map<String, Double> tierSpeed = new LinkedHashMap<>();
    public final List<String> wheelTypes = new ArrayList<>();
    public final Map<String, double[]> wheelStats = new LinkedHashMap<>();
    /** slot cosmetic -> modelele disponibile pe acest vehicul. */
    public final Map<String, List<String>> cosmetics = new LinkedHashMap<>();

    public static VehCaps from(JsonObject o) {
        VehCaps c = new VehCaps();
        if (o == null) return c;
        c.type = str(o, "type");
        c.family = o.has("family") ? str(o, "family") : "land";
        c.canPaint = bool(o, "canPaint");
        c.canWheels = bool(o, "canWheels");
        c.hasEngine = bool(o, "hasEngine");
        c.engineFamily = str(o, "engineFamily");
        c.power = num(o, "power");
        c.energy = num(o, "energy");
        c.health = num(o, "health");
        c.seats = (int) num(o, "seats");
        c.wheelCount = (int) num(o, "wheelCount");
        if (o.has("color")) c.color = (int) num(o, "color") & 0xFFFFFF;
        if (o.has("tiers") && o.get("tiers").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("tiers")) {
                if (!e.isJsonObject()) continue;
                JsonObject t = e.getAsJsonObject();
                String n = str(t, "name");
                c.tiers.add(n);
                c.tierPower.put(n, num(t, "power"));
                c.tierSpeed.put(n, num(t, "addSpeed"));
            }
        }
        if (o.has("wheelTypes") && o.get("wheelTypes").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("wheelTypes")) {
                if (!e.isJsonObject()) continue;
                JsonObject t = e.getAsJsonObject();
                String n = str(t, "id");
                c.wheelTypes.add(n);
                c.wheelStats.put(n, new double[] {num(t, "road"), num(t, "dirt"), num(t, "snow"), num(t, "base"), num(t, "slide")});
            }
        }
        if (o.has("cosmetics") && o.get("cosmetics").isJsonObject()) {
            for (Map.Entry<String, JsonElement> en : o.getAsJsonObject("cosmetics").entrySet()) {
                List<String> models = new ArrayList<>();
                if (en.getValue().isJsonArray()) for (JsonElement m : (JsonArray) en.getValue()) models.add(m.getAsString());
                c.cosmetics.put(en.getKey(), models);
            }
        }
        return c;
    }

    public boolean supportsEngineUpgrade() {
        return hasEngine && !engineFamily.isEmpty() && tiers.size() > 1;
    }

    public boolean supportsWheels() {
        return canWheels && wheelTypes.size() > 1;
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static boolean bool(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
    }

    private static double num(JsonObject o, String k) {
        try {
            return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
