package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.ClientPacketHandlers;

public class ClientboundOpenTransferGuiPacket {
    private final String doorId;

    public ClientboundOpenTransferGuiPacket(String doorId) {
        this.doorId = doorId;
    }

    public ClientboundOpenTransferGuiPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandlers.handleOpenTransferScreen(this.doorId)));
        return true;
    }
}
