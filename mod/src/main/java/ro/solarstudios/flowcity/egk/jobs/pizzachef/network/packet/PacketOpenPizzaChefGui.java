package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPizzaChefGui {
    private final int level;
    private final int xp;
    private final double unpaidMoney;
    private final int unpaidXp;
    private final int delivered;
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

    public PacketOpenPizzaChefGui(int level, int xp, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
        this.level = level;
        this.xp = xp;
        this.unpaidMoney = unpaidMoney;
        this.unpaidXp = unpaidXp;
        this.delivered = delivered;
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
    }

    public PacketOpenPizzaChefGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.unpaidMoney = buf.readDouble();
        this.unpaidXp = buf.readVarInt();
        this.delivered = buf.readVarInt();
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
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
        buf.writeDouble(this.unpaidMoney);
        buf.writeVarInt(this.unpaidXp);
        buf.writeVarInt(this.delivered);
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
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPizzaChefGui(this.level, this.xp, this.unpaidMoney, this.unpaidXp, this.delivered, this.onDuty, this.hasVehicle, this.totalMoney, this.unpaidDelivered, this.stockDough, this.stockSauce, this.stockCheese, this.stockToppings, this.upgradeEngine, this.upgradeThermal, this.upgradeNeon));
        ctx.get().setPacketHandled(true);
    }
}
