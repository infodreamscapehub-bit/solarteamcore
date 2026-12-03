package ro.solarstudios.flowcity.rp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Text plutitor RP (/me /do /try /ame /ado): primeste de la server mesajele si configul de stil si le tine in memorie;
 * desenarea 3D deasupra capului o face {@link RpRender} (doar pe 1.20.1). Nu exista entitati: totul e desenat pe client
 * cat timp mesajul e activ. Serverul decide cine primeste mesajul (raza) si cat dureaza.
 */
public final class RpClient extends JsonClientModule {
    /** Un mesaj activ deasupra unui jucator. */
    public static final class Bubble {
        public String kind = "me";
        public String[] lines = new String[0];
        public String result = "";
        public boolean ok = true;
        public long born;
        public long ms;
        public int radius = 25;
        /** Offset animat (in pixeli de text) fata de pozitia de baza, pentru stivuire fluida. */
        public float off;
        public long lastFrame;
    }

    /** Stilul unui tip de mesaj. */
    public static final class Kind {
        public int color = 0xFFFFFF;
        public String icon = "";
        public boolean italic;
    }

    public static volatile boolean enabled = true;
    public static volatile float scale = 1f;
    public static volatile float height = 0.75f;
    public static volatile int fadeIn = 220;
    public static volatile int fadeOut = 450;
    public static volatile int bgAlpha = 96;
    public static volatile int stack = 3;
    public static final Map<String, Kind> KINDS = new HashMap<>();
    /** Mesajele active pe jucator; accesate doar de thread-ul principal al clientului (handler + randare). */
    public static final Map<UUID, List<Bubble>> BUBBLES = new HashMap<>();

    private static RpClient instance;

    private RpClient() {
        on("cfg", RpClient::applyCfg);
        on("bubble", RpClient::addBubble);
        on("clear", d -> {
            UUID u = uuid(str(d, "u", ""));
            if (u != null) BUBBLES.remove(u);
        });
    }

    @Override
    public String id() {
        return "rp";
    }

    @Override
    public void onLogout() {
        BUBBLES.clear();
    }

    public static void register() {
        instance = new RpClient();
        ClientModules.register(instance);
        RpRender.install();
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int hex(String h, int def) {
        try {
            String s = h.startsWith("#") ? h.substring(1) : h;
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return def;
        }
    }

    private static void applyCfg(JsonObject d) {
        enabled = bool(d, "enabled", true);
        scale = (float) Math.max(0.4, Math.min(3.0, num(d, "scale", 1.0)));
        height = (float) Math.max(0.0, Math.min(3.0, num(d, "height", 0.75)));
        fadeIn = (int) Math.max(0, num(d, "fadeIn", 220));
        fadeOut = (int) Math.max(0, num(d, "fadeOut", 450));
        bgAlpha = (int) Math.max(0, Math.min(255, num(d, "bg", 96)));
        stack = (int) Math.max(1, Math.min(6, num(d, "stack", 3)));
        KINDS.clear();
        if (d.has("kinds") && d.get("kinds").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : d.getAsJsonObject("kinds").entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                Kind k = new Kind();
                k.color = hex(str(o, "c", "#FFFFFF"), 0xFFFFFF);
                k.icon = str(o, "i", "");
                k.italic = bool(o, "it", false);
                KINDS.put(e.getKey(), k);
            }
        }
    }

    private static void addBubble(JsonObject d) {
        if (!enabled) return;
        UUID u = uuid(str(d, "u", ""));
        if (u == null || !d.has("l") || !d.get("l").isJsonArray()) return;
        Bubble b = new Bubble();
        b.kind = str(d, "k", "me");
        JsonArray arr = d.getAsJsonArray("l");
        List<String> lines = new ArrayList<>();
        for (JsonElement e : arr) {
            String s = e.getAsString();
            if (!s.isEmpty() && lines.size() < 8) lines.add(s);
        }
        b.lines = lines.toArray(new String[0]);
        b.result = str(d, "rl", "");
        b.ok = bool(d, "ok", true);
        b.ms = (long) Math.max(500, Math.min(30000, num(d, "ms", 4000)));
        b.radius = (int) Math.max(1, Math.min(64, num(d, "r", 25)));
        b.born = System.currentTimeMillis();
        b.lastFrame = b.born;
        if (b.lines.length == 0 && b.result.isEmpty()) return;
        List<Bubble> list = BUBBLES.computeIfAbsent(u, k -> new ArrayList<>());
        // mesajul nou intra jos; vechiul e impins in sus de randare (offset animat)
        b.off = -14f;
        list.add(b);
        while (list.size() > stack) list.remove(0);
    }
}
