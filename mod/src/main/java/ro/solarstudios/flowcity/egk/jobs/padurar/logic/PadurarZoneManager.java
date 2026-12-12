package ro.solarstudios.flowcity.egk.jobs.padurar.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZone;

public class PadurarZoneManager {
    private static final List<PadurarZone> zones = new CopyOnWriteArrayList<PadurarZone>();
    private static final Map<String, Station> stations = new ConcurrentHashMap<String, Station>();
    private static final List<String> allowedWoodTypes = new CopyOnWriteArrayList<String>();

    public static void init() {
        PadurarZoneManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadPadurarZones().thenAccept(loadedZones -> {
            ArrayList<PadurarZone> newZones = new ArrayList<PadurarZone>();
            for (JobDatabase.PadurarZoneData data : loadedZones) {
                newZones.add(new PadurarZone(data.name, data.world, data.x1, data.y1, data.z1, data.x2, data.y2, data.z2));
            }
            List<PadurarZone> list = zones;
            synchronized (list) {
                zones.clear();
                zones.addAll(newZones);
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load padurar zones", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadPadurarStations().thenAccept(loadedStations -> {
            HashMap<String, Station> newStations = new HashMap<String, Station>();
            for (JobDatabase.StationData data : loadedStations) {
                newStations.put(data.name, new Station(data.name, data.type, data.world, data.x, data.y, data.z, data.yaw));
            }
            Map<String, Station> map = stations;
            synchronized (map) {
                stations.clear();
                stations.putAll(newStations);
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load padurar stations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadPadurarAllowedWoodTypes().thenAccept(loadedWood -> {
            List<String> list = allowedWoodTypes;
            synchronized (list) {
                allowedWoodTypes.clear();
                allowedWoodTypes.addAll((Collection<String>)loadedWood);
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load padurar allowed wood types", ex);
            return null;
        });
    }

    public static List<String> getAllowedWoodTypes() {
        return allowedWoodTypes;
    }

    public static void addAllowedWoodType(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return;
        }
        String cleanId = blockId.trim().toLowerCase(Locale.ROOT);
        if (!allowedWoodTypes.contains(cleanId)) {
            allowedWoodTypes.add(cleanId);
            JobDatabase.savePadurarAllowedWoodType(cleanId);
        }
    }

    public static void removeAllowedWoodType(String blockId) {
        if (blockId == null) {
            return;
        }
        String cleanId = blockId.trim().toLowerCase(Locale.ROOT);
        allowedWoodTypes.removeIf(w -> w.equalsIgnoreCase(cleanId));
        JobDatabase.deletePadurarAllowedWoodType(cleanId);
    }

    public static boolean isWoodBlockAllowed(BlockState state) {
        if (allowedWoodTypes.isEmpty()) {
            return state.is(BlockTags.LOGS);
        }
        ResourceLocation loc = ForgeRegistries.BLOCKS.getKey((Object)state.getBlock());
        if (loc != null && allowedWoodTypes.contains(loc.toString().toLowerCase(Locale.ROOT))) {
            return true;
        }
        return state.is(BlockTags.LOGS);
    }

    public static List<PadurarZone> getZones() {
        return zones;
    }

    public static Map<String, Station> getStations() {
        return stations;
    }

    public static void addZone(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        PadurarZone zone = new PadurarZone(name, world, x1, y1, z1, x2, y2, z2);
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        zones.add(zone);
        JobDatabase.savePadurarZone(new JobDatabase.PadurarZoneData(name, world, x1, y1, z1, x2, y2, z2));
    }

    public static void removeZone(String name) {
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        JobDatabase.deletePadurarZone(name);
    }

    public static void addStation(String name, String type, String world, double x, double y, double z, float yaw) {
        Station station = new Station(name, type, world, x, y, z, yaw);
        stations.put(name, station);
        JobDatabase.savePadurarStation(new JobDatabase.StationData(name, type, world, x, y, z, yaw));
    }

    public static void removeStation(String name) {
        stations.remove(name);
        JobDatabase.deletePadurarStation(name);
    }

    public static boolean isInsideAnyZone(String worldName, BlockPos pos) {
        for (PadurarZone zone : zones) {
            if (!zone.contains(worldName, pos)) continue;
            return true;
        }
        return false;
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

    public static void clearAll() {
        zones.clear();
        stations.clear();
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
