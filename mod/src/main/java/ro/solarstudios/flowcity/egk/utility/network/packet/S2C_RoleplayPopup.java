package ro.solarstudios.flowcity.egk.utility.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.event.ClientEvents;

public class S2C_RoleplayPopup {
    private final Component title;
    private final Component subtitle;

    public S2C_RoleplayPopup(Component title, Component subtitle) {
        this.title = title;
        this.subtitle = subtitle;
    }

    public S2C_RoleplayPopup(FriendlyByteBuf buf) {
        this.title = buf.readComponent();
        this.subtitle = buf.readBoolean() ? buf.readComponent() : null;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeComponent(this.title);
        if (this.subtitle != null) {
            buf.writeBoolean(true);
            buf.writeComponent(this.subtitle);
        } else {
            buf.writeBoolean(false);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientEvents.showPopup(this.title, this.subtitle)));
        return true;
    }
}
