package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.ClientAccess;

public class ClientboundOpenGraveJobScreenPacket {
    private final boolean hasLicense;
    private final boolean isHired;
    private final int startHour;
    private final int endHour;

    public ClientboundOpenGraveJobScreenPacket(boolean hasLicense, boolean isHired, int startHour, int endHour) {
        this.hasLicense = hasLicense;
        this.isHired = isHired;
        this.startHour = startHour;
        this.endHour = endHour;
    }

    public ClientboundOpenGraveJobScreenPacket(FriendlyByteBuf buf) {
        this.hasLicense = buf.readBoolean();
        this.isHired = buf.readBoolean();
        this.startHour = buf.readInt();
        this.endHour = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasLicense);
        buf.writeBoolean(this.isHired);
        buf.writeInt(this.startHour);
        buf.writeInt(this.endHour);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openGraveJobScreen(this.hasLicense, this.isHired, this.startHour, this.endHour)));
        context.setPacketHandled(true);
        return true;
    }
}
