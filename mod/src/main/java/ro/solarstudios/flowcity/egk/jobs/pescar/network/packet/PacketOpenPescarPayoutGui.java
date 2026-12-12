package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPescarPayoutGui {
    private final int unpaidXp;
    private final double unpaidMoney;
    private final int unpaidFish;
    private final double moneyPerFish;
    private final int xpPerFish;
    private final double moneyBonus;
    private final int level;
    private final int boostPercent;

    public PacketOpenPescarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidFish, double moneyPerFish, int xpPerFish, double moneyBonus, int level) {
        this(unpaidXp, unpaidMoney, unpaidFish, moneyPerFish, xpPerFish, moneyBonus, level, 0);
    }

    public PacketOpenPescarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidFish, double moneyPerFish, int xpPerFish, double moneyBonus, int level, int boostPercent) {
        this.unpaidXp = unpaidXp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidFish = unpaidFish;
        this.moneyPerFish = moneyPerFish;
        this.xpPerFish = xpPerFish;
        this.moneyBonus = moneyBonus;
        this.level = level;
        this.boostPercent = boostPercent;
    }

    public PacketOpenPescarPayoutGui(FriendlyByteBuf buf) {
        this.unpaidXp = buf.readInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidFish = buf.readInt();
        this.moneyPerFish = buf.readDouble();
        this.xpPerFish = buf.readInt();
        this.moneyBonus = buf.readDouble();
        this.level = buf.readInt();
        this.boostPercent = buf.isReadable() ? buf.readInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.unpaidXp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeInt(this.unpaidFish);
        buf.writeDouble(this.moneyPerFish);
        buf.writeInt(this.xpPerFish);
        buf.writeDouble(this.moneyBonus);
        buf.writeInt(this.level);
        buf.writeInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openPescarPayoutGui(this.unpaidXp, this.unpaidMoney, this.unpaidFish, this.moneyPerFish, this.xpPerFish, this.moneyBonus, this.level, this.boostPercent)));
        ctx.setPacketHandled(true);
    }
}
