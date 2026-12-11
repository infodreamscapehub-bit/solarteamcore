package ro.solarstudios.flowcity.maps.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.gui.FullMapScreen;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import org.joml.Matrix4f;

public class MinimapOverlay {
    private static final ResourceLocation MAP_ICONS = new ResourceLocation("textures/map/map_icons.png");
    private static final ResourceLocation WAYPOINT_ICONS = new ResourceLocation("flowcitycore", "textures/maps/waypoint_icons.png");
    public static float minimapScale = 1.5f;
    public static boolean hideOutsideWaypoints = false;
    private static double currentZoomScale = 1.5;
    private static final File CONFIG_FILE = new File(Minecraft.getInstance().gameDirectory, "config/emaps-client.properties");

    public static void loadConfig() {
        if (CONFIG_FILE.exists()) {
            Properties props = new Properties();
            try (BufferedReader reader = Files.newBufferedReader(CONFIG_FILE.toPath(), StandardCharsets.UTF_8);){
                props.load(reader);
                String scaleStr = props.getProperty("minimapScale", "1.5");
                minimapScale = Float.parseFloat(scaleStr);
                String hideStr = props.getProperty("hideOutsideWaypoints", "false");
                hideOutsideWaypoints = Boolean.parseBoolean(hideStr);
                String hideFullMapStr = props.getProperty("hideFullMapWaypoints", "false");
                ClientAccess.hideFullMapWaypoints = Boolean.parseBoolean(hideFullMapStr);
                String hideMinimapStr = props.getProperty("hideMinimapWaypoints", "false");
                ClientAccess.hideMinimapWaypoints = Boolean.parseBoolean(hideMinimapStr);
                ClientZoneCache.setZonesVisible(Boolean.parseBoolean(props.getProperty("zonesVisible", "false")));
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    public static void saveConfig() {
        Properties props = new Properties();
        props.setProperty("minimapScale", String.valueOf(minimapScale));
        props.setProperty("hideOutsideWaypoints", String.valueOf(hideOutsideWaypoints));
        props.setProperty("hideFullMapWaypoints", String.valueOf(ClientAccess.hideFullMapWaypoints));
        props.setProperty("hideMinimapWaypoints", String.valueOf(ClientAccess.hideMinimapWaypoints));
        props.setProperty("zonesVisible", String.valueOf(ClientZoneCache.zonesVisible()));
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (BufferedWriter writer = Files.newBufferedWriter(CONFIG_FILE.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);){
                props.store(writer, "eMaps Client Settings");
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    public static void renderMinimap(GuiGraphics guiGraphics, float partialTick, int width, int height) {
        ResourceLocation typeKey;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen instanceof FullMapScreen) {
            return;
        }
        ClientAccess.initMapTexture();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        int rawScreenHeight = mc.getWindow().getHeight();
        double resolutionScale = (double)rawScreenHeight / 1080.0;
        float finalScale = (float)(resolutionScale / guiScale) * minimapScale;
        int mapX = 20;
        int mapY = 20;
        int mapW = 240;
        int mapH = 160;
        int centerX = mapX + mapW / 2;
        int centerY = mapY + mapH / 2;
        double targetZoom = 1.65;
        Entity vehicle = player.getVehicle();
        boolean inVehicle = false;
        if (vehicle != null && (typeKey = ForgeRegistries.ENTITY_TYPES.getKey(vehicle.getType())) != null && typeKey.getNamespace().equals("vehicle")) {
            inVehicle = true;
        }
        if (inVehicle) {
            double deltaMovement = Math.sqrt(player.getDeltaMovement().x * player.getDeltaMovement().x + player.getDeltaMovement().z * player.getDeltaMovement().z);
            double speedBlocksPerSec = deltaMovement * 20.0;
            targetZoom = 1.65 - Math.min(1.0, speedBlocksPerSec / 25.0) * 0.7;
        }
        currentZoomScale += (targetZoom - currentZoomScale) * 0.04;
        double zoomScale = currentZoomScale;
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.scale(finalScale, finalScale, 1.0f);
        guiGraphics.enableScissor(Math.round((float)mapX * finalScale), Math.round((float)mapY * finalScale), Math.round((float)(mapX + mapW) * finalScale), Math.round((float)(mapY + mapH) * finalScale));
        double pX = Mth.lerp((double)partialTick, (double)player.xo, (double)player.getX());
        double pZ = Mth.lerp((double)partialTick, (double)player.zo, (double)player.getZ());
        guiGraphics.fill(mapX, mapY, mapX + mapW, mapY + mapH, -15461356);
        if (ClientAccess.cityMapTextureLocation != null) {
            if (ClientAccess.cityMapTexture != null) {
                ClientAccess.cityMapTexture.setFilter(false, false);
            }
            double texPlayerX = (pX - -1024.0) / 2048.0 * 2048.0;
            double texPlayerY = (pZ - -1024.0) / 2048.0 * 2048.0;
            double texW = (double)mapW / zoomScale / 2048.0 * 2048.0;
            double texH = (double)mapH / zoomScale / 2048.0 * 2048.0;
            double u1 = texPlayerX - texW / 2.0;
            double v1 = texPlayerY - texH / 2.0;
            double u2 = u1 + texW;
            double v2 = v1 + texH;
            double overlapU1 = Math.max(0.0, u1);
            double overlapU2 = Math.min(2048.0, u2);
            double overlapV1 = Math.max(0.0, v1);
            double overlapV2 = Math.min(2048.0, v2);
            if (overlapU1 < overlapU2 && overlapV1 < overlapV2) {
                double scaleX = (double)mapW / texW;
                double scaleY = (double)mapH / texH;
                double destX = (double)mapX + (overlapU1 - u1) * scaleX;
                double destY = (double)mapY + (overlapV1 - v1) * scaleY;
                double destW = (overlapU2 - overlapU1) * scaleX;
                double destH = (overlapV2 - overlapV1) * scaleY;
                double srcU = overlapU1;
                double srcV = overlapV1;
                double srcW = overlapU2 - overlapU1;
                double srcH = overlapV2 - overlapV1;
                guiGraphics.pose().pushPose();
                int intDestX = (int)Math.floor(destX);
                int intDestY = (int)Math.floor(destY);
                float fracDestX = (float)(destX - (double)intDestX);
                float fracDestY = (float)(destY - (double)intDestY);
                guiGraphics.pose().translate(fracDestX, fracDestY, 0.0f);
                guiGraphics.blit(ClientAccess.cityMapTextureLocation, intDestX, intDestY, (int)Math.round(destW), (int)Math.round(destH), (float)srcU, (float)srcV, (int)Math.round(srcW), (int)Math.round(srcH), 2048, 2048);
                guiGraphics.pose().popPose();
            }
        }
        if (ClientAccess.activeGPSWaypoint != null) {
            List<Vec3> route = ClientAccess.activeRoute;
            int neonColor = -2080513;
            int outlineColor = -16777216;
            if (route.isEmpty()) {
                double tx = (double)centerX + (ClientAccess.activeGPSWaypoint.x() - pX) * zoomScale;
                double tz = (double)centerY + (ClientAccess.activeGPSWaypoint.z() - pZ) * zoomScale;
                double dx = tx - (double)centerX;
                double dz = tz - (double)centerY;
                double distance = Math.sqrt(dx * dx + dz * dz);
                for (double d = 0.0; d < distance; d += 8.0) {
                    double ratio = d / distance;
                    double dotX = (double)centerX + dx * ratio;
                    double dotZ = (double)centerY + dz * ratio;
                    if (dotX < (double)(mapX - 10) || dotX > (double)(mapX + mapW + 10) || dotZ < (double)(mapY - 10) || dotZ > (double)(mapY + mapH + 10)) continue;
                    guiGraphics.fill((int)dotX - 2, (int)dotZ - 2, (int)dotX + 2, (int)dotZ + 2, outlineColor);
                    guiGraphics.fill((int)dotX - 1, (int)dotZ - 1, (int)dotX + 1, (int)dotZ + 1, neonColor);
                }
            } else {
                Vec3 pPos;
                Vec3 realStart = pPos = new Vec3(pX, player.getY(), pZ);
                if (route.size() >= 3) {
                    Vec3 n0 = route.get(0);
                    Vec3 n1 = route.get(1);
                    double vx = n1.x - n0.x;
                    double vz = n1.z - n0.z;
                    double lenSq = vx * vx + vz * vz;
                    if (lenSq > 0.0) {
                        double wx = pPos.x - n0.x;
                        double wz = pPos.z - n0.z;
                        double t = Math.max(0.0, Math.min(1.0, (wx * vx + wz * vz) / lenSq));
                        Vec3 proj = new Vec3(n0.x + t * vx, pPos.y, n0.z + t * vz);
                        double pdx = proj.x - pPos.x;
                        double pdz = proj.z - pPos.z;
                        if (pdx * pdx + pdz * pdz <= 36.0) {
                            realStart = proj;
                        }
                    }
                }
                MinimapOverlay.drawRouteThick(guiGraphics, route, realStart, centerX, centerY, pX, pZ, zoomScale, 5.0, outlineColor);
                MinimapOverlay.drawRouteThick(guiGraphics, route, realStart, centerX, centerY, pX, pZ, zoomScale, 2.6, neonColor);
                if (route.size() >= 2) {
                    int lastIdx = route.size() - 2;
                    Vec3 p1 = lastIdx == 0 ? realStart : route.get(lastIdx);
                    Vec3 p2 = route.get(lastIdx + 1);
                    double s1X = (double)centerX + (p1.x - pX) * zoomScale;
                    double s1Z = (double)centerY + (p1.z - pZ) * zoomScale;
                    double s2X = (double)centerX + (p2.x - pX) * zoomScale;
                    double s2Z = (double)centerY + (p2.z - pZ) * zoomScale;
                    double dx = s2X - s1X;
                    double dz = s2Z - s1Z;
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    for (double d = 0.0; d < distance; d += 8.0) {
                        double ratio = d / distance;
                        double dotX = s1X + dx * ratio;
                        double dotZ = s1Z + dz * ratio;
                        if (dotX < (double)(mapX - 10) || dotX > (double)(mapX + mapW + 10) || dotZ < (double)(mapY - 10) || dotZ > (double)(mapY + mapH + 10)) continue;
                        guiGraphics.fill((int)dotX - 2, (int)dotZ - 2, (int)dotX + 2, (int)dotZ + 2, outlineColor);
                        guiGraphics.fill((int)dotX - 1, (int)dotZ - 1, (int)dotX + 1, (int)dotZ + 1, neonColor);
                    }
                }
            }
        }
        for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
            boolean isOutside;
            if (ClientAccess.hideMinimapWaypoints && (ClientAccess.activeGPSWaypoint == null || ClientAccess.activeGPSWaypoint.id() != entry.id())) continue;
            double rawWx = (double)centerX + (entry.x() - pX) * zoomScale;
            double rawWz = (double)centerY + (entry.z() - pZ) * zoomScale;
            boolean bl = isOutside = rawWx < (double)(mapX + 10) || rawWx > (double)(mapX + mapW - 10) || rawWz < (double)(mapY + 22) || rawWz > (double)(mapY + mapH - 6);
            if (isOutside && (entry.type() == 1 || entry.type() == 2) || hideOutsideWaypoints && isOutside) continue;
            double wx = Math.max((double)(mapX + 10), Math.min((double)(mapX + mapW - 10), rawWx));
            double wz = Math.max((double)(mapY + 22), Math.min((double)(mapY + mapH - 6), rawWz));
            int color = MinimapOverlay.getWaypointColor(entry);
            MinimapOverlay.drawWaypointIconOrPin(guiGraphics, entry, wx, wz, color, 1.6f);
        }
        if (ClientAccess.activeGPSWaypoint != null) {
            double tx = (double)centerX + (ClientAccess.activeGPSWaypoint.x() - pX) * zoomScale;
            double tz = (double)centerY + (ClientAccess.activeGPSWaypoint.z() - pZ) * zoomScale;
            tx = Math.max((double)(mapX + 12), Math.min((double)(mapX + mapW - 12), tx));
            tz = Math.max((double)(mapY + 24), Math.min((double)(mapY + mapH - 6), tz));
            int color = MinimapOverlay.getWaypointColor(ClientAccess.activeGPSWaypoint);
            float pulse = (float)(Math.sin((double)System.currentTimeMillis() / 150.0) * 0.5 + 0.5);
            float glowRadius = (4.8f + pulse * 2.0f) * 1.6f;
            int glowColor = (int)(80.0f + pulse * 48.0f) << 24 | 0xFF00FF;
            MinimapOverlay.drawRadialGlow(guiGraphics, (float)tx, (float)tz - 12.0f, glowRadius, glowColor);
            MinimapOverlay.drawWaypointIconOrPin(guiGraphics, ClientAccess.activeGPSWaypoint, tx, tz, -6749953, 1.6f);
        }
        guiGraphics.disableScissor();
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)(mapX - 1), (int)(mapY - 1), (int)(mapW + 2), (int)(mapH + 2), (int)0, (int)-12303292);
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)(mapX - 2), (int)(mapY - 2), (int)(mapW + 4), (int)(mapH + 4), (int)0, (int)-12303292);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)centerX, (float)centerY, 0.0f);
        float yRot = Mth.rotLerp((float)partialTick, (float)player.yRotO, (float)player.getYRot());
        guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(yRot + 180.0f));
        Matrix4f matrix = guiGraphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tesselator.getBuilder();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        bufferbuilder.vertex(matrix, 0.0f, -9.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, -8.0f, 7.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, 3.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, -9.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, 3.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 8.0f, 7.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        tesselator.end();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        bufferbuilder.vertex(matrix, 0.0f, -7.0f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, -6.0f, 5.0f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, 1.6f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, -7.0f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 0.0f, 1.6f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        bufferbuilder.vertex(matrix, 6.0f, 5.0f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
        guiGraphics.pose().popPose();
        if (ClientAccess.activeGPSWaypoint != null) {
            int dist = (int)ClientAccess.getDistanceToActiveGPS();
            String distText = "GPS: " + dist + "m - " + ClientAccess.activeGPSWaypoint.cleanName();
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)mapX, (float)(mapY + mapH + 8), 0.0f);
            guiGraphics.pose().scale(1.35f, 1.35f, 1.0f);
            guiGraphics.drawString(mc.font, distText, 0, 0, -6749953, true);
            guiGraphics.pose().popPose();
        }
        poseStack.popPose();
    }

    private static int getWaypointColor(S2C_SyncWaypointsPacket.WaypointEntry entry) {
        String name = entry.name();
        if (name.startsWith("\u00a7") && name.length() >= 2) {
            char code = name.charAt(1);
            switch (code) {
                case '1': {
                    return -16777046;
                }
                case '2': {
                    return -16733696;
                }
                case '3': {
                    return -16733526;
                }
                case '4': {
                    return -8388608;
                }
                case '5': {
                    return -5635926;
                }
                case '6': {
                    return -30669;
                }
                case '7': {
                    return -5592406;
                }
                case '8': {
                    return -11184811;
                }
                case '9': {
                    return -11184641;
                }
                case 'a': {
                    return -13369515;
                }
                case 'b': {
                    return -13382401;
                }
                case 'c': {
                    return -52429;
                }
                case 'd': {
                    return -3394561;
                }
                case 'e': {
                    return -4557;
                }
                case 'f': {
                    return -1;
                }
                case 'g': {
                    return -16711809;
                }
                case 'h': {
                    return -38476;
                }
                case 'i': {
                    return -11861886;
                }
                case 'j': {
                    return -16640;
                }
                case 'p': {
                    return -2354116;
                }
            }
        }
        switch (entry.type()) {
            case 1: {
                return -52429;
            }
            case 2: {
                return -16711800;
            }
        }
        return -13382401;
    }

    private static void drawWaypointIconOrPin(GuiGraphics guiGraphics, S2C_SyncWaypointsPacket.WaypointEntry entry, double x, double y, int color, float pinScale) {
        ItemStack itemStack = ClientAccess.getItemIcon(entry.name());
        if (itemStack != null && !itemStack.isEmpty()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(x, y, 0.0);
            guiGraphics.pose().scale(pinScale * 0.75f, pinScale * 0.75f, 1.0f);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f matrix = guiGraphics.pose().last().pose();
            buffer.vertex(matrix, 1.0f, -7.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 0.65f).endVertex();
            int steps = 16;
            for (int i = 0; i <= steps; ++i) {
                float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
                float sx = 1.0f + (float)Math.cos(angle) * 9.5f;
                float sy = -7.0f + (float)Math.sin(angle) * 9.5f;
                buffer.vertex(matrix, sx, sy, 0.0f).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            }
            tesselator.end();
            RenderSystem.disableBlend();
            guiGraphics.renderItem(itemStack, -8, -16);
            guiGraphics.pose().popPose();
            return;
        }
        int idx = entry.iconIndex();
        if (idx == -1) {
            MinimapOverlay.drawWaypointPin(guiGraphics, x, y, color, pinScale);
            return;
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0);
        guiGraphics.pose().scale(pinScale, pinScale, 1.0f);
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        int col = idx % 8;
        int row = idx / 8;
        int u = col * 64;
        int v = row * 64;
        int size = 12;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((float)0.0f, (float)0.0f, (float)0.0f, (float)0.75f);
        guiGraphics.blit(WAYPOINT_ICONS, -5, -11, size, size, (float)u, (float)v, 64, 64, 512, 512);
        RenderSystem.setShaderColor((float)r, (float)g, (float)b, (float)1.0f);
        guiGraphics.blit(WAYPOINT_ICONS, -6, -12, size, size, (float)u, (float)v, 64, 64, 512, 512);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        RenderSystem.disableBlend();
        guiGraphics.pose().popPose();
    }

    private static void renderThinBorder(GuiGraphics guiGraphics, int x, int y, int w, int h, int color) {
        guiGraphics.fill(x, y, x + w, y + 1, color);
        guiGraphics.fill(x, y + h - 1, x + w, y + h, color);
        guiGraphics.fill(x, y + 1, x + 1, y + h - 1, color);
        guiGraphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void drawWaypointPin(GuiGraphics guiGraphics, double x, double y, int color, float pinScale) {
        float y2;
        float x2;
        float y1;
        float x1;
        float angle2;
        float angle1;
        int i;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0);
        guiGraphics.pose().scale(pinScale, pinScale, 1.0f);
        Matrix4f matrix = guiGraphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tesselator.getBuilder();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(1.0, 1.0, 0.0);
        Matrix4f shadowMatrix = guiGraphics.pose().last().pose();
        MinimapOverlay.drawVectorPin(shadowMatrix, bufferbuilder, 4.8f, -7.5f, 0.0f, 0.0f, 0.0f, 0.35f);
        tesselator.end();
        guiGraphics.pose().popPose();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        MinimapOverlay.drawVectorPin(matrix, bufferbuilder, 4.8f, -7.5f, 0.0f, 0.0f, 0.0f, 1.0f);
        tesselator.end();
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        MinimapOverlay.drawVectorPin(matrix, bufferbuilder, 3.8f, -7.5f, r, g, b, 1.0f);
        tesselator.end();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int segments = 16;
        for (i = 0; i < segments; ++i) {
            angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            x1 = (float)Math.cos(angle1) * 1.5f;
            y1 = (float)Math.sin(angle1) * 1.5f - 7.5f;
            x2 = (float)Math.cos(angle2) * 1.5f;
            y2 = (float)Math.sin(angle2) * 1.5f - 7.5f;
            bufferbuilder.vertex(matrix, 0.0f, -7.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        }
        tesselator.end();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i < segments; ++i) {
            angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            x1 = (float)Math.cos(angle1) * 0.7f;
            y1 = (float)Math.sin(angle1) * 0.7f - 7.5f;
            x2 = (float)Math.cos(angle2) * 0.7f;
            y2 = (float)Math.sin(angle2) * 0.7f - 7.5f;
            bufferbuilder.vertex(matrix, 0.0f, -7.5f, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        guiGraphics.pose().popPose();
    }

    private static void drawVectorPin(Matrix4f matrix, BufferBuilder bufferbuilder, float radius, float centerY, float r, float g, float b, float a) {
        int segments = 24;
        for (int i = 0; i < segments; ++i) {
            float angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            float angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            float x1 = (float)Math.cos(angle1) * radius;
            float y1 = (float)Math.sin(angle1) * radius + centerY;
            float x2 = (float)Math.cos(angle2) * radius;
            float y2 = (float)Math.sin(angle2) * radius + centerY;
            bufferbuilder.vertex(matrix, 0.0f, centerY, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(r, g, b, a).endVertex();
        }
        float xLeft = -0.8f * radius;
        float yLeft = centerY + 0.6f * radius;
        float xRight = 0.8f * radius;
        float yRight = centerY + 0.6f * radius;
        bufferbuilder.vertex(matrix, 0.0f, 0.0f, 0.0f).color(r, g, b, a).endVertex();
        bufferbuilder.vertex(matrix, xLeft, yLeft, 0.0f).color(r, g, b, a).endVertex();
        bufferbuilder.vertex(matrix, xRight, yRight, 0.0f).color(r, g, b, a).endVertex();
    }

    private static void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 16;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private static void drawRouteThick(GuiGraphics gui, List<Vec3> route, Vec3 realStart, double centerX, double centerY, double pX, double pZ, double zoomScale, double thickness, int color) {
        if (route.size() < 2) {
            return;
        }
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        Matrix4f matrix = gui.pose().last().pose();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double minScreenX = centerX - 300.0;
        double maxScreenX = centerX + 300.0;
        double minScreenZ = centerY - 300.0;
        double maxScreenZ = centerY + 300.0;
        for (int i = 0; i < route.size() - 2; ++i) {
            double dY;
            double dX;
            double len;
            Vec3 p1 = i == 0 ? realStart : route.get(i);
            Vec3 p2 = route.get(i + 1);
            double s1X = centerX + (p1.x - pX) * zoomScale;
            double s1Z = centerY + (p1.z - pZ) * zoomScale;
            double s2X = centerX + (p2.x - pX) * zoomScale;
            double s2Z = centerY + (p2.z - pZ) * zoomScale;
            if (s1X < minScreenX && s2X < minScreenX || s1X > maxScreenX && s2X > maxScreenX || s1Z < minScreenZ && s2Z < minScreenZ || s1Z > maxScreenZ && s2Z > maxScreenZ || (len = Math.sqrt((dX = s2X - s1X) * dX + (dY = s2Z - s1Z) * dY)) == 0.0) continue;
            double nx = -dY / len * (thickness / 2.0);
            double ny = dX / len * (thickness / 2.0);
            buffer.vertex(matrix, (float)(s1X - nx), (float)(s1Z - ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s1X + nx), (float)(s1Z + ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s2X + nx), (float)(s2Z + ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s2X - nx), (float)(s2Z - ny), 0.0f).color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        double radius = thickness / 2.0;
        int steps = 5;
        for (int i = 0; i < route.size() - 1; ++i) {
            Vec3 p = i == route.size() - 2 ? route.get(i) : (i == 0 ? realStart : route.get(i));
            double sX = centerX + (p.x - pX) * zoomScale;
            double sZ = centerY + (p.z - pZ) * zoomScale;
            if (sX < minScreenX || sX > maxScreenX || sZ < minScreenZ || sZ > maxScreenZ) continue;
            for (int j = 0; j < steps; ++j) {
                float angle1 = (float)((double)(j * 2) * Math.PI / (double)steps);
                float angle2 = (float)((double)((j + 1) * 2) * Math.PI / (double)steps);
                buffer.vertex(matrix, (float)sX, (float)sZ, 0.0f).color(red, green, blue, alpha).endVertex();
                float cx1 = (float)(sX + Math.cos(angle1) * radius);
                float cy1 = (float)(sZ + Math.sin(angle1) * radius);
                buffer.vertex(matrix, cx1, cy1, 0.0f).color(red, green, blue, alpha).endVertex();
                float cx2 = (float)(sX + Math.cos(angle2) * radius);
                float cy2 = (float)(sZ + Math.sin(angle2) * radius);
                buffer.vertex(matrix, cx2, cy2, 0.0f).color(red, green, blue, alpha).endVertex();
            }
        }
        tesselator.end();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    static {
        MinimapOverlay.loadConfig();
    }
}
