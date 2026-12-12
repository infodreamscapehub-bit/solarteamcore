package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleStandClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.render.TireRepairFirstPersonRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class MotorcycleStandFirstPersonRenderer {
    private MotorcycleStandFirstPersonRenderer() {
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        MotorcycleStandClientAnimator.ActiveSequence seq;
        ClientLevel level;
        LocalPlayer player;
        block2: {
            block3: {
                block1: {
                    Level level2;
                    Minecraft mc = Minecraft.getInstance();
                    player = mc.player;
                    if (player == null || player.isSpectator() || !((level2 = player.level()) instanceof ClientLevel)) break block1;
                    level = (ClientLevel)level2;
                    seq = MotorcycleStandClientAnimator.findActiveForPlayer((Player)player);
                    if (seq != null) break block2;
                    break block3;
                }
                return;
            }
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible()) {
            return;
        }
        float u = MotorcycleStandClientAnimator.getProgress(seq, level, event.getPartialTick());
        boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        TireRepairClientAnimator.FirstPersonPoseSample sample = MotorcycleStandClientAnimator.computeFirstPersonPose(seq, u, rightMain);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int light = event.getPackedLight();
        TireRepairFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, rightMain, sample.mainArm(), pose, buffer, light);
        TireRepairFirstPersonRenderer.renderArmPose((AbstractClientPlayer)player, !rightMain, sample.supportArm(), pose, buffer, light);
    }
}
