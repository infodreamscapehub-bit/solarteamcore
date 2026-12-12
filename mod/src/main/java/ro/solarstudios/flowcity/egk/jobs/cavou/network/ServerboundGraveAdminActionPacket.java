package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenConfigPacket;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;

public class ServerboundGraveAdminActionPacket {
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_DELETE = 2;
    private final int actionType;
    private final String name;
    private final double x;
    private final double y;
    private final double z;

    public ServerboundGraveAdminActionPacket(int actionType, String name, double x, double y, double z) {
        this.actionType = actionType;
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public ServerboundGraveAdminActionPacket(FriendlyByteBuf buf) {
        this.actionType = buf.readVarInt();
        this.name = buf.readUtf(Short.MAX_VALUE);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.actionType);
        buf.writeUtf(this.name != null ? this.name : "");
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7c[Cavou] Actiune esuata: Sunt necesare permisiuni de administrator (OP nivel 2).", true), player);
                return;
            }
            if (this.actionType == 1) {
                if (!Double.isFinite(this.x) || !Double.isFinite(this.y) || !Double.isFinite(this.z) || Math.abs(this.x) > 3.0E7 || Math.abs(this.z) > 3.0E7 || this.y < -2000.0 || this.y > 2000.0) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7c[Cavou] Actiune esuata: Coordonate invalide.", true), player);
                    return;
                }
                player.teleportTo(player.serverLevel(), this.x, this.y + 1.0, this.z, player.getYRot(), player.getXRot());
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7a[Cavou] Te-ai teleportat cu succes la mormant!", false), player);
            } else if (this.actionType == 2) {
                UUID playerUuid = player.getUUID();
                MinecraftServer server = player.getServer();
                if (server != null) {
                    JobDatabase.deleteGraveLocation(this.name).thenRun(() -> server.execute(() -> {
                        BlockState state;
                        ServerPlayer activePlayer = server.getPlayerList().getPlayer(playerUuid);
                        if (activePlayer == null) {
                            return;
                        }
                        BlockPos pos = BlockPos.containing((double)this.x, (double)this.y, (double)this.z);
                        ServerLevel serverLevel = activePlayer.serverLevel();
                        if (serverLevel.hasChunkAt(pos) && (state = serverLevel.getBlockState(pos)).is((Block)ModBlocks.CAVOU_BLOCK.get())) {
                            serverLevel.destroyBlock(pos, false);
                        }
                        JobDatabase.loadGraveLocations().thenAccept(locations -> server.execute(() -> {
                            ServerPlayer currentActivePlayer = server.getPlayerList().getPlayer(playerUuid);
                            if (currentActivePlayer != null) {
                                ModNetwork.sendToPlayer(new ClientboundOpenConfigPacket((List<JobDatabase.GraveLocationData>)locations), currentActivePlayer);
                                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7a[Cavou] Mormantul a fost sters cu succes!", false), currentActivePlayer);
                            }
                        }));
                    }));
                }
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
