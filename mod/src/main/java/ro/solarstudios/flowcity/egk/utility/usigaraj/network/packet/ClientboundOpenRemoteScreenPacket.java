package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.ClientPacketHandlers;

public class ClientboundOpenRemoteScreenPacket {
    private final List<DoorInfo> doors;

    public ClientboundOpenRemoteScreenPacket(List<DoorInfo> doors) {
        this.doors = doors;
    }

    public ClientboundOpenRemoteScreenPacket(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), 100);
        this.doors = new ArrayList<DoorInfo>(count);
        for (int i = 0; i < count; ++i) {
            String id = buf.readUtf(256);
            boolean open = buf.readBoolean();
            int dist = buf.readVarInt();
            this.doors.add(new DoorInfo(id, open, dist));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.doors.size());
        for (DoorInfo info : this.doors) {
            buf.writeUtf(info.id);
            buf.writeBoolean(info.isOpen);
            buf.writeVarInt(info.distance);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandlers.handleOpenRemoteScreen(this.doors)));
        return true;
    }

    public static class DoorInfo {
        public final String id;
        public final boolean isOpen;
        public final int distance;

        public DoorInfo(String id, boolean isOpen, int distance) {
            this.id = id;
            this.isOpen = isOpen;
            this.distance = distance;
        }
    }
}
