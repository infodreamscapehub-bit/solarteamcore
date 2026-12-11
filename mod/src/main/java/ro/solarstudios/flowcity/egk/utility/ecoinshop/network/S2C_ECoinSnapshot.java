package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopClientPackets;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopCodec;

public record S2C_ECoinSnapshot(ECoinShopModels.Snapshot snapshot, boolean admin) {
    public S2C_ECoinSnapshot(FriendlyByteBuf b) {
        this(ECoinShopCodec.readSnapshot(b), b.readBoolean());
    }

    public void encode(FriendlyByteBuf b) {
        ECoinShopCodec.writeSnapshot(b, this.snapshot);
        b.writeBoolean(this.admin);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ECoinShopClientPackets.snapshot(this.snapshot, this.admin)));
        ctx.setPacketHandled(true);
    }
}
