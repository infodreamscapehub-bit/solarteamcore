package ro.solarstudios.flowcity.maps.zone;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ZoneSnapshot {
    public static final int MIN_COORD = -1024;
    public static final int SIZE = 2048;
    public static final int MAX_COORD_EXCLUSIVE = 1024;
    public static final int TILE_SIZE = 16;
    public static final int TILES_PER_AXIS = 128;
    public static final int CELLS_PER_TILE = 256;
    public static final int MAX_TYPES = 256;
    public static final int MAX_AREAS = 65534;
    private long revision;
    private final LinkedHashMap<Integer, ZoneType> types;
    private final LinkedHashMap<Integer, ZoneArea> areas;
    private final LinkedHashMap<Integer, short[]> tiles;

    public ZoneSnapshot(long revision, Map<Integer, ZoneType> types, Map<Integer, ZoneArea> areas, Map<Integer, short[]> tiles) {
        if (revision < 0L) {
            throw new IllegalArgumentException("Negative revision");
        }
        if (types.size() > 256 || areas.size() > 65534) {
            throw new IllegalArgumentException("Too many zone definitions");
        }
        this.revision = revision;
        this.types = new LinkedHashMap<Integer, ZoneType>(types);
        this.areas = new LinkedHashMap<Integer, ZoneArea>(areas);
        this.tiles = new LinkedHashMap();
        for (Map.Entry<Integer, short[]> entry : tiles.entrySet()) {
            ZoneSnapshot.validateTileKey(entry.getKey());
            if (entry.getValue().length != 256) {
                throw new IllegalArgumentException("Invalid zone tile length");
            }
            this.tiles.put(entry.getKey(), (short[])entry.getValue().clone());
        }
        this.validateReferences();
    }

    public static ZoneSnapshot emptyWithDefaults() {
        LinkedHashMap<Integer, ZoneType> defaults = new LinkedHashMap<Integer, ZoneType>();
        defaults.put(1, new ZoneType(1, "Periculoasa", "Jaf permis", "Zona cu risc ridicat", 15022389, 38));
        defaults.put(2, new ZoneType(2, "Sigura", "Jaf interzis", "Zona protejata", 4431943, 34));
        defaults.put(3, new ZoneType(3, "Neutra", "Reguli normale", "Zona neutra", 16635957, 32));
        defaults.put(4, new ZoneType(4, "Libera", "Fara restrictii", "Zona libera", 0x757575, 36));
        return new ZoneSnapshot(0L, defaults, Map.of(), Map.of());
    }

    public long revision() {
        return this.revision;
    }

    public void setRevision(long revision) {
        if (revision < 0L) {
            throw new IllegalArgumentException("Negative revision");
        }
        this.revision = revision;
    }

    public Map<Integer, ZoneType> types() {
        return Collections.unmodifiableMap(this.types);
    }

    public Map<Integer, ZoneArea> areas() {
        return Collections.unmodifiableMap(this.areas);
    }

    public Map<Integer, short[]> tiles() {
        return Collections.unmodifiableMap(this.tiles);
    }

    public ZoneSnapshot copy() {
        return new ZoneSnapshot(this.revision, this.types, this.areas, this.tiles);
    }

    public int getAreaId(int worldX, int worldZ) {
        if (!ZoneSnapshot.inBounds(worldX, worldZ)) {
            return 0;
        }
        int localX = worldX - -1024;
        int localZ = worldZ - -1024;
        short[] tile = this.tiles.get(ZoneSnapshot.tileKey(localX >> 4, localZ >> 4));
        return tile == null ? 0 : Short.toUnsignedInt(tile[(localZ & 0xF) << 4 | localX & 0xF]);
    }

    public void replaceDefinitions(Map<Integer, ZoneType> newTypes, Map<Integer, ZoneArea> newAreas) {
        if (newTypes.size() > 256 || newAreas.size() > 65534) {
            throw new IllegalArgumentException("Too many definitions");
        }
        LinkedHashMap<Integer, ZoneType> safeTypes = new LinkedHashMap<Integer, ZoneType>(newTypes);
        LinkedHashMap<Integer, ZoneArea> safeAreas = new LinkedHashMap<Integer, ZoneArea>(newAreas);
        ZoneSnapshot.validateReferences(safeTypes, safeAreas, this.tiles);
        this.types.clear();
        this.types.putAll(safeTypes);
        this.areas.clear();
        this.areas.putAll(safeAreas);
    }

    public void replaceTile(int key, short[] values) {
        ZoneSnapshot.validateTileKey(key);
        if (values.length != 256) {
            throw new IllegalArgumentException("Invalid tile length");
        }
        boolean empty = true;
        for (short value : values) {
            int areaId = Short.toUnsignedInt(value);
            if (areaId != 0 && !this.areas.containsKey(areaId)) {
                throw new IllegalArgumentException("Unknown area id in tile");
            }
            empty &= areaId == 0;
        }
        if (empty) {
            this.tiles.remove(key);
        } else {
            this.tiles.put(key, (short[])values.clone());
        }
    }

    public void setAreaId(int worldX, int worldZ, int areaId) {
        if (!ZoneSnapshot.inBounds(worldX, worldZ)) {
            return;
        }
        if (areaId < 0 || areaId > 65534 || areaId != 0 && !this.areas.containsKey(areaId)) {
            throw new IllegalArgumentException("Unknown area id");
        }
        int localX = worldX - -1024;
        int localZ = worldZ - -1024;
        int key = ZoneSnapshot.tileKey(localX >> 4, localZ >> 4);
        short[] tile = this.tiles.computeIfAbsent(key, ignored -> new short[256]);
        tile[(localZ & 0xF) << 4 | localX & 0xF] = (short)areaId;
        if (areaId == 0 && ZoneSnapshot.isEmpty(tile)) {
            this.tiles.remove(key);
        }
    }

    public static boolean inBounds(int worldX, int worldZ) {
        return worldX >= -1024 && worldX < 1024 && worldZ >= -1024 && worldZ < 1024;
    }

    public static int tileKey(int tileX, int tileZ) {
        if (tileX < 0 || tileX >= 128 || tileZ < 0 || tileZ >= 128) {
            throw new IllegalArgumentException("Zone tile outside canvas");
        }
        return tileZ << 8 | tileX;
    }

    public static int tileX(int key) {
        ZoneSnapshot.validateTileKey(key);
        return key & 0xFF;
    }

    public static int tileZ(int key) {
        ZoneSnapshot.validateTileKey(key);
        return key >>> 8 & 0xFF;
    }

    private void validateReferences() {
        ZoneSnapshot.validateReferences(this.types, this.areas, this.tiles);
    }

    private static void validateReferences(Map<Integer, ZoneType> candidateTypes, Map<Integer, ZoneArea> candidateAreas, Map<Integer, short[]> candidateTiles) {
        for (Map.Entry<Integer, ZoneType> entry : candidateTypes.entrySet()) {
            if (entry.getKey().intValue() == entry.getValue().id()) continue;
            throw new IllegalArgumentException("Type key mismatch");
        }
        for (Map.Entry<Integer, Record> entry : candidateAreas.entrySet()) {
            if (entry.getKey().intValue() == ((ZoneArea)entry.getValue()).id() && candidateTypes.containsKey(((ZoneArea)entry.getValue()).typeId())) continue;
            throw new IllegalArgumentException("Invalid area definition");
        }
        Iterator<Map.Entry<Integer, Record>> iterator = candidateTiles.values().iterator();
        while (iterator.hasNext()) {
            short[] sArray;
            for (short value : sArray = (short[])iterator.next()) {
                int areaId = Short.toUnsignedInt(value);
                if (areaId == 0 || candidateAreas.containsKey(areaId)) continue;
                throw new IllegalArgumentException("Tile references unknown area");
            }
        }
    }

    private static String requireText(String value, int max, String field) {
        if (value == null) {
            throw new IllegalArgumentException("Missing " + field);
        }
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.length() > max) {
            throw new IllegalArgumentException("Invalid " + field);
        }
        return normalized;
    }

    private static void validateTileKey(int key) {
        int x = key & 0xFF;
        int z = key >>> 8 & 0xFF;
        if ((key & 0xFFFF0000) != 0 || x >= 128 || z >= 128) {
            throw new IllegalArgumentException("Invalid zone tile key");
        }
    }

    private static boolean isEmpty(short[] values) {
        for (short value : values) {
            if (value == 0) continue;
            return false;
        }
        return true;
    }

    public record ZoneType(int id, String name, String rule, String description, int rgb, int opacity) {
        public ZoneType {
            if (id <= 0 || id > 256) {
                throw new IllegalArgumentException("Invalid zone type id");
            }
            name = ZoneSnapshot.requireText(name, 32, "type name");
            rule = ZoneSnapshot.requireText(rule, 96, "rule");
            description = ZoneSnapshot.requireText(description, 180, "description");
            if ((rgb & 0xFF000000) != 0) {
                throw new IllegalArgumentException("RGB must use 24 bits");
            }
            if (opacity < 0 || opacity > 100) {
                throw new IllegalArgumentException("Invalid opacity");
            }
        }
    }

    public record ZoneArea(int id, String name, int typeId) {
        public ZoneArea {
            if (id <= 0 || id > 65534) {
                throw new IllegalArgumentException("Invalid zone area id");
            }
            name = ZoneSnapshot.requireText(name, 48, "area name");
            if (typeId <= 0 || typeId > 256) {
                throw new IllegalArgumentException("Invalid type reference");
            }
        }
    }
}
