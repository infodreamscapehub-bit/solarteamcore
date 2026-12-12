package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenPizzaChefCooking {
    private final int level;
    private final int stockDough;

    public PacketOpenPizzaChefCooking(int level, int stockDough) {
        this.level = level;
        this.stockDough = stockDough;
    }

    public PacketOpenPizzaChefCooking(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.stockDough = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.stockDough);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openPizzaChefCookingGui(this.level, this.stockDough));
        ctx.get().setPacketHandled(true);
    }
}
