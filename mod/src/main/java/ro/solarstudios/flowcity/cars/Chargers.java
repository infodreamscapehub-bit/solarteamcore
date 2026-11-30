package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.content.ModContent;

/**
 * Statiile de incarcare EV (partea de server din mod). Banii, tariful si proprietarul sunt ale pluginului; aici sunt
 * lumea si energia: blocul {@code incarcator_ev}, oferta (ce vehicul e langa), sesiunea de incarcare care adauga energie
 * treptat in vehicul si deconectarea cablului.
 *
 * <p>Fluxul: click dreapta pe incarcator -&gt; {@link #interact} retine o <b>oferta</b> si cere pluginului
 * ({@code fcchg open}) sa deschida terminalul clientului -&gt; jucatorul alege cat vrea sa incarce si cum plateste; pluginul ia
 * banii si cheama {@code fcchgmod start} -&gt; porneste o <b>sesiune</b> care livreaza energie si raporteaza pluginului
 * ({@code fcchg report}) cat s-a livrat; la final pluginul returneaza ce nu s-a livrat. Clientii deseneaza cablul din lista
 * de sesiuni activa pe care o trimite pluginul.
 */
public final class Chargers {
    private Chargers() {}

    /** Cat ramane valabila o oferta deschisa din terminal (ms). */
    private static final long OFFER_MS = 120_000L;
    /** Cat de departe de incarcator cautam un vehicul (blocuri). */
    private static final double SEARCH = 6.0;

    private static final class Offer {
        String key;
        int entity;
        long at;
    }

    private static final class Session {
        UUID player;
        String key;
        BlockPos pos;
        ServerLevel level;
        int entity;
        int tx;
        float bought;
        float delivered;
        float perTick;
        int sinceReport;
    }

    private static final Map<UUID, Offer> offers = new HashMap<>();
    private static final Map<UUID, Session> sessions = new HashMap<>();
    private static final Map<String, UUID> busy = new HashMap<>();

    public static String key(BlockPos p) {
        return p.getX() + ":" + p.getY() + ":" + p.getZ();
    }

