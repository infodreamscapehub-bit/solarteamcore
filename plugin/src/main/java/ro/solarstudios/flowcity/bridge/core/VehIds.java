package ro.solarstudios.flowcity.bridge.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Id-urile vehiculelor: FlowCity a trecut de la MrCrayfish ("vehicle:") si addonul FlowCityVehicles ("flowcityvehicles:") la
 * fVehicle ("fvehicle:"), inclus in modul FlowCityCore. Configurile vechi raman valabile: le traducem la citire.
 */
public final class VehIds {
    private VehIds() {}

    private static final Map<String, String> EGK = new HashMap<String, String>();
    private static final Map<String, String> MRC = new HashMap<String, String>();

    static {
        EGK.put("dacia_logan_pd", "dacia_logan_police");
        EGK.put("golf3_police", "golf_police");
        EGK.put("gclass_offroad", "gclass_offroader");
        EGK.put("mini_cooper", "minicoper");
        MRC.put("sports_car", "sport");
        MRC.put("quad_bike", "atv");
        MRC.put("compact_helicopter", "sports_plane");
        MRC.put("sofacopter", "sports_plane");
        MRC.put("bath", "bumper_car");
    }

    public static String norm(String id) {
        if (id == null) return null;
        int i = id.indexOf(':');
        if (i < 0) return id;
        String ns = id.substring(0, i);
        String p = id.substring(i + 1);
        if (ns.equals("flowcityvehicles")) return "fvehicle:" + (EGK.containsKey(p) ? EGK.get(p) : p);
        if (ns.equals("vehicle")) return "fvehicle:" + (MRC.containsKey(p) ? MRC.get(p) : p);
        return id;
    }
}
