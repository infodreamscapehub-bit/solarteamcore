package ro.solarstudios.flowcity.egk.utility.usigaraj.data;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorAnimation;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenControlGuiPacket;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenPinGuiPacket;

public class GarageDoorManager {
    private static final Map<UUID, Selection> playerSelections = new ConcurrentHashMap<UUID, Selection>();
    private static final Map<String, GarageDoorAnimation> activeAnimations = new ConcurrentHashMap<String, GarageDoorAnimation>();
    private static final Map<UUID, Set<String>> authenticatedPlayers = new ConcurrentHashMap<UUID, Set<String>>();
    private static final Map<UUID, Long> playerLastToggle = new ConcurrentHashMap<UUID, Long>();

    public static void clearAllState() {
        playerSelections.clear();
        activeAnimations.clear();
        authenticatedPlayers.clear();
        playerLastToggle.clear();
    }

    public static void setPos1(UUID playerId, BlockPos pos, ServerPlayer player) {
        Selection sel = playerSelections.computeIfAbsent(playerId, k -> new Selection());
        sel.pos1 = pos;
        ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7aPozitia 1 setata!", false), player);
    }

    public static void setPos2(UUID playerId, BlockPos pos, ServerPlayer player) {
        Selection sel = playerSelections.computeIfAbsent(playerId, k -> new Selection());
        sel.pos2 = pos;
        ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7aPozitia 2 setata!", false), player);
    }

    public static Selection getSelection(UUID playerId) {
        return playerSelections.get(playerId);
    }

