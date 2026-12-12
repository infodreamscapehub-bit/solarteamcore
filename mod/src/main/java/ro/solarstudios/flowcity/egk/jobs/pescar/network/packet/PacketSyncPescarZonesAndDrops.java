package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketSyncPescarZonesAndDrops {
    private final List<JobDatabase.PescarZoneData> zones;
    private final List<JobDatabase.PescarDropData> drops;
    private final List<JobDatabase.StationData> stations;
    private final double moneyPerFish;
    private final int xpPerFish;
    private final List<EconomyConfig.PescarLevelConfig> levelConfigs;

    public PacketSyncPescarZonesAndDrops(List<JobDatabase.PescarZoneData> zones, List<JobDatabase.PescarDropData> drops, List<JobDatabase.StationData> stations, double moneyPerFish, int xpPerFish, List<EconomyConfig.PescarLevelConfig> levelConfigs) {
        this.zones = zones;
        this.drops = drops;
        this.stations = stations;
        this.moneyPerFish = moneyPerFish;
        this.xpPerFish = xpPerFish;
        this.levelConfigs = levelConfigs;
    }

    public PacketSyncPescarZonesAndDrops(FriendlyByteBuf buf) {
        this.zones = new ArrayList<JobDatabase.PescarZoneData>();
        int zoneCount = buf.readInt();
        for (int i = 0; i < zoneCount; ++i) {
            this.zones.add(new JobDatabase.PescarZoneData(buf.readUtf(64), buf.readUtf(64), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()));
        }
        this.drops = new ArrayList<JobDatabase.PescarDropData>();
        int dropCount = buf.readInt();
        for (int i = 0; i < dropCount; ++i) {
            this.drops.add(new JobDatabase.PescarDropData(buf.readUtf(64), buf.readUtf(128), buf.readInt(), buf.readInt(), buf.readInt()));
        }
        this.stations = new ArrayList<JobDatabase.StationData>();
        int stationCount = buf.readInt();
        for (int i = 0; i < stationCount; ++i) {
            this.stations.add(new JobDatabase.StationData(buf.readUtf(64), buf.readUtf(64), buf.readUtf(64), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        this.moneyPerFish = buf.readDouble();
        this.xpPerFish = buf.readInt();
        this.levelConfigs = new ArrayList<EconomyConfig.PescarLevelConfig>();
        int levelCount = buf.readInt();
        for (int i = 0; i < levelCount; ++i) {
            this.levelConfigs.add(new EconomyConfig.PescarLevelConfig(buf.readInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.zones.size());
        for (JobDatabase.PescarZoneData z : this.zones) {
            buf.writeUtf(z.name, 64);
            buf.writeUtf(z.world, 64);
            buf.writeInt(z.x1);
            buf.writeInt(z.y1);
            buf.writeInt(z.z1);
            buf.writeInt(z.x2);
            buf.writeInt(z.y2);
            buf.writeInt(z.z2);
        }
        buf.writeInt(this.drops.size());
        for (JobDatabase.PescarDropData d : this.drops) {
            buf.writeUtf(d.zoneName, 64);
            buf.writeUtf(d.itemId, 128);
            buf.writeInt(d.weight);
            buf.writeInt(d.minQty);
            buf.writeInt(d.maxQty);
        }
        buf.writeInt(this.stations.size());
        for (JobDatabase.StationData s : this.stations) {
            buf.writeUtf(s.name != null ? s.name : "", 64);
            buf.writeUtf(s.type != null ? s.type : "", 64);
            buf.writeUtf(s.world != null ? s.world : "", 64);
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
        buf.writeDouble(this.moneyPerFish);
        buf.writeInt(this.xpPerFish);
        buf.writeInt(this.levelConfigs.size());
        for (EconomyConfig.PescarLevelConfig cfg : this.levelConfigs) {
            buf.writeInt(cfg.xpRequired);
            buf.writeDouble(cfg.deliveryMoneyBonus);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openPescarDropsAdminScreen(this.zones, this.drops, this.stations, this.moneyPerFish, this.xpPerFish, this.levelConfigs)));
        ctx.setPacketHandled(true);
    }
}
