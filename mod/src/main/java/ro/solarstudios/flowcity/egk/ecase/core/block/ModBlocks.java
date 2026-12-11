package ro.solarstudios.flowcity.egk.ecase.core.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.ecase.core.block.CrateBlock;
import ro.solarstudios.flowcity.egk.ecase.core.block.CrateBlockEntity;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"flowcitycore");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"flowcitycore");
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCK_ENTITY_TYPES, (String)"flowcitycore");
    public static final RegistryObject<Block> CRATE_BLOCK = BLOCKS.register("crate_block", () -> new CrateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<Item> CRATE_BLOCK_ITEM = ITEMS.register("crate_block", () -> new BlockItem((Block)CRATE_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CrateBlockEntity>> CRATE_BLOCK_ENTITY = BLOCK_ENTITIES.register("crate_block", () -> BlockEntityType.Builder.of(CrateBlockEntity::new, (Block[])new Block[]{(Block)CRATE_BLOCK.get()}).build(null));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
    }
}
