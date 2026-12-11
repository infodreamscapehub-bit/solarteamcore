package ro.solarstudios.flowcity.maps.zone;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import ro.solarstudios.flowcity.maps.zone.ZoneEditPayload;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;

public final class ZoneCodec {
    private static final int MAGIC = 1162304078;
    private static final int VERSION = 1;
    public static final int MAX_COMPRESSED_BYTES = 0xC00000;
    public static final int MAX_DECOMPRESSED_BYTES = 0x1400000;
    private static final int MAX_TILES = 16384;

    private ZoneCodec() {
    }

    public static byte[] encodeSnapshot(ZoneSnapshot snapshot) throws IOException {
        return ZoneCodec.encode(out -> {
            out.writeInt(1162304078);
            out.writeInt(1);
            out.writeLong(snapshot.revision());
            ZoneCodec.writeDefinitions(out, snapshot.types(), snapshot.areas());
            ZoneCodec.writeTiles(out, snapshot.tiles());
        });
    }

    public static ZoneSnapshot decodeSnapshot(byte[] compressed) throws IOException {
        try (DataInputStream in = ZoneCodec.input(compressed);){
            ZoneCodec.requireHeader(in);
            long revision = in.readLong();
            Definitions definitions = ZoneCodec.readDefinitions(in);
            Map<Integer, short[]> tiles = ZoneCodec.readTiles(in);
            ZoneCodec.requireEof(in);
            ZoneSnapshot zoneSnapshot = new ZoneSnapshot(revision, definitions.types, definitions.areas, tiles);
            return zoneSnapshot;
        }
    }

    public static byte[] encodeEdit(ZoneEditPayload edit) throws IOException {
        return ZoneCodec.encode(out -> {
            out.writeInt(1162304078);
            out.writeInt(1);
            out.writeLong(edit.baseRevision());
            ZoneCodec.writeDefinitions(out, edit.types(), edit.areas());
            ZoneCodec.writeTiles(out, edit.changedTiles());
        });
    }

    public static ZoneEditPayload decodeEdit(byte[] compressed) throws IOException {
        try (DataInputStream in = ZoneCodec.input(compressed);){
            ZoneCodec.requireHeader(in);
            long baseRevision = in.readLong();
            if (baseRevision < 0L) {
                throw new IOException("Negative zone revision");
            }
            Definitions definitions = ZoneCodec.readDefinitions(in);
            Map<Integer, short[]> tiles = ZoneCodec.readTiles(in);
            ZoneCodec.requireEof(in);
            ZoneEditPayload zoneEditPayload = new ZoneEditPayload(baseRevision, definitions.types, definitions.areas, tiles);
            return zoneEditPayload;
        }
    }

