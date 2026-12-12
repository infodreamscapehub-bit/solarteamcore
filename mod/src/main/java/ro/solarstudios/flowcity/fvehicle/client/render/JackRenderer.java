package ro.solarstudios.flowcity.fvehicle.client.render;

import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class JackRenderer
extends EntityRenderer<EntityJack> {
    public JackRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager);
    }

    public ResourceLocation getTextureLocation(EntityJack entity) {
        return null;
    }

    public void render(EntityJack jack, float p_225623_2_, float partialTicks, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int light) {
    }
}
