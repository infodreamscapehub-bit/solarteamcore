package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.model.TireRepairKitModel;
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

public class TireRepairKitItemRenderer
extends BlockEntityWithoutLevelRenderer {
    private static TireRepairKitItemRenderer instance;
    private TireRepairKitModel model;

    public TireRepairKitItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    public static TireRepairKitItemRenderer getInstance() {
        if (instance == null) {
            Minecraft mc = Minecraft.getInstance();
            instance = new TireRepairKitItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return instance;
    }

    private TireRepairKitModel getOrBakeModel() {
        if (this.model == null) {
            this.model = new TireRepairKitModel();
        }
        return this.model;
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        TireRepairKitModel kitModel = this.getOrBakeModel();
        int remainingUses = stack.isEmpty() ? 4 : Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        poseStack.pushPose();
        float doorProgress = TireRepairKitItemRenderer.applyItemTransform(displayContext, poseStack);
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TireRepairKitModel.TEXTURE_ENTITY));
        kitModel.renderCompressor(poseStack, vc, packedLight, packedOverlay, doorProgress, 0.0f, false, false, remainingUses, 0.0f);
        poseStack.popPose();
    }

    public static float applyItemTransform(ItemDisplayContext displayContext, PoseStack poseStack) {
        if (displayContext == ItemDisplayContext.GUI) {
            TireRepairKitItemRenderer.applyGuiTransform(poseStack);
            return 0.0f;
        }
        if (displayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
            poseStack.translate(0.56, 0.24, 0.44);
            poseStack.mulPose(Axis.YP.rotationDegrees(-32.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
            poseStack.scale(1.85f, 1.85f, 1.85f);
            return 1.0f;
        }
        if (displayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            poseStack.translate(0.44, 0.24, 0.44);
            poseStack.mulPose(Axis.YP.rotationDegrees(32.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
            poseStack.scale(1.85f, 1.85f, 1.85f);
            return 1.0f;
        }
        if (displayContext == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
            poseStack.translate(0.5, 0.46, 0.5);
            poseStack.mulPose(Axis.XP.rotationDegrees(78.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
            poseStack.scale(0.95f, 0.95f, 0.95f);
            poseStack.translate(0.0, -0.2, 0.0);
            return 0.0f;
        }
        if (displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
            poseStack.translate(0.5, 0.46, 0.5);
            poseStack.mulPose(Axis.XP.rotationDegrees(78.0f));
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            poseStack.scale(0.95f, 0.95f, 0.95f);
            poseStack.translate(0.0, -0.2, 0.0);
            return 0.0f;
        }
        if (displayContext == ItemDisplayContext.GROUND) {
            poseStack.translate(0.5, 0.25, 0.5);
            poseStack.scale(0.85f, 0.85f, 0.85f);
            return 0.0f;
        }
        if (displayContext == ItemDisplayContext.FIXED) {
            poseStack.translate(0.5, 0.27, 0.48);
            poseStack.mulPose(Axis.YP.rotationDegrees(-24.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
            poseStack.scale(2.15f, 2.15f, 2.15f);
            return 1.0f;
        }
        poseStack.translate(0.5, 0.3, 0.5);
        return 0.0f;
    }

    public static void applyGuiTransform(PoseStack poseStack) {
        poseStack.translate(0.5, 0.554, 0.5);
        poseStack.scale(2.4f, 2.4f, 2.4f);
        poseStack.mulPose(Axis.XP.rotationDegrees(28.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(-35.0f));
        poseStack.translate(0.0, -0.11, 0.0);
    }
}
