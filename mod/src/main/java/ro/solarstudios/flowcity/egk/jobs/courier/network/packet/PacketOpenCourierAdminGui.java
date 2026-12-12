package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenCourierAdminGui {
    private final List<JobDatabase.CourierStationData> stations;
    private final List<JobDatabase.CourierChestData> chests;
    private final List<JobDatabase.CourierDestinationData> destinations;
    private final double moneyPerDelivery;
    private final int xpPerDelivery;
    private final List<EconomyConfig.CourierLevelConfig> levelConfigs;

    public PacketOpenCourierAdminGui(List<JobDatabase.CourierStationData> stations, List<JobDatabase.CourierChestData> chests, List<JobDatabase.CourierDestinationData> destinations, double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.CourierLevelConfig> levelConfigs) {
        this.stations = stations;
        this.chests = chests;
        this.destinations = destinations;
        this.moneyPerDelivery = moneyPerDelivery;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketOpenCourierAdminGui(FriendlyByteBuf buf) {
        int sSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.CourierStationData>(sSize);
        for (int i = 0; i < sSize; ++i) {
            this.stations.add(new JobDatabase.CourierStationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int cSize = buf.readVarInt();
        this.chests = new ArrayList<JobDatabase.CourierChestData>(cSize);
        for (int i = 0; i < cSize; ++i) {
            this.chests.add(new JobDatabase.CourierChestData(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        int dSize = buf.readVarInt();
        this.destinations = new ArrayList<JobDatabase.CourierDestinationData>(dSize);
        for (int i = 0; i < dSize; ++i) {
            this.destinations.add(new JobDatabase.CourierDestinationData(buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        this.moneyPerDelivery = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int lSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.CourierLevelConfig>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.CourierLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.CourierStationData s : this.stations) {
            buf.writeUtf(s.name != null ? s.name : "");
            buf.writeUtf(s.type != null ? s.type : "");
            buf.writeUtf(s.world != null ? s.world : "");
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
        buf.writeVarInt(this.chests.size());
        for (JobDatabase.CourierChestData c : this.chests) {
            buf.writeUtf(c.name != null ? c.name : "");
            buf.writeUtf(c.world != null ? c.world : "");
            buf.writeVarInt(c.x);
            buf.writeVarInt(c.y);
            buf.writeVarInt(c.z);
        }
        buf.writeVarInt(this.destinations.size());
        for (JobDatabase.CourierDestinationData d : this.destinations) {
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
        for (EconomyConfig.CourierLevelConfig l : this.levelConfigs) {
            buf.writeVarInt(l.xpRequired);
            buf.writeVarInt(l.maxPackages);
            buf.writeVarInt(l.engineStage);
            buf.writeVarInt(l.wheelStage);
            buf.writeDouble(l.deliveryMoneyBonus);
            buf.writeUtf(l.vehicleType != null ? l.vehicleType : "vehicle:amazon");
            buf.writeUtf(l.vehicleNbt != null ? l.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openCourierAdminGui(this.stations, this.chests, this.destinations, this.moneyPerDelivery, this.xpPerDelivery, this.levelConfigs));
        ctx.get().setPacketHandled(true);
    }
}
