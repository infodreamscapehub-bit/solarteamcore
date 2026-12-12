package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenMinerAdminGui {
    private final List<JobDatabase.MinerZoneData> zones;
    private final List<JobDatabase.StationData> stations;
    private final List<String> allowedOreTypes;
    private final double moneyPerOre;
    private final int xpPerOre;
    private final List<EconomyConfig.MinerLevelConfig> levelConfigs;

    public PacketOpenMinerAdminGui(List<JobDatabase.MinerZoneData> zones, List<JobDatabase.StationData> stations, List<String> allowedOreTypes, double moneyPerOre, int xpPerOre, List<EconomyConfig.MinerLevelConfig> levelConfigs) {
        this.zones = zones;
        this.stations = stations;
        this.allowedOreTypes = allowedOreTypes;
        this.moneyPerOre = moneyPerOre;
        this.xpPerOre = xpPerOre;
        this.levelConfigs = levelConfigs;
    }

    public PacketOpenMinerAdminGui(FriendlyByteBuf buf) {
        int zSize = buf.readVarInt();
        this.zones = new ArrayList<JobDatabase.MinerZoneData>(zSize);
        for (int i = 0; i < zSize; ++i) {
            this.zones.add(new JobDatabase.MinerZoneData(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        int sSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.StationData>(sSize);
        for (int i = 0; i < sSize; ++i) {
            this.stations.add(new JobDatabase.StationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int wSize = buf.readVarInt();
        this.allowedOreTypes = new ArrayList<String>(wSize);
        for (int i = 0; i < wSize; ++i) {
            this.allowedOreTypes.add(buf.readUtf());
        }
        this.moneyPerOre = buf.readDouble();
        this.xpPerOre = buf.readVarInt();
        int lSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.MinerLevelConfig>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.MinerLevelConfig(buf.readVarInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zones.size());
        for (JobDatabase.MinerZoneData z : this.zones) {
            buf.writeUtf(z.name != null ? z.name : "");
            buf.writeUtf(z.world != null ? z.world : "");
            buf.writeVarInt(z.x1);
            buf.writeVarInt(z.y1);
            buf.writeVarInt(z.z1);
            buf.writeVarInt(z.x2);
            buf.writeVarInt(z.y2);
            buf.writeVarInt(z.z2);
        }
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.StationData s : this.stations) {
            buf.writeUtf(s.name != null ? s.name : "");
            buf.writeUtf(s.type != null ? s.type : "");
            buf.writeUtf(s.world != null ? s.world : "");
            buf.writeDouble(s.x);
            buf.writeDouble(s.y);
            buf.writeDouble(s.z);
            buf.writeFloat(s.yaw);
        }
        buf.writeVarInt(this.allowedOreTypes != null ? this.allowedOreTypes.size() : 0);
        if (this.allowedOreTypes != null) {
            for (String w : this.allowedOreTypes) {
                buf.writeUtf(w != null ? w : "");
            }
        }
        buf.writeDouble(this.moneyPerOre);
        buf.writeVarInt(this.xpPerOre);
        buf.writeVarInt(this.levelConfigs != null ? this.levelConfigs.size() : 0);
        if (this.levelConfigs != null) {
            for (EconomyConfig.MinerLevelConfig l : this.levelConfigs) {
                buf.writeVarInt(l.xpRequired);
                buf.writeDouble(l.oreMoneyBonus);
            }
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openMinerAdminScreen(this.zones, this.stations, this.allowedOreTypes, this.moneyPerOre, this.xpPerOre, this.levelConfigs));
        ctx.get().setPacketHandled(true);
    }
}
