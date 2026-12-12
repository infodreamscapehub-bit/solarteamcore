package ro.solarstudios.flowcity.fvehicle.client.util;

import ro.solarstudios.flowcity.fvehicle.eVehicle;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class VehicleAssetHelper {
    private static final Map<String, String> PATH_INDEX = new HashMap<String, String>();
    private static boolean initialized = false;

    public static void init() {
        if (initialized) {
            return;
        }
        try {
            ResourceManager manager = Minecraft.getInstance().getResourceManager();
            eVehicle.LOGGER.info("Starting Magic Asset Lookup scan for namespace: vehicle");
            manager.listResources("geo", location -> location.getNamespace().equals("fvehicle")).forEach((location, resource) -> {
                String path = location.getPath();
                if (path.endsWith("_body.geo.json")) {
                    String fileName = path.substring(path.lastIndexOf("/") + 1);
                    String entityName = fileName.replace("_body.geo.json", "");
                    String folderPath = "";
                    int lastSlash = path.lastIndexOf("/");
                    if (lastSlash > 3) {
                        folderPath = path.substring(4, lastSlash + 1);
                    }
                    PATH_INDEX.put(entityName, folderPath);
                    eVehicle.LOGGER.info("Indexed vehicle: " + entityName + " -> path: " + folderPath);
                }
            });
        }
        catch (Exception e) {
            eVehicle.LOGGER.error("Failed to initialize VehicleAssetHelper", (Throwable)e);
        }
        initialized = true;
    }

    public static String getPathPrefix(String entityName) {
        if (!initialized) {
            VehicleAssetHelper.init();
        }
        String prefix = PATH_INDEX.getOrDefault(entityName, "");
        return prefix;
    }

    public static void reset() {
        initialized = false;
        PATH_INDEX.clear();
    }
}
