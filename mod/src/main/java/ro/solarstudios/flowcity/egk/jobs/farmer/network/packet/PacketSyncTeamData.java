package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncTeamData {
    private final boolean inTeam;
    private final UUID leaderUuid;
    private final String leaderName;
    private final List<UUID> memberUuids;
    private final List<String> memberNames;
    private final String claimedLand;
    private final List<UUID> inviteIds;
    private final List<String> inviteNames;
    private final List<UUID> inviteableUuids;
    private final List<String> inviteableNames;

    public PacketSyncTeamData(boolean inTeam, UUID leaderUuid, String leaderName, List<UUID> memberUuids, List<String> memberNames, String claimedLand, List<UUID> inviteIds, List<String> inviteNames, List<UUID> inviteableUuids, List<String> inviteableNames) {
        this.inTeam = inTeam;
        this.leaderUuid = leaderUuid;
        this.leaderName = leaderName;
        this.memberUuids = memberUuids;
        this.memberNames = memberNames;
        this.claimedLand = claimedLand != null ? claimedLand : "";
        this.inviteIds = inviteIds;
        this.inviteNames = inviteNames;
        this.inviteableUuids = inviteableUuids;
        this.inviteableNames = inviteableNames;
    }

    public PacketSyncTeamData(FriendlyByteBuf buf) {
        this.inTeam = buf.readBoolean();
        long most = buf.readLong();
        long least = buf.readLong();
        this.leaderUuid = new UUID(most, least);
        this.leaderName = buf.readUtf(Short.MAX_VALUE);
        int memberSize = buf.readVarInt();
        this.memberUuids = new ArrayList<UUID>(memberSize);
        this.memberNames = new ArrayList<String>(memberSize);
        for (int i = 0; i < memberSize; ++i) {
            this.memberUuids.add(new UUID(buf.readLong(), buf.readLong()));
            this.memberNames.add(buf.readUtf(Short.MAX_VALUE));
        }
        this.claimedLand = buf.readUtf(Short.MAX_VALUE);
        int inviteSize = buf.readVarInt();
        this.inviteIds = new ArrayList<UUID>(inviteSize);
        this.inviteNames = new ArrayList<String>(inviteSize);
        for (int i = 0; i < inviteSize; ++i) {
            this.inviteIds.add(new UUID(buf.readLong(), buf.readLong()));
            this.inviteNames.add(buf.readUtf(Short.MAX_VALUE));
        }
        int inviteableSize = buf.readVarInt();
        this.inviteableUuids = new ArrayList<UUID>(inviteableSize);
        this.inviteableNames = new ArrayList<String>(inviteableSize);
        for (int i = 0; i < inviteableSize; ++i) {
            this.inviteableUuids.add(new UUID(buf.readLong(), buf.readLong()));
            this.inviteableNames.add(buf.readUtf(Short.MAX_VALUE));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        UUID u;
        int i;
        buf.writeBoolean(this.inTeam);
        buf.writeLong(this.leaderUuid.getMostSignificantBits());
        buf.writeLong(this.leaderUuid.getLeastSignificantBits());
        buf.writeUtf(this.leaderName);
        buf.writeVarInt(this.memberUuids.size());
        for (i = 0; i < this.memberUuids.size(); ++i) {
            u = this.memberUuids.get(i);
            buf.writeLong(u.getMostSignificantBits());
            buf.writeLong(u.getLeastSignificantBits());
            buf.writeUtf(this.memberNames.get(i));
        }
        buf.writeUtf(this.claimedLand);
        buf.writeVarInt(this.inviteIds.size());
        for (i = 0; i < this.inviteIds.size(); ++i) {
            u = this.inviteIds.get(i);
            buf.writeLong(u.getMostSignificantBits());
            buf.writeLong(u.getLeastSignificantBits());
            buf.writeUtf(this.inviteNames.get(i));
        }
        buf.writeVarInt(this.inviteableUuids.size());
        for (i = 0; i < this.inviteableUuids.size(); ++i) {
            u = this.inviteableUuids.get(i);
            buf.writeLong(u.getMostSignificantBits());
            buf.writeLong(u.getLeastSignificantBits());
            buf.writeUtf(this.inviteableNames.get(i));
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.inTeam = this.inTeam;
            ClientAccess.teamLeaderUuid = this.leaderUuid;
            ClientAccess.teamLeaderName = this.leaderName;
            ClientAccess.teamMemberUuids.clear();
            ClientAccess.teamMemberUuids.addAll(this.memberUuids);
            ClientAccess.teamMemberNames.clear();
            ClientAccess.teamMemberNames.addAll(this.memberNames);
            ClientAccess.teamClaimedLand = this.claimedLand.isEmpty() ? null : this.claimedLand;
            ClientAccess.inviteIds.clear();
            ClientAccess.inviteIds.addAll(this.inviteIds);
            ClientAccess.inviteNames.clear();
            ClientAccess.inviteNames.addAll(this.inviteNames);
            ClientAccess.inviteableUuids.clear();
            ClientAccess.inviteableUuids.addAll(this.inviteableUuids);
            ClientAccess.inviteableNames.clear();
            ClientAccess.inviteableNames.addAll(this.inviteableNames);
        });
        ctx.get().setPacketHandled(true);
    }
}
