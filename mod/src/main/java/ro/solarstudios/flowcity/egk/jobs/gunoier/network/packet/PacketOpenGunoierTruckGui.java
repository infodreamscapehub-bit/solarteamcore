package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenGunoierTruckGui {
    private final int loadedBags;
    private final int maxBags;

    public PacketOpenGunoierTruckGui(int loadedBags, int maxBags) {
        this.loadedBags = loadedBags;
        this.maxBags = maxBags;
    }

    public PacketOpenGunoierTruckGui(FriendlyByteBuf buf) {
        this.loadedBags = buf.readVarInt();
        this.maxBags = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.loadedBags);
        buf.writeVarInt(this.maxBags);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openGunoierTruckGui(this.loadedBags, this.maxBags));
        ctx.get().setPacketHandled(true);
    }
}
