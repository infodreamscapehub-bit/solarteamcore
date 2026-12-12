package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenFarmerGui {
    private final int level;
    private final int xp;
    private final boolean hasTractor;
    private final boolean hasSeederPlant;
    private final boolean hasSeederHarvest;
    private final boolean hasFertilizer;

    public PacketOpenFarmerGui(int level, int xp, boolean hasTractor, boolean hasSeederPlant, boolean hasSeederHarvest, boolean hasFertilizer) {
        this.level = level;
        this.xp = xp;
        this.hasTractor = hasTractor;
        this.hasSeederPlant = hasSeederPlant;
        this.hasSeederHarvest = hasSeederHarvest;
        this.hasFertilizer = hasFertilizer;
    }

    public PacketOpenFarmerGui(FriendlyByteBuf buf) {
        this.level = buf.readVarInt();
        this.xp = buf.readVarInt();
        this.hasTractor = buf.readBoolean();
        this.hasSeederPlant = buf.readBoolean();
        this.hasSeederHarvest = buf.readBoolean();
        this.hasFertilizer = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.level);
        buf.writeVarInt(this.xp);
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
        ctx.get().enqueueWork(() -> ClientAccess.openFarmerGui(this.level, this.xp, this.hasTractor, this.hasSeederPlant, this.hasSeederHarvest, this.hasFertilizer));
        ctx.get().setPacketHandled(true);
    }
}
