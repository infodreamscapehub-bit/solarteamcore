package ro.solarstudios.flowcity.maps.network.packet;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.logic.ServerMapManager;

public class C2S_RequestMapSyncPacket {
    private final String mapHash;
    private final byte[] clientBitset;

    public C2S_RequestMapSyncPacket(String mapHash, byte[] clientBitset) {
        this.mapHash = mapHash;
        this.clientBitset = clientBitset;
    }

    public C2S_RequestMapSyncPacket(FriendlyByteBuf buf) {
        String hash = buf.readUtf(64);
        if (hash.contains("..") || hash.contains("/") || hash.contains("\\")) {
            throw new IllegalArgumentException("Invalid map hash!");
        }
        this.mapHash = hash;
        this.clientBitset = buf.readByteArray(8257);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.mapHash, 64);
        buf.writeByteArray(this.clientBitset);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (!(player == null || this.mapHash.contains("..") || this.mapHash.contains("/") || this.mapHash.contains("\\"))) {
                ServerMapManager.handlePlayerRequestSync(player, this.mapHash, this.clientBitset);
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }
}
