package ro.solarstudios.flowcity.egk.ecase;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.block.ModBlocks;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;

public class ECase {
    public static final String MODID = "flowcitycore";
    public static final Logger LOGGER = LogManager.getLogger();

    /** Pornit din EgkInit (inainte era un mod separat). */
    public static void init(IEventBus modEventBus) {
        ECase self = new ECase();
        modEventBus.addListener(self::setup);
        modEventBus.addListener(self::clientSetup);
        ModBlocks.register(modEventBus);
        MinecraftForge.EVENT_BUS.register(self);
        LOGGER.info("eCase mod initialized!");
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("eCase: Common setup complete.");
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        LOGGER.info("eCase: Initializing database tables and loading crates...");
        CrateManager.init();
    }

    private void clientSetup(FMLClientSetupEvent event) {
        LOGGER.info("eCase: Client setup complete.");
    }
}
