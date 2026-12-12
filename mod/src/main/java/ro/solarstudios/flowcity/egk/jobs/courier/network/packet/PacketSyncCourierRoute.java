package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncCourierRoute {
    private final String destName;
    private final double destX;
    private final double destY;
    private final double destZ;
    private final double radius;
    private final int loadedPackages;
    private final int maxPackages;
    private final int remainingAtDest;
    private final int routeDelivered;

    public PacketSyncCourierRoute(String destName, double destX, double destY, double destZ, double radius, int loadedPackages, int maxPackages, int remainingAtDest, int routeDelivered) {
        this.destName = destName;
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;
        this.radius = radius;
        this.loadedPackages = loadedPackages;
        this.maxPackages = maxPackages;
        this.remainingAtDest = remainingAtDest;
        this.routeDelivered = routeDelivered;
    }

    public PacketSyncCourierRoute(FriendlyByteBuf buf) {
        this.destName = buf.readUtf(128);
        this.destX = buf.readDouble();
        this.destY = buf.readDouble();
        this.destZ = buf.readDouble();
        this.radius = buf.readDouble();
        this.loadedPackages = buf.readVarInt();
        this.maxPackages = buf.readVarInt();
        this.remainingAtDest = buf.readVarInt();
        this.routeDelivered = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.destName);
        buf.writeDouble(this.destX);
        buf.writeDouble(this.destY);
        buf.writeDouble(this.destZ);
        buf.writeDouble(this.radius);
        buf.writeVarInt(this.loadedPackages);
        buf.writeVarInt(this.maxPackages);
        buf.writeVarInt(this.remainingAtDest);
        buf.writeVarInt(this.routeDelivered);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.courierDestName = this.destName;
            ClientAccess.courierDestX = this.destX;
            ClientAccess.courierDestY = this.destY;
            ClientAccess.courierDestZ = this.destZ;
            ClientAccess.courierDestRadius = this.radius;
            ClientAccess.courierLoadedPackages = this.loadedPackages;
            ClientAccess.courierMaxPackages = this.maxPackages;
            ClientAccess.courierPackagesRemainingAtDest = this.remainingAtDest;
            ClientAccess.courierRouteDelivered = this.routeDelivered;
        });
        ctx.get().setPacketHandled(true);
    }
}
