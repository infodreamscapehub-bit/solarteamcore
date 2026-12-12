package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageAccelerating
implements IMessage<MessageAccelerating> {
    private PoweredVehicleEntity.AccelerationDirection acceleration;

    public MessageAccelerating() {
    }

    public MessageAccelerating(PoweredVehicleEntity.AccelerationDirection acceleration) {
        this.acceleration = acceleration;
    }

    @Override
    public void encode(MessageAccelerating message, FriendlyByteBuf buffer) {
        buffer.writeEnum((Enum)message.acceleration);
    }

    @Override
    public MessageAccelerating decode(FriendlyByteBuf buffer) {
        return new MessageAccelerating((PoweredVehicleEntity.AccelerationDirection)buffer.readEnum(PoweredVehicleEntity.AccelerationDirection.class));
    }

    @Override
    public void handle(MessageAccelerating message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof PoweredVehicleEntity) {
                ((PoweredVehicleEntity)riding).setAcceleration(message.acceleration);
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
