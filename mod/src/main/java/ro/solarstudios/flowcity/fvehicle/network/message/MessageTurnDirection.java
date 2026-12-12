package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageTurnDirection
implements IMessage<MessageTurnDirection> {
    private PoweredVehicleEntity.TurnDirection direction;

    public MessageTurnDirection() {
    }

    public MessageTurnDirection(PoweredVehicleEntity.TurnDirection direction) {
        this.direction = direction;
    }

    @Override
    public void encode(MessageTurnDirection message, FriendlyByteBuf buffer) {
        buffer.writeEnum((Enum)message.direction);
    }

    @Override
    public MessageTurnDirection decode(FriendlyByteBuf buffer) {
        return new MessageTurnDirection((PoweredVehicleEntity.TurnDirection)buffer.readEnum(PoweredVehicleEntity.TurnDirection.class));
    }

    @Override
    public void handle(MessageTurnDirection message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof PoweredVehicleEntity) {
                ((PoweredVehicleEntity)riding).setTurnDirection(message.direction);
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
