package ro.solarstudios.flowcity.maps.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import net.minecraft.world.level.ChunkPos;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.ClientMapCache;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncMapPartPacket;

public class ClientPacketHandlers {
    private static byte[][] activeBuffer = null;

    public static void handleStreetGraphChunk(int chunkIndex, int totalChunks, byte[] data) {
        try {
            if (chunkIndex == 0) {
                activeBuffer = new byte[totalChunks][];
            }
            if (activeBuffer != null && activeBuffer.length == totalChunks) {
                ClientPacketHandlers.activeBuffer[chunkIndex] = data;
                boolean complete = true;
                int totalSize = 0;
                for (int i = 0; i < totalChunks; ++i) {
                    if (activeBuffer[i] == null) {
                        complete = false;
                        break;
                    }
                    totalSize += activeBuffer[i].length;
                }
                if (complete) {
                    byte[] assembled = new byte[totalSize];
                    int destPos = 0;
                    for (int i = 0; i < totalChunks; ++i) {
                        System.arraycopy(activeBuffer[i], 0, assembled, destPos, activeBuffer[i].length);
                        destPos += activeBuffer[i].length;
                    }
                    activeBuffer = null;
                    String json = ClientPacketHandlers.decompress(assembled);
                    ClientPacketHandlers.applyStreetGraph(json);
                }
            }
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare la asamblare pachet StreetGraph pe client: ", (Throwable)e);
        }
    }

    /*
     * Enabled aggressive exception aggregation
     */
    private static String decompress(byte[] compressed) {
        if (compressed == null || compressed.length == 0) {
            return "";
        }
        try (GZIPInputStream gzis = new GZIPInputStream(new ByteArrayInputStream(compressed));){
            String string;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream();){
                int len;
                byte[] buffer = new byte[1024];
                while ((len = gzis.read(buffer)) > 0) {
                    baos.write(buffer, 0, len);
                }
                string = baos.toString(StandardCharsets.UTF_8.name());
            }
            return string;
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare la decompresie StreetGraph: ", (Throwable)e);
            return "";
        }
    }

    private static void applyStreetGraph(String json) {
        if (json == null || json.isEmpty()) {
            return;
        }
        try {
            Gson gson = new Gson();
            Type type = new TypeToken<Map<String, StreetGraphManager.StreetNode>>(){}.getType();
            Map loaded = (Map)gson.fromJson(json, type);
            if (loaded != null) {
                ClientAccess.streetNodes = loaded;
                EMaps.LOGGER.info("Harta stradala sincronizata local (" + loaded.size() + " noduri).");
            }
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare la deserializare StreetGraph pe client: ", (Throwable)e);
        }
    }

    public static void handleMapPart(List<S2C_SyncMapPartPacket.ChunkEntry> chunks) {
        for (S2C_SyncMapPartPacket.ChunkEntry entry : chunks) {
            ChunkPos pos = new ChunkPos(entry.cx(), entry.cz());
            ClientMapCache.putChunkFromServer(pos, entry.colors());
        }
        if (ClientAccess.cityMapTexture != null) {
            ClientAccess.cityMapTexture.upload();
            ClientAccess.cityMapTexture.setFilter(false, false);
        }
    }
}
