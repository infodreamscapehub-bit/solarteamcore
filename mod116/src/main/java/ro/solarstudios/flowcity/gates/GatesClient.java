package ro.solarstudios.flowcity.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.LightType;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Portile pe client: primeste de la server (pluginul) lista portilor din apropiere (tip, casuta, stare, progres) si le DESENEAZA animat.
 * Animatia e interpolata din starea + momentul primirii (fara teleportare de blocuri); coliziunea reala e pe server (blocul poarta_bloc).
 * Clientul nu comanda nimic aici. Tot ce se vede e geometrie originala + texturi pixel-art proprii.
 */
public final class GatesClient extends JsonClientModule {
    static final class G {
        int id;
        String name = "";
        String type = "casa";
        String dim = "minecraft:overworld";
        String state = "CLOSED";
        int x0, y0, z0, x1, y1, z1;
        char axis = 'X';
        int ix, iz;
        float p0;
        int dir;
        long ms = 6000;
        long recv;
        int color;

        float progress(long now) {
            float p = p0 + dir * (now - recv) / (float) Math.max(1, ms);
            return p < 0f ? 0f : (p > 1f ? 1f : p);
        }
    }

    private static final Map<Integer, G> GATES = new LinkedHashMap<>();
    private static boolean remOk;
    private static String remMsg = "";
    private static long remAt;
    private static int remBat = -1;

    private GatesClient() {
        on("gates", d -> {
            GATES.clear();
            if (d.has("gates") && d.get("gates").isJsonArray()) for (JsonElement e : d.getAsJsonArray("gates")) put(e.getAsJsonObject());
        });
        on("gate", d -> {
            if (d.has("gate") && d.get("gate").isJsonObject()) put(d.getAsJsonObject("gate"));
        });
        on("remote", d -> {
            remOk = bool(d, "ok", false);
            remMsg = str(d, "msg", "");
            remBat = integer(d, "battery", -1);
            remAt = System.currentTimeMillis();
        });
    }

    private static void put(JsonObject o) {
        G g = new G();
        g.id = integer(o, "id", 0);
        g.name = str(o, "name", "");
        g.type = str(o, "type", "casa");
        g.dim = str(o, "dim", "minecraft:overworld");
        g.state = str(o, "state", "CLOSED");
        g.x0 = integer(o, "x0", 0);
        g.y0 = integer(o, "y0", 0);
        g.z0 = integer(o, "z0", 0);
        g.x1 = integer(o, "x1", 0);
        g.y1 = integer(o, "y1", 0);
        g.z1 = integer(o, "z1", 0);
        g.axis = "Z".equals(str(o, "axis", "X")) ? 'Z' : 'X';
        g.ix = integer(o, "ix", 0);
        g.iz = integer(o, "iz", 0);
        g.p0 = (float) num(o, "p0", 0);
        g.dir = integer(o, "dir", 0);
        g.ms = lng(o, "ms", 6000);
        g.color = integer(o, "color", 0);
        g.recv = System.currentTimeMillis();
        GATES.put(g.id, g);
    }

    @Override
    public String id() {
        return "gates";
    }

    @Override
    public void onLogout() {
        GATES.clear();
        remAt = 0;
    }

    public static void register() {
        ClientModules.register(new GatesClient());
        MinecraftForge.EVENT_BUS.register(new GateEvents());
    }

    // ================================================================== desen

    private static final ResourceLocation T_WHITE = tex("gate_white");
    private static final ResourceLocation T_POST = tex("gate_post");

    private static ResourceLocation tex(String n) {
        return new ResourceLocation("flowcitycore", "textures/gate/" + n + ".png");
    }

    private static ResourceLocation texFor(String type) {
        switch (type) {
            case "culisanta":
                return tex("gate_culisanta");
            case "batanta":
                return tex("gate_batanta");
            case "bariera":
                return tex("gate_bariera");
            case "industriala":
                return tex("gate_industriala");
            case "securizata":
                return tex("gate_securizata");
            case "factiune":
                return tex("gate_factiune");
            default:
                return tex("gate_casa");
        }
    }

    /** Transformare aplicata colturilor unei casete (in coordonate locale u/v/w). */
    private interface Tx {
        void apply(float[] p);
    }

    /** Rotatie in planul (u,w) in jurul unui pivot (balansare pe verticala). */
    private static Tx swing(final float pu, final float pw, final float ang) {
        final float c = (float) Math.cos(ang);
        final float s = (float) Math.sin(ang);
        return p -> {
            float du = p[0] - pu;
            float dw = p[2] - pw;
            p[0] = pu + du * c - dw * s;
            p[2] = pw + du * s + dw * c;
        };
    }

