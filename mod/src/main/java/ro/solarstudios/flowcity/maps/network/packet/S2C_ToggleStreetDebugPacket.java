package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.ClientAccess;

public class S2C_ToggleStreetDebugPacket {
    private final boolean active;

    public S2C_ToggleStreetDebugPacket(boolean active) {
        this.active = active;
    }

    public S2C_ToggleStreetDebugPacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.active);
    }

    public static void handle(S2C_ToggleStreetDebugPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context context = ctxSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            ClientAccess.showStreetDebugLayout = packet.active;
        }));
        context.setPacketHandled(true);
    }
}
