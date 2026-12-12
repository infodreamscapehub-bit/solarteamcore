package ro.solarstudios.flowcity.egk.jobs.tirist.client;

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
public class TiristWorldRenderer {
    private static final float[] COS_LOOKUP = new float[33];
    private static final float[] SIN_LOOKUP = new float[33];

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        double dz;
        double dx;
        int i;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.tiristOnDuty || ClientAccess.tiristDestName.isEmpty()) {
            return;
        }
        if (!ClientAccess.tiristIsLoaded) {
            return;
        }
        double centerX = ClientAccess.tiristDestX;
        double centerY = ClientAccess.tiristDestY;
        double centerZ = ClientAccess.tiristDestZ;
        double radius = 3.0;
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        double rx = centerX - camPos.x;
        double ry = centerY - camPos.y;
        double rz = centerZ - camPos.z;
        double distSq = rx * rx + ry * ry + rz * rz;
        if (distSq > 40000.0) {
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
        float height = 4.0f;
        int segments = 32;
        bufferBuilder.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)ry, (float)(rz + dz)).color(70, 130, 180, 50).endVertex();
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + (double)height), (float)(rz + dz)).color(70, 130, 180, 10).endVertex();
        }
        tesselator.end();
        RenderSystem.lineWidth((float)3.0f);
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + 0.05), (float)(rz + dz)).color(70, 130, 180, 255).endVertex();
        }
        tesselator.end();
        bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i <= segments; ++i) {
            dx = radius * (double)COS_LOOKUP[i];
            dz = radius * (double)SIN_LOOKUP[i];
            bufferBuilder.vertex(poseStack.last().pose(), (float)(rx + dx), (float)(ry + 0.3), (float)(rz + dz)).color(70, 130, 180, 180).endVertex();
        }
        tesselator.end();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    static {
        for (int i = 0; i <= 32; ++i) {
            double angle = Math.PI * 2 * (double)i / 32.0;
            TiristWorldRenderer.COS_LOOKUP[i] = (float)Math.cos(angle);
            TiristWorldRenderer.SIN_LOOKUP[i] = (float)Math.sin(angle);
        }
    }
}
