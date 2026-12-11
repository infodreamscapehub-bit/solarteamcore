package ro.solarstudios.flowcity.maps.client.zone;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import ro.solarstudios.flowcity.maps.zone.ZoneEditPayload;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;

public final class ZoneDraft {
    private static final int HISTORY_LIMIT = 8;
    private ZoneSnapshot base;
    private ZoneSnapshot current;
    private ZoneSnapshot pendingBefore;
    private final Deque<ZoneSnapshot> undo = new ArrayDeque<ZoneSnapshot>();
    private final Deque<ZoneSnapshot> redo = new ArrayDeque<ZoneSnapshot>();
    private final Set<Integer> dirtyTiles = new HashSet<Integer>();
    private boolean onlyUncolored = false;

    public boolean isOnlyUncolored() {
        return this.onlyUncolored;
    }

    public void setOnlyUncolored(boolean onlyUncolored) {
        this.onlyUncolored = onlyUncolored;
    }

    public Set<Integer> getAndClearDirtyTiles() {
        HashSet<Integer> copy = new HashSet<Integer>(this.dirtyTiles);
        this.dirtyTiles.clear();
        return copy;
    }

    public ZoneDraft(ZoneSnapshot source) {
        this.base = source.copy();
        this.current = source.copy();
    }

    public ZoneSnapshot snapshot() {
        return this.current;
    }

    public boolean isDirty() {
        return !this.changedTiles().isEmpty() || !this.base.types().equals(this.current.types()) || !this.base.areas().equals(this.current.areas());
    }

    public void beginAction() {
        if (this.pendingBefore == null) {
            this.pendingBefore = this.current.copy();
        }
    }

    public void finishAction() {
        if (this.pendingBefore == null) {
            return;
        }
        if (!ZoneDraft.sameState(this.pendingBefore, this.current)) {
            this.undo.push(this.pendingBefore);
            while (this.undo.size() > 8) {
                this.undo.removeLast();
            }
            this.redo.clear();
        }
        this.pendingBefore = null;
    }

    public void abortAction() {
        if (this.pendingBefore != null) {
            this.current = this.pendingBefore;
            this.pendingBefore = null;
        }
    }

    public boolean undo() {
        this.finishAction();
        if (this.undo.isEmpty()) {
            return false;
        }
        this.redo.push(this.current.copy());
        this.current = this.undo.pop();
        return true;
    }

    public boolean redo() {
        this.finishAction();
        if (this.redo.isEmpty()) {
            return false;
        }
        this.undo.push(this.current.copy());
        this.current = this.redo.pop();
        return true;
    }

    public void discard() {
        this.current = this.base.copy();
        this.pendingBefore = null;
        this.undo.clear();
        this.redo.clear();
    }

    public void acceptPublished(ZoneSnapshot authoritative) {
        this.base = authoritative.copy();
        this.current = authoritative.copy();
        this.pendingBefore = null;
        this.undo.clear();
        this.redo.clear();
    }

    public void stampSquare(int centerX, int centerZ, int diameter, int areaId) {
        int size = Math.max(1, Math.min(64, diameter));
        int minX = centerX - (size - 1) / 2;
        int maxX = minX + size - 1;
        int minZ = centerZ - (size - 1) / 2;
        int maxZ = minZ + size - 1;
        for (int z = minZ; z <= maxZ; ++z) {
            for (int x = minX; x <= maxX; ++x) {
                if (this.onlyUncolored && areaId != 0 && this.current.getAreaId(x, z) != 0) continue;
                if (ZoneSnapshot.inBounds(x, z)) {
                    int localX = x - -1024;
                    int localZ = z - -1024;
                    this.dirtyTiles.add(ZoneSnapshot.tileKey(localX >> 4, localZ >> 4));
                }
                this.current.setAreaId(x, z, areaId);
            }
        }
    }

    public void stroke(int fromX, int fromZ, int toX, int toZ, int diameter, int areaId) {
        int dx = Math.abs(toX - fromX);
        int dz = Math.abs(toZ - fromZ);
        int sx = fromX < toX ? 1 : -1;
        int sz = fromZ < toZ ? 1 : -1;
        int error = dx - dz;
        int x = fromX;
        int z = fromZ;
        while (true) {
            this.stampSquare(x, z, diameter, areaId);
            if (x == toX && z == toZ) break;
            int twice = error * 2;
            if (twice > -dz) {
                error -= dz;
                x += sx;
            }
            if (twice >= dx) continue;
            error += dx;
            z += sz;
        }
    }

