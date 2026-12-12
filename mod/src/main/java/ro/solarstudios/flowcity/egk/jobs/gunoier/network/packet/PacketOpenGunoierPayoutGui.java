package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenGunoierPayoutGui {
    private final int unpaidXp;
    private final double unpaidMoney;
    private final int unpaidDelivered;
    private final int unpaidNightDelivered;
    private final int boostPercent;

    public PacketOpenGunoierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int unpaidNightDelivered) {
        this(unpaidXp, unpaidMoney, unpaidDelivered, unpaidNightDelivered, 0);
    }

    public PacketOpenGunoierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int unpaidNightDelivered, int boostPercent) {
        this.unpaidXp = unpaidXp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.unpaidNightDelivered = unpaidNightDelivered;
        this.boostPercent = boostPercent;
    }

    public PacketOpenGunoierPayoutGui(FriendlyByteBuf buf) {
        this.unpaidXp = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.unpaidNightDelivered = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.unpaidNightDelivered);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openGunoierPayoutGui(this.unpaidXp, this.unpaidMoney, this.unpaidDelivered, this.unpaidNightDelivered, this.boostPercent));
        ctx.get().setPacketHandled(true);
    }
}
