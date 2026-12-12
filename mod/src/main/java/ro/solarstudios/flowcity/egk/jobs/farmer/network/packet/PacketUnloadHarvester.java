package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.SeederTrailerEntity;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;

public class PacketUnloadHarvester {
    private final float fillPercentage;

    public PacketUnloadHarvester(float fillPercentage) {
        this.fillPercentage = fillPercentage;
    }

    public PacketUnloadHarvester(FriendlyByteBuf buf) {
        this.fillPercentage = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeFloat(this.fillPercentage);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            String world = player.level().dimension().location().toString();
            SeederTrailerEntity harvester = FarmerVehicleManager.findMachinery(player.getUUID(), player.serverLevel(), SeederTrailerEntity.class, "HARVEST");
            if (harvester == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio masina de cules proprie activata!", true), player);
                return;
            }
            FarmerLandManager.Station station = FarmerLandManager.getNearestStation("UNLOAD", world, harvester.blockPosition(), 5.0);
            if (station == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Culegatorul tau nu este parcat pe o zona de descarcare!", true), player);
                return;
            }
            double distToStation = player.blockPosition().distToCenterSqr(station.x, station.y, station.z);
            if (distToStation > 225.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa zona de descarcare sau langa utilaj!", true), player);
                return;
            }
            FarmerVehicleManager.unloadHarvester(player, station, this.fillPercentage);
        });
        ctx.get().setPacketHandled(true);
    }
}
