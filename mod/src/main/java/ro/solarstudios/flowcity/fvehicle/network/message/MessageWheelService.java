package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import io.netty.handler.codec.DecoderException;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MessageWheelService(UUID vehicleId, int slot, boolean install) {
    public void encode(FriendlyByteBuf out) {
        out.writeUUID(this.vehicleId);
        out.writeInt(this.slot);
        out.writeBoolean(this.install);
    }

    public static MessageWheelService decode(FriendlyByteBuf in) {
        if (in.readableBytes() != 21) {
            throw new DecoderException("Invalid wheel service length");
        }
        UUID id = in.readUUID();
        int slot = in.readInt();
        short mode = in.readUnsignedByte();
        if (slot < 0 || mode > 1) {
            throw new DecoderException("Invalid wheel service target");
        }
        return new MessageWheelService(id, slot, mode == 1);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            ctx.enqueueWork(() -> {
                Entity patt1472$temp = player.serverLevel().getEntity(this.vehicleId);
                if (patt1472$temp instanceof WheeledVehicleEntity) {
                    WheeledVehicleEntity vehicle = (WheeledVehicleEntity)patt1472$temp;
                    vehicle.serviceWheel(player, this.slot, this.install);
                }
            });
        }
        ctx.setPacketHandled(true);
    }
}
