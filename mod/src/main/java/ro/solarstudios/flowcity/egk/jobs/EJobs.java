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

import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZoneManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;
import net.minecraftforge.event.TickEvent;

/**
 * Joburile EGK (eJobs) in FlowCityCore. Etapele 1-2 (+ fermier, curier, tirist, pizza, electrician, gunoier). Etapa 1: baza comuna (meniul de joburi, nivele, plati) + miner, padurar,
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
        MinecraftForge.EVENT_BUS.addListener(EJobs::onServerTick);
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
                FarmerLandManager.init();
                FarmerSafetyZoneManager.init();
                CourierRouteManager.init();
                TiristRouteManager.init();
                PizzaChefRouteManager.init();
                ElectricianRouteManager.init();
                GunoierRouteManager.init();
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

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer() == null) {
            return;
        }
        long tick = event.getServer().getTickCount();
        try {
            if (tick % 20L == 0L) {
                FarmerSafetyManager.tickSafety(event.getServer());
            }
            if (tick % 100L == 0L) {
                FarmerStatSyncManager.syncAllToDatabase();
            }
            if (tick % 1200L == 0L) {
                FarmerVehicleManager.validateEntities(event.getServer());
            }
        } catch (Exception e) {
            LOGGER.error("[Joburi] Eroare in tick", e);
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        try {
            FarmerStatSyncManager.flushAllPendingStats();
        } catch (Exception e) {
            LOGGER.error("[Joburi] Nu s-au putut salva statisticile fermierilor", e);
        }
        try {
            FarmerTeamManager.clearAll();
            FarmerLandManager.clearAll();
            FarmerSafetyManager.clearAll();
            FarmerSafetyZoneManager.clearAll();
            CourierRouteManager.clearActiveRoutes();
            FarmerVehicleManager.clearActiveVehicles();
            TiristRouteManager.clearActiveRoutes();
            TiristVehicleManager.clearActiveVehicles();
            PizzaChefRouteManager.clearActiveRoutes();
            PizzaChefVehicleManager.clearActiveVehicles();
            ElectricianRouteManager.clearActiveRoutes();
            ElectricianVehicleManager.clearActiveVehicles();
            GunoierRouteManager.clearActiveRoutes();
            GunoierVehicleManager.clearActiveVehicles();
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
