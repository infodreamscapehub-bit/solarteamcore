package ro.solarstudios.flowcity.tablet;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "tablet": primeste profilele permise si deschide ecranul. */
public final class TabletClient extends JsonClientModule {
    private static TabletClient instance;
    static boolean civil = true;
    static boolean police;
    static boolean smurd;

    private TabletClient() {
        on("profile", d -> {
            civil = true;
            police = bool(d, "police", false);
            smurd = bool(d, "smurd", false);
        });
    }

    @Override
    public String id() {
        return "tablet";
    }

    @Override
    public void onLogout() {
        police = false;
        smurd = false;
    }

    public static void register() {
        instance = new TabletClient();
        ClientModules.register(instance);
    }

    public static void open() {
        if (instance != null) instance.send("profile", new JsonObject());
        Minecraft.getInstance().setScreen(new FlowPadScreen());
    }
}
