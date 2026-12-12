package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessagePower
implements IMessage<MessagePower> {
    private float power;

    public MessagePower() {
    }

    public MessagePower(float power) {
        this.power = power;
    }

    @Override
    public void encode(MessagePower message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.power);
    }

    @Override
    public MessagePower decode(FriendlyByteBuf buffer) {
        return new MessagePower(buffer.readFloat());
    }

    @Override
    public void handle(MessagePower message, Supplier<NetworkEvent.Context> supplier) {
        if (!Float.isNaN(message.power) && !Float.isInfinite(message.power)) {
            supplier.get().enqueueWork(() -> {
                Entity riding;
                ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
                if (player != null && (riding = player.getVehicle()) instanceof PoweredVehicleEntity) {
                    ((PoweredVehicleEntity)riding).setPower(message.power);
                }
            });
            supplier.get().setPacketHandled(true);
            return;
        }
        supplier.get().setPacketHandled(true);
    }
}
