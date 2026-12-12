package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketOpenPizzaChefAdminGui {
    private final List<JobDatabase.PizzaChefStationData> stations;
    private final List<JobDatabase.PizzaChefDestinationData> destinations;
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final int xpPerDelivery;
    private final List<EconomyConfig.PizzaChefLevelConfig> levels;
    private final Map<String, Double> pizzaPrices;
    private final Map<String, Integer> pizzaLevels;
    private final Map<String, Double> ingredientPrices;
    private final Map<Integer, Double> starMultipliers;

    public PacketOpenPizzaChefAdminGui(List<JobDatabase.PizzaChefStationData> stations, List<JobDatabase.PizzaChefDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.PizzaChefLevelConfig> levels, Map<String, Double> pizzaPrices, Map<String, Integer> pizzaLevels, Map<String, Double> ingredientPrices, Map<Integer, Double> starMultipliers) {
        this.stations = stations;
        this.destinations = destinations;
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.xpPerDelivery = xpPerDelivery;
        this.levels = levels;
        this.pizzaPrices = pizzaPrices;
        this.pizzaLevels = pizzaLevels;
        this.ingredientPrices = ingredientPrices;
        this.starMultipliers = starMultipliers;
    }

    public PacketOpenPizzaChefAdminGui(FriendlyByteBuf buf) {
        int stationsCount = buf.readInt();
        if (stationsCount < 0 || stationsCount > 1000) {
            throw new IllegalArgumentException("Numar statii invalid: " + stationsCount);
        }
        this.stations = new ArrayList<JobDatabase.PizzaChefStationData>();
        for (int i = 0; i < stationsCount; ++i) {
            this.stations.add(new JobDatabase.PizzaChefStationData(buf.readUtf(256), buf.readUtf(256), buf.readUtf(256), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        int destsCount = buf.readInt();
        if (destsCount < 0 || destsCount > 1000) {
            throw new IllegalArgumentException("Numar destinatii invalid: " + destsCount);
        }
        this.destinations = new ArrayList<JobDatabase.PizzaChefDestinationData>();
        for (int i = 0; i < destsCount; ++i) {
            this.destinations.add(new JobDatabase.PizzaChefDestinationData(buf.readUtf(256), buf.readUtf(256), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.xpPerDelivery = buf.readInt();
        int levelsCount = buf.readInt();
        if (levelsCount < 0 || levelsCount > 100) {
            throw new IllegalArgumentException("Numar nivele invalid: " + levelsCount);
        }
        this.levels = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
        for (int i = 0; i < levelsCount; ++i) {
            this.levels.add(new EconomyConfig.PizzaChefLevelConfig(buf.readInt(), buf.readDouble()));
        }
        int pCount = buf.readInt();
        if (pCount < 0 || pCount > 200) {
            throw new IllegalArgumentException("Numar preturi pizza invalid: " + pCount);
        }
        this.pizzaPrices = new HashMap<String, Double>();
        for (int i = 0; i < pCount; ++i) {
            this.pizzaPrices.put(buf.readUtf(256), buf.readDouble());
        }
        int pLCount = buf.readInt();
        if (pLCount < 0 || pLCount > 200) {
            throw new IllegalArgumentException("Numar nivele pizza invalid: " + pLCount);
        }
        this.pizzaLevels = new HashMap<String, Integer>();
        for (int i = 0; i < pLCount; ++i) {
            this.pizzaLevels.put(buf.readUtf(256), buf.readInt());
        }
        int iCount = buf.readInt();
        if (iCount < 0 || iCount > 200) {
            throw new IllegalArgumentException("Numar preturi ingrediente invalid: " + iCount);
        }
        this.ingredientPrices = new HashMap<String, Double>();
        for (int i = 0; i < iCount; ++i) {
            this.ingredientPrices.put(buf.readUtf(256), buf.readDouble());
        }
        int sCount = buf.readInt();
        if (sCount < 0 || sCount > 20) {
            throw new IllegalArgumentException("Numar multiplicatori stele invalid: " + sCount);
        }
        this.starMultipliers = new HashMap<Integer, Double>();
        for (int i = 0; i < sCount; ++i) {
            this.starMultipliers.put(buf.readInt(), buf.readDouble());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.stations.size());
        for (JobDatabase.PizzaChefStationData pizzaChefStationData : this.stations) {
            buf.writeUtf(pizzaChefStationData.name, 256);
            buf.writeUtf(pizzaChefStationData.type, 256);
            buf.writeUtf(pizzaChefStationData.world, 256);
            buf.writeDouble(pizzaChefStationData.x);
            buf.writeDouble(pizzaChefStationData.y);
            buf.writeDouble(pizzaChefStationData.z);
            buf.writeFloat(pizzaChefStationData.yaw);
        }
        buf.writeInt(this.destinations.size());
        for (JobDatabase.PizzaChefDestinationData pizzaChefDestinationData : this.destinations) {
            buf.writeUtf(pizzaChefDestinationData.name, 256);
            buf.writeUtf(pizzaChefDestinationData.world, 256);
            buf.writeDouble(pizzaChefDestinationData.x);
            buf.writeDouble(pizzaChefDestinationData.y);
            buf.writeDouble(pizzaChefDestinationData.z);
            buf.writeDouble(pizzaChefDestinationData.radius);
        }
        buf.writeDouble(this.moneyPerDelivery);
        buf.writeDouble(this.moneyPer10Blocks);
        buf.writeInt(this.xpPerDelivery);
        buf.writeInt(this.levels.size());
        for (EconomyConfig.PizzaChefLevelConfig pizzaChefLevelConfig : this.levels) {
            buf.writeInt(pizzaChefLevelConfig.xpRequired);
            buf.writeDouble(pizzaChefLevelConfig.deliveryMoneyBonus);
        }
        buf.writeInt(this.pizzaPrices.size());
        for (Map.Entry entry : this.pizzaPrices.entrySet()) {
            buf.writeUtf((String)entry.getKey(), 256);
            buf.writeDouble(((Double)entry.getValue()).doubleValue());
        }
        buf.writeInt(this.pizzaLevels.size());
        for (Map.Entry entry : this.pizzaLevels.entrySet()) {
            buf.writeUtf((String)entry.getKey(), 256);
            buf.writeInt(((Integer)entry.getValue()).intValue());
        }
        buf.writeInt(this.ingredientPrices.size());
        for (Map.Entry entry : this.ingredientPrices.entrySet()) {
            buf.writeUtf((String)entry.getKey(), 256);
            buf.writeDouble(((Double)entry.getValue()).doubleValue());
        }
        buf.writeInt(this.starMultipliers.size());
        for (Map.Entry entry : this.starMultipliers.entrySet()) {
            buf.writeInt(((Integer)entry.getKey()).intValue());
            buf.writeDouble(((Double)entry.getValue()).doubleValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPizzaChefAdminGui(this.stations, this.destinations, this.moneyPerDelivery, this.moneyPer10Blocks, this.xpPerDelivery, this.levels, this.pizzaPrices, this.pizzaLevels, this.ingredientPrices, this.starMultipliers));
        ctx.get().setPacketHandled(true);
    }
}
