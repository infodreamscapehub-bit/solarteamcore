package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleActions;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDacia1310V2Action;
import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MessageVehiclePanelAction(int entityId, MessageDacia1310V2Action.Action action) {
    public static final int PAYLOAD_BYTES = 5;

    public void encode(FriendlyByteBuf buffer) {
        if (this.action == null) {
            throw new IllegalArgumentException("Action must not be null");
        }
        buffer.writeInt(this.entityId);
        buffer.writeByte(this.action.ordinal());
    }

    public static MessageVehiclePanelAction decode(FriendlyByteBuf buffer) {
        if (buffer.readableBytes() != 5) {
            throw new DecoderException("Invalid vehicle panel action length: " + buffer.readableBytes());
        }
        int id = buffer.readInt();
        short rawOrd = buffer.readUnsignedByte();
        MessageDacia1310V2Action.Action action = MessageDacia1310V2Action.Action.byId(rawOrd);
        if (action == null) {
            throw new DecoderException("Invalid vehicle panel action ordinal: " + rawOrd);
        }
        return new MessageVehiclePanelAction(id, action);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            ctx.enqueueWork(() -> {
                Entity rawEntity = player.level().getEntity(this.entityId);
                if (rawEntity instanceof ArticulatedVehicleEntity) {
                    ArticulatedVehicleEntity vehicle = (ArticulatedVehicleEntity)rawEntity;
                    ArticulatedVehicleActions.handleServerAction(player, vehicle, this.action, player.level().getGameTime());
                }
            });
        }
        ctx.setPacketHandled(true);
    }
}
