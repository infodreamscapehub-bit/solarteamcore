package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketSavePizzaChefAdminSettings {
    private final double moneyPerDelivery;
    private final double moneyPer10Blocks;
    private final int xpPerDelivery;
    private final List<EconomyConfig.PizzaChefLevelConfig> levels;
    private final Map<String, Double> pizzaPrices;
    private final Map<String, Integer> pizzaLevels;
    private final Map<String, Double> ingredientPrices;
    private final Map<Integer, Double> starMultipliers;

    public PacketSavePizzaChefAdminSettings(double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.PizzaChefLevelConfig> levels, Map<String, Double> pizzaPrices, Map<String, Integer> pizzaLevels, Map<String, Double> ingredientPrices, Map<Integer, Double> starMultipliers) {
        this.moneyPerDelivery = moneyPerDelivery;
        this.moneyPer10Blocks = moneyPer10Blocks;
        this.xpPerDelivery = xpPerDelivery;
        this.levels = levels;
        this.pizzaPrices = pizzaPrices;
        this.pizzaLevels = pizzaLevels;
        this.ingredientPrices = ingredientPrices;
        this.starMultipliers = starMultipliers;
    }

    public PacketSavePizzaChefAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerDelivery = buf.readDouble();
        this.moneyPer10Blocks = buf.readDouble();
        this.xpPerDelivery = buf.readInt();
        int count = buf.readInt();
        if (count < 0 || count > 100) {
            throw new IllegalArgumentException("Numar de nivele invalid: " + count);
        }
        this.levels = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
        for (int i = 0; i < count; ++i) {
            this.levels.add(new EconomyConfig.PizzaChefLevelConfig(buf.readInt(), buf.readDouble()));
        }
        int pCount = buf.readInt();
        if (pCount < 0 || pCount > 200) {
            throw new IllegalArgumentException("Numar de preturi pizza invalid: " + pCount);
        }
        this.pizzaPrices = new HashMap<String, Double>();
        for (int i = 0; i < pCount; ++i) {
            this.pizzaPrices.put(buf.readUtf(256), buf.readDouble());
        }
        int pLCount = buf.readInt();
        if (pLCount < 0 || pLCount > 200) {
            throw new IllegalArgumentException("Numar de nivele pizza invalid: " + pLCount);
        }
        this.pizzaLevels = new HashMap<String, Integer>();
        for (int i = 0; i < pLCount; ++i) {
            this.pizzaLevels.put(buf.readUtf(256), buf.readInt());
        }
        int iCount = buf.readInt();
        if (iCount < 0 || iCount > 200) {
            throw new IllegalArgumentException("Numar de preturi ingrediente invalid: " + iCount);
        }
        this.ingredientPrices = new HashMap<String, Double>();
        for (int i = 0; i < iCount; ++i) {
            this.ingredientPrices.put(buf.readUtf(256), buf.readDouble());
        }
        int sCount = buf.readInt();
        if (sCount < 0 || sCount > 20) {
            throw new IllegalArgumentException("Numar de multiplicatori stele invalid: " + sCount);
        }
        this.starMultipliers = new HashMap<Integer, Double>();
        for (int i = 0; i < sCount; ++i) {
            this.starMultipliers.put(buf.readInt(), buf.readDouble());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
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
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null || !player.hasPermissions(2)) {
                return;
            }
            if (Double.isNaN(this.moneyPerDelivery) || Double.isInfinite(this.moneyPerDelivery) || this.moneyPerDelivery < 0.0 || this.moneyPerDelivery > 10000.0) {
                return;
            }
            if (Double.isNaN(this.moneyPer10Blocks) || Double.isInfinite(this.moneyPer10Blocks) || this.moneyPer10Blocks < 0.0 || this.moneyPer10Blocks > 1000.0) {
                return;
            }
            if (this.xpPerDelivery < 0 || this.xpPerDelivery > 100000) {
                return;
            }
            for (EconomyConfig.PizzaChefLevelConfig pizzaChefLevelConfig : this.levels) {
                if (pizzaChefLevelConfig.xpRequired >= 0 && pizzaChefLevelConfig.xpRequired <= 1000000 && !Double.isNaN(pizzaChefLevelConfig.deliveryMoneyBonus) && !Double.isInfinite(pizzaChefLevelConfig.deliveryMoneyBonus) && !(pizzaChefLevelConfig.deliveryMoneyBonus < 0.0) && !(pizzaChefLevelConfig.deliveryMoneyBonus > 10000.0)) continue;
                return;
            }
            for (Map.Entry entry : this.pizzaPrices.entrySet()) {
                double val = (Double)entry.getValue();
                if (!Double.isNaN(val) && !Double.isInfinite(val) && !(val < 0.0) && !(val > 10000.0) && entry.getKey() != null && ((String)entry.getKey()).length() <= 64) continue;
                return;
            }
            for (Map.Entry entry : this.pizzaLevels.entrySet()) {
                int val = (Integer)entry.getValue();
                if (val >= 0 && val <= 100 && entry.getKey() != null && ((String)entry.getKey()).length() <= 64) continue;
                return;
            }
            for (Map.Entry entry : this.ingredientPrices.entrySet()) {
                double val = (Double)entry.getValue();
                if (!Double.isNaN(val) && !Double.isInfinite(val) && !(val < 0.0) && !(val > 10000.0) && entry.getKey() != null && ((String)entry.getKey()).length() <= 64) continue;
                return;
            }
            for (Map.Entry entry : this.starMultipliers.entrySet()) {
                double val = (Double)entry.getValue();
                if (!Double.isNaN(val) && !Double.isInfinite(val) && !(val < 0.0) && !(val > 100.0) && (Integer)entry.getKey() >= 0 && (Integer)entry.getKey() <= 10) continue;
                return;
            }
            EconomyConfig.setPizzaChefMoneyPerDelivery(this.moneyPerDelivery);
            EconomyConfig.setPizzaChefMoneyPer10Blocks(this.moneyPer10Blocks);
            EconomyConfig.setPizzaChefXpPerDelivery(this.xpPerDelivery);
            for (int i = 0; i < this.levels.size(); ++i) {
                EconomyConfig.PizzaChefLevelConfig pizzaChefLevelConfig = this.levels.get(i);
                EconomyConfig.setPizzaChefLevelConfig(i + 1, pizzaChefLevelConfig.xpRequired, pizzaChefLevelConfig.deliveryMoneyBonus);
            }
            EconomyConfig.setPizzaChefPizzaPrices(this.pizzaPrices);
            EconomyConfig.setPizzaChefPizzaLevels(this.pizzaLevels);
            EconomyConfig.setPizzaChefIngredientPrices(this.ingredientPrices);
            EconomyConfig.setPizzaChefStarMultipliers(this.starMultipliers);
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile PizzaChef au fost salvate!", false), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
