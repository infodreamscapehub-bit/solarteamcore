package ro.solarstudios.flowcity.egk.jobs.core.registries;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.core.registries.CourierDropboxBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.CourierLockerBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.FluidBinBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.PostBoxBlock;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"ejobs");
    public static final RegistryObject<Block> COURIER_LOCKER = BLOCKS.register("courier_locker", () -> new CourierLockerBlock(BlockBehaviour.Properties.of().strength(3.0f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> COURIER_DROPBOX = BLOCKS.register("courier_dropbox", () -> new CourierDropboxBlock(BlockBehaviour.Properties.of().strength(2.0f).noOcclusion()));
    public static final RegistryObject<Block> POST_BOX = BLOCKS.register("post_box", () -> new PostBoxBlock(BlockBehaviour.Properties.of().strength(2.0f).noOcclusion()));
    public static final RegistryObject<Block> FLUID_BIN = BLOCKS.register("fluidbin", () -> new FluidBinBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
