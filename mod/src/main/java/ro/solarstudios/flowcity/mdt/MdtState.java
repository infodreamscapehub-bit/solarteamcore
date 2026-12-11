package ro.solarstudios.flowcity.mdt;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Starea clientului MDT: ultimele date primite de la server. */
public final class MdtState {
    private MdtState() {}

    public static JsonObject state = new JsonObject();
    public static JsonObject citizen = null;
    public static JsonArray found = new JsonArray();
    public static String foundQuery = "";
    public static JsonObject plate = null;
    public static boolean officer;
    public static String lastAlertName = "";
    public static double lastAlertX;
    public static double lastAlertZ;

    public static void reset() {
        state = new JsonObject();
        citizen = null;
        found = new JsonArray();
        foundQuery = "";
        plate = null;
        officer = false;
        lastAlertName = "";
    }
}
