package ro.solarstudios.flowcity.egk.utility.items;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.items.armor.Armuri;
import ro.solarstudios.flowcity.egk.utility.items.armor.rpg.ModRpgArmors;
import ro.solarstudios.flowcity.egk.utility.items.armor.tactical.ModTacticalArmors;

/** Itemele EGK (mancare, palarii 3D, armuri RPG, ghiozdane, unelte, minereuri): inregistrare + tab in creativ. */
public final class EgkItemsInit {
    private EgkItemsInit() {}

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "flowcitycore");

    @SafeVarargs
    private static void addAll(CreativeModeTab.Output out, DeferredRegister<Item>... regs) {
        for (DeferredRegister<Item> r : regs) for (RegistryObject<Item> o : r.getEntries()) {
            String p = o.getId().getPath();
            if (p.startsWith("slot_") || p.equals("ghost_pixel")) continue; // iconite de interfata, nu iteme
            out.accept(new ItemStack(o.get()));
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB_ITEMS = TABS.register("egk_items", () -> CreativeModeTab.builder()
        .title(Component.literal("FlowCity - Iteme"))
        .icon(() -> new ItemStack(ModItems.SAORMA.get()))
        .displayItems((p, out) -> addAll(out, ModItems.ITEMS, OresAndMaterialsItems.ITEMS)).build());
    public static final RegistryObject<CreativeModeTab> TAB_WEAR = TABS.register("egk_wear", () -> CreativeModeTab.builder()
        .title(Component.literal("FlowCity - Palarii si armuri"))
        .icon(() -> new ItemStack(ModItems.GHIOZDAN.get()))
        .displayItems((p, out) -> addAll(out, HatItems.ITEMS, Armuri.ITEMS, ModRpgArmors.ITEMS, ModTacticalArmors.ITEMS)).build());

    public static void register(IEventBus bus) {
        ModItems.ITEMS.register(bus);
        HatItems.ITEMS.register(bus);
        OresAndMaterialsItems.ITEMS.register(bus);
        Armuri.ITEMS.register(bus);
        ModRpgArmors.ITEMS.register(bus);
        ModTacticalArmors.ITEMS.register(bus);
        ro.solarstudios.flowcity.egk.core.init.ModMenuTypes.register(bus);
        ro.solarstudios.flowcity.egk.core.init.ModSounds.register(bus);
        TABS.register(bus);
    }
}
