package ro.solarstudios.flowcity.medical;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "medical": tine ultima stare primita de la server si o arata in {@link MedicalScreen}. */
public final class MedicalClient extends JsonClientModule {
    private static MedicalClient instance;

    /** Ultima stare completa (perms, centre, stoc, donator, programari, apeluri...). */
    static JsonObject state = new JsonObject();
    /** Procedura de donare in curs: left &lt; 0 = nu e niciuna. */
    static int procLeft = -1;
    static int procTotal;
    static String procCenter = "";
    static String procStaff = "";
    static int procMl;
    /** Fisa unui pacient cerut de personal. */
    static JsonObject patient;

    private MedicalClient() {
        on("open", d -> {
            state = d;
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof MedicalScreen)) mc.setScreen(new MedicalScreen());
        });
        on("state", d -> state = d);
        on("patient", d -> patient = d);
        on("proc", d -> {
            procLeft = d.has("left") ? d.get("left").getAsInt() : -1;
            if (procLeft > 0 || (d.has("total") && procLeft == 0)) {
                procTotal = d.has("total") ? d.get("total").getAsInt() : procTotal;
                procCenter = d.has("center") ? d.get("center").getAsString() : procCenter;
                procStaff = d.has("staff") ? d.get("staff").getAsString() : procStaff;
                procMl = d.has("ml") ? d.get("ml").getAsInt() : procMl;
            }
            Minecraft mc = Minecraft.getInstance();
            if (procLeft > 0 && mc.player != null && !(mc.screen instanceof MedicalScreen)) {
                mc.player.displayClientMessage(Component.literal("§cDonare in curs: " + procLeft + "s (" + procCenter + ")"), true);
            }
        });
        on("msg", d -> {
            String text = d.has("text") ? d.get("text").getAsString() : "";
            boolean ok = !d.has("ok") || d.get("ok").getAsBoolean();
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof FlowScreen) ((FlowScreen) mc.screen).toast(text, !ok);
            else if (mc.player != null) mc.player.displayClientMessage(Component.literal((ok ? "§a" : "§c") + text), true);
        });
    }

    @Override
    public String id() {
        return "medical";
    }

    @Override
    public void onLogout() {
        state = new JsonObject();
        patient = null;
        procLeft = -1;
    }

    public static void register() {
        instance = new MedicalClient();
        ClientModules.register(instance);
    }

    public static void act(String action, JsonObject o) {
        if (instance != null) instance.send(action, o);
    }

    public static void act(String action) {
        act(action, new JsonObject());
    }

    /** Programarile mele (pentru Calendar). */
    public static com.google.gson.JsonArray appointments() {
        return state.has("myAppts") && state.get("myAppts").isJsonArray() ? state.getAsJsonArray("myAppts") : new com.google.gson.JsonArray();
    }

    /** Deschide direct fila URGENTA (aplicatia 112 din telefon). */
    public static void openUrgent() {
        openTab("URGENTA");
    }

    /** Deschide ecranul direct pe o fila (DONARE, PROGRAMARI, FARMACIE, URGENTA...). */
    public static void openTab(String tab) {
        MedicalScreen.startTab = tab;
        open();
    }

    /** Deschide ecranul (cere starea; serverul raspunde cu "open"). */
    public static void open() {
        act("refresh");
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof MedicalScreen)) mc.setScreen(new MedicalScreen());
    }
}
