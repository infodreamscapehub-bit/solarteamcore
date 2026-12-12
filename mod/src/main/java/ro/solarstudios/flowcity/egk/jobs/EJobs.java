package ro.solarstudios.flowcity.egk.jobs;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.logic.JobConfigManager;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModCreativeModeTabs;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZoneManager;

/**
 * Joburile EGK (eJobs) in FlowCityCore. Etapa 1: baza comuna (meniul de joburi, nivele, plati) + miner, padurar,
 * pescar, hot de antene (hoteon) si groparul (cavou). Pornit din {@code EgkInit}.
 */
public final class EJobs {
    public static final String MODID = "ejobs";
    public static final Logger LOGGER = LogManager.getLogger("FlowCity-Joburi");

    private EJobs() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(EJobs::setup);
        ModBlocks.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlocks.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.hoteon.block.ModBlockEntities.register(modEventBus);
        ElectricityRegistry.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.core.registries.ModSounds.register(modEventBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ModCommonConfigs.SPEC, "flowcity-cavou-server.toml");
        ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.cavou.ModItems.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.cavou.ModBlockEntities.register(modEventBus);
        ro.solarstudios.flowcity.egk.jobs.cavou.ModEntities.register(modEventBus);
        MinecraftForge.EVENT_BUS.addListener(EJobs::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(EJobs::onServerStopping);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages.register();
            EonLocationManager.init();
        });
    }

    // dupa pornire: pe Arclight driverul SQLite vine din pluginuri
    private static void onServerStarted(ServerStartedEvent event) {
        EconomyConfig.init();
        try {
            JobDatabase.init().thenRunAsync(() -> {
                JobConfigManager.load();
                PadurarZoneManager.init();
                PadurarRouteManager.init();
                MinerZoneManager.init();
                MinerRouteManager.init();
                PescarZoneManager.init();
                PescarRouteManager.init();
            }).join();
            LOGGER.info("[Joburi] Baza de date si zonele au fost incarcate.");
        } catch (Exception ex) {
            LOGGER.error("[Joburi] Nu s-a putut initializa baza de date a joburilor", ex);
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        try {
            PadurarRouteManager.clearActiveRoutes();
            PadurarZoneManager.clearAll();
            MinerRouteManager.clearActiveRoutes();
            MinerZoneManager.clearAll();
            PescarRouteManager.clearActiveRoutes();
            PescarZoneManager.clearAll();
        } catch (Exception e) {
            LOGGER.error("[Joburi] Eroare la curatarea cache-urilor", e);
        }
    }
}
