package ro.solarstudios.flowcity.egk.utility.usigaraj;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.usigaraj.item.RemoteControlItem;

public class GarageDoorItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"flowcitycore");
    public static final RegistryObject<Item> TELECOMANDA = ITEMS.register("telecomanda", () -> new RemoteControlItem(new Item.Properties().stacksTo(1)));

    /** Tableta Primariei (portata din EGK): deschide panoul primarului. */
    public static final RegistryObject<Item> PRIMARIE_TABLET = ITEMS.register("primarie_tablet", () -> new ro.solarstudios.flowcity.egk.utility.primarie.PrimarieTabletItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
