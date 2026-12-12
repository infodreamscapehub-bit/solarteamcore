package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import io.netty.handler.codec.DecoderException;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MessageTireRepairPlug(UUID vehicleId, int slot) {
    public void encode(FriendlyByteBuf out) {
        out.writeUUID(this.vehicleId);
        out.writeInt(this.slot);
    }

    public static MessageTireRepairPlug decode(FriendlyByteBuf in) {
        if (in.readableBytes() != 20) {
            throw new DecoderException("Invalid tire repair plug message length");
        }
        UUID id = in.readUUID();
        int slot = in.readInt();
        if (slot < 0) {
            throw new DecoderException("Invalid tire repair plug wheel slot");
        }
        return new MessageTireRepairPlug(id, slot);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            ctx.enqueueWork(() -> {
                Entity patt1544$temp = player.serverLevel().getEntity(this.vehicleId);
                if (patt1544$temp instanceof WheeledVehicleEntity) {
                    WheeledVehicleEntity vehicle = (WheeledVehicleEntity)patt1544$temp;
                    TireRepairKitEntity kit = TireRepairKitEntity.findCarriedBy((Player)player);
                    if (kit != null) {
                        kit.beginInflation(player, vehicle, this.slot);
                    }
                }
            });
        }
        ctx.setPacketHandled(true);
    }
}