    public static void createDoor(String id, ServerPlayer player) {
        Selection sel = playerSelections.get(player.getUUID());
        if (sel == null || sel.pos1 == null || sel.pos2 == null) {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cSeteaza ambele pozitii!", true), player);
            return;
        }
        ServerLevel level = player.serverLevel();
        GarageDoorSaveData data = GarageDoorSaveData.get(level);
        if (data.getDoors().containsKey(id)) {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cId-ul exista deja: " + id, true), player);
            return;
        }
        int minX = Math.min(sel.pos1.getX(), sel.pos2.getX());
        int maxX = Math.max(sel.pos1.getX(), sel.pos2.getX());
        int minY = Math.min(sel.pos1.getY(), sel.pos2.getY());
        int maxY = Math.max(sel.pos1.getY(), sel.pos2.getY());
        int minZ = Math.min(sel.pos1.getZ(), sel.pos2.getZ());
        int maxZ = Math.max(sel.pos1.getZ(), sel.pos2.getZ());
        int count = (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (count > 1000) {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cSelectie prea mare (" + count + "/1000)", true), player);
            return;
        }
        GarageDoor door = new GarageDoor(id, player.getUUID());
        door.setLevelDimension(level.dimension().location().toString());
        for (int x = minX; x <= maxX; ++x) {
            for (int y = minY; y <= maxY; ++y) {
                for (int z = minZ; z <= maxZ; ++z) {
                    BlockPos pos = new BlockPos(x, y, z);
                    door.addBlock(pos, level.getBlockState(pos));
                }
            }
        }
        data.getDoors().put(id, door);
        data.setDirty();
        ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7aUsa '" + id + "' creata!", false), player);
    }

    public static void removeDoor(String id, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        GarageDoorSaveData data = GarageDoorSaveData.get(level);
        GarageDoor door = data.getDoors().get(id);
        if (door == null) {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cUsa nu exista: " + id, true), player);
            return;
        }
        if (!door.getOwner().equals(player.getUUID()) && !player.hasPermissions(2)) {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cDoar proprietarul poate sterge!", true), player);
            return;
        }
        activeAnimations.remove(id);
        for (Map.Entry<BlockPos, BlockState> entry : door.getBlockData().entrySet()) {
            if (!level.getBlockState(entry.getKey()).isAir()) continue;
            level.setBlock(entry.getKey(), entry.getValue(), 3);
        }
        data.getDoors().remove(id);
        data.setDirty();
        GarageDoorManager.invalidateSessionsForDoor(id);
        ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7aUsa '" + id + "' stearsa!", false), player);
    }

    public static void invalidateSessionsForDoor(String doorId) {
        for (Set<String> authSet : authenticatedPlayers.values()) {
            authSet.remove(doorId);
        }
    }

    public static GarageDoor getDoorAt(BlockPos pos, ServerLevel level) {
        String dimStr = level.dimension().location().toString();
        GarageDoorSaveData data = GarageDoorSaveData.get(level);
        for (GarageDoor door : data.getDoors().values()) {
            if (door.getLevelDimension() != null && !door.getLevelDimension().equals(dimStr) || !door.getBlockData().containsKey(pos)) continue;
            return door;
        }
        return null;
    }

    public static void authenticate(UUID playerId, String doorId) {
        authenticatedPlayers.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(doorId);
    }

    public static boolean hasAccess(ServerPlayer player, GarageDoor door) {
        if (door.getOwner().equals(player.getUUID())) {
            return true;
        }
        if (player.hasPermissions(2)) {
            return true;
        }
        if (door.getSharedPlayers().contains(player.getUUID())) {
            if (door.getPin() == null || door.getPin().isEmpty()) {
                return true;
            }
            Set<String> auth = authenticatedPlayers.get(player.getUUID());
            return auth != null && auth.contains(door.getId());
        }
        return false;
    }

    public static void handleInteraction(ServerPlayer player, GarageDoor door) {
        boolean isOwner;
        boolean bl = isOwner = door.getOwner().equals(player.getUUID()) || player.hasPermissions(2);
        if (GarageDoorManager.hasAccess(player, door)) {
            String pinStr = door.getPin() != null ? door.getPin() : "";
            EgkNet.sendToPlayer(new ClientboundOpenControlGuiPacket(door.getId(), door.isOpen(), isOwner, pinStr), player);
        } else if (door.getSharedPlayers().contains(player.getUUID())) {
            if (door.getPin() != null && !door.getPin().isEmpty()) {
                EgkNet.sendToPlayer(new ClientboundOpenPinGuiPacket(door.getId()), player);
            } else {
                ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cPoarta este incuiata!", true), player);
            }
        } else {
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cNu ai cheia portii!", true), player);
        }
    }

    public static void toggleDoor(String id, ServerLevel level) {
        SoundEvent sound;
        boolean opening;
        GarageDoorSaveData data = GarageDoorSaveData.get(level);
        GarageDoor door = data.getDoors().get(id);
        if (door == null) {
            return;
        }
        if (activeAnimations.containsKey(id)) {
            return;
        }
        boolean bl = opening = !door.isOpen();
        if (opening) {
            door.scanAndOpen(level);
        }
        SoundEvent soundEvent = sound = opening ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE;
        if (!door.getBlockData().isEmpty()) {
            BlockPos p = door.getBlockData().keySet().iterator().next();
            level.playSound(null, p, sound, SoundSource.BLOCKS, 1.0f, 0.8f);
        }
        GarageDoorAnimation anim = new GarageDoorAnimation(door, opening, level);
        activeAnimations.put(id, anim);
    }

    public static void tickAnimations(ServerLevel level) {
        Iterator<Map.Entry<String, GarageDoorAnimation>> it = activeAnimations.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, GarageDoorAnimation> entry = it.next();
            GarageDoorAnimation anim = entry.getValue();
            if (!anim.tick()) continue;
            it.remove();
        }
    }

    public static boolean tryToggle(ServerPlayer player, String doorId) {
        long cooldownMs;
        long lastTime;
        if (player.hasPermissions(2)) {
            return true;
        }
        GarageDoorSaveData data = GarageDoorSaveData.get(player.serverLevel());
        int cooldownSec = data.getCooldownSeconds();
        if (cooldownSec <= 0) {
            return true;
        }
        long now = System.currentTimeMillis();
        long diff = now - (lastTime = playerLastToggle.getOrDefault(player.getUUID(), 0L).longValue());
        if (diff < (cooldownMs = (long)cooldownSec * 1000L)) {
            long remainingSec = Math.max(1L, (cooldownMs - diff + 999L) / 1000L);
            ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cAsteapta " + remainingSec + "s!", true), player);
            return false;
        }
        playerLastToggle.put(player.getUUID(), now);
        return true;
    }

    public static void clearSession(UUID playerId) {
        authenticatedPlayers.remove(playerId);
        playerSelections.remove(playerId);
        playerLastToggle.remove(playerId);
    }

    public static class Selection {
        public BlockPos pos1;
        public BlockPos pos2;
    }
}
