package ro.solarstudios.flowcity.maps.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.ClientMapCache;
import ro.solarstudios.flowcity.maps.client.gui.FullMapScreen;
import ro.solarstudios.flowcity.maps.client.gui.MinimapOverlay;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class ClientEvents {
    public static final KeyMapping MAP_KEY = new KeyMapping("key.flowcity.map.open", InputConstants.Type.KEYSYM, 77, "key.categories.flowcity");

    @Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeBusEvents {
        private static int tickCounter = 0;
        private static ChunkPos lastScannedChunk = null;

        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientZoneCache.clear();
            lastScannedChunk = null;
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                double dist;
                int updateInterval;
                ClientAccess.checkRouteDivergence();
                ClientAccess.pruneActiveRoute();
                if (++tickCounter >= 600) {
                    tickCounter = 0;
                    ClientMapCache.saveMapLocal();
                }
                int n = updateInterval = ClientAccess.isInVehicle() ? 10 : 20;
                if (tickCounter % updateInterval == 0) {
                    ClientAccess.updateGPSRoute();
                }
                if (tickCounter % 10 == 0 && ClientAccess.activeGPSWaypoint != null && (dist = ClientAccess.getDistanceToActiveGPS()) > 0.0 && dist < 10.0) {
                    ClientAccess.setGPSWaypoint(null);
                }
                if (tickCounter % 200 == 0) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null && mc.level != null) {
                        ChunkPos currentChunk = new ChunkPos(mc.player.blockPosition());
                        if (lastScannedChunk == null || !lastScannedChunk.equals((Object)currentChunk)) {
                            ClientMapCache.forceRescanAround(mc.level, mc.player.blockPosition(), 3);
                            lastScannedChunk = currentChunk;
                        }
                    }
                }
                ClientMapCache.tickFades();
                ClientMapCache.tickUploads();
            }
        }

        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            double dz;
            double dx;
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                return;
            }
            if (!ClientAccess.showStreetDebugLayout) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || ClientAccess.streetNodes.isEmpty()) {
                return;
            }
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 camPos = camera.getPosition();
            double camX = camPos.x;
            double camY = camPos.y;
            double camZ = camPos.z;
            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(-camX, -camY, -camZ);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            Matrix4f matrix = poseStack.last().pose();
            double maxDistSq = 4096.0;
            double pX = mc.player.getX();
            double pZ = mc.player.getZ();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (StreetGraphManager.StreetNode node : ClientAccess.streetNodes.values()) {
                dx = (double)node.x + 0.5 - pX;
                dz = (double)node.z + 0.5 - pZ;
                if (dx * dx + dz * dz > maxDistSq) continue;
                for (String connName : node.connections) {
                    double dZ;
                    double dX;
                    double len;
                    StreetGraphManager.StreetNode connNode = ClientAccess.streetNodes.get(connName);
                    if (connNode == null || !((len = Math.sqrt((dX = (double)connNode.x + 0.5 - ((double)node.x + 0.5)) * dX + (dZ = (double)connNode.z + 0.5 - ((double)node.z + 0.5)) * dZ)) > 0.0)) continue;
                    double nx = -dZ / len * 0.05;
                    double nz = dX / len * 0.05;
                    boolean isOneWay = !connNode.connections.contains(node.name);
                    float lr = 0.5f;
                    float lg = 0.0f;
                    float lb = 0.8f;
                    float la = 0.5f;
                    if (isOneWay) {
                        lr = 0.0f;
                        lg = 0.7f;
                        lb = 0.9f;
                        la = 0.5f;
                    }
                    float lx1 = (float)((double)node.x + 0.5 - nx);
                    float lz1 = (float)((double)node.z + 0.5 - nz);
                    float lx2 = (float)((double)node.x + 0.5 + nx);
                    float lz2 = (float)((double)node.z + 0.5 + nz);
                    float lx3 = (float)((double)connNode.x + 0.5 + nx);
                    float lz3 = (float)((double)connNode.z + 0.5 + nz);
                    float lx4 = (float)((double)connNode.x + 0.5 - nx);
                    float lz4 = (float)((double)connNode.z + 0.5 - nz);
                    float ly1 = (float)((double)node.y + 0.015);
                    float ly2 = (float)((double)connNode.y + 0.015);
                    buffer.vertex(matrix, lx1, ly1, lz1).color(lr, lg, lb, la).endVertex();
                    buffer.vertex(matrix, lx2, ly1, lz2).color(lr, lg, lb, la).endVertex();
                    buffer.vertex(matrix, lx3, ly2, lz3).color(lr, lg, lb, la).endVertex();
                    buffer.vertex(matrix, lx4, ly2, lz4).color(lr, lg, lb, la).endVertex();
                    if (!isOneWay) continue;
                    double mx = (double)(node.x + connNode.x) / 2.0 + 0.5;
                    double mz = (double)(node.z + connNode.z) / 2.0 + 0.5;
                    double my = (double)(ly1 + ly2) / 2.0 + 0.005;
                    double ux = dX / len;
                    double uz = dZ / len;
                    double rnx = -uz * 0.12;
                    double rnz = ux * 0.12;
                    float tx1 = (float)(mx + ux * 0.2);
                    float tz1 = (float)(mz + uz * 0.2);
                    float tx2 = (float)(mx - ux * 0.2 - rnx);
                    float tz2 = (float)(mz - uz * 0.2 - rnz);
                    float tx3 = (float)(mx - ux * 0.2 + rnx);
                    float tz3 = (float)(mz - uz * 0.2 + rnz);
                    float ar = 0.0f;
                    float ag = 1.0f;
                    float ab = 1.0f;
                    float aa = 0.8f;
                    buffer.vertex(matrix, tx2, (float)my, tz2).color(ar, ag, ab, aa).endVertex();
                    buffer.vertex(matrix, tx1, (float)my, tz1).color(ar, ag, ab, aa).endVertex();
                    buffer.vertex(matrix, tx3, (float)my, tz3).color(ar, ag, ab, aa).endVertex();
                    buffer.vertex(matrix, tx3, (float)my, tz3).color(ar, ag, ab, aa).endVertex();
                }
            }
            tesselator.end();
            for (StreetGraphManager.StreetNode node : ClientAccess.streetNodes.values()) {
                dx = (double)node.x + 0.5 - pX;
                dz = (double)node.z + 0.5 - pZ;
                if (dx * dx + dz * dz > maxDistSq) continue;
                ResourceLocation texture = "intersection".equals(node.type) ? new ResourceLocation("flowcitycore", "textures/block/gps_intersection.png") : ("oneway".equals(node.type) ? new ResourceLocation("flowcitycore", "textures/block/gps_oneway.png") : ("twoway".equals(node.type) ? new ResourceLocation("flowcitycore", "textures/block/gps_twoway.png") : new ResourceLocation("flowcitycore", "textures/block/gps_path.png")));
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                RenderSystem.setShaderTexture((int)0, (ResourceLocation)texture);
                poseStack.pushPose();
                poseStack.translate((double)node.x + 0.5, (double)node.y + 0.02, (double)node.z + 0.5);
                float rotationAngle = 0.0f;
                if ("north".equals(node.facing)) {
                    rotationAngle = 0.0f;
                } else if ("south".equals(node.facing)) {
                    rotationAngle = 180.0f;
                } else if ("east".equals(node.facing)) {
                    rotationAngle = 270.0f;
                } else if ("west".equals(node.facing)) {
                    rotationAngle = 90.0f;
                }
                poseStack.mulPose(Axis.YP.rotationDegrees(rotationAngle));
                Matrix4f nodeMatrix = poseStack.last().pose();
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                buffer.vertex(nodeMatrix, -0.5f, 0.0f, -0.5f).uv(0.0f, 0.0f).endVertex();
                buffer.vertex(nodeMatrix, -0.5f, 0.0f, 0.5f).uv(0.0f, 1.0f).endVertex();
                buffer.vertex(nodeMatrix, 0.5f, 0.0f, 0.5f).uv(1.0f, 1.0f).endVertex();
                buffer.vertex(nodeMatrix, 0.5f, 0.0f, -0.5f).uv(1.0f, 0.0f).endVertex();
                tesselator.end();
                poseStack.popPose();
            }
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            poseStack.popPose();
        }

        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            if (ForgeBusEvents.mcHasNoScreenAndKeyClicked()) {
                Minecraft.getInstance().setScreen((Screen)new FullMapScreen());
            }
        }

        private static boolean mcHasNoScreenAndKeyClicked() {
            return Minecraft.getInstance().screen == null && Minecraft.getInstance().player != null && MAP_KEY.consumeClick();
        }
    }

    @Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onKeyRegister(RegisterKeyMappingsEvent event) {
            event.register(MAP_KEY);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "minimap", (gui, guiGraphics, partialTick, width, height) -> MinimapOverlay.renderMinimap(guiGraphics, partialTick, width, height));
        }
    }
}
