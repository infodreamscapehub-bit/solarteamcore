package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenGunoierMinigame {
    public PacketOpenGunoierMinigame() {
    }

    public PacketOpenGunoierMinigame(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(ClientAccess::openGunoierMinigame);
        ctx.get().setPacketHandled(true);
    }
}
