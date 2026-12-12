package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.RadioPresentation;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class TireRepairFirstPersonRenderer {
    private TireRepairFirstPersonRenderer() {
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        TireRepairClientAnimator.FirstPersonPoseSample sample;
        boolean rightMain;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        float pt = event.getPartialTick();
        TireRepairKitEntity kit = TireRepairClientAnimator.findActiveKit((Player)player);
        if (kit == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible()) {
            return;
        }
        boolean bl = rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        if (kit.isSettingUp()) {
            float lateral = TireRepairClientAnimator.computeFirstPersonWheelLateral((Player)player, kit);
            sample = TireRepairClientAnimator.computeFirstPersonSetupPose(kit.getSetupProgress(pt), rightMain, lateral);
        } else {
            if (!kit.isPickingUp()) {
                return;
            }
            sample = TireRepairClientAnimator.computeFirstPersonPickupPose(kit.getPickupProgress(pt), rightMain);
        }
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();
        TireRepairFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, rightMain, sample.mainArm(), pose, buffer, light);
        TireRepairFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, !rightMain, sample.supportArm(), pose, buffer, light);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void renderArmPose(AbstractClientPlayer player, boolean right, TireRepairClientAnimator.FirstPersonArmPose armPose, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!armPose.visible()) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(armPose.wx(), armPose.wy(), armPose.wz());
            pose.mulPose(Axis.YP.rotationDegrees(armPose.yawDeg()));
            pose.mulPose(Axis.ZP.rotationDegrees(armPose.rollDeg()));
            pose.mulPose(Axis.XP.rotationDegrees(armPose.pitchDeg()));
            RadioPresentation.arm((PoseStack)pose, (MultiBufferSource)buffer, (AbstractClientPlayer)player, (boolean)right, (float)0.0f, (int)light);
        }
        finally {
            pose.popPose();
        }
    }
}
