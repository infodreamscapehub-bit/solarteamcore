package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPizzaChefMinigame {
    private final int minigameType;

    public PacketOpenPizzaChefMinigame(int minigameType) {
        this.minigameType = minigameType;
    }

    public PacketOpenPizzaChefMinigame(FriendlyByteBuf buf) {
        this.minigameType = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.minigameType);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPizzaChefMinigame(this.minigameType));
        ctx.get().setPacketHandled(true);
    }
}
