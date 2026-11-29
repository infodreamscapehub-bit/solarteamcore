package ro.solarstudios.flowcity.notify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.compat.RegisterKeyMappingsEvent;

/** Tastele notificarilor: N = Centrul de notificari, H = actiunea notificarii de pe ecran, G = inchide notificarea. */
public final class NotifyKeys {
    private NotifyKeys() {}

    public static KeyBinding center;
    public static KeyBinding action;
    public static KeyBinding dismiss;

    public static void register(RegisterKeyMappingsEvent e) {
        center = new KeyBinding("key.flowcity.notify.center", GLFW.GLFW_KEY_N, "key.categories.flowcity");
        action = new KeyBinding("key.flowcity.notify.action", GLFW.GLFW_KEY_H, "key.categories.flowcity");
        dismiss = new KeyBinding("key.flowcity.notify.dismiss", GLFW.GLFW_KEY_G, "key.categories.flowcity");
        e.register(center);
        e.register(action);
        e.register(dismiss);
    }

    public static final class Events {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || center == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            while (center.consumeClick()) {
                if (mc.screen == null) {
                    NotifyClient.requestHistory(false);
                    mc.setScreen(new NotifyScreen());
                }
            }
            while (action.consumeClick()) {
                if (mc.screen == null) NotifyManager.runAction();
            }
            while (dismiss.consumeClick()) {
                if (mc.screen == null) NotifyManager.dismissTop();
            }
        }
    }
}
