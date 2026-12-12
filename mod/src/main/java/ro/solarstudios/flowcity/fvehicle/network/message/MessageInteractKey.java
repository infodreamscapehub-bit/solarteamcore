package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public class MessageInteractKey
implements IMessage<MessageInteractKey> {
    private int entityId;

    public MessageInteractKey() {
    }

    public MessageInteractKey(Entity targetEntity) {
        this.entityId = targetEntity.getId();
    }

    private MessageInteractKey(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void encode(MessageInteractKey message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessageInteractKey decode(FriendlyByteBuf buffer) {
        return new MessageInteractKey(buffer.readInt());
    }

    @Override
    public void handle(MessageInteractKey message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null) {
                if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
                    return;
                }
                Entity targetEntity = player.level().getEntity(message.entityId);
                if (targetEntity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity poweredVehicle = (PoweredVehicleEntity)targetEntity;
                    if (player.distanceToSqr((Entity)poweredVehicle) >= 64.0) {
                        return;
                    }
                    if (poweredVehicle.getPersistentData().getBoolean("DriveSchoolVehicle")) {
                        UUID studentUuid;
                        UUID uUID = studentUuid = poweredVehicle.getPersistentData().contains("StudentUuid") ? poweredVehicle.getPersistentData().getUUID("StudentUuid") : null;
                        if (!player.getUUID().equals(studentUuid) && !player.hasPermissions(2)) {
                            return;
                        }
                    }
                    if (poweredVehicle.isKeyNeeded()) {
                        ItemStack stack = player.getMainHandItem();
                        if (!stack.isEmpty() && stack.getItem() == ModItems.WRENCH.get()) {
                            if (poweredVehicle.isOwner((Player)player)) {
                                poweredVehicle.ejectKey();
                                poweredVehicle.setKeyNeeded(false);
                                CommonUtils.sendInfoMessage((Player)player, "vehicle.status.key_removed");
                            } else {
                                CommonUtils.sendInfoMessage((Player)player, "vehicle.status.invalid_owner");
                            }
                            return;
                        }
                        if (poweredVehicle.getKeyStack().isEmpty()) {
                            if (!stack.isEmpty() && stack.getItem() == ModItems.KEY1.get()) {
                                UUID keyUuid = CommonUtils.getOrCreateStackTag(stack).getUUID("VehicleId");
                                if (poweredVehicle.getUUID().equals(keyUuid)) {
                                    poweredVehicle.setKeyStack(stack.copy());
                                    player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                                } else {
                                    CommonUtils.sendInfoMessage((Player)player, "vehicle.status.key_invalid");
                                }
                            }
                        } else if (poweredVehicle.isOwner((Player)player) || poweredVehicle.hasPassenger((Entity)player)) {
                            poweredVehicle.ejectKey();
                        } else {
                            CommonUtils.sendInfoMessage((Player)player, "vehicle.status.invalid_owner");
                        }
                    }
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
