package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLand;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZoneManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeam;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncAvailableLands;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncClaimedLand;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncTeamData;

public class FarmerTeamManager {
    private static final Map<UUID, FarmerTeam> teams = new ConcurrentHashMap<UUID, FarmerTeam>();
    private static final Map<UUID, UUID> playerToTeamLeader = new ConcurrentHashMap<UUID, UUID>();
    private static final Map<UUID, Set<UUID>> invitations = new ConcurrentHashMap<UUID, Set<UUID>>();
    private static final Map<String, UUID> landLeases = new ConcurrentHashMap<String, UUID>();

    public static FarmerTeam getPlayerTeam(UUID playerUuid) {
        UUID leaderUuid = playerToTeamLeader.get(playerUuid);
        if (leaderUuid != null) {
            return teams.get(leaderUuid);
        }
        return null;
    }

    public static boolean isLeader(UUID playerUuid) {
        FarmerTeam team = FarmerTeamManager.getPlayerTeam(playerUuid);
        return team != null && team.getLeader().equals(playerUuid);
    }

    public static void createTeam(UUID leaderUuid, MinecraftServer server) {
        if (playerToTeamLeader.containsKey(leaderUuid)) {
            return;
        }
        FarmerTeam team = new FarmerTeam(leaderUuid);
        teams.put(leaderUuid, team);
        playerToTeamLeader.put(leaderUuid, leaderUuid);
        FarmerTeamManager.syncTeamToAllMembers(team, server);
    }

    public static void invitePlayer(UUID inviterUuid, String targetName, MinecraftServer server) {
        FarmerTeam team = FarmerTeamManager.getPlayerTeam(inviterUuid);
        if (team == null) {
            FarmerTeamManager.createTeam(inviterUuid, server);
            team = FarmerTeamManager.getPlayerTeam(inviterUuid);
        }
        ServerPlayer inviter = server.getPlayerList().getPlayer(inviterUuid);
        if (team == null || !team.getLeader().equals(inviterUuid)) {
            return;
        }
        if (team.getMembers().size() >= 3) {
            if (inviter != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Echipa ta este deja plina (max 3 membri)!", true), inviter);
            }
            return;
        }
        ServerPlayer target = server.getPlayerList().getPlayerByName(targetName);
        if (target == null) {
            if (inviter != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Jucatorul " + targetName + " nu este online!", true), inviter);
            }
            return;
        }
        UUID targetUuid = target.getUUID();
        if (targetUuid.equals(inviterUuid)) {
            if (inviter != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu te poti invita pe tine insuti!", true), inviter);
            }
            return;
        }
        if (playerToTeamLeader.containsKey(targetUuid)) {
            if (inviter != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Jucatorul " + target.getName().getString() + " face parte deja dintr-o echipa!", true), inviter);
            }
            return;
        }
        Set<UUID> targetInvites = invitations.get(targetUuid);
        if (targetInvites != null && targetInvites.contains(inviterUuid)) {
            if (inviter != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai trimis deja o invitatie catre " + target.getName().getString() + "!", true), inviter);
            }
            return;
        }
        invitations.computeIfAbsent(targetUuid, k -> ConcurrentHashMap.newKeySet()).add(inviterUuid);
        if (inviter != null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Invitatia a fost trimisa cu succes catre " + target.getName().getString() + "!", false), inviter);
        }
        ModNetwork.sendToPlayer(new PacketShowNotification("Ai primit o invitatie in echipa de la " + (inviter != null ? inviter.getName().getString() : "un jucator") + "!", false), target);
        FarmerTeamManager.syncTeamToAllMembers(team, server);
        FarmerTeamManager.sendTeamSyncPacket(target, server);
    }

