package ro.solarstudios.flowcity.egk.jobs.hoteon.command;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands;

public class EonLocationManager {
    private static final List<EonLocation> LOCATIONS = new CopyOnWriteArrayList<EonLocation>();
    private static File configFile;
    private static File lootFile;
    private static final Gson GSON;
    private static final ExecutorService IO_EXECUTOR;

    public static void init() {
        Path configPath = FMLPaths.CONFIGDIR.get();
        configFile = new File(configPath.toFile(), "hoteon_locations.json");
        lootFile = new File(configPath.toFile(), "hoteon_loots.json");
        try {
            configFile.getParentFile().mkdirs();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
        EonLocationManager.load();
        EonLocationManager.loadLoot();
    }

    public static void load() {
        if (configFile == null) {
            return;
        }
        if (!configFile.exists()) {
            System.out.println("[HOT EON] Locations config file does not exist yet.");
            return;
        }
        try (FileReader reader = new FileReader(configFile);){
            Type listType = new TypeToken<ArrayList<EonLocation>>(){}.getType();
            List<EonLocation> loaded = (List<EonLocation>)GSON.fromJson((Reader)reader, listType);
            if (loaded != null) {
                for (EonLocation loc : loaded) {
                    if (loc.cooldownSeconds <= 0) {
                        loc.cooldownSeconds = 600;
                    }
                    if (loc.dimension == null) {
                        loc.dimension = "minecraft:overworld";
                    }
                    if (loc.playerCooldowns != null) continue;
                    loc.playerCooldowns = new ConcurrentHashMap<UUID, Long>();
                }
                LOCATIONS.clear();
                LOCATIONS.addAll(loaded);
                System.out.println("[HOT EON] Loaded " + LOCATIONS.size() + " hacking locations successfully.");
            }
        }
        catch (Exception e) {
            System.err.println("[HOT EON] Error loading hacking locations config! Retaining current locations.");
            e.printStackTrace();
        }
    }

    public static void save() {
        if (configFile == null) {
            return;
        }
        ArrayList<EonLocation> snapshot = new ArrayList<EonLocation>(LOCATIONS);
        IO_EXECUTOR.submit(() -> {
            block8: {
                File tempFile = new File(configFile.getParentFile(), configFile.getName() + ".tmp");
                try {
                    configFile.getParentFile().mkdirs();
                    try (FileWriter writer = new FileWriter(tempFile);){
                        GSON.toJson(snapshot, (Appendable)writer);
                    }
                    Files.move(tempFile.toPath(), configFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                    System.out.println("[HOT EON] Saved " + snapshot.size() + " hacking locations successfully.");
                }
                catch (Exception e) {
                    System.err.println("[HOT EON] Error saving hacking locations config!");
                    e.printStackTrace();
                    if (!tempFile.exists()) break block8;
                    tempFile.delete();
                }
            }
        });
    }

    public static List<EonLocation> getLocations() {
        return LOCATIONS;
    }

    public static EonLocation getLocation(int x, int y, int z, String dimension) {
        for (EonLocation loc : LOCATIONS) {
            if (loc.x != x || loc.y != y || loc.z != z || loc.dimension != null && !loc.dimension.equals(dimension)) continue;
            if (loc.playerCooldowns == null) {
                loc.playerCooldowns = new ConcurrentHashMap<UUID, Long>();
            }
            return loc;
        }
        return null;
    }

    public static void addLocation(EonLocation loc) {
        if (loc.playerCooldowns == null) {
            loc.playerCooldowns = new ConcurrentHashMap<UUID, Long>();
        }
        LOCATIONS.removeIf(l -> l.x == loc.x && l.y == loc.y && l.z == loc.z && (l.dimension == null || l.dimension.equals(loc.dimension)));
        LOCATIONS.add(loc);
        EonLocationManager.save();
    }

    public static void removeLocation(int x, int y, int z, String dimension) {
        LOCATIONS.removeIf(l -> l.x == x && l.y == y && l.z == z && (l.dimension == null || l.dimension.equals(dimension)));
        EonLocationManager.save();
    }

    public static void clearAll() {
        LOCATIONS.clear();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static void loadLoot() {
        if (lootFile == null || !lootFile.exists()) {
            return;
        }
        try (FileReader reader = new FileReader(lootFile);){
            Type listType = new TypeToken<ArrayList<String>>(){}.getType();
            List nbtStrings = (List)GSON.fromJson((Reader)reader, listType);
            if (nbtStrings == null) return;
            ItemStack[] itemStackArray = ModCommands.customLoots;
            synchronized (ModCommands.customLoots) {
                for (int i = 0; i < Math.min(5, nbtStrings.size()); ++i) {
                    String nbtStr = (String)nbtStrings.get(i);
                    if (nbtStr == null || nbtStr.isEmpty() || nbtStr.equals("empty")) {
                        ModCommands.customLoots[i] = ItemStack.EMPTY;
                        continue;
                    }
                    try {
                        CompoundTag tag = TagParser.parseTag((String)nbtStr);
                        ModCommands.customLoots[i] = ItemStack.of((CompoundTag)tag);
                        continue;
                    }
                    catch (Exception ex) {
                        ex.printStackTrace();
                        ModCommands.customLoots[i] = ItemStack.EMPTY;
                    }
                }
                // ** MonitorExit[var3_6] (shouldn't be in output)
                System.out.println("[HOT EON] Loaded custom loots successfully.");
                return;
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void saveLoot() {
        if (lootFile == null) {
            return;
        }
        ArrayList<String> nbtStrings = new ArrayList<String>();
        ItemStack[] itemStackArray = ModCommands.customLoots;
        synchronized (ModCommands.customLoots) {
            for (int i = 0; i < 5; ++i) {
                ItemStack stack = ModCommands.customLoots[i];
                if (stack == null || stack.isEmpty()) {
                    nbtStrings.add("empty");
                    continue;
                }
                CompoundTag tag = stack.save(new CompoundTag());
                nbtStrings.add(tag.toString());
            }
            // ** MonitorExit[var1_1] (shouldn't be in output)
            IO_EXECUTOR.submit(() -> {
                block8: {
                    File tempFile = new File(lootFile.getParentFile(), lootFile.getName() + ".tmp");
                    try {
                        lootFile.getParentFile().mkdirs();
                        try (FileWriter writer = new FileWriter(tempFile);){
                            GSON.toJson(nbtStrings, (Appendable)writer);
                        }
                        Files.move(tempFile.toPath(), lootFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                        System.out.println("[HOT EON] Saved custom loots successfully.");
                    }
                    catch (Exception e) {
                        System.err.println("[HOT EON] Error saving custom loots config!");
                        e.printStackTrace();
                        if (!tempFile.exists()) break block8;
                        tempFile.delete();
                    }
                }
            });
            return;
        }
    }

    static {
        GSON = new GsonBuilder().setPrettyPrinting().create();
        IO_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "hoteon-io-thread");
            t.setDaemon(true);
            return t;
        });
    }

    public static class EonLocation {
        public String name;
        public int guiType;
        public int x;
        public int y;
        public int z;
        public String blockId;
        public int cooldownSeconds;
        public String dimension;
        public transient Map<UUID, Long> playerCooldowns = new ConcurrentHashMap<UUID, Long>();

        public EonLocation() {
        }

        public Map<UUID, Long> getPlayerCooldowns() {
            if (this.playerCooldowns == null) {
                this.playerCooldowns = new ConcurrentHashMap<UUID, Long>();
            }
            return this.playerCooldowns;
        }

        public long getCooldownEndTick(UUID uuid) {
            return this.getPlayerCooldowns().getOrDefault(uuid, 0L);
        }

        public void setCooldown(UUID uuid, long endTick) {
            this.getPlayerCooldowns().put(uuid, endTick);
        }

        public EonLocation(String name, int guiType, int x, int y, int z, String blockId, int cooldownSeconds, String dimension) {
            this();
            this.name = name;
            this.guiType = guiType;
            this.x = x;
            this.y = y;
            this.z = z;
            this.blockId = blockId;
            this.cooldownSeconds = cooldownSeconds;
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
        }

        public EonLocation(String name, int guiType, int x, int y, int z, String blockId, int cooldownSeconds) {
            this(name, guiType, x, y, z, blockId, cooldownSeconds, "minecraft:overworld");
        }

        public EonLocation(String name, int guiType, int x, int y, int z, String blockId) {
            this(name, guiType, x, y, z, blockId, 600, "minecraft:overworld");
        }
    }
}
