package ro.solarstudios.flowcity.egk.jobs.pescar.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZone;

public class PescarZoneManager {
    private static final List<PescarZone> zones = new CopyOnWriteArrayList<PescarZone>();
    private static final Map<String, Station> stations = new ConcurrentHashMap<String, Station>();
    private static final Map<String, List<JobDatabase.PescarDropData>> zoneDrops = new ConcurrentHashMap<String, List<JobDatabase.PescarDropData>>();
    private static final Random random = new Random();

    public static void init() {
        PescarZoneManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadPescarZones().thenAccept(loadedZones -> {
            List<PescarZone> list = zones;
            synchronized (list) {
                zones.clear();
                zoneDrops.clear();
                for (JobDatabase.PescarZoneData data : loadedZones) {
                    zones.add(new PescarZone(data.name, data.world, data.x1, data.y1, data.z1, data.x2, data.y2, data.z2));
                    PescarZoneManager.reloadZoneDrops(data.name);
                }
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load pescar zones", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadPescarStations().thenAccept(loadedStations -> {
            Map<String, Station> map = stations;
            synchronized (map) {
                stations.clear();
                for (JobDatabase.StationData data : loadedStations) {
                    stations.put(data.name, new Station(data.name, data.type, data.world, data.x, data.y, data.z, data.yaw));
                }
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load pescar stations", ex);
            return null;
        });
    }

    public static void reloadZoneDrops(String zoneName) {
        ((CompletableFuture)JobDatabase.loadPescarZoneDrops(zoneName).thenAccept(loadedDrops -> {
            if (loadedDrops != null) {
                zoneDrops.put(zoneName.toLowerCase(), new ArrayList(loadedDrops));
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load pescar drops for zone: " + zoneName, ex);
            return null;
        });
    }

    public static List<PescarZone> getZones() {
        return zones;
    }

    public static Map<String, Station> getStations() {
        return stations;
    }

    public static List<JobDatabase.PescarDropData> getZoneDrops(String zoneName) {
        return zoneDrops.getOrDefault(zoneName.toLowerCase(), new ArrayList());
    }

    public static CompletableFuture<Void> addZone(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        PescarZone zone = new PescarZone(name, world, x1, y1, z1, x2, y2, z2);
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        zones.add(zone);
        zoneDrops.put(name.toLowerCase(), new ArrayList());
        return JobDatabase.savePescarZone(new JobDatabase.PescarZoneData(name, world, x1, y1, z1, x2, y2, z2));
    }

    public static CompletableFuture<Void> removeZone(String name) {
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        zoneDrops.remove(name.toLowerCase());
        return JobDatabase.deletePescarZone(name);
    }

    public static void addStation(String name, String type, String world, double x, double y, double z, float yaw) {
        Station station = new Station(name, type, world, x, y, z, yaw);
        stations.put(name, station);
        JobDatabase.savePescarStation(new JobDatabase.StationData(name, type, world, x, y, z, yaw));
    }

    public static void removeStation(String name) {
        stations.remove(name);
        JobDatabase.deletePescarStation(name);
    }

    public static CompletableFuture<Void> addZoneDrop(String zoneName, String itemId, int weight, int minQty, int maxQty) {
        return JobDatabase.savePescarZoneDrop(zoneName, itemId, weight, minQty, maxQty).thenRun(() -> PescarZoneManager.reloadZoneDrops(zoneName));
    }

    public static CompletableFuture<Void> removeZoneDrop(String zoneName, String itemId) {
        return JobDatabase.deletePescarZoneDrop(zoneName, itemId).thenRun(() -> PescarZoneManager.reloadZoneDrops(zoneName));
    }

    public static PescarZone getZoneAt(String worldName, BlockPos pos) {
        for (PescarZone zone : zones) {
            if (!zone.contains(worldName, pos)) continue;
            return zone;
        }
        return null;
    }

    public static boolean isInsideAnyZone(String worldName, BlockPos pos) {
        return PescarZoneManager.getZoneAt(worldName, pos) != null;
    }

    public static Station getNearestStation(String type, String worldName, BlockPos pos, double maxDistance) {
        Station nearest = null;
        double minDist = Double.MAX_VALUE;
        for (Station s : stations.values()) {
            double dist;
            if (!s.type.equalsIgnoreCase(type) || !s.world.equals(worldName) || !((dist = pos.distToCenterSqr(s.x, s.y, s.z)) < minDist) || !(dist <= maxDistance * maxDistance)) continue;
            minDist = dist;
            nearest = s;
        }
        return nearest;
    }

    public static JobDatabase.PescarDropData getRandomDropForZone(String zoneName) {
        List<JobDatabase.PescarDropData> drops = zoneDrops.get(zoneName.toLowerCase());
        if (drops == null || drops.isEmpty()) {
            return null;
        }
        int totalWeight = 0;
        for (JobDatabase.PescarDropData d : drops) {
            totalWeight += d.weight;
        }
        if (totalWeight <= 0) {
            return null;
        }
        int r = random.nextInt(totalWeight);
        int currentWeightSum = 0;
        for (JobDatabase.PescarDropData d : drops) {
            if (r >= (currentWeightSum += d.weight)) continue;
            return d;
        }
        return drops.get(0);
    }

    public static void clearAll() {
        zones.clear();
        stations.clear();
        zoneDrops.clear();
    }

    public static class Station {
        public final String name;
        public final String type;
        public final String world;
        public final double x;
        public final double y;
        public final double z;
        public final float yaw;

        public Station(String name, String type, String world, double x, double y, double z, float yaw) {
            this.name = name;
            this.type = type;
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
        }
    }
}
