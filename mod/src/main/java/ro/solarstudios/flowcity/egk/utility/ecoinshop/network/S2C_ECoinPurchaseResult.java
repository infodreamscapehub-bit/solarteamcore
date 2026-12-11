package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopClientPackets;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopCodec;

public record S2C_ECoinPurchaseResult(ECoinShopModels.PurchaseResult result) {
    public S2C_ECoinPurchaseResult(FriendlyByteBuf b) {
        this(ECoinShopCodec.readPurchaseResult(b));
    }

    public void encode(FriendlyByteBuf b) {
        ECoinShopCodec.writePurchaseResult(b, this.result);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ECoinShopClientPackets.purchaseResult(this.result)));
        ctx.setPacketHandled(true);
    }
}
