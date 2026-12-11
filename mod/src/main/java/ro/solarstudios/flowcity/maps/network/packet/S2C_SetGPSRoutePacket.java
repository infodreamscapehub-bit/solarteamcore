package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;

public class S2C_SetGPSRoutePacket {
    private final String name;
    private final double x;
    private final double y;
    private final double z;
    private final boolean active;

    public S2C_SetGPSRoutePacket(String name, double x, double y, double z, boolean active) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.active = active;
    }

    public S2C_SetGPSRoutePacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf(128);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.active = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.name, 128);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeBoolean(this.active);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            ClientAccess.waypoints.removeIf(w -> w.id() == -999);
            if (this.active) {
                S2C_SyncWaypointsPacket.WaypointEntry tempEntry = new S2C_SyncWaypointsPacket.WaypointEntry(-999, this.name, this.x, this.y, this.z, 0);
                ClientAccess.waypoints.add(tempEntry);
                ClientAccess.setGPSWaypoint(tempEntry);
            } else {
                ClientAccess.setGPSWaypoint(null);
            }
        }));
        ctx.setPacketHandled(true);
        return true;
    }
}