    public static void acceptInvite(UUID targetUuid, UUID inviterUuid, MinecraftServer server) {
        Set<UUID> invites = invitations.get(targetUuid);
        if (invites == null || !invites.contains(inviterUuid)) {
            return;
        }
        FarmerTeam team = teams.get(inviterUuid);
        if (team == null || team.getMembers().size() >= 3) {
            return;
        }
        invites.remove(inviterUuid);
        if (invites.isEmpty()) {
            invitations.remove(targetUuid);
        }
        team.addMember(targetUuid);
        playerToTeamLeader.put(targetUuid, inviterUuid);
        invitations.remove(targetUuid);
        ServerPlayer target = server.getPlayerList().getPlayer(targetUuid);
        String targetName = target != null ? target.getName().getString() : "Un jucator";
        for (UUID memberUuid : team.getMembers()) {
            ServerPlayer p = server.getPlayerList().getPlayer(memberUuid);
            if (p == null) continue;
            ModNetwork.sendToPlayer(new PacketShowNotification(targetName + " s-a alaturat echipei!", false), p);
        }
        FarmerTeamManager.syncTeamToAllMembers(team, server);
        if (target != null && team.getClaimedLand() != null) {
            FarmerTeamManager.sendClaimedLandPacket(target, team.getClaimedLand());
        }
    }

    public static void kickMember(UUID leaderUuid, UUID memberUuid, MinecraftServer server) {
        FarmerTeam team = teams.get(leaderUuid);
        if (team == null || !team.getLeader().equals(leaderUuid)) {
            return;
        }
        if (team.getMembers().contains(memberUuid)) {
            ServerPlayer kickedPlayer = server.getPlayerList().getPlayer(memberUuid);
            String kickedName = kickedPlayer != null ? kickedPlayer.getName().getString() : "Un jucator";
            FarmerStatSyncManager.syncPlayerToDatabase(memberUuid);
            team.removeMember(memberUuid);
            playerToTeamLeader.remove(memberUuid);
            JobDatabase.setActiveJob(memberUuid, null);
            if (kickedPlayer != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai fost dat afara din echipa!", true), kickedPlayer);
                ModNetwork.sendToPlayer(new PacketSyncClaimedLand(null, "", 0, 0, 0, 0, 0, 0), kickedPlayer);
                FarmerVehicleManager.despawnAll(memberUuid, kickedPlayer.serverLevel());
                FarmerVehicleManager.syncVehicleStatesToPlayer(kickedPlayer);
                FarmerTeamManager.sendTeamSyncPacket(kickedPlayer, server);
            }
            for (UUID mUuid : team.getMembers()) {
                ServerPlayer p = server.getPlayerList().getPlayer(mUuid);
                if (p == null) continue;
                ModNetwork.sendToPlayer(new PacketShowNotification(kickedName + " a fost dat afara din echipa!", true), p);
            }
            FarmerTeamManager.syncTeamToAllMembers(team, server);
        }
    }

