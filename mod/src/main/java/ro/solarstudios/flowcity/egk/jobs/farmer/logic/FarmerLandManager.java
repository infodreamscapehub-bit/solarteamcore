package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.MelonBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLand;

public class FarmerLandManager {
    private static final List<FarmerLand> lands = new CopyOnWriteArrayList<FarmerLand>();
    private static final Map<String, Station> stations = new ConcurrentHashMap<String, Station>();

    public static void init() {
        FarmerLandManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        ((CompletableFuture)JobDatabase.loadLands().thenAccept(loadedLands -> {
            List<FarmerLand> list = lands;
            synchronized (list) {
                lands.clear();
                for (JobDatabase.FarmerLandData data : loadedLands) {
                    lands.add(new FarmerLand(data.name, data.world, data.x1, data.y1, data.z1, data.x2, data.y2, data.z2));
                }
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load lands", ex);
            return null;
        });
        ((CompletableFuture)JobDatabase.loadStations().thenAccept(loadedStations -> {
            Map<String, Station> map = stations;
            synchronized (map) {
                stations.clear();
                for (JobDatabase.StationData data : loadedStations) {
                    stations.put(data.name, new Station(data.name, data.type, data.world, data.x, data.y, data.z, data.yaw));
                }
            }
        })).exceptionally(ex -> {
            EJobs.LOGGER.error("Failed to load stations", ex);
            return null;
        });
    }

    public static List<FarmerLand> getLands() {
        return lands;
    }

    public static Map<String, Station> getStations() {
        return stations;
    }

    public static void addLand(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        FarmerLand land = new FarmerLand(name, world, x1, y1, z1, x2, y2, z2);
        lands.removeIf(l -> l.getName().equalsIgnoreCase(name));
        lands.add(land);
        JobDatabase.saveLand(new JobDatabase.FarmerLandData(name, world, x1, y1, z1, x2, y2, z2));
    }

    public static void removeLand(String name) {
        lands.removeIf(l -> l.getName().equalsIgnoreCase(name));
        JobDatabase.deleteLand(name);
    }

    public static void addStation(String name, String type, String world, double x, double y, double z, float yaw) {
        Station station = new Station(name, type, world, x, y, z, yaw);
        stations.put(name, station);
        JobDatabase.saveStation(new JobDatabase.StationData(name, type, world, x, y, z, yaw));
    }

    public static void removeStation(String name) {
        stations.remove(name);
        JobDatabase.deleteStation(name);
    }

    public static boolean isInsideAnyLand(String worldName, BlockPos pos) {
        for (FarmerLand land : lands) {
            if (!land.contains(worldName, pos)) continue;
            return true;
        }
        return false;
    }

    public static boolean isNearAnyLand(String worldName, BlockPos pos, double maxDistance) {
        if (lands.isEmpty()) {
            return true;
        }
        for (FarmerLand land : lands) {
            if (!(land.getDistance(worldName, pos) <= maxDistance)) continue;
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
        lands.clear();
        stations.clear();
    }

    public static void clearLandBlocks(String landName, MinecraftServer server) {
        FarmerLand land = null;
        for (FarmerLand l : lands) {
            if (!l.getName().equalsIgnoreCase(landName)) continue;
            land = l;
            break;
        }
        if (land == null) {
            return;
        }
        try {
            ResourceKey dimKey = ResourceKey.create((ResourceKey)Registries.DIMENSION, (ResourceLocation)new ResourceLocation(land.getWorld()));
            ServerLevel level = server.getLevel(dimKey);
            if (level == null) {
                return;
            }
            for (int x = land.getX1(); x <= land.getX2(); ++x) {
                for (int z = land.getZ1(); z <= land.getZ2(); ++z) {
                    for (int y = land.getY1() - 16; y <= land.getY2() + 16; ++y) {
                        BlockPos pos = new BlockPos(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        Block block = state.getBlock();
                        if (!FarmerLandManager.isClearablePlant(block)) continue;
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        catch (Exception e) {
            EJobs.LOGGER.error("Failed to clear land blocks for land: " + landName, (Throwable)e);
        }
    }

    private static boolean isClearablePlant(Block block) {
        return block instanceof BushBlock || block instanceof CocoaBlock || block instanceof PumpkinBlock || block instanceof MelonBlock || block instanceof AttachedStemBlock || block instanceof SugarCaneBlock || block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock || block instanceof CactusBlock;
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
