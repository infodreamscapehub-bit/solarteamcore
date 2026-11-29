package ro.solarstudios.flowcity.notify;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Punct de intrare pentru notificarile generate local pe client (telefon, ATM, update...) si cuiul de desenare al
 * {@link NotifyManager}. API-ul vechi (tipuri INFO/OK/WARN/BAD/MONEY/JOB/NEWS/PAYDAY) ramane neschimbat.
 */
public final class NotifyToasts {
    public static void add(String type, String title, String text) {
        NotifyManager.local(type, title, text, null);
    }

    public static void add(String type, String title, String text, String soundName) {
        NotifyManager.local(type, title, text, soundName);
    }

    public static void clear() {
        NotifyManager.clear();
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        NotifyManager.render(new GuiGraphics(e.getMatrixStack()), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }
}
