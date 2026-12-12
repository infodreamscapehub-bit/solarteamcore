package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZone;

public class FarmerSafetyZoneManager {
    private static final List<FarmerSafetyZone> safetyZones = new CopyOnWriteArrayList<FarmerSafetyZone>();

    public static void init() {
        FarmerSafetyZoneManager.reloadFromDatabase();
    }

    public static void reloadFromDatabase() {
        JobDatabase.loadSafetyZones().thenAccept(loadedZones -> {
            safetyZones.clear();
            for (JobDatabase.SafetyZoneData data : loadedZones) {
                safetyZones.add(new FarmerSafetyZone(data.name, data.world, data.x1, data.y1, data.z1, data.x2, data.y2, data.z2));
            }
        });
    }

    public static List<FarmerSafetyZone> getSafetyZones() {
        return safetyZones;
    }

    public static void addSafetyZone(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        FarmerSafetyZone zone = new FarmerSafetyZone(name, world, x1, y1, z1, x2, y2, z2);
        safetyZones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        safetyZones.add(zone);
        JobDatabase.saveSafetyZone(new JobDatabase.SafetyZoneData(name, world, x1, y1, z1, x2, y2, z2));
    }

    public static void removeSafetyZone(String name) {
        safetyZones.removeIf(z -> z.getName().equalsIgnoreCase(name));
        JobDatabase.deleteSafetyZone(name);
    }

    public static boolean isNearAnySafetyZone(String worldName, BlockPos pos, double maxDistance) {
        if (safetyZones.isEmpty()) {
            return true;
        }
        for (FarmerSafetyZone zone : safetyZones) {
            if (!(zone.getDistance(worldName, pos) <= maxDistance)) continue;
            return true;
        }
        return false;
    }

    public static void clearAll() {
        safetyZones.clear();
    }
}
