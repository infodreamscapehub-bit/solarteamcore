package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncCourierChests {
    private final List<BlockPos> chestPositions;
    private final List<BlockPos> collectedChests;

    public PacketSyncCourierChests(List<BlockPos> chestPositions, List<BlockPos> collectedChests) {
        this.chestPositions = chestPositions;
        this.collectedChests = collectedChests;
    }

    public PacketSyncCourierChests(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        this.chestPositions = new ArrayList<BlockPos>(size);
        for (int i = 0; i < size; ++i) {
            this.chestPositions.add(buf.readBlockPos());
        }
        int colSize = buf.readVarInt();
        this.collectedChests = new ArrayList<BlockPos>(colSize);
        for (int i = 0; i < colSize; ++i) {
            this.collectedChests.add(buf.readBlockPos());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.chestPositions.size());
        for (BlockPos pos : this.chestPositions) {
            buf.writeBlockPos(pos);
        }
        buf.writeVarInt(this.collectedChests.size());
        for (BlockPos pos : this.collectedChests) {
            buf.writeBlockPos(pos);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.courierChests.clear();
            ClientAccess.courierChests.addAll(this.chestPositions);
            ClientAccess.collectedChests.clear();
            ClientAccess.collectedChests.addAll(this.collectedChests);
        });
        ctx.get().setPacketHandled(true);
    }
}
