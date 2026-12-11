package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;

public class PacketCrateRollResult {
    private final String crateId;
    private final int winnerRewardId;

    public PacketCrateRollResult(String crateId, int winnerRewardId) {
        this.crateId = crateId;
        this.winnerRewardId = winnerRewardId;
    }

    public PacketCrateRollResult(FriendlyByteBuf buf) {
        this.crateId = buf.readUtf();
        this.winnerRewardId = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.crateId);
        buf.writeInt(this.winnerRewardId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.handleCrateRollResult(this.crateId, this.winnerRewardId)));
        ctx.get().setPacketHandled(true);
    }
}
