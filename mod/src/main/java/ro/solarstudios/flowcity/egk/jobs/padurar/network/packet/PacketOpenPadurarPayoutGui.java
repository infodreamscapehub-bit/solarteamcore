package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPadurarPayoutGui {
    private final int unpaidXp;
    private final double unpaidMoney;
    private final int unpaidLogs;
    private final double moneyPerLog;
    private final int xpPerLog;
    private final double levelBonus;
    private final int level;
    private final int boostPercent;

    public PacketOpenPadurarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidLogs, double moneyPerLog, int xpPerLog, double levelBonus, int level) {
        this(unpaidXp, unpaidMoney, unpaidLogs, moneyPerLog, xpPerLog, levelBonus, level, 0);
    }

    public PacketOpenPadurarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidLogs, double moneyPerLog, int xpPerLog, double levelBonus, int level, int boostPercent) {
        this.unpaidXp = unpaidXp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidLogs = unpaidLogs;
        this.moneyPerLog = moneyPerLog;
        this.xpPerLog = xpPerLog;
        this.levelBonus = levelBonus;
        this.level = level;
        this.boostPercent = boostPercent;
    }

    public PacketOpenPadurarPayoutGui(FriendlyByteBuf buf) {
        this.unpaidXp = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidLogs = buf.readVarInt();
        this.moneyPerLog = buf.readDouble();
        this.xpPerLog = buf.readVarInt();
        this.levelBonus = buf.readDouble();
        this.level = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidLogs);
        buf.writeDouble(this.moneyPerLog);
        buf.writeVarInt(this.xpPerLog);
        buf.writeDouble(this.levelBonus);
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openPadurarPayoutGui(this.unpaidXp, this.unpaidMoney, this.unpaidLogs, this.moneyPerLog, this.xpPerLog, this.levelBonus, this.level, this.boostPercent));
        ctx.setPacketHandled(true);
    }
}
