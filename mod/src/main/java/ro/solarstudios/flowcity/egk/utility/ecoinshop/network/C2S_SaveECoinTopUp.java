package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRateLimiter;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.S2C_ECoinMessage;
import ro.solarstudios.flowcity.egk.net.EgkNet;

public record C2S_SaveECoinTopUp(long id, String name, long coins, long bonus, String fiatPrice, String url, boolean featured, int sortOrder, boolean enabled, String color) {
    public C2S_SaveECoinTopUp(FriendlyByteBuf b) {
        this(b.readLong(), b.readUtf(80), b.readLong(), b.readLong(), b.readUtf(32), b.readUtf(512), b.readBoolean(), b.readInt(), b.readBoolean(), b.readUtf(32));
        if (this.coins <= 0L || this.bonus < 0L || !this.url.startsWith("https://")) {
            throw new IllegalArgumentException("Invalid top-up");
        }
    }

    public void encode(FriendlyByteBuf b) {
        b.writeLong(this.id);
        b.writeUtf(this.name, 80);
        b.writeLong(this.coins);
        b.writeLong(this.bonus);
        b.writeUtf(this.fiatPrice, 32);
        b.writeUtf(this.url, 512);
        b.writeBoolean(this.featured);
        b.writeInt(this.sortOrder);
        b.writeBoolean(this.enabled);
        b.writeUtf(this.color, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer p = ctx.getSender();
            if (p == null || !ECoinShopPermissions.admin(p) || !ECoinShopRateLimiter.allow(p.getUUID(), ECoinShopRateLimiter.Action.ADMIN)) {
                return;
            }
            ECoinShopModels.TopUpPackage value = new ECoinShopModels.TopUpPackage(this.id, this.name, this.coins, this.bonus, this.fiatPrice, this.url, this.featured, this.sortOrder, this.enabled, this.color);
            ECoinShopRepository.saveTopUp(value, p.getGameProfile().getName()).whenComplete((saved, error) -> p.server.execute(() -> {
                EgkNet.sendToPlayer(new S2C_ECoinMessage((String)(error == null ? "Pachet salvat (#" + saved + ")." : "Salvarea pachetului a esuat."), error == null), p);
                ECoinShopNetwork.sendSnapshot(p, 0, true);
            }));
        });
        ctx.setPacketHandled(true);
    }
}
