package ro.solarstudios.flowcity.maps.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.database.MapDatabase;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;

public class WaypointManager {
    private static volatile List<MapDatabase.WaypointData> waypointsCache = new CopyOnWriteArrayList<MapDatabase.WaypointData>();

    public static List<MapDatabase.WaypointData> getWaypointsCache() {
        return waypointsCache;
    }

    public static void reloadCache() {
        ((CompletableFuture)MapDatabase.getAllWaypoints().thenAccept(list -> {
            waypointsCache = new CopyOnWriteArrayList<MapDatabase.WaypointData>((Collection<MapDatabase.WaypointData>)list);
            EMaps.LOGGER.info("S-au incarcat " + waypointsCache.size() + " puncte de control din baza de date.");
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(WaypointManager::syncAllOnlinePlayers);
            }
        })).exceptionally(ex -> {
            EMaps.LOGGER.error("Eroare la reincarcarea cache-ului de puncte de control: ", ex);
            return null;
        });
    }

    public static void syncWaypoints(ServerPlayer player) {
        if (player == null) {
            return;
        }
        String playerUuidStr = player.getUUID().toString();
        String playerDim = player.level().dimension().location().toString();
        ArrayList<S2C_SyncWaypointsPacket.WaypointEntry> clientEntries = new ArrayList<S2C_SyncWaypointsPacket.WaypointEntry>();
        boolean hasAdminPerm = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
        for (MapDatabase.WaypointData data : waypointsCache) {
            String dim;
            String string = dim = data.dimension() != null ? data.dimension() : "minecraft:overworld";
            if (!dim.equals(playerDim)) continue;
            boolean visible = false;
            if (data.type() == 2) {
                visible = true;
            } else if (data.type() == 0 && data.creatorUuid().equals(playerUuidStr)) {
                visible = true;
            } else if (data.type() == 1 && hasAdminPerm) {
                visible = true;
            }
            if (!visible) continue;
            clientEntries.add(new S2C_SyncWaypointsPacket.WaypointEntry(data.id(), data.name(), data.x(), data.y(), data.z(), data.type()));
        }
        ModNetwork.sendToPlayer(new S2C_SyncWaypointsPacket(clientEntries), player);
    }

    public static void syncAllOnlinePlayers() {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            return;
        }
        PlayerList playerList = ServerLifecycleHooks.getCurrentServer().getPlayerList();
        if (playerList == null) {
            return;
        }
        for (ServerPlayer player : playerList.getPlayers()) {
            WaypointManager.syncWaypoints(player);
        }
    }

    public static void addWaypoint(String name, double x, double y, double z, String creatorUuid, int type, String dimension) {
        ((CompletableFuture)MapDatabase.addWaypoint(name, x, y, z, creatorUuid, type, dimension).thenAccept(id -> {
            if (id > 0) {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server != null) {
                    server.execute(WaypointManager::reloadCache);
                } else {
                    WaypointManager.reloadCache();
                }
            }
        })).exceptionally(ex -> {
            EMaps.LOGGER.error("Eroare la adaugarea punctului de control: ", ex);
            return null;
        });
    }

    public static void deleteWaypoint(int id, ServerPlayer player) {
        boolean isAdmin;
        MapDatabase.WaypointData target = null;
        for (MapDatabase.WaypointData data : waypointsCache) {
            if (data.id() != id) continue;
            target = data;
            break;
        }
        if (target == null) {
            return;
        }
        boolean bl = isAdmin = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
        if (isAdmin || target.creatorUuid().equals(player.getUUID().toString())) {
            ((CompletableFuture)MapDatabase.deleteWaypoint(id).thenAccept(success -> {
                if (success.booleanValue()) {
                    MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                    if (server != null) {
                        server.execute(WaypointManager::reloadCache);
                    } else {
                        WaypointManager.reloadCache();
                    }
                }
            })).exceptionally(ex -> {
                EMaps.LOGGER.error("Eroare la stergerea punctului de control: ", ex);
                return null;
            });
        }
    }

    public static void updateWaypoint(int id, String name, int type, ServerPlayer player) {
        boolean isAdmin;
        MapDatabase.WaypointData target = null;
        for (MapDatabase.WaypointData data : waypointsCache) {
            if (data.id() != id) continue;
            target = data;
            break;
        }
        if (target == null) {
            return;
        }
        boolean bl = isAdmin = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
        if (isAdmin || target.creatorUuid().equals(player.getUUID().toString())) {
            ((CompletableFuture)MapDatabase.updateWaypoint(id, name, type).thenAccept(success -> {
                if (success.booleanValue()) {
                    MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                    if (server != null) {
                        server.execute(WaypointManager::reloadCache);
                    } else {
                        WaypointManager.reloadCache();
                    }
                }
            })).exceptionally(ex -> {
                EMaps.LOGGER.error("Eroare la actualizarea punctului de control: ", ex);
                return null;
            });
        }
    }

    public static void clearCache() {
        waypointsCache.clear();
    }

    public static List<MapDatabase.WaypointData> getCachedWaypoints() {
        return Collections.unmodifiableList(waypointsCache);
    }
}
