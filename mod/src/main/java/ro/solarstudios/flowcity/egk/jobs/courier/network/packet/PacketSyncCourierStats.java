package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncCourierStats {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final int delivered;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final boolean hasVan;
    private final double totalMoney;
    private final int unpaidDelivered;
    private final int boostPercent;

    public PacketSyncCourierStats(int level, int xp, int maxXP, int delivered, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVan, double totalMoney, int unpaidDelivered) {
        this(level, xp, maxXP, delivered, unpaidMoney, unpaidXp, onDuty, hasVan, totalMoney, unpaidDelivered, 0);
    }

    public PacketSyncCourierStats(int level, int xp, int maxXP, int delivered, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVan, double totalMoney, int unpaidDelivered, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.delivered = delivered;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.hasVan = hasVan;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.boostPercent = boostPercent;
    }

    public PacketSyncCourierStats(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.delivered = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVan = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeVarInt(this.delivered);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVan);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.courierLevel = this.level;
            ClientAccess.courierXP = this.xp;
            ClientAccess.courierMaxXP = this.maxXP;
            ClientAccess.courierDelivered = this.delivered;
            ClientAccess.courierUnpaidMoney = this.unpaidMoney;
            ClientAccess.courierUnpaidXp = this.unpaidXp;
            ClientAccess.courierOnDuty = this.onDuty;
            ClientAccess.courierHasVan = this.hasVan;
            ClientAccess.courierTotalMoney = this.totalMoney;
            ClientAccess.courierUnpaidDelivered = this.unpaidDelivered;
            ClientAccess.courierBoostPercent = this.boostPercent;
        });
        ctx.get().setPacketHandled(true);
    }
}
