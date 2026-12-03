package ro.solarstudios.flowcity.rp;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Deseneaza textul RP (/me /do /try /ame /ado) deasupra capului jucatorilor, ca billboard orientat spre camera.
 * Fara entitati: se deseneaza doar cat timp mesajul e activ. Animatii: aparitie (alunecare + fade), stivuire fluida a
 * mesajelor vechi si disparitie (fade). Textul e centrat, pe mai multe randuri, cu fundal discret.
 * ATENTIE: fisier specific 1.20.1 - in mod116 exista doar un stub; nu-l suprascrie cu port116to120.
 */
public final class RpRender {
    private static final float LINE_H = 10f;
    private static final float GAP = 3f;
    private static final float PX = 0.025f;
    private static final RpClient.Kind DEFAULT = new RpClient.Kind();

    private RpRender() {}

    static void install() {
        MinecraftForge.EVENT_BUS.register(new RpRender());
    }

    @SubscribeEvent
    public void onRender(RenderLivingEvent.Post<?, ?> e) {
        if (!RpClient.enabled || RpClient.BUBBLES.isEmpty() || !(e.getEntity() instanceof Player p)) return;
        List<RpClient.Bubble> list = RpClient.BUBBLES.get(p.getUUID());
        if (list == null) return;
        long now = System.currentTimeMillis();
        list.removeIf(b -> now - b.born >= b.ms);
        if (list.isEmpty()) {
            RpClient.BUBBLES.remove(p.getUUID());
            return;
        }
        if (!p.isAlive() || p.isSpectator() || p.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (p == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        double dist2 = mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(p.getX(), p.getY(), p.getZ());
        PoseStack ps = e.getPoseStack();
        Font font = mc.font;
        float s = PX * RpClient.scale;
        float y = 0f; // inaltimea cumulata (in pixeli de text) a mesajelor mai noi
        for (int i = list.size() - 1; i >= 0; i--) {
            RpClient.Bubble b = list.get(i);
            int n = b.lines.length + (b.result.isEmpty() ? 0 : 1);
            float dt = Math.min(0.1f, (now - b.lastFrame) / 1000f);
            b.lastFrame = now;
            b.off += (y - b.off) * Math.min(1f, dt * 14f); // alunecare fluida spre pozitia tinta
            y += n * LINE_H + GAP;
            double range = b.radius + 2.0;
            if (dist2 > range * range) continue;
            long age = now - b.born;
            long rem = b.ms - age;
            float a = 1f;
            if (RpClient.fadeIn > 0 && age < RpClient.fadeIn) a = Math.min(a, age / (float) RpClient.fadeIn);
            if (RpClient.fadeOut > 0 && rem < RpClient.fadeOut) a = Math.min(a, Math.max(0f, rem / (float) RpClient.fadeOut));
            int alpha = (int) (255 * a);
            if (alpha < 8) continue; // sub ~3% fontul ar trata alfa ca opac
            int bg = ((int) (RpClient.bgAlpha * a)) << 24;
            RpClient.Kind k = RpClient.KINDS.getOrDefault(b.kind, DEFAULT);
            int col = (alpha << 24) | k.color;
            ps.pushPose();
            ps.translate(0.0, p.getBbHeight() + RpClient.height + b.off * s, 0.0);
            ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            ps.scale(-s, -s, s);
            Matrix4f m = ps.last().pose();
            for (int j = 0; j < b.lines.length; j++) {
                String text = j == 0 && !k.icon.isEmpty() ? k.icon + " " + b.lines[j] : b.lines[j];
                Component c = Component.literal(text).withStyle(Style.EMPTY.withItalic(k.italic));
                font.drawInBatch(c, -font.width(c) / 2f, -(n - j) * LINE_H, col, false, m, e.getMultiBufferSource(),
                    Font.DisplayMode.NORMAL, bg, 0xF000F0);
            }
            if (!b.result.isEmpty()) {
                int rc = (alpha << 24) | (b.ok ? 0x4ADE80 : 0xF87171);
                Component c = Component.literal(b.result).withStyle(Style.EMPTY.withBold(true));
                font.drawInBatch(c, -font.width(c) / 2f, -LINE_H, rc, false, m, e.getMultiBufferSource(),
                    Font.DisplayMode.NORMAL, bg, 0xF000F0);
            }
            ps.popPose();
        }
    }
}
