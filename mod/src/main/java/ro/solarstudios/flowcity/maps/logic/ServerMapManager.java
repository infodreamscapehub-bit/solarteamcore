package ro.solarstudios.flowcity.maps.logic;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.logic.MapHashUtil;
import ro.solarstudios.flowcity.maps.logic.MapSyncBounds;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.C2S_UploadMapPartPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncMapPartPacket;

public class ServerMapManager {
    private static final Map<String, CompletableFuture<Map<ChunkPos, int[]>>> masterMaps = new ConcurrentHashMap<String, CompletableFuture<Map<ChunkPos, int[]>>>();
    private static final Map<UUID, Queue<ChunkPos>> playerSyncQueues = new ConcurrentHashMap<UUID, Queue<ChunkPos>>();
    public static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor(r -> new Thread(r, "EMaps-IO-Thread"));

    private static File getMapFile(String mapHash) {
        if (mapHash == null || mapHash.contains("..") || mapHash.contains("/") || mapHash.contains("\\")) {
            throw new IllegalArgumentException("Invalid map hash format!");
        }
        File dir = new File("emaps/saves");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, "server_" + mapHash + ".dat");
    }

    public static CompletableFuture<Map<ChunkPos, int[]>> getOrLoadMasterMapAsync(String mapHash) {
        return masterMaps.computeIfAbsent(mapHash, hash -> CompletableFuture.supplyAsync(() -> {
            ConcurrentHashMap<ChunkPos, int[]> map;
            block12: {
                map = new ConcurrentHashMap<ChunkPos, int[]>();
                try {
                    File file = ServerMapManager.getMapFile(hash);
                    if (!file.exists()) break block12;
                    try (DataInputStream dis = new DataInputStream(new BufferedInputStream(new FileInputStream(file)));){
                        int version = dis.readInt();
                        if (version == 1) {
                            int count = dis.readInt();
                            for (int i = 0; i < count; ++i) {
                                int cx = dis.readInt();
                                int cz = dis.readInt();
                                int[] colors = new int[256];
                                for (int j = 0; j < 256; ++j) {
                                    colors[j] = dis.readInt();
                                }
                                map.put(new ChunkPos(cx, cz), colors);
                            }
                            EMaps.LOGGER.info("S-a incarcat harta server-ului pentru: " + hash + " (" + count + " chunk-uri)");
                        }
                    }
                    catch (Exception e) {
                        EMaps.LOGGER.error("Eroare la incarcarea hartii server-ului: ", (Throwable)e);
                    }
                }
                catch (Exception e) {
                    EMaps.LOGGER.error("Hash invalid in getOrLoadMasterMapAsync: ", (Throwable)e);
                }
            }
            return map;
        }, IO_EXECUTOR));
    }

    public static void receiveAdminUpload(ServerPlayer player, String mapHash, List<C2S_UploadMapPartPacket.ChunkEntry> chunks, boolean isFinished) {
        ServerMapManager.getOrLoadMasterMapAsync(mapHash).thenAccept(masterMap -> {
            for (C2S_UploadMapPartPacket.ChunkEntry entry : chunks) {
                masterMap.put(new ChunkPos(entry.cx(), entry.cz()), entry.colors());
            }
            if (isFinished) {
                UUID playerUuid = player.getUUID();
                MinecraftServer server = player.server;
                HashMap<ChunkPos, int[]> mapCopy = new HashMap<ChunkPos, int[]>(masterMap);
                CompletableFuture.runAsync(() -> {
                    try {
                        File file = ServerMapManager.getMapFile(mapHash);
                        File tempFile = new File(file.getParentFile(), file.getName() + ".tmp");
                        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tempFile)));){
                            dos.writeInt(1);
                            dos.writeInt(mapCopy.size());
                            for (Map.Entry<ChunkPos, int[]> entry : mapCopy.entrySet()) {
                                dos.writeInt(((ChunkPos)entry.getKey()).x);
                                dos.writeInt(((ChunkPos)entry.getKey()).z);
                                for (int color : (int[])entry.getValue()) {
                                    dos.writeInt(color);
                                }
                            }
                        }
                        if (tempFile.exists()) {
                            if (file.exists()) {
                                file.delete();
                            }
                            tempFile.renameTo(file);
                        }
                        if (server != null) {
                            server.execute(() -> {
                                ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
                                if (targetPlayer != null) {
                                    targetPlayer.sendSystemMessage((Component)Component.literal((String)("Harta server-ului a fost actualizata si salvata cu succes! Total chunk-uri: " + mapCopy.size())));
                                }
                            });
                        }
                        EMaps.LOGGER.info("Harta server-ului a fost salvata asincron pentru hash: " + mapHash);
                    }
                    catch (Exception e) {
                        if (server != null) {
                            server.execute(() -> {
                                ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
                                if (targetPlayer != null) {
                                    targetPlayer.sendSystemMessage((Component)Component.literal((String)"Eroare la salvarea hartii pe server."));
                                }
                            });
                        }
                        EMaps.LOGGER.error("Eroare la salvarea asincrona a hartii server-ului pe disc: ", (Throwable)e);
                    }
                }, IO_EXECUTOR);
            }
        });
    }

    public static void handlePlayerRequestSync(ServerPlayer player, String mapHash, byte[] clientBitset) {
        if (playerSyncQueues.containsKey(player.getUUID())) {
            return;
        }
        ServerMapManager.getOrLoadMasterMapAsync(mapHash).thenAccept(masterMap -> {
            if (masterMap.isEmpty()) {
                return;
            }
            ArrayList<ChunkPos> missingChunks = new ArrayList<ChunkPos>();
            for (ChunkPos pos : masterMap.keySet()) {
                boolean clientHasIt;
                int bitIdx = MapSyncBounds.getBitIndex(pos.x, pos.z);
                if (bitIdx < 0) continue;
                int byteIdx = bitIdx / 8;
                int bitOffset = bitIdx % 8;
                if (byteIdx < 0 || byteIdx >= clientBitset.length || (clientHasIt = (clientBitset[byteIdx] >> bitOffset & 1) == 1)) continue;
                missingChunks.add(pos);
            }
            if (!missingChunks.isEmpty()) {
                int centerChunkX = 0;
                int centerChunkZ = 0;
                missingChunks.sort((a, b) -> {
                    int dxA = a.x - centerChunkX;
                    int dzA = a.z - centerChunkZ;
                    int ringA = Math.max(Math.abs(dxA), Math.abs(dzA));
                    int dxB = b.x - centerChunkX;
                    int dzB = b.z - centerChunkZ;
                    int ringB = Math.max(Math.abs(dxB), Math.abs(dzB));
                    if (ringA != ringB) {
                        return Integer.compare(ringA, ringB);
                    }
                    double angleA = Math.atan2(dzA, dxA);
                    double angleB = Math.atan2(dzB, dxB);
                    return Double.compare(angleA, angleB);
                });
                ConcurrentLinkedQueue queue = new ConcurrentLinkedQueue(missingChunks);
                playerSyncQueues.put(player.getUUID(), queue);
                MinecraftServer server = player.server;
                if (server != null) {
                    server.execute(() -> player.sendSystemMessage((Component)Component.literal((String)("Se descarca harta explorata de pe server (" + queue.size() + " chunk-uri noi)..."))));
                }
            }
        });
    }

    public static void clearPlayerSync(UUID playerUuid) {
        playerSyncQueues.remove(playerUuid);
    }

    public static void clearCache() {
        masterMaps.clear();
        playerSyncQueues.clear();
    }

    public static void tickSync() {
        if (playerSyncQueues.isEmpty()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        Iterator<Map.Entry<UUID, Queue<ChunkPos>>> it = playerSyncQueues.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Queue<ChunkPos>> entry = it.next();
            UUID uuid = entry.getKey();
            Queue<ChunkPos> queue = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null || queue.isEmpty()) {
                it.remove();
                continue;
            }
            String mapHash = MapHashUtil.getSha256Hash(player.level().dimension().location().toString());
            CompletableFuture<Map<ChunkPos, int[]>> futureMap = ServerMapManager.getOrLoadMasterMapAsync(mapHash);
            if (!futureMap.isDone()) continue;
            Map<ChunkPos, int[]> masterMap = futureMap.join();
            int batchSize = 5;
            ArrayList<S2C_SyncMapPartPacket.ChunkEntry> chunkEntries = new ArrayList<S2C_SyncMapPartPacket.ChunkEntry>();
            for (int i = 0; i < batchSize && !queue.isEmpty(); ++i) {
                int[] colors;
                ChunkPos pos = queue.poll();
                if (pos == null || (colors = masterMap.get(pos)) == null) continue;
                chunkEntries.add(new S2C_SyncMapPartPacket.ChunkEntry(pos.x, pos.z, colors));
            }
            if (!chunkEntries.isEmpty()) {
                ModNetwork.sendToPlayer(new S2C_SyncMapPartPacket(chunkEntries), player);
            }
            if (!queue.isEmpty()) continue;
            player.sendSystemMessage((Component)Component.literal((String)"Harta a fost descarcata complet de pe server."));
            it.remove();
        }
    }
}
