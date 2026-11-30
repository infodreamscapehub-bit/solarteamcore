package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "tune" (Custom Garage): doar afiseaza; costul, permisiunile si efectul real sunt decise de server si de mod. */
public final class TuneClient extends JsonClientModule {
    private static TuneClient instance;

    static JsonObject data;
    static JsonObject quote;
    static JsonObject orders;
    static JsonObject report;
    static JsonObject invoice;
    static String msg = "";
    static boolean msgOk;
    static long msgAt;
    static boolean applied;

    private TuneClient() {
        on("open", d -> {
            data = d;
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof CustomGarageScreen)) mc.setScreen(new CustomGarageScreen());
        });
        on("quote", d -> quote = d);
        on("res", d -> {
            msg = str(d, "msg", "");
            msgOk = bool(d, "ok", false);
            msgAt = System.currentTimeMillis();
            if ("apply".equals(str(d, "act", "")) && msgOk) applied = true;
        });
        on("orders", d -> orders = d);
        on("report", d -> report = d);
        on("invoice", d -> invoice = d);
    }

    @Override
    public String id() {
        return "tune";
    }

    public static void register() {
        instance = new TuneClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }
}
