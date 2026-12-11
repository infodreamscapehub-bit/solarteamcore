package ro.solarstudios.flowcity.egk.core.init;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanMenu;

/** Meniurile EGK (ghiozdanul). */
public final class ModMenuTypes {
    private ModMenuTypes() {}

    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "egk");
    public static final RegistryObject<MenuType<GhiozdanMenu>> GHIOZDAN_MENU = MENU_TYPES.register("ghiozdan", () -> IForgeMenuType.create(GhiozdanMenu::new));

    public static void register(IEventBus bus) {
        MENU_TYPES.register(bus);
    }
}
