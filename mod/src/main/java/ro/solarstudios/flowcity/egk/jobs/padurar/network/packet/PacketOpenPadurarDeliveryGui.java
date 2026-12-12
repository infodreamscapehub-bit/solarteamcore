package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPadurarDeliveryGui {
    private final int unpaidLogs;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final double moneyPerLog;
    private final int xpPerLog;
    private final double levelBonus;
    private final int level;

    public PacketOpenPadurarDeliveryGui(int unpaidLogs, double unpaidMoney, int unpaidXp, double moneyPerLog, int xpPerLog, double levelBonus, int level) {
        this.unpaidLogs = unpaidLogs;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.moneyPerLog = moneyPerLog;
        this.xpPerLog = xpPerLog;
        this.levelBonus = levelBonus;
        this.level = level;
    }

    public PacketOpenPadurarDeliveryGui(FriendlyByteBuf buf) {
        this.unpaidLogs = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.moneyPerLog = buf.readDouble();
        this.xpPerLog = buf.readVarInt();
        this.levelBonus = buf.readDouble();
        this.level = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.unpaidLogs);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeDouble(this.moneyPerLog);
        buf.writeVarInt(this.xpPerLog);
        buf.writeDouble(this.levelBonus);
        buf.writeVarInt(this.level);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> ClientAccess.openPadurarDeliveryGui(this.unpaidLogs, this.unpaidMoney, this.unpaidXp, this.moneyPerLog, this.xpPerLog, this.levelBonus, this.level));
        ctx.setPacketHandled(true);
    }
}
