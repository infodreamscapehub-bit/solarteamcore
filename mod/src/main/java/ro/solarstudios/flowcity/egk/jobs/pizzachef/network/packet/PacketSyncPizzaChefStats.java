package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncPizzaChefStats {
    private final int level;
    private final int xp;
    private final int delivered;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final boolean onDuty;
    private final boolean hasVehicle;
    private final double totalMoney;
    private final int unpaidDelivered;
    private final int stockDough;
    private final int stockSauce;
    private final int stockCheese;
    private final int stockToppings;
    private final int upgradeEngine;
    private final int upgradeThermal;
    private final int upgradeNeon;
    private final int boostPercent;

    public PacketSyncPizzaChefStats(int level, int xp, int delivered, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
        this(level, xp, delivered, unpaidMoney, unpaidXp, onDuty, hasVehicle, totalMoney, unpaidDelivered, stockDough, stockSauce, stockCheese, stockToppings, upgradeEngine, upgradeThermal, upgradeNeon, 0);
    }

    public PacketSyncPizzaChefStats(int level, int xp, int delivered, double unpaidMoney, int unpaidXp, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon, int boostPercent) {
        this.level = level;
        this.xp = xp;
        this.delivered = delivered;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.onDuty = onDuty;
        this.hasVehicle = hasVehicle;
        this.totalMoney = totalMoney;
        this.unpaidDelivered = unpaidDelivered;
        this.stockDough = stockDough;
        this.stockSauce = stockSauce;
        this.stockCheese = stockCheese;
        this.stockToppings = stockToppings;
        this.upgradeEngine = upgradeEngine;
        this.upgradeThermal = upgradeThermal;
        this.upgradeNeon = upgradeNeon;
        this.boostPercent = boostPercent;
    }

    public PacketSyncPizzaChefStats(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.delivered = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.onDuty = buf.readBoolean();
        this.hasVehicle = buf.readBoolean();
        this.totalMoney = buf.readDouble();
        this.unpaidDelivered = buf.readVarInt();
        this.stockDough = buf.readVarInt();
        this.stockSauce = buf.readVarInt();
        this.stockCheese = buf.readVarInt();
        this.stockToppings = buf.readVarInt();
        this.upgradeEngine = buf.readVarInt();
        this.upgradeThermal = buf.readVarInt();
        this.upgradeNeon = buf.readVarInt();
        this.boostPercent = buf.isReadable() ? buf.readVarInt() : 0;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeVarInt(this.delivered);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeBoolean(this.onDuty);
        buf.writeBoolean(this.hasVehicle);
        buf.writeDouble(this.totalMoney);
        buf.writeVarInt(this.unpaidDelivered);
        buf.writeVarInt(this.stockDough);
        buf.writeVarInt(this.stockSauce);
        buf.writeVarInt(this.stockCheese);
        buf.writeVarInt(this.stockToppings);
        buf.writeVarInt(this.upgradeEngine);
        buf.writeVarInt(this.upgradeThermal);
        buf.writeVarInt(this.upgradeNeon);
        buf.writeVarInt(this.boostPercent);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.pizzaChefLevel = this.level;
            ClientAccess.pizzaChefXP = this.xp;
            ClientAccess.pizzaChefDelivered = this.delivered;
            ClientAccess.pizzaChefUnpaidMoney = this.unpaidMoney;
            ClientAccess.pizzaChefUnpaidXp = this.unpaidXp;
            ClientAccess.pizzaChefOnDuty = this.onDuty;
            ClientAccess.pizzaChefHasVehicle = this.hasVehicle;
            ClientAccess.pizzaChefTotalMoney = this.totalMoney;
            ClientAccess.pizzaChefUnpaidDelivered = this.unpaidDelivered;
            ClientAccess.pizzaChefStockDough = this.stockDough;
            ClientAccess.pizzaChefStockSauce = this.stockSauce;
            ClientAccess.pizzaChefStockCheese = this.stockCheese;
            ClientAccess.pizzaChefStockToppings = this.stockToppings;
            ClientAccess.pizzaChefUpgradeEngine = this.upgradeEngine;
            ClientAccess.pizzaChefUpgradeThermal = this.upgradeThermal;
            ClientAccess.pizzaChefUpgradeNeon = this.upgradeNeon;
            ClientAccess.pizzaChefBoostPercent = this.boostPercent;
        });
        ctx.get().setPacketHandled(true);
    }
}
