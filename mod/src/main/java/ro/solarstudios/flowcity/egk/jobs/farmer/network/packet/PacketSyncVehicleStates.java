package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketSyncVehicleStates {
    private final boolean hasTractor;
    private final boolean hasSeederPlant;
    private final boolean hasSeederHarvest;
    private final boolean hasFertilizer;

    public PacketSyncVehicleStates(boolean hasTractor, boolean hasSeederPlant, boolean hasSeederHarvest, boolean hasFertilizer) {
        this.hasTractor = hasTractor;
        this.hasSeederPlant = hasSeederPlant;
        this.hasSeederHarvest = hasSeederHarvest;
        this.hasFertilizer = hasFertilizer;
    }

    public PacketSyncVehicleStates(FriendlyByteBuf buf) {
        this.hasTractor = buf.readBoolean();
        this.hasSeederPlant = buf.readBoolean();
        this.hasSeederHarvest = buf.readBoolean();
        this.hasFertilizer = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasTractor);
        buf.writeBoolean(this.hasSeederPlant);
        buf.writeBoolean(this.hasSeederHarvest);
        buf.writeBoolean(this.hasFertilizer);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.syncVehicleStates(this.hasTractor, this.hasSeederPlant, this.hasSeederHarvest, this.hasFertilizer));
        ctx.get().setPacketHandled(true);
    }
}
