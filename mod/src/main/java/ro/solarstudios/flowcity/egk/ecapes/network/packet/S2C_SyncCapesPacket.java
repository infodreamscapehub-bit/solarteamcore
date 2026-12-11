package ro.solarstudios.flowcity.egk.ecapes.network.packet;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecapes.client.ClientAccess;

public class S2C_SyncCapesPacket {
    private final Map<UUID, String> capes;
    private final boolean isFullSync;

    public S2C_SyncCapesPacket(Map<UUID, String> capes, boolean isFullSync) {
        this.capes = capes;
        this.isFullSync = isFullSync;
    }

    public S2C_SyncCapesPacket(FriendlyByteBuf buf) {
        this.isFullSync = buf.readBoolean();
        int size = buf.readInt();
        this.capes = new HashMap<UUID, String>();
        int i = 0;
        while (i < size) {
            this.capes.put(buf.readUUID(), buf.readUtf(64));
            ++i;
        }
        return;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.isFullSync);
        buf.writeInt(this.capes.size());
        Iterator<Map.Entry<UUID, String>> iterator = this.capes.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, String> entry = iterator.next();
            buf.writeUUID(entry.getKey());
            buf.writeUtf(entry.getValue(), 64);
        }
        return;
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            if (ctx.getDirection().getReceptionSide().isClient()) {
                if (this.isFullSync) {
                    ClientAccess.updateCapes(this.capes);
                } else {
                    this.capes.forEach(ClientAccess::setPlayerCape);
                }
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
