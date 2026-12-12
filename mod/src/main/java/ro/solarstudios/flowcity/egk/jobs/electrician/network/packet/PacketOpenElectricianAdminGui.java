package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenElectricianAdminGui {
    private final List<JobDatabase.ElectricianStationData> stations;
    private final List<JobDatabase.ElectricianDestinationData> destinations;
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final int xpPerDelivery;
    private final List<EconomyConfig.ElectricianLevelConfig> levelConfigs;

    public PacketOpenElectricianAdminGui(List<JobDatabase.ElectricianStationData> stations, List<JobDatabase.ElectricianDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.ElectricianLevelConfig> levelConfigs) {
        this.stations = stations;
        this.destinations = destinations;
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = levelConfigs;
    }

    public PacketOpenElectricianAdminGui(FriendlyByteBuf buf) {
        int stationsSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.ElectricianStationData>(stationsSize);
        for (int i = 0; i < stationsSize; ++i) {
            this.stations.add(new JobDatabase.ElectricianStationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int destinationsSize = buf.readVarInt();
        this.destinations = new ArrayList<JobDatabase.ElectricianDestinationData>(destinationsSize);
        for (int i = 0; i < destinationsSize; ++i) {
            this.destinations.add(new JobDatabase.ElectricianDestinationData(buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int levelsSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.ElectricianLevelConfig>(levelsSize);
        for (int i = 0; i < levelsSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.ElectricianLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.ElectricianStationData s : this.stations) {
            buf.writeUtf(s.name);
            buf.writeUtf(s.type);
            buf.writeUtf(s.world);
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
        buf.writeVarInt(this.destinations.size());
        for (JobDatabase.ElectricianDestinationData d : this.destinations) {
            buf.writeUtf(d.name);
            buf.writeUtf(d.world);
            buf.writeDouble(d.x);
            buf.writeDouble(d.y);
            buf.writeDouble(d.z);
            buf.writeDouble(d.radius);
        }
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeDouble(this.moneyPer10Blocks);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.ElectricianLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeVarInt(c.engineStage);
            buf.writeVarInt(c.wheelStage);
            buf.writeDouble(c.deliveryMoneyBonus);
            buf.writeUtf(c.vehicleType != null ? c.vehicleType : "vehicle:benson");
            buf.writeUtf(c.vehicleNbt != null ? c.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientAccess.openElectricianAdminGui(this.stations, this.destinations, this.moneyPerDelivery, this.moneyPer10Blocks, this.xpPerDelivery, this.levelConfigs));
        ctx.get().setPacketHandled(true);
    }
}
