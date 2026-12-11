package ro.solarstudios.flowcity.egk.ecapes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Pelerinele FlowCity pe jucator. EGK folosea un mixin pe getCloakTextureLocation; aici desenam un strat propriu
 * (aceeasi miscare ca pelerina vanilla). Daca jucatorul are si o pelerina Mojang, o lasam pe aceea.
 */
public class FlowCapeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public FlowCapeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public static void addLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            LivingEntityRenderer<?, ?> r = e.getSkin(skin);
            if (r instanceof PlayerRenderer pr) pr.addLayer(new FlowCapeLayer(pr));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buf, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        String id = ClientAccess.activeCapes.get(player.getUUID());
        if (id == null || id.equals("none")) return;
        if (player.isInvisible() || !player.isModelPartShown(PlayerModelPart.CAPE) || player.getCloakTextureLocation() != null) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        ResourceLocation tex = ClientAccess.getCapeTexture(id);
        pose.pushPose();
        pose.translate(0.0F, 0.0F, 0.125F);
        double d0 = Mth.lerp(partialTicks, player.xCloakO, player.xCloak) - Mth.lerp(partialTicks, player.xo, player.getX());
        double d1 = Mth.lerp(partialTicks, player.yCloakO, player.yCloak) - Mth.lerp(partialTicks, player.yo, player.getY());
        double d2 = Mth.lerp(partialTicks, player.zCloakO, player.zCloak) - Mth.lerp(partialTicks, player.zo, player.getZ());
        float f = Mth.rotLerp(partialTicks, player.yBodyRotO, player.yBodyRot);
        double d3 = Mth.sin(f * ((float) Math.PI / 180F));
        double d4 = -Mth.cos(f * ((float) Math.PI / 180F));
        float f1 = Mth.clamp((float) d1 * 10.0F, -6.0F, 32.0F);
        float f2 = Mth.clamp((float) (d0 * d3 + d2 * d4) * 100.0F, 0.0F, 150.0F);
        float f3 = Mth.clamp((float) (d0 * d4 - d2 * d3) * 100.0F, -20.0F, 20.0F);
        float f4 = Mth.lerp(partialTicks, player.oBob, player.bob);
        f1 += Mth.sin(Mth.lerp(partialTicks, player.walkDistO, player.walkDist) * 6.0F) * 32.0F * f4;
        if (player.isCrouching()) f1 += 25.0F;
        pose.mulPose(Axis.XP.rotationDegrees(6.0F + f2 / 2.0F + f1));
        pose.mulPose(Axis.ZP.rotationDegrees(f3 / 2.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - f3 / 2.0F));
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(tex));
        this.getParentModel().renderCloak(pose, vc, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