    public int countConnected(int startX, int startZ) {
        return this.flood(startX, startZ, -1, false);
    }

    public int fillConnected(int startX, int startZ, int areaId) {
        return this.flood(startX, startZ, areaId, true);
    }

    private int flood(int startX, int startZ, int replacement, boolean mutate) {
        if (!ZoneSnapshot.inBounds(startX, startZ)) {
            return 0;
        }
        int target = this.current.getAreaId(startX, startZ);
        if (mutate && target == replacement) {
            return 0;
        }
        int capacity = 0x400000;
        int[] queue = new int[capacity];
        BitSet visited = new BitSet(capacity);
        int head = 0;
        int tail = 0;
        int startLocalX = startX - -1024;
        int startLocalZ = startZ - -1024;
        int start = startLocalZ * 2048 + startLocalX;
        queue[tail++] = start;
        visited.set(start);
        int count = 0;
        while (head < tail) {
            int localX;
            int worldX;
            int packed;
            int localZ = packed / 2048;
            int worldZ = localZ + -1024;
            if (this.current.getAreaId(worldX = (localX = (packed = queue[head++]) % 2048) + -1024, worldZ) != target) continue;
            ++count;
            if (mutate) {
                this.dirtyTiles.add(ZoneSnapshot.tileKey(localX >> 4, localZ >> 4));
                this.current.setAreaId(worldX, worldZ, replacement);
            }
            if (localX > 0) {
                tail = ZoneDraft.enqueue(queue, visited, tail, packed - 1);
            }
            if (localX + 1 < 2048) {
                tail = ZoneDraft.enqueue(queue, visited, tail, packed + 1);
            }
            if (localZ > 0) {
                tail = ZoneDraft.enqueue(queue, visited, tail, packed - 2048);
            }
            if (localZ + 1 >= 2048) continue;
            tail = ZoneDraft.enqueue(queue, visited, tail, packed + 2048);
        }
        return count;
    }

    private static int enqueue(int[] queue, BitSet visited, int index, int value) {
        if (!visited.get(value)) {
            visited.set(value);
            queue[index] = value;
            return index + 1;
        }
        return index;
    }

    public void fillRectangle(int x1, int z1, int x2, int z2, int areaId) {
        int minX = Math.max(-1024, Math.min(x1, x2));
        int maxX = Math.min(1023, Math.max(x1, x2));
        int minZ = Math.max(-1024, Math.min(z1, z2));
        int maxZ = Math.min(1023, Math.max(z1, z2));
        for (int z = minZ; z <= maxZ; ++z) {
            for (int x = minX; x <= maxX; ++x) {
                if (this.onlyUncolored && areaId != 0 && this.current.getAreaId(x, z) != 0) continue;
                int localX = x - -1024;
                int localZ = z - -1024;
                this.dirtyTiles.add(ZoneSnapshot.tileKey(localX >> 4, localZ >> 4));
                this.current.setAreaId(x, z, areaId);
            }
        }
    }

    public void fillPolygon(List<int[]> points, int areaId) {
        if (points.size() < 3) {
            return;
        }
        int minX = points.stream().mapToInt(point -> point[0]).min().orElse(0);
        int maxX = points.stream().mapToInt(point -> point[0]).max().orElse(0);
        int minZ = points.stream().mapToInt(point -> point[1]).min().orElse(0);
        int maxZ = points.stream().mapToInt(point -> point[1]).max().orElse(0);
        minX = Math.max(minX, -1024);
        maxX = Math.min(maxX, 1023);
        minZ = Math.max(minZ, -1024);
        maxZ = Math.min(maxZ, 1023);
        for (int z = minZ; z <= maxZ; ++z) {
            for (int x = minX; x <= maxX; ++x) {
                if (this.onlyUncolored && areaId != 0 && this.current.getAreaId(x, z) != 0 || !ZoneDraft.insidePolygon((double)x + 0.5, (double)z + 0.5, points)) continue;
                int localX = x - -1024;
                int localZ = z - -1024;
                this.dirtyTiles.add(ZoneSnapshot.tileKey(localX >> 4, localZ >> 4));
                this.current.setAreaId(x, z, areaId);
            }
        }
    }

