package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenCourierGui {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final int delivered;
    private final boolean onDuty;
    private final boolean hasVan;
    private final double totalMoney;
    private final int unpaidDelivered;

    public PacketOpenCourierGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVan, double totalMoney, int unpaidDelivered) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.delivered = delivered;
        this.onDuty = onDuty;
        this.hasVan = hasVan;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
    }

    public PacketOpenCourierGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.delivered = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVan = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeVarInt(this.delivered);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVan);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openCourierGui(this.level, this.xp, this.maxXP, this.unpaidMoney, this.unpaidXp, this.delivered, this.onDuty, this.hasVan, this.totalMoney, this.unpaidDelivered));
        ctx.get().setPacketHandled(true);
    }
}
