package ro.solarstudios.flowcity.maps.logic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.block.GPSDirectionalBlock;
import ro.solarstudios.flowcity.maps.logic.ServerMapManager;
import ro.solarstudios.flowcity.maps.registry.ModBlocks;

public class StreetGraphManager {
    private static final File FILE = new File("config/emaps-streets.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, StreetNode> nodes = new ConcurrentHashMap<String, StreetNode>();
    private static final AtomicBoolean isDirty = new AtomicBoolean(false);

    public static String generateKey(int x, int y, int z, String dimension) {
        String sanitizedDim = (dimension != null ? dimension : "minecraft:overworld").replace(":", "_");
        return "node_" + sanitizedDim + "_" + x + "_" + y + "_" + z;
    }

    public static void load() {
        block15: {
            if (!FILE.exists()) {
                nodes = new ConcurrentHashMap<String, StreetNode>();
                StreetGraphManager.importOldFlowCityGps();
                return;
            }
            try {
                FILE.getParentFile().mkdirs();
                try (BufferedReader reader = Files.newBufferedReader(FILE.toPath(), StandardCharsets.UTF_8);){
                    Type type = new TypeToken<Map<String, StreetNode>>(){}.getType();
                    Map<String, StreetNode> loaded = GSON.fromJson((Reader)reader, type);
                    nodes = new ConcurrentHashMap<String, StreetNode>();
                    if (loaded == null) break block15;
                    for (Map.Entry<String, StreetNode> entry : loaded.entrySet()) {
                        String correctKey;
                        StreetNode node = (StreetNode)entry.getValue();
                        if (node.dimension == null) {
                            node.dimension = "minecraft:overworld";
                        }
                        node.name = correctKey = StreetGraphManager.generateKey(node.x, node.y, node.z, node.dimension);
                        ArrayList<String> migratedConns = new ArrayList<String>();
                        Iterator<String> iterator = node.connections.iterator();
                        while (iterator.hasNext()) {
                            String conn;
                            String targetKey = conn = iterator.next();
                            if (conn.startsWith("node_") && !conn.contains("_minecraft_") && !conn.contains("_nether_") && !conn.contains("_the_end_") && conn.split("_").length == 4) {
                                StreetNode targetNode = (StreetNode)loaded.get(conn);
                                String targetDim = targetNode != null && targetNode.dimension != null ? targetNode.dimension : "minecraft:overworld";
                                String[] parts = conn.split("_");
                                try {
                                    int cx = Integer.parseInt(parts[1]);
                                    int cy = Integer.parseInt(parts[2]);
                                    int cz = Integer.parseInt(parts[3]);
                                    targetKey = StreetGraphManager.generateKey(cx, cy, cz, targetDim);
                                }
                                catch (Exception exception) {
                                    // empty catch block
                                }
                            }
                            migratedConns.add(targetKey);
                        }
                        node.connections = new CopyOnWriteArrayList<String>(migratedConns);
                        nodes.put(correctKey, node);
                    }
                }
            }
            catch (Exception e) {
                EMaps.LOGGER.error("Nu s-a putut incarca reteaua de strazi", (Throwable)e);
                nodes = new ConcurrentHashMap<String, StreetNode>();
            }
        }
    }

    public static void save() {
        isDirty.set(true);
    }

    public static void tickSave() {
        if (isDirty.compareAndSet(true, false)) {
            HashMap<String, StreetNode> nodesCopy = new HashMap<String, StreetNode>(nodes);
            ServerMapManager.IO_EXECUTOR.execute(() -> {
                try {
                    FILE.getParentFile().mkdirs();
                    File tempFile = new File(FILE.getParent(), FILE.getName() + ".tmp");
                    try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);){
                        GSON.toJson(nodesCopy, (Appendable)writer);
                    }
                    if (tempFile.exists()) {
                        if (FILE.exists()) {
                            FILE.delete();
                        }
                        tempFile.renameTo(FILE);
                    }
                }
                catch (Exception e) {
                    EMaps.LOGGER.error("Nu s-a putut salva asincron reteaua de strazi", (Throwable)e);
                }
            });
        }
    }

    public static Map<String, StreetNode> getNodes() {
        return nodes;
    }

    public static StreetNode getNodeAt(BlockPos pos, String dimension) {
        String key = StreetGraphManager.generateKey(pos.getX(), pos.getY(), pos.getZ(), dimension);
        return nodes.get(key);
    }

    public static void registerNode(BlockPos pos, BlockState state, String dimension) {
        String key = StreetGraphManager.generateKey(pos.getX(), pos.getY(), pos.getZ(), dimension);
        String type = "path";
        if (state.is((Block)ModBlocks.GPS_INTERSECTION.get())) {
            type = "intersection";
        } else if (state.is((Block)ModBlocks.GPS_ONEWAY.get())) {
            type = "oneway";
        } else if (state.is((Block)ModBlocks.GPS_TWOWAY.get())) {
            type = "twoway";
        }
        String facing = "north";
        if (state.hasProperty((Property)GPSDirectionalBlock.FACING)) {
            facing = ((Direction)state.getValue((Property)GPSDirectionalBlock.FACING)).getName();
        }
        StreetNode node = new StreetNode(key, pos.getX(), pos.getY(), pos.getZ(), type, facing, dimension);
        nodes.put(key, node);
        StreetGraphManager.save();
        EMaps.LOGGER.info("Nod GPS inregistrat la " + pos.toShortString() + " in " + dimension);
    }

    public static void removeNode(BlockPos pos, String dimension) {
        String key = StreetGraphManager.generateKey(pos.getX(), pos.getY(), pos.getZ(), dimension);
        if (nodes.containsKey(key)) {
            nodes.remove(key);
            for (StreetNode other : nodes.values()) {
                other.connections.remove(key);
            }
            StreetGraphManager.save();
            EMaps.LOGGER.info("Nod GPS sters de la " + pos.toShortString() + " in " + dimension);
        }
    }

    public static boolean connectNodes(BlockPos posA, BlockPos posB, String dimension, boolean biDirectional) {
        String keyA = StreetGraphManager.generateKey(posA.getX(), posA.getY(), posA.getZ(), dimension);
        String keyB = StreetGraphManager.generateKey(posB.getX(), posB.getY(), posB.getZ(), dimension);
        StreetNode nodeA = nodes.get(keyA);
        StreetNode nodeB = nodes.get(keyB);
        if (nodeA != null && nodeB != null) {
            if (!nodeA.connections.contains(keyB)) {
                nodeA.connections.add(keyB);
            }
            if (biDirectional && !nodeB.connections.contains(keyA)) {
                nodeB.connections.add(keyA);
            }
            StreetGraphManager.save();
            return true;
        }
        return false;
    }

    public static boolean disconnectNodes(BlockPos posA, BlockPos posB, String dimension) {
        String keyA = StreetGraphManager.generateKey(posA.getX(), posA.getY(), posA.getZ(), dimension);
        String keyB = StreetGraphManager.generateKey(posB.getX(), posB.getY(), posB.getZ(), dimension);
        StreetNode nodeA = nodes.get(keyA);
        StreetNode nodeB = nodes.get(keyB);
        boolean changed = false;
        if (nodeA != null && nodeA.connections.remove(keyB)) {
            changed = true;
        }
        if (nodeB != null && nodeB.connections.remove(keyA)) {
            changed = true;
        }
        if (changed) {
            StreetGraphManager.save();
        }
        return changed;
    }

    public static boolean disconnectAll(BlockPos pos, String dimension) {
        String key = StreetGraphManager.generateKey(pos.getX(), pos.getY(), pos.getZ(), dimension);
        StreetNode node = nodes.get(key);
        boolean changed = false;
        if (node != null && !node.connections.isEmpty()) {
            node.connections.clear();
            changed = true;
        }
        for (StreetNode other : nodes.values()) {
            if (!other.connections.remove(key)) continue;
            changed = true;
        }
        if (changed) {
            StreetGraphManager.save();
        }
        return changed;
    }

    public static void clearCache() {
        nodes.clear();
    }

    /**
     * Migrare din vechiul GPS FlowCity (flowcity-gps.json: [x, y, z, tip, dx, dz, [[x,y,z]...]], doar overworld). Blocurile
     * gps_* au aceleasi id-uri, deci reteaua deja construita ramane valabila. Se face o singura data (cand nu exista inca
     * config/emaps-streets.json).
     */
    private static void importOldFlowCityGps() {
        File old = new File("flowcity-gps.json");
        if (!old.exists()) return;
        try {
            String txt = new String(Files.readAllBytes(old.toPath()), StandardCharsets.UTF_8);
            com.google.gson.JsonArray root = com.google.gson.JsonParser.parseString(txt).getAsJsonArray();
            String dim = "minecraft:overworld";
            String[] types = {"path", "oneway", "twoway", "intersection"};
            for (com.google.gson.JsonElement e : root) {
                com.google.gson.JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), y = a.get(1).getAsInt(), z = a.get(2).getAsInt(), t = a.get(3).getAsInt();
                int dx = a.get(4).getAsInt(), dz = a.get(5).getAsInt();
                String facing = dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north";
                String key = generateKey(x, y, z, dim);
                StreetNode n = new StreetNode(key, x, y, z, t >= 0 && t < types.length ? types[t] : "path", facing, dim);
                if (a.size() > 6) {
                    for (com.google.gson.JsonElement c : a.get(6).getAsJsonArray()) {
                        com.google.gson.JsonArray q = c.getAsJsonArray();
                        n.connections.add(generateKey(q.get(0).getAsInt(), q.get(1).getAsInt(), q.get(2).getAsInt(), dim));
                    }
                }
                nodes.put(key, n);
            }
            for (StreetNode n : nodes.values()) n.connections.removeIf(k -> !nodes.containsKey(k));
            EMaps.LOGGER.info("GPS: am importat " + nodes.size() + " noduri din vechiul flowcity-gps.json");
            save();
        } catch (Exception ex) {
            EMaps.LOGGER.warn("GPS: nu am putut importa flowcity-gps.json: " + ex);
        }
    }

    public static class StreetNode {
        public String name;
        public int x;
        public int y;
        public int z;
        public String type;
        public String facing;
        public String dimension;
        public List<String> connections = new CopyOnWriteArrayList<String>();

        public StreetNode() {
            this.connections = new CopyOnWriteArrayList<String>();
        }

        public StreetNode(String name, int x, int y, int z, String type, String facing, String dimension) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.type = type;
            this.facing = facing;
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
        }
    }
}
