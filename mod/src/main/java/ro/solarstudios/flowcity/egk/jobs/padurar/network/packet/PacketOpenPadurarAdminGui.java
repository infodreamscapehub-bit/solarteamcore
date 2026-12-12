package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenPadurarAdminGui {
    private final List<JobDatabase.PadurarZoneData> zones;
    private final List<JobDatabase.StationData> stations;
    private final List<String> allowedWoodTypes;
    private final double moneyPerLog;
    private final int xpPerLog;
    private final List<EconomyConfig.PadurarLevelConfig> levelConfigs;

    public PacketOpenPadurarAdminGui(List<JobDatabase.PadurarZoneData> zones, List<JobDatabase.StationData> stations, List<String> allowedWoodTypes, double moneyPerLog, int xpPerLog, List<EconomyConfig.PadurarLevelConfig> levelConfigs) {
        this.zones = zones;
        this.stations = stations;
        this.allowedWoodTypes = allowedWoodTypes;
        this.moneyPerLog = moneyPerLog;
        this.xpPerLog = xpPerLog;
        this.levelConfigs = levelConfigs;
    }

    public PacketOpenPadurarAdminGui(FriendlyByteBuf buf) {
        int zSize = buf.readVarInt();
        this.zones = new ArrayList<JobDatabase.PadurarZoneData>(zSize);
        for (int i = 0; i < zSize; ++i) {
            this.zones.add(new JobDatabase.PadurarZoneData(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        int sSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.StationData>(sSize);
        for (int i = 0; i < sSize; ++i) {
            this.stations.add(new JobDatabase.StationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int wSize = buf.readVarInt();
        this.allowedWoodTypes = new ArrayList<String>(wSize);
        for (int i = 0; i < wSize; ++i) {
            this.allowedWoodTypes.add(buf.readUtf());
        }
        this.moneyPerLog = buf.readDouble();
        this.xpPerLog = buf.readVarInt();
        int lSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.PadurarLevelConfig>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.PadurarLevelConfig(buf.readVarInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zones.size());
        for (JobDatabase.PadurarZoneData z : this.zones) {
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
        buf.writeVarInt(this.allowedWoodTypes != null ? this.allowedWoodTypes.size() : 0);
        if (this.allowedWoodTypes != null) {
            for (String w : this.allowedWoodTypes) {
                buf.writeUtf(w != null ? w : "");
            }
        }
        buf.writeDouble(this.moneyPerLog);
        buf.writeVarInt(this.xpPerLog);
        buf.writeVarInt(this.levelConfigs != null ? this.levelConfigs.size() : 0);
        if (this.levelConfigs != null) {
            for (EconomyConfig.PadurarLevelConfig l : this.levelConfigs) {
                buf.writeVarInt(l.xpRequired);
                buf.writeDouble(l.logMoneyBonus);
            }
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPadurarAdminScreen(this.zones, this.stations, this.allowedWoodTypes, this.moneyPerLog, this.xpPerLog, this.levelConfigs));
        ctx.get().setPacketHandled(true);
    }
}
