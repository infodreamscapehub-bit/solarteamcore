package ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;

public class PacketRequestGunoierAction {
    private final String action;

    public PacketRequestGunoierAction(String action) {
        this.action = action;
    }

    public PacketRequestGunoierAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 32);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                GunoierRouteManager.handleRequestAction(player, this.action);
            }
        });
        context.setPacketHandled(true);
    }
}
