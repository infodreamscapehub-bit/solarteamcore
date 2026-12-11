package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.ClientPacketHandlers;

public class ClientboundOpenControlGuiPacket {
    private final String doorId;
    private final boolean isOpen;
    private final boolean isOwner;
    private final String pin;
    private final boolean fromRemote;

    public ClientboundOpenControlGuiPacket(String doorId, boolean isOpen, boolean isOwner, String pin) {
        this(doorId, isOpen, isOwner, pin, false);
    }

    public ClientboundOpenControlGuiPacket(String doorId, boolean isOpen, boolean isOwner, String pin, boolean fromRemote) {
        this.doorId = doorId;
        this.isOpen = isOpen;
        this.isOwner = isOwner;
        this.pin = pin;
        this.fromRemote = fromRemote;
    }

    public ClientboundOpenControlGuiPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        this.isOpen = buf.readBoolean();
        this.isOwner = buf.readBoolean();
        this.pin = buf.readUtf(256);
        this.fromRemote = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeBoolean(this.isOpen);
        buf.writeBoolean(this.isOwner);
        buf.writeUtf(this.pin);
        buf.writeBoolean(this.fromRemote);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandlers.handleOpenControlScreen(this.doorId, this.isOpen, this.isOwner, this.pin, this.fromRemote)));
        return true;
    }
}
