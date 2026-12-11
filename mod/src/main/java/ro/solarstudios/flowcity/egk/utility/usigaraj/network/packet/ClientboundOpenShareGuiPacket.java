package ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.ClientPacketHandlers;

public class ClientboundOpenShareGuiPacket {
    private final String doorId;
    private final List<String> sharedPlayers;
    private final boolean fromRemote;

    public ClientboundOpenShareGuiPacket(String doorId, List<String> sharedPlayers) {
        this(doorId, sharedPlayers, false);
    }

    public ClientboundOpenShareGuiPacket(String doorId, List<String> sharedPlayers, boolean fromRemote) {
        this.doorId = doorId;
        this.sharedPlayers = sharedPlayers;
        this.fromRemote = fromRemote;
    }

    public ClientboundOpenShareGuiPacket(FriendlyByteBuf buf) {
        this.doorId = buf.readUtf(256);
        int count = Math.min(buf.readVarInt(), 500);
        this.sharedPlayers = new ArrayList<String>(count);
        for (int i = 0; i < count; ++i) {
            this.sharedPlayers.add(buf.readUtf(256));
        }
        this.fromRemote = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(this.doorId);
        buf.writeVarInt(this.sharedPlayers.size());
        for (String name : this.sharedPlayers) {
            buf.writeUtf(name);
        }
        buf.writeBoolean(this.fromRemote);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientPacketHandlers.handleOpenShareScreen(this.doorId, this.sharedPlayers, this.fromRemote)));
        return true;
    }
}
