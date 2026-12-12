package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncPizzaChefRoute {
    private final String destName;
    private final double destX;
    private final double destY;
    private final double destZ;
    private final double radius;
    private final boolean isLoaded;
    private final int deliveredCount;
    private final String activePizzaName;
    private final int makingStage;
    private final int pizzaQuality;
    private final int pizzaTemp;
    private final int ovenFuel;
    private final boolean ovenCooking;
    private final float ovenSetTemp;
    private final float ovenSetTime;
    private final long ovenStartTime;
    private final boolean ovenCookingDone;
    private final int pizzaSize;
    private final String bakedState;

    public PacketSyncPizzaChefRoute(String destName, double destX, double destY, double destZ, double radius, boolean isLoaded, int deliveredCount, String activePizzaName, int makingStage, int pizzaQuality, int pizzaTemp, int ovenFuel, boolean ovenCooking, float ovenSetTemp, float ovenSetTime, long ovenStartTime, boolean ovenCookingDone, int pizzaSize, String bakedState) {
        this.destName = destName;
        this.destX = destX;
        this.destY = destY;
        this.destZ = destZ;
        this.radius = radius;
        this.isLoaded = isLoaded;
        this.deliveredCount = deliveredCount;
        this.activePizzaName = activePizzaName;
        this.makingStage = makingStage;
        this.pizzaQuality = pizzaQuality;
        this.pizzaTemp = pizzaTemp;
        this.ovenFuel = ovenFuel;
        this.ovenCooking = ovenCooking;
        this.ovenSetTemp = ovenSetTemp;
        this.ovenSetTime = ovenSetTime;
        this.ovenStartTime = ovenStartTime;
        this.ovenCookingDone = ovenCookingDone;
        this.pizzaSize = pizzaSize;
        this.bakedState = bakedState;
    }

    public PacketSyncPizzaChefRoute(FriendlyByteBuf buf) {
        this.destName = buf.readUtf(64);
        this.destX = buf.readDouble();
        this.destY = buf.readDouble();
        this.destZ = buf.readDouble();
        this.radius = buf.readDouble();
        this.isLoaded = buf.readBoolean();
        this.deliveredCount = buf.readVarInt();
        this.activePizzaName = buf.readUtf(64);
        this.makingStage = buf.readVarInt();
        this.pizzaQuality = buf.readVarInt();
        this.pizzaTemp = buf.readVarInt();
        this.ovenFuel = buf.readVarInt();
        this.ovenCooking = buf.readBoolean();
        this.ovenSetTemp = buf.readFloat();
        this.ovenSetTime = buf.readFloat();
        this.ovenStartTime = buf.readLong();
        this.ovenCookingDone = buf.readBoolean();
        this.pizzaSize = buf.readVarInt();
        this.bakedState = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.destName, 64);
        buf.writeDouble(this.destX);
        buf.writeDouble(this.destY);
        buf.writeDouble(this.destZ);
        buf.writeDouble(this.radius);
        buf.writeBoolean(this.isLoaded);
        buf.writeVarInt(this.deliveredCount);
        buf.writeUtf(this.activePizzaName, 64);
        buf.writeVarInt(this.makingStage);
        buf.writeVarInt(this.pizzaQuality);
        buf.writeVarInt(this.pizzaTemp);
        buf.writeVarInt(this.ovenFuel);
        buf.writeBoolean(this.ovenCooking);
        buf.writeFloat(this.ovenSetTemp);
        buf.writeFloat(this.ovenSetTime);
        buf.writeLong(this.ovenStartTime);
        buf.writeBoolean(this.ovenCookingDone);
        buf.writeVarInt(this.pizzaSize);
        buf.writeUtf(this.bakedState, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> {
            ClientAccess.pizzaChefDestName = this.destName;
            ClientAccess.pizzaChefDestX = this.destX;
            ClientAccess.pizzaChefDestY = this.destY;
            ClientAccess.pizzaChefDestZ = this.destZ;
            ClientAccess.pizzaChefDestRadius = this.radius;
            ClientAccess.pizzaChefIsLoaded = this.isLoaded;
            ClientAccess.pizzaChefDeliveredCount = this.deliveredCount;
            ClientAccess.pizzaChefActivePizzaName = this.activePizzaName;
            ClientAccess.pizzaChefMakingStage = this.makingStage;
            ClientAccess.pizzaChefQuality = this.pizzaQuality;
            ClientAccess.pizzaChefTemp = this.pizzaTemp;
            ClientAccess.pizzaChefOvenFuel = this.ovenFuel;
            ClientAccess.pizzaChefOvenCooking = this.ovenCooking;
            ClientAccess.pizzaChefOvenSetTemp = this.ovenSetTemp;
            ClientAccess.pizzaChefOvenSetTime = this.ovenSetTime;
            ClientAccess.pizzaChefOvenStartTime = this.ovenStartTime;
            ClientAccess.pizzaChefOvenCookingDone = this.ovenCookingDone;
            ClientAccess.pizzaChefPizzaSize = this.pizzaSize;
            ClientAccess.pizzaChefBakedState = this.bakedState;
        });
        ctx.get().setPacketHandled(true);
    }
}
