package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class ServerboundVerifyPinPacket {
    private final String doorId;
    private final String pin;

    public ServerboundVerifyPinPacket(String doorId, String pin) {
        this.doorId = doorId;
        this.pin = pin;
    }

    public ServerboundVerifyPinPacket(FriendlyByteBuf buf) {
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
                if (door.getPin() != null && door.getPin().equals(this.pin)) {
                    GarageDoorManager.authenticate(player.getUUID(), this.doorId);
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7aCod PIN corect!"), true);
                    GarageDoorManager.handleInteraction(player, door);
                } else {
                    player.displayClientMessage((Component)Component.literal((String)"\u00a7cCod PIN incorect!"), true);
                }
            }
        });
        return true;
    }
}
