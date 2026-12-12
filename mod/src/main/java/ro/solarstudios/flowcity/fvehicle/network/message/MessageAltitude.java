package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.HelicopterEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageAltitude
implements IMessage<MessageAltitude> {
    private HelicopterEntity.AltitudeChange altitudeChange;

    public MessageAltitude() {
    }

    public MessageAltitude(HelicopterEntity.AltitudeChange altitudeChange) {
        this.altitudeChange = altitudeChange;
    }

    @Override
    public void encode(MessageAltitude message, FriendlyByteBuf buffer) {
        buffer.writeEnum((Enum)message.altitudeChange);
    }

    @Override
    public MessageAltitude decode(FriendlyByteBuf buffer) {
        return new MessageAltitude((HelicopterEntity.AltitudeChange)buffer.readEnum(HelicopterEntity.AltitudeChange.class));
    }

    @Override
    public void handle(MessageAltitude message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof HelicopterEntity) {
                ((HelicopterEntity)riding).setAltitudeChange(message.altitudeChange);
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