    public void clearAll() {
        LinkedHashMap<Integer, short[]> empty = new LinkedHashMap<Integer, short[]>();
        this.current = new ZoneSnapshot(this.current.revision(), this.current.types(), this.current.areas(), empty);
    }

    public int addType(String name, String rule, String description, int rgb, int opacity) {
        int id = ZoneDraft.nextId(this.current.types(), 256);
        LinkedHashMap<Integer, ZoneSnapshot.ZoneType> types = new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>(this.current.types());
        types.put(id, new ZoneSnapshot.ZoneType(id, name, rule, description, rgb, opacity));
        this.current.replaceDefinitions(types, this.current.areas());
        return id;
    }

    public void updateType(int id, String name, String rule, String description, int rgb, int opacity) {
        LinkedHashMap<Integer, ZoneSnapshot.ZoneType> types = new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>(this.current.types());
        if (!types.containsKey(id)) {
            throw new IllegalArgumentException("Unknown type");
        }
        types.put(id, new ZoneSnapshot.ZoneType(id, name, rule, description, rgb, opacity));
        this.current.replaceDefinitions(types, this.current.areas());
    }

    public int addArea(String name, int typeId) {
        int id = ZoneDraft.nextId(this.current.areas(), 65534);
        LinkedHashMap<Integer, ZoneSnapshot.ZoneArea> areas = new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>(this.current.areas());
        areas.put(id, new ZoneSnapshot.ZoneArea(id, name, typeId));
        this.current.replaceDefinitions(this.current.types(), areas);
        return id;
    }

    public void updateArea(int id, String name, int typeId) {
        LinkedHashMap<Integer, ZoneSnapshot.ZoneArea> areas = new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>(this.current.areas());
        if (!areas.containsKey(id)) {
            throw new IllegalArgumentException("Unknown area");
        }
        areas.put(id, new ZoneSnapshot.ZoneArea(id, name, typeId));
        this.current.replaceDefinitions(this.current.types(), areas);
    }

    public void deleteArea(int id) {
        if (!this.current.areas().containsKey(id)) {
            throw new IllegalArgumentException("Unknown area");
        }
        LinkedHashMap<Integer, ZoneSnapshot.ZoneArea> areas = new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>(this.current.areas());
        areas.remove(id);
        LinkedHashMap<Integer, short[]> tiles = new LinkedHashMap<Integer, short[]>();
        for (Map.Entry<Integer, short[]> entry : this.current.tiles().entrySet()) {
            short[] copy = (short[])entry.getValue().clone();
            boolean nonEmpty = false;
            for (int index = 0; index < copy.length; ++index) {
                if (Short.toUnsignedInt(copy[index]) == id) {
                    copy[index] = 0;
                }
                nonEmpty |= copy[index] != 0;
            }
            if (!nonEmpty) continue;
            tiles.put(entry.getKey(), copy);
        }
        this.current = new ZoneSnapshot(this.current.revision(), this.current.types(), areas, tiles);
    }

    public void deleteType(int id) {
        for (ZoneSnapshot.ZoneArea area : this.current.areas().values()) {
            if (area.typeId() != id) continue;
            throw new IllegalArgumentException("Reasigneaza sau sterge zonele acestui tip.");
        }
        LinkedHashMap<Integer, ZoneSnapshot.ZoneType> types = new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>(this.current.types());
        if (types.remove(id) == null) {
            throw new IllegalArgumentException("Unknown type");
        }
        this.current.replaceDefinitions(types, this.current.areas());
    }

    public ZoneEditPayload toEditPayload() {
        this.finishAction();
        return new ZoneEditPayload(this.base.revision(), new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>(this.current.types()), new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>(this.current.areas()), this.changedTiles());
    }

    private LinkedHashMap<Integer, short[]> changedTiles() {
        LinkedHashMap<Integer, short[]> changes = new LinkedHashMap<Integer, short[]>();
        HashSet<Integer> keys = new HashSet<Integer>(this.base.tiles().keySet());
        keys.addAll(this.current.tiles().keySet());
        Iterator iterator = keys.iterator();
        while (iterator.hasNext()) {
            short[] after;
            int key = (Integer)iterator.next();
            short[] before = this.base.tiles().get(key);
            if (Arrays.equals(before, after = this.current.tiles().get(key))) continue;
            changes.put(key, after == null ? new short[256] : (short[])after.clone());
        }
        return changes;
    }

