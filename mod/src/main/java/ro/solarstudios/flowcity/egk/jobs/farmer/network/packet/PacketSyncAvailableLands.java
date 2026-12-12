package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncAvailableLands {
    private final Map<String, String> landOccupants;

    public PacketSyncAvailableLands(Map<String, String> landOccupants) {
        this.landOccupants = landOccupants;
    }

    public PacketSyncAvailableLands(FriendlyByteBuf buf) {
        this.landOccupants = new HashMap<String, String>();
        int size = buf.readVarInt();
        for (int i = 0; i < size; ++i) {
            String land = buf.readUtf(Short.MAX_VALUE);
            String occupant = buf.readUtf(Short.MAX_VALUE);
            this.landOccupants.put(land, occupant);
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.landOccupants.size());
        for (Map.Entry<String, String> entry : this.landOccupants.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeUtf(entry.getValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.availableLandsOccupants.clear();
            ClientAccess.availableLandsOccupants.putAll(this.landOccupants);
        });
        ctx.get().setPacketHandled(true);
    }
}
