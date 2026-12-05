package ro.solarstudios.flowcity.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;
import ro.solarstudios.flowcity.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Fundalul meniului. Scenele sunt imagini PNG puse de administrator in config/flowcity/menu/ (scene1.png, scene2.png...
 * sau orice scene*.png); se schimba lent cu fade. Daca nu exista, se foloseste imaginea inclusa in mod
 * (textures/gui/menu_bg.png); daca nici aceasta lipseste (sau background="gradient" in config), se deseneaza din cod un
 * gradient discret. Efecte: miscare lenta (zoom/pan), paralaxa mica dupa mouse, tent de lizibilitate, particule fine.
 */
public final class SceneBackground {
    private static final ResourceLocation BUNDLED = new ResourceLocation("flowcitycore", "textures/gui/menu_bg.png");
    private static final String BUNDLED_PATH = "/assets/flowcitycore/textures/gui/menu_bg.png";
    private static final int BUNDLED_W = 1280;
    private static final int BUNDLED_H = 678;
    private static final int MAX_SCENES = 6;
    private static final int MAX_SIDE = 4096;
    private static final float HOLD = 20f;
    private static final float FADE = 2.5f;

    private static final class Scene {
        final ResourceLocation tex;
        final int w;
        final int h;

        Scene(ResourceLocation tex, int w, int h) {
            this.tex = tex;
            this.w = w;
            this.h = h;
        }
    }

    private static List<Scene> scenes;
    private static boolean bundledOk;
    private static String note = "";

    /** false = fara miscare si fara particule (Performance Mode / animatia oprita din Settings). */
    public static boolean animate = true;

    private float mx;
    private float my;
    private final long born = System.currentTimeMillis();
    private final float[] quad = new float[8];

