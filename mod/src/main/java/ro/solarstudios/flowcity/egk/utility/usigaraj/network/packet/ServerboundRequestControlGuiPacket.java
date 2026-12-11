package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class ServerboundRequestControlGuiPacket {
    private final String doorId;
    private final boolean fromRemote;

    public ServerboundRequestControlGuiPacket(String doorId) {
        this(doorId, false);
    }

    public ServerboundRequestControlGuiPacket(String doorId, boolean fromRemote) {
        this.doorId = doorId;
        this.fromRemote = fromRemote;
    }

    public ServerboundRequestControlGuiPacket(FriendlyByteBuf buf) {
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
                GarageDoorManager.handleInteraction(player, door);
            }
        });
        return true;
    }
}
