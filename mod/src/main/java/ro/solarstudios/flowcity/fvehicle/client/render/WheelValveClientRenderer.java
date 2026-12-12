package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.model.TireRepairKitModel;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.util.WheelValveAnchor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public final class WheelValveClientRenderer {
    @Nullable
    private static TireRepairKitModel valveModel;

    private WheelValveClientRenderer() {
    }

    private static TireRepairKitModel getValveModel() {
        if (valveModel == null) {
            valveModel = new TireRepairKitModel();
        }
        return valveModel;
    }

    public static boolean canSplitItemWheel(@Nullable WheeledVehicleEntity vehicle, int wheelIndex) {
        if (vehicle == null || wheelIndex < 0 || wheelIndex >= vehicle.wheelCount()) {
            return true;
        }
        ItemStack stack = vehicle.getWheelStack(wheelIndex);
        return !stack.isEmpty() && RenderUtil.canRenderDamagedWheelModel(RenderUtil.getModel(stack));
    }

    public static Vec3 getWheelValveChuckWorldPos(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks) {
        boolean canSplit = WheelValveClientRenderer.canSplitItemWheel(vehicle, wheelIndex);
        return WheelValveAnchor.computeWorldValvePose(vehicle, wheelIndex, partialTicks, canSplit).chuckPos();
    }

    public static Vec3 getWheelValveOutwardDir(WheeledVehicleEntity vehicle, int wheelIndex, float partialTicks) {
        boolean canSplit = WheelValveClientRenderer.canSplitItemWheel(vehicle, wheelIndex);
        return WheelValveAnchor.computeWorldValvePose(vehicle, wheelIndex, partialTicks, canSplit).outwardDir();
    }

    public static void renderInCurrentRimFrame(@Nullable WheeledVehicleEntity vehicle, int slot, WheelValveAnchor.RimProfile profile, int outwardSignInCurrentPose, float worldScaleX, float worldScaleY, float worldScaleZ, PoseStack pose, MultiBufferSource buffers, int packedLight, float partialTicks) {
        if (vehicle == null || slot < 0 || !vehicle.isWheelDamaged(slot)) {
            return;
        }
        boolean capVisible = !TireRepairClientAnimator.isWheelChuckConnected(vehicle, slot, partialTicks);
        float invX = 1.0f / Math.max(0.05f, worldScaleX);
        float invY = 1.0f / Math.max(0.05f, worldScaleY);
        float invZ = 1.0f / Math.max(0.05f, worldScaleZ);
        pose.pushPose();
        pose.translate((double)outwardSignInCurrentPose * profile.rimFaceXUnits() / 16.0, -profile.rimRadiusUnits() / 16.0, 0.0);
        pose.scale(invX, invY, invZ);
        pose.mulPose(Axis.YP.rotationDegrees((float)outwardSignInCurrentPose * 90.0f));
        pose.mulPose(Axis.XP.rotationDegrees(-18.0f));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TireRepairKitModel.TEXTURE_ENTITY));
        WheelValveClientRenderer.getValveModel().renderValve(pose, vc, packedLight, OverlayTexture.NO_OVERLAY, capVisible);
        pose.popPose();
    }

    public static void renderForItemWheelHub(@Nullable WheeledVehicleEntity vehicle, Wheel wheel, int slot, int outwardSignInCurrentPose, float spinDegrees, PoseStack pose, MultiBufferSource buffers, int packedLight, float partialTicks) {
        if (vehicle == null || slot < 0 || !vehicle.isWheelDamaged(slot)) {
            return;
        }
        float bodyScale = (float)vehicle.getProperties().getBodyPosition().getScale();
        pose.pushPose();
        pose.translate(0.0, WheelValveAnchor.RimProfile.ITEM_WHEEL.dropUnits() / 16.0, 0.0);
        if (Math.abs(spinDegrees) > 1.0E-4f) {
            pose.mulPose(Axis.XP.rotationDegrees(spinDegrees));
        }
        WheelValveClientRenderer.renderInCurrentRimFrame(vehicle, slot, WheelValveAnchor.RimProfile.ITEM_WHEEL, outwardSignInCurrentPose, wheel.getScaleX() * bodyScale, wheel.getScaleY() * bodyScale, wheel.getScaleZ() * bodyScale, pose, buffers, packedLight, partialTicks);
        pose.popPose();
    }
}
