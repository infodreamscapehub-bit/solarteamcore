package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketMarkChestCollected {
    private final BlockPos pos;

    public PacketMarkChestCollected(BlockPos pos) {
        this.pos = pos;
    }

    public PacketMarkChestCollected(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.collectedChests.add(this.pos));
        ctx.get().setPacketHandled(true);
    }
}
