package ro.solarstudios.flowcity.phone.apps;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

/** Camera: inchide telefonul, asteapta un cadru si salveaza o captura in folderul screenshots (vizibila in Galerie). */
public final class CameraApp {
    private CameraApp() {}

    public static void shoot() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(null);
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            mc.execute(() -> {
                RenderTarget rt = mc.getMainRenderTarget();
                Screenshot.grab(mc.gameDirectory, rt, msg -> mc.execute(() -> {
                    if (mc.player != null) mc.player.displayClientMessage(Component.literal("§aFotografie salvata in Galerie."), true);
                }));
            });
        }, "flowcity-camera");
        t.setDaemon(true);
        t.start();
    }
}
