package ro.solarstudios.flowcity.egk.jobs.pizzachef.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.FORGE)
public class PizzaChefWorldRenderer {
    private static final float[] COS_LOOKUP = new float[33];
    private static final float[] SIN_LOOKUP = new float[33];

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.pizzaChefOnDuty) {
            return;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.getPosition();
        PoseStack poseStack = event.getPoseStack();
        int stage = ClientAccess.pizzaChefMakingStage;
        if (stage == 5) {
            PizzaChefWorldRenderer.renderDeliveryWaypoint(mc, camPos, poseStack);
            return;
        }
        PizzaChefWorldRenderer.renderKitchenStationHighlights(mc, camPos, poseStack, stage, event.getPartialTick());
    }

    private static void renderKitchenStationHighlights(Minecraft mc, Vec3 camPos, PoseStack poseStack, int stage, float partialTick) {
        double distSq;
        double sz;
        double rz;
        double sy;
        double ry;
        double rx;
        double sx;
        int b;
        int g;
        int r;
        String stageLabel;
        String targetType;
        switch (stage) {
            case 0: {
                targetType = "dough";
                stageLabel = "Masa Aluat - Alege Reteta";
                r = 255;
                g = 195;
                b = 0;
                break;
            }
            case 1: {
                targetType = "dough";
                stageLabel = "Masa Aluat - Intinde Aluatul";
                r = 255;
                g = 195;
                b = 0;
                break;
            }
            case 2: {
                targetType = "ingredient";
                stageLabel = "Masa Ingrediente - Pune Topping-uri";
                r = 235;
                g = 55;
                b = 45;
                break;
            }
            case 3: {
                targetType = "oven";
                stageLabel = "Cuptor - Coace Pizza";
                r = 255;
                g = 115;
                b = 15;
                break;
            }
            case 4: {
                targetType = "packaging";
                stageLabel = "Impachetare - Pune in Cutie";
                r = 245;
                g = 170;
                b = 40;
                break;
            }
            default: {
                return;
            }
        }
        String currentWorld = mc.level.dimension().location().toString();
        ArrayList<JobDatabase.PizzaChefStationData> activeStations = new ArrayList<JobDatabase.PizzaChefStationData>();
        for (JobDatabase.PizzaChefStationData station : ClientAccess.pizzaChefStations) {
            if (!station.world.equalsIgnoreCase(currentWorld) || !station.type.equalsIgnoreCase(targetType)) continue;
            activeStations.add(station);
        }
        if (activeStations.isEmpty()) {
            return;
        }
        float time = (float)mc.level.getGameTime() + partialTick;
        float pulse = (float)(Math.sin(time * 0.15f) * 0.5 + 0.5);
        int fillAlpha = (int)(35.0f + pulse * 45.0f);
        int lineAlpha = (int)(160.0f + pulse * 85.0f);
        float min = -0.01f;
        float max = 1.01f;
        poseStack.pushPose();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (JobDatabase.PizzaChefStationData s : activeStations) {
            sx = Math.floor(s.x);
            rx = sx - camPos.x;
            distSq = rx * rx + (ry = (sy = Math.floor(s.y)) - camPos.y) * ry + (rz = (sz = Math.floor(s.z)) - camPos.z) * rz;
            if (distSq > 14400.0) continue;
            PizzaChefWorldRenderer.drawFilledBoxQuads(poseStack.last(), bufferBuilder, rx, ry, rz, min, max, r, g, b, fillAlpha);
        }
        tesselator.end();
        RenderSystem.lineWidth((float)3.0f);
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        for (JobDatabase.PizzaChefStationData s : activeStations) {
            sx = Math.floor(s.x);
            rx = sx - camPos.x;
            distSq = rx * rx + (ry = (sy = Math.floor(s.y)) - camPos.y) * ry + (rz = (sz = Math.floor(s.z)) - camPos.z) * rz;
            if (distSq > 14400.0) continue;
            PizzaChefWorldRenderer.drawWireframeLines(poseStack.last(), bufferBuilder, rx, ry, rz, min, max, r, g, b, lineAlpha);
        }
        tesselator.end();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
        Camera camera = mc.gameRenderer.getMainCamera();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        List<List<JobDatabase.PizzaChefStationData>> clusters = PizzaChefWorldRenderer.groupConnectedStations(activeStations);
        for (List<JobDatabase.PizzaChefStationData> cluster : clusters) {
            double centerZ;
            double rz2;
            double centerY;
            double ry2;
            double sumX = 0.0;
            double maxY = Double.NEGATIVE_INFINITY;
            double sumZ = 0.0;
            for (JobDatabase.PizzaChefStationData s : cluster) {
                sumX += Math.floor(s.x) + 0.5;
                maxY = Math.max(maxY, Math.floor(s.y));
                sumZ += Math.floor(s.z) + 0.5;
            }
            double centerX = sumX / (double)cluster.size();
            double rx2 = centerX - camPos.x;
            double distSq2 = rx2 * rx2 + (ry2 = (centerY = maxY + 1.35) - camPos.y) * ry2 + (rz2 = (centerZ = sumZ / (double)cluster.size()) - camPos.z) * rz2;
            if (distSq2 > 2304.0) continue;
            int distanceMeters = (int)Math.sqrt(distSq2);
            String fullBadgeText = stageLabel + " (" + distanceMeters + "m)";
            poseStack.pushPose();
            poseStack.translate(rx2, ry2, rz2);
            poseStack.mulPose(camera.rotation());
            float baseScale = 0.015f;
            poseStack.scale(-baseScale, -baseScale, baseScale);
            float textW = font.width(fullBadgeText);
            float padX = 7.0f;
            float cardW = textW + padX * 2.0f;
            float cardH = 14.0f;
            float minX = -cardW / 2.0f;
            float minY = -cardH / 2.0f;
            float maxX = cardW / 2.0f;
            float maxYCard = cardH / 2.0f;
            float radius = 3.5f;
            float borderT = 1.0f;
            int bgColor = -569634790;
            int borderColor = 0xFF000000 | r << 16 | g << 8 | b;
            int textColor = -2322;
            PizzaChefWorldRenderer.drawRoundedRect(poseStack, (MultiBufferSource)buf, minX - borderT, minY - borderT, maxX + borderT, maxYCard + borderT, 0.0f, radius + borderT, borderColor, 0xF000F0);
            PizzaChefWorldRenderer.drawRoundedRect(poseStack, (MultiBufferSource)buf, minX, minY, maxX, maxYCard, -0.01f, radius, bgColor, 0xF000F0);
            poseStack.pushPose();
            poseStack.translate(0.0, 0.0, -0.05);
            font.drawInBatch(fullBadgeText, -textW / 2.0f, minY + (cardH - 8.0f) / 2.0f, textColor, false, poseStack.last().pose(), (MultiBufferSource)buf, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            poseStack.popPose();
            poseStack.popPose();
        }
        buf.endBatch(RenderType.textBackground());
    }

    private static List<List<JobDatabase.PizzaChefStationData>> groupConnectedStations(List<JobDatabase.PizzaChefStationData> stations) {
        ArrayList<List<JobDatabase.PizzaChefStationData>> clusters = new ArrayList<List<JobDatabase.PizzaChefStationData>>();
        if (stations == null || stations.isEmpty()) {
            return clusters;
        }
        boolean[] visited = new boolean[stations.size()];
        ArrayDeque<Integer> queue = new ArrayDeque<Integer>();
        for (int i = 0; i < stations.size(); ++i) {
            if (visited[i]) continue;
            ArrayList<JobDatabase.PizzaChefStationData> cluster = new ArrayList<JobDatabase.PizzaChefStationData>();
            queue.clear();
            queue.add(i);
            visited[i] = true;
            while (!queue.isEmpty()) {
                int curr = (Integer)queue.poll();
                JobDatabase.PizzaChefStationData s1 = stations.get(curr);
                cluster.add(s1);
                double s1x = Math.floor(s1.x);
                double s1y = Math.floor(s1.y);
                double s1z = Math.floor(s1.z);
                for (int j = 0; j < stations.size(); ++j) {
                    if (visited[j]) continue;
                    JobDatabase.PizzaChefStationData s2 = stations.get(j);
                    double s2x = Math.floor(s2.x);
                    double s2y = Math.floor(s2.y);
                    double s2z = Math.floor(s2.z);
                    if (!(Math.abs(s1x - s2x) <= 1.01) || !(Math.abs(s1y - s2y) <= 1.01) || !(Math.abs(s1z - s2z) <= 1.01)) continue;
                    visited[j] = true;
                    queue.add(j);
                }
            }
            clusters.add(cluster);
        }
        return clusters;
    }

    private static void renderDeliveryWaypoint(Minecraft mc, Vec3 camPos, PoseStack poseStack) {
        double dz;
        double dx;
        int i;
        if (ClientAccess.pizzaChefDestName.isEmpty()) {
            return;
        }
        double centerX = ClientAccess.pizzaChefDestX;
        double centerY = ClientAccess.pizzaChefDestY;
        double centerZ = ClientAccess.pizzaChefDestZ;
        double radius = 2.5;
        double rx = centerX - camPos.x;
        double ry = centerY - camPos.y;
        double rz = centerZ - camPos.z;
        double distSq = rx * rx + ry * ry + rz * rz;
        if (distSq > 40000.0) {
            return;
        }
        poseStack.pushPose();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float height = 4.0f;
        int segments = 32;
        bufferBuilder.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)ry, (float)(rz + dz)).color(255, 120, 30, 50).endVertex();
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + (double)height), (float)(rz + dz)).color(255, 120, 30, 10).endVertex();
        }
        tesselator.end();
        RenderSystem.lineWidth((float)3.0f);
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + 0.05), (float)(rz + dz)).color(255, 120, 30, 255).endVertex();
        }
        tesselator.end();
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + 0.3), (float)(rz + dz)).color(255, 120, 30, 180).endVertex();
        }
        tesselator.end();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void drawFilledBoxQuads(PoseStack.Pose pose, BufferBuilder builder, double rx, double ry, double rz, float min, float max, int r, int g, int b, int a) {
        float x1 = (float)(rx + (double)min);
        float y1 = (float)(ry + (double)min);
        float z1 = (float)(rz + (double)min);
        float x2 = (float)(rx + (double)max);
        float y2 = (float)(ry + (double)max);
        float z2 = (float)(rz + (double)max);
        builder.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y1, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y1, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y1, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x1, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y1, z2).color(r, g, b, a).endVertex();
    }

    private static void drawWireframeLines(PoseStack.Pose pose, BufferBuilder builder, double rx, double ry, double rz, float min, float max, int r, int g, int b, int a) {
        float x1 = (float)(rx + (double)min);
        float y1 = (float)(ry + (double)min);
        float z1 = (float)(rz + (double)min);
        float x2 = (float)(rx + (double)max);
        float y2 = (float)(ry + (double)max);
        float z2 = (float)(rz + (double)max);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y1, z1, x2, y1, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y1, z1, x2, y1, z2, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y1, z2, x1, y1, z2, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y1, z2, x1, y1, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y2, z1, x2, y2, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y2, z1, x2, y2, z2, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y2, z2, x1, y2, z2, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y2, z2, x1, y2, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y1, z1, x1, y2, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y1, z1, x2, y2, z1, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x2, y1, z2, x2, y2, z2, r, g, b, a);
        PizzaChefWorldRenderer.drawEdge(builder, pose, x1, y1, z2, x1, y2, z2, r, g, b, a);
    }

    private static void drawEdge(BufferBuilder builder, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int a) {
        builder.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
    }

    private static void drawRoundedRect(PoseStack ms, MultiBufferSource buf, float minX, float minY, float maxX, float maxY, float z, float radius, int color, int light) {
        Matrix4f matrix = ms.last().pose();
        VertexConsumer builder = buf.getBuffer(RenderType.textBackground());
        float a = (float)(color >> 24 & 0xFF) / 255.0f;
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        radius = Math.min(radius, Math.min((maxX - minX) / 2.0f, (maxY - minY) / 2.0f));
        PizzaChefWorldRenderer.drawQuad(builder, matrix, minX + radius, minY, maxX - radius, maxY, z, r, g, b, a, light);
        PizzaChefWorldRenderer.drawQuad(builder, matrix, minX, minY + radius, minX + radius, maxY - radius, z, r, g, b, a, light);
        PizzaChefWorldRenderer.drawQuad(builder, matrix, maxX - radius, minY + radius, maxX, maxY - radius, z, r, g, b, a, light);
        int segments = 4;
        PizzaChefWorldRenderer.drawCornerFan(builder, matrix, minX + radius, minY + radius, z, radius, (float)Math.PI, 4.712389f, segments, r, g, b, a, light);
        PizzaChefWorldRenderer.drawCornerFan(builder, matrix, maxX - radius, minY + radius, z, radius, 4.712389f, (float)Math.PI * 2, segments, r, g, b, a, light);
        PizzaChefWorldRenderer.drawCornerFan(builder, matrix, maxX - radius, maxY - radius, z, radius, 0.0f, 1.5707964f, segments, r, g, b, a, light);
        PizzaChefWorldRenderer.drawCornerFan(builder, matrix, minX + radius, maxY - radius, z, radius, 1.5707964f, (float)Math.PI, segments, r, g, b, a, light);
    }

    private static void drawQuad(VertexConsumer builder, Matrix4f matrix, float x1, float y1, float x2, float y2, float z, float r, float g, float b, float a, int light) {
        builder.vertex(matrix, x1, y2, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
        builder.vertex(matrix, x2, y1, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
        builder.vertex(matrix, x1, y1, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
    }

    private static void drawCornerFan(VertexConsumer builder, Matrix4f matrix, float cx, float cy, float z, float radius, float startAngle, float endAngle, int segments, float r, float g, float b, float a, int light) {
        float step = (endAngle - startAngle) / (float)segments;
        for (int i = 0; i < segments; ++i) {
            float a1 = startAngle + (float)i * step;
            float a2 = startAngle + (float)(i + 1) * step;
            float x1 = cx + (float)Math.cos(a1) * radius;
            float y1 = cy + (float)Math.sin(a1) * radius;
            float x2 = cx + (float)Math.cos(a2) * radius;
            float y2 = cy + (float)Math.sin(a2) * radius;
            builder.vertex(matrix, cx, cy, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
            builder.vertex(matrix, x1, y1, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
            builder.vertex(matrix, x2, y2, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
            builder.vertex(matrix, cx, cy, z).color(r, g, b, a).uv(0.0f, 0.0f).uv2(light).endVertex();
        }
    }

    static {
        for (int i = 0; i <= 32; ++i) {
            double angle = Math.PI * 2 * (double)i / 32.0;
            PizzaChefWorldRenderer.COS_LOOKUP[i] = (float)Math.cos(angle);
            PizzaChefWorldRenderer.SIN_LOOKUP[i] = (float)Math.sin(angle);
        }
    }
}
