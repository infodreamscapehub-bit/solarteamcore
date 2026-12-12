package ro.solarstudios.flowcity.egk.jobs.core.registries;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricCabinBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.PowerBoxBlock;

public class ElectricityRegistry {
    public static final String NAMESPACE = "ejobs";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"ejobs");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"ejobs");
    public static final RegistryObject<Block> WORKBENCH = BLOCKS.register("workbench", () -> new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final RegistryObject<Block> ELECTRIC_CABIN = BLOCKS.register("electric_cabin", () -> new ElectricCabinBlock(BlockBehaviour.Properties.of().strength(4.0f)));
    public static final RegistryObject<Block> POWER_BOX = BLOCKS.register("power_box", () -> new PowerBoxBlock(BlockBehaviour.Properties.of().strength(3.0f)));
    public static final RegistryObject<Block> ELECTRIC_LAMP = BLOCKS.register("electric_lamp", () -> new Block(BlockBehaviour.Properties.of().strength(1.5f)));
    public static final RegistryObject<Item> WIRE = ITEMS.register("wire", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWER_WRENCH = ITEMS.register("power_wrench", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WEATHER_TABLET = ITEMS.register("weather_tablet", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WORKBENCH_ITEM = ITEMS.register("workbench", () -> new BlockItem((Block)WORKBENCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> ELECTRIC_CABIN_ITEM = ITEMS.register("electric_cabin", () -> new BlockItem((Block)ELECTRIC_CABIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> POWER_BOX_ITEM = ITEMS.register("power_box", () -> new BlockItem((Block)POWER_BOX.get(), new Item.Properties()));
    public static final RegistryObject<Item> ELECTRIC_LAMP_ITEM = ITEMS.register("electric_lamp", () -> new BlockItem((Block)ELECTRIC_LAMP.get(), new Item.Properties()));
    public static final RegistryObject<Item> CIRCUIT_BOARD = ITEMS.register("circuit_board", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CPU = ITEMS.register("cpu", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SCREEN = ITEMS.register("screen", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INSULATOR = ITEMS.register("insulator", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> METAL_CASING = ITEMS.register("metal_casing", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MOTOR_CORE = ITEMS.register("motor_core", () -> new Item(new Item.Properties()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
