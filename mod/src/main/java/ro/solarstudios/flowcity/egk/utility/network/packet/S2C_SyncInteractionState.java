package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientHandcuffState;

public class S2C_SyncInteractionState {
    private final boolean interacting;

    public S2C_SyncInteractionState(boolean interacting) {
        this.interacting = interacting;
    }

    public S2C_SyncInteractionState(FriendlyByteBuf buf) {
        this.interacting = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.interacting);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientHandcuffState.setInteractedWith(this.interacting)));
        return true;
    }
}
