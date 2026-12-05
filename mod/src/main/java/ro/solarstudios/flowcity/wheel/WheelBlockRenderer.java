package ro.solarstudios.flowcity.wheel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Randarea 3D a Rotii Norocului: piedestal cu panou, stalp, roata cu segmente colorate dupa premiile reale, lumini care
 * alearga, fanion rosu. Totul din patrulatere colorate (fara modele), deci nu depinde de texturi decat de una alba.
 */
public class WheelBlockRenderer implements BlockEntityRenderer<WheelBlockEntity> {
    private static final ResourceLocation WHITE = new ResourceLocation("flowcitycore", "textures/misc/white.png");
    private static final int FULL = 0xF000F0;
    private static final float CY = 1.78f;   // inaltimea centrului rotii
    private static final float R = 1.0f;     // raza segmentelor
    private static final float T = 0.06f;    // jumatate din grosime
    private static final int GOLD = 0xFFD9A93A;
    private static final int GOLD_D = 0xFF8A6418;
    private static final int DARK = 0xFF0A0E16;
    private static final int CYAN = 0xFF22D3C5;
    private static final int[] FALLBACK = {0x3B2F63, 0x0F5C5E, 0x6B3A1E, 0x1E4C7A, 0x5E1F3F, 0x4A5A14};

    private final Font font;

    public WheelBlockRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(WheelBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 80;
    }

    @Override
    public void render(WheelBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        BlockState st = be.getBlockState();
        Direction f = st.hasProperty(HorizontalDirectionalBlock.FACING) ? st.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        long now = System.currentTimeMillis();
        WheelFx.ensureInfo();
        WheelFx.Anim a = WheelFx.get(be.getBlockPos());
        List<WheelState.Prize> prizes = WheelState.prizes;
        int n = prizes.size() >= 2 ? prizes.size() : 12;
        double theta = WheelFx.angle(a, now);
        boolean spin = WheelFx.spinning(a, now);
        boolean win = WheelFx.showingWinner(a, now);

        // clic-uri pe masura ce fanionul trece peste segmente
        if (spin) {
            double seg = 360.0 / n;
            int sg = (int) Math.floor((((-theta) % 360.0) + 360.0) % 360.0 / seg);
            if (sg != a.lastSeg) {
                if (a.lastSeg >= 0 && Minecraft.getInstance().level != null) {
                    double rem = Math.max(0.0, (a.end - now) / (double) Math.max(1L, a.end - a.start));
                    float pitch = 1.1f + (float) (1.0 - rem) * 0.8f;
                    Minecraft.getInstance().level.playLocalSound(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 1.8,
                        be.getBlockPos().getZ() + 0.5, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.35f, pitch, false);
                }
                a.lastSeg = sg;
            }
        }

        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        PoseStack.Pose p = ps.last();

        // ordinea conteaza: tot ce scrie in `vc` vine inaintea textului (fontul schimba bufferul activ)
        pedestal(vc, p, light);
        pointer(vc, p);
        wheel(vc, p, ps, buf, prizes, n, theta, spin, win, a, now);
        ps.popPose();

        // textul panoului (pe un strat separat, ca sa nu se amestece cu geometria)
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
        sign(ps, buf, a, win);
        ps.popPose();
    }

    // ------------------------------------------------------------------ geometrie

