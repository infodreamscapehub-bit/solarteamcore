package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands;

public class SetLootPacket {
    private final int typeIndex;
    private final ItemStack stack;

    public SetLootPacket(int typeIndex, ItemStack stack) {
        this.typeIndex = typeIndex;
        this.stack = stack;
    }

    public SetLootPacket(FriendlyByteBuf buf) {
        this.typeIndex = buf.readInt();
        this.stack = buf.readItem();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.typeIndex);
        buf.writeItem(this.stack);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() == null || !context.getSender().hasPermissions(2) || this.typeIndex < 0 || this.typeIndex >= 5) return;
            ItemStack[] itemStackArray = ModCommands.customLoots;
            synchronized (ModCommands.customLoots) {
                ModCommands.customLoots[this.typeIndex] = this.stack.copy();
                // ** MonitorExit[var2_2] (shouldn't be in output)
                EonLocationManager.saveLoot();
                return;
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
