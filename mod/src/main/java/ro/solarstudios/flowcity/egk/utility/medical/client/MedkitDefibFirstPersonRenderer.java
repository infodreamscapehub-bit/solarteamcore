package ro.solarstudios.flowcity.egk.utility.medical.client;

import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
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
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedkitDefibClientAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.RadioPresentation;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class MedkitDefibFirstPersonRenderer {
    private MedkitDefibFirstPersonRenderer() {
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
        MedkitDefibEntity kit = MedkitDefibClientAnimator.findActiveKit((Player)player);
        if (kit == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible()) {
            return;
        }
        rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        if (kit.isSettingUp()) {
            sample = MedkitDefibClientAnimator.computeFirstPersonSetupPose(kit.getSetupProgress(pt), rightMain);
        } else if (kit.isMinigameActive()) {
            float shockU = kit.getClientShockProgress(pt);
            float shockPulse = shockU >= 0.0f ? (float)Math.sin((double)shockU * Math.PI) * (1.0f - shockU) : 0.0f;
            sample = MedkitDefibClientAnimator.computeFirstPersonMinigamePose(rightMain, shockPulse);
        } else if (kit.isDetaching()) {
            sample = MedkitDefibClientAnimator.computeFirstPersonDetachPose(kit.getDetachProgress(pt), rightMain);
        } else if (kit.isPickingUp()) {
            sample = TireRepairClientAnimator.computeFirstPersonPickupPose((float)kit.getPickupProgress(pt), (boolean)rightMain);
        } else {
            return;
        }
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();
        MedkitDefibFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, rightMain, sample.mainArm(), pose, buffer, light);
        MedkitDefibFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, !rightMain, sample.supportArm(), pose, buffer, light);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void renderArmPose(AbstractClientPlayer player, boolean right, TireRepairClientAnimator.FirstPersonArmPose armPose, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!armPose.visible()) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(armPose.wx(), armPose.wy(), armPose.wz());
            pose.mulPose(Axis.YP.rotationDegrees(armPose.yawDeg()));
            pose.mulPose(Axis.ZP.rotationDegrees(armPose.rollDeg()));
            pose.mulPose(Axis.XP.rotationDegrees(armPose.pitchDeg()));
            RadioPresentation.arm(pose, buffer, player, right, 0.0f, light);
        }
        finally {
            pose.popPose();
        }
    }
}