    private static void v(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, int c, int light, float nx, float ny, float nz) {
        vc.vertex(p.pose(), x, y, z).color((c >> 16) & 255, (c >> 8) & 255, c & 255, 255).uv(0.5f, 0.5f)
            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.normal(), nx, ny, nz).endVertex();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, int c, int light, float nx, float ny, float nz,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4) {
        v(vc, p, x1, y1, z1, c, light, nx, ny, nz);
        v(vc, p, x2, y2, z2, c, light, nx, ny, nz);
        v(vc, p, x3, y3, z3, c, light, nx, ny, nz);
        v(vc, p, x4, y4, z4, c, light, nx, ny, nz);
    }

    private static void box(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int c, int light) {
        quad(vc, p, c, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, p, c, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(vc, p, c, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(vc, p, c, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, p, c, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(vc, p, c, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    private void pedestal(VertexConsumer vc, PoseStack.Pose p, int light) {
        box(vc, p, -0.47f, 0.00f, -0.40f, 0.47f, 0.08f, 0.45f, GOLD, light);         // placa de baza
        box(vc, p, -0.42f, 0.08f, -0.34f, 0.42f, 0.55f, 0.38f, DARK, light);         // corpul panoului
        box(vc, p, -0.45f, 0.55f, -0.37f, 0.45f, 0.62f, 0.41f, GOLD, light);         // cornisa
        box(vc, p, -0.40f, 0.12f, 0.381f, -0.35f, 0.51f, 0.387f, CYAN, FULL);        // benzi laterale
        box(vc, p, 0.35f, 0.12f, 0.381f, 0.40f, 0.51f, 0.387f, CYAN, FULL);
        box(vc, p, -0.09f, 0.62f, -0.20f, 0.09f, CY, -0.085f, 0xFF171D2B, light);    // stalpul din spatele rotii
        box(vc, p, -0.16f, 0.62f, -0.24f, 0.16f, 0.72f, -0.06f, GOLD_D, light);      // soclul stalpului
    }

    private void pointer(VertexConsumer vc, PoseStack.Pose p) {
        float z = T + 0.075f;
        float top = CY + R + 0.16f;
        float tip = CY + R - 0.13f;
        quad(vc, p, 0xFFE2453F, FULL, 0, 0, 1, -0.075f, top, z, 0.075f, top, z, 0.0f, tip, z, 0.0f, tip, z);
        quad(vc, p, GOLD, FULL, 0, 0, 1, -0.09f, top + 0.03f, z - 0.004f, 0.09f, top + 0.03f, z - 0.004f, 0.075f, top, z - 0.004f, -0.075f, top, z - 0.004f);
    }

    private static float px(double a, float r, int side) {
        return (float) (Math.sin(a) * r) * side;
    }

    private static float py(double a, float r) {
        return (float) (Math.cos(a) * r);
    }

    /** Sector inelar (de la r0 la r1, unghiuri a0..a1 in radiani, sens orar de sus) pe fata fata (side=1) sau spate (side=-1). */
    private static void sector(VertexConsumer vc, PoseStack.Pose p, float r0, float r1, double a0, double a1, float z, int side, int c, int light) {
        int steps = Math.max(1, (int) Math.ceil(Math.toDegrees(a1 - a0) / 12.0));
        for (int s = 0; s < steps; s++) {
            double b0 = a0 + (a1 - a0) * s / steps;
            double b1 = a0 + (a1 - a0) * (s + 1) / steps;
            quad(vc, p, c, light, 0, 0, side,
                px(b0, r0, side), CY + py(b0, r0), z, px(b0, r1, side), CY + py(b0, r1), z,
                px(b1, r1, side), CY + py(b1, r1), z, px(b1, r0, side), CY + py(b1, r0), z);
        }
    }

    private static void disc(VertexConsumer vc, PoseStack.Pose p, float r, float z, int c, int light, int side) {
        int k = 14;
        for (int i = 0; i < k; i += 1) {
            double a0 = Math.PI * 2 * i / k;
            double a1 = Math.PI * 2 * (i + 1) / k;
            quad(vc, p, c, light, 0, 0, side, 0f, CY, z, px(a0, r, side), CY + py(a0, r), z, px(a1, r, side), CY + py(a1, r), z, px(a1, r, side), CY + py(a1, r), z);
        }
    }

    private void wheel(VertexConsumer vc, PoseStack.Pose p, PoseStack ps, MultiBufferSource buf, List<WheelState.Prize> prizes, int n,
                       double theta, boolean spin, boolean win, WheelFx.Anim a, long now) {
        double seg = Math.PI * 2 / n;
        double th = Math.toRadians(theta);
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 140.0);
        for (int i = 0; i < n; i++) {
            int base = prizes.size() >= 2 ? (prizes.get(i).color & 0xFFFFFF) : FALLBACK[i % FALLBACK.length];
            int col = mix(base, 0x000000, i % 2 == 0 ? 0.28f : 0.5f);
            if (win && i == a.index) col = mix(base, 0xFFFFFF, 0.25f + 0.35f * pulse);
            double a0 = th + i * seg;
            double a1 = a0 + seg;
            sector(vc, p, 0.17f, R, a0, a1, T, 1, col, FULL);
            sector(vc, p, 0.17f, R, a0, a1, -T, -1, col, FULL);
            // despartitoare aurii
            float w = 0.012f;
            float dx = (float) Math.cos(a0) * w;
            float dy = (float) -Math.sin(a0) * w;
            quad(vc, p, GOLD, FULL, 0, 0, 1,
                px(a0, 0.17f, 1) - dx, CY + py(a0, 0.17f) - dy, T + 0.004f, px(a0, R, 1) - dx, CY + py(a0, R) - dy, T + 0.004f,
                px(a0, R, 1) + dx, CY + py(a0, R) + dy, T + 0.004f, px(a0, 0.17f, 1) + dx, CY + py(a0, 0.17f) + dy, T + 0.004f);
        }
        // margine: inel auriu fata/spate + banda exterioara
        sector(vc, p, R, R + 0.075f, 0, Math.PI * 2, T + 0.012f, 1, GOLD, FULL);
        sector(vc, p, R, R + 0.075f, 0, Math.PI * 2, -T - 0.012f, -1, GOLD, FULL);
        int bands = 40;
        for (int i = 0; i < bands; i++) {
            double b0 = Math.PI * 2 * i / bands;
            double b1 = Math.PI * 2 * (i + 1) / bands;
            float r = R + 0.075f;
            float x0 = (float) Math.sin(b0) * r;
            float y0 = CY + (float) Math.cos(b0) * r;
            float x1 = (float) Math.sin(b1) * r;
            float y1 = CY + (float) Math.cos(b1) * r;
            float zz = T + 0.012f;
            quad(vc, p, GOLD_D, FULL, 0, 1, 0, x0, y0, -zz, x1, y1, -zz, x1, y1, zz, x0, y0, zz);
        }
        // butuc
        disc(vc, p, 0.17f, T + 0.02f, GOLD, FULL, 1);
        disc(vc, p, 0.095f, T + 0.03f, CYAN, FULL, 1);
        disc(vc, p, 0.17f, -T - 0.02f, GOLD, FULL, -1);
        // becuri pe margine (alearga in timpul rotirii)
        int lamps = 28;
        long phase = now / (spin ? 70 : 380);
        for (int i = 0; i < lamps; i++) {
            double la = Math.PI * 2 * i / lamps;
            boolean on = spin ? ((i + phase) % 3 == 0) : ((i + phase) % 2 == 0);
            if (win) on = ((i + now / 120) % 2 == 0);
            int lc = on ? 0xFFFFE9A6 : 0xFF6B4D12;
            float cx = (float) Math.sin(la) * (R + 0.04f);
            float cy = CY + (float) Math.cos(la) * (R + 0.04f);
            box(vc, p, cx - 0.032f, cy - 0.032f, T + 0.012f, cx + 0.032f, cy + 0.032f, T + 0.05f, lc, FULL);
        }

        // numele premiilor pe segmente (doar cand sunt cel mult 16, ca sa ramana lizibile)
        if (prizes.size() >= 2 && prizes.size() <= 16) {
            for (int i = 0; i < n; i++) {
                double ac = Math.toDegrees(th + (i + 0.5) * seg);
                String name = prizes.get(i).name;
                if (name.length() > 11) name = name.substring(0, 10) + ".";
                ps.pushPose();
                ps.translate(0.0, CY, T + 0.02);
                ps.mulPose(Axis.ZP.rotationDegrees((float) (90.0 - ac)));
                float s = 0.0085f;
                ps.scale(s, -s, s);
                Matrix4f m = ps.last().pose();
                font.drawInBatch(name, 0.17f / s + 4f, -4f, 0xFFFFFFFF, false, m, buf, Font.DisplayMode.NORMAL, 0, FULL);
                ps.popPose();
            }
        }
    }

    // ------------------------------------------------------------------ panou

    private static String left(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + (s % 60) + "s";
        return s + "s";
    }

    private void centered(PoseStack ps, MultiBufferSource buf, String text, float y, float scale, int color) {
        ps.pushPose();
        ps.translate(0.0, y, 0.39);
        ps.scale(scale, -scale, scale);
        float w = font.width(text);
        font.drawInBatch(text, -w / 2f, 0f, color, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, FULL);
        ps.popPose();
    }

    private void sign(PoseStack ps, MultiBufferSource buf, WheelFx.Anim a, boolean win) {
        centered(ps, buf, "ROATA NOROCULUI", 0.49f, 0.0062f, 0xFFF5C451);
        centered(ps, buf, "FLOWCITY CASINO", 0.40f, 0.0043f, 0xFF9FB4CC);
        String line;
        int color;
        if (win) {
            centered(ps, buf, a.who + " a câștigat", 0.325f, 0.0046f, 0xFFFFFFFF);
            String pz = a.prize.length() > 22 ? a.prize.substring(0, 21) + "." : a.prize;
            centered(ps, buf, pz, 0.235f, 0.0058f, 0xFFF5C451);
            return;
        }
        if (WheelState.prizes.isEmpty()) {
            line = "se încarcă...";
            color = 0xFF9FB4CC;
        } else if (!WheelState.enabled) {
            line = "DEZACTIVATĂ";
            color = 0xFFE2453F;
        } else if (WheelState.cooldownLeft() > 0) {
            line = "revii în " + left(WheelState.cooldownLeft());
            color = 0xFFE9A23B;
        } else {
            line = WheelState.cost > 0 ? "ACTIVĂ · " + (long) WheelState.cost + "$" : "ACTIVĂ · GRATIS";
            color = 0xFF5FD38D;
        }
        centered(ps, buf, line, 0.27f, 0.0055f, color);
        centered(ps, buf, "click = învârte", 0.17f, 0.0036f, 0xFF63768B);
    }
}
