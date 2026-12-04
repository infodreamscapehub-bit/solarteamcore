package ro.solarstudios.flowcity.gear;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import ro.solarstudios.flowcity.FlowCity;
import ro.solarstudios.flowcity.content.ModContent;

/**
 * Vestele tactice FlowCity, in registrul de iteme al FlowCityCore (acelasi modid, acelasi tab de creativ). Se
 * inregistreaza prin RegisterEvent din catalogul generat (TacCatalog), deci nu ating ModContent si nu sunt suprascrise
 * de port116to120. Datele (geometrie, textura, nume) vin din tools/gen_tactical.py.
 */
@Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TacGear {
    private TacGear() {}

    @SubscribeEvent
    public static void register(RegisterEvent e) {
        e.register(ForgeRegistries.Keys.ITEMS, helper -> {
            for (TacCatalog.Vest v : TacCatalog.VESTS) helper.register(new ResourceLocation(FlowCity.MODID, v.id()), new TacVestItem(v));
        });
    }

    @SubscribeEvent
    public static void tab(BuildCreativeModeTabContentsEvent e) {
        if (!e.getTabKey().equals(ModContent.TAB.getKey())) return;
        for (TacCatalog.Vest v : TacCatalog.VESTS) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(FlowCity.MODID, v.id()));
            if (item != null) e.accept(item);
        }
    }
}
