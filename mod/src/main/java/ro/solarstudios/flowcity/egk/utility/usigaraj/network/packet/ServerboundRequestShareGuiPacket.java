package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.ArrayList;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenShareGuiPacket;

public class ServerboundRequestShareGuiPacket {
    private final String doorId;
    private final boolean fromRemote;

    public ServerboundRequestShareGuiPacket(String doorId) {
        this(doorId, false);
    }

    public ServerboundRequestShareGuiPacket(String doorId, boolean fromRemote) {
        this.doorId = doorId;
        this.fromRemote = fromRemote;
    }

    public ServerboundRequestShareGuiPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        this.fromRemote = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeBoolean(this.fromRemote);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            GarageDoorSaveData data;
            GarageDoor door;
            ServerPlayer player = context.getSender();
            if (player != null && (door = (data = GarageDoorSaveData.get(player.serverLevel())).getDoors().get(this.doorId)) != null) {
                if (door.getOwner().equals(player.getUUID()) || player.hasPermissions(2)) {
                    ArrayList<String> sharedNames = new ArrayList<String>();
                    for (UUID uuid : door.getSharedPlayers()) {
                        ServerPlayer p = player.server.getPlayerList().getPlayer(uuid);
                        if (p != null) {
                            sharedNames.add(p.getGameProfile().getName());
                            continue;
                        }
                        sharedNames.add(uuid.toString().substring(0, 8) + "...");
                    }
                    EgkNet.sendToPlayer(new ClientboundOpenShareGuiPacket(this.doorId, sharedNames, this.fromRemote), player);
                } else {
                    ro.solarstudios.flowcity.egk.net.EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cDoar proprietarul poate partaja!", true), player);
                }
            }
        });
        return true;
    }
}
