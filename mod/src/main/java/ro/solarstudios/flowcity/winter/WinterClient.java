package ro.solarstudios.flowcity.winter;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "winter": ninsoare (particule langa jucator), indicator de temperatura si ecranul Calendar de advent. */
public final class WinterClient extends JsonClientModule {
    private static WinterClient instance;
    static JsonObject state = new JsonObject();
    static int warmth = 100;
    static boolean cold;
    static boolean snow;
    static boolean enabled;

    private WinterClient() {
        on("temp", d -> {
            warmth = integer(d, "warmth", 100);
            cold = bool(d, "cold", false);
            snow = bool(d, "snow", false);
            enabled = bool(d, "enabled", false);
        });
        on("state", d -> {
            state = d;
            Minecraft mc = Minecraft.getInstance();
            if (opening && !(mc.screen instanceof WinterScreen)) mc.setScreen(new WinterScreen());
            opening = false;
        });
        on("msg", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof FlowScreen) ((FlowScreen) mc.screen).toast(str(d, "text", ""), !bool(d, "ok", true));
        });
    }

    private static boolean opening;

    @Override
    public String id() {
        return "winter";
    }

    @Override
    public void onLogout() {
        state = new JsonObject();
        snow = false;
        cold = false;
        enabled = false;
        warmth = 100;
    }

    public static void register() {
        instance = new WinterClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    static void act(String action, JsonObject o) {
        if (instance != null) instance.send(action, o);
    }

    /** Cere starea; ecranul se deschide cand raspunde serverul. */
    public static void open() {
        opening = true;
        act("state", new JsonObject());
    }

    public static final class Events {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || !snow || !enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.isPaused()) return;
            ParticleStatus ps = mc.options.particles().get();
            if (ps == ParticleStatus.MINIMAL) return;
            int n = ps == ParticleStatus.DECREASED ? 3 : 7;
            for (int i = 0; i < n; i++) {
                double x = mc.player.getX() + (mc.level.random.nextDouble() - 0.5) * 24;
                double z = mc.player.getZ() + (mc.level.random.nextDouble() - 0.5) * 24;
                double y = mc.player.getY() + 4 + mc.level.random.nextDouble() * 5;
                if (!mc.level.canSeeSky(BlockPos.containing(x, y, z))) continue;
                mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.0, -0.04, 0.0);
            }
        }

        @SubscribeEvent
        public void onGui(RenderGuiEvent.Post e) {
            if (!enabled || (warmth >= 100 && !cold)) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
            GuiGraphics g = e.getGuiGraphics();
            int w = e.getWindow().getGuiScaledWidth();
            int x = w - 96;
            int y = 8;
            g.fill(x - 2, y - 2, x + 86, y + 18, 0x99000000);
            g.drawString(mc.font, "Temperatura", x, y, warmth <= 20 ? 0xFFFF6A5A : 0xFFBFE6FF, false);
            g.fill(x, y + 10, x + 82, y + 14, 0xFF222831);
            g.fill(x, y + 10, x + (int) (82 * (warmth / 100f)), y + 14, warmth <= 20 ? 0xFFDA5F55 : 0xFF55B8F0);
        }
    }
}
