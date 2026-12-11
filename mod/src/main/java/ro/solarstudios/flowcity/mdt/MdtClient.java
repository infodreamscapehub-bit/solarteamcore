package ro.solarstudios.flowcity.mdt;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;
import ro.solarstudios.flowcity.notify.NotifyToasts;

/** Modulul client "mdt": terminalul de politie. Datele vin ca JSON de la server si sunt tinute in {@link MdtState}. */
public final class MdtClient extends JsonClientModule {
    private static MdtClient instance;
    /** Trecem din FlowMDT in setarile avansate: nu inchidem sesiunea MDT pe server. */
    public static boolean advancedOpening;
    private static KeyMapping bk1;
    private static KeyMapping bk2;
    private static KeyMapping bk3;
    private static KeyMapping panic;

    private MdtClient() {
        on("state", d -> {
            MdtState.state = d;
            MdtState.officer = true;
            Minecraft mc = Minecraft.getInstance();
            if (bool(d, "open", false)) {
                ro.solarstudios.flowcity.mdt.flow.ClientDatabase.clear();
                MdtState.citizen = null;
                MdtState.found = new JsonArray();
            }
            refreshFlow();
            if (bool(d, "open", false) && !(mc.screen instanceof ro.solarstudios.flowcity.mdt.flow.MdtScreen)) {
                mc.setScreen(new ro.solarstudios.flowcity.mdt.flow.MdtScreen());
            }
        });
        on("citizen", d -> {
            MdtState.citizen = d;
            refreshFlow();
        });
        on("found", d -> {
            MdtState.found = d.has("items") && d.get("items").isJsonArray() ? d.getAsJsonArray("items") : new JsonArray();
            MdtState.foundQuery = str(d, "q", "");
            refreshFlow();
        });
        on("plate", d -> MdtState.plate = d);
        on("alert", d -> {
            int code = integer(d, "code", 1);
            String what = code == 99 ? "PANICA COD 99" : code == 1 ? "Backup urgent" : code == 2 ? "Backup transport" : "Backup urmarire";
            NotifyToasts.add("BAD", what, str(d, "name", "?") + " cere ajutor.");
            FlowSounds.play("notify", 0.9F);
            MdtState.lastAlertName = str(d, "name", "");
            MdtState.lastAlertX = num(d, "x", 0);
            MdtState.lastAlertZ = num(d, "z", 0);
            // ca in MDT-ul original: semnalul apare ca punct pe harta / GPS
            String id = str(d, "id", str(d, "name", "?"));
            int wid = markId(id);
            String label = code == 99 ? "\u00a7c\u00a7l[PANICA COD 99] " : "\u00a7e\u00a7l[BK " + code + "] ";
            ro.solarstudios.flowcity.maps.client.ClientAccess.setExtraWaypoint(wid,
                new ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket.WaypointEntry(wid, label + str(d, "name", "?"),
                    num(d, "x", 0), num(d, "y", mc().player != null ? mc().player.getY() : 64), num(d, "z", 0), 2));
            MARKS.put(wid, System.currentTimeMillis() + (long) (num(d, "ttl", 600) * 1000));
        });
        on("alert_end", d -> {
            int wid = markId(str(d, "id", ""));
            MARKS.remove(wid);
            ro.solarstudios.flowcity.maps.client.ClientAccess.setExtraWaypoint(wid, null);
        });
    }

    /** Punctele de backup / panica de pe harta: id punct -> cand expira. */
    private static final java.util.Map<Integer, Long> MARKS = new java.util.HashMap<>();

    private static int markId(String key) {
        return -100000 - Math.floorMod(key.hashCode(), 1_000_000);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void clearMarks() {
        for (Integer id : new java.util.ArrayList<>(MARKS.keySet())) ro.solarstudios.flowcity.maps.client.ClientAccess.setExtraWaypoint(id, null);
        MARKS.clear();
    }

    /** FlowMDT (interfata EGK): reconstruieste datele si redeseneaza ecranul deschis. */
    private static void refreshFlow() {
        ro.solarstudios.flowcity.mdt.flow.ClientDatabase.rebuild();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ro.solarstudios.flowcity.mdt.flow.MdtScreen) {
            ((ro.solarstudios.flowcity.mdt.flow.MdtScreen) mc.screen).refreshData();
        } else if (mc.screen instanceof ro.solarstudios.flowcity.egk.utility.primarie.client.PrimarieScreen) {
            ((ro.solarstudios.flowcity.egk.utility.primarie.client.PrimarieScreen) mc.screen).citizenDataChanged();
        }
    }

    /** Deschide MDT-ul vechi FlowCity (activitate pe saptamani, grade cu salariu/ore, cautare dupa numar). */
    public static void openAdvanced() {
        Minecraft.getInstance().setScreen(new MdtScreen());
    }

    @Override
    public String id() {
        return "mdt";
    }

    @Override
    public void onLogout() {
        MdtState.reset();
        clearMarks();
    }

    public static void register() {
        instance = new MdtClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        bk1 = new KeyMapping("key.flowcity.mdt_bk1", GLFW.GLFW_KEY_KP_1, "key.categories.flowcity");
        bk2 = new KeyMapping("key.flowcity.mdt_bk2", GLFW.GLFW_KEY_KP_2, "key.categories.flowcity");
        bk3 = new KeyMapping("key.flowcity.mdt_bk3", GLFW.GLFW_KEY_KP_3, "key.categories.flowcity");
        panic = new KeyMapping("key.flowcity.mdt_panic", GLFW.GLFW_KEY_KP_0, "key.categories.flowcity");
        event.register(bk1);
        event.register(bk2);
        event.register(bk3);
        event.register(panic);
    }

    // ------------------------------------------------------------------ apeluri catre server

    public static void requestOpen() {
        if (instance != null) instance.send("open", new JsonObject());
    }

    /** Trimite o actiune cu perechi cheie/valoare (String sau numar). */
    public static void act(String action, Object... kv) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof Number) o.addProperty((String) kv[i], (Number) v);
            else if (v instanceof Boolean) o.addProperty((String) kv[i], (Boolean) v);
            else o.addProperty((String) kv[i], String.valueOf(v));
        }
        instance.send(action, o);
    }

    // ------------------------------------------------------------------ taste rapide (backup / panica)

    public static final class Events {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            if (!MARKS.isEmpty()) {
                long now = System.currentTimeMillis();
                for (Integer id : new java.util.ArrayList<>(MARKS.keySet())) {
                    if (MARKS.get(id) < now) {
                        MARKS.remove(id);
                        ro.solarstudios.flowcity.maps.client.ClientAccess.setExtraWaypoint(id, null);
                    }
                }
            }
            if (!MdtState.officer) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            if (bk1 != null && bk1.consumeClick()) act("backup", "code", 1);
            if (bk2 != null && bk2.consumeClick()) act("backup", "code", 2);
            if (bk3 != null && bk3.consumeClick()) act("backup", "code", 3);
            if (panic != null && panic.consumeClick()) act("panic");
        }
    }
}
