package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.network.ClientPlayHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public class MessageSyncPlayerSeat
implements IMessage<MessageSyncPlayerSeat> {
    private int entityId;
    private int seatIndex;
    private UUID uuid;

    public MessageSyncPlayerSeat() {
    }

    public MessageSyncPlayerSeat(int entityId, int seatIndex, UUID uuid) {
        this.entityId = entityId;
        this.seatIndex = seatIndex;
        this.uuid = uuid;
    }

    @Override
    public void encode(MessageSyncPlayerSeat message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId);
        buffer.writeVarInt(message.seatIndex);
        buffer.writeUUID(message.uuid);
    }

    @Override
    public MessageSyncPlayerSeat decode(FriendlyByteBuf buffer) {
        return new MessageSyncPlayerSeat(buffer.readVarInt(), buffer.readVarInt(), buffer.readUUID());
    }

    @Override
    public void handle(MessageSyncPlayerSeat message, Supplier<NetworkEvent.Context> supplier) {
        if (supplier.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            IMessage.enqueueTask(supplier, () -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPlayHandler.handleSyncPlayerSeat(message)));
        }
    }

    public int getEntityId() {
        return this.entityId;
    }

    public int getSeatIndex() {
        return this.seatIndex;
    }

    public UUID getUuid() {
        return this.uuid;
    }
}
