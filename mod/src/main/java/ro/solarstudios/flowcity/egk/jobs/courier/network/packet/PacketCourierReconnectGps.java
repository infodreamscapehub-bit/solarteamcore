package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PacketCourierReconnectGps {
    public PacketCourierReconnectGps() {
    }

    public PacketCourierReconnectGps(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            CourierRouteManager.CourierRoute route;
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (CourierRouteManager.isOnDuty(player.getUUID()) && (route = CourierRouteManager.getActiveRoute(player.getUUID())) != null) {
                ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(route.currentDestinationName, route.destX, route.destY, route.destZ, true), player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
