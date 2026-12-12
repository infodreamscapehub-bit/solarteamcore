package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientHandcuffState;

public class S2C_SyncCarryRelation {
    private final int carrierId;
    private final int passengerId;
    private final boolean mount;

    public S2C_SyncCarryRelation(int carrierId, int passengerId, boolean mount) {
        this.carrierId = carrierId;
        this.passengerId = passengerId;
        this.mount = mount;
    }

    public S2C_SyncCarryRelation(FriendlyByteBuf buf) {
        this.carrierId = buf.readInt();
        this.passengerId = buf.readInt();
        this.mount = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.carrierId);
        buf.writeInt(this.passengerId);
        buf.writeBoolean(this.mount);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientHandcuffState.handleSyncCarryRelation(this.carrierId, this.passengerId, this.mount)));
        return true;
    }
}
