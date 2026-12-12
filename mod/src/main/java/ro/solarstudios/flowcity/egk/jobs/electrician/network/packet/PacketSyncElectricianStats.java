package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncElectricianStats {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final int deliveredJobs;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final boolean hasVehicle;
    private final double totalMoney;
    private final int unpaidDelivered;
    private final int boostPercent;

    public PacketSyncElectricianStats(int level, int xp, int maxXP, int deliveredJobs, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered) {
        this(level, xp, maxXP, deliveredJobs, unpaidMoney, unpaidXp, onDuty, hasVehicle, totalMoney, unpaidDelivered, 0);
    }

    public PacketSyncElectricianStats(int level, int xp, int maxXP, int deliveredJobs, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.deliveredJobs = deliveredJobs;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.hasVehicle = hasVehicle;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.boostPercent = boostPercent;
    }

    public PacketSyncElectricianStats(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.deliveredJobs = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVehicle = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeVarInt(this.deliveredJobs);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVehicle);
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
            ClientAccess.electricianLevel = this.level;
            ClientAccess.electricianXP = this.xp;
            ClientAccess.electricianMaxXP = this.maxXP;
            ClientAccess.electricianDelivered = this.deliveredJobs;
            ClientAccess.electricianUnpaidMoney = this.unpaidMoney;
            ClientAccess.electricianUnpaidXp = this.unpaidXp;
            ClientAccess.electricianOnDuty = this.onDuty;
            ClientAccess.electricianHasVehicle = this.hasVehicle;
            ClientAccess.electricianTotalMoney = this.totalMoney;
            ClientAccess.electricianUnpaidDelivered = this.unpaidDelivered;
            ClientAccess.electricianBoostPercent = this.boostPercent;
        });
        ctx.get().setPacketHandled(true);
    }
}
