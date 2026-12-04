package ro.solarstudios.flowcity.tactical;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Inregistreaza vestele si tab-ul de creativ (autonom, fara alte registre). */
@Mod.EventBusSubscriber(modid = FlowCityTactical.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TRegistry {
    private static final List<Item> ITEMS = new ArrayList<>();

    private TRegistry() {}

    @SubscribeEvent
    public static void register(RegisterEvent e) {
        e.register(ForgeRegistries.Keys.ITEMS, h -> {
            for (TCatalog.Vest v : TCatalog.VESTS) {
                Item it = new TVestItem(v);
                ITEMS.add(it);
                h.register(new ResourceLocation(FlowCityTactical.MODID, v.id()), it);
            }
        });
        e.register(Registries.CREATIVE_MODE_TAB, h -> h.register(new ResourceLocation(FlowCityTactical.MODID, "gear"),
                CreativeModeTab.builder().title(Component.translatable("itemGroup.flowcitytactical"))
                        .icon(() -> new ItemStack(ITEMS.isEmpty() ? net.minecraft.world.item.Items.IRON_CHESTPLATE : ITEMS.get(0)))
                        .displayItems((p, out) -> ITEMS.forEach(out::accept)).build()));
    }
}
