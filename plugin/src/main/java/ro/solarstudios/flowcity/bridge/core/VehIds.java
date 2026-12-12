package ro.solarstudios.flowcity.bridge.core;

import java.util.Map;

/**
 * Id-urile vehiculelor: FlowCity a trecut de la MrCrayfish ("vehicle:") si addonul FlowCityVehicles ("flowcityvehicles:") la
 * fVehicle ("fvehicle:"), inclus in modul FlowCityCore. Configurile vechi raman valabile: le traducem la citire.
 */
public final class VehIds {
    private VehIds() {}

    private static final Map<String, String> EGK = Map.ofEntries(
        Map.entry("dacia_logan_pd", "dacia_logan_police"), Map.entry("golf3_police", "golf_police"),
        Map.entry("gclass_offroad", "gclass_offroader"), Map.entry("mini_cooper", "minicoper"));
    private static final Map<String, String> MRC = Map.of(
        "sports_car", "sport", "quad_bike", "atv", "compact_helicopter", "sports_plane", "sofacopter", "sports_plane", "bath", "bumper_car");

    public static String norm(String id) {
        if (id == null) return null;
        int i = id.indexOf(':');
        if (i < 0) return id;
        String ns = id.substring(0, i);
        String p = id.substring(i + 1);
        if (ns.equals("flowcityvehicles")) return "fvehicle:" + EGK.getOrDefault(p, p);
        if (ns.equals("vehicle")) return "fvehicle:" + MRC.getOrDefault(p, p);
        return id;
    }
}
