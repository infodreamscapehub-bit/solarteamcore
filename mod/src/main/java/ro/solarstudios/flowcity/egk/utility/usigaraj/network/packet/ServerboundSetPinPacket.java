package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class ServerboundSetPinPacket {
    private final String doorId;
    private final String pin;

    public ServerboundSetPinPacket(String doorId, String pin) {
        this.doorId = doorId;
        this.pin = pin;
    }

    public ServerboundSetPinPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        this.pin = buf.readUtf(32);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeUtf(this.pin);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            GarageDoorSaveData data;
            GarageDoor door;
            ServerPlayer player = context.getSender();
            if (player != null && (door = (data = GarageDoorSaveData.get(player.serverLevel())).getDoors().get(this.doorId)) != null) {
                if (door.getOwner().equals(player.getUUID()) || player.hasPermissions(2)) {
                    door.setPin(this.pin.trim().isEmpty() ? null : this.pin.trim());
                    data.setDirty();
                    GarageDoorManager.invalidateSessionsForDoor(this.doorId);
                    if (this.pin.trim().isEmpty()) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7aCod PIN sters!"), true);
                    } else {
                        player.displayClientMessage((Component)Component.literal((String)("\u00a7aCod PIN setat: " + this.pin.trim())), true);
                    }
                } else {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cDoar proprietarul poate schimba PIN-ul!"), true);
                }
            }
        });
        return true;
    }
}
