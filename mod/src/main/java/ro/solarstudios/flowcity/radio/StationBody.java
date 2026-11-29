package ro.solarstudios.flowcity.radio;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Statia portabila pe corpul jucatorilor: cine are o statie valida (lista vine de la server, vezi RadioClient.carry) o poarta
 * prinsa la piept; cand vorbeste pe ea o ridica langa gura, ecranul ei se aprinde si apare un indicator "vorbeste" deasupra capului.
 * Modelul e desenat din cuburi (fara fisiere de model) direct in lume, ca portile. Nu atinge modelul jucatorului: bratul nu e animat.
 * Serverul decide cine are statie si cine vorbeste; clientul doar deseneaza.
 */
public final class StationBody {
    private StationBody() {}

    static final ResourceLocation WHITE = new ResourceLocation("flowcitycore", "textures/radio/white.png");
    /** Progresul animatiei "la gura" per jucator (0 = la piept, 1 = la gura). */
    private static final Map<UUID, Float> TALK = new HashMap<UUID, Float>();
    private static long lastNs = System.nanoTime();
    private static final int MAX_DRAWN = 40;

    public static final class BodyEvents {
        @SubscribeEvent
        public void onWorld(RenderLevelStageEvent e) {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || !RadioClient.carryRender || RadioClient.carry.isEmpty()) return;
            long ns = System.nanoTime();
            float dt = Math.min(0.1f, (ns - lastNs) / 1.0e9f);
            lastNs = ns;
            float pt = e.getPartialTick();
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            PoseStack ps = e.getPoseStack();
            MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
            double maxD = RadioClient.carryDist;
            boolean first = mc.options.getCameraType().isFirstPerson();
            float camYaw = mc.gameRenderer.getMainCamera().getYRot();
            long nowMs = System.currentTimeMillis();
            int drawn = 0;
            for (Object o : mc.level.players()) {
                Player p = (Player) o;
                Integer fl = RadioClient.carry.get(p.getUUID());
                if (fl == null || (fl & 1) == 0) continue;
                if (p.isSpectator() || p.isInvisible() || p.isSleeping() || p.isSwimming() || p.isFallFlying() || p.getVehicle() != null) continue;
                if (p == mc.player && first) continue;
                double px = lerp(p.xo, p.getX(), pt);
                double py = lerp(p.yo, p.getY(), pt);
                double pz = lerp(p.zo, p.getZ(), pt);
                double dx = px - cam.x;
                double dy = py - cam.y;
                double dz = pz - cam.z;
                if (dx * dx + dy * dy + dz * dz > maxD * maxD) continue;
                if (++drawn > MAX_DRAWN) break;
                boolean on = (fl & 2) != 0;
                boolean talk = (fl & 4) != 0;
                float a = TALK.containsKey(p.getUUID()) ? TALK.get(p.getUUID()) : 0f;
                float target = talk ? 1f : 0f;
                a += Math.max(-dt * 5f, Math.min(dt * 5f, target - a));
                if (a <= 0.001f && !talk) TALK.remove(p.getUUID());
                else TALK.put(p.getUUID(), a);
                float ease = a * a * (3f - 2f * a);
                float body = angle(p.yBodyRotO, p.yBodyRot, pt);
                float head = angle(p.yHeadRotO, p.yHeadRot, pt);
                float yaw = body + wrap(head - body) * ease * 0.85f;
                float crouch = p.isCrouching() ? 1f : 0f;
                int light = lightAt(mc, px, py + 1.3, pz);
                ps.pushPose();
                ps.translate(dx, dy, dz);
                ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
                // la piept (stanga jucatorului, ca o clema) -> langa gura (mana dreapta)
                float lx = lerp(0.10f, -0.17f, ease);
                float ly = lerp(1.24f - 0.22f * crouch, 1.47f - 0.06f * crouch, ease);
                float lz = lerp(0.17f - 0.04f * crouch, 0.27f, ease);
                ps.translate(lx, ly, lz);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(lerp(0f, -12f, ease)));
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(lerp(0f, -8f, ease) + 14f * crouch));
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutout(WHITE));
                drawRadio(vc, ps, light, on, talk, nowMs);
                ps.popPose();
                if (talk && RadioClient.carryIndicator && a > 0.3f && !(p == mc.player && first)) {
                    ps.pushPose();
                    ps.translate(dx, dy + p.getBbHeight() + 0.78, dz);
                    ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-(camYaw + 180f)));
                    drawBars(vc, ps, nowMs);
                    ps.popPose();
                }
            }
            buf.endBatch(RenderType.entityCutout(WHITE));
        }
    }

    // ------------------------------------------------------------------ model (cuburi, in blocuri; originea = centrul corpului stației)

    private static void drawRadio(VertexConsumer vc, PoseStack ps, int light, boolean on, boolean talk, long nowMs) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        // carcasa grafit
        box(vc, m, n, light, false, -0.055f, -0.085f, -0.022f, 0.055f, 0.085f, 0.022f, 0x24272D);
        // ramă mai deschisă in jurul ecranului
        box(vc, m, n, light, false, -0.042f, 0.016f, 0.0215f, 0.042f, 0.07f, 0.0235f, 0x3A3F47);
        // ecran: aprins (albastru, luminos) doar cand statia e pornita
        box(vc, m, n, light, on, -0.037f, 0.02f, 0.0235f, 0.037f, 0.066f, 0.025f, on ? (talk ? 0x56B6FF : 0x2F7CFF) : 0x14171B);
        // grila difuzorului
        for (int i = 0; i < 3; i++) {
            float y0 = -0.07f + i * 0.02f;
            box(vc, m, n, light, false, -0.035f, y0, 0.0215f, 0.035f, y0 + 0.01f, 0.0232f, 0x3A3F47);
        }
        // buton lateral (PTT) portocaliu
        box(vc, m, n, light, false, 0.055f, 0.0f, -0.012f, 0.063f, 0.05f, 0.012f, 0xF08A24);
        // LED de transmisie
        if (talk) box(vc, m, n, light, true, 0.026f, 0.074f, 0.0215f, 0.046f, 0.082f, 0.0245f, ((nowMs / 260) & 1) == 0 ? 0xFF3B30 : 0xB3261E);
        else if (on) box(vc, m, n, light, true, 0.026f, 0.074f, 0.0215f, 0.046f, 0.082f, 0.0245f, 0x30D158);
        // antena
        box(vc, m, n, light, false, -0.047f, 0.085f, -0.007f, -0.035f, 0.19f, 0.005f, 0x14161A);
    }

    /** Trei bare care "danseaza" deasupra capului celui care vorbeste (desenate cu fata spre camera). */
    private static void drawBars(VertexConsumer vc, PoseStack ps, long nowMs) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int light = LightTexture.pack(15, 15);
        for (int i = 0; i < 3; i++) {
            double ph = nowMs / 170.0 + i * 1.9;
            float h = 0.07f + 0.07f * (float) (0.5 + 0.5 * Math.sin(ph));
            float x = (i - 1) * 0.085f;
            box(vc, m, n, light, true, x - 0.025f, 0f, -0.012f, x + 0.025f, h, 0.012f, i == 1 ? 0xF08A24 : 0xFFB45A);
        }
    }

    private static final int[][][] FACES = {
        {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}},
        {{1, 0, 0}, {0, 0, 0}, {0, 1, 0}, {1, 1, 0}},
        {{1, 0, 1}, {1, 0, 0}, {1, 1, 0}, {1, 1, 1}},
        {{0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}},
        {{0, 1, 1}, {1, 1, 1}, {1, 1, 0}, {0, 1, 0}},
        {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}
    };
    private static final float[][] NORMALS = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** Caseta aliniata la axe in spatiul local; "full" = luminoasa indiferent de lumina din lume. Fete pe ambele parti. */
    private static void box(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, boolean full, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int lt = full ? 15728880 : light;
        float[] xs = {x0, x1};
        float[] ys = {y0, y1};
        float[] zs = {z0, z1};
        for (int f = 0; f < 6; f++) {
            float nx = NORMALS[f][0];
            float ny = NORMALS[f][1];
            float nz = NORMALS[f][2];
            int[][] q = FACES[f];
            for (int k = 0; k < 4; k++) vert(vc, m, n, xs[q[k][0]], ys[q[k][1]], zs[q[k][2]], k, r, g, b, lt, nx, ny, nz);
            for (int k = 3; k >= 0; k--) vert(vc, m, n, xs[q[k][0]], ys[q[k][1]], zs[q[k][2]], k, r, g, b, lt, -nx, -ny, -nz);
        }
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z, int corner, int r, int g, int b, int lt, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(r, g, b, 255).uv((corner & 1) == 0 ? 0f : 1f, corner < 2 ? 1f : 0f)
            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lt).normal(n, nx, ny, nz).endVertex();
    }

    // ------------------------------------------------------------------ utilitare

    private static int lightAt(Minecraft mc, double x, double y, double z) {
        BlockPos bp = new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        int bl = mc.level.getBrightness(LightLayer.BLOCK, bp);
        int sl = mc.level.getBrightness(LightLayer.SKY, bp);
        return LightTexture.pack(bl, sl);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Diferenta de unghi in (-180, 180]. */
    private static float wrap(float d) {
        d = d % 360f;
        if (d > 180f) d -= 360f;
        if (d <= -180f) d += 360f;
        return d;
    }

    private static float angle(float prev, float cur, float t) {
        return prev + wrap(cur - prev) * t;
    }
}
