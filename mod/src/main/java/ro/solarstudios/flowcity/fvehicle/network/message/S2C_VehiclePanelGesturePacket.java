package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.animation.VehiclePanelClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record S2C_VehiclePanelGesturePacket(int playerEntityId, int vehicleEntityId, VehiclePanelGestureType gestureType, boolean opening, boolean exitPush, boolean seatedInside, float localTargetX, float localTargetY, float localTargetZ) {
    public static final float MAX_LOCAL_COORD = 16.0f;
    private static final int MIN_PAYLOAD_BYTES = 15;
    private static final VehiclePanelGestureType[] GESTURE_TYPES = VehiclePanelGestureType.values();

    public static void encode(S2C_VehiclePanelGesturePacket message, FriendlyByteBuf out) {
        out.writeVarInt(message.playerEntityId);
        out.writeVarInt(message.vehicleEntityId);
        int flags = (message.opening ? 1 : 0) | (message.exitPush ? 2 : 0) | (message.seatedInside ? 4 : 0) | (message.gestureType.ordinal() & 0x1F) << 3;
        out.writeByte(flags);
        out.writeFloat(message.localTargetX);
        out.writeFloat(message.localTargetY);
        out.writeFloat(message.localTargetZ);
    }

    public static S2C_VehiclePanelGesturePacket decode(FriendlyByteBuf in) {
        if (in.readableBytes() < 15) {
            throw new DecoderException("Truncated S2C_VehiclePanelGesturePacket payload");
        }
        int playerId = in.readVarInt();
        int vehicleId = in.readVarInt();
        if (playerId <= 0 || vehicleId <= 0) {
            throw new DecoderException("Invalid entity IDs in S2C_VehiclePanelGesturePacket");
        }
        if (in.readableBytes() != 13) {
            throw new DecoderException("Invalid trailing bytes in S2C_VehiclePanelGesturePacket: " + in.readableBytes());
        }
        short flags = in.readUnsignedByte();
        boolean opening = (flags & 1) != 0;
        boolean exitPush = (flags & 2) != 0;
        boolean seatedInside = (flags & 4) != 0;
        int ordinal = flags >>> 3 & 0x1F;
        if (ordinal < 0 || ordinal >= GESTURE_TYPES.length) {
            throw new DecoderException("Invalid VehiclePanelGestureType ordinal: " + ordinal);
        }
        float lx = in.readFloat();
        float ly = in.readFloat();
        float lz = in.readFloat();
        if (S2C_VehiclePanelGesturePacket.isValidLocalCoord(lx) && S2C_VehiclePanelGesturePacket.isValidLocalCoord(ly) && S2C_VehiclePanelGesturePacket.isValidLocalCoord(lz)) {
            return new S2C_VehiclePanelGesturePacket(playerId, vehicleId, GESTURE_TYPES[ordinal], opening, exitPush, seatedInside, lx, ly, lz);
        }
        throw new DecoderException("Non-finite or out-of-range local target in S2C_VehiclePanelGesturePacket");
    }

    private static boolean isValidLocalCoord(float value) {
        return Float.isFinite(value) && Math.abs(value) <= 16.0f;
    }

    public static void handle(S2C_VehiclePanelGesturePacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> VehiclePanelClientAnimator.handleGesturePacket(message)));
        }
        ctx.setPacketHandled(true);
    }

    public static void broadcast(@Nullable ServerPlayer actor, @Nullable VehicleEntity vehicle, VehiclePanelGestureType gestureType, boolean opening, boolean exitPush, boolean seatedInside, Vec3 localTarget) {
        if (actor != null && vehicle != null && !actor.level().isClientSide() && PacketHandler.instance != null) {
            Vec3 safe = VehiclePanelGestureType.clampLocalTarget(localTarget);
            S2C_VehiclePanelGesturePacket packet = new S2C_VehiclePanelGesturePacket(actor.getId(), vehicle.getId(), gestureType, opening, exitPush, seatedInside, (float)safe.x, (float)safe.y, (float)safe.z);
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> actor), packet);
            return;
        }
    }
}
