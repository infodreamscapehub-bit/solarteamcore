package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.common.entity.HeldVehicleDataHandler;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

public class MessageThrowVehicle
implements IMessage<MessageThrowVehicle> {
    @Override
    public void encode(MessageThrowVehicle message, FriendlyByteBuf buffer) {
    }

    @Override
    public MessageThrowVehicle decode(FriendlyByteBuf buffer) {
        return new MessageThrowVehicle();
    }

    @Override
    public void handle(MessageThrowVehicle message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed"))) {
                return;
            }
            if (player != null && player.isCrouching()) {
                if (!HeldVehicleDataHandler.isHoldingVehicle((Player)player)) {
                    return;
                }
                CompoundTag heldTag = HeldVehicleDataHandler.getHeldVehicle((Player)player);
                Optional optional = EntityType.byString((String)heldTag.getString("id"));
                if (!optional.isPresent()) {
                    return;
                }
                EntityType entityType = (EntityType)optional.get();
                Entity entity = entityType.create(player.level());
                if (entity instanceof VehicleEntity) {
                    entity.load(heldTag);
                    HeldVehicleDataHandler.setHeldVehicle((Player)player, new CompoundTag());
                    float rotation = (player.getYHeadRot() + 90.0f) % 360.0f;
                    Vec3 heldOffset = ((VehicleEntity)entity).getProperties().getHeldOffset().yRot((float)Math.toRadians(-player.getYHeadRot()));
                    Vec3 lookVec = player.getLookAngle();
                    double posX = player.getX();
                    double posY = player.getY() + (double)player.getEyeHeight();
                    double posZ = player.getZ();
                    entity.absMoveTo(posX + heldOffset.x * 0.0625, posY + heldOffset.y * 0.0625, posZ + heldOffset.z * 0.0625, rotation, 0.0f);
                    Vec3 motion = entity.getDeltaMovement();
                    entity.setDeltaMovement(motion.x() + lookVec.x, motion.y() + lookVec.y, motion.z() + lookVec.z);
                    entity.fallDistance = 0.0f;
                    player.level().addFreshEntity(entity);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_PICK_UP.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
