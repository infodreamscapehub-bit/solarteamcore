package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPizzaChefFridge {
    private final int stockDough;
    private final int stockSauce;
    private final int stockCheese;
    private final int stockToppings;

    public PacketOpenPizzaChefFridge(int stockDough, int stockSauce, int stockCheese, int stockToppings) {
        this.stockDough = stockDough;
        this.stockSauce = stockSauce;
        this.stockCheese = stockCheese;
        this.stockToppings = stockToppings;
    }

    public PacketOpenPizzaChefFridge(FriendlyByteBuf buf) {
        this.stockDough = buf.readVarInt();
        this.stockSauce = buf.readVarInt();
        this.stockCheese = buf.readVarInt();
        this.stockToppings = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.stockDough);
        buf.writeVarInt(this.stockSauce);
        buf.writeVarInt(this.stockCheese);
        buf.writeVarInt(this.stockToppings);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPizzaChefFridgeGui(this.stockDough, this.stockSauce, this.stockCheese, this.stockToppings));
        ctx.get().setPacketHandled(true);
    }
}
