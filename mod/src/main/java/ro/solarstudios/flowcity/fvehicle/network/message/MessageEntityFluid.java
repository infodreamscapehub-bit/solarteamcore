package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.client.network.ClientPlayHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public class MessageEntityFluid
implements IMessage<MessageEntityFluid> {
    private int entityId;
    private FluidStack stack;

    public MessageEntityFluid() {
    }

    public MessageEntityFluid(int entityId, FluidStack stack) {
        this.entityId = entityId;
        this.stack = stack;
    }

    @Override
    public void encode(MessageEntityFluid message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeNbt(message.stack.writeToNBT(new CompoundTag()));
    }

    @Override
    public MessageEntityFluid decode(FriendlyByteBuf buffer) {
        return new MessageEntityFluid(buffer.readInt(), FluidStack.loadFluidStackFromNBT((CompoundTag)buffer.readNbt()));
    }

    @Override
    public void handle(MessageEntityFluid message, Supplier<NetworkEvent.Context> supplier) {
        if (supplier.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            IMessage.enqueueTask(supplier, () -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPlayHandler.handleEntityFluid(message)));
        }
    }

    public int getEntityId() {
        return this.entityId;
    }

    public FluidStack getStack() {
        return this.stack;
    }
}
