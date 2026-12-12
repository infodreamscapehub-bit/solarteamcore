package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ClientPacketHandler;

public class OpenLootScreenPacket {
    private final List<ItemStack> loots = new ArrayList<ItemStack>();

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public OpenLootScreenPacket() {
        ItemStack[] itemStackArray = ModCommands.customLoots;
        synchronized (ModCommands.customLoots) {
            for (int i = 0; i < 5; ++i) {
                this.loots.add(ModCommands.customLoots[i].copy());
            }
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return;
        }
    }

    public OpenLootScreenPacket(FriendlyByteBuf buf) {
        for (int i = 0; i < 5; ++i) {
            this.loots.add(buf.readItem());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        for (int i = 0; i < 5; ++i) {
            buf.writeItem(this.loots.get(i));
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandler.handleOpenLootScreen(this.loots)));
        context.setPacketHandled(true);
        return true;
    }
}
