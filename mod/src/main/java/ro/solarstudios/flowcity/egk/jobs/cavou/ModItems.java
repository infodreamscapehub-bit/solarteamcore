package ro.solarstudios.flowcity.egk.jobs.cavou;

import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModEntities;
import ro.solarstudios.flowcity.egk.jobs.cavou.item.CrowbarItem;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"ejobs");
    public static final RegistryObject<Item> CROSS = ITEMS.register("cross", () -> new Item(new Item.Properties().defaultDurability(50)));
    public static final RegistryObject<Item> ANCIENT_BRONZE_COIN = ITEMS.register("ancient_bronze_coin", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ANCIENT_GOLD_COIN = ITEMS.register("ancient_gold_coin", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ANCIENT_SILVER_COIN = ITEMS.register("ancient_silver_coin", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> GOLDEN_DAGGER = ITEMS.register("golden_dagger", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CROWBAR = ITEMS.register("crowbar", () -> new CrowbarItem(new Item.Properties().defaultDurability(150)));
    public static final RegistryObject<Item> GOLD_CHAIN = ITEMS.register("gold_chain", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> GOLD_RING = ITEMS.register("gold_ring", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ROYAL_CROWN = ITEMS.register("royal_crown", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> SILVER_CHAIN = ITEMS.register("silver_chain", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> SILVER_RING = ITEMS.register("silver_ring", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ALUMINUM_TEETH = ITEMS.register("aluminum_teeth", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ALUMINUM_DOG_TAG = ITEMS.register("aluminum_dog_tag", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> GHOST_SPAWN_EGG = ITEMS.register("ghost_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.GHOST, 0x1A1A1A, 0x7A0000, new Item.Properties()));
    public static final RegistryObject<Item> MERCHANT_SPAWN_EGG = ITEMS.register("merchant_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.MERCHANT, 5524285, 10258539, new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
