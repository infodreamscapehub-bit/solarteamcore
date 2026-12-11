package ro.solarstudios.flowcity.maps.network.packet;

import com.google.gson.Gson;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Supplier;
import java.util.zip.GZIPOutputStream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.client.ClientPacketHandlers;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;

public class S2C_SyncStreetGraphPacket {
    private final int chunkIndex;
    private final int totalChunks;
    private final byte[] data;

    public S2C_SyncStreetGraphPacket(int chunkIndex, int totalChunks, byte[] data) {
        this.chunkIndex = chunkIndex;
        this.totalChunks = totalChunks;
        this.data = data;
    }

    public S2C_SyncStreetGraphPacket(FriendlyByteBuf buf) {
        int idx = 0;
        int tot = 1;
        byte[] tempBytes = null;
        boolean decodedOld = false;
        buf.markReaderIndex();
        try {
            int oldLen = buf.readVarInt();
            if (buf.readableBytes() == oldLen) {
                idx = 0;
                tot = 1;
                tempBytes = new byte[oldLen];
                buf.readBytes(tempBytes);
                decodedOld = true;
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        if (!decodedOld) {
            buf.resetReaderIndex();
            idx = buf.readVarInt();
            tot = buf.readVarInt();
            tempBytes = buf.readByteArray();
        }
        this.chunkIndex = idx;
        this.totalChunks = tot;
        this.data = tempBytes;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.chunkIndex);
        buf.writeVarInt(this.totalChunks);
        buf.writeByteArray(this.data);
    }

    public static byte[] compressGraph(Map<String, StreetGraphManager.StreetNode> nodes) {
        String json = new Gson().toJson(nodes);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (GZIPOutputStream gzos = new GZIPOutputStream(baos);){
                gzos.write(json.getBytes(StandardCharsets.UTF_8));
            }
            return baos.toByteArray();
        }
        catch (IOException e) {
            EMaps.LOGGER.error("Eroare la compresie StreetGraph: ", (Throwable)e);
            return new byte[0];
        }
    }

    public static void handle(final S2C_SyncStreetGraphPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context context = ctxSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> new Runnable(){

            @Override
            public void run() {
                ClientPacketHandlers.handleStreetGraphChunk(packet.chunkIndex, packet.totalChunks, packet.data);
            }
        }));
        context.setPacketHandled(true);
    }
}
