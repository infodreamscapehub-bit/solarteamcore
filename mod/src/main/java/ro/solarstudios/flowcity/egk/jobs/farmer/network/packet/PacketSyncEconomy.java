package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketSyncEconomy {
    private final double plantingPrice;
    private final double fertilizingPrice;
    private final Map<String, Double> prices;
    private final int plantingXp;
    private final int fertilizingXp;
    private final int plantingXpUnit;
    private final int fertilizingXpUnit;
    private final Map<String, Integer> xpValues;
    private final List<EconomyConfig.FarmerLevelConfig> farmerLevels;
    private final Map<String, Integer> cropUnits;
    private final Map<String, Integer> xpUnits;

    public PacketSyncEconomy(double plantingPrice, double fertilizingPrice, Map<String, Double> prices, int plantingXp, int fertilizingXp, int plantingXpUnit, int fertilizingXpUnit, Map<String, Integer> xpValues, List<EconomyConfig.FarmerLevelConfig> farmerLevels, Map<String, Integer> cropUnits, Map<String, Integer> xpUnits) {
        this.plantingPrice = plantingPrice;
        this.fertilizingPrice = fertilizingPrice;
        this.prices = prices;
        this.plantingXp = plantingXp;
        this.fertilizingXp = fertilizingXp;
        this.plantingXpUnit = plantingXpUnit;
        this.fertilizingXpUnit = fertilizingXpUnit;
        this.xpValues = xpValues;
        this.farmerLevels = farmerLevels != null ? farmerLevels : new ArrayList();
        this.cropUnits = cropUnits != null ? cropUnits : new HashMap();
        this.xpUnits = xpUnits != null ? xpUnits : new HashMap();
    }

    public PacketSyncEconomy(FriendlyByteBuf buf) {
        this.plantingPrice = buf.readDouble();
        this.fertilizingPrice = buf.readDouble();
        this.prices = new HashMap<String, Double>();
        int size = buf.readVarInt();
        for (int i = 0; i < size; ++i) {
            String key = buf.readUtf();
            double val = buf.readDouble();
            this.prices.put(key, val);
        }
        this.plantingXp = buf.readVarInt();
        this.fertilizingXp = buf.readVarInt();
        this.plantingXpUnit = buf.readVarInt();
        this.fertilizingXpUnit = buf.readVarInt();
        this.xpValues = new HashMap<String, Integer>();
        int xpSize = buf.readVarInt();
        for (int i = 0; i < xpSize; ++i) {
            String key = buf.readUtf();
            int val = buf.readVarInt();
            this.xpValues.put(key, val);
        }
        int levelSize = buf.readVarInt();
        this.farmerLevels = new ArrayList<EconomyConfig.FarmerLevelConfig>(levelSize);
        for (int i = 0; i < levelSize; ++i) {
            int xpRequired = buf.readVarInt();
            int engineStage = buf.readVarInt();
            int wheelStage = buf.readVarInt();
            String vehicleType = buf.readUtf();
            String vehicleNbt = buf.readUtf();
            this.farmerLevels.add(new EconomyConfig.FarmerLevelConfig(xpRequired, engineStage, wheelStage, vehicleType, vehicleNbt));
        }
        this.cropUnits = new HashMap<String, Integer>();
        int unitSize = buf.readVarInt();
        for (int i = 0; i < unitSize; ++i) {
            String key = buf.readUtf();
            int val = buf.readVarInt();
            this.cropUnits.put(key, val);
        }
        this.xpUnits = new HashMap<String, Integer>();
        int xpUnitSize = buf.readVarInt();
        for (int i = 0; i < xpUnitSize; ++i) {
            String key = buf.readUtf();
            int val = buf.readVarInt();
            this.xpUnits.put(key, val);
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.plantingPrice);
        buf.writeDouble(this.fertilizingPrice);
        buf.writeVarInt(this.prices.size());
        for (Map.Entry<String, Double> entry : this.prices.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeDouble(entry.getValue().doubleValue());
        }
        buf.writeVarInt(this.plantingXp);
        buf.writeVarInt(this.fertilizingXp);
        buf.writeVarInt(this.plantingXpUnit);
        buf.writeVarInt(this.fertilizingXpUnit);
        buf.writeVarInt(this.xpValues.size());
        for (Map.Entry<String, Integer> entry : this.xpValues.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeVarInt(((Integer)entry.getValue()).intValue());
        }
        buf.writeVarInt(this.farmerLevels.size());
        for (EconomyConfig.FarmerLevelConfig farmerLevelConfig : this.farmerLevels) {
            buf.writeVarInt(farmerLevelConfig.xpRequired);
            buf.writeVarInt(farmerLevelConfig.engineStage);
            buf.writeVarInt(farmerLevelConfig.wheelStage);
            buf.writeUtf(farmerLevelConfig.vehicleType != null ? farmerLevelConfig.vehicleType : "vehicle:tractor");
            buf.writeUtf(farmerLevelConfig.vehicleNbt != null ? farmerLevelConfig.vehicleNbt : "");
        }
        buf.writeVarInt(this.cropUnits.size());
        for (Map.Entry entry : this.cropUnits.entrySet()) {
            buf.writeUtf((String)entry.getKey());
            buf.writeVarInt(((Integer)entry.getValue()).intValue());
        }
        buf.writeVarInt(this.xpUnits.size());
        for (Map.Entry entry : this.xpUnits.entrySet()) {
            buf.writeUtf((String)entry.getKey());
            buf.writeVarInt(((Integer)entry.getValue()).intValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.plantingPrice = this.plantingPrice;
            ClientAccess.fertilizingPrice = this.fertilizingPrice;
            ClientAccess.prices.clear();
            ClientAccess.prices.putAll(this.prices);
            ClientAccess.plantingXp = this.plantingXp;
            ClientAccess.fertilizingXp = this.fertilizingXp;
            ClientAccess.xpValues.clear();
            ClientAccess.xpValues.putAll(this.xpValues);
            EconomyConfig.setFarmerLevelConfigs(this.farmerLevels);
            EconomyConfig.setCropUnits(this.cropUnits);
            EconomyConfig.setXpUnits(this.xpUnits);
            EconomyConfig.setPlantingXpUnit(this.plantingXpUnit);
            EconomyConfig.setFertilizingXpUnit(this.fertilizingXpUnit);
        });
        ctx.get().setPacketHandled(true);
    }
}
