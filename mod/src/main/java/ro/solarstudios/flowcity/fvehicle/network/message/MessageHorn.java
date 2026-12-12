package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public class MessageHorn
implements IMessage<MessageHorn> {
    private boolean horn;

    public MessageHorn() {
    }

    public MessageHorn(boolean horn) {
        this.horn = horn;
    }

    @Override
    public void encode(MessageHorn message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.horn);
    }

    @Override
    public MessageHorn decode(FriendlyByteBuf buffer) {
        return new MessageHorn(buffer.readBoolean());
    }

    @Override
    public void handle(MessageHorn message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Entity riding;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (riding = player.getVehicle()) instanceof PoweredVehicleEntity) {
                PoweredVehicleEntity vehicle = (PoweredVehicleEntity)riding;
                ItemStack hornStack = vehicle.getHornStack();
                if (!hornStack.isEmpty() && hornStack.getItem() instanceof HornItem) {
                    if (message.horn) {
                        if (!vehicle.prevHornPressed && vehicle.hornCooldown == 0) {
                            SoundEvent sound = ((HornItem)hornStack.getItem()).getSound();
                            vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), sound, SoundSource.NEUTRAL, 1.0f, 1.0f);
                            vehicle.hornCooldown = 20;
                        }
                        vehicle.prevHornPressed = true;
                    } else {
                        vehicle.prevHornPressed = false;
                    }
                } else {
                    vehicle.setHorn(message.horn);
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
