package ro.solarstudios.flowcity.maps.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.maps.item.GPSWrenchItem;
import ro.solarstudios.flowcity.maps.registry.ModBlocks;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"flowcitycore");
    public static final RegistryObject<Item> GPS_INTERSECTION = ITEMS.register("gps_intersection", () -> new BlockItem((Block)ModBlocks.GPS_INTERSECTION.get(), new Item.Properties()));
    public static final RegistryObject<Item> GPS_PATH = ITEMS.register("gps_path", () -> new BlockItem((Block)ModBlocks.GPS_PATH.get(), new Item.Properties()));
    public static final RegistryObject<Item> GPS_ONEWAY = ITEMS.register("gps_oneway", () -> new BlockItem((Block)ModBlocks.GPS_ONEWAY.get(), new Item.Properties()));
    public static final RegistryObject<Item> GPS_TWOWAY = ITEMS.register("gps_twoway", () -> new BlockItem((Block)ModBlocks.GPS_TWOWAY.get(), new Item.Properties()));
    public static final RegistryObject<Item> GPS_WRENCH = ITEMS.register("gps_wrench", GPSWrenchItem::new);
}
