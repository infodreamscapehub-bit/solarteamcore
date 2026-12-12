package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;

public class PacketRequestSpawn {
    private final String type;
    private final String mode;
    private final boolean despawn;

    public PacketRequestSpawn(String type, String mode, boolean despawn) {
        this.type = type;
        this.mode = mode;
        this.despawn = despawn;
    }

    public PacketRequestSpawn(FriendlyByteBuf buf) {
        this.type = buf.readUtf(32);
        this.mode = buf.readUtf(32);
        this.despawn = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.type);
        buf.writeUtf(this.mode);
        buf.writeBoolean(this.despawn);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!PermissionHelper.hasRawPermission(player, "ejobs.job.farmer")) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea pentru acest job!", true), player);
                FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                return;
            }
            UUID playerUuid = player.getUUID();
            JobDatabase.getActiveJob(playerUuid).thenAccept(activeJob -> player.server.execute(() -> {
                if (!"fermier".equalsIgnoreCase((String)activeJob)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Fermier!", true), player);
                    FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                    return;
                }
                if (this.despawn) {
                    boolean success = this.type.equalsIgnoreCase("TRACTOR") ? FarmerVehicleManager.checkAndDespawnTractor(player) : FarmerVehicleManager.checkAndDespawnMachinery(player, this.type, this.mode);
                    if (!success) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul trebuie sa fie parcat intr-o zona de despawn!", true), player);
                    }
                    FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                } else {
                    if (FarmerTeamManager.getPlayerTeam(playerUuid) == null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa faci parte dintr-o echipa pentru a spawna utilaje!", true), player);
                        FarmerVehicleManager.syncVehicleStatesToPlayer(player);
                        return;
                    }
                    if (this.type.equalsIgnoreCase("TRACTOR")) {
                        FarmerVehicleManager.spawnTractor(player);
                    } else {
                        FarmerVehicleManager.spawnMachinery(player, this.type, this.mode);
                    }
                }
            }));
        });
        ctx.get().setPacketHandled(true);
    }
}
