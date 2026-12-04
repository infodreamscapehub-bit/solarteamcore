package ro.solarstudios.flowcity.gear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "tactical": doar afiseaza starea primita de la server (FAdmin > Tactical Gear). Serverul valideaza orice modificare. */
public final class TacClient extends JsonClientModule {
    private static TacClient instance;

    static JsonObject state;
    static int version;
    static String msg = "";
    static boolean msgOk;
    static long msgAt;

    private TacClient() {
        on("adm.state", d -> {
            state = d;
            version++;
        });
        on("adm.result", d -> {
            msg = s(d, "msg");
            msgOk = b(d, "ok");
            msgAt = System.currentTimeMillis();
        });
    }

    @Override
    public String id() {
        return "tactical";
    }

    public static void register() {
        instance = new TacClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }

    /** Apelat din FAdmin. */
    public static void openAdmin() {
        state = null;
        post("adm.get", null);
        Minecraft.getInstance().setScreen(new TacAdminScreen());
    }

    static JsonArray arr(JsonObject o, String k) {
        JsonElement e = o == null ? null : o.get(k);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    static String s(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    static double d(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : 0;
    }

    static boolean b(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() && o.get(k).getAsBoolean();
    }
}
