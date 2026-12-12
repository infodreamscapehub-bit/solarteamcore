package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPadurarGui {
    private final int level;
    private final int xp;
    private final int maxXP;
    private final int unpaidLogs;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final double totalMoney;
    private final double moneyPerLog;
    private final int xpPerLog;
    private final double levelBonus;

    public PacketOpenPadurarGui(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerLog, int xpPerLog, double levelBonus) {
        this.level = level;
        this.xp = xp;
        this.maxXP = maxXP;
        this.unpaidLogs = unpaidLogs;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.totalMoney = totalMoney;
        this.moneyPerLog = moneyPerLog;
        this.xpPerLog = xpPerLog;
        this.levelBonus = levelBonus;
    }

    public PacketOpenPadurarGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.maxXP = buf.readVarInt();
        this.unpaidLogs = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.moneyPerLog = buf.readDouble();
        this.xpPerLog = buf.readVarInt();
        this.levelBonus = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.maxXP);
        buf.writeVarInt(this.unpaidLogs);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeDouble(this.totalMoney);
        buf.writeDouble(this.moneyPerLog);
        buf.writeVarInt(this.xpPerLog);
        buf.writeDouble(this.levelBonus);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openPadurarGui(this.level, this.xp, this.maxXP, this.unpaidLogs, this.unpaidMoney, this.unpaidXp, this.onDuty, this.totalMoney, this.moneyPerLog, this.xpPerLog, this.levelBonus));
        ctx.setPacketHandled(true);
    }
}
