package ro.solarstudios.flowcity.tablet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraftforge.fml.loading.FMLPaths;

/** Setarile FlowPad pe acest calculator (config/flowcity-flowpad.json): fundal, luminozitate, aranjarea iconitelor, notite. */
public final class FlowPadPrefs {
    private FlowPadPrefs() {}

    public static int wall;
    public static float brightness = 1f;
    public static boolean bigIcons;
    public static boolean widgets = true;
    public static final List<String> order = new ArrayList<>();
    public static final List<String> dock = new ArrayList<>();
    public static final List<String> notes = new ArrayList<>();
    public static final Map<String, String> days = new LinkedHashMap<>();
    private static boolean loaded;
    private static boolean dirty;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("flowcity-flowpad.json");
    }

    public static void load() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (!Files.exists(f)) return;
        try {
            JsonObject o = new com.google.gson.JsonParser().parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("wall")) wall = Math.max(0, Math.min(5, o.get("wall").getAsInt()));
            if (o.has("brightness")) brightness = Math.max(0.35f, Math.min(1f, o.get("brightness").getAsFloat()));
            if (o.has("bigIcons")) bigIcons = o.get("bigIcons").getAsBoolean();
            if (o.has("widgets")) widgets = o.get("widgets").getAsBoolean();
            fill(o, "order", order);
            fill(o, "dock", dock);
            fill(o, "notes", notes);
            if (o.has("days") && o.get("days").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("days").entrySet()) days.put(e.getKey(), e.getValue().getAsString());
            }
        } catch (RuntimeException | IOException ignored) {
            // fisier stricat: folosim valorile implicite
        }
    }

    private static void fill(JsonObject o, String key, List<String> out) {
        out.clear();
        if (!o.has(key) || !o.get(key).isJsonArray()) return;
        for (JsonElement e : o.getAsJsonArray(key)) out.add(e.getAsString());
    }

    public static void touch() {
        dirty = true;
    }

    public static void save() {
        if (!dirty) return;
        dirty = false;
        JsonObject o = new JsonObject();
        o.addProperty("wall", wall);
        o.addProperty("brightness", brightness);
        o.addProperty("bigIcons", bigIcons);
        o.addProperty("widgets", widgets);
        o.add("order", arr(order));
        o.add("dock", arr(dock));
        o.add("notes", arr(notes));
        JsonObject d = new JsonObject();
        for (Map.Entry<String, String> e : days.entrySet()) if (!e.getValue().isEmpty()) d.addProperty(e.getKey(), e.getValue());
        o.add("days", d);
        try {
            Gson g = new GsonBuilder().setPrettyPrinting().create();
            Files.write(file(), g.toJson(o).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // nu blocam jocul daca nu se poate scrie
        }
    }

    private static JsonArray arr(List<String> l) {
        JsonArray a = new JsonArray();
        for (String s : l) a.add(s);
        return a;
    }
}
