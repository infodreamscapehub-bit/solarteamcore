package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class ClientboundOpenConfigPacket {
    private final List<JobDatabase.GraveLocationData> locations;

    public ClientboundOpenConfigPacket(List<JobDatabase.GraveLocationData> locations) {
        this.locations = locations;
    }

    public ClientboundOpenConfigPacket(FriendlyByteBuf buf) {
        this.locations = new ArrayList<JobDatabase.GraveLocationData>();
        int size = buf.readInt();
        for (int i = 0; i < size; ++i) {
            this.locations.add(new JobDatabase.GraveLocationData(buf.readUtf(Short.MAX_VALUE), buf.readUtf(Short.MAX_VALUE), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.locations.size());
        for (JobDatabase.GraveLocationData loc : this.locations) {
            buf.writeUtf(loc.name);
            buf.writeUtf(loc.world);
            buf.writeDouble(loc.x);
            buf.writeDouble(loc.y);
            buf.writeDouble(loc.z);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openConfigScreen(this.locations)));
        context.setPacketHandled(true);
        return true;
    }
}
