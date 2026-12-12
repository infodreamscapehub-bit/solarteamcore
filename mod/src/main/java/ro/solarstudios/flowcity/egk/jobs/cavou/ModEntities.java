package ro.solarstudios.flowcity.egk.jobs.cavou;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GhostEntity;
import ro.solarstudios.flowcity.egk.jobs.cavou.entity.GraveRobberMerchant;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ENTITY_TYPES, (String)"ejobs");
    public static final RegistryObject<EntityType<GhostEntity>> GHOST = ENTITIES.register("ghost", () -> EntityType.Builder.of(GhostEntity::new, (MobCategory)MobCategory.MONSTER).sized(0.6f, 1.95f).build(new ResourceLocation("ejobs", "ghost").toString()));
    public static final RegistryObject<EntityType<GraveRobberMerchant>> MERCHANT = ENTITIES.register("grave_robber_merchant", () -> EntityType.Builder.of(GraveRobberMerchant::new, (MobCategory)MobCategory.CREATURE).sized(0.6f, 1.95f).build(new ResourceLocation("ejobs", "grave_robber_merchant").toString()));

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
