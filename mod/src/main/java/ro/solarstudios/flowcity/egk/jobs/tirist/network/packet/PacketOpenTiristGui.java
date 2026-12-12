package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenTiristGui {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final int deliveredContainers;
    private final boolean onDuty;
    private final boolean hasTruck;
    private final double totalMoney;
    private final int unpaidDelivered;

    public PacketOpenTiristGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int deliveredContainers, boolean onDuty, boolean hasTruck, double totalMoney, int unpaidDelivered) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.deliveredContainers = deliveredContainers;
        this.onDuty = onDuty;
        this.hasTruck = hasTruck;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
    }

    public PacketOpenTiristGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.deliveredContainers = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasTruck = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeVarInt(this.deliveredContainers);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasTruck);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openTiristGui(this.level, this.xp, this.maxXP, this.unpaidMoney, this.unpaidXp, this.deliveredContainers, this.onDuty, this.hasTruck, this.totalMoney, this.unpaidDelivered));
        ctx.get().setPacketHandled(true);
    }
}
