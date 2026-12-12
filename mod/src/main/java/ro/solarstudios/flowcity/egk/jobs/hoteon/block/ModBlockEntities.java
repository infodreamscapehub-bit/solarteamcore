package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.EonAntennaBlockEntity;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCK_ENTITY_TYPES, (String)"hoteon");
    public static final RegistryObject<BlockEntityType<EonAntennaBlockEntity>> EON_ANTENNA = BLOCK_ENTITIES.register("eon_antenna_be", () -> BlockEntityType.Builder.of(EonAntennaBlockEntity::new, (Block[])new Block[]{(Block)ModBlocks.EON_ANTENNA.get()}).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
