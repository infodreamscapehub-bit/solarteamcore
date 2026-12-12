package ro.solarstudios.flowcity.egk.jobs.electrician.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.FORGE)
public class ElectricianWorldRenderer {
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        double rz;
        double ry;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.electricianOnDuty || ClientAccess.electricianActiveMinigame == null || ClientAccess.electricianActiveMinigame.isEmpty()) {
            return;
        }
        double tx = ClientAccess.electricianDestX;
        double ty = ClientAccess.electricianDestY;
        double tz = ClientAccess.electricianDestZ;
        if (tx == 0.0 && ty == 0.0 && tz == 0.0) {
            return;
        }
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        double rx = Math.floor(tx) - camPos.x;
        double distSq = rx * rx + (ry = Math.floor(ty) - camPos.y) * ry + (rz = Math.floor(tz) - camPos.z) * rz;
        if (distSq > 22500.0) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        long time = System.currentTimeMillis();
        float pulse = (float)(Math.sin((double)time / 200.0) * 0.5 + 0.5);
        int r = 0;
        int g = 229;
        int b = 255;
        int fillAlpha = (int)(40.0f + pulse * 40.0f);
        int lineAlpha = (int)(180.0f + pulse * 75.0f);
        float min = -0.02f;
        float max = 1.02f;
        bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + min, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + min).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + max, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        bufferBuilder.vertex(poseStack.last().pose(), (float)rx + max, (float)ry + min, (float)rz + max).color(r, g, b, fillAlpha).endVertex();
        tesselator.end();
        RenderSystem.lineWidth((float)4.0f);
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)min, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)min, rz + (double)max, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)min, rz + (double)max, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)min, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)max, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)max, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)max, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)max, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)min, rx + (double)min, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)max, rx + (double)max, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
        ElectricianWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
        tesselator.end();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void drawEdge(BufferBuilder builder, PoseStack poseStack, double x1, double y1, double z1, double x2, double y2, double z2, int r, int g, int b, int a) {
        builder.vertex(poseStack.last().pose(), (float)x1, (float)y1, (float)z1).color(r, g, b, a).endVertex();
        builder.vertex(poseStack.last().pose(), (float)x2, (float)y2, (float)z2).color(r, g, b, a).endVertex();
    }
}