    /** Rotatie in planul (u,v) in jurul unui pivot (bariera care se ridica). */
    private static Tx lift(final float pu, final float pv, final float ang) {
        final float c = (float) Math.cos(ang);
        final float s = (float) Math.sin(ang);
        return p -> {
            float du = p[0] - pu;
            float dv = p[1] - pv;
            p[0] = pu + du * c - dv * s;
            p[1] = pv + du * s + dv * c;
        };
    }

    private static Tx shift(final float du, final float dv, final float dw) {
        return p -> {
            p[0] += du;
            p[1] += dv;
            p[2] += dw;
        };
    }

    private static final int[][] FACES = {
        {4 + 0 + 0, 4 + 1 + 0, 4 + 1 + 2, 4 + 0 + 2},   // +w
        {1 + 0 + 0, 0 + 0 + 0, 0 + 2 + 0, 1 + 2 + 0},   // -w
        {1 + 0 + 4, 1 + 0 + 0, 1 + 2 + 0, 1 + 2 + 4},   // +u
        {0 + 0 + 0, 0 + 0 + 4, 0 + 2 + 4, 0 + 2 + 0},   // -u
        {0 + 2 + 4, 1 + 2 + 4, 1 + 2 + 0, 0 + 2 + 0},   // +v
        {0 + 0 + 0, 1 + 0 + 0, 1 + 0 + 4, 0 + 0 + 4}    // -v
    };

    /** Contextul de desen al unei porti (matrice, culoare de lumina, orientare). */
    private static final class Ctx {
        Matrix4f m;
        Matrix3f n;
        int light;
        char axis;
        int tint = 0xFFFFFF;
        boolean full;

        /** Desen caseta (u0,v0,w0)-(u1,v1,w1) in coordonate locale, cu transformare optionala. Textura se repeta cate o data pe bloc. */
        void box(IVertexBuilder vc, float u0, float v0, float w0, float u1, float v1, float w1, Tx tx, int rgb) {
            float[][] c = new float[8][3];
            for (int i = 0; i < 8; i++) {
                c[i][0] = (i & 1) == 0 ? u0 : u1;
                c[i][1] = (i & 2) == 0 ? v0 : v1;
                c[i][2] = (i & 4) == 0 ? w0 : w1;
                if (tx != null) tx.apply(c[i]);
            }
            float du = Math.abs(u1 - u0), dv = Math.abs(v1 - v0), dw = Math.abs(w1 - w0);
            int r = ((rgb >> 16) & 255), g = ((rgb >> 8) & 255), b = (rgb & 255);
            int lt = full ? 15728880 : light;
            for (int f = 0; f < 6; f++) {
                int[] ix = FACES[f];
                float sa = f < 2 ? du : (f < 4 ? dw : du);
                float sb = f < 4 ? dv : dw;
                float[] a = world(c[ix[0]]), bb = world(c[ix[1]]), cc = world(c[ix[2]]), d = world(c[ix[3]]);
                float ax = bb[0] - a[0], ay = bb[1] - a[1], az = bb[2] - a[2];
                float bx = d[0] - a[0], by = d[1] - a[1], bz = d[2] - a[2];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len < 1e-6f) continue;
                nx /= len;
                ny /= len;
                nz /= len;
                // fata si dosul (poarta e vazuta din ambele parti)
                vert(vc, a, 0, sb, r, g, b, lt, nx, ny, nz);
                vert(vc, bb, sa, sb, r, g, b, lt, nx, ny, nz);
                vert(vc, cc, sa, 0, r, g, b, lt, nx, ny, nz);
                vert(vc, d, 0, 0, r, g, b, lt, nx, ny, nz);
                vert(vc, d, 0, 0, r, g, b, lt, -nx, -ny, -nz);
                vert(vc, cc, sa, 0, r, g, b, lt, -nx, -ny, -nz);
                vert(vc, bb, sa, sb, r, g, b, lt, -nx, -ny, -nz);
                vert(vc, a, 0, sb, r, g, b, lt, -nx, -ny, -nz);
            }
        }

        private float[] world(float[] p) {
            return axis == 'X' ? new float[] {p[0], p[1], p[2]} : new float[] {p[2], p[1], p[0]};
        }