    private static BlockPos parse(String key) {
        String[] a = key.split(":");
        if (a.length != 3) return null;
        try {
            return new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Vec3 center(BlockPos p) {
        return new Vec3(p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5);
    }

    /** Vehiculul de incarcat: cel condus de jucator, altfel cel mai apropiat cu rezervor din raza incarcatorului. */
    private static Entity vehicleNear(ServerPlayer p, BlockPos pos) {
        Vec3 c = center(pos);
        Entity root = p.getRootVehicle();
        if (root != p && CarsServer.hasTank(root) && root.position().distanceTo(c) <= SEARCH + 2) return root;
        AABB box = new AABB(c.x - SEARCH, c.y - 3, c.z - SEARCH, c.x + SEARCH, c.y + 4, c.z + SEARCH);
        Entity best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : p.level().getEntities((Entity) null, box)) {
            if (!e.isAlive() || e == p || !CarsServer.hasTank(e)) continue;
            double d = e.distanceToSqr(c);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    /** Distanta de la suportul stecherului pana la caroseria vehiculului. */
    private static double cableDistance(Entity v, BlockPos pos) {
        Vec3 c = center(pos);
        AABB b = v.getBoundingBox();
        return ChargeRules.distanceToBox(c.x, c.y, c.z, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }

    private static double speed(Entity v) {
        Vec3 m = v.getDeltaMovement();
        return Math.sqrt(m.x * m.x + m.z * m.z);
    }

    private static boolean electric(Entity v) {
        net.minecraft.resources.ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(v.getType());
        return id != null && "electric".equals(VehicleParts.family(v.level(), id.toString()));
    }

    private static void plugin(MinecraftServer server, String cmd) {
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd);
        } catch (RuntimeException ex) {
            // pluginul lipseste sau comanda nu a putut fi rulata
        }
    }

    // ------------------------------------------------------------------ interactiune

    /** Click dreapta pe incarcator: retine oferta si cere pluginului sa deschida terminalul. */
    public static void interact(ServerPlayer p, BlockPos pos) {
        String key = key(pos);
        UUID who = busy.get(key);
        if (who != null && !who.equals(p.getUUID())) {
            CarsServer.tell(p, "Incarcatorul este ocupat de alt jucator.");
            return;
        }
        Session mine = sessions.get(p.getUUID());
        boolean active = mine != null && mine.key.equals(key);
        Entity v = active ? p.level().getEntity(mine.entity) : vehicleNear(p, pos);
        int id = -1;
        float cap = 0;
        float cur = 0;
        boolean elec = false;
        String name = "-";
        if (v != null && v.isAlive()) {
            id = v.getId();
            cap = CarsServer.fuelCapacity(v);
            cur = CarsServer.currentFuel(v);
            elec = electric(v);
            name = v.getType().getDescription().getString().replaceAll("[^A-Za-z0-9]+", "_");
            if (!active) {
                Offer o = new Offer();
                o.key = key;
                o.entity = id;
                o.at = System.currentTimeMillis();
                offers.put(p.getUUID(), o);
            }
        } else {
            offers.remove(p.getUUID());
        }
        plugin(p.server, "fcchg open " + p.getGameProfile().getName() + " " + key + " " + id + " " + Math.round(cap) + " " + Math.round(cur)
            + " " + (elec ? 1 : 0) + " " + (active ? 1 : 0) + " " + name);
    }

    // ------------------------------------------------------------------ sesiuni

    /**
     * Porneste incarcarea dupa ce pluginul a incasat banii.
     *
     * @param units unitati platite (1 kWh = 1000)
     * @param unitsPerSecond viteza incarcatorului in unitati pe secund
     * @return null daca a pornit, altfel motivul refuzului
     */
    static String start(ServerPlayer p, String key, int units, int tx, int unitsPerSecond) {
        UUID u = p.getUUID();
        if (units <= 0 || unitsPerSecond <= 0) return "Cerere invalida.";
        if (sessions.containsKey(u)) return "Incarci deja un vehicul.";
        Offer o = offers.get(u);
        if (o == null || !o.key.equals(key) || System.currentTimeMillis() - o.at > OFFER_MS) {
            offers.remove(u);
            return "Oferta a expirat: apropie-te de incarcator si deschide din nou terminalul.";
        }
        UUID who = busy.get(key);
        if (who != null && !who.equals(u)) return "Incarcatorul este ocupat.";
        BlockPos pos = parse(key);
        if (pos == null || !p.level().getBlockState(pos).is(ModContent.CHARGER.get())) return "Incarcatorul nu mai exista.";
        Entity v = p.level().getEntity(o.entity);
        if (v == null || !v.isAlive()) return "Vehiculul nu mai este aici.";
        if (!ChargeRules.canConnect(cableDistance(v, pos), speed(v))) return "Vehiculul e prea departe de incarcator sau se misca.";
        float free = CarsServer.fuelCapacity(v) - CarsServer.currentFuel(v);
        if (free <= 1f) return "Bateria este deja plina.";
        Session s = new Session();
        s.player = u;
        s.key = key;
        s.pos = pos;
        s.level = (ServerLevel) p.level();
        s.entity = o.entity;
        s.tx = tx;
        s.bought = units;
        s.perTick = ChargeRules.unitsPerTick(unitsPerSecond);
        sessions.put(u, s);
        busy.put(key, u);
        offers.remove(u);
        return null;
    }

    private static void report(MinecraftServer server, String playerName, Session s, boolean done) {
        s.sinceReport = 0;
        plugin(server, "fcchg report " + playerName + " " + s.tx + " " + Math.round(s.delivered) + " " + (done ? 1 : 0));
    }

    private static void stop(MinecraftServer server, Session s, String reason) {
        sessions.remove(s.player);
        busy.remove(s.key);
        ServerPlayer p = server.getPlayerList().getPlayer(s.player);
        String name = p != null ? p.getGameProfile().getName() : null;
        if (name == null) {
            com.mojang.authlib.GameProfile gp = server.getProfileCache().get(s.player).orElse(null);
            name = gp != null ? gp.getName() : null;
        }
        if (name != null) report(server, name, s, true);
        if (p != null && reason != null) CarsServer.tell(p, reason);
    }

    /** Oprire manuala (butonul din terminal) - cere pluginul prin {@code fcchgmod stop}. */
    static boolean stopFor(MinecraftServer server, UUID player, String reason) {
        Session s = sessions.get(player);
        if (s == null) return false;
        stop(server, s, reason);
        return true;
    }

    /** La inchiderea serverului raportam cat s-a livrat ca sa se returneze restul. */
    static void shutdown(MinecraftServer server) {
        for (Session s : new ArrayList<>(sessions.values())) stop(server, s, null);
        sessions.clear();
        busy.clear();
        offers.clear();
    }

    static void tick(MinecraftServer server) {
        if (sessions.isEmpty()) return;
        for (Session s : new ArrayList<>(sessions.values())) {
            ServerPlayer p = server.getPlayerList().getPlayer(s.player);
            if (p == null) {
                stop(server, s, null);
                continue;
            }
            if (p.level() != s.level) {
                stop(server, s, "Ai schimbat dimensiunea: incarcarea s-a oprit.");
                continue;
            }
            Entity v = s.level.getEntity(s.entity);
            boolean alive = v != null && v.isAlive();
            boolean blockOk = s.level.getBlockState(s.pos).is(ModContent.CHARGER.get());
            String why = ChargeRules.disconnectReason(alive, blockOk, alive ? cableDistance(v, s.pos) : 0, alive ? speed(v) : 0,
                p.position().distanceTo(center(s.pos)));
            if (why != null) {
                stop(server, s, why);
                continue;
            }
            float free = CarsServer.fuelCapacity(v) - CarsServer.currentFuel(v);
            if (free <= 0.5f) {
                stop(server, s, "Bateria este plina.");
                continue;
            }
            float inc = ChargeRules.increment(s.bought, s.delivered, free, s.perTick);
            if (inc > 0 && !CarsServer.addFuelUnits(v, inc)) {
                stop(server, s, "Incarcatorul nu poate incarca acest vehicul.");
                continue;
            }
            s.delivered += inc;
            s.sinceReport++;
            if (s.delivered >= s.bought - 0.5f) {
                stop(server, s, null);
                continue;
            }
            if (s.sinceReport >= 20) report(server, p.getGameProfile().getName(), s, false);
        }
    }

    // ------------------------------------------------------------------ comenzi (doar pluginul, din consola)

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("fcchgmod").requires(s -> s.hasPermission(2))
            .then(Commands.literal("start").then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("key", StringArgumentType.string())
                    .then(Commands.argument("units", IntegerArgumentType.integer(1, 10_000_000))
                        .then(Commands.argument("tx", IntegerArgumentType.integer(0))
                            .then(Commands.argument("ups", IntegerArgumentType.integer(1, 1_000_000)).executes(c -> {
                                ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                String err = start(p, StringArgumentType.getString(c, "key"), IntegerArgumentType.getInteger(c, "units"),
                                    IntegerArgumentType.getInteger(c, "tx"), IntegerArgumentType.getInteger(c, "ups"));
                                if (err != null) {
                                    CarsServer.tell(p, err);
                                    c.getSource().sendFailure(net.minecraft.network.chat.Component.literal(err));
                                    return 0;
                                }
                                return 1;
                            })))))))
            .then(Commands.literal("stop").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                ServerPlayer p = EntityArgument.getPlayer(c, "player");
                return stopFor(c.getSource().getServer(), p.getUUID(), "Ai oprit incarcarea.") ? 1 : 0;
            })));
    }

    // ------------------------------------------------------------------ evenimente

    /** Numele clasei e unic in pachet: Forge genereaza cate o clasa de handler dupa numele clasei si al metodei. */
    public static final class ChargerEvents {
        @SubscribeEvent
        public void onChargerTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) tick(server);
        }

        @SubscribeEvent
        public void onChargerCommands(RegisterCommandsEvent e) {
            e.getDispatcher().register(command());
        }

        @SubscribeEvent
        public void onChargerStopping(net.minecraftforge.event.server.ServerStoppingEvent e) {
            shutdown(e.getServer());
        }

        @SubscribeEvent
        public void onChargerBreak(BlockEvent.BreakEvent e) {
            if (e.getLevel().isClientSide() || !e.getState().is(ModContent.CHARGER.get())) return;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) return;
            String key = key(e.getPos());
            UUID u = busy.get(key);
            if (u != null) stopFor(server, u, "Incarcatorul a fost distrus: incarcarea s-a oprit.");
            plugin(server, "fcchg removed " + key);
        }
    }

    /** Lista sesiunilor active (pentru diagnostic). */
    static List<String> activeKeys() {
        return new ArrayList<>(busy.keySet());
    }

    static JsonObject debug() {
        JsonObject o = new JsonObject();
        o.addProperty("sessions", sessions.size());
        return o;
    }
}
