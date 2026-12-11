package ro.solarstudios.flowcity.maps.zone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.logic.MapHashUtil;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneCapabilityPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneCommitResultPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ZoneSnapshotPartPacket;
import ro.solarstudios.flowcity.maps.zone.ZoneCodec;
import ro.solarstudios.flowcity.maps.zone.ZoneEditPayload;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;

public final class ZoneManager {
    private static final int PART_SIZE = 24576;
    private static final long COMMIT_COOLDOWN_NANOS = 750000000L;
    private static final long REQUEST_COOLDOWN_NANOS = 2000000000L;
    private static final Map<ResourceKey<Level>, ZoneSnapshot> STATES = new ConcurrentHashMap<ResourceKey<Level>, ZoneSnapshot>();
    private static final Map<UUID, Long> LAST_COMMIT = new ConcurrentHashMap<UUID, Long>();
    private static final Map<UUID, Long> LAST_REQUEST = new ConcurrentHashMap<UUID, Long>();
    private static final Map<ResourceKey<Level>, CompletableFuture<Void>> PENDING_SAVES = new ConcurrentHashMap<ResourceKey<Level>, CompletableFuture<Void>>();
    private static final Map<ResourceKey<Level>, EncodedSnapshot> ENCODED = new ConcurrentHashMap<ResourceKey<Level>, EncodedSnapshot>();
    private static final Set<ResourceKey<Level>> PENDING_COMMITS = ConcurrentHashMap.newKeySet();
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "eMaps-Zone-IO");
        thread.setDaemon(true);
        return thread;
    });

    private ZoneManager() {
    }

    public static void loadAll(MinecraftServer server) {
        STATES.clear();
        for (ServerLevel level : server.getAllLevels()) {
            STATES.put((ResourceKey<Level>)level.dimension(), ZoneManager.load(level));
        }
    }

    public static Optional<ZoneAt> getZoneAt(ServerLevel level, int worldX, int worldZ) {
        ZoneSnapshot snapshot = ZoneManager.get(level);
        int areaId = snapshot.getAreaId(worldX, worldZ);
        ZoneSnapshot.ZoneArea area = snapshot.areas().get(areaId);
        if (area == null) {
            return Optional.empty();
        }
        ZoneSnapshot.ZoneType type = snapshot.types().get(area.typeId());
        return type == null ? Optional.empty() : Optional.of(new ZoneAt(area, type));
    }

    public static Optional<ZoneAt> getZoneAt(ServerLevel level, BlockPos position) {
        return ZoneManager.getZoneAt(level, position.getX(), position.getZ());
    }

    public static boolean canEdit(ServerPlayer player) {
        return player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
    }

    public static void syncToPlayer(ServerPlayer player) {
        ModNetwork.sendToPlayer(new S2C_ZoneCapabilityPacket(ZoneManager.canEdit(player)), player);
        ZoneManager.sendSnapshot(player, ZoneManager.get(player.serverLevel()));
    }

    public static void requestSync(ServerPlayer player) {
        long now = System.nanoTime();
        Long previous = LAST_REQUEST.get(player.getUUID());
        if (previous == null || now - previous >= 2000000000L) {
            LAST_REQUEST.put(player.getUUID(), now);
            ZoneManager.syncToPlayer(player);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void commit(ServerPlayer player, byte[] compressed) {
        if (!ZoneManager.canEdit(player)) {
            ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Nu ai permisiunea emaps.admin.", -1L), player);
            return;
        }
        long now = System.nanoTime();
        Long previous = LAST_COMMIT.get(player.getUUID());
        if (previous != null && now - previous < 750000000L) {
            ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Asteapta putin inainte de urmatorul Save.", -1L), player);
            return;
        }
        ServerLevel level = player.serverLevel();
        ZoneSnapshot current = ZoneManager.get(level);
        if (!PENDING_COMMITS.add((ResourceKey<Level>)level.dimension())) {
            ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Alta publicare este in curs. Incearca din nou.", current.revision()), player);
            return;
        }
        LAST_COMMIT.put(player.getUUID(), now);
        boolean scheduled = false;
        try {
            ZoneEditPayload edit = ZoneCodec.decodeEdit(compressed);
            if (edit.baseRevision() != current.revision()) {
                ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Zonele au fost editate de alt admin. Se face resync.", current.revision()), player);
                ZoneManager.sendSnapshot(player, current);
                return;
            }
            LinkedHashMap<Integer, short[]> mergedTiles = ZoneManager.deepCopyTiles(current.tiles());
            for (Map.Entry<Integer, short[]> entry : edit.changedTiles().entrySet()) {
                boolean empty = true;
                for (short value : entry.getValue()) {
                    empty &= value == 0;
                }
                if (empty) {
                    mergedTiles.remove(entry.getKey());
                    continue;
                }
                mergedTiles.put(entry.getKey(), (short[])entry.getValue().clone());
            }
            ZoneSnapshot candidate = new ZoneSnapshot(current.revision() + 1L, edit.types(), edit.areas(), mergedTiles);
            UUID playerUuid = player.getUUID();
            ResourceKey dimKey = level.dimension();
            long baseRevision = current.revision();
            ZoneManager.queueSave(level, candidate.copy()).whenComplete((ignored, failure) -> level.getServer().execute(() -> {
                PENDING_COMMITS.remove(dimKey);
                ServerPlayer targetPlayer = level.getServer().getPlayerList().getPlayer(playerUuid);
                if (targetPlayer == null) {
                    return;
                }
                if (failure != null) {
                    ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Salvarea zonelor a esuat. Starea veche a fost pastrata.", baseRevision), targetPlayer);
                    EMaps.LOGGER.error("[eMaps] Commit-ul zonelor nu a putut fi salvat.", failure);
                    return;
                }
                ServerLevel targetLevel = targetPlayer.serverLevel();
                ZoneSnapshot latest = ZoneManager.get(targetLevel);
                if (latest.revision() != baseRevision) {
                    ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Revizia zonelor s-a schimbat in timpul salvarii.", latest.revision()), targetPlayer);
                    return;
                }
                STATES.put((ResourceKey<Level>)targetLevel.dimension(), candidate);
                ENCODED.remove(targetLevel.dimension());
                ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(true, "Zonele au fost publicate.", candidate.revision()), targetPlayer);
                for (ServerPlayer target : targetLevel.players()) {
                    ZoneManager.sendSnapshot(target, candidate);
                }
            }));
            scheduled = true;
        }
        catch (Exception e) {
            ModNetwork.sendToPlayer(new S2C_ZoneCommitResultPacket(false, "Modificarile zonelor sunt invalide.", current.revision()), player);
            EMaps.LOGGER.warn("[eMaps] Commit de zone respins pentru {}: {}", (Object)player.getGameProfile().getName(), (Object)e.getMessage());
        }
        finally {
            if (!scheduled) {
                PENDING_COMMITS.remove(level.dimension());
            }
        }
    }

    public static void clearPlayer(UUID playerId) {
        LAST_COMMIT.remove(playerId);
        LAST_REQUEST.remove(playerId);
    }

    public static void flushAndClear(MinecraftServer server) {
        for (CompletableFuture<Void> future : PENDING_SAVES.values()) {
            try {
                future.join();
            }
            catch (RuntimeException e) {
                EMaps.LOGGER.error("[eMaps] Nu s-au putut salva toate zonele.", (Throwable)e);
            }
        }
        PENDING_SAVES.clear();
        PENDING_COMMITS.clear();
        ENCODED.clear();
        LAST_COMMIT.clear();
        LAST_REQUEST.clear();
        STATES.clear();
    }

    private static ZoneSnapshot get(ServerLevel level) {
        return STATES.computeIfAbsent((ResourceKey<Level>)level.dimension(), ignored -> ZoneManager.load(level));
    }

    private static ZoneSnapshot load(ServerLevel level) {
        Path file = ZoneManager.zoneFile(level);
        if (!Files.exists(file, new LinkOption[0])) {
            return ZoneSnapshot.emptyWithDefaults();
        }
        try {
            if (Files.size(file) > 0xC00000L) {
                throw new IOException("Zone file exceeds size limit");
            }
            return ZoneCodec.decodeSnapshot(Files.readAllBytes(file));
        }
        catch (Exception e) {
            EMaps.LOGGER.error("[eMaps] Fisier de zone corupt sau incompatibil: {}", (Object)file, (Object)e);
            return ZoneSnapshot.emptyWithDefaults();
        }
    }

    private static void sendSnapshot(ServerPlayer player, ZoneSnapshot snapshot) {
        try {
            byte[] bytes;
            ResourceKey key = player.serverLevel().dimension();
            EncodedSnapshot cached = ENCODED.get(key);
            if (cached != null && cached.revision == snapshot.revision()) {
                bytes = cached.data;
            } else {
                bytes = ZoneCodec.encodeSnapshot(snapshot);
                ENCODED.put((ResourceKey<Level>)key, new EncodedSnapshot(snapshot.revision(), bytes));
            }
            int count = Math.max(1, (bytes.length + 24576 - 1) / 24576);
            String dimension = player.level().dimension().location().toString();
            for (int index = 0; index < count; ++index) {
                int from = index * 24576;
                int length = Math.min(24576, bytes.length - from);
                byte[] part = new byte[length];
                System.arraycopy(bytes, from, part, 0, length);
                ModNetwork.sendToPlayer(new S2C_ZoneSnapshotPartPacket(dimension, snapshot.revision(), index, count, part), player);
            }
        }
        catch (IOException e) {
            EMaps.LOGGER.error("[eMaps] Nu s-a putut serializa snapshot-ul de zone.", (Throwable)e);
        }
    }

    private static CompletableFuture<Void> queueSave(ServerLevel level, ZoneSnapshot snapshot) {
        ResourceKey key = level.dimension();
        Path file = ZoneManager.zoneFile(level);
        CompletableFuture<Object> prior = PENDING_SAVES.getOrDefault(key, CompletableFuture.completedFuture(null));
        CompletionStage next = ((CompletableFuture)prior.handle((ignored, failure) -> null)).thenRunAsync(() -> ZoneManager.save(file, snapshot), IO);
        PENDING_SAVES.put((ResourceKey<Level>)key, (CompletableFuture<Void>)next);
        return next;
    }

    private static void save(Path file, ZoneSnapshot snapshot) {
        try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Path temp = file.resolveSibling(String.valueOf(file.getFileName()) + ".tmp");
            Files.write(temp, ZoneCodec.encodeSnapshot(snapshot), new OpenOption[0]);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (IOException unsupportedAtomicMove) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (IOException e) {
            throw new CompletionException(e);
        }
    }

    private static Path zoneFile(ServerLevel level) {
        String hash = MapHashUtil.getSha256Hash(level.dimension().location().toString());
        return level.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve("emaps").resolve("zones").resolve(hash + ".dat");
    }

    private static LinkedHashMap<Integer, short[]> deepCopyTiles(Map<Integer, short[]> source) {
        LinkedHashMap<Integer, short[]> copy = new LinkedHashMap<Integer, short[]>();
        source.forEach((key, value) -> copy.put((Integer)key, (short[])value.clone()));
        return copy;
    }

    public record ZoneAt(ZoneSnapshot.ZoneArea area, ZoneSnapshot.ZoneType type) {
    }

    private record EncodedSnapshot(long revision, byte[] data) {
    }
}
