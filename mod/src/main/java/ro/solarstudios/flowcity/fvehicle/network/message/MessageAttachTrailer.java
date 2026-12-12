package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

public class MessageAttachTrailer
implements IMessage<MessageAttachTrailer> {
    private int trailerId;
    private int entityId;

    public MessageAttachTrailer() {
    }

    public MessageAttachTrailer(int trailerId, int entityId) {
        this.trailerId = trailerId;
        this.entityId = entityId;
    }

    @Override
    public void encode(MessageAttachTrailer message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.trailerId);
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessageAttachTrailer decode(FriendlyByteBuf buffer) {
        return new MessageAttachTrailer(buffer.readInt(), buffer.readInt());
    }

    @Override
    public void handle(MessageAttachTrailer message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Level world;
            Entity trailerEntity;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (trailerEntity = (world = player.level()).getEntity(message.trailerId)) instanceof TrailerEntity) {
                TrailerEntity trailer = (TrailerEntity)trailerEntity;
                Entity entity = world.getEntity(message.entityId);
                if (entity == player && entity.getVehicle() == null && !entity.isCrouching()) {
                    double maxReach = 8.0;
                    if (player.distanceToSqr((Entity)trailer) < maxReach * maxReach) {
                        Entity oldTrailer;
                        Player playerEntity = (Player)entity;
                        int currentTrailerId = (Integer)ModDataKeys.TRAILER.getValue((Entity)playerEntity);
                        if (currentTrailerId == message.trailerId) {
                            trailer.resetPullingOrMaybeTrailer();
                            return;
                        }
                        if (currentTrailerId != -1 && (oldTrailer = world.getEntity(currentTrailerId)) instanceof TrailerEntity) {
                            ((TrailerEntity)oldTrailer).resetPullingOrMaybeTrailer();
                        }
                        trailer.setPullingOrMaybeTrailer(entity);
                    }
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
