package ro.solarstudios.flowcity.egk.jobs.cavou.event;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.client.GhostRenderer;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.client.MerchantRenderer;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ClientModEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer((EntityType)ModEntities.GHOST.get(), GhostRenderer::new);
        event.registerEntityRenderer((EntityType)ModEntities.MERCHANT.get(), MerchantRenderer::new);
    }
}
