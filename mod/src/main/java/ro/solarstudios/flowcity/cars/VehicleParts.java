package ro.solarstudios.flowcity.cars;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Motor si roti pe formatul real al modului de vehicule 0.45.x (1.16): NBT "HasEngine"/"EngineTier"(ordinal)/"HasWheels"/"WheelType"(ordinal).
 * Pastram si "EngineStack"/"WheelStack" (formatul vehiculelor noi) ca date proprii, ca sa nu pierdem informatia despre tipul de motor.
 */
public final class VehicleParts {
    private VehicleParts() {}

    public static final String[] TIERS = {"wood", "stone", "iron", "gold", "diamond"};
    public static final String[] WHEELS = {"standard", "sports", "racing", "off_road", "snow", "all_terrain", "plastic"};
    private static final Map<String, String> FAMILY = new HashMap<>();

    private static CompoundTag stack(String id) {
        CompoundTag s = new CompoundTag();
        s.putString("id", new ResourceLocation(id).toString());
        s.putByte("Count", (byte) 1);
        return s;
    }

    /** Pune motorul/rotile pe NBT in ambele formate. "-" sau gol = nu schimba. */
    public static void apply(CompoundTag nbt, String engine, String wheels) {
        if (engine != null && !engine.isEmpty() && !engine.equals("-")) {
            nbt.put("EngineStack", stack(engine));
            nbt.put("engineStack", stack(engine)); // formatul modului de vehicule 1.20.1
            nbt.putBoolean("hasEngine", true);
            String path = new ResourceLocation(engine).getPath();
            int tier = 0;
            for (int i = 0; i < TIERS.length; i++) if (path.startsWith(TIERS[i] + "_")) tier = i;
            nbt.putBoolean("HasEngine", true);
            nbt.putInt("EngineTier", tier);
        }
        if (wheels != null && !wheels.isEmpty() && !wheels.equals("-")) {
            nbt.put("WheelStack", stack(wheels));
            nbt.put("wheelStack", stack(wheels)); // formatul modului de vehicule 1.20.1 (fara el masina apare fara roti)
            String path = new ResourceLocation(wheels).getPath();
            for (int i = 0; i < WHEELS.length; i++) {
                if (path.equals(WHEELS[i] + "_wheel")) {
                    nbt.putBoolean("HasWheels", true);
                    nbt.putInt("WheelType", i);
                }
            }
        }
    }

    /** True daca vehiculul are roti montate in formatul pe care il citeste modul 1.20.1. */
    public static boolean hasWheels(CompoundTag nbt) {
        if (nbt.contains("WheelStack", 10) && !nbt.getCompound("WheelStack").getString("id").isEmpty()
            && !nbt.getCompound("WheelStack").getString("id").equals("minecraft:air")) return true;
        return nbt.contains("wheelStack", 10) && !nbt.getCompound("wheelStack").getString("id").isEmpty()
            && !nbt.getCompound("wheelStack").getString("id").equals("minecraft:air");
    }

    /** True daca vehiculul are motor montat in formatul pe care il citeste modul 1.20.1. */
    public static boolean hasEngine(CompoundTag nbt) {
        if (nbt.getBoolean("HasEngine") && nbt.contains("EngineStack", 10) && !nbt.getCompound("EngineStack").getString("id").isEmpty()) return true;
        return nbt.contains("engineStack", 10) && !nbt.getCompound("engineStack").getString("id").isEmpty()
            && !nbt.getCompound("engineStack").getString("id").equals("minecraft:air");
    }

    /** Culoarea in ambele formate (vechi "Color", nou "color"). */
    public static void color(CompoundTag nbt, int rgb) {
        int[] c = {(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255};
        nbt.put("Color", new net.minecraft.nbt.IntArrayTag(c));
        nbt.put("color", new net.minecraft.nbt.IntArrayTag(c.clone()));
    }

    /** Benzina: cheile noi ("currentFuel"/"fuelCapacity"), cu rezerva pe cele vechi. */
    public static float fuel(CompoundTag nbt) {
        return nbt.contains("currentFuel") ? nbt.getFloat("currentFuel") : nbt.getFloat("CurrentFuel");
    }

    public static float fuelCap(CompoundTag nbt) {
        return nbt.contains("fuelCapacity") ? nbt.getFloat("fuelCapacity") : nbt.getFloat("FuelCapacity");
    }

    /** Familia motorului vehiculului (small/large/electric) prin getEngineType(); null daca vehiculul nu are motor. */
    public static String family(Level w, String type) {
        if (FAMILY.containsKey(type)) return FAMILY.get(type).isEmpty() ? null : FAMILY.get(type);
        String fam = "";
        try {
            EntityType<?> t = EntityType.byString(VehicleIds.migrate(type)).orElse(null);
            Entity e = t == null ? null : t.create(w);
            if (e != null) {
                Object o = e.getClass().getMethod("getEngineType").invoke(e);
                String n = String.valueOf(o);
                if (n.startsWith("SMALL")) fam = "small";
                else if (n.startsWith("LARGE")) fam = "large";
                else if (n.startsWith("ELECTRIC")) fam = "electric";
                e.discard();
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // vehicul fara motor
        }
        FAMILY.put(type, fam);
        return fam.isEmpty() ? null : fam;
    }

    /** Id-ul motorului montat ("-" daca nu are). */
    public static String engine(Level w, String type, CompoundTag nbt) {
        if (nbt.contains("engineStack", 10) && !nbt.getCompound("engineStack").getString("id").isEmpty()
            && !nbt.getCompound("engineStack").getString("id").equals("minecraft:air")) {
            return nbt.getCompound("engineStack").getString("id");
        }
        if (nbt.contains("EngineStack", 10) && !nbt.getCompound("EngineStack").getString("id").isEmpty()) {
            return nbt.getCompound("EngineStack").getString("id");
        }
        if (!nbt.getBoolean("HasEngine")) return "-";
        String fam = family(w, type);
        if (fam == null) return "-";
        int tier = Math.max(0, Math.min(TIERS.length - 1, nbt.getInt("EngineTier")));
        return "fvehicle:" + TIERS[tier] + "_" + fam + "_engine";
    }

    /** Id-ul rotilor montate ("-" daca nu are). */
    public static String wheels(CompoundTag nbt) {
        if (nbt.contains("wheelStack", 10) && !nbt.getCompound("wheelStack").getString("id").isEmpty()
            && !nbt.getCompound("wheelStack").getString("id").equals("minecraft:air")) {
            return nbt.getCompound("wheelStack").getString("id");
        }
        if (nbt.contains("WheelStack", 10) && !nbt.getCompound("WheelStack").getString("id").isEmpty()) {
            return nbt.getCompound("WheelStack").getString("id");
        }
        if (!nbt.getBoolean("HasWheels")) return "-";
        int w = nbt.getInt("WheelType");
        return "fvehicle:" + WHEELS[Math.max(0, Math.min(WHEELS.length - 1, w))] + "_wheel";
    }
}
