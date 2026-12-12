package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncFarmerStats {
    private final int level;
    private final int xp;
    private final int planted;
    private final int fertilized;
    private final int harvested;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final int boostPercent;

    public PacketSyncFarmerStats(int level, int xp, int planted, int fertilized, int harvested, double unpaidMoney, int unpaidXp) {
        this(level, xp, planted, fertilized, harvested, unpaidMoney, unpaidXp, 0);
    }

    public PacketSyncFarmerStats(int level, int xp, int planted, int fertilized, int harvested, double unpaidMoney, int unpaidXp, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.planted = planted;
        this.fertilized = fertilized;
        this.harvested = harvested;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.boostPercent = boostPercent;
    }

    public PacketSyncFarmerStats(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.planted = buf.readVarInt();
        this.fertilized = buf.readVarInt();
        this.harvested = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.planted);
        buf.writeVarInt(this.fertilized);
        buf.writeVarInt(this.harvested);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.unpaidMoney = this.unpaidMoney;
            ClientAccess.unpaidXp = this.unpaidXp;
            ClientAccess.farmerBoostPercent = this.boostPercent;
            ClientAccess.syncStats(this.level, this.xp, this.planted, this.fertilized, this.harvested);
        });
        ctx.get().setPacketHandled(true);
    }
}
