package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.item.RemoteControlItem;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenRemoteScreenPacket;

public class ServerboundRequestRemoteMenuPacket {
    public ServerboundRequestRemoteMenuPacket() {
    }

    public ServerboundRequestRemoteMenuPacket(FriendlyByteBuf buf) {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                if (!RemoteControlItem.hasRemoteControl(player)) {
                    ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cNu ai telecomanda!", true), player);
                    return;
                }
                GarageDoorSaveData data = GarageDoorSaveData.get(player.serverLevel());
                ArrayList<ClientboundOpenRemoteScreenPacket.DoorInfo> nearbyDoors = new ArrayList<ClientboundOpenRemoteScreenPacket.DoorInfo>();
                for (GarageDoor door : data.getDoors().values()) {
                    BlockPos pos;
                    double distSq;
                    if (door.getLevelDimension() != null && !door.getLevelDimension().equals(player.serverLevel().dimension().location().toString()) || !GarageDoorManager.hasAccess(player, door) || door.getBlockData().isEmpty() || !((distSq = player.distanceToSqr((double)(pos = door.getBlockData().keySet().iterator().next()).getX(), (double)pos.getY(), (double)pos.getZ())) <= 900.0)) continue;
                    nearbyDoors.add(new ClientboundOpenRemoteScreenPacket.DoorInfo(door.getId(), door.isOpen(), (int)Math.sqrt(distSq)));
                }
                EgkNet.sendToPlayer(new ClientboundOpenRemoteScreenPacket(nearbyDoors), player);
            }
        });
        return true;
    }
}