        private void vert(IVertexBuilder vc, float[] p, float u, float v, int r, int g, int b, int lt, float nx, float ny, float nz) {
            vc.vertex(m, p[0], p[1], p[2]).color(r, g, b, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lt).normal(n, nx, ny, nz).endVertex();
        }
    }

    private static float ease(float p) {
        return p * p * (3f - 2f * p);
    }

    private static float clamp01(float f) {
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }

    private static int lamp(G g, long now) {
        boolean blink = (now / 350) % 2 == 0;
        switch (g.state) {
            case "OPEN":
                return 0x35D07F;
            case "OPENING":
            case "CLOSING":
                return blink ? 0xFFB22E : 0x6B4A10;
            case "LOCKED":
                return 0xFF8A1F;
            case "FAULTY":
                return (now / 180) % 2 == 0 ? 0xFF2A2A : 0x4A0F0F;
            default:
                return 0xE23B3B;
        }
    }

    private static void drawGate(G g, long now, MatrixStack ps, IRenderTypeBuffer.Impl buf, Vector3d cam, int light) {
        float p = g.progress(now);
        float e = ease(p);
        final boolean ax = g.axis == 'X';
        final float W = ax ? g.x1 - g.x0 + 1 : g.z1 - g.z0 + 1;
        final float H = g.y1 - g.y0 + 1;
        // sensul "interior" pe axa w (grosimea): +1 daca interiorul e spre +w
        int s = ax ? Integer.signum(g.iz) : Integer.signum(g.ix);
        if (s == 0) s = 1;
        ps.pushPose();
        ps.translate(g.x0 - cam.x, g.y0 - cam.y, g.z0 - cam.z);
        Ctx c = new Ctx();
        c.m = ps.last().pose();
        c.n = ps.last().normal();
        c.axis = g.axis;
        c.light = light;
        int tint = g.color != 0 ? g.color : 0xFFFFFF;
        ResourceLocation tex = texFor(g.type);
        IVertexBuilder vp = buf.getBuffer(RenderType.entityCutout(T_POST));
        // stalpi laterali (in interiorul casetei)
        c.box(vp, 0f, 0f, 0.36f, 0.14f, H, 0.64f, null, 0xFFFFFF);
        c.box(vp, W - 0.14f, 0f, 0.36f, W, H, 0.64f, null, 0xFFFFFF);
        if ("securizata".equals(g.type) || "industriala".equals(g.type)) c.box(vp, 0f, H - 0.12f, 0.36f, W, H, 0.64f, null, 0xFFFFFF);
        IVertexBuilder v = buf.getBuffer(RenderType.entityCutout(tex));
        float l0 = 0.14f;
        float l1 = W - 0.14f;
        float vb = 0.06f;
        float vt = Math.max(vb + 0.2f, H - 0.06f);
        switch (g.type) {
            case "casa": {
                float mid = W / 2f;
                float ang = s * (float) Math.toRadians(90) * e;
                c.box(v, l0, vb, 0.43f, mid - 0.02f, vt, 0.57f, swing(l0, 0.5f, ang), 0xFFFFFF);
                c.box(v, mid + 0.02f, vb, 0.43f, l1, vt, 0.57f, swing(l1, 0.5f, -ang), 0xFFFFFF);
                break;
            }
            case "batanta": {
                float ang = s * (float) Math.toRadians(90) * e;
                c.box(v, l0, vb, 0.43f, l1, vt, 0.57f, swing(l0, 0.5f, ang), 0xFFFFFF);
                break;
            }
            case "culisanta": {
                float off = e * (W - 0.28f);
                c.box(vp, 0f, 0f, 0.3f, 2f * W, 0.07f, 0.7f, null, 0x8A8F9A);
                c.box(v, l0, vb + 0.04f, 0.43f, l1, vt, 0.57f, shift(off, 0, 0), 0xFFFFFF);
                break;
            }
            case "factiune": {
                float half = (W - 0.28f) / 2f;
                float off = e * half;
                c.box(v, l0, vb, 0.43f, l0 + half - 0.02f, vt, 0.57f, shift(-off, 0, 0), 0xFFFFFF);
                c.box(v, l0 + half + 0.02f, vb, 0.43f, l1, vt, 0.57f, shift(off, 0, 0), 0xFFFFFF);
                IVertexBuilder vw = buf.getBuffer(RenderType.entityCutout(T_WHITE));
                c.box(vw, l0, vt - 0.22f, 0.405f, l0 + half - 0.02f, vt - 0.1f, 0.595f, shift(-off, 0, 0), tint == 0xFFFFFF ? 0xE87D1E : tint);
                c.box(vw, l0 + half + 0.02f, vt - 0.22f, 0.405f, l1, vt - 0.1f, 0.595f, shift(off, 0, 0), tint == 0xFFFFFF ? 0xE87D1E : tint);
                break;
            }
            case "bariera": {
                float hv = Math.min(H, 1f);
                c.box(vp, 0.02f, 0f, 0.3f, 0.5f, hv * 0.9f, 0.7f, null, 0xFFFFFF);
                float pv = hv * 0.75f;
                float ang = (float) Math.toRadians(85) * e;
                c.box(v, 0.4f, pv - 0.08f, 0.43f, W, pv + 0.08f, 0.57f, lift(0.4f, pv, ang), 0xFFFFFF);
                break;
            }
            case "industriala": {
                float drumB = H - 0.3f;
                float vBottom = vb + (drumB - vb) * e;
                IVertexBuilder vpp = vp;
                c.box(vpp, l0, drumB, 0.3f, l1, H - 0.02f, 0.7f, null, 0xB8BEC9);
                if (drumB - vBottom > 0.03f) c.box(v, l0, vBottom, 0.42f, l1, drumB, 0.58f, null, 0xFFFFFF);
                break;
            }
            case "securizata": {
                float e1 = clamp01(e / 0.25f);
                float e2 = ease(clamp01((e - 0.25f) / 0.75f));
                float out = 0.3f * ease(e1) * s;
                float off = e2 * (W - 0.28f);
                c.box(v, l0, vb, 0.4f, l1, H - 0.14f, 0.6f, shift(off, 0, out), 0xFFFFFF);
                break;
            }
            default:
                break;
        }
        // LED de stare pe stalpul din stanga (luminos, indiferent de lumina)
        IVertexBuilder vw = buf.getBuffer(RenderType.entityCutout(T_WHITE));
        c.full = true;
        int led = lamp(g, now);
        c.box(vw, 0.02f, Math.max(0.2f, H - 0.4f), 0.3f, 0.12f, Math.max(0.3f, H - 0.28f), 0.7f, null, led);
        ps.popPose();
        buf.endBatch(RenderType.entityCutout(T_POST));
        buf.endBatch(RenderType.entityCutout(tex));
        buf.endBatch(RenderType.entityCutout(T_WHITE));
    }

    private static int lightAt(Minecraft mc, G g) {
        int cx = (g.x0 + g.x1) / 2;
        int cz = (g.z0 + g.z1) / 2;
        int bl = 0;
        int sl = 0;
        int[][] ps = {{cx, g.y1 + 1, cz}, {cx + 1, g.y0, cz}, {cx - 1, g.y0, cz}, {cx, g.y0, cz + 1}, {cx, g.y0, cz - 1}};
        for (int[] q : ps) {
            BlockPos bp = new BlockPos(q[0], q[1], q[2]);
            bl = Math.max(bl, mc.level.getBrightness(LightType.BLOCK, bp));
            sl = Math.max(sl, mc.level.getBrightness(LightType.SKY, bp));
        }
        return LightTexture.pack(bl, sl);
    }

    public static final class GateEvents {
        @SubscribeEvent
        public void onWorld(RenderWorldLastEvent e) {
            if (GATES.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();
            MatrixStack ps = e.getMatrixStack();
            IRenderTypeBuffer.Impl buf = mc.renderBuffers().bufferSource();
            String dim = mc.level.dimension().location().toString();
            long now = System.currentTimeMillis();
            int n = 0;
            for (G g : GATES.values()) {
                if (!g.dim.equals(dim)) continue;
                double dx = (g.x0 + g.x1) / 2.0 - cam.x;
                double dz = (g.z0 + g.z1) / 2.0 - cam.z;
                if (dx * dx + dz * dz > 140.0 * 140.0) continue;
                if (++n > 40) break;
                drawGate(g, now, ps, buf, cam, lightAt(mc, g));
            }
        }

        @SubscribeEvent
        public void onHud(RenderGameOverlayEvent.Post e) {
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || remAt == 0) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            long now = System.currentTimeMillis();
            long dt = now - remAt;
            if (dt > 1800) {
                remAt = 0;
                return;
            }
            GuiGraphics g = new GuiGraphics(e.getMatrixStack());
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            float a = dt > 1400 ? 1f - (dt - 1400) / 400f : 1f;
            int al = Math.max(0, Math.min(255, Math.round(235 * a)));
            float w = 170f;
            float x = (sw - w) / 2f;
            float y = sh - 60f;
            Gfx.rrect(g, x, y, w, 20, 8, (al << 24) | 0x15202F, (al << 24) | 0x0A101A);
            int led = remOk ? 0x35D07F : 0xE23B3B;
            boolean on = (dt / 120) % 2 == 0 || dt > 700;
            Gfx.rrect(g, x + 8, y + 6, 8, 8, 4, ((on ? al : al / 3) << 24) | led);
            Gfx.text(g, remMsg.length() > 30 ? remMsg.substring(0, 30) : remMsg, x + 22, y + 6, 7.2f, FTheme.TEXT, 0, true, 0f);
            if (remBat >= 0) Gfx.text(g, remBat + "%", x + w - 8, y + 6, 7.2f, remBat <= 15 ? FTheme.DANGER : FTheme.MUTED, 2, true, 0f);
        }
    }
}
