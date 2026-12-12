package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

public class MessageHitchTrailer
implements IMessage<MessageHitchTrailer> {
    private boolean hitch;

    public MessageHitchTrailer() {
    }

    public MessageHitchTrailer(boolean hitch) {
        this.hitch = hitch;
    }

    @Override
    public void encode(MessageHitchTrailer message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.hitch);
    }

    @Override
    public MessageHitchTrailer decode(FriendlyByteBuf buffer) {
        return new MessageHitchTrailer(buffer.readBoolean());
    }

    @Override
    public void handle(MessageHitchTrailer message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null) {
                if (!(player.getVehicle() instanceof VehicleEntity)) {
                    return;
                }
                VehicleEntity vehicle = (VehicleEntity)player.getVehicle();
                if (!vehicle.canTowTrailer()) {
                    return;
                }
                if (!message.hitch) {
                    if (vehicle.getTrailer() != null) {
                        vehicle.setTrailerAndPulling(null);
                        player.level().playSound(null, vehicle.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
                    }
                } else {
                    VehicleProperties properties = vehicle.getProperties();
                    Vec3 vehicleVec = vehicle.position();
                    Vec3 towBarVec = properties.getTowBarPosition();
                    towBarVec = new Vec3(towBarVec.x * 0.0625, towBarVec.y * 0.0625, towBarVec.z * 0.0625 + properties.getBodyPosition().getZ());
                    if (vehicle instanceof LandVehicleEntity) {
                        LandVehicleEntity landVehicle = (LandVehicleEntity)vehicle;
                        vehicleVec = vehicleVec.add(towBarVec.yRot((float)Math.toRadians(-vehicle.getYRot() + landVehicle.additionalYaw)));
                    } else {
                        vehicleVec = vehicleVec.add(towBarVec.yRot((float)Math.toRadians(-vehicle.getYRot())));
                    }
                    AABB towBarBox = new AABB(vehicleVec.x, vehicleVec.y, vehicleVec.z, vehicleVec.x, vehicleVec.y, vehicleVec.z).inflate(0.25);
                    var trailers = player.level().getEntitiesOfClass(TrailerEntity.class, vehicle.getBoundingBox().inflate(5.0), input -> input.getPullingEntity() == null || input.getPullingEntity() == player);
                    for (TrailerEntity trailer : (Iterable<TrailerEntity>)(Iterable)trailers) {
                        if (trailer.getPullingEntity() != null && trailer.getPullingEntity() != player) continue;
                        Vec3 trailerVec = trailer.position();
                        Vec3 hitchVec = new Vec3(0.0, 0.0, -trailer.getHitchOffset() / 16.0);
                        trailerVec = trailerVec.add(hitchVec.yRot((float)Math.toRadians(-trailer.getYRot())));
                        AABB hitchBox = new AABB(trailerVec.x, trailerVec.y, trailerVec.z, trailerVec.x, trailerVec.y, trailerVec.z).inflate(0.25);
                        if (!towBarBox.intersects(hitchBox)) continue;
                        vehicle.setTrailerAndPulling(trailer);
                        player.level().playSound(null, vehicle.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.0f, 1.5f);
                        return;
                    }
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
