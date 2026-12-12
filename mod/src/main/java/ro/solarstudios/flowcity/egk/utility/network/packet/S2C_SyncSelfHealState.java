package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.event.ClientEvents;

public class S2C_SyncSelfHealState {
    private final boolean active;
    private final int totalTicks;
    private final boolean isMedkit;

    public S2C_SyncSelfHealState(boolean active, int totalTicks, boolean isMedkit) {
        this.active = active;
        this.totalTicks = totalTicks;
        this.isMedkit = isMedkit;
    }

    public S2C_SyncSelfHealState(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.totalTicks = buf.readInt();
        this.isMedkit = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.active);
        buf.writeInt(this.totalTicks);
        buf.writeBoolean(this.isMedkit);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientEvents.setSelfHeal(this.active, this.totalTicks, this.isMedkit)));
        return true;
    }
}
