package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;

/** Configuratia unui vehicul (culoare, roti, motor, cosmetice, numar). -1 / gol = neschimbat fata de starea curenta. */
public final class VehCfg {
    public int color = -1;
    public int rim = -1;
    /** treapta motorului: iron, gold, diamond, netherite. */
    public String engine = "";
    /** id-ul tipului de roti: standard, sports, off_road. */
    public String wheels = "";
    /** slot -> model ("" = fara). */
    public final Map<String, String> cosm = new LinkedHashMap<>();
    public String plate = "";

    public static VehCfg from(JsonObject o) {
        VehCfg c = new VehCfg();
        if (o == null) return c;
        if (o.has("color")) c.color = o.get("color").getAsInt() & 0xFFFFFF;
        if (o.has("rim") && o.get("rim").getAsInt() >= 0) c.rim = o.get("rim").getAsInt() & 0xFFFFFF;
        if (o.has("engine")) c.engine = clean(o.get("engine").getAsString());
        if (o.has("wheels")) c.wheels = clean(o.get("wheels").getAsString());
        if (o.has("plate")) c.plate = AutoRules.normPlate(o.get("plate").getAsString());
        if (o.has("cosm") && o.get("cosm").isJsonObject()) {
            for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("cosm").entrySet()) {
                if (e.getValue().isJsonPrimitive() && c.cosm.size() < 24) c.cosm.put(clean(e.getKey()), clean(e.getValue().getAsString()));
            }
        }
        return c;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        if (color >= 0) o.addProperty("color", color);
        if (rim >= 0) o.addProperty("rim", rim);
        if (!engine.isEmpty()) o.addProperty("engine", engine);
        if (!wheels.isEmpty()) o.addProperty("wheels", wheels);
        if (!plate.isEmpty()) o.addProperty("plate", plate);
        JsonObject cs = new JsonObject();
        for (Map.Entry<String, String> e : cosm.entrySet()) cs.addProperty(e.getKey(), e.getValue());
        o.add("cosm", cs);
        return o;
    }

    /** Doar caractere sigure (id-uri de registru): nimic altceva nu ajunge in comenzi. */
    public static String clean(String s) {
        return s != null && s.matches("[a-z0-9_:/.\\-]{0,96}") ? s : "";
    }
}
