package ro.solarstudios.flowcity.egk.utility.ecoinshop.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopClientPackets;

public record S2C_ECoinDashboard(ECoinShopModels.Dashboard dashboard) {
    public S2C_ECoinDashboard(FriendlyByteBuf b) {
        this(new ECoinShopModels.Dashboard(b.readLong(), b.readLong(), b.readLong(), b.readLong(), b.readLong()));
    }

    public void encode(FriendlyByteBuf b) {
        b.writeLong(this.dashboard.totalBalances());
        b.writeLong(this.dashboard.sales());
        b.writeLong(this.dashboard.soldOut());
        b.writeLong(this.dashboard.pendingClaims());
        b.writeLong(this.dashboard.needsReview());
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ECoinShopClientPackets.dashboard(this.dashboard)));
        ctx.setPacketHandled(true);
    }
}
