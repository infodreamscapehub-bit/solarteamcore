package ro.solarstudios.flowcity.egk.jobs.cavou.event;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GhostEntity;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GraveRobberMerchant;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put((EntityType)ModEntities.GHOST.get(), GhostEntity.createAttributes().build());
        event.put((EntityType)ModEntities.MERCHANT.get(), GraveRobberMerchant.createAttributes().build());
    }
}
