package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenMinerGui {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final int unpaidOres;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final double totalMoney;
    private final double moneyPerOre;
    private final int xpPerOre;

    public PacketOpenMinerGui(int level, int xp, int maxXP, int unpaidOres, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerOre, int xpPerOre) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.unpaidOres = unpaidOres;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.totalMoney = totalMoney;
        this.moneyPerOre = moneyPerOre;
        this.xpPerOre = xpPerOre;
    }

    public PacketOpenMinerGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.unpaidOres = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.moneyPerOre = buf.readDouble();
        this.xpPerOre = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeVarInt(this.unpaidOres);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeDouble(this.totalMoney);
        buf.writeDouble(this.moneyPerOre);
        buf.writeVarInt(this.xpPerOre);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openMinerGui(this.level, this.xp, this.maxXP, this.unpaidOres, this.unpaidMoney, this.unpaidXp, this.onDuty, this.totalMoney, this.moneyPerOre, this.xpPerOre));
        ctx.setPacketHandled(true);
    }
}
