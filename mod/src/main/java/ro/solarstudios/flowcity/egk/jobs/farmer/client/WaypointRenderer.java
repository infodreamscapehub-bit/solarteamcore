package ro.solarstudios.flowcity.egk.jobs.farmer.client;

import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class WaypointRenderer {
    private static int lastDistance = -1;
    private static String cachedDistText = "";
    private static ResourceLocation lastDimension = null;
    private static String cachedWorldName = "";
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        boolean inside;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        ResourceLocation currentDim = mc.player.level().dimension().location();
        if (currentDim != lastDimension) {
            lastDimension = currentDim;
            cachedWorldName = currentDim.toString();
        }
        if (ClientAccess.claimedLandName == null || !cachedWorldName.equals(ClientAccess.claimedLandWorld)) {
            return;
        }
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        int minX = Math.min(ClientAccess.claimedLandX1, ClientAccess.claimedLandX2);
        int maxX = Math.max(ClientAccess.claimedLandX1, ClientAccess.claimedLandX2);
        int minZ = Math.min(ClientAccess.claimedLandZ1, ClientAccess.claimedLandZ2);
        int maxZ = Math.max(ClientAccess.claimedLandZ1, ClientAccess.claimedLandZ2);
        inside = px >= (double)minX && px <= (double)maxX && pz >= (double)minZ && pz <= (double)maxZ;
        if (inside) {
            ClientAccess.insideLandState = true;
            return;
        }
        if (ClientAccess.insideLandState) {
            double bdx = 0.0;
            if (px < (double)minX) {
                bdx = (double)minX - px;
            } else if (px > (double)maxX) {
                bdx = px - (double)maxX;
            }
            double bdz = 0.0;
            if (pz < (double)minZ) {
                bdz = (double)minZ - pz;
            } else if (pz > (double)maxZ) {
                bdz = pz - (double)maxZ;
            }
            double distToBoundary = Math.sqrt(bdx * bdx + bdz * bdz);
            if (distToBoundary <= 20.0) {
                return;
            }
            ClientAccess.insideLandState = false;
        }
        double centerX = (double)(ClientAccess.claimedLandX1 + ClientAccess.claimedLandX2) / 2.0;
        double centerZ = (double)(ClientAccess.claimedLandZ1 + ClientAccess.claimedLandZ2) / 2.0;
        double dx = centerX - px;
        double dz = centerZ - pz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double angleRad = Math.atan2(dz, dx) - Math.toRadians((double)mc.player.getYRot() - 270.0);
        float angleDegrees = (float)Math.toDegrees(angleRad);
        int boxW = 85;
        int boxH = 20;
        int boxX = (width - boxW) / 2;
        int boxY = 5;
        int bgColor = -803332572;
        int outlineColor = -13726889;
        int textColor = -1;
        graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, bgColor);
        graphics.fill(boxX, boxY, boxX + boxW, boxY + 1, outlineColor);
        graphics.fill(boxX, boxY + boxH - 1, boxX + boxW, boxY + boxH, outlineColor);
        graphics.fill(boxX, boxY + 1, boxX + 1, boxY + boxH - 1, outlineColor);
        graphics.fill(boxX + boxW - 1, boxY + 1, boxX + boxW, boxY + boxH - 1, outlineColor);
        int arrowX = boxX + 18;
        int arrowY = boxY + 10;
        graphics.pose().pushPose();
        graphics.pose().translate((float)arrowX, (float)arrowY, 0.0f);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angleDegrees));
        graphics.drawCenteredString(mc.font, "\u25b2", 0, -4, 5294200);
        graphics.pose().popPose();
        int currentDistance = (int)dist;
        if (currentDistance != lastDistance) {
            lastDistance = currentDistance;
            cachedDistText = currentDistance + "m";
        }
        graphics.drawString(mc.font, cachedDistText, boxX + 36, boxY + 6, textColor, false);
    };
}
