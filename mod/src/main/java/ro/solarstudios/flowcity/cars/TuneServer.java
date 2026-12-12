package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Operatii de tuning pe masinile din garaj (apelate DOAR de plugin, care ia banii inainte): lista cu starea reala, aplicare de
 * configuratie (culoare/jante/roti/motor/cosmetice) pe API-ul real al modului de vehicule, reparatie si inspectie. Masinile aflate
 * in lume nu se modifica (trebuie parcate in garaj), ca sa nu existe doua versiuni ale aceluiasi vehicul. Totul se salveaza in NBT-ul
 * din GarageData, deci supravietuieste despawn-ului si repornirii.
 */
final class TuneServer {
    private TuneServer() {}

    private static String s(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    static JsonObject handle(MinecraftServer server, String sub, JsonObject in) {
        switch (sub) {
            case "tune.cars":
                return cars(server, in);
            case "tune.state":
                return state(server, in);
            case "tune.apply":
                return apply(server, in);
            case "tune.repair":
                return repair(server, in);
            case "tune.inspect":
                return inspect(server, in);
            default:
                return AutoServer.fail("Subcomanda necunoscuta: " + sub);
        }
    }

    private static GarageData.Car find(MinecraftServer server, JsonObject in) {
        String v = s(in, "vuuid");
        if (v.isEmpty()) return null;
        for (GarageData.Car c : GarageData.get(server).all()) if (v.equals(c.vuuid)) return c;
        return null;
    }

    private static boolean owns(GarageData.Car c, JsonObject in) {
        String o = s(in, "owner");
        if (o.isEmpty()) return true;
        try {
            return c.owner != null && c.owner.equals(UUID.fromString(o));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /** Instanta temporara (nu intra in lume) incarcata din NBT-ul masinii din garaj. */
    private static Entity load(MinecraftServer server, GarageData.Car c) {
        EntityType<?> t = EntityType.byString(VehicleIds.migrate(c.type)).orElse(null);
        if (t == null) return null;
        Entity e = t.create(server.overworld());
        if (e == null || !VehicleApi.isVehicle(e)) return null;
        e.load(c.nbt.copy());
        return e;
    }

    private static JsonObject describe(MinecraftServer server, GarageData.Car c) {
        JsonObject j = new JsonObject();
        j.addProperty("id", c.id);
        j.addProperty("vuuid", c.vuuid);
        j.addProperty("plate", c.plate);
        j.addProperty("type", c.type);
        j.addProperty("name", c.name);
        j.addProperty("out", c.out);
        j.addProperty("pound", c.pound);
        j.addProperty("odometerKm", Math.round(c.odometerM / 100.0) / 10.0);
        j.addProperty("itpUntil", c.itpUntil);
        j.addProperty("insUntil", c.insUntil);
        JsonObject caps = AutoServer.capsOf(c.type);
        if (caps != null) j.add("caps", caps);
        if (!c.out) {
            Entity e = null;
            try {
                e = load(server, c);
                if (e != null) j.add("state", VehicleApi.state(e));
            } finally {
                if (e != null) e.discard();
            }
        }
        return j;
    }

    private static JsonObject cars(MinecraftServer server, JsonObject in) {
        UUID owner;
        try {
            owner = UUID.fromString(s(in, "owner"));
        } catch (IllegalArgumentException ex) {
            return AutoServer.fail("UUID invalid.");
        }
        JsonObject o = AutoServer.ok();
        JsonArray arr = new JsonArray();
        List<GarageData.Car> list = GarageData.get(server).of(owner);
        for (GarageData.Car c : list) if (!c.vuuid.isEmpty()) arr.add(describe(server, c));
        o.add("cars", arr);
        return o;
    }

    private static JsonObject state(MinecraftServer server, JsonObject in) {
        GarageData.Car c = find(server, in);
        if (c == null || !owns(c, in)) return AutoServer.fail("Vehiculul nu a fost gasit.");
        JsonObject o = AutoServer.ok();
        o.add("car", describe(server, c));
        return o;
    }

    private static JsonObject apply(MinecraftServer server, JsonObject in) {
        GarageData.Car c = find(server, in);
        if (c == null || !owns(c, in)) return AutoServer.fail("Vehiculul nu a fost gasit.");
        if (c.out) return AutoServer.fail("Parcheaza vehiculul in garaj inainte de tuning.");
        if (c.pound) return AutoServer.fail("Vehiculul e la pound.");
        JsonObject caps = AutoServer.capsOf(c.type);
        if (caps == null) return AutoServer.fail("Vehiculul nu e raportat de modul de vehicule.");
        JsonObject cfg = in.has("config") && in.get("config").isJsonObject() ? in.getAsJsonObject("config") : new JsonObject();
        Entity e = load(server, c);
        if (e == null) return AutoServer.fail("Nu am putut incarca vehiculul.");
        try {
            List<String> bad = VehicleApi.apply(e, cfg, caps);
            if (!bad.isEmpty()) return AutoServer.fail("Nu am putut aplica: " + bad.get(0));
            String why = verify(cfg, VehicleApi.state(e));
            if (why != null) return AutoServer.fail(why);
            CompoundTag nbt = CarsServer.strip(e.saveWithoutId(new CompoundTag()));
            nbt.putBoolean("HasEngine", true);
            nbt.putBoolean("HasWheels", true);
            c.nbt = nbt;
            GarageData.get(server).setDirty();
            JsonObject o = AutoServer.ok();
            o.add("state", VehicleApi.state(e));
            return o;
        } finally {
            e.discard();
        }
    }

    /** Dupa aplicare, starea REALA a vehiculului trebuie sa arate ce s-a cerut; altfel nu se salveaza nimic (iar pluginul returneaza banii). */
    private static String verify(JsonObject cfg, JsonObject st) {
        if (cfg.has("engine") && st.has("engine") && !cfg.get("engine").getAsString().isEmpty() && !cfg.get("engine").getAsString().equals(st.get("engine").getAsString())) {
            return "Modul nu a acceptat motorul cerut.";
        }
        if (cfg.has("wheels") && st.has("wheels") && !cfg.get("wheels").getAsString().isEmpty() && !cfg.get("wheels").getAsString().equals(st.get("wheels").getAsString())) {
            return "Modul nu a acceptat rotile cerute.";
        }
        if (cfg.has("color") && cfg.get("color").getAsInt() >= 0 && st.has("color") && (cfg.get("color").getAsInt() & 0xFFFFFF) != (st.get("color").getAsInt() & 0xFFFFFF)) {
            return "Modul nu a acceptat culoarea ceruta.";
        }
        return null;
    }

    private static JsonObject repair(MinecraftServer server, JsonObject in) {
        GarageData.Car c = find(server, in);
        if (c == null || !owns(c, in)) return AutoServer.fail("Vehiculul nu a fost gasit.");
        if (c.out) return AutoServer.fail("Parcheaza vehiculul in garaj inainte de reparatie.");
        Entity e = load(server, c);
        if (e == null) return AutoServer.fail("Nu am putut incarca vehiculul.");
        try {
            JsonObject st = VehicleApi.state(e);
            float max = st.has("maxHealth") ? st.get("maxHealth").getAsFloat() : 0;
            if (max <= 0) return AutoServer.fail("Vehiculul nu raporteaza uzura.");
            VehicleApi.setHealth(e, max);
            CompoundTag nbt = CarsServer.strip(e.saveWithoutId(new CompoundTag()));
            nbt.putBoolean("HasEngine", true);
            nbt.putBoolean("HasWheels", true);
            c.nbt = nbt;
            GarageData.get(server).setDirty();
            JsonObject o = AutoServer.ok();
            o.add("state", VehicleApi.state(e));
            return o;
        } finally {
            e.discard();
        }
    }

    private static JsonObject inspect(MinecraftServer server, JsonObject in) {
        GarageData.Car c = find(server, in);
        if (c == null || !owns(c, in)) return AutoServer.fail("Vehiculul nu a fost gasit.");
        JsonObject o = AutoServer.ok();
        o.add("car", describe(server, c));
        o.addProperty("at", System.currentTimeMillis());
        return o;
    }
}
