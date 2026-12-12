package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;

public class PacketRequestTeamSync {
    private static final Map<UUID, Long> syncCooldowns = new ConcurrentHashMap<UUID, Long>();

    public PacketRequestTeamSync() {
    }

    public PacketRequestTeamSync(FriendlyByteBuf buf) {
    }

    public void toBytes(FriendlyByteBuf buf) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            long lastSync;
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - (lastSync = syncCooldowns.getOrDefault(player.getUUID(), 0L).longValue()) < 5000L) {
                return;
            }
            syncCooldowns.put(player.getUUID(), now);
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            FarmerTeamManager.sendTeamSyncPacket(player, server);
            FarmerTeamManager.syncAvailableLands(player, server);
        });
        ctx.get().setPacketHandled(true);
    }
}
