package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncTiristRoute {
    private final String destName;
    private final double destX;
    private final double destY;
    private final double destZ;
    private final double radius;
    private final boolean isLoaded;
    private final int routeDelivered;

    public PacketSyncTiristRoute(String destName, double destX, double destY, double destZ, double radius, boolean isLoaded, int routeDelivered) {
        this.destName = destName;
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;
        this.radius = radius;
        this.isLoaded = isLoaded;
        this.routeDelivered = routeDelivered;
    }

    public PacketSyncTiristRoute(FriendlyByteBuf buf) {
        this.destName = buf.readUtf(128);
        this.destX = buf.readDouble();
        this.destY = buf.readDouble();
        this.destZ = buf.readDouble();
        this.radius = buf.readDouble();
        this.isLoaded = buf.readBoolean();
        this.routeDelivered = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.destName);
        buf.writeDouble(this.destX);
        buf.writeDouble(this.destY);
        buf.writeDouble(this.destZ);
        buf.writeDouble(this.radius);
        buf.writeBoolean(this.isLoaded);
        buf.writeVarInt(this.routeDelivered);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.tiristDestName = this.destName;
            ClientAccess.tiristDestX = this.destX;
            ClientAccess.tiristDestY = this.destY;
            ClientAccess.tiristDestZ = this.destZ;
            ClientAccess.tiristDestRadius = this.radius;
            ClientAccess.tiristIsLoaded = this.isLoaded;
            ClientAccess.tiristCargoCount = this.isLoaded ? 1 : 0;
        });
        ctx.get().setPacketHandled(true);
    }
}
