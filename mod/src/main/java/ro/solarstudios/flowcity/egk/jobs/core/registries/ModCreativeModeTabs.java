package ro.solarstudios.flowcity.egk.jobs.core.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create((ResourceKey)Registries.CREATIVE_MODE_TAB, (String)"ejobs");
    public static final RegistryObject<CreativeModeTab> EJOBS_TAB = CREATIVE_MODE_TABS.register("ejobs_tab", () -> CreativeModeTab.builder().title((Component)Component.translatable((String)"itemGroup.ejobs.main")).icon(() -> new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get())).displayItems((parameters, output) -> {
        output.accept((ItemLike)ElectricityRegistry.WORKBENCH.get());
        output.accept((ItemLike)ElectricityRegistry.ELECTRIC_CABIN.get());
        output.accept((ItemLike)ElectricityRegistry.POWER_BOX.get());
        output.accept((ItemLike)ElectricityRegistry.ELECTRIC_LAMP.get());
        output.accept((ItemLike)ElectricityRegistry.POWER_WRENCH.get());
        output.accept((ItemLike)ElectricityRegistry.WEATHER_TABLET.get());
        output.accept((ItemLike)ElectricityRegistry.WIRE.get());
        output.accept((ItemLike)ElectricityRegistry.INSULATOR.get());
        output.accept((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get());
        output.accept((ItemLike)ElectricityRegistry.CPU.get());
        output.accept((ItemLike)ElectricityRegistry.SCREEN.get());
        output.accept((ItemLike)ElectricityRegistry.METAL_CASING.get());
        output.accept((ItemLike)ElectricityRegistry.MOTOR_CORE.get());
        output.accept((ItemLike)ModBlocks.COURIER_LOCKER.get());
        output.accept((ItemLike)ModBlocks.COURIER_DROPBOX.get());
        output.accept((ItemLike)ModBlocks.POST_BOX.get());
        output.accept((ItemLike)ModItems.COURIER_PACKAGE.get());
        output.accept((ItemLike)ModItems.PIZZA.get());
        output.accept((ItemLike)ModItems.PIZZA_BAG.get());
        output.accept((ItemLike)ModItems.GARBAGE_BAG_EMPTY.get());
        output.accept((ItemLike)ModItems.GARBAGE_BAG_FULL.get());
        output.accept((ItemLike)ModBlocks.FLUID_BIN.get());
        output.accept((ItemLike)ModItems.WELDING_ROD.get());
        output.accept((ItemLike)ModItems.BLOWTORCH.get());
        output.accept(net.minecraft.world.item.Items.IRON_HELMET);
        output.accept((ItemLike)ModItems.WELDER_TABLET.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.EON_ANTENNA.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.BATERIE.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.COMMUTATOR.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.CRT.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.FE_BRIDGE_H.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.HV_BREAKER_BLOCK.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.MOTOR_ELECTRIC.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.SMALL.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.PLIERS.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.SCREWDRIVER.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.DIGITAL_MULTIMETER.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.COPPER_WIRE.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.EON_CPU.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.EON_HARD_DRIVE.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.COPPER_COIL.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.LITHIUM_BATTERY.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks.CAVOU_BLOCK.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.CROSS.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ANCIENT_BRONZE_COIN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ANCIENT_SILVER_COIN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ANCIENT_GOLD_COIN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.GOLDEN_DAGGER.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.GOLD_CHAIN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.GOLD_RING.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ROYAL_CROWN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.SILVER_CHAIN.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.SILVER_RING.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ALUMINUM_TEETH.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.ALUMINUM_DOG_TAG.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.CROWBAR.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.GHOST_SPAWN_EGG.get());
        output.accept((ItemLike)ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.MERCHANT_SPAWN_EGG.get());
    }).build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
