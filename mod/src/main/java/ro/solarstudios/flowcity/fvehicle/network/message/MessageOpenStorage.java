package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IAttachableChest;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public class MessageOpenStorage
implements IMessage<MessageOpenStorage> {
    private int entityId;

    public MessageOpenStorage() {
    }

    public MessageOpenStorage(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void encode(MessageOpenStorage message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessageOpenStorage decode(FriendlyByteBuf buffer) {
        return new MessageOpenStorage(buffer.readInt());
    }

    @Override
    public void handle(MessageOpenStorage message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null) {
                if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
                    return;
                }
                Level world = player.level();
                Entity targetEntity = world.getEntity(message.entityId);
                if (targetEntity instanceof IStorage) {
                    if (targetEntity instanceof AmbulanceEntity) {
                        return;
                    }
                    if (targetEntity.getPersistentData().getBoolean("DriveSchoolVehicle")) {
                        UUID studentUuid;
                        UUID uUID = studentUuid = targetEntity.getPersistentData().contains("StudentUuid") ? targetEntity.getPersistentData().getUUID("StudentUuid") : null;
                        if (!player.getUUID().equals(studentUuid) && !player.hasPermissions(2)) {
                            return;
                        }
                    }
                    IStorage storage = (IStorage)targetEntity;
                    float reachDistance = (float)player.getAttribute((Attribute)ForgeMod.ENTITY_REACH.get()).getValue();
                    if (player.distanceTo(targetEntity) < reachDistance) {
                        if (targetEntity instanceof IAttachableChest) {
                            IAttachableChest attachableChest = (IAttachableChest)targetEntity;
                            if (attachableChest.hasChest()) {
                                ItemStack stack = player.getInventory().getSelected();
                                if (stack.getItem() == ModItems.WRENCH.get()) {
                                    ((IAttachableChest)targetEntity).removeChest();
                                } else {
                                    NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)storage.getStorageContainerProvider(), buffer -> buffer.writeVarInt(message.entityId));
                                }
                            }
                        } else {
                            NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)storage.getStorageContainerProvider(), buffer -> buffer.writeVarInt(message.entityId));
                        }
                    }
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
