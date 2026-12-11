package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_SendAdminPurchases;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_RequestAdminPurchases(int page, String search) {
    public C2S_RequestAdminPurchases(FriendlyByteBuf b) {
        this(b.readVarInt(), b.readUtf(64));
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(this.page);
        b.writeUtf(this.search);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null || !ECoinShopPermissions.admin(p)) {
                return;
            }
            ECoinShopRepository.loadAdminPurchases(this.search, this.page).whenComplete((res, err) -> p.server.execute(() -> {
                if (err == null) {
                    EgkNet.sendToPlayer(new S2C_SendAdminPurchases(res.purchases(), res.page(), res.totalPages()), p);
                }
            }));
        });
        ctx.setPacketHandled(true);
    }
}
