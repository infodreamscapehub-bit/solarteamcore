package ro.solarstudios.flowcity.egk.jobs.hoteon.item;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"hoteon");
    public static final RegistryObject<Item> PLIERS = ITEMS.register("pliers", () -> new Item(new Item.Properties().durability(100)));
    public static final RegistryObject<Item> SCREWDRIVER = ITEMS.register("screwdriver", () -> new Item(new Item.Properties().durability(100)));
    public static final RegistryObject<Item> DIGITAL_MULTIMETER = ITEMS.register("digital_multimeter", () -> new Item(new Item.Properties().durability(100)));
    public static final RegistryObject<Item> COPPER_WIRE = ITEMS.register("copper_wire", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EON_CPU = ITEMS.register("eon_cpu", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EON_HARD_DRIVE = ITEMS.register("eon_hard_drive", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> COPPER_COIL = ITEMS.register("copper_coil", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> LITHIUM_BATTERY = ITEMS.register("lithium_battery", () -> new Item(new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
