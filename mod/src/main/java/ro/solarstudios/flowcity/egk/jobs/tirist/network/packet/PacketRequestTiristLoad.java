package ro.solarstudios.flowcity.egk.jobs.tirist.network.packet;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane.CamionTransport_1_Entity;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PacketRequestTiristLoad {
    private final String stationName;
    private final int truckEntityId;

    public PacketRequestTiristLoad(String stationName, int truckEntityId) {
        this.stationName = stationName;
        this.truckEntityId = truckEntityId;
    }

    public PacketRequestTiristLoad(FriendlyByteBuf buf) {
        this.stationName = buf.readUtf(128);
        this.truckEntityId = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.stationName);
        buf.writeVarInt(this.truckEntityId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            double dz;
            double dy;
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (!TiristRouteManager.isOnDuty(uuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa incepi tura de Tirist mai intai!", true), player);
                return;
            }
            TiristRouteManager.TiristRoute route = TiristRouteManager.getActiveRoute(uuid);
            if (route == null) {
                return;
            }
            if (route.isLoaded) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul este deja incarcat cu un container!", true), player);
                return;
            }
            JobDatabase.TiristStationData loadStation = TiristRouteManager.getStation("LOAD", this.stationName);
            if (loadStation == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Locatia de incarcare nu a fost gasita in baza de date!", true), player);
                return;
            }
            Entity entity = player.serverLevel().getEntity(this.truckEntityId);
            if (!(entity instanceof CamionTransport_1_Entity)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit un camion de transport valid in parcare!", true), player);
                return;
            }
            CamionTransport_1_Entity truck = (CamionTransport_1_Entity)entity;
            if (!truck.isOwner((Player)player) && !truck.getPersistentData().getString("egk_owner_uuid").equals(uuid.toString())) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Acest camion nu iti apartine!", true), player);
                return;
            }
            double dx = truck.getX() - loadStation.x;
            double distSq = dx * dx + (dy = truck.getY() - loadStation.y) * dy + (dz = truck.getZ() - loadStation.z) * dz;
            if (distSq > 100.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Camionul este prea departe de parcarea de incarcare!", true), player);
                return;
            }
            int randomColorIndex = 1 + new Random().nextInt(6);
            truck.setContainerType(randomColorIndex);
            route.isLoaded = true;
            TiristRouteManager.selectNextDestination(route);
            if (route.currentDestinationName.isEmpty()) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-au gasit destinatii de livrare inregistrate de admin!", true), player);
                return;
            }
            double distX = route.destX - loadStation.x;
            double distY = route.destY - loadStation.y;
            double distZ = route.destZ - loadStation.z;
            route.routeDistance = Math.sqrt(distX * distX + distY * distY + distZ * distZ);
            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare Camion", route.destX, route.destY, route.destZ, true), player);
            ModNetwork.sendToPlayer(new PacketShowNotification(String.format("Camionul a fost incarcat! GPS setat catre %s (%.0fm)", route.currentDestinationName, route.routeDistance), false), player);
            TiristRouteManager.syncTiristData(player);
        });
        ctx.get().setPacketHandled(true);
    }
}
