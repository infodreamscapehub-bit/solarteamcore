package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenFertilizerGui {
    public PacketOpenFertilizerGui() {
    }

    public PacketOpenFertilizerGui(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(ClientAccess::openFertilizerGui);
        ctx.get().setPacketHandled(true);
    }
}
