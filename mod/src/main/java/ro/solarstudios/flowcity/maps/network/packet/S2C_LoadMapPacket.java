package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.ClientMapCache;

public class S2C_LoadMapPacket {
    private final String mapHash;

    public S2C_LoadMapPacket(String mapHash) {
        this.mapHash = mapHash;
    }

    public S2C_LoadMapPacket(FriendlyByteBuf buf) {
        this.mapHash = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.mapHash, 64);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientMapCache.loadMapLocal(this.mapHash)));
        ctx.setPacketHandled(true);
        return true;
    }
}
