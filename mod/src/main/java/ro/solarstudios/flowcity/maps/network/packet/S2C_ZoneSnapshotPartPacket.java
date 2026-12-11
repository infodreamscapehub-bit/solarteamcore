package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;

public record S2C_ZoneSnapshotPartPacket(String dimension, long revision, int index, int total, byte[] data) {
    public static final int MAX_PART_BYTES = 32768;
    public static final int MAX_PARTS = 512;

    public S2C_ZoneSnapshotPartPacket(FriendlyByteBuf buf) {
        this(buf.readUtf(128), buf.readLong(), buf.readVarInt(), buf.readVarInt(), buf.readByteArray(32768));
        if (this.revision < 0L || this.index < 0 || this.total <= 0 || this.total > 512 || this.index >= this.total || this.data.length == 0) {
            throw new IllegalArgumentException("Invalid zone snapshot part");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.dimension, 128);
        buf.writeLong(this.revision);
        buf.writeVarInt(this.index);
        buf.writeVarInt(this.total);
        buf.writeByteArray(this.data);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientZoneCache.acceptPart(this.dimension, this.revision, this.index, this.total, this.data)));
        context.setPacketHandled(true);
        return true;
    }
}
