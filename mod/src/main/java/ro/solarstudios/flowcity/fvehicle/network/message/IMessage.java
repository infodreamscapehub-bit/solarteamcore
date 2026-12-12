package ro.solarstudios.flowcity.fvehicle.network.message;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public interface IMessage<T> {
    public void encode(T var1, FriendlyByteBuf var2);

    public T decode(FriendlyByteBuf var1);

    public void handle(T var1, Supplier<NetworkEvent.Context> var2);

    public static void enqueueTask(Supplier<NetworkEvent.Context> supplier, Runnable runnable) {
        supplier.get().enqueueWork(runnable);
        supplier.get().setPacketHandled(true);
    }
}
