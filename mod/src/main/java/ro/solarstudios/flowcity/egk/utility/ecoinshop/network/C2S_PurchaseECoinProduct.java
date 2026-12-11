package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopService;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinPurchaseResult;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_PurchaseECoinProduct(UUID requestId, long productId, long revision) {
    public C2S_PurchaseECoinProduct(FriendlyByteBuf b) {
        this(b.readUUID(), b.readLong(), b.readLong());
        if (this.productId <= 0L || this.revision <= 0L) {
            throw new IllegalArgumentException("Invalid product");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeUUID(this.requestId);
        b.writeLong(this.productId);
        b.writeLong(this.revision);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p != null) {
                ECoinShopService.purchase(p, this.requestId, this.productId, this.revision, r -> {
                    ServerPlayer ap = p.server.getPlayerList().getPlayer(p.getUUID());
                    if (ap != null) {
                        EgkNet.sendToPlayer(new S2C_ECoinPurchaseResult((ECoinShopModels.PurchaseResult)r), ap);
                    }
                });
            }
        });
        ctx.setPacketHandled(true);
    }
}
