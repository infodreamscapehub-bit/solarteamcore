package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;

public class PacketOpenCourierVanGui {
    private final int loadedPackages;
    private final int maxPackages;
    private final boolean isAtLoadStation;
    private final int packagesRemainingAtDest;

    public PacketOpenCourierVanGui(int loadedPackages, int maxPackages, boolean isAtLoadStation, int packagesRemainingAtDest) {
        this.loadedPackages = loadedPackages;
        this.maxPackages = maxPackages;
        this.isAtLoadStation = isAtLoadStation;
        this.packagesRemainingAtDest = packagesRemainingAtDest;
    }

    public PacketOpenCourierVanGui(FriendlyByteBuf buf) {
        this.loadedPackages = buf.readVarInt();
        this.maxPackages = buf.readVarInt();
        this.isAtLoadStation = buf.readBoolean();
        this.packagesRemainingAtDest = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.loadedPackages);
        buf.writeVarInt(this.maxPackages);
        buf.writeBoolean(this.isAtLoadStation);
        buf.writeVarInt(this.packagesRemainingAtDest);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        if (ctx.get().getDirection().getReceptionSide().isServer()) {
            ctx.get().setPacketHandled(true);
            return;
        }
        ctx.get().enqueueWork(() -> ClientAccess.openCourierVanGui(this.loadedPackages, this.maxPackages, this.isAtLoadStation, this.packagesRemainingAtDest));
        ctx.get().setPacketHandled(true);
    }
}
