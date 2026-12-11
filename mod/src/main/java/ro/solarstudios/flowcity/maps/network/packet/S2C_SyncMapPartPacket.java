package ro.solarstudios.flowcity.maps.network.packet;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.client.ClientPacketHandlers;

public class S2C_SyncMapPartPacket {
    private final List<ChunkEntry> chunks;

    public S2C_SyncMapPartPacket(List<ChunkEntry> chunks) {
        this.chunks = chunks;
    }

    public S2C_SyncMapPartPacket(FriendlyByteBuf buf) {
        ArrayList<ChunkEntry> tempChunks = new ArrayList<ChunkEntry>();
        try {
            byte[] compressed = buf.readByteArray();
            try (DataInputStream dis = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(compressed)));){
                int count = dis.readInt();
                if (count < 0 || count > 2000) {
                    throw new IllegalArgumentException("Prea multe chunk-uri in pachet!");
                }
                for (int i = 0; i < count; ++i) {
                    int cx = dis.readInt();
                    int cz = dis.readInt();
                    int[] colors = new int[256];
                    for (int j = 0; j < 256; ++j) {
                        colors[j] = dis.readInt();
                    }
                    tempChunks.add(new ChunkEntry(cx, cz, colors));
                }
            }
            catch (Exception e) {
                EMaps.LOGGER.error("Eroare la decompresia si deserializarea pachetului de sync: ", (Throwable)e);
            }
        }
        catch (Throwable t) {
            EMaps.LOGGER.error("Eroare fatala la decodarea S2C_SyncMapPartPacket: ", t);
        }
        this.chunks = tempChunks;
    }

    public void toBytes(FriendlyByteBuf buf) {
        try {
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
                EMaps.LOGGER.error("Eroare la serializarea si compresia pachetului de sync: ", (Throwable)e);
            }
            byte[] compressed = baos.toByteArray();
            buf.writeByteArray(compressed);
        }
        catch (Throwable t) {
            EMaps.LOGGER.error("Eroare fatala la toBytes in S2C_SyncMapPartPacket: ", t);
        }
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> new Runnable(){

            @Override
            public void run() {
                ClientPacketHandlers.handleMapPart(S2C_SyncMapPartPacket.this.chunks);
            }
        }));
        ctx.setPacketHandled(true);
        return true;
    }

    public record ChunkEntry(int cx, int cz, int[] colors) {
    }
}
