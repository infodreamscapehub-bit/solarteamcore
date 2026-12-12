package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.item.TireRepairKitItem;
import io.netty.handler.codec.DecoderException;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MessageTireRepairStart(UUID vehicleId, int slot) {
    public void encode(FriendlyByteBuf out) {
        out.writeUUID(this.vehicleId);
        out.writeInt(this.slot);
    }

    public static MessageTireRepairStart decode(FriendlyByteBuf in) {
        if (in.readableBytes() != 20) {
            throw new DecoderException("Invalid tire repair start message length");
        }
        UUID id = in.readUUID();
        int slot = in.readInt();
        if (slot < 0) {
            throw new DecoderException("Invalid tire repair start wheel slot");
        }
        return new MessageTireRepairStart(id, slot);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ServerPlayer player = ctx.getSender();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            ctx.enqueueWork(() -> {
                Entity patt1709$temp = player.serverLevel().getEntity(this.vehicleId);
                if (patt1709$temp instanceof WheeledVehicleEntity) {
                    InteractionHand hand;
                    WheeledVehicleEntity vehicle = (WheeledVehicleEntity)patt1709$temp;
                    Object object = player.getMainHandItem().getItem() instanceof TireRepairKitItem ? InteractionHand.MAIN_HAND : (hand = player.getOffhandItem().getItem() instanceof TireRepairKitItem ? InteractionHand.OFF_HAND : null);
                    if (hand == null) {
                        return;
                    }
                    ItemStack stack = player.getItemInHand(hand);
                    TireRepairKitEntity.startRepairSequence(player, stack, vehicle, this.slot, null);
                }
            });
        }
        ctx.setPacketHandled(true);
    }
}
