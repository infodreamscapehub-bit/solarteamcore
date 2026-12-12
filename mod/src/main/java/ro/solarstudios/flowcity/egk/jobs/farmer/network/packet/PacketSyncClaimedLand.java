package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncClaimedLand {
    private final String landName;
    private final String world;
    private final int x1;
    private final int y1;
    private final int z1;
    private final int x2;
    private final int y2;
    private final int z2;

    public PacketSyncClaimedLand(String landName, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.landName = landName != null ? landName : "";
        this.world = world != null ? world : "";
        this.x1 = x1;
        this.y1 = y1;
        this.z1 = z1;
        this.x2 = x2;
        this.y2 = y2;
        this.z2 = z2;
    }

    public PacketSyncClaimedLand(FriendlyByteBuf buf) {
        this.landName = buf.readUtf(Short.MAX_VALUE);
        this.world = buf.readUtf(Short.MAX_VALUE);
        this.x1 = buf.readVarInt();
        this.y1 = buf.readVarInt();
        this.z1 = buf.readVarInt();
        this.x2 = buf.readVarInt();
        this.y2 = buf.readVarInt();
        this.z2 = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.landName);
        buf.writeUtf(this.world);
        buf.writeVarInt(this.x1);
        buf.writeVarInt(this.y1);
        buf.writeVarInt(this.z1);
        buf.writeVarInt(this.x2);
        buf.writeVarInt(this.y2);
        buf.writeVarInt(this.z2);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            if (this.landName.isEmpty()) {
                ClientAccess.claimedLandName = null;
                ClientAccess.claimedLandWorld = null;
                ClientAccess.insideLandState = false;
            } else {
                if (!this.landName.equals(ClientAccess.claimedLandName)) {
                    ClientAccess.insideLandState = false;
                }
                ClientAccess.claimedLandName = this.landName;
                ClientAccess.claimedLandWorld = this.world;
                ClientAccess.claimedLandX1 = this.x1;
                ClientAccess.claimedLandY1 = this.y1;
                ClientAccess.claimedLandZ1 = this.z1;
                ClientAccess.claimedLandX2 = this.x2;
                ClientAccess.claimedLandY2 = this.y2;
                ClientAccess.claimedLandZ2 = this.z2;
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
