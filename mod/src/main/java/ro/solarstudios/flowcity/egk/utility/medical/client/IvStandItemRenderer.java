package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.utility.medical.IvStandItem;
import ro.solarstudios.flowcity.egk.utility.medical.client.IvStandModel;

public class IvStandItemRenderer
extends BlockEntityWithoutLevelRenderer {
    private static IvStandItemRenderer instance;

    public IvStandItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    public static IvStandItemRenderer getInstance() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new IvStandItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IvStandModel model = IvStandModel.getInstance();
        boolean hasBag = IvStandItem.hasBloodBag(stack);
        float fillRatio = hasBag ? (float)IvStandItem.getBloodTicks(stack) / 3600.0f : 0.0f;
        poseStack.pushPose();
        IvStandItemRenderer.applyItemTransform(displayContext, poseStack);
        model.renderStand(poseStack, buffer, packedLight, packedOverlay, hasBag, fillRatio, 0.0f);
        poseStack.popPose();
    }

    public static void applyItemTransform(ItemDisplayContext displayContext, PoseStack poseStack) {
        if (displayContext == ItemDisplayContext.GUI) {
            poseStack.translate(0.5, 0.09, 0.5);
            poseStack.mulPose(Axis.XP.rotationDegrees(12.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(-28.0f));
            poseStack.scale(0.58f, 0.58f, 0.58f);
        } else if (displayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
            poseStack.translate(0.56, 0.14, 0.48);
            poseStack.mulPose(Axis.YP.rotationDegrees(-24.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(8.0f));
            poseStack.scale(0.46f, 0.46f, 0.46f);
        } else if (displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            poseStack.translate(0.44, 0.14, 0.48);
            poseStack.mulPose(Axis.YP.rotationDegrees(24.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(8.0f));
            poseStack.scale(0.46f, 0.46f, 0.46f);
        } else if (displayContext == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            poseStack.translate(0.5, 0.22, 0.52);
            poseStack.mulPose(Axis.XP.rotationDegrees(20.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(18.0f));
            poseStack.scale(0.42f, 0.42f, 0.42f);
        } else if (displayContext == ItemDisplayContext.GROUND) {
            poseStack.translate(0.5, 0.14, 0.5);
            poseStack.scale(0.45f, 0.45f, 0.45f);
        } else if (displayContext == ItemDisplayContext.FIXED) {
            poseStack.translate(0.5, 0.08, 0.5);
            poseStack.scale(0.58f, 0.58f, 0.58f);
        } else {
            poseStack.translate(0.5, 0.1, 0.5);
            poseStack.scale(0.55f, 0.55f, 0.55f);
        }
    }
}
