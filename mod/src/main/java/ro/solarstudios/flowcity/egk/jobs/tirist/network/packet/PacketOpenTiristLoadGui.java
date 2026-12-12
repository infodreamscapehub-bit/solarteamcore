package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenTiristLoadGui {
    private final String stationName;
    private final boolean hasTruck;
    private final int truckEntityId;

    public PacketOpenTiristLoadGui(String stationName, boolean hasTruck, int truckEntityId) {
        this.stationName = stationName;
        this.hasTruck = hasTruck;
        this.truckEntityId = truckEntityId;
    }

    public PacketOpenTiristLoadGui(FriendlyByteBuf buf) {
        this.stationName = buf.readUtf(128);
        this.hasTruck = buf.readBoolean();
        this.truckEntityId = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.stationName);
        buf.writeBoolean(this.hasTruck);
        buf.writeVarInt(this.truckEntityId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openTiristLoadGui(this.stationName, this.hasTruck, this.truckEntityId));
        ctx.get().setPacketHandled(true);
    }
}
