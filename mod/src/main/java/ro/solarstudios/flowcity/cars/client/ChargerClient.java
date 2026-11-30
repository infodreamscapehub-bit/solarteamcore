package ro.solarstudios.flowcity.cars.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.content.ModContent;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Statiile de incarcare EV pe client: deschide terminalul, tine cablurile active (primite de la plugin) si le DESENEAZA
 * (cablu cu curbura + stecher la vehicul), plus HUD-ul de incarcare (procent baterie si cost). Clientul nu comanda nimic:
 * tot ce conteaza (bani, energie, deconectare) e decis pe server.
 */
public final class ChargerClient extends JsonClientModule {
    private static ChargerClient instance;

    static final class Cable {
        int x, y, z, entity;
        double p;
    }

    private static final List<Cable> CABLES = new ArrayList<>();

    // HUD
    private static boolean hudOn;
    private static boolean hudEnd;
    private static long hudAt;
    private static long hudEndAt;
    private static double hudBought;
    private static double hudDone;
    private static double hudCost;
    private static int hudBatt = -1;

    private ChargerClient() {
        on("open", d -> Minecraft.getInstance().setScreen(new ChargerScreen(d)));
        on("result", d -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ChargerScreen) ((ChargerScreen) mc.screen).result(d);
        });
        on("progress", d -> {
            hudBought = num(d, "bought", 0);
            hudDone = num(d, "done", 0);
            hudCost = num(d, "cost", 0);
            hudBatt = d.has("batt") ? integer(d, "batt", -1) : hudBatt;
            hudEnd = bool(d, "end", false);
            hudAt = System.currentTimeMillis();
            if (hudEnd) hudEndAt = hudAt;
            hudOn = true;
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ChargerScreen) ((ChargerScreen) mc.screen).progress(hudBought, hudDone, hudCost, hudBatt, hudEnd);
        });
        on("cables", d -> {
            CABLES.clear();
            JsonElement el = d.get("c");
            if (el == null || !el.isJsonArray()) return;
            JsonArray a = el.getAsJsonArray();
            for (JsonElement e : a) {
                if (!e.isJsonObject() || CABLES.size() >= 64) continue;
                JsonObject o = e.getAsJsonObject();
                Cable c = new Cable();
                c.x = integer(o, "x", 0);
                c.y = integer(o, "y", 0);
                c.z = integer(o, "z", 0);
                c.entity = integer(o, "e", -1);
                c.p = num(o, "p", 0);
                CABLES.add(c);
            }
        });
    }

    @Override
    public String id() {
        return "charger";
    }

    @Override
    public void onLogout() {
        CABLES.clear();
        hudOn = false;
    }

    public static void register() {
        instance = new ChargerClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new ChargerRender());
    }

    static void request(String action, JsonObject data) {
        if (instance != null) instance.send(action, data);
    }

    // ================================================================== desen

    private static final ResourceLocation T_WHITE = new ResourceLocation("flowcitycore", "textures/gate/gate_white.png");

    private static final int FULL = 15728880;

    /** Un segment de cablu (doua placi incrucisate), de la a la b, grosime h. */
    private static void seg(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 a, Vec3 b, float h, int rgb, int light) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-8) return;
        Vec3 dir = d.normalize();
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(h);
        Vec3 up = side.cross(dir).normalize().scale(h);
        quad(vc, m, n, a.add(side), b.add(side), b.subtract(side), a.subtract(side), rgb, light, up);
        quad(vc, m, n, a.add(up), b.add(up), b.subtract(up), a.subtract(up), rgb, light, side);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, int rgb, int light, Vec3 normal) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        float nx = (float) normal.x, ny = (float) normal.y, nz = (float) normal.z;
        Vec3[] ps = {p0, p1, p2, p3};
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < 4; i++) {
                Vec3 p = ps[pass == 0 ? i : 3 - i];
                vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, 255).uv(0.5f, 0.5f)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, pass == 0 ? nx : -nx, pass == 0 ? ny : -ny, pass == 0 ? nz : -nz).endVertex();
            }
        }
    }

    private static void box(VertexConsumer vc, Matrix4f m, Matrix3f n, Vec3 c, float r, int rgb, int light) {
        Vec3[] v = new Vec3[8];
        for (int i = 0; i < 8; i++) v[i] = c.add(((i & 1) == 0 ? -r : r), ((i & 2) == 0 ? -r : r), ((i & 4) == 0 ? -r : r));
        int[][] f = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        Vec3[] nm = {new Vec3(0, 0, -1), new Vec3(0, 0, 1), new Vec3(0, -1, 0), new Vec3(0, 1, 0), new Vec3(-1, 0, 0), new Vec3(1, 0, 0)};
        for (int i = 0; i < 6; i++) quad(vc, m, n, v[f[i][0]], v[f[i][1]], v[f[i][2]], v[f[i][3]], rgb, light, nm[i]);
    }

    private static void drawCable(Cable c, long now, PoseStack ps, MultiBufferSource.BufferSource buf, Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = new BlockPos(c.x, c.y, c.z);
        BlockState st = mc.level.getBlockState(pos);
        if (!st.is(ModContent.CHARGER.get())) return;
        Entity ent = mc.level.getEntity(c.entity);
        if (ent == null || !ent.isAlive()) return;
        Direction f = st.getValue(HorizontalDirectionalBlock.FACING);
        Vec3 a = new Vec3(c.x + 0.5 + f.getStepX() * 0.3, c.y + 0.3, c.z + 0.5 + f.getStepZ() * 0.3);
        AABB bb = ent.getBoundingBox();
        double ex = Math.max(bb.minX, Math.min(a.x, bb.maxX));
        double ey = Math.max(bb.minY + 0.45, Math.min(a.y + 0.4, bb.maxY - 0.2));
        double ez = Math.max(bb.minZ, Math.min(a.z, bb.maxZ));
        Vec3 b = new Vec3(ex, ey, ez);
        double dist = a.distanceTo(b);
        if (dist > 12) return;
        int light = LightTexture.pack(mc.level.getBrightness(LightLayer.BLOCK, pos.above()), mc.level.getBrightness(LightLayer.SKY, pos.above()));
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutout(T_WHITE));
        int N = 18;
        double sag = Math.min(0.9, 0.12 * dist + 0.08);
        double t0 = (now % 1600) / 1600.0;
        Vec3 prev = a;
        for (int i = 1; i <= N; i++) {
            double t = i / (double) N;
            Vec3 p = a.lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0);
            // puncte luminoase care curg spre vehicul
            double ph = ((t - t0) % 0.2 + 0.2) % 0.2;
            boolean glow = ph < 0.05;
            seg(vc, m, n, prev, p, glow ? 0.034f : 0.028f, glow ? 0x2ED682 : 0x1A1D23, glow ? FULL : light);
            prev = p;
        }
        // stecherul de la vehicul si LED-ul lui
        box(vc, m, n, b, 0.09f, 0x2A2E36, light);
        box(vc, m, n, b.add(0, 0.1, 0), 0.04f, (now / 400) % 2 == 0 ? 0x2ED682 : 0x1E8F5A, FULL);
        ps.popPose();
        buf.endBatch(RenderType.entityCutout(T_WHITE));
    }

    public static final class ChargerRender {
        @SubscribeEvent
        public void onChargerWorld(RenderLevelStageEvent e) {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || CABLES.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
            MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
            long now = System.currentTimeMillis();
            for (Cable c : new ArrayList<>(CABLES)) {
                double dx = c.x + 0.5 - cam.x;
                double dz = c.z + 0.5 - cam.z;
                if (dx * dx + dz * dz > 128 * 128) continue;
                drawCable(c, now, e.getPoseStack(), buf, cam);
            }
        }

        @SubscribeEvent
        public void onChargerHud(RenderGuiEvent.Post e) {
            if (!hudOn) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.screen instanceof ChargerScreen) return;
            long now = System.currentTimeMillis();
            if (hudEnd ? now - hudEndAt > 6000 : now - hudAt > 75_000) {
                hudOn = false;
                return;
            }
            float a = hudEnd && now - hudEndAt > 5000 ? 1f - (now - hudEndAt - 5000) / 1000f : 1f;
            GuiGraphics g = e.getGuiGraphics();
            int sw = mc.getWindow().getGuiScaledWidth();
            int w = 150;
            int x = (sw - w) / 2;
            int y = 8;
            Gfx.rrect(g, x, y, w, 34, 10, Gfx.fade(0xE514161B, a), Gfx.fade(0xE5101216, a));
            Gfx.rrect(g, x + 0.5f, y + 0.5f, w - 1, 1, 0, Gfx.fade(0x14FFFFFF, a));
            Gfx.text(g, hudEnd ? "Incarcare incheiata" : "Se incarca", x + 10, y + 13, 8.4f, Gfx.fade(0xFFF2F0EA, a), 0, true, 0);
            String pct = hudBatt >= 0 ? hudBatt + "%" : Math.round(hudBought <= 0 ? 0 : 100 * hudDone / hudBought) + "%";
            Gfx.text(g, pct, x + w - 10, y + 13, 9.4f, Gfx.fade(0xFF5BC47F, a), 2, true, 0);
            float p = hudBatt >= 0 ? hudBatt / 100f : (float) (hudBought <= 0 ? 0 : Math.min(1, hudDone / hudBought));
            Gfx.rrect(g, x + 10, y + 18, w - 20, 5, 2.5f, Gfx.fade(0xFF0C0E12, a));
            if (p > 0.01f) Gfx.rrect(g, x + 10, y + 18, (w - 20) * p, 5, 2.5f, Gfx.fade(0xFF5BC47F, a));
            Gfx.text(g, String.format("%.1f kWh  ·  %.2f lei", hudDone, hudCost), x + 10, y + 31, 7.6f, Gfx.fade(0xFF8C8A84, a), 0);
        }
    }
}
