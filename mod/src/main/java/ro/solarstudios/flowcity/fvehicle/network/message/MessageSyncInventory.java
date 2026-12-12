package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.network.ClientPlayHandler;
import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public class MessageSyncInventory
implements IMessage<MessageSyncInventory> {
    private int entityId;
    private CompoundTag compound;

    public MessageSyncInventory() {
    }

    public MessageSyncInventory(int entityId, StorageInventory storageInventory) {
        this.entityId = entityId;
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", (Tag)storageInventory.createTag());
        this.compound = tag;
    }

    private MessageSyncInventory(int entityId, CompoundTag compound) {
        this.entityId = entityId;
        this.compound = compound;
    }

    @Override
    public void encode(MessageSyncInventory message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeNbt(message.compound);
    }

    @Override
    public MessageSyncInventory decode(FriendlyByteBuf buffer) {
        return new MessageSyncInventory(buffer.readInt(), buffer.readNbt());
    }

    @Override
    public void handle(MessageSyncInventory message, Supplier<NetworkEvent.Context> supplier) {
        if (supplier.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            IMessage.enqueueTask(supplier, () -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPlayHandler.handleSyncInventory(message)));
        }
    }

    public int getEntityId() {
        return this.entityId;
    }

    public CompoundTag getCompound() {
        return this.compound;
    }
}
