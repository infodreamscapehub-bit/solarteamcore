package ro.solarstudios.flowcity.egk.jobs.miner.logic;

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
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZone;

public class MinerZoneManager {
    private static final List<MinerZone> zones = new CopyOnWriteArrayList<MinerZone>();
    private static final Map<String, Station> stations = new ConcurrentHashMap<String, Station>();
    private static final List<String> allowedOreTypes = new CopyOnWriteArrayList<String>();
    @Deprecated
    private static final List<String> allowedWoodTypes = allowedOreTypes;

    public static void init() {
        MinerZoneManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadMinerZones().thenAccept(loadedZones -> {
            ArrayList<MinerZone> newZones = new ArrayList<MinerZone>();
            for (JobDatabase.MinerZoneData data : loadedZones) {
                newZones.add(new MinerZone(data.name, data.world, data.x1, data.y1, data.z1, data.x2, data.y2, data.z2));
            }
            List<MinerZone> list = zones;
            synchronized (list) {
                zones.clear();
                zones.addAll(newZones);
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load miner zones", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadMinerStations().thenAccept(loadedStations -> {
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
            EJobs.LOGGER.error("Failed to load miner stations", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadMinerAllowedOreTypes().thenAccept(loadedOres -> {
            List<String> list = allowedOreTypes;
            synchronized (list) {
                allowedOreTypes.clear();
                allowedOreTypes.addAll((Collection<String>)loadedOres);
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load miner allowed ore types", ex);
            return null;
        });
    }

    public static List<String> getAllowedOreTypes() {
        return allowedOreTypes;
    }

    @Deprecated
    public static List<String> getAllowedWoodTypes() {
        return MinerZoneManager.getAllowedOreTypes();
    }

    public static void addAllowedOreType(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return;
        }
        String cleanId = blockId.trim().toLowerCase(Locale.ROOT);
        if (!allowedOreTypes.contains(cleanId)) {
            allowedOreTypes.add(cleanId);
            JobDatabase.saveMinerAllowedOreType(cleanId);
        }
    }

    @Deprecated
    public static void addAllowedWoodType(String blockId) {
        MinerZoneManager.addAllowedOreType(blockId);
    }

    public static void removeAllowedOreType(String blockId) {
        if (blockId == null) {
            return;
        }
        String cleanId = blockId.trim().toLowerCase(Locale.ROOT);
        allowedOreTypes.removeIf(w -> w.equalsIgnoreCase(cleanId));
        JobDatabase.deleteMinerAllowedOreType(cleanId);
    }

    @Deprecated
    public static void removeAllowedWoodType(String blockId) {
        MinerZoneManager.removeAllowedOreType(blockId);
    }

    public static boolean isOreBlockAllowed(BlockState state) {
        if (state == null) {
            return false;
        }
        if (allowedWoodTypes.isEmpty()) {
            return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
        }
        ResourceLocation loc = ForgeRegistries.BLOCKS.getKey((Object)state.getBlock());
        if (loc != null && allowedWoodTypes.contains(loc.toString().toLowerCase(Locale.ROOT))) {
            return true;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
    }

    public static boolean isWoodBlockAllowed(BlockState state) {
        return MinerZoneManager.isOreBlockAllowed(state);
    }

    public static List<MinerZone> getZones() {
        return zones;
    }

    public static Map<String, Station> getStations() {
        return stations;
    }

    public static void addZone(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        MinerZone zone = new MinerZone(name, world, x1, y1, z1, x2, y2, z2);
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        zones.add(zone);
        JobDatabase.saveMinerZone(new JobDatabase.MinerZoneData(name, world, x1, y1, z1, x2, y2, z2));
    }

    public static void removeZone(String name) {
        zones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        JobDatabase.deleteMinerZone(name);
    }

    public static void addStation(String name, String type, String world, double x, double y, double z, float yaw) {
        Station station = new Station(name, type, world, x, y, z, yaw);
        stations.put(name, station);
        JobDatabase.saveMinerStation(new JobDatabase.StationData(name, type, world, x, y, z, yaw));
    }

    public static void removeStation(String name) {
        stations.remove(name);
        JobDatabase.deleteMinerStation(name);
    }

    public static boolean isInsideAnyZone(String worldName, BlockPos pos) {
        for (MinerZone zone : zones) {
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
        allowedWoodTypes.clear();
        allowedOreTypes.clear();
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
