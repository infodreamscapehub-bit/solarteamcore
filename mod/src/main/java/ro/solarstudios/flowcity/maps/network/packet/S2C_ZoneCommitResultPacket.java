package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;

public record S2C_ZoneCommitResultPacket(boolean success, String message, long revision) {
    public S2C_ZoneCommitResultPacket(FriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readUtf(160), buf.readLong());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.success);
        buf.writeUtf(this.message, 160);
        buf.writeLong(this.revision);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientZoneCache.handleCommitResult(this.success, this.message, this.revision)));
        context.setPacketHandled(true);
        return true;
    }
}
