package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public abstract class AbstractTrailerRenderer<T extends TrailerEntity>
extends AbstractVehicleRenderer<T> {
    public AbstractTrailerRenderer(Supplier<VehicleProperties> defaultProperties) {
        super(defaultProperties);
    }

    protected void renderWheel(@Nullable T vehicle, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, boolean right, float offsetX, float offsetY, float offsetZ, float wheelScale, float partialTicks, int light) {
        matrixStack.pushPose();
        matrixStack.translate(offsetX, offsetY, offsetZ);
        if (right) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        if (vehicle != null) {
            float wheelRotation = ((TrailerEntity)(vehicle)).prevWheelRotation + (((TrailerEntity)(vehicle)).wheelRotation - ((TrailerEntity)(vehicle)).prevWheelRotation) * partialTicks;
            matrixStack.mulPose(Axis.XP.rotationDegrees(right ? wheelRotation : -wheelRotation));
        }
        matrixStack.scale(wheelScale, wheelScale, wheelScale);
        RenderUtil.renderColoredModel(RenderUtil.getModel(new ItemStack((ItemLike)ModItems.STANDARD_WHEEL.get())), ItemDisplayContext.NONE, false, matrixStack, renderTypeBuffer, -1, light, OverlayTexture.NO_OVERLAY);
        matrixStack.popPose();
    }
}
