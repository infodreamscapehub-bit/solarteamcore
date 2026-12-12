package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenMinerPayoutGui {
    private final int unpaidXp;
    private final double unpaidMoney;
    private final int unpaidOres;
    private final int boostPercent;

    public PacketOpenMinerPayoutGui(int unpaidXp, double unpaidMoney, int unpaidOres) {
        this(unpaidXp, unpaidMoney, unpaidOres, 0);
    }

    public PacketOpenMinerPayoutGui(int unpaidXp, double unpaidMoney, int unpaidOres, int boostPercent) {
        this.unpaidXp = unpaidXp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidOres = unpaidOres;
        this.boostPercent = boostPercent;
    }

    public PacketOpenMinerPayoutGui(FriendlyByteBuf buf) {
        this.unpaidXp = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidOres = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidOres);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openMinerPayoutGui(this.unpaidXp, this.unpaidMoney, this.unpaidOres, this.boostPercent));
        ctx.setPacketHandled(true);
    }
}
