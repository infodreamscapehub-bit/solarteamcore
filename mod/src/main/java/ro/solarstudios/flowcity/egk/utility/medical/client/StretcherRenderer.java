package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.StretcherAnimation;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT}, bus=Mod.EventBusSubscriber.Bus.MOD)
public class StretcherRenderer
extends EntityRenderer<StretcherEntity> {
    /** Model Blockbench propriu (tools/gen_stretcher.py); cel GeckoLib EGK era doar criptat. */
    public static final ResourceLocation MODEL = new ResourceLocation("eutility", "entity/stretcher");
    private static final ResourceLocation TEXTURE = new ResourceLocation("fvehicle", "textures/vehicle/flowrp/cars.png");

    public StretcherRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.56f;
    }

    @SubscribeEvent
    public static void registerModel(net.minecraftforge.client.event.ModelEvent.RegisterAdditional e) {
        e.register(MODEL);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer((EntityType)StretcherEntity.TYPE.get(), StretcherRenderer::new);
    }

    public boolean shouldRender(StretcherEntity cart, Frustum frustum, double x, double y, double z) {
        Entity camera = Minecraft.getInstance().getCameraEntity();
        return camera != null && camera.getUUID().equals(cart.handle()) || super.shouldRender((Entity)cart, frustum, x, y, z);
    }

    public ResourceLocation getTextureLocation(StretcherEntity cart) {
        return TEXTURE;
    }

    public void render(StretcherEntity cart, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        Player holder = StretcherAnimation.holder(cart);
        if (holder == null) {
            StretcherAnimation.dock(cart, pose, partial);
            pose.mulPose(Axis.YP.rotationDegrees(-StretcherAnimation.dockYaw(cart, yaw, partial)));
        } else {
            Vec3 offset = StretcherAnimation.center(cart, holder, partial).subtract(StretcherAnimation.renderPosition(cart, partial));
            pose.translate(offset.x, offset.y, offset.z);
            pose.mulPose(Axis.YP.rotationDegrees(-StretcherAnimation.cartYaw(cart, holder, partial)));
            StretcherAnimation.firstPersonGrip(holder, pose, buffers, light);
        }
        float scale = 1.2f;
        pose.scale(scale, scale, scale);
        pose.translate(0.0, 0.5, 0.0);
        ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil.renderColoredModel(Minecraft.getInstance().getModelManager().getModel(MODEL),
            net.minecraft.world.item.ItemDisplayContext.NONE, false, pose, buffers, -1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render((Entity)cart, yaw, partial, pose, buffers, light);
    }
}
