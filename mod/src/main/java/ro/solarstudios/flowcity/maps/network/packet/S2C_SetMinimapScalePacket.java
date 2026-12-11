package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.client.gui.MinimapOverlay;

public class S2C_SetMinimapScalePacket {
    private final float scale;

    public S2C_SetMinimapScalePacket(float scale) {
        this.scale = scale;
    }

    public S2C_SetMinimapScalePacket(FriendlyByteBuf buf) {
        this.scale = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(this.scale);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> {
            MinimapOverlay.minimapScale = this.scale;
            MinimapOverlay.saveConfig();
        }));
        ctx.setPacketHandled(true);
        return true;
    }
}
