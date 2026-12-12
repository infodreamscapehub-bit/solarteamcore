package ro.solarstudios.flowcity.fvehicle.client.handler;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.render.gui.ModernSpeedometerRenderer;
import ro.solarstudios.flowcity.fvehicle.debug.HudDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class OverlayHandler {
    @SubscribeEvent
    public void onRenderTick(RenderGuiOverlayEvent.Post event) {
        float clusterY;
        float clusterX;
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        if (!((Boolean)Config.CLIENT.enabledSpeedometer.get()).booleanValue()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        Entity entity = player.getVehicle();
        if (!(entity instanceof PoweredVehicleEntity)) {
            return;
        }
        PoweredVehicleEntity vehicle = (PoweredVehicleEntity)entity;
        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        double guiScale = event.getWindow().getGuiScale();
        int windowHeight = event.getWindow().getHeight();
        float heightRatio = 0.21f;
        float targetGuiHeight = (float)screenHeight * heightRatio;
        float effectiveScale = targetGuiHeight / 110.0f * HudDebugValues.speedoScale;
        float marginX = Math.max(6.0f, (float)screenWidth * 0.02f);
        float marginY = Math.max(6.0f, (float)screenHeight * 0.025f);
        float hudRightBoundary = (float)screenWidth / 2.0f + 95.0f;
        float availableWidth = (float)screenWidth - hudRightBoundary;
        float maxAllowedScale = (availableWidth - marginX - 10.0f) / 200.0f;
        if (effectiveScale > maxAllowedScale && maxAllowedScale > 0.2f) {
            effectiveScale = maxAllowedScale;
        }
        float extentRight = 100.0f * effectiveScale;
        float extentBottom = 55.0f * effectiveScale;
        if (HudDebugValues.speedoX != -75 || HudDebugValues.speedoY != -75) {
            clusterX = screenWidth + HudDebugValues.speedoX;
            clusterY = screenHeight + HudDebugValues.speedoY;
        } else {
            clusterX = (float)screenWidth - extentRight - marginX;
            clusterY = (float)screenHeight - extentBottom - marginY;
        }
        ModernSpeedometerRenderer.render(graphics, mc, vehicle, clusterX, clusterY, effectiveScale);
    }
}
