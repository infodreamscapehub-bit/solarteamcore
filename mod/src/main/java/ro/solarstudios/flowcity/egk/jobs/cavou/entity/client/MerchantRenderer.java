package ro.solarstudios.flowcity.egk.jobs.cavou.entity.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GraveRobberMerchant;

@OnlyIn(value=Dist.CLIENT)
public class MerchantRenderer
extends MobRenderer<GraveRobberMerchant, VillagerModel<GraveRobberMerchant>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/entity/villager/villager.png");

    public MerchantRenderer(EntityRendererProvider.Context context) {
        super(context, (EntityModel)new VillagerModel(context.bakeLayer(ModelLayers.VILLAGER)), 0.5f);
    }

    public ResourceLocation getTextureLocation(GraveRobberMerchant entity) {
        return TEXTURE;
    }
}
