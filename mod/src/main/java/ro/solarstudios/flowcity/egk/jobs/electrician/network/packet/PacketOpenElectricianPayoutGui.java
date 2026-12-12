package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenElectricianPayoutGui {
    private final int unpaidXp;
    private final double unpaidMoney;
    private final int unpaidDelivered;
    private final int boostPercent;

    public PacketOpenElectricianPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        this(unpaidXp, unpaidMoney, unpaidDelivered, 0);
    }

    public PacketOpenElectricianPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        this.unpaidXp = unpaidXp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.boostPercent = boostPercent;
    }

    public PacketOpenElectricianPayoutGui(FriendlyByteBuf buf) {
        this.unpaidXp = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openElectricianPayoutGui(this.unpaidXp, this.unpaidMoney, this.unpaidDelivered, this.boostPercent));
        ctx.get().setPacketHandled(true);
    }
}
