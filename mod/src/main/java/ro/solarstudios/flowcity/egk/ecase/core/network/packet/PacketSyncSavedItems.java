package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;

public class PacketSyncSavedItems {
    private final List<SavedItem> savedItems;

    public PacketSyncSavedItems(List<SavedItem> savedItems) {
        this.savedItems = savedItems;
    }

    public PacketSyncSavedItems(FriendlyByteBuf buf) {
        this.savedItems = new ArrayList<SavedItem>();
        int count = buf.readInt();
        int i = 0;
        while (i < count) {
            int id = buf.readInt();
            ItemStack stack = buf.readItem();
            this.savedItems.add(new SavedItem(id, stack));
            ++i;
        }
        return;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.savedItems.size());
        Iterator<SavedItem> iterator = this.savedItems.iterator();
        while (iterator.hasNext()) {
            SavedItem saved = iterator.next();
            buf.writeInt(saved.getId());
            buf.writeItem(saved.getItemStack());
        }
        return;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.handleSyncSavedItems(this.savedItems)));
        ctx.get().setPacketHandled(true);
    }

    public static void syncToAllAdmins(MinecraftServer server) {
        PacketSyncSavedItems syncPacket = new PacketSyncSavedItems(CrateManager.getSavedItems());
        Iterator iterator = server.getPlayerList().getPlayers().iterator();
        while (iterator.hasNext()) {
            ServerPlayer player = (ServerPlayer)iterator.next();
            if (!player.hasPermissions(2)) continue;
            ModNetwork.sendToPlayer(syncPacket, player);
        }
        return;
    }
}
