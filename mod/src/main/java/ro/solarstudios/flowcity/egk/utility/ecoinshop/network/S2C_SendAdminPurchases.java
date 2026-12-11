package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopClientPackets;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopCodec;

public record S2C_SendAdminPurchases(List<ECoinShopModels.PurchaseSummary> purchases, int page, int totalPages) {
    public S2C_SendAdminPurchases(FriendlyByteBuf b) {
        this(ECoinShopCodec.readPurchaseList(b), b.readVarInt(), b.readVarInt());
    }

    public void encode(FriendlyByteBuf b) {
        ECoinShopCodec.writePurchaseList(b, this.purchases);
        b.writeVarInt(this.page);
        b.writeVarInt(this.totalPages);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ECoinShopClientPackets.sendAdminPurchases(this.purchases, this.page, this.totalPages)));
        ctx.setPacketHandled(true);
    }
}
