package ro.solarstudios.flowcity.fpay;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "fpay": primeste starea/rezultatele de la server. Clientul nu calculeaza si nu schimba bani. */
public final class FlowPayClient extends JsonClientModule {
    private static FlowPayClient instance;
    static JsonObject state = new JsonObject();
    static JsonObject lastResult;
    static JsonObject lookup;
    static JsonObject qr;
    static JsonObject qrInfo;
    static JsonObject txList;
    static JsonObject stats;
    static JsonObject history;
    static JsonObject admSearch;
    static JsonObject admView;
    static JsonObject admReport;
    static JsonObject admOps;

    private FlowPayClient() {
        on("state", d -> Minecraft.getInstance().execute(() -> {
            state = d;
            if (Minecraft.getInstance().screen instanceof FlowPayScreen) ((FlowPayScreen) Minecraft.getInstance().screen).onState();
        }));
        on("res", d -> Minecraft.getInstance().execute(() -> {
            lastResult = d;
            if (Minecraft.getInstance().screen instanceof FlowPayScreen) ((FlowPayScreen) Minecraft.getInstance().screen).onResult(d);
        }));
        on("lookup", d -> Minecraft.getInstance().execute(() -> lookup = d));
        on("qr", d -> Minecraft.getInstance().execute(() -> qr = d));
        on("qr.info", d -> Minecraft.getInstance().execute(() -> qrInfo = d));
        on("tx.list", d -> Minecraft.getInstance().execute(() -> txList = d));
        on("stats", d -> Minecraft.getInstance().execute(() -> stats = d));
        on("history", d -> Minecraft.getInstance().execute(() -> history = d));
        on("adm.search", d -> Minecraft.getInstance().execute(() -> admSearch = d));
        on("adm.view", d -> Minecraft.getInstance().execute(() -> admView = d));
        on("adm.report", d -> Minecraft.getInstance().execute(() -> admReport = d));
        on("adm.ops", d -> Minecraft.getInstance().execute(() -> admOps = d));
    }

    @Override
    public String id() {
        return "fpay";
    }

    public static void register() {
        instance = new FlowPayClient();
        ClientModules.register(instance);
    }

    static void call(String action, JsonObject o) {
        if (instance != null) instance.send(action, o == null ? new JsonObject() : o);
    }

    /** Deschide aplicatia (din telefon sau din notificare). */
    public static void open() {
        call("open", null);
        Minecraft.getInstance().setScreen(new FlowPayScreen());
    }

    static String jstr(JsonObject o, String k, String d) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : d;
    }

    static double jnum(JsonObject o, String k, double d) {
        try {
            return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : d;
        } catch (NumberFormatException e) {
            return d;
        }
    }

    static boolean jbool(JsonObject o, String k, boolean d) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsBoolean() : d;
    }
}
