package ro.solarstudios.flowcity.maps.logic;

public class MapSyncBounds {
    public static final int MIN_CHUNK_X = -128;
    public static final int MAX_CHUNK_X = 128;
    public static final int MIN_CHUNK_Z = -128;
    public static final int MAX_CHUNK_Z = 128;
    public static final int CHUNK_WIDTH = 257;
    public static final int TOTAL_CHUNKS = 66049;
    public static final int BITSET_BYTES = 8257;

    public static int getBitIndex(int cx, int cz) {
        int xIdx = cx - -128;
        int zIdx = cz - -128;
        if (xIdx >= 0 && xIdx < 257 && zIdx >= 0 && zIdx < 257) {
            return xIdx * 257 + zIdx;
        }
        return -1;
    }
}