    /** Folderul scenelor (creat la prima pornire). */
    public static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve("flowcity").resolve("menu");
    }

    /** Cate scene personalizate s-au incarcat (pentru bara de stare / diagnostic). */
    public static int customCount() {
        return scenes == null ? 0 : scenes.size();
    }

    public static String note() {
        return note;
    }

    /** Fisierele scene*.png valide din folder, ordonate dupa nume (logica de selectie fara OpenGL). */
    public static List<Path> sceneFiles(Path folder) {
        List<Path> out = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(folder)) {
            for (Path p : ds) {
                String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                if (n.startsWith("scene") && n.endsWith(".png") && Files.isRegularFile(p)) out.add(p);
            }
        } catch (IOException | RuntimeException ignored) {
            // fara folder / fara scene
        }
        Collections.sort(out);
        if (out.size() > MAX_SCENES) return new ArrayList<>(out.subList(0, MAX_SCENES));
        return out;
    }

    private static void load() {
        scenes = new ArrayList<>();
        bundledOk = SceneBackground.class.getResourceAsStream(BUNDLED_PATH) != null;
        Path d = dir();
        try {
            Files.createDirectories(d);
        } catch (IOException | RuntimeException ignored) {
            // nu e critic
        }
        Minecraft mc = Minecraft.getInstance();
        int i = 0;
        for (Path p : sceneFiles(d)) {
            try (InputStream in = Files.newInputStream(p)) {
                NativeImage img = NativeImage.read(in);
                int w = img.getWidth();
                int h = img.getHeight();
                if (w < 64 || h < 64 || w > MAX_SIDE || h > MAX_SIDE) {
                    img.close();
                    note = p.getFileName() + ": dimensiune nepotrivita (" + w + "x" + h + ", maxim " + MAX_SIDE + ")";
                    continue;
                }
                ResourceLocation rl = mc.getTextureManager().register("flowcity_scene_" + (i++), new DynamicTexture(img));
                scenes.add(new Scene(rl, w, h));
            } catch (IOException | RuntimeException e) {
                note = p.getFileName() + ": nu se poate citi (" + e.getClass().getSimpleName() + ")";
            }
        }
    }

    public void mouse(float x, float y, int w, int h) {
        if (!animate) return;
        mx += ((x / Math.max(1, w) - 0.5f) - mx) * 0.04f;
        my += ((y / Math.max(1, h) - 0.5f) - my) * 0.04f;
    }

    public void render(GuiGraphics g, int w, int h) {
        if (scenes == null) load();
        float t = animate ? (System.currentTimeMillis() - born) / 1000f : 0f;
        boolean gradient = "gradient".equalsIgnoreCase(String.valueOf(MenuConfig.get().background));
        if (!scenes.isEmpty() && !gradient) {
            float cycle = HOLD + FADE;
            int n = scenes.size();
            float pos = t / cycle;
            int cur = ((int) pos) % n;
            float within = (pos - (int) pos) * cycle;
            drawScene(g, scenes.get(cur), w, h, t, 1f);
            if (n > 1 && within > HOLD) {
                drawScene(g, scenes.get((cur + 1) % n), w, h, t, (within - HOLD) / FADE);
            }
        } else if (bundledOk && !gradient) {
            drawScene(g, new Scene(BUNDLED, BUNDLED_W, BUNDLED_H), w, h, t, 1f);
        } else {
            drawGradient(g, w, h, t);
        }
        overlay(g, w, h);
        if (animate) particles(g, w, h, t);
    }

    private void drawScene(GuiGraphics g, Scene s, int w, int h, float t, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, s.tex);
        float cover = Math.max(w / (float) s.w, h / (float) s.h);
        float scale = cover * (1.10f + 0.015f * (float) Math.sin(t * 0.06));
        float dx = (float) Math.sin(t * 0.04) * w * 0.012f - mx * w * 0.018f;
        float dy = (float) Math.cos(t * 0.031) * h * 0.008f - my * h * 0.012f;
        g.pose().pushPose();
        g.pose().translate(w / 2f + dx, h / 2f + dy, 0);
        g.pose().scale(scale, scale, 1f);
        g.blit(s.tex, -s.w / 2, -s.h / 2, 0f, 0f, s.w, s.h, s.w, s.h);
        g.pose().popPose();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private void drawGradient(GuiGraphics g, int w, int h, float t) {
        Gfx.rrect(g, 0, 0, w, h, 0f, 0xFF0A1626, 0xFF050B14);
        float cx = w * (0.62f + 0.04f * (float) Math.sin(t * 0.05));
        Gfx.disc(g, cx, h * 0.38f, Math.max(w, h) * 0.55f, 0x2238C8E8, 0x0038C8E8, 0, 0);
        Gfx.disc(g, w * 0.15f, h * 0.95f, Math.max(w, h) * 0.45f, 0x1CFF8A3D, 0x00FF8A3D, 0, 0);
    }

    /** Tent: mai intunecat in stanga (meniu) si sus/jos, ca textul sa ramana lizibil peste orice captura. */
    private void overlay(GuiGraphics g, int w, int h) {
        Gfx.rrect(g, 0, 0, w, h, 0f, 0x3C050B16);
        int bands = 32;
        for (int i = 0; i < bands; i++) {
            float k = 1f - i / (float) bands;
            int a = (int) (190 * k * k);
            Gfx.rrect(g, i * w / (float) bands, 0, w / (float) bands + 1f, h, 0f, (a << 24) | 0x050B16);
        }
        Gfx.rrect(g, 0, 0, w, 70, 0f, 0x90020610, 0x00020610);
        Gfx.rrect(g, 0, h - 90, w, 90, 0f, 0x00020610, 0xB0020610);
    }

    /** Particule foarte fine (praf de lumina), pozitii deterministe din timp: fara stare, fara alocari. */
    private void particles(GuiGraphics g, int w, int h, float t) {
        for (int i = 0; i < 26; i++) {
            float sx = frac(i * 0.6180339f + 0.13f);
            float sy = frac(i * 0.7548776f + 0.41f);
            float sp = 0.004f + 0.006f * frac(i * 0.3247f);
            float x = ((sx + t * sp * 0.6f + (float) Math.sin(t * 0.2f + i) * 0.01f) % 1f) * w;
            float y = (1f - ((sy + t * sp) % 1f)) * h;
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (0.6f + frac(i * 0.91f)) + i);
            float r = 0.7f + frac(i * 0.37f) * 1.1f;
            int col = i % 5 == 0 ? 0x00FF8A3D : 0x0038C8E8;
            Gfx.disc(g, x, y, r, ((int) (26 + 40 * tw) << 24) | col);
        }
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }
}
