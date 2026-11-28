package ro.solarstudios.flowcity.announce;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Modulul client "announce": anunturile LIVE (banda de sus) si ecranul de compunere pentru cei autorizati.
 * Toata logica (drepturi, limite, programare, istoric) e pe server: LiveAnnounceModule din FlowCityBridge.
 */
public final class AnnounceClient extends JsonClientModule {
    private static AnnounceClient instance;
    /** Ultima stare de la server: drept de trimitere, limite, istoric. */
    static JsonObject info = new JsonObject();
    static long infoAt;

    private AnnounceClient() {
        on("open", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof AnnounceScreen)) mc.setScreen(new AnnounceScreen());
        });
        on("info", d -> {
            info = d;
            infoAt = System.currentTimeMillis();
        });
        on("show", d -> {
            AnnounceHud.Banner b = new AnnounceHud.Banner();
            b.title = str(d, "title", "");
            b.text = str(d, "text", "");
            b.from = str(d, "from", "");
            b.cat = str(d, "cat", "GENERAL");
            b.prio = str(d, "prio", "INFO");
            b.closable = bool(d, "closable", true);
            b.secs = Math.max(1, integer(d, "secs", 8));
            AnnounceHud.show(b);
        });
        on("stop", d -> AnnounceHud.stop());
        on("res", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof AnnounceScreen) ((AnnounceScreen) mc.screen).result(bool(d, "ok", false), str(d, "text", ""));
        });
    }

    @Override
    public String id() {
        return "announce";
    }

    @Override
    public void onLogout() {
        info = new JsonObject();
        infoAt = 0;
        AnnounceHud.clear();
    }

    public static void register() {
        instance = new AnnounceClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new AnnounceHud.Events());
    }

    /** Deschide ecranul de compunere (si cere starea de la server). */
    public static void openScreen() {
        act("info");
        Minecraft.getInstance().setScreen(new AnnounceScreen());
    }

    static void act(String action, JsonObject o) {
        if (instance != null) instance.send(action, o);
    }

    static void act(String action) {
        act(action, new JsonObject());
    }
}
