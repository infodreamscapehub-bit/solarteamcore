package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.BackpackVisualState;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanArmorRenderer;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;

@OnlyIn(value=Dist.CLIENT)
public class BackpackRenderLayer
extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private GhiozdanArmorRenderer renderer;
    private static final ResourceLocation DEFAULT_TEXTURE = new ResourceLocation("egk", "textures/armor/ghiozdan.png");

    public BackpackRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        GhiozdanItem backpackItem;
        ItemStack backpackStack;
        block3: {
            block4: {
                block2: {
                    Item item;
                    if (player == null || player.isSpectator() || player.isInvisible()) {
                        return;
                    }
                    if (player.getMainHandItem().getItem() instanceof GhiozdanItem || player.getOffhandItem().getItem() instanceof GhiozdanItem) {
                        return;
                    }
                    ItemStack itemStack = backpackStack = player == Minecraft.getInstance().player ? GhiozdanItem.getFirstBackpack((Player)player) : BackpackVisualState.get(player.getId());
                    if (backpackStack.isEmpty() || !((item = backpackStack.getItem()) instanceof GhiozdanItem)) break block2;
                    backpackItem = (GhiozdanItem)item;
                    if (this.renderer != null) break block3;
                    break block4;
                }
                return;
            }
            this.renderer = new GhiozdanArmorRenderer();
        }
        PlayerModel playerModel = (PlayerModel)this.getParentModel();
        this.renderer.prepForRender((Entity)player, backpackStack, EquipmentSlot.CHEST, (HumanoidModel)playerModel);
        poseStack.pushPose();
        ResourceLocation texture = backpackItem.getTextureLocation();
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)texture));
        int color = backpackItem.getColor(backpackStack);
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        this.renderer.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, r, g, b, 1.0f);
        poseStack.popPose();
    }
}
