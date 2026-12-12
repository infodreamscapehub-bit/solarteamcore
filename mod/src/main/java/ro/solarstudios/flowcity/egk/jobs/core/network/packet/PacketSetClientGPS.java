package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.NotificationManager;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;

public class PacketSetClientGPS {
    private final String jobTitle;
    private final double x;
    private final double y;
    private final double z;

    public PacketSetClientGPS(String jobTitle, double x, double y, double z) {
        this.jobTitle = jobTitle;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketSetClientGPS(FriendlyByteBuf buf) {
        this.jobTitle = buf.readUtf(64);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jobTitle, 64);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            ClientAccess.waypoints.removeIf(w -> w.id() == -999);
            S2C_SyncWaypointsPacket.WaypointEntry entry = new S2C_SyncWaypointsPacket.WaypointEntry(-999, this.jobTitle, this.x, this.y, this.z, 2);
            ClientAccess.waypoints.add(entry);
            ClientAccess.setGPSWaypoint(entry);
            NotificationManager.showNotification("GPS setat catre " + this.jobTitle, false);
        }));
        ctx.get().setPacketHandled(true);
    }
}
