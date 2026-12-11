package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopService;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_ClaimECoinPurchase(long purchaseId) {
    public C2S_ClaimECoinPurchase(FriendlyByteBuf b) {
        this(b.readLong());
        if (this.purchaseId <= 0L) {
            throw new IllegalArgumentException("Invalid purchase");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeLong(this.purchaseId);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p != null) {
                ECoinShopService.claim(p, this.purchaseId, message -> {
                    ServerPlayer ap = p.server.getPlayerList().getPlayer(p.getUUID());
                    if (ap != null) {
                        EgkNet.sendToPlayer(new S2C_ECoinMessage((String)message, message.startsWith("Recompense activate")), ap);
                        ECoinShopNetwork.sendSnapshot(ap, 0, false);
                    }
                });
            }
        });
        ctx.setPacketHandled(true);
    }
}
