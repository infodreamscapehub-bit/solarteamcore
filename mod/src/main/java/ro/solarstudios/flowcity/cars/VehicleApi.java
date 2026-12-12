package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Acces la API-ul REAL al modului de vehicule (MrCrayfish 1.20.1, modId "vehicle") prin reflexie: daca modul lipseste sau o metoda
 * s-a schimbat, nimic nu crapa - doar raporteaza "nu se poate". Doar ce exista cu adevarat in API e expus: vopsea, jante (culoarea
 * rotilor), tip de roti, motor (treapta), cosmetice, viata, energie. Transmisie/suspensie/frane/handling NU exista in API.
 */
public final class VehicleApi {
    private VehicleApi() {}

    private static Class<?> vehicle() {
        try {
            return Class.forName("ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity");
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isVehicle(Entity e) {
        Class<?> c = vehicle();
        return c != null && c.isInstance(e);
    }

    private static Object call(Object o, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = o.getClass().getMethod(name, types);
        return m.invoke(o, args);
    }

    private static Object call0(Object o, String name) throws Exception {
        return o.getClass().getMethod(name).invoke(o);
    }

    private static boolean b(Object o, String name, boolean def) {
        try {
            return (Boolean) call0(o, name);
        } catch (Throwable t) {
            return def;
        }
    }

    private static double f(Object o, String name, double def) {
        try {
            return ((Number) call0(o, name)).doubleValue();
        } catch (Throwable t) {
            return def;
        }
    }

    private static String simpleFamily(Entity e) {
        for (Class<?> c = e.getClass(); c != null; c = c.getSuperclass()) {
            String n = c.getSimpleName();
            if (n.equals("BoatEntity")) return "water";
            if (n.equals("HelicopterEntity") || n.equals("PlaneEntity")) return "air";
            if (n.equals("TrailerEntity")) return "trailer";
        }
        return "land";
    }

    /** Capabilitatile reale ale unui tip de vehicul (instanta temporara). */
    public static JsonObject caps(Entity e, ResourceLocation id) {
        JsonObject o = new JsonObject();
        try {
            o.addProperty("type", id.toString());
            String fam = simpleFamily(e);
            o.addProperty("family", fam);
            Object props = call0(e, "getProperties");
            o.addProperty("canPaint", b(props, "canBePainted", false));
            o.addProperty("canWheels", b(e, "canChangeWheels", false));
            o.addProperty("health", f(e, "getMaxHealth", 0));
            try {
                o.addProperty("color", ((Number) call0(e, "getColor")).intValue() & 0xFFFFFF);
            } catch (Throwable t) {
                o.addProperty("color", 0xFFFFFF);
            }
            try {
                o.addProperty("seats", ((java.util.List<?>) call0(props, "getSeats")).size());
                o.addProperty("wheelCount", ((java.util.List<?>) call0(props, "getWheels")).size());
            } catch (Throwable t) {
                // optional
            }
            boolean engine = b(e, "hasEngine", false);
            o.addProperty("hasEngine", engine);
            if (engine) {
                o.addProperty("power", f(e, "getEnginePower", 0));
                o.addProperty("energy", f(e, "getFuelCapacity", 0));
                try {
                    String tid = ((ResourceLocation) call0(call0(e, "getEngineType"), "getId")).getPath();
                    o.addProperty("engineFamily", tid.contains("small") ? "small" : tid.contains("large") ? "large" : tid.contains("electric") ? "electric" : "");
                } catch (Throwable t) {
                    o.addProperty("engineFamily", "");
                }
                if ("land".equals(fam)) {
                    JsonArray tiers = new JsonArray();
                    Class<?> et = Class.forName("ro.solarstudios.flowcity.fvehicle.entity.EngineTier");
                    for (Object tier : et.getEnumConstants()) {
                        JsonObject t = new JsonObject();
                        t.addProperty("name", ((Enum<?>) tier).name().toLowerCase(java.util.Locale.ROOT));
                        t.addProperty("power", f(tier, "getPowerMultiplier", 1));
                        t.addProperty("addSpeed", f(tier, "getAdditionalMaxSpeed", 0));
                        tiers.add(t);
                    }
                    o.add("tiers", tiers);
                }
            }
            if (b(e, "canChangeWheels", false)) {
                JsonArray ws = new JsonArray();
                Class<?> wt = Class.forName("ro.solarstudios.flowcity.fvehicle.entity.WheelType");
                for (Object w : wt.getEnumConstants()) {
                    JsonObject t = new JsonObject();
                    t.addProperty("id", ((Enum<?>) w).name().toLowerCase(java.util.Locale.ROOT));
                    t.addProperty("road", f(w, "getRoadFrictionFactor", 0));
                    t.addProperty("dirt", f(w, "getDirtFrictionFactor", 0));
                    t.addProperty("snow", f(w, "getSnowFrictionFactor", 0));
                    t.addProperty("base", f(w, "getBaseTraction", 0));
                    t.addProperty("slide", f(w, "getSlideTraction", 0));
                    ws.add(t);
                }
                o.add("wheelTypes", ws);
            }
            JsonObject cos = new JsonObject();
            Object cm = call0(props, "getCosmetics");
            if (cm instanceof Map) {
                for (Map.Entry<?, ?> en : ((Map<?, ?>) cm).entrySet()) {
                    java.util.List<?> models = (java.util.List<?>) call0(en.getValue(), "getModelLocations");
                    if (models.size() < 2) continue; // un singur model = piesa de serie, nimic de ales
                    JsonArray arr = new JsonArray();
                    for (Object m : models) arr.add(m.toString());
                    cos.add(en.getKey().toString(), arr);
                }
            }
            o.add("cosmetics", cos);
        } catch (Throwable t) {
            o.addProperty("error", String.valueOf(t));
        }
        return o;
    }

    private static ItemStack stack(String id) {
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return it == null || it == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(it);
    }

    /**
     * Aplica configuratia {color, rim, engine, wheels, cosm} pe un vehicul (instanta vie sau incarcata din NBT). Intoarce lista de
     * probleme (gol = totul aplicat). Validarea de pret/permisiune e facuta de plugin; aici doar ce accepta efectiv vehiculul.
     */
    public static java.util.List<String> apply(Entity e, JsonObject cfg, JsonObject caps) {
        java.util.List<String> bad = new java.util.ArrayList<>();
        try {
            if (cfg.has("color") && cfg.get("color").getAsInt() >= 0) {
                int c = cfg.get("color").getAsInt() & 0xFFFFFF;
                call(e, "setColorRGB", new Class<?>[] {int.class, int.class, int.class}, (c >> 16) & 255, (c >> 8) & 255, c & 255);
            }
        } catch (Throwable t) {
            bad.add("vopsea: " + t);
        }
        try {
            if (cfg.has("engine") && caps != null && caps.has("engineFamily") && !caps.get("engineFamily").getAsString().isEmpty()) {
                ItemStack s = stack("fvehicle:" + cfg.get("engine").getAsString() + "_" + caps.get("engineFamily").getAsString() + "_engine");
                if (s.isEmpty()) bad.add("motor: item inexistent");
                else call(e, "setEngineStack", new Class<?>[] {ItemStack.class}, s);
            }
        } catch (Throwable t) {
            bad.add("motor: " + t);
        }
        try {
            boolean w = cfg.has("wheels") && !cfg.get("wheels").getAsString().isEmpty();
            boolean r = cfg.has("rim") && cfg.get("rim").getAsInt() >= 0;
            if (w || r) {
                ItemStack s;
                if (w) {
                    s = stack("fvehicle:" + cfg.get("wheels").getAsString() + "_wheel");
                } else {
                    s = ((ItemStack) call0(e, "getWheelStack")).copy();
                }
                if (s.isEmpty()) {
                    bad.add("roti: item inexistent");
                } else {
                    if (r) s.getOrCreateTag().putInt("color", cfg.get("rim").getAsInt() & 0xFFFFFF);
                    call(e, "setWheelStack", new Class<?>[] {ItemStack.class}, s);
                }
            }
        } catch (Throwable t) {
            bad.add("roti: " + t);
        }
        try {
            if (cfg.has("cosm") && cfg.get("cosm").isJsonObject()) {
                Object tracker = call0(e, "getCosmeticTracker");
                for (Map.Entry<String, com.google.gson.JsonElement> en : cfg.getAsJsonObject("cosm").entrySet()) {
                    if (en.getValue().getAsString().isEmpty()) continue;
                    call(tracker, "setSelectedModel", new Class<?>[] {ResourceLocation.class, ResourceLocation.class},
                        new ResourceLocation(en.getKey()), new ResourceLocation(en.getValue().getAsString()));
                }
            }
        } catch (Throwable t) {
            bad.add("cosmetice: " + t);
        }
        return bad;
    }

    /** Starea reala curenta a unui vehicul (pentru inspectie / tuning): culoare, motor, roti, viata, energie. */
    public static JsonObject state(Entity e) {
        JsonObject o = new JsonObject();
        try {
            o.addProperty("color", ((Number) call0(e, "getColor")).intValue() & 0xFFFFFF);
        } catch (Throwable t) {
            // ignorat
        }
        try {
            o.addProperty("health", f(e, "getHealth", 0));
            o.addProperty("maxHealth", f(e, "getMaxHealth", 0));
            o.addProperty("energy", f(e, "getCurrentFuel", 0));
            o.addProperty("energyCap", f(e, "getFuelCapacity", 0));
        } catch (Throwable t) {
            // ignorat
        }
        try {
            Optional<?> tier = (Optional<?>) call0(e, "getEngineTier");
            if (tier.isPresent() && tier.get() instanceof Enum) o.addProperty("engine", ((Enum<?>) tier.get()).name().toLowerCase(java.util.Locale.ROOT));
        } catch (Throwable t) {
            // ignorat
        }
        try {
            Optional<?> w = (Optional<?>) call0(e, "getWheelType");
            if (w.isPresent() && w.get() instanceof Enum) o.addProperty("wheels", ((Enum<?>) w.get()).name().toLowerCase(java.util.Locale.ROOT));
            ItemStack ws = (ItemStack) call0(e, "getWheelStack");
            CompoundTag tg = ws.getTag();
            if (tg != null && tg.contains("color")) o.addProperty("rim", tg.getInt("color") & 0xFFFFFF);
        } catch (Throwable t) {
            // ignorat
        }
        return o;
    }

    public static void setHealth(Entity e, float hp) {
        try {
            call(e, "setHealth", new Class<?>[] {float.class}, hp);
        } catch (Throwable t) {
            // ignorat
        }
    }

    public static void setEnergy(Entity e, float v) {
        try {
            call(e, "setCurrentFuel", new Class<?>[] {float.class}, v);
        } catch (Throwable t) {
            // ignorat
        }
    }
}
