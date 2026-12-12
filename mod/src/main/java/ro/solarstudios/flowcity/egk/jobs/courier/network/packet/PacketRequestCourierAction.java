package ro.solarstudios.flowcity.egk.jobs.courier.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleListener;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PacketRequestCourierAction {
    private final String action;

    public PacketRequestCourierAction(String action) {
        this.action = action;
    }

    public PacketRequestCourierAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(32);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            CourierRouteManager.CourierRoute route;
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (this.action.equalsIgnoreCase("START")) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> {
                    if (!"courier".equalsIgnoreCase((String)activeJob)) {
                        player.server.execute(() -> ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Courier!", true), player));
                        return;
                    }
                    JobDatabase.getCourierProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                        boolean success = CourierRouteManager.startRoute(player, progress.level);
                        if (success) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Tura inceputa! Spawneaza duba pentru a porni GPS-ul.", false), player);
                        }
                        CourierRouteManager.syncCourierData(player);
                    }));
                });
            } else if (this.action.equalsIgnoreCase("STOP")) {
                if (!CourierRouteManager.isOnDuty(uuid)) {
                    return;
                }
                CourierRouteManager.endRoute(uuid);
                CourierVehicleManager.despawnVanEntity(uuid, player.serverLevel());
                CourierVehicleListener.removeCourierPackages(player);
                ModNetwork.sendToPlayer(new PacketShowNotification("Tura incheiata! Prezinta-te la ghiseul sediului de curierat pentru a-ti ridica plata.", false), player);
                CourierRouteManager.syncCourierData(player);
            } else if (this.action.equalsIgnoreCase("SPAWN")) {
                CourierVehicleManager.spawnVan(player);
            } else if (this.action.equalsIgnoreCase("DESPAWN")) {
                CourierVehicleManager.despawnVan(player);
            } else if (this.action.equalsIgnoreCase("LOAD_PACKAGE")) {
                CourierVehicleListener.requestLoadPackage(player);
            } else if (this.action.equalsIgnoreCase("UNLOAD_PACKAGE")) {
                CourierVehicleListener.requestUnloadPackage(player);
            } else if (this.action.equalsIgnoreCase("REPORT_LOST") && (route = CourierRouteManager.getActiveRoute(uuid)) != null && !route.currentDestinationName.isEmpty()) {
                double dDistSq = player.distanceToSqr(route.destX, route.destY, route.destZ);
                if (dDistSq <= 1600.0) {
                    if (!route.validDeliveryPackageIds.isEmpty()) {
                        String lostId = route.validDeliveryPackageIds.iterator().next();
                        route.validDeliveryPackageIds.remove(lostId);
                        --route.packagesRemainingAtCurrentDest;
                        ModNetwork.sendToPlayer(new PacketShowNotification("Coletul a fost marcat ca pierdut! Livrarea a fost anulata.", true), player);
                        if (route.packagesRemainingAtCurrentDest <= 0) {
                            if (route.loadedPackages == 0 && route.validDeliveryPackageIds.isEmpty()) {
                                route.currentDestinationName = "Depozit (Finalizare Tura)";
                                JobDatabase.CourierStationData warehouseStation = CourierRouteManager.getClosestStation("WAREHOUSE", player.level().dimension().location().toString(), player.getX(), player.getY(), player.getZ());
                                if (warehouseStation != null) {
                                    route.destX = warehouseStation.x;
                                    route.destY = warehouseStation.y;
                                    route.destZ = warehouseStation.z;
                                    route.radius = 8.0;
                                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Depozit", warehouseStation.x, warehouseStation.y, warehouseStation.z, true), player);
                                } else {
                                    ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
                                }
                                ModNetwork.sendToPlayer(new PacketShowNotification("Toate coletele au fost procesate! Intoarce-te la depozit.", false), player);
                            } else {
                                CourierRouteManager.selectNextDestination(route);
                                ModNetwork.sendToPlayer(new PacketShowNotification("GPS setat catre noua destinatie: " + route.currentDestinationName, false), player);
                                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare", route.destX, route.destY, route.destZ, true), player);
                            }
                        }
                        CourierRouteManager.syncCourierData(player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai niciun colet descarcat pe care sa-l declari pierdut!", true), player);
                    }
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa destinatie pentru a raporta coletul pierdut!", true), player);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
