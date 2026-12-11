package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;

public record C2S_RequestECoinSnapshot(int page, boolean admin) {
    public C2S_RequestECoinSnapshot(FriendlyByteBuf b) {
        this(b.readVarInt(), b.readBoolean());
        if (this.page < -99 || this.page > 1000000) {
            throw new IllegalArgumentException("Invalid page");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(this.page);
        b.writeBoolean(this.admin);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null) {
                return;
            }
            if (this.admin && !ECoinShopPermissions.admin(p)) {
                return;
            }
            ECoinShopNetwork.sendSnapshot(p, this.page, this.admin);
        });
        ctx.setPacketHandled(true);
    }
}
