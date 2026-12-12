package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleStandClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record S2C_MotorcycleStandAnimPacket(int actorEntityId, int vehicleEntityId, byte mode, byte sideSign, int durationTicks) {
    public static final byte MODE_STOP = 0;
    public static final byte MODE_INSTALL = 1;
    public static final byte MODE_REMOVE = 2;
    private static final int MAX_DURATION_TICKS = 240;
    private static final int MIN_TAIL_BYTES = 4;

    public static void encode(S2C_MotorcycleStandAnimPacket message, FriendlyByteBuf out) {
        out.writeVarInt(message.actorEntityId);
        out.writeVarInt(message.vehicleEntityId);
        out.writeByte((int)message.mode);
        out.writeByte((int)message.sideSign);
        out.writeVarInt(message.durationTicks);
    }

    public static S2C_MotorcycleStandAnimPacket decode(FriendlyByteBuf in) {
        if (in.readableBytes() < 5) {
            throw new DecoderException("Truncated S2C_MotorcycleStandAnimPacket payload");
        }
        int actorId = in.readVarInt();
        int vehicleId = in.readVarInt();
        if (actorId <= 0 || vehicleId <= 0) {
            throw new DecoderException("Invalid entity IDs in S2C_MotorcycleStandAnimPacket");
        }
        if (in.readableBytes() < 3) {
            throw new DecoderException("Truncated S2C_MotorcycleStandAnimPacket tail");
        }
        byte mode = in.readByte();
        if (mode < 0 || mode > 2) {
            throw new DecoderException("Invalid mode in S2C_MotorcycleStandAnimPacket: " + mode);
        }
        byte sideSign = in.readByte();
        if (sideSign != -1 && sideSign != 1) {
            throw new DecoderException("Invalid sideSign in S2C_MotorcycleStandAnimPacket: " + sideSign);
        }
        int durationTicks = in.readVarInt();
        if (durationTicks < 0 || durationTicks > 240) {
            throw new DecoderException("Invalid durationTicks in S2C_MotorcycleStandAnimPacket: " + durationTicks);
        }
        if (in.readableBytes() != 0) {
            throw new DecoderException("Trailing bytes in S2C_MotorcycleStandAnimPacket: " + in.readableBytes());
        }
        return new S2C_MotorcycleStandAnimPacket(actorId, vehicleId, mode, sideSign, durationTicks);
    }

    public static void handle(S2C_MotorcycleStandAnimPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> MotorcycleStandClientAnimator.handleAnimPacket(message)));
        }
        ctx.setPacketHandled(true);
    }

    public static void broadcast(@Nullable ServerPlayer actor, @Nullable MotorcycleEntity vehicle, byte mode, int sideSign, int durationTicks) {
        if (vehicle == null || vehicle.level().isClientSide() || PacketHandler.instance == null) {
            return;
        }
        int actorId = actor != null ? actor.getId() : 1;
        byte normalizedSide = sideSign < 0 ? (byte)-1 : 1;
        S2C_MotorcycleStandAnimPacket packet = new S2C_MotorcycleStandAnimPacket(actorId, vehicle.getId(), mode, normalizedSide, Math.max(0, Math.min(240, durationTicks)));
        if (actor != null) {
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor), packet);
        } else {
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY.with(() -> vehicle), packet);
        }
    }
}
