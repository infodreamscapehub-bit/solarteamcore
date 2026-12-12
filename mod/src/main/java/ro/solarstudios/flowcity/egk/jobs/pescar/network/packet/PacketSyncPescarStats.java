package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncPescarStats {
    private final int level;
    private final int xp;
    private final int unpaidFish;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final double totalMoney;
    private final int maxXP;
    private final double moneyPerFish;
    private final int xpPerFish;
    private final double moneyBonus;
    private final int boostPercent;

    public PacketSyncPescarStats(int level, int xp, int unpaidFish, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, int maxXP, double moneyPerFish, int xpPerFish, double moneyBonus) {
        this(level, xp, unpaidFish, unpaidMoney, unpaidXp, onDuty, totalMoney, maxXP, moneyPerFish, xpPerFish, moneyBonus, 0);
    }

    public PacketSyncPescarStats(int level, int xp, int unpaidFish, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, int maxXP, double moneyPerFish, int xpPerFish, double moneyBonus, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.unpaidFish = unpaidFish;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.totalMoney = totalMoney;
        this.maxXP = maxXP;
        this.moneyPerFish = moneyPerFish;
        this.xpPerFish = xpPerFish;
        this.moneyBonus = moneyBonus;
        this.boostPercent = boostPercent;
    }

    public PacketSyncPescarStats(FriendlyByteBuf buf) {
        this.level = buf.readInt();
        this.xp = buf.readInt();
        this.unpaidFish = buf.readInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readInt();
        this.onDuty = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.maxXP = buf.readInt();
        this.moneyPerFish = buf.readDouble();
        this.xpPerFish = buf.readInt();
        this.moneyBonus = buf.readDouble();
        this.boostPercent = buf.isReadable() ? buf.readInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.level);
        buf.writeInt(this.xp);
        buf.writeInt(this.unpaidFish);
        buf.writeDouble(this.unpaidMoney);
        buf.writeInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeDouble(this.totalMoney);
        buf.writeInt(this.maxXP);
        buf.writeDouble(this.moneyPerFish);
        buf.writeInt(this.xpPerFish);
        buf.writeDouble(this.moneyBonus);
        buf.writeInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            ClientAccess.pescarLevel = this.level;
            ClientAccess.pescarXP = this.xp;
            ClientAccess.pescarUnpaidFish = this.unpaidFish;
            ClientAccess.pescarUnpaidMoney = this.unpaidMoney;
            ClientAccess.pescarUnpaidXp = this.unpaidXp;
            ClientAccess.pescarOnDuty = this.onDuty;
            ClientAccess.pescarTotalMoney = this.totalMoney;
            ClientAccess.pescarMaxXP = this.maxXP;
            ClientAccess.pescarMoneyPerFish = this.moneyPerFish;
            ClientAccess.pescarXpPerFish = this.xpPerFish;
            ClientAccess.pescarLevelBonus = this.moneyBonus;
            ClientAccess.pescarBoostPercent = this.boostPercent;
        }));
        ctx.setPacketHandled(true);
    }
}
