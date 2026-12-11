package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketSyncSavedItems;

public class PacketAddSavedItem {
    private final int slotIndex;

    public PacketAddSavedItem() {
        this.slotIndex = -1;
    }

    public PacketAddSavedItem(int slotIndex) {
        this.slotIndex = slotIndex;
    }

    public PacketAddSavedItem(FriendlyByteBuf buf) {
        this.slotIndex = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.slotIndex);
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
            ItemStack handStack = ItemStack.EMPTY;
            handStack = this.slotIndex >= 0 && this.slotIndex < player.getInventory().getContainerSize() ? player.getInventory().getItem(this.slotIndex) : player.getMainHandItem();
            if (handStack.isEmpty()) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cTrebuie sa selectezi un item valid!"));
                return;
            }
            ItemStack finalStack = handStack;
            CrateManager.addSavedItem(finalStack.copy()).thenAccept(saved -> player.server.execute(() -> {
                if (saved.getId() != -1) {
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7aItem-ul " + finalStack.getHoverName().getString() + " a fost salvat in librarie!")));
                    PacketSyncSavedItems.syncToAllAdmins(player.server);
                } else {
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare la salvarea item-ului in baza."));
                }
            }));
        });
        ctx.get().setPacketHandled(true);
    }
}
