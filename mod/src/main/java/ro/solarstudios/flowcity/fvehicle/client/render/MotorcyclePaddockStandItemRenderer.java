package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.model.MotorcyclePaddockStandModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class MotorcyclePaddockStandItemRenderer
extends BlockEntityWithoutLevelRenderer {
    private static MotorcyclePaddockStandItemRenderer instance;

    public MotorcyclePaddockStandItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    public static MotorcyclePaddockStandItemRenderer getInstance() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new MotorcyclePaddockStandItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        MotorcyclePaddockStandModel model = MotorcyclePaddockStandModel.getInstance();
        poseStack.pushPose();
        MotorcyclePaddockStandItemRenderer.applyItemTransform(displayContext, poseStack);
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)MotorcyclePaddockStandModel.TEXTURE_LOCATION));
        model.renderItemPair(poseStack, vc, packedLight, packedOverlay);
        poseStack.popPose();
    }

    public static void applyItemTransform(ItemDisplayContext displayContext, PoseStack poseStack) {
        if (displayContext == ItemDisplayContext.GUI) {
            poseStack.translate(0.5, 0.28, 0.5);
            poseStack.mulPose(Axis.XP.rotationDegrees(26.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(135.0f));
            poseStack.scale(0.58f, 0.58f, 0.58f);
        } else if (displayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
            poseStack.translate(0.56, 0.28, 0.44);
            poseStack.mulPose(Axis.YP.rotationDegrees(-34.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(16.0f));
            poseStack.scale(0.56f, 0.56f, 0.56f);
        } else if (displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            poseStack.translate(0.44, 0.28, 0.44);
            poseStack.mulPose(Axis.YP.rotationDegrees(34.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(16.0f));
            poseStack.scale(0.56f, 0.56f, 0.56f);
        } else if (displayContext == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            poseStack.translate(0.5, 0.36, 0.52);
            poseStack.mulPose(Axis.XP.rotationDegrees(72.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            poseStack.scale(0.48f, 0.48f, 0.48f);
        } else if (displayContext == ItemDisplayContext.GROUND) {
            poseStack.translate(0.5, 0.24, 0.5);
            poseStack.scale(0.46f, 0.46f, 0.46f);
        } else if (displayContext == ItemDisplayContext.FIXED) {
            poseStack.translate(0.5, 0.32, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            poseStack.scale(0.56f, 0.56f, 0.56f);
        } else {
            poseStack.translate(0.5, 0.3, 0.5);
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }
    }
}
