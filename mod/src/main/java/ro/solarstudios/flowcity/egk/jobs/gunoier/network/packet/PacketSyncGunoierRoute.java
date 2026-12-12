package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncGunoierRoute {
    private final String destName;
    private final double destX;
    private final double destY;
    private final double destZ;
    private final double radius;
    private final boolean isLoaded;
    private final int deliveredCount;
    private final int loadedBags;
    private final int maxBags;

    public PacketSyncGunoierRoute(String destName, double destX, double destY, double destZ, double radius, boolean isLoaded, int deliveredCount, int loadedBags, int maxBags) {
        this.destName = destName;
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;
        this.radius = radius;
        this.isLoaded = isLoaded;
        this.deliveredCount = deliveredCount;
        this.loadedBags = loadedBags;
        this.maxBags = maxBags;
    }

    public PacketSyncGunoierRoute(FriendlyByteBuf buf) {
        this.destName = buf.readUtf(64);
        this.destX = buf.readDouble();
        this.destY = buf.readDouble();
        this.destZ = buf.readDouble();
        this.radius = buf.readDouble();
        this.isLoaded = buf.readBoolean();
        this.deliveredCount = buf.readVarInt();
        this.loadedBags = buf.readVarInt();
        this.maxBags = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.destName, 64);
        buf.writeDouble(this.destX);
        buf.writeDouble(this.destY);
        buf.writeDouble(this.destZ);
        buf.writeDouble(this.radius);
        buf.writeBoolean(this.isLoaded);
        buf.writeVarInt(this.deliveredCount);
        buf.writeVarInt(this.loadedBags);
        buf.writeVarInt(this.maxBags);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.gunoierDestName = this.destName;
            ClientAccess.gunoierDestX = this.destX;
            ClientAccess.gunoierDestY = this.destY;
            ClientAccess.gunoierDestZ = this.destZ;
            ClientAccess.gunoierDestRadius = this.radius;
            ClientAccess.gunoierIsLoaded = this.isLoaded;
            ClientAccess.gunoierDelivered = this.deliveredCount;
            ClientAccess.gunoierLoadedBags = this.loadedBags;
            ClientAccess.gunoierMaxBags = this.maxBags;
        });
        ctx.get().setPacketHandled(true);
    }
}