    public static void leaveTeam(UUID playerUuid, MinecraftServer server) {
        UUID leaderUuid = playerToTeamLeader.get(playerUuid);
        if (leaderUuid == null) {
            return;
        }
        FarmerTeam team = teams.get(leaderUuid);
        if (team == null) {
            return;
        }
        if (team.getLeader().equals(playerUuid)) {
            String landName = team.getClaimedLand();
            if (landName != null) {
                landLeases.remove(landName);
                FarmerLandManager.clearLandBlocks(landName, server);
            }
            for (UUID memberUuid : new ArrayList<UUID>(team.getMembers())) {
                FarmerStatSyncManager.syncPlayerToDatabase(memberUuid);
                playerToTeamLeader.remove(memberUuid);
                ServerPlayer p = server.getPlayerList().getPlayer(memberUuid);
                JobDatabase.setActiveJob(memberUuid, null);
                if (p == null) continue;
                if (!memberUuid.equals(playerUuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Echipa a fost desfiintata de catre lider!", true), p);
                }
                ModNetwork.sendToPlayer(new PacketSyncClaimedLand(null, "", 0, 0, 0, 0, 0, 0), p);
                FarmerVehicleManager.despawnAll(memberUuid, p.serverLevel());
                FarmerVehicleManager.syncVehicleStatesToPlayer(p);
                FarmerTeamManager.sendTeamSyncPacket(p, server);
            }
            teams.remove(leaderUuid);
            FarmerTeamManager.syncAvailableLandsToAll(server);
        } else {
            ServerPlayer leavingPlayer = server.getPlayerList().getPlayer(playerUuid);
            String leavingName = leavingPlayer != null ? leavingPlayer.getName().getString() : "Un jucator";
            FarmerStatSyncManager.syncPlayerToDatabase(playerUuid);
            team.removeMember(playerUuid);
            playerToTeamLeader.remove(playerUuid);
            JobDatabase.setActiveJob(playerUuid, null);
            ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
            if (player != null) {
                ModNetwork.sendToPlayer(new PacketSyncClaimedLand(null, "", 0, 0, 0, 0, 0, 0), player);
                FarmerVehicleManager.despawnAll(playerUuid, player.serverLevel());
                FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                FarmerTeamManager.sendTeamSyncPacket(player, server);
            }
            for (UUID mUuid : team.getMembers()) {
                ServerPlayer p = server.getPlayerList().getPlayer(mUuid);
                if (p == null) continue;
                ModNetwork.sendToPlayer(new PacketShowNotification(leavingName + " a parasit echipa!", true), p);
            }
            FarmerTeamManager.syncTeamToAllMembers(team, server);
        }
    }

    public static void claimLand(UUID leaderUuid, String landName, MinecraftServer server) {
        FarmerTeam team = teams.get(leaderUuid);
        if (team == null || !team.getLeader().equals(leaderUuid)) {
            return;
        }
        if (landLeases.containsKey(landName)) {
            ServerPlayer leader = server.getPlayerList().getPlayer(leaderUuid);
            if (leader != null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Acest teren este deja ocupat!", true), leader);
            }
            return;
        }
        if (team.getClaimedLand() != null) {
            landLeases.remove(team.getClaimedLand());
        }
        team.setClaimedLand(landName);
        landLeases.put(landName, leaderUuid);
        FarmerTeamManager.syncTeamToAllMembers(team, server);
        for (UUID memberUuid : team.getMembers()) {
            ServerPlayer p = server.getPlayerList().getPlayer(memberUuid);
            if (p == null) continue;
            ModNetwork.sendToPlayer(new PacketShowNotification("Terenul '" + landName + "' a fost revendicat!", false), p);
        }
        FarmerTeamManager.syncAvailableLandsToAll(server);
    }

    public static void releaseLand(UUID leaderUuid, MinecraftServer server) {
        FarmerTeam team = teams.get(leaderUuid);
        if (team == null || !team.getLeader().equals(leaderUuid)) {
            return;
        }
        String landName = team.getClaimedLand();
        if (landName != null) {
            team.setClaimedLand(null);
            landLeases.remove(landName);
            FarmerLandManager.clearLandBlocks(landName, server);
            FarmerTeamManager.syncTeamToAllMembers(team, server);
            for (UUID memberUuid : team.getMembers()) {
                ServerPlayer p = server.getPlayerList().getPlayer(memberUuid);
                if (p == null) continue;
                ModNetwork.sendToPlayer(new PacketShowNotification("Terenul '" + landName + "' a fost eliberat!", false), p);
            }
            FarmerTeamManager.syncAvailableLandsToAll(server);
        }
    }

    public static boolean hasAccessToLand(UUID playerUuid, String worldName, BlockPos pos) {
        FarmerLand land = null;
        for (FarmerLand l : FarmerLandManager.getLands()) {
            if (!l.contains(worldName, pos)) continue;
            land = l;
            break;
        }
        if (land == null) {
            return true;
        }
        UUID leasingLeader = landLeases.get(land.getName());
        if (leasingLeader == null) {
            return false;
        }
        FarmerTeam team = teams.get(leasingLeader);
        if (team == null) {
            return false;
        }
        return team.getMembers().contains(playerUuid);
    }

    public static void addTeamWork(UUID actorUuid, int planted, int fertilized, int harvested, double money, double xp) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        FarmerTeam team = FarmerTeamManager.getPlayerTeam(actorUuid);
        if (team != null) {
            List<UUID> members = team.getMembers();
            int size = members.size();
            if (size > 0) {
                double sharedMoney = money / (double)size;
                double sharedXp = xp / (double)size;
                for (UUID memberUuid : members) {
                    ServerPlayer memberPlayer = server != null && server.getPlayerList() != null ? server.getPlayerList().getPlayer(memberUuid) : null;
                    double memberMoney = memberPlayer != null ? JobBoostHelper.applyBoost(memberPlayer, "farmer", sharedMoney) : sharedMoney;
                    FarmerStatSyncManager.incrementStats(memberUuid, planted, fertilized, harvested, memberMoney, sharedXp);
                }
            }
        } else {
            ServerPlayer actor = server != null && server.getPlayerList() != null ? server.getPlayerList().getPlayer(actorUuid) : null;
            double finalMoney = actor != null ? JobBoostHelper.applyBoost(actor, "farmer", money) : money;
            FarmerStatSyncManager.incrementStats(actorUuid, planted, fertilized, harvested, finalMoney, xp);
        }
    }

