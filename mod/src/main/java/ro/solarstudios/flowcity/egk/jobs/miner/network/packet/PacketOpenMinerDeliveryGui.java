package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenMinerDeliveryGui {
    private final int unpaidOres;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final double moneyPerOre;
    private final int xpPerOre;

    public PacketOpenMinerDeliveryGui(int unpaidOres, double unpaidMoney, int unpaidXp, double moneyPerOre, int xpPerOre) {
        this.unpaidOres = unpaidOres;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.moneyPerOre = moneyPerOre;
        this.xpPerOre = xpPerOre;
    }

    public PacketOpenMinerDeliveryGui(FriendlyByteBuf buf) {
        this.unpaidOres = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.moneyPerOre = buf.readDouble();
        this.xpPerOre = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidOres);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.moneyPerOre);
        buf.writeVarInt(this.xpPerOre);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openMinerDeliveryGui(this.unpaidOres, this.unpaidMoney, this.unpaidXp, this.moneyPerOre, this.xpPerOre));
        ctx.setPacketHandled(true);
    }
}
