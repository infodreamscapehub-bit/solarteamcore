package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import io.netty.handler.codec.DecoderException;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MessageAmbulanceControl(UUID vehicleId, AmbulanceControl part, boolean enabled) {
    private static final AmbulanceControl[] CONTROLS = AmbulanceControl.values();

    public void encode(FriendlyByteBuf out) {
        out.writeUUID(this.vehicleId);
        out.writeByte(this.part.ordinal());
        out.writeBoolean(this.enabled);
    }

    public static MessageAmbulanceControl decode(FriendlyByteBuf in) {
        if (in.readableBytes() != 18) {
            throw new DecoderException("Invalid ambulance control length");
        }
        UUID id = in.readUUID();
        short index = in.readUnsignedByte();
        short state = in.readUnsignedByte();
        if (index >= CONTROLS.length || state > 1) {
            throw new DecoderException("Invalid ambulance control");
        }
        return new MessageAmbulanceControl(id, CONTROLS[index], state == 1);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            context.enqueueWork(() -> {
                Entity patt1804$temp = player.serverLevel().getEntity(this.vehicleId);
                if (patt1804$temp instanceof AmbulanceEntity) {
                    AmbulanceEntity ambulance = (AmbulanceEntity)patt1804$temp;
                    ambulance.useControl(player, this.part, this.enabled);
                }
            });
        }
        context.setPacketHandled(true);
    }
}
