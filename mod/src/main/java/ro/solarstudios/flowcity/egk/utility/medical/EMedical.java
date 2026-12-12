package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.block.ModBlocks;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;

/**
 * Sistemul medical EGK (spital) in FlowCityCore: jucatorul cade la pamant in loc sa moara, medicii il trateaza
 * (bandaje, truse, defibrilator, perfuzii), il pun pe targa, il duc cu ambulanta si il interneaza in patul de spital.
 * Tura medicilor, dispecerat, garaj, salarii, asigurari: din tableta medicala. Inlocuieste partea medicala din plugin.
 */
public final class EMedical {
    private EMedical() {}

    public static void init(IEventBus modBus) {
        // pluginul FlowCityBridge isi opreste partea medicala cand vede asta (acelasi JVM pe Arclight)
        System.setProperty("flowcity.egk.medical", "true");
        ModBlocks.register(modBus);
        MedicalSounds.SOUND_EVENTS.register(modBus);
        StretcherEntity.TYPES.register(modBus);
        MedkitDefibEntity.TYPES.register(modBus);
        IvStandEntity.TYPES.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, MedicalCare.CONFIG, "flowcity-medical-server.toml");
        modBus.addListener(EMedical::setup);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> modBus.addListener(EMedical::renderers));
        MinecraftForge.EVENT_BUS.addListener(EMedical::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(EMedical::syncDownedTag);
        // ambulanta din fVehicle foloseste sistemul medical prin aceste carlige
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.downed = DownedManager::isDowned;
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.handcuffed = ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager::isHandcuffed;
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.working = (p, right) -> {
            try {
                return MedicalService.working(p, MedicalRoster.Right.valueOf(right));
            } catch (IllegalArgumentException e) {
                return MedicalService.hasTreatmentRank(p);
            }
        };
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.fleetObserve = MedicalFleet::observe;
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.atRear = MedicalTransport::atRear;
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.extract = (p, van) -> {
            MedicalTransport.tryExtractFromWorld(p, van);
            return true;
        };
        ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.dock = (p, van) -> {
            MedicalTransport.tryDockFromVehicle(p, van);
            return true;
        };
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ro.solarstudios.flowcity.fvehicle.compat.MedicalHooks.clientDowned =
            ro.solarstudios.flowcity.egk.utility.client.ClientDownedState::isDowned);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppingEvent e) -> DownedManager.cleanup());
    }

    private static void setup(FMLCommonSetupEvent e) {
        e.enqueueWork(ModNetwork::register);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer((EntityType) MedkitDefibEntity.TYPE.get(), ro.solarstudios.flowcity.egk.utility.medical.client.MedkitDefibRenderer::new);
        e.registerEntityRenderer((EntityType) IvStandEntity.TYPE.get(), ro.solarstudios.flowcity.egk.utility.medical.client.IvStandEntityRenderer::new);
    }

    /** Pluginul (meniul de interactiune, politia) vede "la pamant" prin eticheta flowcity.downed. */
    private static void syncDownedTag(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || e.player.level().isClientSide || e.player.tickCount % 10 != 0) {
            return;
        }
        if (DownedManager.isDowned(e.player)) {
            e.player.addTag("flowcity.downed");
        } else {
            e.player.removeTag("flowcity.downed");
        }
    }

    // dupa pornire: pe Arclight driverul SQLite vine din pluginuri
    private static void serverStarted(ServerStartedEvent e) {
        try {
            MedicalConfigManager.load();
            HospitalManager.load();
        } catch (Exception ex) {
            EUtility.LOGGER.error("[Medical] Nu am putut incarca configurarea spitalelor", ex);
        }
        DatabaseManager.queryAsync(c -> {
            try (java.sql.Statement st = c.createStatement()) {
                st.execute(MedicalPayroll.SCHEMA);
            } catch (java.sql.SQLException ex) {
                EUtility.LOGGER.error("[Medical] Nu am putut crea tabela de salarii", ex);
            }
            return null;
        }).exceptionally(ex -> {
            EUtility.LOGGER.error("[Medical] Baza de date nu e disponibila", ex);
            return null;
        });
    }
}
