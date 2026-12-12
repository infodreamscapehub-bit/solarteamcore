package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenFarmerAdminGui {
    private final List<JobDatabase.StationData> stations;
    private final List<JobDatabase.FarmerLandData> lands;
    private final List<JobDatabase.SafetyZoneData> safetyZones;
    private final double plantingPrice;
    private final double fertilizingPrice;
    private final int plantingXp;
    private final int fertilizingXp;
    private final int plantingXpUnit;
    private final int fertilizingXpUnit;
    private final double safetyDistance;
    private final List<EconomyConfig.FarmerLevelConfig> levelConfigs;
    private final double priceWheat;
    private final double pricePotato;
    private final double priceCarrot;
    private final double priceSeeds;
    private final int unitWheat;
    private final int unitPotato;
    private final int unitCarrot;
    private final int unitSeeds;
    private final int xpWheat;
    private final int xpPotato;
    private final int xpCarrot;
    private final int xpSeeds;
    private final int xpUnitWheat;
    private final int xpUnitPotato;
    private final int xpUnitCarrot;
    private final int xpUnitSeeds;

    public PacketOpenFarmerAdminGui(List<JobDatabase.StationData> stations, List<JobDatabase.FarmerLandData> lands, List<JobDatabase.SafetyZoneData> safetyZones, double plantingPrice, double fertilizingPrice, int plantingXp, int fertilizingXp, int plantingXpUnit, int fertilizingXpUnit, double safetyDistance, List<EconomyConfig.FarmerLevelConfig> levelConfigs, double priceWheat, double pricePotato, double priceCarrot, double priceSeeds, int unitWheat, int unitPotato, int unitCarrot, int unitSeeds, int xpWheat, int xpPotato, int xpCarrot, int xpSeeds, int xpUnitWheat, int xpUnitPotato, int xpUnitCarrot, int xpUnitSeeds) {
        this.stations = stations;
        this.lands = lands;
        this.safetyZones = safetyZones;
        this.plantingPrice = plantingPrice;
        this.fertilizingPrice = fertilizingPrice;
        this.plantingXp = plantingXp;
        this.fertilizingXp = fertilizingXp;
        this.plantingXpUnit = plantingXpUnit;
        this.fertilizingXpUnit = fertilizingXpUnit;
        this.safetyDistance = safetyDistance;
        this.levelConfigs = levelConfigs;
        this.priceWheat = priceWheat;
        this.pricePotato = pricePotato;
        this.priceCarrot = priceCarrot;
        this.priceSeeds = priceSeeds;
        this.unitWheat = unitWheat;
        this.unitPotato = unitPotato;
        this.unitCarrot = unitCarrot;
        this.unitSeeds = unitSeeds;
        this.xpWheat = xpWheat;
        this.xpPotato = xpPotato;
        this.xpCarrot = xpCarrot;
        this.xpSeeds = xpSeeds;
        this.xpUnitWheat = xpUnitWheat;
        this.xpUnitPotato = xpUnitPotato;
        this.xpUnitCarrot = xpUnitCarrot;
        this.xpUnitSeeds = xpUnitSeeds;
    }

    public PacketOpenFarmerAdminGui(FriendlyByteBuf buf) {
        int sSize = buf.readVarInt();
        this.stations = new ArrayList<JobDatabase.StationData>(sSize);
        for (int i = 0; i < sSize; ++i) {
            this.stations.add(new JobDatabase.StationData(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int lSize = buf.readVarInt();
        this.lands = new ArrayList<JobDatabase.FarmerLandData>(lSize);
        for (int i = 0; i < lSize; ++i) {
            this.lands.add(new JobDatabase.FarmerLandData(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        int szSize = buf.readVarInt();
        this.safetyZones = new ArrayList<JobDatabase.SafetyZoneData>(szSize);
        for (int i = 0; i < szSize; ++i) {
            this.safetyZones.add(new JobDatabase.SafetyZoneData(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        this.plantingPrice = buf.readDouble();
        this.fertilizingPrice = buf.readDouble();
        this.plantingXp = buf.readVarInt();
        this.fertilizingXp = buf.readVarInt();
        this.plantingXpUnit = buf.readVarInt();
        this.fertilizingXpUnit = buf.readVarInt();
        this.safetyDistance = buf.readDouble();
        int lvlSize = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.FarmerLevelConfig>(lvlSize);
        for (int i = 0; i < lvlSize; ++i) {
            this.levelConfigs.add(new EconomyConfig.FarmerLevelConfig(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readUtf()));
        }
        this.priceWheat = buf.readDouble();
        this.pricePotato = buf.readDouble();
        this.priceCarrot = buf.readDouble();
        this.priceSeeds = buf.readDouble();
        this.unitWheat = buf.readVarInt();
        this.unitPotato = buf.readVarInt();
        this.unitCarrot = buf.readVarInt();
        this.unitSeeds = buf.readVarInt();
        this.xpWheat = buf.readVarInt();
        this.xpPotato = buf.readVarInt();
        this.xpCarrot = buf.readVarInt();
        this.xpSeeds = buf.readVarInt();
        this.xpUnitWheat = buf.readVarInt();
        this.xpUnitPotato = buf.readVarInt();
        this.xpUnitCarrot = buf.readVarInt();
        this.xpUnitSeeds = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stations.size());
        for (JobDatabase.StationData stationData : this.stations) {
            buf.writeUtf(stationData.name != null ? stationData.name : "");
            buf.writeUtf(stationData.type != null ? stationData.type : "");
            buf.writeUtf(stationData.world != null ? stationData.world : "");
            buf.writeDouble(stationData.x);
            buf.writeDouble(stationData.y);
            buf.writeDouble(stationData.z);
            buf.writeFloat(stationData.yaw);
        }
        buf.writeVarInt(this.lands.size());
        for (JobDatabase.FarmerLandData farmerLandData : this.lands) {
            buf.writeUtf(farmerLandData.name != null ? farmerLandData.name : "");
            buf.writeUtf(farmerLandData.world != null ? farmerLandData.world : "");
            buf.writeVarInt(farmerLandData.x1);
            buf.writeVarInt(farmerLandData.y1);
            buf.writeVarInt(farmerLandData.z1);
            buf.writeVarInt(farmerLandData.x2);
            buf.writeVarInt(farmerLandData.y2);
            buf.writeVarInt(farmerLandData.z2);
        }
        buf.writeVarInt(this.safetyZones.size());
        for (JobDatabase.SafetyZoneData safetyZoneData : this.safetyZones) {
            buf.writeUtf(safetyZoneData.name != null ? safetyZoneData.name : "");
            buf.writeUtf(safetyZoneData.world != null ? safetyZoneData.world : "");
            buf.writeVarInt(safetyZoneData.x1);
            buf.writeVarInt(safetyZoneData.y1);
            buf.writeVarInt(safetyZoneData.z1);
            buf.writeVarInt(safetyZoneData.x2);
            buf.writeVarInt(safetyZoneData.y2);
            buf.writeVarInt(safetyZoneData.z2);
        }
        buf.writeDouble(this.plantingPrice);
        buf.writeDouble(this.fertilizingPrice);
        buf.writeVarInt(this.plantingXp);
        buf.writeVarInt(this.fertilizingXp);
        buf.writeVarInt(this.plantingXpUnit);
        buf.writeVarInt(this.fertilizingXpUnit);
        buf.writeDouble(this.safetyDistance);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.FarmerLevelConfig farmerLevelConfig : this.levelConfigs) {
            buf.writeVarInt(farmerLevelConfig.xpRequired);
            buf.writeVarInt(farmerLevelConfig.engineStage);
            buf.writeVarInt(farmerLevelConfig.wheelStage);
            buf.writeUtf(farmerLevelConfig.vehicleType != null ? farmerLevelConfig.vehicleType : "vehicle:tractor");
            buf.writeUtf(farmerLevelConfig.vehicleNbt != null ? farmerLevelConfig.vehicleNbt : "");
        }
        buf.writeDouble(this.priceWheat);
        buf.writeDouble(this.pricePotato);
        buf.writeDouble(this.priceCarrot);
        buf.writeDouble(this.priceSeeds);
        buf.writeVarInt(this.unitWheat);
        buf.writeVarInt(this.unitPotato);
        buf.writeVarInt(this.unitCarrot);
        buf.writeVarInt(this.unitSeeds);
        buf.writeVarInt(this.xpWheat);
        buf.writeVarInt(this.xpPotato);
        buf.writeVarInt(this.xpCarrot);
        buf.writeVarInt(this.xpSeeds);
        buf.writeVarInt(this.xpUnitWheat);
        buf.writeVarInt(this.xpUnitPotato);
        buf.writeVarInt(this.xpUnitCarrot);
        buf.writeVarInt(this.xpUnitSeeds);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openFarmerAdminGui(this.stations, this.lands, this.safetyZones, this.plantingPrice, this.fertilizingPrice, this.plantingXp, this.fertilizingXp, this.plantingXpUnit, this.fertilizingXpUnit, this.safetyDistance, this.levelConfigs, this.priceWheat, this.pricePotato, this.priceCarrot, this.priceSeeds, this.unitWheat, this.unitPotato, this.unitCarrot, this.unitSeeds, this.xpWheat, this.xpPotato, this.xpCarrot, this.xpSeeds, this.xpUnitWheat, this.xpUnitPotato, this.xpUnitCarrot, this.xpUnitSeeds));
        ctx.get().setPacketHandled(true);
    }
}
