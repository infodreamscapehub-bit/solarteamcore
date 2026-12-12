package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

public class MessageFuelVehicle
implements IMessage<MessageFuelVehicle> {
    protected int entityId;
    private InteractionHand hand;

    public MessageFuelVehicle() {
    }

    public MessageFuelVehicle(int entityId, InteractionHand hand) {
        this.entityId = entityId;
        this.hand = hand;
    }

    @Override
    public void encode(MessageFuelVehicle message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeEnum((Enum)message.hand);
    }

    @Override
    public MessageFuelVehicle decode(FriendlyByteBuf buffer) {
        return new MessageFuelVehicle(buffer.readInt(), (InteractionHand)buffer.readEnum(InteractionHand.class));
    }

    @Override
    public void handle(MessageFuelVehicle message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null) {
                if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
                    return;
                }
                Entity targetEntity = player.level().getEntity(message.entityId);
                if (targetEntity instanceof PoweredVehicleEntity && player.distanceToSqr(targetEntity) < 64.0) {
                    ((PoweredVehicleEntity)targetEntity).fuelVehicle((Player)player, message.hand);
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
