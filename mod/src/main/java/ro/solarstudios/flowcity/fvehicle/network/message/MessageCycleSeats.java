package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.common.SeatTracker;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.fvehicle.compat.HandcuffManager;

public class MessageCycleSeats
implements IMessage<MessageCycleSeats> {
    @Override
    public void encode(MessageCycleSeats message, FriendlyByteBuf buffer) {
    }

    @Override
    public MessageCycleSeats decode(FriendlyByteBuf buffer) {
        return new MessageCycleSeats();
    }

    @Override
    public void handle(MessageCycleSeats message, Supplier<NetworkEvent.Context> supplier) {
        if (supplier.get().getDirection() == NetworkDirection.PLAY_TO_SERVER) {
            supplier.get().enqueueWork(() -> {
                ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
                if (player != null && (HandcuffManager.isHandcuffed((Player)player) || player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed") || player.getPersistentData().getBoolean("eutility.handcuffed"))) {
                    return;
                }
                if (player != null && player.getVehicle() instanceof VehicleEntity) {
                    MotorcycleEntity moto;
                    VehicleEntity vehicle = (VehicleEntity)player.getVehicle();
                    if (vehicle instanceof MotorcycleEntity && (moto = (MotorcycleEntity)vehicle).isRiderMountAnimating(player.getUUID())) {
                        return;
                    }
                    List<Seat> seats = vehicle.getProperties().getSeats();
                    if (vehicle.getPassengers().size() >= seats.size()) {
                        return;
                    }
                    SeatTracker tracker = vehicle.getSeatTracker();
                    int seatIndex = tracker.getSeatIndex(player.getUUID());
                    for (int i = 0; i < seats.size() - 1; ++i) {
                        int nextIndex = (seatIndex + (i + 1)) % seats.size();
                        if (vehicle instanceof AmbulanceEntity) {
                            AmbulanceEntity van = (AmbulanceEntity)vehicle;
                            if (nextIndex == AmbulanceControl.STRETCHER.seatIndex() && (van.stretcherOut() || van.getPersistentData().hasUUID("MedicalOccupant"))) continue;
                        }
                        if (!tracker.isSeatAvailable(nextIndex)) continue;
                        tracker.setSeatIndex(nextIndex, player.getUUID());
                        return;
                    }
                }
            });
            supplier.get().setPacketHandled(true);
        }
    }
}
