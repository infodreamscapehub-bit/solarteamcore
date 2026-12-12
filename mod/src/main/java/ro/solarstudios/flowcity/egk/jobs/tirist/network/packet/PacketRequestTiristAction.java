package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;

public class PacketRequestTiristAction {
    private final String action;

    public PacketRequestTiristAction(String action) {
        this.action = action;
    }

    public PacketRequestTiristAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (this.action.equalsIgnoreCase("START")) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> {
                    if (!"tirist".equalsIgnoreCase((String)activeJob)) {
                        player.server.execute(() -> ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Tirist!", true), player));
                        return;
                    }
                    player.server.execute(() -> {
                        boolean success = TiristRouteManager.startRoute(player);
                        if (success) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Tura inceputa! Spawneaza camionul sau parcheaza unul la incarcare.", false), player);
                        }
                        TiristRouteManager.syncTiristData(player);
                    });
                });
            } else if (this.action.equalsIgnoreCase("STOP")) {
                if (!TiristRouteManager.isOnDuty(uuid)) {
                    return;
                }
                TiristRouteManager.endRoute(uuid);
                TiristVehicleManager.despawnTruckEntity(uuid, player.serverLevel());
                ModNetwork.sendToPlayer(new PacketShowNotification("Tura incheiata! Iti poti ridica plata folosind /tirist payout.", false), player);
                TiristRouteManager.syncTiristData(player);
            } else if (this.action.equalsIgnoreCase("SPAWN")) {
                if (!TiristRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa incepi tura mai intai!", true), player);
                    return;
                }
                TiristVehicleManager.spawnTruck(player);
            } else if (this.action.equalsIgnoreCase("DESPAWN")) {
                TiristVehicleManager.despawnTruck(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