    private static byte[] encode(Writer writer) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes));){
            writer.write(out);
        }
        byte[] encoded = bytes.toByteArray();
        if (encoded.length > 0xC00000) {
            throw new IOException("Zone payload exceeds compressed limit");
        }
        return encoded;
    }

    private static DataInputStream input(byte[] compressed) throws IOException {
        if (compressed == null || compressed.length == 0 || compressed.length > 0xC00000) {
            throw new IOException("Invalid compressed zone payload length");
        }
        return new DataInputStream(new LimitedInputStream(new GZIPInputStream(new ByteArrayInputStream(compressed)), 0x1400000));
    }

    private static void requireHeader(DataInputStream in) throws IOException {
        if (in.readInt() != 1162304078 || in.readInt() != 1) {
            throw new IOException("Unsupported zone format");
        }
    }

    private static void writeDefinitions(DataOutputStream out, Map<Integer, ZoneSnapshot.ZoneType> types, Map<Integer, ZoneSnapshot.ZoneArea> areas) throws IOException {
        out.writeInt(types.size());
        for (ZoneSnapshot.ZoneType type : types.values()) {
            out.writeInt(type.id());
            out.writeUTF(type.name());
            out.writeUTF(type.rule());
            out.writeUTF(type.description());
            out.writeInt(type.rgb());
            out.writeByte(type.opacity());
        }
        out.writeInt(areas.size());
        for (ZoneSnapshot.ZoneArea area : areas.values()) {
            out.writeInt(area.id());
            out.writeUTF(area.name());
            out.writeInt(area.typeId());
        }
    }

    private static Definitions readDefinitions(DataInputStream in) throws IOException {
        int typeCount = ZoneCodec.boundedCount(in.readInt(), 256, "types");
        LinkedHashMap<Integer, ZoneSnapshot.ZoneType> types = new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>();
        for (int i = 0; i < typeCount; ++i) {
            int id = in.readInt();
            String name = ZoneCodec.readText(in, 32);
            String rule = ZoneCodec.readText(in, 96);
            String description = ZoneCodec.readText(in, 180);
            int rgb = in.readInt();
            int opacity = in.readUnsignedByte();
            try {
                ZoneSnapshot.ZoneType type = new ZoneSnapshot.ZoneType(id, name, rule, description, rgb, opacity);
                if (types.put(id, type) == null) continue;
                throw new IOException("Duplicate zone type");
            }
            catch (IllegalArgumentException e) {
                throw new IOException(e.getMessage(), e);
            }
        }
        int areaCount = ZoneCodec.boundedCount(in.readInt(), 65534, "areas");
        LinkedHashMap<Integer, ZoneSnapshot.ZoneArea> areas = new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>();
        for (int i = 0; i < areaCount; ++i) {
            int id = in.readInt();
            String name = ZoneCodec.readText(in, 48);
            int typeId = in.readInt();
            try {
                ZoneSnapshot.ZoneArea area = new ZoneSnapshot.ZoneArea(id, name, typeId);
                if (areas.put(id, area) == null) continue;
                throw new IOException("Duplicate zone area");
            }
            catch (IllegalArgumentException e) {
                throw new IOException(e.getMessage(), e);
            }
        }
        return new Definitions(types, areas);
    }

    private static void writeTiles(DataOutputStream out, Map<Integer, short[]> tiles) throws IOException {
        if (tiles.size() > 16384) {
            throw new IOException("Too many zone tiles");
        }
        out.writeInt(tiles.size());
        for (Map.Entry<Integer, short[]> entry : tiles.entrySet()) {
            int run;
            if (entry.getValue().length != 256) {
                throw new IOException("Invalid tile length");
            }
            out.writeInt(entry.getKey());
            for (int index = 0; index < entry.getValue().length; index += run) {
                short value = entry.getValue()[index];
                for (run = 1; index + run < entry.getValue().length && entry.getValue()[index + run] == value && run < 256; ++run) {
                }
                out.writeByte(run - 1);
                out.writeShort(value);
            }
        }
    }

    private static Map<Integer, short[]> readTiles(DataInputStream in) throws IOException {
        int tileCount = ZoneCodec.boundedCount(in.readInt(), 16384, "tiles");
        LinkedHashMap<Integer, short[]> tiles = new LinkedHashMap<Integer, short[]>();
        for (int i = 0; i < tileCount; ++i) {
            int run;
            int key = in.readInt();
            short[] values = new short[256];
            for (int index = 0; index < values.length; index += run) {
                run = in.readUnsignedByte() + 1;
                short value = in.readShort();
                if (index + run > values.length) {
                    throw new IOException("Zone tile RLE overflow");
                }
                Arrays.fill(values, index, index + run, value);
            }
            if (tiles.put(key, values) == null) continue;
            throw new IOException("Duplicate zone tile");
        }
        return tiles;
    }

    private static int boundedCount(int count, int max, String field) throws IOException {
        if (count < 0 || count > max) {
            throw new IOException("Invalid zone " + field + " count");
        }
        return count;
    }

    private static String readText(DataInputStream in, int maxChars) throws IOException {
        String value = in.readUTF();
        if (value.length() > maxChars) {
            throw new IOException("Zone text exceeds limit");
        }
        return value;
    }

    private static void requireEof(DataInputStream in) throws IOException {
        if (in.read() != -1) {
            throw new IOException("Trailing zone payload data");
        }
    }

    @FunctionalInterface
    private static interface Writer {
        public void write(DataOutputStream var1) throws IOException;
    }

    private record Definitions(Map<Integer, ZoneSnapshot.ZoneType> types, Map<Integer, ZoneSnapshot.ZoneArea> areas) {
    }

    private static final class LimitedInputStream
    extends InputStream {
        private final InputStream delegate;
        private int remaining;

        private LimitedInputStream(InputStream delegate, int limit) {
            this.delegate = delegate;
            this.remaining = limit;
        }

        @Override
        public int read() throws IOException {
            if (this.remaining <= 0) {
                throw new IOException("Zone payload exceeds decompressed limit");
            }
            int value = this.delegate.read();
            if (value >= 0) {
                --this.remaining;
            }
            return value;
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            if (this.remaining <= 0) {
                throw new IOException("Zone payload exceeds decompressed limit");
            }
            int read = this.delegate.read(bytes, offset, Math.min(length, this.remaining));
            if (read > 0) {
                this.remaining -= read;
            }
            return read;
        }

        @Override
        public void close() throws IOException {
            this.delegate.close();
        }
    }
}
