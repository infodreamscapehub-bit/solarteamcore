package ro.solarstudios.flowcity.egk.mecanic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;
import ro.solarstudios.flowcity.egk.mecanic.logic.MechanicManager;
import ro.solarstudios.flowcity.egk.mecanic.logic.PermissionUtil;
import ro.solarstudios.flowcity.egk.mecanic.logic.PriceManager;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;

/**
 * Mecanicul EGK (eMecanic) in FlowCityCore: zone de mecanic, meniul de tuning (motor, roti, volan, spoiler, claxon,
 * culoare) platit din banca FlowCity si preturile editabile din meniul de admin. Pornit din {@code EgkInit}.
 */
public final class EMecanic {
    public static final String MODID = "flowcitycore";
    public static final Logger LOGGER = LogManager.getLogger("FlowCity-Mecanic");

    private EMecanic() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EMecanic::commonSetup);
        MinecraftForge.EVENT_BUS.addListener(EMecanic::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(EMecanic::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(EMecanic::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(EMecanic::onPlayerLoggedOut);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    // dupa pornirea completa: pe Arclight driverul SQLite vine din pluginuri, deci baza se deschide dupa ele
    private static void onServerStarted(ServerStartedEvent event) {
        try {
            MecanicDatabase.init().join();
        } catch (Exception e) {
            LOGGER.error("Eroare la initializarea bazei de date a mecanicului", e);
        }
        PriceManager.loadPrices();
        MechanicManager.loadZones();
        LOGGER.info("[Mecanic] Sistemul de mecanic a fost initializat.");
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        PriceManager.clearCache();
        MechanicManager.clearCache();
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer sp && PermissionUtil.hasExplicitPermission(sp, "emecanic.roleplay.mechanic")) {
            MechanicManager.setLastMechanicLogoutTime(0L);
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer sp) || !PermissionUtil.hasExplicitPermission(sp, "emecanic.roleplay.mechanic")) return;
        for (ServerPlayer online : sp.server.getPlayerList().getPlayers()) {
            if (online != sp && PermissionUtil.hasExplicitPermission(online, "emecanic.roleplay.mechanic")) return;
        }
        MechanicManager.setLastMechanicLogoutTime(System.currentTimeMillis());
        LOGGER.info("[Mecanic] Ultimul mecanic a iesit din oras. Incepe pauza de 1 ora pana la meniul automat.");
    }
}
