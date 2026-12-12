package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenMinigame {
    private final String minigameType;

    public PacketOpenMinigame(String minigameType) {
        this.minigameType = minigameType;
    }

    public PacketOpenMinigame(FriendlyByteBuf buf) {
        this.minigameType = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.minigameType, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openElectricianMinigame(this.minigameType));
        ctx.get().setPacketHandled(true);
    }
}