    public static void releaseLandIfStale(FarmerTeam team, MinecraftServer server) {
        if (team == null || team.getClaimedLand() == null) {
            return;
        }
        boolean hasActiveMember = false;
        double safetyDist = EconomyConfig.getSafetyDistance();
        for (UUID memberUuid : team.getMembers()) {
            BlockPos pos;
            String world;
            ServerPlayer player = server.getPlayerList().getPlayer(memberUuid);
            if (player == null || player.isRemoved() || !FarmerSafetyZoneManager.isNearAnySafetyZone(world = player.level().dimension().location().toString(), pos = player.blockPosition(), safetyDist)) continue;
            hasActiveMember = true;
            break;
        }
        if (!hasActiveMember) {
            for (UUID memberUuid : team.getMembers()) {
                FarmerStatSyncManager.syncPlayerToDatabase(memberUuid);
            }
            String landName = team.getClaimedLand();
            team.setClaimedLand(null);
            landLeases.remove(landName);
            FarmerLandManager.clearLandBlocks(landName, server);
            FarmerTeamManager.syncTeamToAllMembers(team, server);
            FarmerTeamManager.syncAvailableLandsToAll(server);
        }
    }

    public static void checkAllTeamsLeases(MinecraftServer server) {
        for (FarmerTeam team : teams.values()) {
            FarmerTeamManager.releaseLandIfStale(team, server);
        }
    }

    public static void syncTeamToAllMembers(FarmerTeam team, MinecraftServer server) {
        for (UUID memberUuid : team.getMembers()) {
            ServerPlayer player = server.getPlayerList().getPlayer(memberUuid);
            if (player == null) continue;
            FarmerTeamManager.sendTeamSyncPacket(player, server);
            if (team.getClaimedLand() != null) {
                FarmerTeamManager.sendClaimedLandPacket(player, team.getClaimedLand());
                continue;
            }
            ModNetwork.sendToPlayer(new PacketSyncClaimedLand(null, "", 0, 0, 0, 0, 0, 0), player);
        }
    }

