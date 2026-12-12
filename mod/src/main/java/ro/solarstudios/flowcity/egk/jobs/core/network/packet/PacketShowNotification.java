package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketShowNotification {
    private final String message;
    private final boolean warning;

    public PacketShowNotification(String message, boolean warning) {
        this.message = message;
        this.warning = warning;
    }

    public PacketShowNotification(FriendlyByteBuf buf) {
        this.message = buf.readUtf(Short.MAX_VALUE);
        this.warning = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.message);
        buf.writeBoolean(this.warning);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.showNotificationWithSound(this.message, this.warning)));
        ctx.get().setPacketHandled(true);
    }
}
