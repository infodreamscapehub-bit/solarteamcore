package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;

public class PacketRequestTeamAction {
    private final String action;
    private final String strParam;
    private final UUID uuidParam;

    public PacketRequestTeamAction(String action, String strParam, UUID uuidParam) {
        this.action = action;
        this.strParam = strParam != null ? strParam : "";
        this.uuidParam = uuidParam != null ? uuidParam : new UUID(0L, 0L);
    }

    public PacketRequestTeamAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(32);
        this.strParam = buf.readUtf(64);
        long most = buf.readLong();
        long least = buf.readLong();
        this.uuidParam = new UUID(most, least);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action);
        buf.writeUtf(this.strParam);
        buf.writeLong(this.uuidParam.getMostSignificantBits());
        buf.writeLong(this.uuidParam.getLeastSignificantBits());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!PermissionHelper.hasRawPermission(player, "ejobs.job.farmer")) {
                return;
            }
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            UUID playerUuid = player.getUUID();
            JobDatabase.getActiveJob(playerUuid).thenAccept(activeJob -> server.execute(() -> {
                if (this.action.equalsIgnoreCase("CREATE_TEAM")) {
                    if (activeJob != null && !"fermier".equalsIgnoreCase((String)activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja o licenta activa! Trebuie sa demisionezi intai.", true), player);
                        return;
                    }
                    JobDatabase.setActiveJob(playerUuid, "fermier").thenRun(() -> server.execute(() -> {
                        FarmerTeamManager.createTeam(playerUuid, server);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai intrat in tura ca Fermier!", false), player);
                    }));
                    return;
                }
                if (this.action.equalsIgnoreCase("ACCEPT")) {
                    if (activeJob != null && !"fermier".equalsIgnoreCase((String)activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja o licenta activa! Trebuie sa demisionezi intai.", true), player);
                        return;
                    }
                    JobDatabase.setActiveJob(playerUuid, "fermier").thenRun(() -> server.execute(() -> {
                        FarmerTeamManager.acceptInvite(playerUuid, this.uuidParam, server);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai intrat in tura ca Fermier!", false), player);
                    }));
                    return;
                }
                if (!"fermier".equalsIgnoreCase((String)activeJob)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Fermier!", true), player);
                    return;
                }
                switch (this.action) {
                    case "INVITE": {
                        FarmerTeamManager.invitePlayer(playerUuid, this.strParam, server);
                        break;
                    }
                    case "KICK": {
                        FarmerTeamManager.kickMember(playerUuid, this.uuidParam, server);
                        break;
                    }
                    case "LEAVE": {
                        FarmerTeamManager.leaveTeam(playerUuid, server);
                        break;
                    }
                    case "CLAIM": {
                        FarmerTeamManager.claimLand(playerUuid, this.strParam, server);
                        break;
                    }
                    case "RELEASE": {
                        FarmerTeamManager.releaseLand(playerUuid, server);
                    }
                }
            }));
        });
        ctx.get().setPacketHandled(true);
    }
}
