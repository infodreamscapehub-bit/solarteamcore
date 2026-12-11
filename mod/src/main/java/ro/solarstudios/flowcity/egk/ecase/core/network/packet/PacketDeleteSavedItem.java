package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketSyncSavedItems;

public class PacketDeleteSavedItem {
    private final int id;

    public PacketDeleteSavedItem(int id) {
        this.id = id;
    }

    public PacketDeleteSavedItem(FriendlyByteBuf buf) {
        this.id = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.id);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiuni de admin!"));
                return;
            }
            CrateManager.deleteSavedItem(this.id).thenRun(() -> player.server.execute(() -> {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7aItem-ul a fost sters din librarie!"));
                PacketSyncSavedItems.syncToAllAdmins(player.server);
            }));
        });
        ctx.get().setPacketHandled(true);
    }
}
