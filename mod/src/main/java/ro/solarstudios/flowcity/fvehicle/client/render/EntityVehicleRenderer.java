package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.culling.VehicleCullingManager;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class EntityVehicleRenderer<T extends VehicleEntity>
extends EntityRenderer<T> {
    private final AbstractVehicleRenderer<T> wrapper;

    public EntityVehicleRenderer(EntityRendererProvider.Context renderManager, AbstractVehicleRenderer<T> wrapper) {
        super(renderManager);
        this.wrapper = wrapper;
    }

    public AbstractVehicleRenderer<T> getWrapper() {
        return this.wrapper;
    }

    public boolean shouldRender(T entity, Frustum camera, double camX, double camY, double camZ) {
        if (!super.shouldRender(entity, camera, camX, camY, camZ)) {
            return false;
        }
        return VehicleCullingManager.shouldRender(entity, camera, camX, camY, camZ);
    }

    public ResourceLocation getTextureLocation(T entity) {
        return null;
    }

    public void render(T entity, float entityYaw, float partialTicks, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
        if (!entity.isAlive()) {
            return;
        }
        if (entity.getVehicle() instanceof EntityJack) {
            return;
        }
        matrixStack.pushPose();
        this.wrapper.applyPreRotations(entity, matrixStack, partialTicks);
        matrixStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        this.setupBreakAnimation((VehicleEntity)(entity), matrixStack, partialTicks);
        EntityRayTracer.instance().renderRayTraceElements(entity, matrixStack, renderTypeBuffer, 0.0f);
        this.wrapper.setupTransformsAndRender(entity, matrixStack, renderTypeBuffer, partialTicks, light);
        matrixStack.popPose();
    }

    private void setupBreakAnimation(VehicleEntity vehicle, PoseStack matrixStack, float partialTicks) {
        float timeSinceHit = (float)vehicle.getTimeSinceHit() - partialTicks;
        if (timeSinceHit > 0.0f) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin((float)timeSinceHit) * timeSinceHit));
        }
    }
}
