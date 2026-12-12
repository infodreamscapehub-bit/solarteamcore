package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPescarMinigame {
    private final int minigameType;
    private final String itemId;
    private final int count;

    public PacketOpenPescarMinigame(int minigameType, String itemId, int count) {
        this.minigameType = minigameType;
        this.itemId = itemId;
        this.count = count;
    }

    public PacketOpenPescarMinigame(FriendlyByteBuf buf) {
        this.minigameType = buf.readInt();
        this.itemId = buf.readUtf(128);
        this.count = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.minigameType);
        buf.writeUtf(this.itemId, 128);
        buf.writeInt(this.count);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openPescarMinigame(this.minigameType, this.itemId, this.count)));
        ctx.setPacketHandled(true);
    }
}
