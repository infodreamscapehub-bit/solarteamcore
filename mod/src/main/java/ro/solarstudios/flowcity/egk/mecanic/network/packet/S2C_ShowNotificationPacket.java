package ro.solarstudios.flowcity.egk.mecanic.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.mecanic.client.NotificationRenderer;

public class S2C_ShowNotificationPacket {
    private final String message;
    private final boolean isError;

    public S2C_ShowNotificationPacket(String message, boolean isError) {
        this.message = message;
        this.isError = isError;
    }

    public S2C_ShowNotificationPacket(FriendlyByteBuf buf) {
        this.message = buf.readUtf(256);
        this.isError = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.message, 256);
        buf.writeBoolean(this.isError);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> NotificationRenderer.showNotification(this.message, this.isError)));
        ctx.setPacketHandled(true);
        return true;
    }
}
