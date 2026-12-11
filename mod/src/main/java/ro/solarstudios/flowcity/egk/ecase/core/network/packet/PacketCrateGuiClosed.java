package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;

public class PacketCrateGuiClosed {
    public PacketCrateGuiClosed() {
    }

    public PacketCrateGuiClosed(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            CrateManager.forceCompletePendingRoll(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