    public static void sendTeamSyncPacket(ServerPlayer player, MinecraftServer server) {
        UUID playerUuid = player.getUUID();
        FarmerTeam team = FarmerTeamManager.getPlayerTeam(playerUuid);
        boolean inTeam = team != null;
        UUID leaderUuid = inTeam ? team.getLeader() : playerUuid;
        String leaderName = "";
        ServerPlayer lp = server.getPlayerList().getPlayer(leaderUuid);
        leaderName = lp != null ? lp.getName().getString() : player.getName().getString();
        List<UUID> members = inTeam ? team.getMembers() : Collections.singletonList(playerUuid);
        ArrayList<String> memberNames = new ArrayList<String>();
        for (UUID mUuid : members) {
            ServerPlayer mp = server.getPlayerList().getPlayer(mUuid);
            if (mp != null) {
                memberNames.add(mp.getName().getString());
                continue;
            }
            memberNames.add("Offline");
        }
        String claimedLand = inTeam ? team.getClaimedLand() : null;
        ArrayList<UUID> inviteIds = new ArrayList<UUID>();
        ArrayList<String> inviteNames = new ArrayList<String>();
        Set<UUID> invites = invitations.get(playerUuid);
        if (invites != null) {
            for (UUID inviter : invites) {
                inviteIds.add(inviter);
                ServerPlayer ip = server.getPlayerList().getPlayer(inviter);
                if (ip != null) {
                    inviteNames.add(ip.getName().getString());
                    continue;
                }
                inviteNames.add("System");
            }
        }
        ArrayList<UUID> inviteableUuids = new ArrayList<UUID>();
        ArrayList<String> inviteableNames = new ArrayList<String>();
        for (ServerPlayer op : server.getPlayerList().getPlayers()) {
            UUID opUuid = op.getUUID();
            if (opUuid.equals(playerUuid) || !PermissionHelper.hasRawPermission(op, "ejobs.job.farmer") || playerToTeamLeader.containsKey(opUuid)) continue;
            inviteableUuids.add(opUuid);
            inviteableNames.add(op.getName().getString());
        }
        ModNetwork.sendToPlayer(new PacketSyncTeamData(inTeam, leaderUuid, leaderName, members, memberNames, claimedLand, inviteIds, inviteNames, inviteableUuids, inviteableNames), player);
    }

    public static void syncAvailableLandsToAll(MinecraftServer server) {
        HashMap<String, String> landOccupants = new HashMap<String, String>();
        for (FarmerLand farmerLand : FarmerLandManager.getLands()) {
            landOccupants.put(farmerLand.getName(), "");
        }
        for (Map.Entry entry : landLeases.entrySet()) {
            ServerPlayer leader = server.getPlayerList().getPlayer((UUID)entry.getValue());
            if (leader != null) {
                landOccupants.put((String)entry.getKey(), leader.getName().getString());
                continue;
            }
            landOccupants.put((String)entry.getKey(), "Echipa Ocupata");
        }
        PacketSyncAvailableLands packet = new PacketSyncAvailableLands(landOccupants);
        for (ServerPlayer op : server.getPlayerList().getPlayers()) {
            ModNetwork.sendToPlayer(packet, op);
        }
    }

    public static void syncAvailableLands(ServerPlayer player, MinecraftServer server) {
        HashMap<String, String> landOccupants = new HashMap<String, String>();
        for (FarmerLand farmerLand : FarmerLandManager.getLands()) {
            landOccupants.put(farmerLand.getName(), "");
        }
        for (Map.Entry entry : landLeases.entrySet()) {
            ServerPlayer leader = server.getPlayerList().getPlayer((UUID)entry.getValue());
            if (leader != null) {
                landOccupants.put((String)entry.getKey(), leader.getName().getString());
                continue;
            }
            landOccupants.put((String)entry.getKey(), "Echipa Ocupata");
        }
        PacketSyncAvailableLands packet = new PacketSyncAvailableLands(landOccupants);
        ModNetwork.sendToPlayer(packet, player);
    }

    private static void sendClaimedLandPacket(ServerPlayer player, String landName) {
        FarmerLand land = null;
        for (FarmerLand l : FarmerLandManager.getLands()) {
            if (!l.getName().equals(landName)) continue;
            land = l;
            break;
        }
        if (land != null) {
            ModNetwork.sendToPlayer(new PacketSyncClaimedLand(landName, land.getWorld(), land.getX1(), land.getY1(), land.getZ1(), land.getX2(), land.getY2(), land.getZ2()), player);
        }
    }

    public static void clearAll() {
        teams.clear();
        playerToTeamLeader.clear();
        invitations.clear();
        landLeases.clear();
    }
}
