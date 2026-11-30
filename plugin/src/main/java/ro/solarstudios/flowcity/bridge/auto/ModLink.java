package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;

/**
 * Apel sincron plugin -> mod: pluginul ruleaza "fccars auto &lt;sub&gt; &lt;tx&gt; ..." din consola; modul raspunde chiar in timpul comenzii, cu
 * "fcauto rep &lt;tx&gt; &lt;base64 json&gt;" (acelasi proces si acelasi thread, deci raspunsul e gata cand comanda se intoarce).
 * Daca modul lipseste sau nu raspunde, call() intoarce null.
 */
public final class ModLink {
    private static final Map<Integer, JsonObject> RESULTS = new HashMap<>();
    private static int tx = 1000;

    private ModLink() {}

    public static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    /** Apelat de comanda /fcauto rep. */
    public static void deliver(int id, String b64Json) {
        try {
            String json = new String(Base64.getUrlDecoder().decode(b64Json), StandardCharsets.UTF_8);
            RESULTS.put(id, new JsonParser().parse(json).getAsJsonObject());
        } catch (RuntimeException ex) {
            // raspuns corupt: ignoram
        }
    }

    public static JsonObject call(String sub, String args) {
        return callRoot("auto", sub, args);
    }

    /** Ca {@link #call(String, String)}, dar pe alta ramura a comenzii fccars (ex. "kit"); raspunsul vine tot prin "fcauto rep". */
    public static JsonObject callRoot(String root, String sub, JsonObject spec) {
        return callRoot(root, sub, spec == null ? "" : b64(spec.toString()));
    }

    public static JsonObject callRoot(String root, String sub, String args) {
        int id = ++tx;
        RESULTS.remove(id);
        String cmd = "fccars " + root + " " + sub + " " + id + (args == null || args.isEmpty() ? "" : " " + args);
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        } catch (RuntimeException ex) {
            return null;
        }
        return RESULTS.remove(id);
    }

    public static JsonObject call(String sub, JsonObject spec) {
        return call(sub, spec == null ? "" : b64(spec.toString()));
    }

    public static boolean ok(JsonObject o) {
        return o != null && o.has("ok") && o.get("ok").isJsonPrimitive() && o.get("ok").getAsBoolean();
    }
}
