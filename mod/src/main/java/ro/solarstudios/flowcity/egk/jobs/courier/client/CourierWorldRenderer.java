package ro.solarstudios.flowcity.egk.jobs.courier.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModBlocks;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.FORGE)
public class CourierWorldRenderer {
    private static final float[] COS_LOOKUP = new float[33];
    private static final float[] SIN_LOOKUP = new float[33];
    private static BlockPos cachedPostBoxPos;
    private static double lastCachedDestX;
    private static double lastCachedDestY;
    private static double lastCachedDestZ;
    private static long lastScanTime;
    private static Level lastLevel;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.courierOnDuty || ClientAccess.courierChests.isEmpty()) {
            return;
        }
        ClientLevel level = mc.level;
        if (level.getGameTime() % 4L == 0L) {
            for (BlockPos pos : ClientAccess.courierChests) {
                double distanceSq;
                if (ClientAccess.collectedChests.contains(pos) || (distanceSq = mc.player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5)) > 1024.0) continue;
                double px = (double)pos.getX() + 0.3 + (double)level.random.nextFloat() * 0.4;
                double py = (double)pos.getY() + 1.1 + (double)level.random.nextFloat() * 0.2;
                double pz = (double)pos.getZ() + 0.3 + (double)level.random.nextFloat() * 0.4;
                level.addParticle((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, px, py, pz, 0.0, 0.05, 0.0);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.courierOnDuty || ClientAccess.courierDestName.isEmpty()) {
            return;
        }
        if (ClientAccess.courierPackagesRemainingAtDest <= 0) {
            return;
        }
        if (lastLevel != mc.level) {
            lastLevel = mc.level;
            cachedPostBoxPos = null;
            lastScanTime = 0L;
        }
        long currentTime = mc.level.getGameTime();
        if (cachedPostBoxPos == null || lastCachedDestX != ClientAccess.courierDestX || lastCachedDestY != ClientAccess.courierDestY || lastCachedDestZ != ClientAccess.courierDestZ) {
            if (lastCachedDestX != ClientAccess.courierDestX || lastCachedDestY != ClientAccess.courierDestY || lastCachedDestZ != ClientAccess.courierDestZ) {
                lastCachedDestX = ClientAccess.courierDestX;
                lastCachedDestY = ClientAccess.courierDestY;
                lastCachedDestZ = ClientAccess.courierDestZ;
                cachedPostBoxPos = null;
                lastScanTime = 0L;
            }
            if (cachedPostBoxPos == null && currentTime - lastScanTime >= 20L) {
                lastScanTime = currentTime;
                BlockPos destPos = BlockPos.containing((double)ClientAccess.courierDestX, (double)ClientAccess.courierDestY, (double)ClientAccess.courierDestZ);
                for (BlockPos pos : BlockPos.betweenClosed((BlockPos)destPos.offset(-8, -4, -8), (BlockPos)destPos.offset(8, 4, 8))) {
                    if (!mc.level.getBlockState(pos).is((Block)ModBlocks.POST_BOX.get())) continue;
                    cachedPostBoxPos = pos.immutable();
                    break;
                }
            }
        }
        if (cachedPostBoxPos != null) {
            double pz;
            double dz;
            double py;
            double dy;
            Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
            double px = (double)cachedPostBoxPos.getX() + 0.5;
            double dx = px - camPos.x;
            double distance = Math.sqrt(dx * dx + (dy = (py = (double)cachedPostBoxPos.getY() + 0.5) - camPos.y) * dy + (dz = (pz = (double)cachedPostBoxPos.getZ() + 0.5) - camPos.z) * dz);
            if (distance >= 6.0 && distance <= 30.0) {
                float visibility = 1.0f;
                if (distance < 8.0) {
                    visibility = (float)((distance - 6.0) / 2.0);
                } else if (distance > 26.0) {
                    visibility = (float)((30.0 - distance) / 4.0);
                }
                float time = (float)mc.level.getGameTime() + event.getPartialTick();
                float pulse = (float)(Math.sin(time * 0.15f) * 0.5 + 0.5);
                int r = 255;
                int g = 180;
                int b = 0;
                int alphaFilled = (int)((30.0f + 50.0f * pulse) * visibility);
                int alphaLine = (int)((100.0f + 155.0f * pulse) * visibility);
                double minX = -0.005;
                double minY = -0.005;
                double minZ = -0.005;
                double maxX = 1.005;
                double maxY = 1.54;
                double maxZ = 1.005;
                PoseStack poseStack = event.getPoseStack();
                poseStack.pushPose();
                double bx = (double)cachedPostBoxPos.getX() - camPos.x;
                double by = (double)cachedPostBoxPos.getY() - camPos.y;
                double bz = (double)cachedPostBoxPos.getZ() - camPos.z;
                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder bufferBuilder = tesselator.getBuilder();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableCull();
                RenderSystem.depthMask((boolean)false);
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                CourierWorldRenderer.drawFilledBox(poseStack.last(), bufferBuilder, bx, by, bz, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, alphaFilled);
                tesselator.end();
                RenderSystem.lineWidth((float)2.5f);
                bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
                CourierWorldRenderer.drawWireframeBox(poseStack.last(), bufferBuilder, bx, by, bz, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, alphaLine);
                tesselator.end();
                RenderSystem.depthMask((boolean)true);
                RenderSystem.enableCull();
                RenderSystem.disableBlend();
                poseStack.popPose();
            }
        }
    }

    private static void drawFilledBox(PoseStack.Pose pose, BufferBuilder builder, double rx, double ry, double rz, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int r, int g, int b, int a) {
        float x1 = (float)(rx + minX);
        float y1 = (float)(ry + minY);
        float z1 = (float)(rz + minZ);
        float x2 = (float)(rx + maxX);
        float y2 = (float)(ry + maxY);
        float z2 = (float)(rz + maxZ);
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

    private static void drawWireframeBox(PoseStack.Pose pose, BufferBuilder builder, double rx, double ry, double rz, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int r, int g, int b, int a) {
        float x1 = (float)(rx + minX);
        float y1 = (float)(ry + minY);
        float z1 = (float)(rz + minZ);
        float x2 = (float)(rx + maxX);
        float y2 = (float)(ry + maxY);
        float z2 = (float)(rz + maxZ);
        CourierWorldRenderer.addEdge(pose, builder, x1, y1, z1, x2, y1, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y1, z1, x2, y1, z2, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y1, z2, x1, y1, z2, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x1, y1, z2, x1, y1, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x1, y2, z1, x2, y2, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y2, z1, x2, y2, z2, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y2, z2, x1, y2, z2, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x1, y2, z2, x1, y2, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x1, y1, z1, x1, y2, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y1, z1, x2, y2, z1, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x2, y1, z2, x2, y2, z2, r, g, b, a);
        CourierWorldRenderer.addEdge(pose, builder, x1, y1, z2, x1, y2, z2, r, g, b, a);
    }

    private static void addEdge(PoseStack.Pose pose, BufferBuilder builder, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int a) {
        builder.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        builder.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
    }

    static {
        for (int i = 0; i <= 32; ++i) {
            double angle = Math.PI * 2 * (double)i / 32.0;
            CourierWorldRenderer.COS_LOOKUP[i] = (float)Math.cos(angle);
            CourierWorldRenderer.SIN_LOOKUP[i] = (float)Math.sin(angle);
        }
        cachedPostBoxPos = null;
        lastCachedDestX = 0.0;
        lastCachedDestY = 0.0;
        lastCachedDestZ = 0.0;
        lastScanTime = 0L;
        lastLevel = null;
    }
}
