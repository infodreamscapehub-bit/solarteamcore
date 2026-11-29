package ro.solarstudios.flowcity.announce;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.compat.RegisterKeyMappingsEvent;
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
            b.kind = str(d, "kind", "");
            b.creator = str(d, "creator", "");
            b.game = str(d, "game", "");
            b.url = str(d, "url", "");
            b.platform = str(d, "platform", "");
            b.live = bool(d, "live", false);
            b.hasThumb = bool(d, "hasThumb", false);
            b.anim = bool(d, "anim", true);
            b.id = (long) num(d, "id", -1);
            long ts = (long) num(d, "ts", 0);
            b.timeStr = ts > 0 ? new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date(ts)) : "";
            if (!b.hasThumb) AnnounceImages.releaseThumb();
            AnnounceHud.show(b);
        });
        on("thumb", d -> AnnounceImages.setThumb((long) num(d, "id", -1), str(d, "data", "")));
        on("icons", AnnounceImages::setIcons);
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
        AnnounceImages.clear();
    }

    public static KeyBinding openLinkKey;

    public static void registerKeys(RegisterKeyMappingsEvent e) {
        openLinkKey = new KeyBinding("key.flowcity.announce.open", GLFW.GLFW_KEY_K, "key.categories.flowcity");
        e.register(openLinkKey);
    }

    /** Numele tastei de deschidere a linkului, asa cum e legata acum de jucator. */
    static String keyName() {
        try {
            if (openLinkKey != null) return openLinkKey.getTranslatedKeyMessage().getString().toUpperCase();
        } catch (RuntimeException ignored) {
            // cheie nelegata
        }
        return "K";
    }

    /** Doar https (sau http) fara caractere de control; linkul vine de la server si a fost validat acolo, dar clientul nu are incredere oarba. */
    static boolean safeUrl(String u) {
        if (u == null || u.length() < 10 || u.length() > 600) return false;
        String l = u.toLowerCase();
        if (!l.startsWith("https://")) return false;
        for (int i = 0; i < u.length(); i++) if (u.charAt(i) <= ' ' || u.charAt(i) == 127) return false;
        return true;
    }

    public static final class Keys {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || openLinkKey == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            while (openLinkKey.consumeClick()) {
                if (mc.screen != null) continue;
                AnnounceHud.Banner b = AnnounceHud.current();
                if (b == null || b.url.isEmpty()) continue;
                if (!safeUrl(b.url)) {
                    mc.player.displayClientMessage(new StringTextComponent("§cLink invalid, nu a fost deschis."), true);
                    continue;
                }
                mc.setScreen(new AnnounceLinkScreen(b.url, b.creator.isEmpty() ? b.title : b.creator));
            }
        }
    }

    public static void register() {
        instance = new AnnounceClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new AnnounceHud.Events());
        MinecraftForge.EVENT_BUS.register(new Keys());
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
