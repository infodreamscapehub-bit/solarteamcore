package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IAttachableChest;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkEvent;

public class MessageAttachChest
implements IMessage<MessageAttachChest> {
    private int entityId;

    public MessageAttachChest() {
    }

    public MessageAttachChest(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void encode(MessageAttachChest message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessageAttachChest decode(FriendlyByteBuf buffer) {
        return new MessageAttachChest(buffer.readInt());
    }

    @Override
    public void handle(MessageAttachChest message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            Level world;
            Entity targetEntity;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && (targetEntity = (world = player.level()).getEntity(message.entityId)) instanceof IAttachableChest) {
                ItemStack stack;
                IAttachableChest attachableChest;
                float reachDistance = (float)player.getAttribute((Attribute)ForgeMod.ENTITY_REACH.get()).getValue();
                if (player.distanceTo(targetEntity) < reachDistance && !(attachableChest = (IAttachableChest)targetEntity).hasChest() && !(stack = player.getInventory().getSelected()).isEmpty() && stack.getItem() == Items.CHEST) {
                    attachableChest.attachChest(stack);
                    world.playSound(null, targetEntity.getX(), targetEntity.getY(), targetEntity.getZ(), SoundType.WOOD.getPlaceSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
