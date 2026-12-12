package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class PacketSyncPizzaChefStations {
    private final List<JobDatabase.PizzaChefStationData> stations;

    public PacketSyncPizzaChefStations(List<JobDatabase.PizzaChefStationData> stations) {
        this.stations = stations != null ? stations : new ArrayList();
    }

    public PacketSyncPizzaChefStations(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > 1000) {
            throw new IllegalArgumentException("Numar statii pizza chef invalid: " + count);
        }
        this.stations = new ArrayList<JobDatabase.PizzaChefStationData>(count);
        for (int i = 0; i < count; ++i) {
            this.stations.add(new JobDatabase.PizzaChefStationData(buf.readUtf(64), buf.readUtf(32), buf.readUtf(64), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.PizzaChefStationData s : this.stations) {
            buf.writeUtf(s.name, 64);
            buf.writeUtf(s.type, 32);
            buf.writeUtf(s.world, 64);
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.pizzaChefStations.clear();
            ClientAccess.pizzaChefStations.addAll(this.stations);
        });
        ctx.get().setPacketHandled(true);
    }
}
