package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PlaneEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageFlaps
implements IMessage<MessageFlaps> {
    private PlaneEntity.FlapDirection flapDirection;

    public MessageFlaps() {
    }

    public MessageFlaps(PlaneEntity.FlapDirection flapDirection) {
        this.flapDirection = flapDirection;
    }

    @Override
    public void encode(MessageFlaps message, FriendlyByteBuf buffer) {
        buffer.writeEnum((Enum)message.flapDirection);
    }

    @Override
    public MessageFlaps decode(FriendlyByteBuf buffer) {
        return new MessageFlaps((PlaneEntity.FlapDirection)buffer.readEnum(PlaneEntity.FlapDirection.class));
    }

    @Override
    public void handle(MessageFlaps message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof PlaneEntity) {
                ((PlaneEntity)riding).setFlapDirection(message.flapDirection);
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
