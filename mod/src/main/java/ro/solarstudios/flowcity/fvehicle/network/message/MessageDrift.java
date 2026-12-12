package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageDrift
implements IMessage<MessageDrift> {
    private boolean drifting;

    public MessageDrift() {
    }

    public MessageDrift(boolean drifting) {
        this.drifting = drifting;
    }

    @Override
    public void encode(MessageDrift message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.drifting);
    }

    @Override
    public MessageDrift decode(FriendlyByteBuf buffer) {
        return new MessageDrift(buffer.readBoolean());
    }

    @Override
    public void handle(MessageDrift message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof LandVehicleEntity) {
                ((LandVehicleEntity)riding).setDrifting(message.drifting);
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
