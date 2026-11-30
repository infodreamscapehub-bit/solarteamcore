package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import ro.solarstudios.flowcity.cars.VehicleApi;

/**
 * Previzualizare 3D REALA: instanta temporara (neadaugata in lume) a vehiculului, desenata cu randatorul de entitati direct in GUI
 * (ca ecranul de inventar), cu rotire, zoom si culoarea/rotile/motorul aplicate pe API-ul modului. Daca randarea esueaza pentru un
 * tip, intoarce false si ecranul foloseste ilustratia 2D (niciodata crash).
 */
public final class VehiclePreview {
    private static final Map<String, Entity> CACHE = new HashMap<>();
    private static final Map<String, String> LAST = new HashMap<>();
    private static final Set<String> BROKEN = new HashSet<>();

    private VehiclePreview() {}

    private static Entity entity(String type) {
        Entity e = CACHE.get(type);
        Minecraft mc = Minecraft.getInstance();
        if (e != null && e.level() == mc.level) return e;
        if (mc.level == null) return null;
        EntityType<?> t = EntityType.byString(type).orElse(null);
        if (t == null) return null;
        e = t.create(mc.level);
        if (e != null) CACHE.put(type, e);
        return e;
    }

    public static void clear() {
        CACHE.clear();
        LAST.clear();
        BROKEN.clear();
    }

    public static boolean draw(GuiGraphics g, String type, JsonObject caps, JsonObject cfg, float x, float y, float w, float h, float yaw, float pitch, float zoom) {
        if (BROKEN.contains(type)) return false;
        try {
            String sig = cfg == null ? "" : cfg.toString();
            boolean changed = !sig.equals(LAST.get(type));
            if (changed) CACHE.remove(type); // instanta noua: orice optiune scoasa revine la starea de serie
            Entity e = entity(type);
            if (e == null) return false;
            if (changed) {
                LAST.put(type, sig);
                if (cfg != null) VehicleApi.apply(e, cfg, caps);
            }
            Matrix4f m = g.pose().last().pose();
            float sc = m.m00();
            int x0 = Math.round(m.m30() + x * sc);
            int y0 = Math.round(m.m31() + y * sc);
            int x1 = Math.round(m.m30() + (x + w) * sc);
            int y1 = Math.round(m.m31() + (y + h) * sc);
            float size = (float) Math.max(0.5, Math.max(e.getBbWidth(), Math.max(e.getBbHeight() * 1.4f, 1.0f)));
            float scale = Math.min(w, h) * 0.62f / size * zoom;
            g.enableScissor(x0, y0, x1, y1);
            g.pose().pushPose();
            g.pose().translate(x + w / 2f, y + h * 0.66f, 150.0);
            g.pose().mulPoseMatrix(new Matrix4f().scaling(scale, scale, -scale));
            g.pose().mulPose(new Quaternionf().rotateZ((float) Math.PI));
            g.pose().mulPose(Axis.XP.rotationDegrees(pitch));
            g.pose().mulPose(Axis.YP.rotationDegrees(yaw));
            com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
            EntityRenderDispatcher d = Minecraft.getInstance().getEntityRenderDispatcher();
            d.setRenderShadow(false);
            MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();
            final Entity fe = e;
            RenderSystem.runAsFancy(() -> d.render(fe, 0.0, 0.0, 0.0, 0.0f, 1.0f, g.pose(), buf, LightTexture.FULL_BRIGHT));
            buf.endBatch();
            d.setRenderShadow(true);
            g.pose().popPose();
            g.disableScissor();
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
            return true;
        } catch (Throwable t) {
            BROKEN.add(type);
            try {
                g.disableScissor();
            } catch (Throwable ignored) {
                // nimic
            }
            return false;
        }
    }
}
