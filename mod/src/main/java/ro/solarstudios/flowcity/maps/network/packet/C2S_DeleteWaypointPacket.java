package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.logic.WaypointManager;

public class C2S_DeleteWaypointPacket {
    private final int id;

    public C2S_DeleteWaypointPacket(int id) {
        this.id = id;
    }

    public C2S_DeleteWaypointPacket(FriendlyByteBuf buf) {
        this.id = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.id);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            WaypointManager.deleteWaypoint(this.id, player);
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
