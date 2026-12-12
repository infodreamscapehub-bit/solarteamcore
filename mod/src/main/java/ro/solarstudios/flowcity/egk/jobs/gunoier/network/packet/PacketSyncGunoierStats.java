package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncGunoierStats {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final int deliveredCount;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final boolean hasVehicle;
    private final double totalMoney;
    private final int unpaidDelivered;
    private final int unpaidNightDelivered;
    private final int boostPercent;

    public PacketSyncGunoierStats(int level, int xp, int maxXP, int deliveredCount, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
        this(level, xp, maxXP, deliveredCount, unpaidMoney, unpaidXp, onDuty, hasVehicle, totalMoney, unpaidDelivered, unpaidNightDelivered, 0);
    }

    public PacketSyncGunoierStats(int level, int xp, int maxXP, int deliveredCount, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int unpaidNightDelivered, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.deliveredCount = deliveredCount;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.hasVehicle = hasVehicle;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.unpaidNightDelivered = unpaidNightDelivered;
        this.boostPercent = boostPercent;
    }

    public PacketSyncGunoierStats(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.deliveredCount = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVehicle = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.unpaidNightDelivered = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeVarInt(this.deliveredCount);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVehicle);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.unpaidNightDelivered);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.gunoierLevel = this.level;
            ClientAccess.gunoierXP = this.xp;
            ClientAccess.gunoierMaxXP = this.maxXP;
            ClientAccess.gunoierDelivered = this.deliveredCount;
            ClientAccess.gunoierUnpaidMoney = this.unpaidMoney;
            ClientAccess.gunoierUnpaidXp = this.unpaidXp;
            ClientAccess.gunoierOnDuty = this.onDuty;
            ClientAccess.gunoierHasVehicle = this.hasVehicle;
            ClientAccess.gunoierTotalMoney = this.totalMoney;
            ClientAccess.gunoierUnpaidDelivered = this.unpaidDelivered;
            ClientAccess.gunoierUnpaidNightDelivered = this.unpaidNightDelivered;
            ClientAccess.gunoierBoostPercent = this.boostPercent;
        });
        ctx.get().setPacketHandled(true);
    }
}
