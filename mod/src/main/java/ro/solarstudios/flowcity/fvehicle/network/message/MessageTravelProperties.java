package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.HelicopterEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageTravelProperties
implements IMessage<MessageTravelProperties> {
    private float travelSpeed;
    private float travelDirection;

    public MessageTravelProperties() {
    }

    public MessageTravelProperties(float travelSpeed, float travelDirection) {
        this.travelSpeed = travelSpeed;
        this.travelDirection = travelDirection;
    }

    @Override
    public void encode(MessageTravelProperties message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.travelSpeed);
        buffer.writeFloat(message.travelDirection);
    }

    @Override
    public MessageTravelProperties decode(FriendlyByteBuf buffer) {
        return new MessageTravelProperties(buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public void handle(MessageTravelProperties message, Supplier<NetworkEvent.Context> supplier) {
        if (!(Float.isNaN(message.travelSpeed) || Float.isInfinite(message.travelSpeed) || Float.isNaN(message.travelDirection) || Float.isInfinite(message.travelDirection))) {
            supplier.get().enqueueWork(() -> {
                Entity riding;
                ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
                if (player != null && (riding = player.getVehicle()) instanceof HelicopterEntity) {
                    HelicopterEntity helicopter = (HelicopterEntity)riding;
                    helicopter.setTravelSpeed(message.travelSpeed);
                    helicopter.setTravelDirection(message.travelDirection);
                }
            });
            supplier.get().setPacketHandled(true);
            return;
        }
        supplier.get().setPacketHandled(true);
    }
}
