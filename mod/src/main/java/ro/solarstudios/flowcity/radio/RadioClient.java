package ro.solarstudios.flowcity.radio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "radio": ecranul de statii personale + HUD-ul statiei. Serverul: RadioStationsModule din FlowCityBridge. */
public final class RadioClient extends JsonClientModule {
    private static RadioClient instance;
    private static KeyMapping key;
    private static KeyMapping keyNext;
    private static KeyMapping keyPrev;
    /** Cine poarta statie: uuid -> biti (1 = poarta, 2 = pornita, 4 = vorbeste). Vine de la server (actiunea "carry"). */
    static final Map<UUID, Integer> carry = new ConcurrentHashMap<UUID, Integer>();
    static volatile boolean carryRender = true;
    static volatile boolean carryIndicator = true;
    static volatile double carryDist = 48;
    /** Ultima stare primita de la server (statii, invitatii, statia activa). */
    static JsonObject state = new JsonObject();
    static long stateAt;

    private RadioClient() {
        on("open", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof RadioDeviceScreen)) mc.setScreen(new RadioDeviceScreen());
        });
        on("state", d -> {
            state = d;
            stateAt = System.currentTimeMillis();
        });
        on("talk", d -> {
            if (!state.has("active") || !state.get("active").isJsonObject()) return;
            JsonObject a = state.getAsJsonObject("active");
            if (JsonClientModule.num(a, "id", -1) == JsonClientModule.num(d, "station", -2) && d.has("talking")) a.add("talking", d.get("talking"));
        });
        on("carry", d -> {
            carry.clear();
            if (d.has("list") && d.get("list").isJsonArray()) {
                for (JsonElement el : (JsonArray) d.get("list")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject o = el.getAsJsonObject();
                    try {
                        carry.put(UUID.fromString(str(o, "u", "")), integer(o, "f", 0));
                    } catch (IllegalArgumentException ex) {
                        // uuid invalid: ignoram intrarea
                    }
                }
            }
            carryRender = bool(d, "render", true);
            carryIndicator = bool(d, "indicator", true);
            carryDist = Math.max(8, Math.min(128, num(d, "distance", 48)));
        });
        on("result", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof RadioScreen) ((RadioScreen) mc.screen).result(bool(d, "ok", false), str(d, "text", ""));
            else if (mc.screen instanceof RadioDeviceScreen) ((RadioDeviceScreen) mc.screen).result(bool(d, "ok", false), str(d, "text", ""));
        });
    }

    @Override
    public String id() {
        return "radio";
    }

    @Override
    public void onLogout() {
        state = new JsonObject();
        stateAt = 0;
        carry.clear();
    }

    /** Deschide statia ca aparat (folosit si de tableta). */
    public static void openDevice() {
        act("refresh");
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof RadioDeviceScreen)) mc.setScreen(new RadioDeviceScreen());
    }

    public static void register() {
        instance = new RadioClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new RadioHud.Events());
        MinecraftForge.EVENT_BUS.register(new KeyEvents());
        MinecraftForge.EVENT_BUS.register(new StationBody.BodyEvents());
        MinecraftForge.EVENT_BUS.register(new ScrollEvents());
    }

    public static void registerKeys(RegisterKeyMappingsEvent e) {
        key = new KeyMapping("key.flowcity.radio", GLFW.GLFW_KEY_SEMICOLON, "key.categories.flowcity");
        e.register(key);
        keyNext = new KeyMapping("key.flowcity.radio_next", GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.flowcity");
        keyPrev = new KeyMapping("key.flowcity.radio_prev", GLFW.GLFW_KEY_LEFT_BRACKET, "key.categories.flowcity");
        e.register(keyNext);
        e.register(keyPrev);
    }

    /** Bit 2 din flagul propriu = statia purtata e pornita. */
    static boolean ownOn() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        Integer f = carry.get(mc.player.getUUID());
        return f != null && (f & 1) != 0 && (f & 2) != 0;
    }

    static boolean ownTalking() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        Integer f = carry.get(mc.player.getUUID());
        return f != null && (f & 4) != 0;
    }

    /** Cere serverului statia urmatoare/anterioara; serverul valideaza (serie, drepturi, statie existenta). */
    static void cycle(int dir) {
        JsonObject o = new JsonObject();
        o.addProperty("dir", dir);
        act("cycle", o);
        FlowSounds.play("notify", 0.22f, dir > 0 ? 1.8f : 1.5f);
    }

    static void act(String action, JsonObject o) {
        if (instance != null) instance.send(action, o);
    }

    static void act(String action) {
        act(action, new JsonObject());
    }

    public static final class KeyEvents {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || key == null) return;
            Minecraft mc = Minecraft.getInstance();
            while (keyNext != null && keyNext.consumeClick()) {
                if (mc.player != null && mc.screen == null && ownOn()) cycle(1);
            }
            while (keyPrev != null && keyPrev.consumeClick()) {
                if (mc.player != null && mc.screen == null && ownOn()) cycle(-1);
            }
            while (key.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    act("refresh");
                    mc.setScreen(new RadioDeviceScreen());
                }
            }
        }
    }

    /** SHIFT + rotita schimba statia (doar cu statia pornita, fara ecran deschis); fara SHIFT hotbar-ul merge normal. */
    public static final class ScrollEvents {
        @SubscribeEvent
        public void onScroll(InputEvent.MouseScrollingEvent e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || !mc.player.isShiftKeyDown() || !ownOn()) return;
            double d = e.getScrollDelta();
            if (d == 0) return;
            e.setCanceled(true);
            cycle(d > 0 ? -1 : 1);
        }
    }
}
