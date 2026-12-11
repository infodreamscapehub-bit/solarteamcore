package ro.solarstudios.flowcity.maps.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.maps.EMaps;

/**
 * Punctele de pe harta (waypoints), salvate intr-un fisier JSON in lume: world/data/flowcity_maps/waypoints.json.
 * (In modul EGK erau intr-o baza SQL a lui egk-core; aici nu avem nevoie de SQL.) Aceeasi interfata asincrona ca inainte.
 */
public class MapDatabase {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "FlowCity-Maps-DB");
        t.setDaemon(true);
        return t;
    });
    private static final List<WaypointData> DATA = new ArrayList<>();
    private static int nextId = 1;

    private static Path file() {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        Path root = s != null ? s.getWorldPath(LevelResource.ROOT) : Path.of(".");
        return root.resolve("data").resolve("flowcity_maps").resolve("waypoints.json");
    }

    private static void load() {
        DATA.clear();
        nextId = 1;
        Path f = file();
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            List<WaypointData> list = GSON.fromJson(r, new TypeToken<List<WaypointData>>() {}.getType());
            if (list != null) DATA.addAll(list);
            for (WaypointData w : DATA) nextId = Math.max(nextId, w.id() + 1);
        } catch (Exception e) {
            EMaps.LOGGER.error("Nu am putut citi punctele de pe harta din " + f, e);
        }
    }

    private static void save() {
        Path f = file();
        try {
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling("waypoints.json.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(DATA, w);
            }
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            EMaps.LOGGER.error("Nu am putut salva punctele de pe harta in " + f, e);
        }
    }

    public static CompletableFuture<Void> init() {
        return CompletableFuture.runAsync(() -> {
            synchronized (DATA) {
                load();
            }
            EMaps.LOGGER.info("Puncte pe harta incarcate: " + DATA.size());
        }, IO);
    }

    public static CompletableFuture<Integer> addWaypoint(String name, double x, double y, double z, String creatorUuid, int type, String dimension) {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (DATA) {
                int id = nextId++;
                DATA.add(new WaypointData(id, name, x, y, z, creatorUuid, type, dimension == null ? "minecraft:overworld" : dimension));
                save();
                return id;
            }
        }, IO);
    }

    public static CompletableFuture<List<WaypointData>> getAllWaypoints() {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (DATA) {
                List<WaypointData> list = new ArrayList<>(DATA);
                list.sort(Comparator.comparingInt(WaypointData::type).reversed().thenComparing(WaypointData::name, String.CASE_INSENSITIVE_ORDER));
                return list;
            }
        }, IO);
    }

    public static CompletableFuture<Boolean> deleteWaypoint(int id) {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (DATA) {
                boolean removed = DATA.removeIf(w -> w.id() == id);
                if (removed) save();
                return removed;
            }
        }, IO);
    }

    public static CompletableFuture<Boolean> updateWaypoint(int id, String name, int type) {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (DATA) {
                for (int i = 0; i < DATA.size(); i++) {
                    WaypointData w = DATA.get(i);
                    if (w.id() == id) {
                        DATA.set(i, new WaypointData(w.id(), name, w.x(), w.y(), w.z(), w.creatorUuid(), type, w.dimension()));
                        save();
                        return true;
                    }
                }
                return false;
            }
        }, IO);
    }

    public record WaypointData(int id, String name, double x, double y, double z, String creatorUuid, int type, String dimension) {
    }
}
