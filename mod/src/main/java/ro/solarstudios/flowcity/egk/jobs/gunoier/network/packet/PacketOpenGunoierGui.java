package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenGunoierGui {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final int delivered;
    private final boolean onDuty;
    private final boolean hasVehicle;
    private final double totalMoney;
    private final int unpaidDelivered;
    private final int unpaidNightDelivered;

    public PacketOpenGunoierGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.delivered = delivered;
        this.onDuty = onDuty;
        this.hasVehicle = hasVehicle;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.unpaidNightDelivered = unpaidNightDelivered;
    }

    public PacketOpenGunoierGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.delivered = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVehicle = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.unpaidNightDelivered = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeVarInt(this.delivered);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVehicle);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.unpaidNightDelivered);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openGunoierGui(this.level, this.xp, this.maxXP, this.unpaidMoney, this.unpaidXp, this.delivered, this.onDuty, this.hasVehicle, this.totalMoney, this.unpaidDelivered, this.unpaidNightDelivered));
        ctx.get().setPacketHandled(true);
    }
}
