package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;

public class RemoveLocationPacket {
    private final int x;
    private final int y;
    private final int z;
    private final String dimension;

    public RemoveLocationPacket(int x, int y, int z, String dimension) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension != null ? dimension : "minecraft:overworld";
    }

    public RemoveLocationPacket(FriendlyByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.dimension = buf.readUtf(256);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeUtf(this.dimension);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null && context.getSender().hasPermissions(2)) {
                EonLocationManager.removeLocation(this.x, this.y, this.z, this.dimension);
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
