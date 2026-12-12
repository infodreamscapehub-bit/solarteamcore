package ro.solarstudios.flowcity.egk.jobs.hoteon.block;

import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.CustomShapeBlock;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.EonAntennaBlock;
import ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"hoteon");
    public static final RegistryObject<Block> EON_ANTENNA = ModBlocks.registerBlock("eon_antenna", EonAntennaBlock::new);
    public static final RegistryObject<Block> BATERIE = ModBlocks.registerBlock("baterie", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)4.0, (double)0.0, (double)3.0, (double)12.0, (double)12.5, (double)13.0)));
    public static final RegistryObject<Block> COMMUTATOR = ModBlocks.registerBlock("commutator", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)0.0, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)16.0)));
    public static final RegistryObject<Block> CRT = ModBlocks.registerBlock("crt", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)2.0, (double)0.0, (double)0.0, (double)14.0, (double)12.0, (double)16.0)));
    public static final RegistryObject<Block> FE_BRIDGE_H = ModBlocks.registerBlock("fe_bridge_h", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)2.0, (double)2.0, (double)2.0, (double)16.0, (double)14.0, (double)14.0)));
    public static final RegistryObject<Block> HV_BREAKER_BLOCK = ModBlocks.registerBlock("hv_breaker_block", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)0.0, (double)0.0, (double)0.0, (double)16.0, (double)16.0, (double)16.0)));
    public static final RegistryObject<Block> MOTOR_ELECTRIC = ModBlocks.registerBlock("motor_electric", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)0.5, (double)0.0, (double)0.0, (double)15.5, (double)14.0, (double)16.0)));
    public static final RegistryObject<Block> SMALL = ModBlocks.registerBlock("small", () -> new CustomShapeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).requiresCorrectToolForDrops(), Block.box((double)2.0, (double)0.0, (double)0.0, (double)14.0, (double)16.0, (double)16.0)));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject toReturn = BLOCKS.register(name, block);
        ModBlocks.registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> RegistryObject<Item> registerBlockItem(String name, RegistryObject<T> block) {
        return ModItems.ITEMS.register(name, () -> new BlockItem((Block)block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
