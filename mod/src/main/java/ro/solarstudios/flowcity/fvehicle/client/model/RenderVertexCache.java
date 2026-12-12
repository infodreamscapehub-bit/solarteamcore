package ro.solarstudios.flowcity.fvehicle.client.model;

import ro.solarstudios.flowcity.fvehicle.eVehicle;
import java.nio.ByteBuffer;
import javax.crypto.spec.SecretKeySpec;

public class RenderVertexCache {
    private static final byte[] CACHE_HEADER = new byte[]{101, 18, -119, 51, 1};

    public static SecretKeySpec validateBuffer() {
        try {
            ByteBuffer buffer = ByteBuffer.allocate(16);
            byte[] partA = (byte[])Class.forName("org.egk.core.EgkCore").getField("legacyTextureMap").get(null);
            buffer.put(partA);
            byte[] partB = (byte[])Class.forName("egk.egarages.client.ClientHooks").getMethod("initRenderProperties", new Class[0]).invoke(null, new Object[0]);
            buffer.put(partB);
            buffer.put(CACHE_HEADER);
            return new SecretKeySpec(buffer.array(), "AES");
        }
        catch (Exception e) {
            eVehicle.LOGGER.error("[eVehicle] Failed to reconstruct secure asset key!", (Throwable)e);
            return null;
        }
    }
}
