package ro.solarstudios.flowcity.gps;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.client.renderer.BiomeColors;

/**
 * Culoarea „reala" a unui bloc vazut de sus, pentru harta GPS: media pixelilor texturii fetei de sus din atlasul de blocuri
 * (ponderata cu alpha, primul cadru la texturile animate), inmultita cu nuanta biomului (iarba, frunze, apa) prin BlockColors.
 * Media se calculeaza o singura data pe BlockState (cache); nuanta se cere la fiecare bloc, pentru ca depinde de pozitie.
 * Doar pe client si doar pe thread-ul de randare/tick (modelele si BlockColors nu sunt sigure pe alt thread).
 */
final class MapColors {
    private MapColors() {}

    /** {rgb fara nuanta (sau -1), index de nuanta (sau -1)}. */
    private static final Map<BlockState, int[]> CACHE = new HashMap<>();
    private static final RandomSource RAND = RandomSource.create(42L);

    /** Golit la schimbarea lumii/serverului (pachetele de resurse se pot schimba intre timp). */
    static void clear() {
        CACHE.clear();
    }

    /** Culoarea de sus a blocului (0xRRGGBB), cu nuanta biomului; -1 daca nu se poate afla (atunci se foloseste culoarea de harta). */
    static int top(BlockState st, BlockAndTintGetter w, BlockPos pos) {
        int[] e = CACHE.get(st);
        if (e == null) {
            e = compute(st);
            CACHE.put(st, e);
        }
        if (e[0] < 0) return -1;
        if (e[1] < 0) return e[0];
        int tint;
        try {
            tint = Minecraft.getInstance().getBlockColors().getColor(st, w, pos, e[1]);
        } catch (RuntimeException ex) {
            tint = -1;
        }
        return tint == -1 ? e[0] : mul(e[0], tint);
    }

    /** Culoarea apei din biom (0xRRGGBB). */
    static int water(BlockAndTintGetter w, BlockPos pos) {
        try {
            return BiomeColors.getAverageWaterColor(w, pos) & 0xFFFFFF;
        } catch (RuntimeException ex) {
            return 0x3F76E4;
        }
    }

    private static int[] compute(BlockState st) {
        try {
            BakedModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(st);
            if (m == null) return new int[] {-1, -1};
            RAND.setSeed(42L);
            List<BakedQuad> up = m.getQuads(st, Direction.UP, RAND);
            BakedQuad pick = up.isEmpty() ? null : up.get(0);
            if (pick == null) {
                RAND.setSeed(42L);
                List<BakedQuad> any = m.getQuads(st, null, RAND);
                for (BakedQuad q : any) {
                    if (q.getDirection() == Direction.UP) {
                        pick = q;
                        break;
                    }
                    if (pick == null) pick = q;
                }
            }
            TextureAtlasSprite sp = pick != null ? pick.getSprite() : m.getParticleIcon();
            int tint = pick != null && pick.isTinted() ? pick.getTintIndex() : -1;
            int avg = average(sp);
            return new int[] {avg, avg < 0 ? -1 : tint};
        } catch (RuntimeException ex) {
            return new int[] {-1, -1};
        }
    }

    /** Media RGB a primului cadru, ponderata cu alpha; -1 daca textura e (aproape) complet transparenta. */
    private static int average(TextureAtlasSprite sp) {
        if (sp == null) return -1;
        net.minecraft.client.renderer.texture.SpriteContents sc = sp.contents();
        com.mojang.blaze3d.platform.NativeImage img = sc.getOriginalImage();
        if (img == null) return -1;
        int w = Math.min(sc.width(), img.getWidth());
        int h = Math.min(sc.height(), img.getHeight());
        if (w <= 0 || h <= 0) return -1;
        long r = 0;
        long g = 0;
        long b = 0;
        long a = 0;
        int step = Math.max(1, Math.max(w, h) / 32);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int p = img.getPixelRGBA(x, y); // ABGR, primul cadru e in coltul stanga-sus
                int al = (p >>> 24) & 255;
                if (al < 16) continue;
                r += (long) (p & 255) * al;
                g += (long) ((p >> 8) & 255) * al;
                b += (long) ((p >> 16) & 255) * al;
                a += al;
            }
        }
        if (a <= 0) return -1;
        return (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
    }

    private static int mul(int c, int t) {
        int r = ((c >> 16) & 255) * ((t >> 16) & 255) / 255;
        int g = ((c >> 8) & 255) * ((t >> 8) & 255) / 255;
        int b = (c & 255) * (t & 255) / 255;
        return (r << 16) | (g << 8) | b;
    }
}
