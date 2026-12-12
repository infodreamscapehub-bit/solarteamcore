package ro.solarstudios.flowcity.fvehicle.debug;

import java.util.UUID;
import javax.annotation.Nullable;

public class GeoDebugValues {
    public static boolean DEBUG_MODE = true;
    public static double x = 0.0;
    public static double y = 0.0;
    public static double z = 0.0;
    public static float scale = 1.0f;
    @Nullable
    private static UUID targetVehicleUUID = null;
    @Nullable
    public static UUID targetUUIDToCapture = null;

    public static void setTarget(UUID uuid, double baseX, double baseY, double baseZ, float baseScale) {
        targetVehicleUUID = uuid;
        x = baseX;
        y = baseY;
        z = baseZ;
        scale = baseScale;
        targetUUIDToCapture = null;
    }

    public static void sync(UUID uuid, double baseX, double baseY, double baseZ, float baseScale) {
        if (targetUUIDToCapture != null && targetUUIDToCapture.equals(uuid)) {
            GeoDebugValues.setTarget(uuid, baseX, baseY, baseZ, baseScale);
        }
    }

    public static boolean isTarget(UUID uuid) {
        return targetVehicleUUID != null && targetVehicleUUID.equals(uuid);
    }

    public static void reset() {
        targetVehicleUUID = null;
        targetUUIDToCapture = null;
    }

    public static String getAsCode() {
        return String.format("double translateX = %.4f;\ndouble translateY = %.4f;\ndouble translateZ = %.4f;\nfloat scale = %.4fF;", x, y, z, Float.valueOf(scale));
    }
}
