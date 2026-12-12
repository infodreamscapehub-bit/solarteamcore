package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.common.CommonEvents;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

public class MessagePickupVehicle
implements IMessage<MessagePickupVehicle> {
    private int entityId;

    public MessagePickupVehicle() {
    }

    public MessagePickupVehicle(Entity targetEntity) {
        this.entityId = targetEntity.getId();
    }

    public MessagePickupVehicle(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void encode(MessagePickupVehicle message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessagePickupVehicle decode(FriendlyByteBuf buffer) {
        return new MessagePickupVehicle(buffer.readInt());
    }

    @Override
    public void handle(MessagePickupVehicle message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity targetEntity;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed"))) {
                return;
            }
            if (player != null && player.isCrouching() && (targetEntity = player.level().getEntity(message.entityId)) != null) {
                double maxReach = 8.0;
                if (player.distanceToSqr(targetEntity) < maxReach * maxReach) {
                    CommonEvents.pickUpVehicle(player.level(), (Player)player, InteractionHand.MAIN_HAND, targetEntity);
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
