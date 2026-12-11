package ro.solarstudios.flowcity.maps.network.packet;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.logic.ServerMapManager;

public class C2S_UploadMapPartPacket {
    private final String mapHash;
    private List<ChunkEntry> chunks;
    private final boolean isFinished;
    private byte[] compressedData;

    public C2S_UploadMapPartPacket(String mapHash, List<ChunkEntry> chunks, boolean isFinished) {
        this.mapHash = mapHash;
        this.chunks = chunks;
        this.isFinished = isFinished;
    }

    public C2S_UploadMapPartPacket(FriendlyByteBuf buf) {
        this.mapHash = buf.readUtf(64);
        if (this.mapHash.contains("..") || this.mapHash.contains("/") || this.mapHash.contains("\\")) {
            throw new IllegalArgumentException("Invalid map hash!");
        }
        this.isFinished = buf.readBoolean();
        this.compressedData = buf.readByteArray(524288);
    }

    private static List<ChunkEntry> decompressChunks(byte[] compressed) throws IOException {
        ArrayList<ChunkEntry> result = new ArrayList<ChunkEntry>();
        try (DataInputStream dis = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(compressed)));){
            int count = dis.readInt();
            if (count < 0 || count > 1000) {
                throw new IllegalArgumentException("Prea multe chunk-uri in pachet!");
            }
            for (int i = 0; i < count; ++i) {
                int cx = dis.readInt();
                int cz = dis.readInt();
                int[] colors = new int[256];
                for (int j = 0; j < 256; ++j) {
                    colors[j] = dis.readInt();
                }
                result.add(new ChunkEntry(cx, cz, colors));
            }
        }
        return result;
    }

    public void toBytes(FriendlyByteBuf buf) {
        try {
            buf.writeUtf(this.mapHash, 64);
            buf.writeBoolean(this.isFinished);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (DataOutputStream dos = new DataOutputStream(new GZIPOutputStream(baos));){
                dos.writeInt(this.chunks.size());
                for (ChunkEntry entry : this.chunks) {
                    dos.writeInt(entry.cx);
                    dos.writeInt(entry.cz);
                    for (int color : entry.colors) {
                        dos.writeInt(color);
                    }
                }
            }
            catch (Exception e) {
                EMaps.LOGGER.error("Eroare la serializarea si compresia pachetului de upload: ", (Throwable)e);
            }
            byte[] compressed = baos.toByteArray();
            buf.writeByteArray(compressed);
        }
        catch (Throwable t) {
            EMaps.LOGGER.error("Eroare fatala la toBytes in C2S_UploadMapPartPacket: ", t);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                boolean isAdmin;
                boolean bl = isAdmin = player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
                if (isAdmin) {
                    if (!(this.mapHash.contains("..") || this.mapHash.contains("/") || this.mapHash.contains("\\"))) {
                        if (this.compressedData != null) {
                            try {
                                this.chunks = C2S_UploadMapPartPacket.decompressChunks(this.compressedData);
                            }
                            catch (Exception e) {
                                EMaps.LOGGER.error("Eroare la decompresie:", (Throwable)e);
                                return;
                            }
                        }
                        if (this.chunks != null) {
                            ServerMapManager.receiveAdminUpload(player, this.mapHash, this.chunks, this.isFinished);
                        }
                    }
                } else {
                    player.sendSystemMessage((Component)Component.literal((String)"Nu ai permisiunea de a incarca harta pe server."));
                }
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }

    public record ChunkEntry(int cx, int cz, int[] colors) {
    }
}
