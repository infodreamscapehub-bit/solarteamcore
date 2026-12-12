package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncCourierProgress {
    private final int ticksRemaining;
    private final int totalTicks;
    private final String actionType;

    public PacketSyncCourierProgress(int ticksRemaining, int totalTicks, String actionType) {
        this.ticksRemaining = ticksRemaining;
        this.totalTicks = totalTicks;
        this.actionType = actionType;
    }

    public PacketSyncCourierProgress(FriendlyByteBuf buf) {
        this.ticksRemaining = buf.readVarInt();
        this.totalTicks = buf.readVarInt();
        this.actionType = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.ticksRemaining);
        buf.writeVarInt(this.totalTicks);
        buf.writeUtf(this.actionType != null ? this.actionType : "");
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.courierActionTicksRemaining = this.ticksRemaining;
            ClientAccess.courierActionTotalTicks = this.totalTicks;
            ClientAccess.courierActionType = this.actionType;
        });
        ctx.get().setPacketHandled(true);
    }
}
