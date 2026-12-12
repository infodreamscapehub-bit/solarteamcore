package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenTiristAdminGui {
    private final List<JobDatabase.TiristStationData> stations;
    private final List<JobDatabase.TiristDestinationData> destinations;
    private final double moneyPerDelivery;
    private final int xpPerDelivery;
    private final List<EconomyConfig.TiristLevelConfig> levelConfigs;

    public PacketOpenTiristAdminGui(List<JobDatabase.TiristStationData> stations, List<JobDatabase.TiristDestinationData> destinations, double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.TiristLevelConfig> levelConfigs) {
        this.stations = stations;
        this.destinations = destinations;
        this.moneyPerDelivery = moneyPerDelivery;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketOpenTiristAdminGui(FriendlyByteBuf buf) {
        int sSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.TiristStationData>(sSize);
        for (int i = 0; i < sSize; ++i) {
            this.stations.add(new JobDatabase.TiristStationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int dSize = buf.readVarInt();
        this.destinations = new ArrayList<JobDatabase.TiristDestinationData>(dSize);
        for (int i = 0; i < dSize; ++i) {
            this.destinations.add(new JobDatabase.TiristDestinationData(buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        this.moneyPerDelivery = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int lSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.TiristLevelConfig>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.TiristLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.TiristStationData s : this.stations) {
            buf.writeUtf(s.name != null ? s.name : "");
            buf.writeUtf(s.type != null ? s.type : "");
            buf.writeUtf(s.world != null ? s.world : "");
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
        buf.writeVarInt(this.destinations.size());
        for (JobDatabase.TiristDestinationData d : this.destinations) {
            buf.writeUtf(d.name != null ? d.name : "");
            buf.writeUtf(d.world != null ? d.world : "");
            buf.writeDouble(d.x);
            buf.writeDouble(d.y);
            buf.writeDouble(d.z);
            buf.writeDouble(d.radius);
        }
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.TiristLevelConfig l : this.levelConfigs) {
            buf.writeVarInt(l.xpRequired);
            buf.writeVarInt(l.engineStage);
            buf.writeVarInt(l.wheelStage);
            buf.writeDouble(l.deliveryMoneyBonus);
            buf.writeUtf(l.vehicleType != null ? l.vehicleType : "vehicle:camiontransport_1");
            buf.writeUtf(l.vehicleNbt != null ? l.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openTiristAdminGui(this.stations, this.destinations, this.moneyPerDelivery, this.xpPerDelivery, this.levelConfigs));
        ctx.get().setPacketHandled(true);
    }
}
