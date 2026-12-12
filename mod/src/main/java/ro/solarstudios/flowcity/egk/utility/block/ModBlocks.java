package ro.solarstudios.flowcity.egk.utility.block;

import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.medical.HospitalBedBlock;

/** Blocurile EGK eUtility aduse in FlowCity (deocamdata: patul de spital). */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "eutility");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "eutility");
    public static final RegistryObject<Block> HOSPITAL_BED = BLOCKS.register("hospital_bed", HospitalBedBlock::new);
    public static final RegistryObject<Item> HOSPITAL_BED_ITEM = ITEMS.register("hospital_bed", () -> new BedItem(HOSPITAL_BED.get(), new Item.Properties().stacksTo(1)));

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
