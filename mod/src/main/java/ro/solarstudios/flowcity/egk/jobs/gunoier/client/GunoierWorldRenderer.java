package ro.solarstudios.flowcity.egk.jobs.gunoier.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.FORGE)
public class GunoierWorldRenderer {
    private static final int SEGMENTS = 64;
    private static final float[] COS_TABLE = new float[65];
    private static final float[] SIN_TABLE = new float[65];

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        double rz;
        double ry;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientAccess.gunoierOnDuty) {
            return;
        }
        double tx = ClientAccess.gunoierDestX;
        double ty = ClientAccess.gunoierDestY;
        double tz = ClientAccess.gunoierDestZ;
        if (tx == 0.0 && ty == 0.0 && tz == 0.0) {
            return;
        }
        boolean hasFullBag = false;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); ++i) {
            if (!mc.player.getInventory().getItem(i).is((Item)ModItems.GARBAGE_BAG_FULL.get())) continue;
            hasFullBag = true;
            break;
        }
        if (hasFullBag) {
            return;
        }
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        boolean isDumpsite = "Rampa de gunoi".equals(ClientAccess.gunoierDestName);
        double rx = (isDumpsite ? tx : Math.floor(tx)) - camPos.x;
        double distSq = rx * rx + (ry = (isDumpsite ? ty : Math.floor(ty)) - camPos.y) * ry + (rz = (isDumpsite ? tz : Math.floor(tz)) - camPos.z) * rz;
        if (distSq > 22500.0) {
            return;
        }
        if (!isDumpsite && distSq < 16.0) {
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
        int r = 76;
        int g = 230;
        int b = 80;
        int fillAlpha = (int)(35.0f + pulse * 35.0f);
        int lineAlpha = (int)(160.0f + pulse * 75.0f);
        if (isDumpsite) {
            float yTop;
            float yBottom;
            float z2;
            float x2;
            float z1;
            float x1;
            float sin2;
            float cos2;
            float sin1;
            float cos1;
            int i;
            int segments = 64;
            double radius = ClientAccess.gunoierDestRadius;
            if (radius <= 0.0) {
                radius = 12.0;
            }
            bufferBuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (i = 0; i < segments; ++i) {
                cos1 = COS_TABLE[i];
                sin1 = SIN_TABLE[i];
                cos2 = COS_TABLE[i + 1];
                sin2 = SIN_TABLE[i + 1];
                x1 = (float)(rx + (double)cos1 * radius);
                z1 = (float)(rz + (double)sin1 * radius);
                x2 = (float)(rx + (double)cos2 * radius);
                z2 = (float)(rz + (double)sin2 * radius);
                yBottom = (float)ry + 0.05f;
                yTop = (float)ry + 0.8f;
                bufferBuilder.vertex(poseStack.last().pose(), x1, yBottom, z1).color(r, g, b, fillAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x2, yBottom, z2).color(r, g, b, fillAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x2, yTop, z2).color(r, g, b, fillAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x1, yTop, z1).color(r, g, b, fillAlpha).endVertex();
            }
            tesselator.end();
            RenderSystem.lineWidth((float)4.0f);
            bufferBuilder.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            for (i = 0; i < segments; ++i) {
                cos1 = COS_TABLE[i];
                sin1 = SIN_TABLE[i];
                cos2 = COS_TABLE[i + 1];
                sin2 = SIN_TABLE[i + 1];
                x1 = (float)(rx + (double)cos1 * radius);
                z1 = (float)(rz + (double)sin1 * radius);
                x2 = (float)(rx + (double)cos2 * radius);
                z2 = (float)(rz + (double)sin2 * radius);
                yBottom = (float)ry + 0.05f;
                yTop = (float)ry + 0.8f;
                bufferBuilder.vertex(poseStack.last().pose(), x1, yBottom, z1).color(r, g, b, lineAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x2, yBottom, z2).color(r, g, b, lineAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x1, yTop, z1).color(r, g, b, lineAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x2, yTop, z2).color(r, g, b, lineAlpha).endVertex();
                if (i % 8 != 0) continue;
                bufferBuilder.vertex(poseStack.last().pose(), x1, yBottom, z1).color(r, g, b, lineAlpha).endVertex();
                bufferBuilder.vertex(poseStack.last().pose(), x1, yTop, z1).color(r, g, b, lineAlpha).endVertex();
            }
            tesselator.end();
        } else {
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
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)min, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)min, rz + (double)max, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)min, rz + (double)max, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)min, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)max, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)max, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)max, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)max, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)min, rx + (double)min, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)min, rx + (double)max, ry + (double)max, rz + (double)min, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)max, ry + (double)min, rz + (double)max, rx + (double)max, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
            GunoierWorldRenderer.drawEdge(bufferBuilder, poseStack, rx + (double)min, ry + (double)min, rz + (double)max, rx + (double)min, ry + (double)max, rz + (double)max, r, g, b, lineAlpha);
            tesselator.end();
        }
        RenderSystem.depthMask((boolean)true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void drawEdge(BufferBuilder builder, PoseStack poseStack, double x1, double y1, double z1, double x2, double y2, double z2, int r, int g, int b, int a) {
        builder.vertex(poseStack.last().pose(), (float)x1, (float)y1, (float)z1).color(r, g, b, a).endVertex();
        builder.vertex(poseStack.last().pose(), (float)x2, (float)y2, (float)z2).color(r, g, b, a).endVertex();
    }

    static {
        for (int i = 0; i <= 64; ++i) {
            double angle = (double)i * 2.0 * Math.PI / 64.0;
            GunoierWorldRenderer.COS_TABLE[i] = (float)Math.cos(angle);
            GunoierWorldRenderer.SIN_TABLE[i] = (float)Math.sin(angle);
        }
    }
}