    private static int nextId(Map<Integer, ?> values, int max) {
        for (int id = 1; id <= max; ++id) {
            if (values.containsKey(id)) continue;
            return id;
        }
        throw new IllegalStateException("No free zone id");
    }

    private static boolean insidePolygon(double x, double z, List<int[]> points) {
        boolean inside = false;
        int i = 0;
        int j = points.size() - 1;
        while (i < points.size()) {
            int[] b;
            int[] a = points.get(i);
            if ((double)a[1] > z != (double)(b = points.get(j))[1] > z && x < (double)(b[0] - a[0]) * (z - (double)a[1]) / (double)(b[1] - a[1]) + (double)a[0]) {
                inside = !inside;
            }
            j = i++;
        }
        return inside;
    }

    private static boolean sameState(ZoneSnapshot first, ZoneSnapshot second) {
        if (!first.types().equals(second.types()) || !first.areas().equals(second.areas()) || first.tiles().size() != second.tiles().size()) {
            return false;
        }
        for (Map.Entry<Integer, short[]> entry : first.tiles().entrySet()) {
            if (Arrays.equals(entry.getValue(), second.tiles().get(entry.getKey()))) continue;
            return false;
        }
        return true;
    }

    public void mergeExternalUpdate(ZoneSnapshot newSnapshot) {
        LinkedHashMap<Integer, ZoneSnapshot.ZoneType> mergedTypes = new LinkedHashMap<Integer, ZoneSnapshot.ZoneType>(newSnapshot.types());
        LinkedHashMap<Integer, ZoneSnapshot.ZoneArea> mergedAreas = new LinkedHashMap<Integer, ZoneSnapshot.ZoneArea>(newSnapshot.areas());
        this.current.types().forEach((id, type) -> {
            if (!mergedTypes.containsKey(id)) {
                mergedTypes.put((Integer)id, (ZoneSnapshot.ZoneType)type);
            }
        });
        this.current.areas().forEach((id, area) -> {
            if (!mergedAreas.containsKey(id)) {
                mergedAreas.put((Integer)id, (ZoneSnapshot.ZoneArea)area);
            }
        });
        LinkedHashMap<Integer, short[]> mergedTiles = new LinkedHashMap<Integer, short[]>();
        HashSet<Integer> allTileKeys = new HashSet<Integer>();
        allTileKeys.addAll(newSnapshot.tiles().keySet());
        allTileKeys.addAll(this.base.tiles().keySet());
        allTileKeys.addAll(this.current.tiles().keySet());
        Iterator iterator = allTileKeys.iterator();
        while (iterator.hasNext()) {
            int key = (Integer)iterator.next();
            short[] baseOld = this.base.tiles().get(key);
            short[] baseNew = newSnapshot.tiles().get(key);
            short[] local = this.current.tiles().get(key);
            if (baseNew == null && local == null) continue;
            short[] merged = new short[256];
            boolean nonEmpty = false;
            for (int i = 0; i < 256; ++i) {
                int oldVal = baseOld == null ? 0 : Short.toUnsignedInt(baseOld[i]);
                int newVal = baseNew == null ? 0 : Short.toUnsignedInt(baseNew[i]);
                int localVal = local == null ? 0 : Short.toUnsignedInt(local[i]);
                merged[i] = localVal != oldVal ? (short)localVal : (short)newVal;
                if (merged[i] == 0) continue;
                nonEmpty = true;
            }
            if (!nonEmpty) continue;
            mergedTiles.put(key, merged);
        }
        this.base = newSnapshot.copy();
        this.current = new ZoneSnapshot(newSnapshot.revision(), mergedTypes, mergedAreas, mergedTiles);
        this.dirtyTiles.clear();
        HashSet<Integer> keys = new HashSet<Integer>(this.base.tiles().keySet());
        keys.addAll(this.current.tiles().keySet());
        Iterator iterator2 = keys.iterator();
        while (iterator2.hasNext()) {
            short[] after;
            int key = (Integer)iterator2.next();
            short[] before = this.base.tiles().get(key);
            if (Arrays.equals(before, after = this.current.tiles().get(key))) continue;
            this.dirtyTiles.add(key);
        }
    }
}
