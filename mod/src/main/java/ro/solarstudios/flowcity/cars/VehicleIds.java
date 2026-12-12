package ro.solarstudios.flowcity.cars;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Trecerea de la MrCrayfish Vehicle ("vehicle:") si de la addonul FlowCityVehicles ("flowcityvehicles:") la fVehicle ("fvehicle:").
 * Garajele, dealerul si magazinul pot avea inca id-urile vechi: le traducem la citire, asa ca masinile nu se pierd.
 */
public final class VehicleIds {
    private VehicleIds() {}

    /** Masinile EGK importate in addon -> vehiculele EGK native din fVehicle. */
    private static final Map<String, String> EGK = Map.ofEntries(
        Map.entry("duster", "duster"), Map.entry("duster_police", "duster_police"), Map.entry("duster_jandarmerie", "duster_jandarmerie"),
        Map.entry("dacia_logan", "dacia_logan"), Map.entry("dacia_logan_pd", "dacia_logan_police"), Map.entry("golf3", "golf3"),
        Map.entry("golf3_police", "golf_police"), Map.entry("gclass", "gclass"), Map.entry("gclass_offroad", "gclass_offroader"),
        Map.entry("jeep", "jeep"), Map.entry("mecanic", "mecanic"), Map.entry("mini_cooper", "minicoper"),
        Map.entry("police_classic", "police_classic"), Map.entry("ravex", "ravex"), Map.entry("salvora", "salvora"),
        Map.entry("amazon", "amazon"), Map.entry("beti", "beti"), Map.entry("bmw_m8", "bmw_m8"), Map.entry("bmwm3", "bmwm3"),
        Map.entry("brabus", "brabus"), Map.entry("duba_police", "duba_police"), Map.entry("duba_primarie", "duba_primarie"),
        Map.entry("fiat", "fiat"), Map.entry("formula1", "formula1"));

    /** Vehiculele MrCrayfish care nu exista in fVehicle -> cel mai apropiat. */
    private static final Map<String, String> MRC = Map.of(
        "sports_car", "sport", "quad_bike", "atv", "compact_helicopter", "sports_plane", "sofacopter", "sports_plane", "bath", "bumper_car");

    /** Id de tip de vehicul (entitate) vechi -> fVehicle. Id-urile deja bune raman neschimbate. */
    public static String migrate(String type) {
        if (type == null || type.isEmpty()) return type;
        int i = type.indexOf(':');
        if (i < 0) return type;
        String ns = type.substring(0, i);
        String path = type.substring(i + 1);
        if (ns.equals("flowcityvehicles")) {
            return "fvehicle:" + EGK.getOrDefault(path, path);
        }
        if (ns.equals("vehicle")) {
            String p = MRC.getOrDefault(path, path);
            return "fvehicle:" + p;
        }
        return type;
    }

    /** Id de item vechi (motor, roti, canistra...) -> fVehicle, doar daca itemul nou exista. */
    public static String migrateItem(String id) {
        if (id == null || !id.startsWith("vehicle:")) return id;
        String n = "f" + id;
        return ForgeRegistries.ITEMS.containsKey(new ResourceLocation(n)) ? n : id;
    }

    /** Traduce id-urile itemelor din NBT-ul salvat al unei masini (motor, roti), in ambele formate. */
    public static void migrateNbt(CompoundTag nbt) {
        if (nbt == null) return;
        for (String k : new String[] {"EngineStack", "WheelStack", "engineStack", "wheelStack", "SteeringWheelStack", "SpoilerStack", "HornStack"}) {
            if (nbt.contains(k, Tag.TAG_COMPOUND)) {
                CompoundTag st = nbt.getCompound(k);
                if (st.contains("id", Tag.TAG_STRING)) st.putString("id", migrateItem(st.getString("id")));
            }
        }
    }
}
