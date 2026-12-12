package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public final class PacketOpenGunoierAdminGui {
    private static final int MAX_ENTRIES = 512;
    private static final int MAX_TEXT_LENGTH = 128;
    private final List<JobDatabase.GunoierStationData> stations;
    private final List<JobDatabase.GunoierDestinationData> destinations;
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final double dumpsiteRadius;
    private final int xpPerDelivery;
    private final List<EconomyConfig.GunoierLevelConfig> levelConfigs;

    public PacketOpenGunoierAdminGui(List<JobDatabase.GunoierStationData> stations, List<JobDatabase.GunoierDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, double dumpsiteRadius, int xpPerDelivery, List<EconomyConfig.GunoierLevelConfig> levelConfigs) {
        this.stations = new ArrayList<JobDatabase.GunoierStationData>(stations);
        this.destinations = new ArrayList<JobDatabase.GunoierDestinationData>(destinations);
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.dumpsiteRadius = dumpsiteRadius;
        this.xpPerDelivery = xpPerDelivery;
        this.levelConfigs = new ArrayList<EconomyConfig.GunoierLevelConfig>(levelConfigs);
    }

    public PacketOpenGunoierAdminGui(FriendlyByteBuf buf) {
        int stationCount = PacketOpenGunoierAdminGui.readBoundedCount(buf);
        this.stations = new ArrayList<JobDatabase.GunoierStationData>(stationCount);
        for (int index = 0; index < stationCount; ++index) {
            this.stations.add(new JobDatabase.GunoierStationData(buf.readUtf(128), buf.readUtf(128), buf.readUtf(128), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int destinationCount = PacketOpenGunoierAdminGui.readBoundedCount(buf);
        this.destinations = new ArrayList<JobDatabase.GunoierDestinationData>(destinationCount);
        for (int index = 0; index < destinationCount; ++index) {
            this.destinations.add(new JobDatabase.GunoierDestinationData(buf.readUtf(128), buf.readUtf(128), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.dumpsiteRadius = buf.readDouble();
        this.xpPerDelivery = buf.readVarInt();
        int lSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.GunoierLevelConfig>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.GunoierLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readUtf(), buf.readUtf()));
        }
        if (buf.isReadable()) {
            throw new IllegalArgumentException("Unexpected trailing Gunoier admin packet data");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        PacketOpenGunoierAdminGui.writeBoundedCount(buf, this.stations.size());
        for (JobDatabase.GunoierStationData station : this.stations) {
            buf.writeUtf(PacketOpenGunoierAdminGui.limitText(station.name), 128);
            buf.writeUtf(PacketOpenGunoierAdminGui.limitText(station.type), 128);
            buf.writeUtf(PacketOpenGunoierAdminGui.limitText(station.world), 128);
            buf.writeDouble(station.x);
            buf.writeDouble(station.y);
            buf.writeDouble(station.z);
            buf.writeFloat(station.yaw);
        }
        PacketOpenGunoierAdminGui.writeBoundedCount(buf, this.destinations.size());
        for (JobDatabase.GunoierDestinationData destination : this.destinations) {
            buf.writeUtf(PacketOpenGunoierAdminGui.limitText(destination.name), 128);
            buf.writeUtf(PacketOpenGunoierAdminGui.limitText(destination.world), 128);
            buf.writeDouble(destination.x);
            buf.writeDouble(destination.y);
            buf.writeDouble(destination.z);
            buf.writeDouble(destination.radius);
        }
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeDouble(this.moneyPer10Blocks);
        buf.writeDouble(this.dumpsiteRadius);
        buf.writeVarInt(this.xpPerDelivery);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.GunoierLevelConfig l : this.levelConfigs) {
            buf.writeVarInt(l.xpRequired);
            buf.writeVarInt(l.maxBags);
            buf.writeVarInt(l.engineStage);
            buf.writeVarInt(l.wheelStage);
            buf.writeDouble(l.deliveryMoneyBonus);
            buf.writeUtf(l.vehicleType != null ? l.vehicleType : "vehicle:garbage");
            buf.writeUtf(l.vehicleNbt != null ? l.vehicleNbt : "");
        }
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isServer()) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> ClientAccess.openGunoierAdminGui(this.stations, this.destinations, this.moneyPerDelivery, this.moneyPer10Blocks, this.dumpsiteRadius, this.xpPerDelivery, this.levelConfigs));
        context.setPacketHandled(true);
    }

    private static int readBoundedCount(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > 512) {
            throw new IllegalArgumentException("Invalid Gunoier admin entry count: " + count);
        }
        return count;
    }

    private static void writeBoundedCount(FriendlyByteBuf buf, int count) {
        if (count < 0 || count > 512) {
            throw new IllegalArgumentException("Too many Gunoier admin entries: " + count);
        }
        buf.writeVarInt(count);
    }

    private static String limitText(String value) {
        String safeValue = value == null ? "" : value;
        return safeValue.length() <= 128 ? safeValue : safeValue.substring(0, 128);
    }
}
