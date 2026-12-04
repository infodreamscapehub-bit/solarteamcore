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
 * Vestele tactice FlowCity (3 trepte x culori + Politie/SMURD). Se inregistreaza singure (RegisterEvent), fara sa atinga
 * ModContent, ca sa nu fie suprascrise de port116to120. Geometria si texturile vin din tools/gen_tacvests.py.
 */
@Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TacGear {
    private TacGear() {}

    @SubscribeEvent
    public static void register(RegisterEvent e) {
        e.register(ForgeRegistries.Keys.ITEMS, helper -> {
            for (Object[] it : TacLayouts.ITEMS) {
                String id = (String) it[0];
                helper.register(new ResourceLocation(FlowCity.MODID, id), new TacVestItem((Integer) it[1], id));
            }
        });
    }

    @SubscribeEvent
    public static void tab(BuildCreativeModeTabContentsEvent e) {
        if (!e.getTabKey().equals(ModContent.TAB.getKey())) return;
        for (Object[] it : TacLayouts.ITEMS) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(FlowCity.MODID, (String) it[0]));
            if (item != null) e.accept(item);
        }
    }
}
