package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonObject;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** 1.16.5: vehiculele reale ruleaza doar pe 1.20.1, deci nu exista previzualizare 3D (ecranul afiseaza o ilustratie). */
public final class VehiclePreview {
    private VehiclePreview() {}

    public static void clear() {}

    public static boolean draw(GuiGraphics g, String type, JsonObject caps, JsonObject cfg, float x, float y, float w, float h, float yaw, float pitch, float zoom) {
        return false;
    }
}
