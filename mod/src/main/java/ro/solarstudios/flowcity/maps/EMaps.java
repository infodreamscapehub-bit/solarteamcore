package ro.solarstudios.flowcity.maps;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ro.solarstudios.flowcity.maps.command.MapCommand;
import ro.solarstudios.flowcity.maps.database.MapDatabase;
import ro.solarstudios.flowcity.maps.logic.MapHashUtil;
import ro.solarstudios.flowcity.maps.logic.ServerMapManager;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.logic.WaypointManager;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_LoadMapPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncStreetGraphPacket;
import ro.solarstudios.flowcity.maps.registry.ModBlocks;
import ro.solarstudios.flowcity.maps.registry.ModItems;
import ro.solarstudios.flowcity.maps.zone.ZoneManager;

/**
 * Harta FlowCity (portata din modul de harta EGK "emaps"): harta mare (tasta M), minimapa, GPS pe strazi (blocurile gps_*
 * legate cu cheia GPS), puncte pe harta, editor de zone. Inlocuieste vechiul GPS FlowCity. Pornita din {@code FlowCity}.
 */
public class EMaps {
    public static final String MODID = "flowcitycore";
    public static final Logger LOGGER = LogManager.getLogger();
    private static int streetDebugTickCounter = 0;

    public static void init(IEventBus modEventBus) {
        new EMaps(modEventBus);
    }

    private EMaps(IEventBus modEventBus) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);
        MinecraftForge.EVENT_BUS.register((Object)this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void clientSetup(FMLClientSetupEvent event) {
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        MapDatabase.init().join();
        StreetGraphManager.load();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ZoneManager.flushAndClear(event.getServer());
        WaypointManager.clearCache();
        StreetGraphManager.clearCache();
        ServerMapManager.clearCache();
        ModNetwork.shutdown();
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        ZoneManager.loadAll(event.getServer());
        WaypointManager.reloadCache();
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            WaypointManager.syncWaypoints(player2);
            byte[] fullData = S2C_SyncStreetGraphPacket.compressGraph(StreetGraphManager.getNodes());
            int chunkSize = 10000;
            int totalChunks = (int)Math.ceil((double)fullData.length / (double)chunkSize);
            if (totalChunks == 0) {
                totalChunks = 1;
            }
            for (int i = 0; i < totalChunks; ++i) {
                int start = i * chunkSize;
                int end = Math.min(start + chunkSize, fullData.length);
                byte[] chunk = new byte[end - start];
                System.arraycopy(fullData, start, chunk, 0, chunk.length);
                S2C_SyncStreetGraphPacket syncPacket = new S2C_SyncStreetGraphPacket(i, totalChunks, chunk);
                ModNetwork.sendToPlayer(syncPacket, player2);
            }
            String mapHash = MapHashUtil.getSha256Hash(player2.level().dimension().location().toString());
            ModNetwork.sendToPlayer(new S2C_LoadMapPacket(mapHash), player2);
            ZoneManager.syncToPlayer(player2);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            String mapHash = MapHashUtil.getSha256Hash(player2.level().dimension().location().toString());
            ModNetwork.sendToPlayer(new S2C_LoadMapPacket(mapHash), player2);
            WaypointManager.syncWaypoints(player2);
            ZoneManager.syncToPlayer(player2);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            ServerMapManager.clearPlayerSync(player2.getUUID());
            ZoneManager.clearPlayer(player2.getUUID());
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ServerMapManager.tickSync();
            if (++streetDebugTickCounter >= 20) {
                streetDebugTickCounter = 0;
                MapCommand.tickStreetDebug();
                StreetGraphManager.tickSave();
            }
        }
    }
}
