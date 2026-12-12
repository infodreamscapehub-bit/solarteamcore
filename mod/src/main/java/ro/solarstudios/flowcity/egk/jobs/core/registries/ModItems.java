package ro.solarstudios.flowcity.egk.jobs.core.registries;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.sudor.item.WeldingMaskItem;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"ejobs");
    public static final RegistryObject<Item> COURIER_PACKAGE = ITEMS.register("courier_package", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PIZZA = ITEMS.register("pizza", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PIZZA_BAG = ITEMS.register("pizza_bag", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GARBAGE_BAG_EMPTY = ITEMS.register("garbage_bag_empty", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GARBAGE_BAG_FULL = ITEMS.register("garbage_bag_full", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> COURIER_LOCKER_ITEM = ITEMS.register("courier_locker", () -> new BlockItem((Block)ModBlocks.COURIER_LOCKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> COURIER_DROPBOX_ITEM = ITEMS.register("courier_dropbox", () -> new BlockItem((Block)ModBlocks.COURIER_DROPBOX.get(), new Item.Properties()));
    public static final RegistryObject<Item> POST_BOX_ITEM = ITEMS.register("post_box", () -> new BlockItem((Block)ModBlocks.POST_BOX.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_BIN_ITEM = ITEMS.register("fluidbin", () -> new BlockItem((Block)ModBlocks.FLUID_BIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> WELDING_ROD = ITEMS.register("welding_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BLOWTORCH = ITEMS.register("blowtorch", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WELDING_MASK = ITEMS.register("welding_mask", () -> new WeldingMaskItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WELDER_TABLET = ITEMS.register("welder_tablet", () -> new Item(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
