package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import io.netty.handler.codec.DecoderException;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public class MessageSiren
implements IMessage<MessageSiren> {
    private static final String LAST_SIREN_TOGGLE = "vehicle.sirenToggleTick";
    private boolean siren;

    public MessageSiren() {
    }

    public MessageSiren(boolean siren) {
        this.siren = siren;
    }

    public boolean isSiren() {
        return this.siren;
    }

    @Override
    public void encode(MessageSiren message, FriendlyByteBuf buffer) {
        buffer.writeByte(message.siren ? 1 : 0);
    }

    @Override
    public MessageSiren decode(FriendlyByteBuf buffer) {
        if (buffer.readableBytes() != 1) {
            throw new DecoderException("Invalid siren packet length");
        }
        short state = buffer.readUnsignedByte();
        if (state > 1) {
            throw new DecoderException("Invalid siren state");
        }
        return new MessageSiren(state == 1);
    }

    @Override
    public void handle(MessageSiren message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (context.getDirection() == NetworkDirection.PLAY_TO_SERVER && player != null) {
            context.enqueueWork(() -> {
                PoweredVehicleEntity vehicle;
                if (!player.isAlive() || player.isSpectator()) {
                    return;
                }
                Entity riding = player.getVehicle();
                if (riding instanceof PoweredVehicleEntity && (vehicle = (PoweredVehicleEntity)riding).isAlive() && !vehicle.isRemoved() && !vehicle.isAdminLocked() && vehicle.getSirenSound() != null && vehicle.canOperateSiren((Player)player) && !GarageManager.isVehiclePendingDespawn((Entity)vehicle)) {
                    long tick = player.level().getGameTime();
                    CompoundTag data = player.getPersistentData();
                    if (data.contains(LAST_SIREN_TOGGLE) && tick >= data.getLong(LAST_SIREN_TOGGLE) && tick - data.getLong(LAST_SIREN_TOGGLE) < 2L) {
                        return;
                    }
                    data.putLong(LAST_SIREN_TOGGLE, tick);
                    vehicle.setSirenFromToggle(message.siren);
                }
            });
        }
        context.setPacketHandled(true);
    }
}
