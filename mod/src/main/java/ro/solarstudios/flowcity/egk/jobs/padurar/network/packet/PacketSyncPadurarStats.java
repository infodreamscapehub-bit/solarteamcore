package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncPadurarStats {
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
    private final int boostPercent;

    public PacketSyncPadurarStats(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerLog, int xpPerLog, double levelBonus) {
        this(level, xp, maxXP, unpaidLogs, unpaidMoney, unpaidXp, onDuty, totalMoney, moneyPerLog, xpPerLog, levelBonus, 0);
    }

    public PacketSyncPadurarStats(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerLog, int xpPerLog, double levelBonus, int boostPercent) {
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
        this.boostPercent = boostPercent;
    }

    public PacketSyncPadurarStats(FriendlyByteBuf buf) {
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
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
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
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            ClientAccess.padurarLevel = this.level;
            ClientAccess.padurarXP = this.xp;
            ClientAccess.padurarMaxXP = this.maxXP;
            ClientAccess.padurarUnpaidLogs = this.unpaidLogs;
            ClientAccess.padurarUnpaidMoney = this.unpaidMoney;
            ClientAccess.padurarUnpaidXp = this.unpaidXp;
            ClientAccess.padurarOnDuty = this.onDuty;
            ClientAccess.padurarTotalMoney = this.totalMoney;
            ClientAccess.padurarMoneyPerLog = this.moneyPerLog;
            ClientAccess.padurarXpPerLog = this.xpPerLog;
            ClientAccess.padurarLevelBonus = this.levelBonus;
            ClientAccess.padurarBoostPercent = this.boostPercent;
        });
        ctx.setPacketHandled(true);
    }
}
