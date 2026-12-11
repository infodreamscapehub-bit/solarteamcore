package ro.solarstudios.flowcity.egk.ecapes.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecapes.client.ClientAccess;

public class S2C_OpenCapesGuiPacket {
    public S2C_OpenCapesGuiPacket() {
    }

    public S2C_OpenCapesGuiPacket(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> ClientAccess::openCapesGui));
        ctx.setPacketHandled(true);
        return true;
    }
}
