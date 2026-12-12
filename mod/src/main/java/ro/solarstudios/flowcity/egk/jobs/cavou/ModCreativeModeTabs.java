package ro.solarstudios.flowcity.egk.jobs.cavou;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create((ResourceKey)Registries.CREATIVE_MODE_TAB, (String)"ejobs");
    public static final RegistryObject<CreativeModeTab> CAVOU_TAB = CREATIVE_MODE_TABS.register("cavou_tab", () -> CreativeModeTab.builder().icon(() -> new ItemStack((ItemLike)ModItems.CROSS.get())).title((Component)Component.translatable((String)"creativetab.cavou_tab")).displayItems((itemDisplayParameters, output) -> {
        output.accept((ItemLike)ModItems.CROSS.get());
        output.accept((ItemLike)ModBlocks.CAVOU_BLOCK.get());
        output.accept((ItemLike)ModItems.ANCIENT_BRONZE_COIN.get());
        output.accept((ItemLike)ModItems.ANCIENT_SILVER_COIN.get());
        output.accept((ItemLike)ModItems.ANCIENT_GOLD_COIN.get());
        output.accept((ItemLike)ModItems.GOLDEN_DAGGER.get());
        output.accept((ItemLike)ModItems.GOLD_CHAIN.get());
        output.accept((ItemLike)ModItems.GOLD_RING.get());
        output.accept((ItemLike)ModItems.ROYAL_CROWN.get());
        output.accept((ItemLike)ModItems.SILVER_CHAIN.get());
        output.accept((ItemLike)ModItems.SILVER_RING.get());
        output.accept((ItemLike)ModItems.ALUMINUM_TEETH.get());
        output.accept((ItemLike)ModItems.ALUMINUM_DOG_TAG.get());
        output.accept((ItemLike)ModItems.CROWBAR.get());
        output.accept((ItemLike)ModItems.GHOST_SPAWN_EGG.get());
        output.accept((ItemLike)ModItems.MERCHANT_SPAWN_EGG.get());
    }).build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
