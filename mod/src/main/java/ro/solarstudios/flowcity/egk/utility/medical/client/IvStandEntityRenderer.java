package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.egk.utility.medical.IvStandEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.IvStandModel;

public class IvStandEntityRenderer
extends EntityRenderer<IvStandEntity> {
    public IvStandEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.24f;
    }

    public ResourceLocation getTextureLocation(IvStandEntity entity) {
        return IvStandModel.TEXTURE_LOCATION;
    }

    public void render(IvStandEntity stand, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        boolean hasBag = stand.hasBloodBag();
        float fillRatio = hasBag ? (float)stand.getBloodTicks() / 3600.0f : 0.0f;
        float yaw = Mth.lerp((float)partialTicks, (float)stand.yRotO, (float)stand.getYRot());
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
        IvStandModel.getInstance().renderStand(poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY, hasBag, fillRatio, 0.0f);
        poseStack.popPose();
        super.render((Entity)stand, entityYaw, partialTicks, poseStack, buffers, packedLight);
    }
}
