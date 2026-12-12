package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleMountClientAnimator;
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

public record S2C_MotorcycleMountAnimPacket(int actorEntityId, int vehicleEntityId, byte mode, byte seatIndex, byte sideSign, int durationTicks, float targetLocalLeft, float targetLocalUp, float targetLocalFwd) {
    public static final byte MODE_STOP = 0;
    public static final byte MODE_MOUNT = 1;
    public static final byte MODE_DISMOUNT = 2;
    public static final byte MODE_COMPLETE = 3;
    public static final byte MODE_BRAKE_FOR_DISMOUNT = 4;
    public static final int MAX_DURATION_TICKS = 120;
    public static final float MAX_LOCAL_OFFSET = 6.0f;

    public static void encode(S2C_MotorcycleMountAnimPacket message, FriendlyByteBuf out) {
        out.writeVarInt(message.actorEntityId);
        out.writeVarInt(message.vehicleEntityId);
        out.writeByte((int)message.mode);
        out.writeByte((int)message.seatIndex);
        out.writeByte((int)message.sideSign);
        out.writeVarInt(message.durationTicks);
        out.writeFloat(message.targetLocalLeft);
        out.writeFloat(message.targetLocalUp);
        out.writeFloat(message.targetLocalFwd);
    }

    public static S2C_MotorcycleMountAnimPacket decode(FriendlyByteBuf in) {
        if (in.readableBytes() < 18) {
            throw new DecoderException("Truncated S2C_MotorcycleMountAnimPacket payload");
        }
        int actorId = in.readVarInt();
        int vehicleId = in.readVarInt();
        if (actorId <= 0 || vehicleId <= 0) {
            throw new DecoderException("Invalid entity IDs in S2C_MotorcycleMountAnimPacket");
        }
        if (in.readableBytes() < 16) {
            throw new DecoderException("Truncated S2C_MotorcycleMountAnimPacket tail");
        }
        byte mode = in.readByte();
        if (mode < 0 || mode > 4) {
            throw new DecoderException("Invalid mode in S2C_MotorcycleMountAnimPacket: " + mode);
        }
        byte seatIndex = in.readByte();
        if (seatIndex < 0 || seatIndex > 1) {
            throw new DecoderException("Invalid seatIndex in S2C_MotorcycleMountAnimPacket: " + seatIndex);
        }
        byte sideSign = in.readByte();
        if (sideSign != -1 && sideSign != 1) {
            throw new DecoderException("Invalid sideSign in S2C_MotorcycleMountAnimPacket: " + sideSign);
        }
        int durationTicks = in.readVarInt();
        if (durationTicks < 0 || durationTicks > 120) {
            throw new DecoderException("Invalid durationTicks in S2C_MotorcycleMountAnimPacket: " + durationTicks);
        }
        if (in.readableBytes() != 12) {
            throw new DecoderException("Invalid offset payload size in S2C_MotorcycleMountAnimPacket: " + in.readableBytes());
        }
        float localLeft = in.readFloat();
        float localUp = in.readFloat();
        float localFwd = in.readFloat();
        if (S2C_MotorcycleMountAnimPacket.isValidOffset(localLeft) && S2C_MotorcycleMountAnimPacket.isValidOffset(localUp) && S2C_MotorcycleMountAnimPacket.isValidOffset(localFwd)) {
            return new S2C_MotorcycleMountAnimPacket(actorId, vehicleId, mode, seatIndex, sideSign, durationTicks, localLeft, localUp, localFwd);
        }
        throw new DecoderException("Non-finite or out-of-range local offset in S2C_MotorcycleMountAnimPacket");
    }

    private static boolean isValidOffset(float value) {
        return Float.isFinite(value) && Math.abs(value) <= 6.0f;
    }

    private static float clampOffset(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(-6.0f, Math.min(6.0f, value));
    }

    public static void handle(S2C_MotorcycleMountAnimPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientOnly.handle(message)));
        }
        ctx.setPacketHandled(true);
    }

    public static void broadcast(@Nullable ServerPlayer actor, @Nullable MotorcycleEntity vehicle, byte mode, int seatIndex, int sideSign, int durationTicks, float targetLocalLeft, float targetLocalUp, float targetLocalFwd) {
        if (vehicle == null || vehicle.level().isClientSide() || PacketHandler.instance == null) {
            return;
        }
        int actorId = actor != null ? actor.getId() : 1;
        byte normalizedSeat = (byte)Math.max(0, Math.min(1, seatIndex));
        byte normalizedSide = sideSign < 0 ? (byte)-1 : 1;
        int clampedDuration = Math.max(0, Math.min(120, durationTicks));
        S2C_MotorcycleMountAnimPacket packet = new S2C_MotorcycleMountAnimPacket(actorId, vehicle.getId(), mode, normalizedSeat, normalizedSide, clampedDuration, S2C_MotorcycleMountAnimPacket.clampOffset(targetLocalLeft), S2C_MotorcycleMountAnimPacket.clampOffset(targetLocalUp), S2C_MotorcycleMountAnimPacket.clampOffset(targetLocalFwd));
        if (actor != null) {
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor), packet);
        } else {
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY.with(() -> vehicle), packet);
        }
    }

    private static final class ClientOnly {
        private ClientOnly() {
        }

        private static void handle(S2C_MotorcycleMountAnimPacket packet) {
            MotorcycleMountClientAnimator.handleAnimPacket(packet);
        }
    }
}
