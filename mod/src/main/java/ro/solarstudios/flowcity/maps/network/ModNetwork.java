package ro.solarstudios.flowcity.maps.network;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.network.packet.C2S_AddWaypointPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_CommitZoneDraftPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_DeleteWaypointPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_RequestMapSyncPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_RequestZoneSnapshotPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_UploadMapPartPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_LoadMapPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_RequestUploadMapPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetMinimapScalePacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncMapPartPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncStreetGraphPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ToggleStreetDebugPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneCapabilityPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneCommitResultPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneSnapshotPartPacket;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("flowcitycore", "maps"), () -> "2", "2"::equals, "2"::equals);
    private static int packetId = 0;
    private static ScheduledFuture<?> syncTask = null;
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "FlowCity-Maps-Sync");
        thread.setDaemon(true);
        return thread;
    });

    private static int id() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(S2C_SyncWaypointsPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncWaypointsPacket::new).encoder(S2C_SyncWaypointsPacket::toBytes).consumerMainThread(S2C_SyncWaypointsPacket::handle).add();
        CHANNEL.messageBuilder(S2C_LoadMapPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_LoadMapPacket::new).encoder(S2C_LoadMapPacket::toBytes).consumerMainThread(S2C_LoadMapPacket::handle).add();
        CHANNEL.messageBuilder(S2C_RequestUploadMapPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_RequestUploadMapPacket::new).encoder(S2C_RequestUploadMapPacket::toBytes).consumerMainThread(S2C_RequestUploadMapPacket::handle).add();
        CHANNEL.messageBuilder(S2C_SyncMapPartPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncMapPartPacket::new).encoder(S2C_SyncMapPartPacket::toBytes).consumerMainThread(S2C_SyncMapPartPacket::handle).add();
        CHANNEL.messageBuilder(S2C_ToggleStreetDebugPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_ToggleStreetDebugPacket::new).encoder(S2C_ToggleStreetDebugPacket::toBytes).consumerMainThread(S2C_ToggleStreetDebugPacket::handle).add();
        CHANNEL.messageBuilder(S2C_SyncStreetGraphPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SyncStreetGraphPacket::new).encoder(S2C_SyncStreetGraphPacket::toBytes).consumerMainThread(S2C_SyncStreetGraphPacket::handle).add();
        CHANNEL.messageBuilder(S2C_SetMinimapScalePacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SetMinimapScalePacket::new).encoder(S2C_SetMinimapScalePacket::toBytes).consumerMainThread(S2C_SetMinimapScalePacket::handle).add();
        CHANNEL.messageBuilder(S2C_SetGPSRoutePacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_SetGPSRoutePacket::new).encoder(S2C_SetGPSRoutePacket::toBytes).consumerMainThread(S2C_SetGPSRoutePacket::handle).add();
        CHANNEL.messageBuilder(S2C_ZoneCapabilityPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_ZoneCapabilityPacket::new).encoder(S2C_ZoneCapabilityPacket::toBytes).consumerMainThread(S2C_ZoneCapabilityPacket::handle).add();
        CHANNEL.messageBuilder(S2C_ZoneSnapshotPartPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_ZoneSnapshotPartPacket::new).encoder(S2C_ZoneSnapshotPartPacket::toBytes).consumerMainThread(S2C_ZoneSnapshotPartPacket::handle).add();
        CHANNEL.messageBuilder(S2C_ZoneCommitResultPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_CLIENT).decoder(S2C_ZoneCommitResultPacket::new).encoder(S2C_ZoneCommitResultPacket::toBytes).consumerMainThread(S2C_ZoneCommitResultPacket::handle).add();
        CHANNEL.messageBuilder(C2S_AddWaypointPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_AddWaypointPacket::new).encoder(C2S_AddWaypointPacket::toBytes).consumerMainThread(C2S_AddWaypointPacket::handle).add();
        CHANNEL.messageBuilder(C2S_DeleteWaypointPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_DeleteWaypointPacket::new).encoder(C2S_DeleteWaypointPacket::toBytes).consumerMainThread(C2S_DeleteWaypointPacket::handle).add();
        CHANNEL.messageBuilder(C2S_UploadMapPartPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_UploadMapPartPacket::new).encoder(C2S_UploadMapPartPacket::toBytes).consumerMainThread(C2S_UploadMapPartPacket::handle).add();
        CHANNEL.messageBuilder(C2S_RequestMapSyncPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_RequestMapSyncPacket::new).encoder(C2S_RequestMapSyncPacket::toBytes).consumerMainThread(C2S_RequestMapSyncPacket::handle).add();
        CHANNEL.messageBuilder(C2S_RequestZoneSnapshotPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_RequestZoneSnapshotPacket::new).encoder(C2S_RequestZoneSnapshotPacket::toBytes).consumerMainThread(C2S_RequestZoneSnapshotPacket::handle).add();
        CHANNEL.messageBuilder(C2S_CommitZoneDraftPacket.class, ModNetwork.id(), NetworkDirection.PLAY_TO_SERVER).decoder(C2S_CommitZoneDraftPacket::new).encoder(C2S_CommitZoneDraftPacket::toBytes).consumerMainThread(C2S_CommitZoneDraftPacket::handle).add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    public static synchronized void syncStreetGraphToAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (syncTask != null && !syncTask.isDone()) {
            syncTask.cancel(false);
        }
        syncTask = scheduler.schedule(() -> server.execute(() -> {
            int chunkSize;
            byte[] fullData = S2C_SyncStreetGraphPacket.compressGraph(StreetGraphManager.getNodes());
            int totalChunks = (int)Math.ceil((double)fullData.length / (double)(chunkSize = 20000));
            if (totalChunks == 0) {
                totalChunks = 1;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                for (int i = 0; i < totalChunks; ++i) {
                    int start = i * chunkSize;
                    int end = Math.min(start + chunkSize, fullData.length);
                    byte[] chunk = new byte[end - start];
                    System.arraycopy(fullData, start, chunk, 0, chunk.length);
                    S2C_SyncStreetGraphPacket packet = new S2C_SyncStreetGraphPacket(i, totalChunks, chunk);
                    ModNetwork.sendToPlayer(packet, player);
                }
            }
            EMaps.LOGGER.info("[eMaps] Sincronizare grafic strazi trimisa fragmentat (debounced).");
        }), 5L, TimeUnit.SECONDS);
    }

    public static void shutdown() {
        scheduler.shutdownNow();
    }
}
