package ro.solarstudios.flowcity.egk.jobs.cavou.entity.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class GhostRenderer
extends ZombieRenderer {
    private static final ResourceLocation GHOST_TEXTURE = new ResourceLocation("ejobs", "textures/entity/ghost.png");

    public GhostRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public ResourceLocation getTextureLocation(Zombie entity) {
        return GHOST_TEXTURE;
    }
}
