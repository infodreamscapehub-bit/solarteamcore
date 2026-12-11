package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.zone.ZoneManager;

public final class C2S_RequestZoneSnapshotPacket {
    public C2S_RequestZoneSnapshotPacket() {
    }

    public C2S_RequestZoneSnapshotPacket(FriendlyByteBuf ignored) {
    }

    public void toBytes(FriendlyByteBuf ignored) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_SERVER) {
            context.setPacketHandled(true);
            return false;
        }
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            context.enqueueWork(() -> ZoneManager.requestSync(sender));
        }
        context.setPacketHandled(true);
        return true;
    }
}
