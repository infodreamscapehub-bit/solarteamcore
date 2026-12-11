package ro.solarstudios.flowcity.maps.registry;

import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.maps.block.GPSBaseBlock;
import ro.solarstudios.flowcity.maps.block.GPSDirectionalBlock;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"flowcitycore");
    public static final RegistryObject<Block> GPS_INTERSECTION = BLOCKS.register("gps_intersection", GPSBaseBlock::new);
    public static final RegistryObject<Block> GPS_PATH = BLOCKS.register("gps_path", GPSBaseBlock::new);
    public static final RegistryObject<Block> GPS_ONEWAY = BLOCKS.register("gps_oneway", GPSDirectionalBlock::new);
    public static final RegistryObject<Block> GPS_TWOWAY = BLOCKS.register("gps_twoway", GPSDirectionalBlock::new);
}
