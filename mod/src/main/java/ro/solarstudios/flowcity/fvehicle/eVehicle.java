package ro.solarstudios.flowcity.fvehicle;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.common.CommonEvents;
import ro.solarstudios.flowcity.fvehicle.common.FluidNetworkHandler;
import ro.solarstudios.flowcity.fvehicle.common.ItemLookup;
import ro.solarstudios.flowcity.fvehicle.common.entity.HeldVehicleDataHandler;
import ro.solarstudios.flowcity.fvehicle.datagen.LootTableGen;
import ro.solarstudios.flowcity.fvehicle.datagen.RecipeGen;
import ro.solarstudios.flowcity.fvehicle.datagen.VehiclePropertiesGen;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleWheelDamageHandler;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModContainers;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.init.ModFluidTypes;
import ro.solarstudios.flowcity.fvehicle.init.ModFluids;
import ro.solarstudios.flowcity.fvehicle.init.ModIngredients;
import ro.solarstudios.flowcity.fvehicle.init.ModItemTabs;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModLootFunctions;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeSerializers;
import ro.solarstudios.flowcity.fvehicle.init.ModRecipeTypes;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.util.GasPumpGlobalSettings;
import java.util.List;
import java.util.Set;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class eVehicle {
    public static final Logger LOGGER = LogManager.getLogger((String)"fvehicle");

    private eVehicle() {}

    /** fVehicle (portat din eVehicle EGK / MrCrayfish Vehicle, GPL v3): pornit din FlowCity. */
    public static void init(IEventBus eventBus) {
        eVehicle self = new eVehicle();
        // masinile FlowCity (RYL + pachetul FlowCity) se adauga in registrul de entitati fVehicle
        ro.solarstudios.flowcity.fvehicle.flowcars.FlowCars.init();
        ModBlocks.REGISTER.register(eventBus);
        ModItems.REGISTER.register(eventBus);
        ModItemTabs.REGISTER.register(eventBus);
        ModEntities.REGISTER.register(eventBus);
        ModTileEntities.REGISTER.register(eventBus);
        ModContainers.REGISTER.register(eventBus);
        ModSounds.REGISTER.register(eventBus);
        ModRecipeTypes.REGISTER.register(eventBus);
        ModRecipeSerializers.REGISTER.register(eventBus);
        ModFluids.REGISTER.register(eventBus);
        ModFluidTypes.REGISTER.register(eventBus);
        ModLootFunctions.REGISTER.register(eventBus);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, (IConfigSpec)Config.commonSpec, "fvehicle-common.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, (IConfigSpec)Config.clientSpec, "fvehicle-client.toml");
        eventBus.addListener(self::onCommonSetup);
        eventBus.addListener(ModIngredients::register);
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
        MinecraftForge.EVENT_BUS.register(new VehicleWheelDamageHandler());
        MinecraftForge.EVENT_BUS.register(FluidNetworkHandler.instance());
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        GasPumpGlobalSettings.load();
        VehicleProperties.loadProperties();
        PacketHandler.register();
        HeldVehicleDataHandler.register();
        ItemLookup.init();
        ModDataKeys.register();
    }
}
