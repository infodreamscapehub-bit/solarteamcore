package ro.solarstudios.flowcity.phone.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "social": ultimul feed primit de la server. */
public final class SocialClient extends JsonClientModule {
    private static SocialClient instance;
    static JsonArray posts = new JsonArray();
    static boolean mod;

    private SocialClient() {
        on("feed", d -> {
            posts = d.has("posts") && d.get("posts").isJsonArray() ? d.getAsJsonArray("posts") : new JsonArray();
            mod = bool(d, "mod", false);
        });
        on("msg", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof FlowScreen) ((FlowScreen) mc.screen).toast(str(d, "text", ""), !bool(d, "ok", true));
        });
    }

    @Override
    public String id() {
        return "social";
    }

    @Override
    public void onLogout() {
        posts = new JsonArray();
    }

    public static void register() {
        instance = new SocialClient();
        ClientModules.register(instance);
    }

    static void act(String action, JsonObject o) {
        if (instance != null) instance.send(action, o);
    }

    public static void open() {
        act("feed", new JsonObject());
        Minecraft.getInstance().setScreen(new SocialScreen());
    }
}
