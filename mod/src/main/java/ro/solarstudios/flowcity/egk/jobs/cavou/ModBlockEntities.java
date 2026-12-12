package ro.solarstudios.flowcity.egk.jobs.cavou;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.entity.CavouBlockEntity;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCK_ENTITY_TYPES, (String)"ejobs");
    public static final RegistryObject<BlockEntityType<CavouBlockEntity>> CAVOU_BLOCK_ENTITY = BLOCK_ENTITIES.register("cavou_block_entity", () -> BlockEntityType.Builder.of(CavouBlockEntity::new, (Block[])new Block[]{(Block)ModBlocks.CAVOU_BLOCK.get()}).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
