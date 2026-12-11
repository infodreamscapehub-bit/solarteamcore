package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.item.RemoteControlItem;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ServerboundRequestRemoteMenuPacket;

public class ServerboundToggleDoorFromRemotePacket {
    private final String doorId;

    public ServerboundToggleDoorFromRemotePacket(String doorId) {
        this.doorId = doorId;
    }

    public ServerboundToggleDoorFromRemotePacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                if (!RemoteControlItem.hasRemoteControl(player)) {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cNu ai telecomanda!"), true);
                    return;
                }
                GarageDoorSaveData data = GarageDoorSaveData.get(player.serverLevel());
                GarageDoor door = data.getDoors().get(this.doorId);
                if (door != null) {
                    BlockPos pos;
                    if (door.getLevelDimension() != null && !door.getLevelDimension().equals(player.serverLevel().dimension().location().toString())) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cUsa e in alta dimensiune!"), true);
                        return;
                    }
                    if (!door.getBlockData().isEmpty() && player.distanceToSqr((double)(pos = door.getBlockData().keySet().iterator().next()).getX(), (double)pos.getY(), (double)pos.getZ()) > 900.0) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cEsti prea departe!"), true);
                        return;
                    }
                    if (GarageDoorManager.hasAccess(player, door)) {
                        if (GarageDoorManager.tryToggle(player, this.doorId)) {
                            GarageDoorManager.toggleDoor(this.doorId, player.serverLevel());
                            new ServerboundRequestRemoteMenuPacket().handle(supplier);
                        }
                    } else {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cNu ai permisiune!"), true);
                    }
                }
            }
        });
        return true;
    }
}
