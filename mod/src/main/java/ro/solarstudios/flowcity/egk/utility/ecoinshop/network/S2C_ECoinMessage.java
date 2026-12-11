package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopClientPackets;

public record S2C_ECoinMessage(String message, boolean success) {
    public S2C_ECoinMessage(FriendlyByteBuf b) {
        this(b.readUtf(512), b.readBoolean());
    }

    public void encode(FriendlyByteBuf b) {
        b.writeUtf(this.message, 512);
        b.writeBoolean(this.success);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ECoinShopClientPackets.message(this.message, this.success)));
        ctx.setPacketHandled(true);
    }
}
