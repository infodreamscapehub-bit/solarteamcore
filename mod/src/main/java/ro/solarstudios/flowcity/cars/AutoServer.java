package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Puntea dealer/tuning pe partea de mod (1.20.1): comenzi interne /fccars auto &lt;sub&gt; &lt;tx&gt; [b64json] apelate DOAR de plugin
 * (consola/OP), cu raspuns sincron prin /fcauto rep. Mod-ul detine instantele de vehicule si garajele; pluginul detine banii.
 * Test drive-ul e aplicat si aici (expirare, deconectare, repornire) ca sa nu ramana niciodata un vehicul de test in lume.
 */
public final class AutoServer {
    private static final Logger LOG = LoggerFactory.getLogger("FlowCity/Auto");
    private static final String TD_TAG = "fcTestDrive";
    private static final String TD_UNTIL = "fcTdUntil";
    private static boolean registered;
    private static final Map<UUID, Td> TESTS = new HashMap<>();
    private static final Map<String, JsonObject> CAPS = new HashMap<>();

    private AutoServer() {}

    private static final class Td {
        UUID entity;
        long until;
        double bx;
        double by;
        double bz;
        float byaw;
        boolean noReturn;
    }

    // ------------------------------------------------------------------ comanda

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.register(new AutoEvents());
        }
        return Commands.literal("auto").then(Commands.argument("sub", StringArgumentType.word())
            .then(Commands.argument("tx", IntegerArgumentType.integer(0))
                .executes(c -> run(c, ""))
                .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> run(c, StringArgumentType.getString(c, "args"))))));
    }

    private static void reply(MinecraftServer server, int tx, JsonObject o) {
        String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(o.toString().getBytes(StandardCharsets.UTF_8));
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fcauto rep " + tx + " " + b64);
        } catch (RuntimeException ex) {
            LOG.warn("auto reply {}: {}", tx, ex.toString());
        }
    }

    static JsonObject fail(String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", false);
        o.addProperty("msg", msg);
        return o;
    }

    static JsonObject ok() {
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        return o;
    }

    private static int run(CommandContext<CommandSourceStack> c, String args) {
        MinecraftServer server = c.getSource().getServer();
        String sub = StringArgumentType.getString(c, "sub");
        int tx = IntegerArgumentType.getInteger(c, "tx");
        JsonObject out;
        try {
            JsonObject in = new JsonObject();
            if (!args.isEmpty()) in = JsonParser.parseString(new String(Base64.getUrlDecoder().decode(args.trim()), StandardCharsets.UTF_8)).getAsJsonObject();
            out = handle(server, sub, in);
        } catch (Throwable ex) {
            LOG.warn("auto " + sub + " a esuat", ex);
            out = fail("Eroare in mod: " + ex);
        }
        reply(server, tx, out);
        return 1;
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static JsonObject handle(MinecraftServer server, String sub, JsonObject in) {
        switch (sub) {
            case "ping":
                return ok();
            case "catalog":
                return catalog(server);
            case "carlist":
                return carlist(server, in);
            case "deliver":
                return deliver(server, in);
            case "undeliver":
                return undeliver(server, in);
            case "td.spawn":
                return tdSpawn(server, in);
            case "td.end":
                return tdEnd(server, s(in, "player"));
            case "pound":
                return pound(server, in);
            case "cuff.seat":
                return CuffSeat.seat(server, in);
            case "cuff.unseat":
                return CuffSeat.unseat(server, in);
            default:
                return TuneServer.handle(server, sub, in);
        }
    }

    // ------------------------------------------------------------------ catalog real

    private static JsonObject catalog(MinecraftServer server) {
        JsonObject o = ok();
        JsonArray arr = new JsonArray();
        CAPS.clear();
        if (!CarsCompat.loaded()) return fail("Modul de vehicule nu e instalat.");
        ServerLevel level = server.overworld();
        for (Map.Entry<net.minecraft.resources.ResourceKey<EntityType<?>>, EntityType<?>> en : ForgeRegistries.ENTITY_TYPES.getEntries()) {
            ResourceLocation id = en.getKey().location();
            Entity e = null;
            try {
                e = en.getValue().create(level);
                if (e == null || !VehicleApi.isVehicle(e)) continue;
                JsonObject caps = VehicleApi.caps(e, id);
                if ("trailer".equals(s(caps, "family")) || caps.has("error")) continue;
                CAPS.put(id.toString(), caps);
                arr.add(caps);
            } catch (Throwable t) {
                LOG.debug("catalog {}: {}", id, t.toString());
            } finally {
                if (e != null) e.discard();
            }
        }
        o.add("vehicles", arr);
        return o;
    }

    static JsonObject capsOf(String type) {
        return CAPS.get(type);
    }

    // ------------------------------------------------------------------ garaj

    private static JsonObject carlist(MinecraftServer server, JsonObject in) {
        JsonObject o = ok();
        JsonArray arr = new JsonArray();
        try {
            UUID owner = UUID.fromString(s(in, "owner").isEmpty() ? s(in, "player") : s(in, "owner"));
            for (GarageData.Car c : GarageData.get(server).of(owner)) {
                JsonObject j = new JsonObject();
                j.addProperty("id", c.id);
                j.addProperty("vuuid", c.vuuid);
                j.addProperty("plate", c.plate);
                j.addProperty("type", c.type);
                j.addProperty("name", c.name);
                arr.add(j);
            }
        } catch (IllegalArgumentException ex) {
            return fail("UUID invalid.");
        }
        o.add("cars", arr);
        return o;
    }

    private static GarageData.Car byVuuid(MinecraftServer server, String vuuid) {
        if (vuuid.isEmpty()) return null;
        for (GarageData.Car c : GarageData.get(server).all()) if (vuuid.equals(c.vuuid)) return c;
        return null;
    }

    /** Vehiculul trebuie sa aiba motor si roti ca sa mearga: daca configuratia nu le specifica, pune cele mai bune implicite existente in mod. */
    private static void ensureParts(Entity e, JsonObject caps, JsonObject cfg) {
        if (cfg == null || !cfg.has("engine") || cfg.get("engine").getAsString().isEmpty()) {
            for (String tier : new String[] {"iron", "gold", "diamond", "stone", "wood"}) {
                JsonObject d = new JsonObject();
                d.addProperty("engine", tier);
                if (VehicleApi.apply(e, d, caps).isEmpty()) break;
            }
        }
        if (cfg == null || !cfg.has("wheels") || cfg.get("wheels").getAsString().isEmpty()) {
            JsonObject d = new JsonObject();
            d.addProperty("wheels", "standard");
            VehicleApi.apply(e, d, caps);
        }
    }

    private static JsonObject deliver(MinecraftServer server, JsonObject in) {
        UUID owner;
        try {
            owner = UUID.fromString(s(in, "owner"));
        } catch (IllegalArgumentException ex) {
            return fail("Proprietar invalid.");
        }
        String type = s(in, "type");
        String vuuid = s(in, "vuuid");
        if (byVuuid(server, vuuid) != null) return fail("Vehiculul exista deja (duplicat).");
        EntityType<?> t = EntityType.byString(VehicleIds.migrate(type)).orElse(null);
        if (t == null) return fail("Vehicul necunoscut: " + type);
        ServerLevel level = server.overworld();
        Entity e = t.create(level);
        if (e == null || !VehicleApi.isVehicle(e)) return fail("Nu e un vehicul real.");
        JsonObject caps = CAPS.containsKey(type) ? CAPS.get(type) : VehicleApi.caps(e, new ResourceLocation(type));
        JsonObject cfg = in.has("config") && in.get("config").isJsonObject() ? in.getAsJsonObject("config") : new JsonObject();
        List<String> bad = VehicleApi.apply(e, cfg, caps);
        if (!bad.isEmpty()) {
            e.discard();
            return fail("Nu am putut aplica: " + bad.get(0));
        }
        ensureParts(e, caps, cfg);
        float cap = caps.has("energy") ? caps.get("energy").getAsFloat() : 0;
        if (cap > 0) VehicleApi.setEnergy(e, cap * 0.5f);
        CompoundTag nbt = CarsServer.strip(e.saveWithoutId(new CompoundTag()));
        e.discard();
        nbt.putBoolean("HasEngine", true);
        nbt.putBoolean("HasWheels", true);
        GarageData.Car car = GarageData.get(server).add(owner, "", type, s(in, "name"), s(in, "plate"), nbt);
        car.vuuid = vuuid;
        car.homeGarage = in.has("garage") ? in.get("garage").getAsInt() : 0;
        GarageData.get(server).setDirty();
        JsonObject o = ok();
        o.addProperty("car", car.id);
        o.addProperty("vuuid", vuuid);
        return o;
    }

    private static JsonObject undeliver(MinecraftServer server, JsonObject in) {
        GarageData.Car c = byVuuid(server, s(in, "vuuid"));
        if (c == null) return ok();
        if (c.out) return fail("Vehiculul e deja in lume.");
        GarageData.get(server).remove(c.id);
        return ok();
    }

    private static JsonObject pound(MinecraftServer server, JsonObject in) {
        GarageData.Car c = byVuuid(server, s(in, "vuuid"));
        if (c == null) return fail("Masina nu exista.");
        if (c.out && c.entity != null) {
            for (ServerLevel l : server.getAllLevels()) {
                Entity e = l.getEntity(c.entity);
                if (e != null) e.discard();
            }
        }
        c.out = false;
        c.entity = null;
        c.pound = true;
        c.poundReason = s(in, "reason");
        c.poundAt = System.currentTimeMillis();
        GarageData.get(server).setDirty();
        return ok();
    }

    // ------------------------------------------------------------------ test drive

    private static JsonObject tdSpawn(MinecraftServer server, JsonObject in) {
        ServerPlayer p;
        try {
            p = server.getPlayerList().getPlayer(UUID.fromString(s(in, "player")));
        } catch (IllegalArgumentException ex) {
            p = null;
        }
        if (p == null) return fail("Jucatorul nu e online.");
        if (TESTS.containsKey(p.getUUID())) return fail("Ai deja un test drive.");
        EntityType<?> t = EntityType.byString(VehicleIds.migrate(s(in, "type"))).orElse(null);
        if (t == null) return fail("Vehicul necunoscut.");
        ServerLevel level = p.serverLevel();
        Entity e = t.create(level);
        if (e == null || !VehicleApi.isVehicle(e)) return fail("Nu e un vehicul real.");
        JsonObject at = in.getAsJsonObject("at");
        JsonObject back = in.getAsJsonObject("back");
        double x = at.get("x").getAsDouble();
        double y = at.get("y").getAsDouble();
        double z = at.get("z").getAsDouble();
        float yaw = at.has("yaw") ? at.get("yaw").getAsFloat() : 0f;
        JsonObject caps = VehicleApi.caps(e, new ResourceLocation(s(in, "type")));
        JsonObject tcfg = in.has("config") && in.get("config").isJsonObject() ? in.getAsJsonObject("config") : new JsonObject();
        VehicleApi.apply(e, tcfg, caps);
        ensureParts(e, caps, tcfg);
        float cap = caps.has("energy") ? caps.get("energy").getAsFloat() : 0;
        if (cap > 0) VehicleApi.setEnergy(e, cap);
        long until = in.get("until").getAsLong();
        e.getPersistentData().putBoolean(TD_TAG, true);
        e.getPersistentData().putLong(TD_UNTIL, until);
        e.getPersistentData().putUUID("fcTdOwner", p.getUUID());
        // inregistrat INAINTE de addFreshEntity: onJoin anuleaza vehiculele de test care nu sunt urmarite
        Td td = new Td();
        td.entity = e.getUUID();
        td.until = until;
        td.bx = back.get("x").getAsDouble();
        td.by = back.get("y").getAsDouble();
        td.bz = back.get("z").getAsDouble();
        td.byaw = back.has("yaw") ? back.get("yaw").getAsFloat() : 0f;
        td.noReturn = in.has("noreturn") && in.get("noreturn").getAsBoolean();
        TESTS.put(p.getUUID(), td);
        CarSpawn.Result r = CarSpawn.place(level, e, x, y, z, yaw, true);
        if (!r.ok()) {
            TESTS.remove(p.getUUID());
            e.discard();
            LOG.warn("Test drive {}: {}", s(in, "type"), r.reason);
            return fail("Nu am putut scoate vehiculul de test: " + r.reason);
        }
        x = e.getX();
        y = e.getY();
        z = e.getZ();
        p.teleportTo(level, x, y + 0.5, z, yaw, 0f);
        p.startRiding(e, true);
        return ok();
    }

    private static JsonObject tdEnd(MinecraftServer server, String player) {
        UUID u;
        try {
            u = UUID.fromString(player);
        } catch (IllegalArgumentException ex) {
            return ok();
        }
        endTest(server, u);
        return ok();
    }

    private static void endTest(MinecraftServer server, UUID u) {
        Td td = TESTS.remove(u);
        ServerPlayer p = server.getPlayerList().getPlayer(u);
        if (td != null) {
            for (ServerLevel l : server.getAllLevels()) {
                Entity e = l.getEntity(td.entity);
                if (e != null) {
                    e.ejectPassengers();
                    e.discard();
                }
            }
            if (p != null) {
                p.stopRiding();
                if (!td.noReturn) p.teleportTo(p.serverLevel(), td.bx, td.by, td.bz, td.byaw, 0f);
            }
        }
    }

    /** Evenimente: expirare, deconectare si curatenie dupa repornire. */
    public static final class AutoEvents {
        private int tick;

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || TESTS.isEmpty() || ++tick % 20 != 0) return;
            long now = System.currentTimeMillis();
            MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) return;
            for (UUID u : new ArrayList<>(TESTS.keySet())) if (TESTS.get(u).until + 5000 < now) endTest(server, u);
        }

        @SubscribeEvent
        public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
            MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null && TESTS.containsKey(e.getEntity().getUUID())) endTest(server, e.getEntity().getUUID());
        }

        @SubscribeEvent
        public void onJoin(EntityJoinLevelEvent e) {
            if (e.getLevel().isClientSide()) return;
            Entity en = e.getEntity();
            if (!en.getPersistentData().getBoolean(TD_TAG)) return;
            boolean tracked = false;
            for (Td td : TESTS.values()) if (en.getUUID().equals(td.entity)) tracked = true;
            if (!tracked) e.setCanceled(true); // vehicul de test ramas dupa repornire: nu mai apare
        }
    }
}
