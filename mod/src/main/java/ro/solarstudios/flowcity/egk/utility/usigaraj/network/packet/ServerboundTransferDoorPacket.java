package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class ServerboundTransferDoorPacket {
    private final String doorId;
    private final String targetPlayerName;

    public ServerboundTransferDoorPacket(String doorId, String targetPlayerName) {
        this.doorId = doorId;
        this.targetPlayerName = targetPlayerName;
    }

    public ServerboundTransferDoorPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        this.targetPlayerName = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeUtf(this.targetPlayerName);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            GarageDoorSaveData data;
            GarageDoor door;
            ServerPlayer player = context.getSender();
            if (player != null && (door = (data = GarageDoorSaveData.get(player.serverLevel())).getDoors().get(this.doorId)) != null) {
                if (door.getOwner().equals(player.getUUID()) || player.hasPermissions(2)) {
                    ServerPlayer target = player.server.getPlayerList().getPlayerByName(this.targetPlayerName);
                    if (target == null) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cJucatorul nu e online!"), true);
                        return;
                    }
                    if (target.getUUID().equals(player.getUUID())) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7cEsti deja proprietar!"), true);
                        return;
                    }
                    door.setOwner(target.getUUID());
                    door.getSharedPlayers().remove(target.getUUID());
                    data.setDirty();
                    GarageDoorManager.invalidateSessionsForDoor(this.doorId);
                    player.displayClientMessage((Component)Component.literal((String)("\u00a7aUsa transferata lui " + target.getGameProfile().getName())), true);
                    target.displayClientMessage((Component)Component.literal((String)("\u00a7aAi primit usa '" + this.doorId + "' de la " + player.getGameProfile().getName())), true);
                } else {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cDoar proprietarul poate transfera!"), true);
                }
            }
        });
        return true;
    }
}
