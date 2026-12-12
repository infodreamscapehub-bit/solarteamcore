package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageTurnAngle
implements IMessage<MessageTurnAngle> {
    private float angle;

    public MessageTurnAngle() {
    }

    public MessageTurnAngle(float angle) {
        this.angle = angle;
    }

    @Override
    public void encode(MessageTurnAngle message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.angle);
    }

    @Override
    public MessageTurnAngle decode(FriendlyByteBuf buffer) {
        return new MessageTurnAngle(buffer.readFloat());
    }

    @Override
    public void handle(MessageTurnAngle message, Supplier<NetworkEvent.Context> supplier) {
        if (!Float.isNaN(message.angle) && !Float.isInfinite(message.angle)) {
            supplier.get().enqueueWork(() -> {
                Entity riding;
                ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
                if (player != null && (riding = player.getVehicle()) instanceof PoweredVehicleEntity) {
                    ((PoweredVehicleEntity)riding).setTargetTurnAngle(message.angle);
                }
            });
            supplier.get().setPacketHandled(true);
            return;
        }
        supplier.get().setPacketHandled(true);
    }
}
