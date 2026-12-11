package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.zone.ZoneManager;

public final class C2S_CommitZoneDraftPacket {
    public static final int MAX_COMMIT_BYTES = 0x200000;
    private final byte[] compressed;

    public C2S_CommitZoneDraftPacket(byte[] compressed) {
        if (compressed == null || compressed.length == 0 || compressed.length > 0x200000) {
            throw new IllegalArgumentException("Invalid zone commit size");
        }
        this.compressed = (byte[])compressed.clone();
    }

    public C2S_CommitZoneDraftPacket(FriendlyByteBuf buf) {
        this(buf.readByteArray(0x200000));
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeByteArray(this.compressed);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_SERVER) {
            context.setPacketHandled(true);
            return false;
        }
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            context.enqueueWork(() -> ZoneManager.commit(sender, this.compressed));
        }
        context.setPacketHandled(true);
        return true;
    }
}
