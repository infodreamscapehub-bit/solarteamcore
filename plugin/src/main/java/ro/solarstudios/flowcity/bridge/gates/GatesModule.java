package ro.solarstudios.flowcity.bridge.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.util.BoundingBox;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.fjobs.act.VehicleLink;
import ro.solarstudios.flowcity.bridge.houses.HousesModule;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.items.ItemKit;
import ro.solarstudios.flowcity.bridge.items.ItemsModule;
import ro.solarstudios.flowcity.bridge.items.Serials;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;

/**
 * Portile si telecomenzile FlowCity (server). AUTORITATEA e aici: registrul {@link GateRegistry} (proprietar, asocieri, program, defectiuni,
 * istoric, jurnal de audit) e salvat in gates-data.json. Modul client primeste doar ce are de desenat (pozitie, tip, progres animatie) si
 * nu poate comanda nimic: telecomenzile, cardurile, interfonul si vehiculele trec prin verificari de serial/permisiune/distanta pe server.
 *
 * <p>Modul (blocurile "poarta_bloc"/"poarta_panou", animatia) e comandat prin comanda de consola {@code fcgatemod set|zones}; modul raporteaza
 * vehiculele prin {@code fcgate veh} (doar consola). Detalii in GATES.md.
 */
public final class GatesModule extends JsonModule implements Listener {
    public static volatile GatesModule instance;

    public static final String MAT_BLOC = "FLOWCITYCORE_POARTA_BLOC";
    public static final String MAT_PANOU = "FLOWCITYCORE_POARTA_PANOU";

    /** Un apel la interfon: poarta, cine suna, cand. */
    static final class Call {
        int gate;
        UUID caller;
        String callerName;
        long at;
    }

    /** Un vehicul respins la poarta (proprietarul il poate autoriza dintr-un click). */
    static final class SeenVeh {
        int carId;
        String plate;
        String owner;
        long at;
    }

    public GateRegistry reg = new GateRegistry();
    public YamlConfiguration cfg;
    private File file;
    private final Random rnd = new Random();
    private final RateLimiter useLimit = new RateLimiter(4, 3000);
    private final RateLimiter guiLimit = new RateLimiter(8, 3000);
    private final Map<Integer, Boolean> pushed = new HashMap<Integer, Boolean>();
    private final Map<Integer, GateGeometry> geoCache = new HashMap<Integer, GateGeometry>();
    private final Map<Integer, Call> calls = new LinkedHashMap<Integer, Call>();
    private final Map<Integer, List<SeenVeh>> seen = new HashMap<Integer, List<SeenVeh>>();
    private final Map<String, Long> sensorAt = new HashMap<String, Long>();
    private final Map<UUID, Long> intercomAt = new HashMap<UUID, Long>();
    private int callSeq;
    private long lastSave;
    private long lastRandomFault;
    private long lastHouseSync;
    private long lastClientSync;
    public GatesUi ui;

    @Override
    public String id() {
        return "gates";
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        cfg = ModConfig.load(plugin, "gates");
        file = new File(plugin.getDataFolder(), "gates-data.json");
        try {
            reg = GateRegistry.load(file);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().severe("Porti: nu pot citi gates-data.json (" + e + "). Fisierul e pastrat ca gates-data.json.broken; pornesc gol.");
            File bad = new File(plugin.getDataFolder(), "gates-data.json.broken");
            if (file.isFile() && !file.renameTo(bad)) plugin.getLogger().warning("Porti: nu pot redenumi fisierul stricat.");
            reg = new GateRegistry();
        }
        reg.maxGatesPerRemote = Math.max(1, cfg.getInt("remotes.max-gates", 8));
        for (String n : new String[] {"flowcity.gates.use", "flowcity.gates.manage", "flowcity.gates.build", "flowcity.gates.repair", "flowcity.gates.emergency",
            "flowcity.gates.universal", "flowcity.gates.universal.any", "flowcity.gates.admin"}) {
            Commands.permission(n, "Porti FlowCity: " + n, n.equals("flowcity.gates.use") || n.equals("flowcity.gates.manage") ? PermissionDefault.TRUE : PermissionDefault.OP);
        }
        ui = new GatesUi(this);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Commands.register(plugin, "fcgate", null, (s, c, l, a) -> command(s, a), (s, c, l, a) -> new ArrayList<String>(), "poarta", "porti");
        on("sync", (p, j) -> syncTo(p));
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 5L);
        // dupa ce lumile sunt incarcate: aliniaza blocurile din mod cu starea din registru
        Bukkit.getScheduler().runTaskLater(plugin, this::resyncAllBlocks, 120L);
        plugin.getLogger().info("Porti: " + reg.all().size() + " porti incarcate.");
    }

    @Override
    public void disable() {
        save(true);
        instance = null;
    }

    /** Apelat din ItemsModule inainte de actions.enable(): handler-ele de iteme ale portilor. */
    public static void registerItems(FlowCityItemActions fx) {
        for (RemoteKind k : RemoteKind.values()) fx.register(new GateItems.Remote(k));
        fx.register(new GateItems.BuilderTool());
        fx.register(new GatesUi.Handler());
    }

    ro.solarstudios.flowcity.bridge.FlowCityBridge pl() {
        return plugin;
    }

    FlowCityItemActions fx() {
        ItemsModule im = ItemsModule.instance;
        return im == null ? null : im.actions();
    }

    long now() {
        return System.currentTimeMillis();
    }

    public Gate.TimingOverride timing() {
        return (t, opening, def) -> cfg.getLong("timing." + t.id + (opening ? ".open-ms" : ".close-ms"), def);
    }

    void save(boolean force) {
        if (!force && !reg.dirty()) return;
        try {
            reg.save(file);
            lastSave = now();
        } catch (IOException e) {
            plugin.getLogger().warning("Porti: nu pot salva: " + e);
        }
    }

    // ------------------------------------------------------------------ roluri / permisiuni (verificate pe server la fiecare actiune)

    public boolean staff(Player p) {
        if (p == null) return false;
        if (p.isOp() || p.hasPermission("flowcity.gates.admin")) return true;
        try {
            return ro.solarstudios.flowcity.bridge.eadmin.FAdminLevel.canSee(p, ro.solarstudios.flowcity.bridge.eadmin.FAdminLevel.Cap.GATES);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    public boolean electrician(Player p) {
        if (p.hasPermission("flowcity.gates.repair")) return true;
        return "electrician".equalsIgnoreCase(FJobsModule.shiftJob(p));
    }

    /** Proprietarul portii sau titularul proprietatii (casa) in care se afla poarta. */
    public boolean manages(Player p, Gate g) {
        if (p == null || g == null) return false;
        if (staff(p)) return true;
        if (reg.isOwner(g, p.getUniqueId().toString())) return true;
        if (!g.house.isEmpty() && HousesModule.instance != null) {
            Location l = loc(g);
            return l != null && p.getUniqueId().equals(HousesModule.instance.holderAt(l));
        }
        return false;
    }

    // ------------------------------------------------------------------ geometrie / lume

    World world(Gate g) {
        return Bukkit.getWorld(g.world);
    }

    Location loc(Gate g) {
        World w = world(g);
        if (w == null || g.blocks.isEmpty()) return null;
        int[] c = g.center();
        return new Location(w, c[0] + 0.5, c[1] + 0.5, c[2] + 0.5);
    }

    GateGeometry geo(Gate g) {
        GateGeometry q = geoCache.get(g.id);
        if (q == null) {
            q = GateGeometry.of(g.blocks);
            if (q != null) geoCache.put(g.id, q);
        }
        return q;
    }

    static String dimOf(World w) {
        switch (w.getEnvironment()) {
            case NETHER:
                return "minecraft:the_nether";
            case THE_END:
                return "minecraft:the_end";
            default:
                return "minecraft:overworld";
        }
    }

    /** Poarta (daca exista) careia ii apartine blocul: corp sau panou. */
    Gate gateAt(Block b, boolean panelOnly) {
        for (Gate g : reg.all()) {
            if (!g.world.equals(b.getWorld().getName())) continue;
            for (int[] c : g.panels) if (c[0] == b.getX() && c[1] == b.getY() && c[2] == b.getZ()) return g;
            if (panelOnly) continue;
            for (int[] c : g.blocks) if (c[0] == b.getX() && c[1] == b.getY() && c[2] == b.getZ()) return g;
        }
        return null;
    }

    /** Poarta cea mai apropiata (in {@code max} blocuri) la care jucatorul are rol de administrator. */
    Gate nearestManaged(Player p, double max) {
        Gate best = null;
        double bd = max;
        Location pl = p.getLocation();
        for (Gate g : reg.all()) {
            if (!g.world.equals(pl.getWorld().getName()) || !manages(p, g)) continue;
            GateGeometry q = geo(g);
            if (q == null) continue;
            double d = q.distanceTo(pl.getX(), pl.getY(), pl.getZ());
            if (d <= bd) {
                bd = d;
                best = g;
            }
        }
        return best;
    }

    double distance(Player p, Gate g) {
        GateGeometry q = geo(g);
        if (q == null || !g.world.equals(p.getWorld().getName())) return Double.MAX_VALUE;
        Location l = p.getLocation();
        return q.distanceTo(l.getX(), l.getY(), l.getZ());
    }

    /** Ceva (jucator, entitate vie, vehicul) in calea portii: nu se inchide peste ea. */
    boolean occupied(Gate g) {
        World w = world(g);
        GateGeometry q = geo(g);
        if (w == null || q == null) return false;
        double padX = q.axis == 'X' ? 0.3 : 1.2;
        double padZ = q.axis == 'Z' ? 0.3 : 1.2;
        BoundingBox bb = new BoundingBox(q.x0 - padX, q.y0, q.z0 - padZ, q.x1 + 1 + padX, q.y1 + 1.6, q.z1 + 1 + padZ);
        for (Entity e : w.getNearbyEntities(bb)) {
            if (e instanceof Player) {
                if (((Player) e).getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
                return true;
            }
            if (e instanceof org.bukkit.entity.ArmorStand) continue;
            if (e instanceof LivingEntity || VehicleLink.isVehicleMod(e)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ comanda catre poarta

    static String denyText(Gate.Deny d) {
        switch (d) {
            case FAULT:
                return "Poarta este defectă.";
            case LOCKED:
                return "Poarta este blocată de proprietar.";
            case SCHEDULE:
                return "Acces în afara programului portii.";
            case EMERGENCY:
                return "Poarta e în mod de urgență (manual).";
            case BUSY:
                return "Poarta se mișcă încă.";
            default:
                return "Acces refuzat.";
        }
    }

    /**
     * Comanda unei porti (deschide/inchide). Verifica starea, obstacolele si programul si porneste animatia. Intoarce null la succes,
     * altfel motivul refuzului.
     */
    String operate(Gate g, Gate.Via via, boolean ownerOrStaff, String who, Boolean wantOpen) {
        LocalDateTime t = LocalDateTime.now();
        Gate.Deny d = g.check(via, ownerOrStaff, t.getDayOfWeek().getValue() - 1, t.getHour() * 60 + t.getMinute());
        if (d != Gate.Deny.NONE) return denyText(d);
        long now = now();
        Gate.Motion m;
        if (wantOpen == null) m = g.toggle(now);
        else m = wantOpen ? g.open(now) : g.close(now);
        if (m == null) return wantOpen == null ? "Poarta se mișcă." : (wantOpen ? "Poarta e deja deschisă." : "Poarta e deja închisă.");
        if (m == Gate.Motion.CLOSING && via != Gate.Via.ADMIN && occupied(g)) {
            g.force(Gate.Motion.OPEN, now);
            return "Ceva se află în calea porții.";
        }
        started(g, m, via, who);
        return null;
    }

    private void started(Gate g, Gate.Motion m, Gate.Via via, String who) {
        long now = now();
        g.log(now, who, (m == Gate.Motion.OPENING ? "Deschide" : "Închide") + " (" + viaText(via) + ")");
        reg.audit(now, who, m == Gate.Motion.OPENING ? "OPEN" : "CLOSE", g.id, viaText(via));
        soundStart(g, m);
        broadcast(g);
    }

    static String viaText(Gate.Via v) {
        switch (v) {
            case REMOTE:
                return "telecomandă";
            case CARD:
                return "card de acces";
            case VEHICLE:
                return "vehicul";
            case INSIDE:
                return "din interior";
            case INTERCOM:
                return "interfon";
            case OWNER_GUI:
                return "panou proprietar";
            case ADMIN:
                return "admin";
            case ELECTRICIAN:
                return "electrician";
            default:
                return "manual";
        }
    }

    private void soundStart(Gate g, Gate.Motion m) {
        Location l = loc(g);
        if (l == null) return;
        String s;
        float pitch = m == Gate.Motion.OPENING ? 0.8f : 0.7f;
        switch (g.type) {
            case BARIERA:
                s = "minecraft:block.piston.extend";
                pitch = 1.5f;
                break;
            case INDUSTRIALA:
                s = "minecraft:block.piston.extend";
                pitch = 0.5f;
                break;
            case SECURIZATA:
                s = "minecraft:block.iron_door.open";
                pitch = 0.6f;
                break;
            case FACTIUNE:
                s = "minecraft:block.piston.contract";
                pitch = 0.6f;
                break;
            case BATANTA:
            case CASA:
                s = "minecraft:block.iron_trapdoor.open";
                pitch = 0.7f;
                break;
            default:
                s = "minecraft:block.piston.contract";
                break;
        }
        l.getWorld().playSound(l, s, 1.4f, pitch);
        l.getWorld().playSound(l, "minecraft:block.note_block.bit", 0.6f, m == Gate.Motion.OPENING ? 1.6f : 1.2f);
    }

    private void soundEnd(Gate g, boolean opened) {
        Location l = loc(g);
        if (l == null) return;
        l.getWorld().playSound(l, opened ? "minecraft:block.iron_door.open" : "minecraft:block.iron_door.close", 1.2f, 0.55f);
        l.getWorld().playSound(l, "minecraft:block.note_block.pling", 0.7f, opened ? 1.9f : 1.0f);
    }

    // ------------------------------------------------------------------ ceas

    private void tick() {
        long now = now();
        Gate.TimingOverride t = timing();
        boolean changed = false;
        for (Gate g : reg.all()) {
            boolean due = g.motion == Gate.Motion.OPEN && g.autoCloseSec > 0 && now - g.since >= g.autoCloseSec * 1000L;
            Gate.Tick r = g.tick(now, t, due && occupied(g));
            switch (r) {
                case OPENED:
                    soundEnd(g, true);
                    broadcast(g);
                    changed = true;
                    break;
                case CLOSED:
                    soundEnd(g, false);
                    broadcast(g);
                    changed = true;
                    break;
                case AUTOCLOSE:
                    g.log(now, "sistem", "Închidere automată");
                    soundStart(g, Gate.Motion.CLOSING);
                    broadcast(g);
                    changed = true;
                    break;
                default:
                    break;
            }
            pushCollision(g, now, t);
        }
        if (changed) reg.audit(now, "sistem", "TICK", 0, "");
        if (now - lastSave > 20_000L) save(false);
        if (now - lastClientSync > 15_000L) {
            lastClientSync = now;
            for (Player p : Bukkit.getOnlinePlayers()) syncTo(p);
            useLimit.purge(now);
            guiLimit.purge(now);
            calls.values().removeIf(c -> now - c.at > 90_000L);
        }
        long every = Math.max(1, cfg.getLong("faults.check-minutes", 10)) * 60_000L;
        if (cfg.getBoolean("faults.random.enabled", true) && now - lastRandomFault > every) {
            lastRandomFault = now;
            for (GateRegistry.Ticket tk : reg.randomFaults(rnd, cfg.getDouble("faults.random.chance", 0.015), now, t)) onFault(tk);
        }
        if (now - lastHouseSync > 60_000L) {
            lastHouseSync = now;
            syncHouseOwners();
        }
    }

    /** Colizinea din mod urmareste animatia: se deschide la jumatatea deschiderii si se reface cand poarta e aproape inchisa. */
    private void pushCollision(Gate g, long now, Gate.TimingOverride t) {
        float p = g.progress(now, t);
        boolean open;
        switch (g.motion) {
            case OPEN:
                open = true;
                break;
            case OPENING:
                open = p >= 0.5f;
                break;
            case CLOSING:
                open = p > 0.3f;
                break;
            default:
                open = false;
        }
        Boolean prev = pushed.get(g.id);
        if (prev != null && prev == open) return;
        pushed.put(g.id, open);
        modSet(g, open);
    }

    void modSet(Gate g, boolean open) {
        World w = world(g);
        if (w == null || g.blocks.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (int[] c : g.blocks) {
            if (sb.length() > 0) sb.append(';');
            sb.append(c[0]).append(',').append(c[1]).append(',').append(c[2]);
        }
        console("fcgatemod set " + dimOf(w) + " " + (open ? 1 : 0) + " " + b64(sb.toString()));
    }

    private void resyncAllBlocks() {
        for (Gate g : reg.all()) {
            boolean open = g.motion == Gate.Motion.OPEN || g.motion == Gate.Motion.OPENING;
            pushed.put(g.id, open);
            modSet(g, open);
        }
        pushZones();
    }

    /** Zonele de detectie a vehiculelor (modul le scaneaza si raporteaza prin "fcgate veh"). */
    void pushZones() {
        JsonArray a = new JsonArray();
        int pad = Math.max(2, cfg.getInt("vehicles.sensor-radius", 5));
        for (Gate g : reg.all()) {
            GateGeometry q = geo(g);
            World w = world(g);
            if (q == null || w == null) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", g.id);
            o.addProperty("dim", dimOf(w));
            o.addProperty("x0", q.x0 - pad);
            o.addProperty("y0", q.y0 - 1);
            o.addProperty("z0", q.z0 - pad);
            o.addProperty("x1", q.x1 + pad);
            o.addProperty("y1", q.y1 + 2);
            o.addProperty("z1", q.z1 + pad);
            a.add(o);
        }
        console("fcgatemod zones " + b64(a.toString()));
    }

    private static boolean console(String cmd) {
        try {
            return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    static String unb64(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }

    @EventHandler
    public void onChunk(ChunkLoadEvent e) {
        final int cx = e.getChunk().getX();
        final int cz = e.getChunk().getZ();
        final String wn = e.getWorld().getName();
        for (final Gate g : reg.all()) {
            if (!g.world.equals(wn) || g.blocks.isEmpty()) continue;
            int[] c = g.blocks.get(0);
            if ((c[0] >> 4) != cx || (c[2] >> 4) != cz) continue;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Boolean open = pushed.get(g.id);
                if (open != null) modSet(g, open);
            }, 10L);
        }
    }

    // ------------------------------------------------------------------ client

    JsonObject json(Gate g, long now) {
        World w = world(g);
        GateGeometry q = geo(g);
        JsonObject o = new JsonObject();
        o.addProperty("id", g.id);
        o.addProperty("name", g.name);
        o.addProperty("type", g.type.id);
        o.addProperty("dim", w == null ? "minecraft:overworld" : dimOf(w));
        if (q != null) {
            o.addProperty("x0", q.x0);
            o.addProperty("y0", q.y0);
            o.addProperty("z0", q.z0);
            o.addProperty("x1", q.x1);
            o.addProperty("y1", q.y1);
            o.addProperty("z1", q.z1);
            o.addProperty("axis", String.valueOf(q.axis));
        }
        o.addProperty("ix", g.ix);
        o.addProperty("iz", g.iz);
        Gate.TimingOverride t = timing();
        o.addProperty("p0", g.progress(now, t));
        int dir = g.motion == Gate.Motion.OPENING ? 1 : (g.motion == Gate.Motion.CLOSING ? -1 : 0);
        o.addProperty("dir", dir);
        o.addProperty("ms", g.durationMs(g.motion == Gate.Motion.CLOSING ? Gate.Motion.CLOSING : Gate.Motion.OPENING, t));
        o.addProperty("state", g.display().name());
        o.addProperty("color", g.faction.isEmpty() ? 0 : (g.faction.hashCode() & 0xFFFFFF));
        JsonArray pa = new JsonArray();
        for (int[] c : g.panels) {
            JsonArray x = new JsonArray();
            x.add(c[0]);
            x.add(c[1]);
            x.add(c[2]);
            pa.add(x);
        }
        o.add("panels", pa);
        return o;
    }

    /** Lista completa a portilor din apropierea jucatorului (clientul isi inlocuieste lista). */
    void syncTo(Player p) {
        if (p == null || !p.isOnline() || !plugin.channel().hasMod(p)) return;
        long now = now();
        double r = Math.max(32, cfg.getDouble("client.sync-radius", 160));
        JsonArray a = new JsonArray();
        Location pl = p.getLocation();
        int count = 0;
        for (Gate g : reg.all()) {
            if (!g.world.equals(pl.getWorld().getName())) continue;
            GateGeometry q = geo(g);
            if (q == null || q.distanceTo(pl.getX(), pl.getY(), pl.getZ()) > r) continue;
            a.add(json(g, now));
            if (++count >= 48) break;
        }
        JsonObject o = new JsonObject();
        o.add("gates", a);
        send(p, "gates", o);
    }

    @Override
    public void onClientReady(Player p) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> syncTo(p), 20L);
    }

    /** O poarta s-a schimbat: toti jucatorii din apropiere primesc starea noua. */
    void broadcast(Gate g) {
        long now = now();
        JsonObject o = new JsonObject();
        o.add("gate", json(g, now));
        double r = Math.max(32, cfg.getDouble("client.sync-radius", 160));
        World w = world(g);
        GateGeometry q = geo(g);
        if (w == null || q == null) return;
        for (Player p : w.getPlayers()) {
            Location l = p.getLocation();
            if (q.distanceTo(l.getX(), l.getY(), l.getZ()) <= r) send(p, "gate", o);
        }
    }

    // ------------------------------------------------------------------ defectiuni

    void onFault(GateRegistry.Ticket tk) {
        Gate g = reg.gate(tk.gate);
        if (g == null) return;
        long now = now();
        broadcast(g);
        Location l = loc(g);
        if (l != null) l.getWorld().playSound(l, "minecraft:block.anvil.land", 0.8f, 0.6f);
        NotifyModule nm = plugin.notifications();
        if (!g.owner.isEmpty()) {
            try {
                nm.send(UUID.fromString(g.owner), NotifyModule.Type.WARN, "Poartă defectă", g.name + ": " + tk.fault.label + ". Cheamă un electrician.");
            } catch (IllegalArgumentException ignored) {
                // proprietar invalid
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if ("electrician".equalsIgnoreCase(FJobsModule.shiftJob(p))) nm.send(p, NotifyModule.Type.JOB, "Intervenție poartă", g.name + ": " + tk.fault.label + " (tichet #" + tk.id + ")");
        }
        reg.audit(now, "sistem", "NOTIFY", g.id, tk.fault.name());
    }

    // ------------------------------------------------------------------ proprietate (casa)

    /** Titularul casei in care e poarta s-a schimbat (vanzare, chirie pierduta): accesele vechi se revoca, poarta trece la noul titular. */
    private void syncHouseOwners() {
        HousesModule hm = HousesModule.instance;
        if (hm == null) return;
        long now = now();
        for (Gate g : reg.all()) {
            if (g.house.isEmpty()) continue;
            Location l = loc(g);
            if (l == null) continue;
            UUID h = hm.holderAt(l);
            if (h == null || h.toString().equals(g.owner)) continue;
            org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(h);
            reg.transferOwner(g.id, h.toString(), op.getName() == null ? h.toString().substring(0, 8) : op.getName(), "sistem (proprietate)", true, null, now);
            broadcast(g);
        }
    }

    // ------------------------------------------------------------------ telecomenzi si carduri

    /** Inregistreaza lazy telecomanda emisa de server (primul contact): proprietarul = destinatarul din registrul de seriale. */
    RemoteRec remoteFor(String serial, RemoteKind kind, Player holder) {
        RemoteRec r = reg.remote(serial);
        if (r != null) return r;
        FlowCityItemActions fx = fx();
        Serials.Entry e = fx == null ? null : fx.serials.get(serial);
        String owner = e == null || "-".equals(e.owner) ? holder.getUniqueId().toString() : e.owner;
        String name = holder.getName();
        if (!owner.equals(holder.getUniqueId().toString())) {
            try {
                org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(UUID.fromString(owner));
                if (op.getName() != null) name = op.getName();
            } catch (IllegalArgumentException ignored) {
                // pastram numele detinatorului
            }
        }
        return reg.registerRemote(serial, kind, owner, name, now());
    }

    private void feedback(Player p, RemoteKind k, boolean ok, String msg, int battery) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("kind", k.name());
        o.addProperty("msg", msg);
        o.addProperty("battery", battery);
        send(p, "remote", o);
        p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, new net.md_5.bungee.api.chat.TextComponent((ok ? "§a" : "§c") + msg));
        p.getWorld().playSound(p.getLocation(), "minecraft:block.note_block.pling", 0.7f, ok ? 1.8f : 0.6f);
    }

    /** Click dreapta cu telecomanda in mana. Totul se decide pe server: serialul (validat de framework), asocierea, raza, baterie, program. */
    void useRemote(Player p, RemoteKind kind, String serial) {
        long now = now();
        if (!useLimit.tryAcquire(p.getUniqueId() + ":use", now)) {
            feedback(p, kind, false, "Prea multe apăsări. Așteaptă puțin.", -1);
            return;
        }
        if (kind.staffOnly && !p.hasPermission("flowcity.gates.universal") && !staff(p)) {
            feedback(p, kind, false, "Telecomandă rezervată personalului autorizat.", -1);
            return;
        }
        RemoteRec r = remoteFor(serial, kind, p);
        if (r.revoked) {
            feedback(p, kind, false, "Telecomandă revocată.", 0);
            return;
        }
        if (r.battery <= 0) {
            feedback(p, kind, false, "Telecomandă descărcată. Reîncarc-o (Shift+click dreapta).", 0);
            return;
        }
        double range = cfg.getDouble("remotes.range." + kind.name().toLowerCase(Locale.ROOT), kind.range);
        boolean any = kind == RemoteKind.UNIVERSALA && p.hasPermission("flowcity.gates.universal.any");
        List<Gate> candidates = new ArrayList<Gate>();
        if (any) {
            for (Gate g : reg.all()) if (distance(p, g) <= Math.min(range, 25)) candidates.add(g);
        } else {
            for (Gate g : reg.gatesOf(serial)) if (reg.linked(serial, g.id) && distance(p, g) <= range) candidates.add(g);
        }
        p.swingMainHand();
        if (candidates.isEmpty()) {
            feedback(p, kind, false, "Nicio poartă asociată în rază (" + (int) range + " m).", r.battery);
            return;
        }
        reg.drain(serial, Math.max(0, cfg.getInt("remotes.battery-drain", 2)), now);
        int ok = 0;
        String firstDeny = null;
        for (Gate g : candidates) {
            boolean ownerOrStaff = any || reg.isOwner(g, p.getUniqueId().toString());
            String deny = operate(g, Gate.Via.REMOTE, ownerOrStaff, p.getName(), null);
            if (deny == null) ok++;
            else if (firstDeny == null) firstDeny = g.name + ": " + deny;
        }
        int bat = reg.remote(serial).battery;
        if (ok > 0) feedback(p, kind, true, ok == 1 ? "Poarta se mișcă..." : ok + " porți se mișcă...", bat);
        else feedback(p, kind, false, firstDeny == null ? "Acces refuzat." : firstDeny, bat);
        if (bat > 0 && bat <= 15 && ok > 0) p.sendMessage("§eBateria telecomenzii e aproape descărcată (" + bat + "%).");
        FlowCityItemActions fx = fx();
        if (fx != null) fx.log(p, kind.item, ok > 0 ? "OPEN" : "DENIED", null, null, candidates.size() + " porți în rază, " + ok + " comandate");
    }

    // ------------------------------------------------------------------ panou (card + interfon) si bloc de poarta

    @EventHandler(priority = EventPriority.LOW)
    public void onBlockClick(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        Block b = e.getClickedBlock();
        String mat = b.getType().name();
        boolean panel = MAT_PANOU.equals(mat);
        if (!panel && !MAT_BLOC.equals(mat)) return;
        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        String handId = hand == null ? null : ItemKit.idOf(hand);
        // unealta de constructie are propria logica (inregistrare/asociere panou)
        if ("panou_poarta".equals(handId)) return;
        e.setCancelled(true);
        Gate g = gateAt(b, false);
        if (g == null) {
            p.sendMessage("§eAcest bloc nu aparține nicio poartă înregistrată. Folosește „Panou poartă”.");
            return;
        }
        if (!useLimit.tryAcquire(p.getUniqueId() + ":panel", now())) return;
        if (!panel) {
            if (manages(p, g) && p.isSneaking()) ui.openGate(p, g.id);
            return;
        }
        if (p.isSneaking() && manages(p, g)) {
            ui.openGate(p, g.id);
            return;
        }
        if (RemoteKind.CARD.item.equals(handId)) {
            cardUse(p, hand, g);
            return;
        }
        Location pl = p.getLocation();
        if (g.insideOpen && g.onInsideSide(pl.getX(), pl.getZ())) {
            String deny = operate(g, Gate.Via.INSIDE, true, p.getName(), Boolean.TRUE);
            if (deny != null && g.motion == Gate.Motion.OPEN) deny = operate(g, Gate.Via.INSIDE, true, p.getName(), Boolean.FALSE);
            p.sendMessage(deny == null ? "§aPoarta se mișcă." : "§c" + deny);
            return;
        }
        intercom(p, g);
    }

    private void cardUse(Player p, ItemStack hand, Gate g) {
        FlowCityItemActions fx = fx();
        String serial = ItemKit.serialOf(hand);
        if (fx == null || serial == null) return;
        Serials.Check chk = fx.serials.validate(serial, RemoteKind.CARD.item);
        if (chk != Serials.Check.OK) {
            feedback(p, RemoteKind.CARD, false, chk == Serials.Check.REVOKED ? "Card revocat." : "Card necunoscut (neemis de server).", -1);
            fx.log(p, RemoteKind.CARD.item, chk == Serials.Check.REVOKED ? "REVOKED_USE" : "FORGED_USE", null, null, "serial " + serial);
            return;
        }
        RemoteRec r = remoteFor(serial, RemoteKind.CARD, p);
        if (!reg.linked(serial, g.id)) {
            g.log(now(), p.getName(), "Card refuzat (neasociat)");
            feedback(p, RemoteKind.CARD, false, "Card fără acces la această poartă.", -1);
            return;
        }
        String deny = operate(g, Gate.Via.CARD, reg.isOwner(g, p.getUniqueId().toString()), p.getName(), null);
        r.lastUse = now();
        r.uses++;
        feedback(p, RemoteKind.CARD, deny == null, deny == null ? "Acces permis." : deny, -1);
        fx.log(p, RemoteKind.CARD.item, deny == null ? "OPEN" : "DENIED", null, null, "poarta " + g.id);
    }

    private void intercom(Player p, Gate g) {
        long now = now();
        Long last = intercomAt.get(p.getUniqueId());
        long cd = cfg.getLong("intercom.cooldown-seconds", 20) * 1000L;
        if (last != null && now - last < cd) {
            p.sendMessage("§eAi sunat deja. Așteaptă " + ((cd - (now - last) + 999) / 1000) + " s.");
            return;
        }
        intercomAt.put(p.getUniqueId(), now);
        UUID ownerId = null;
        try {
            if (!g.owner.isEmpty()) ownerId = UUID.fromString(g.owner);
        } catch (IllegalArgumentException ignored) {
            // proprietar invalid
        }
        Player owner = ownerId == null ? null : Bukkit.getPlayer(ownerId);
        g.log(now, p.getName(), "Sună la interfon");
        p.getWorld().playSound(p.getLocation(), "minecraft:block.note_block.chime", 1f, 1.2f);
        if (owner == null) {
            p.sendMessage("§eInterfon: proprietarul nu e conectat. Poarta nu a fost deschisă.");
            if (ownerId != null) plugin.notifications().send(ownerId, NotifyModule.Type.INFO, "Interfon " + g.name, p.getName() + " a sunat la poartă.");
            return;
        }
        Call c = new Call();
        c.gate = g.id;
        c.caller = p.getUniqueId();
        c.callerName = p.getName();
        c.at = now;
        int id = ++callSeq;
        calls.put(id, c);
        p.sendMessage("§aAi sunat la interfon. Aștepți răspunsul proprietarului...");
        plugin.notifications().send(owner, NotifyModule.Type.INFO, "Interfon " + g.name, p.getName() + " sună la poartă.");
        ui.openCall(owner, id, g, p.getName());
    }

    Call call(int id) {
        Call c = calls.get(id);
        if (c == null || now() - c.at > 90_000L) {
            calls.remove(id);
            return null;
        }
        return c;
    }

    void endCall(int id) {
        calls.remove(id);
    }

    // ------------------------------------------------------------------ vehicule (raportate de mod, doar consola)

    /** {@code fcgate veh <poarta> <idMasina> <b64 plate|owner|faction|x|z>}: decide dupa ID-ul permanent al masinii, NU dupa UUID-ul entitatii. */
    private void vehicle(String gateS, String carS, String payload) {
        int gid;
        int carId;
        String[] f;
        try {
            gid = Integer.parseInt(gateS);
            carId = Integer.parseInt(carS);
            f = unb64(payload).split("\\|", -1);
        } catch (RuntimeException e) {
            return;
        }
        Gate g = reg.gate(gid);
        if (g == null || f.length < 5) return;
        long now = now();
        String key = gid + ":" + carId;
        Long lastSeen = sensorAt.get(key);
        long gap = cfg.getLong("vehicles.cooldown-seconds", 6) * 1000L;
        if (lastSeen != null && now - lastSeen < gap) return;
        sensorAt.put(key, now);
        if (sensorAt.size() > 2000) sensorAt.values().removeIf(t -> now - t > 60_000L);
        String plate = f[0];
        String owner = f[1].isEmpty() || "-".equals(f[1]) ? "" : f[1];
        String faction = f[2].isEmpty() || "-".equals(f[2]) ? "" : f[2];
        double x;
        double z;
        try {
            x = Double.parseDouble(f[3]);
            z = Double.parseDouble(f[4]);
        } catch (NumberFormatException e) {
            return;
        }
        boolean insideLeaving = cfg.getBoolean("vehicles.inside-opens", true) && g.insideOpen && g.onInsideSide(x, z);
        boolean allowed = g.vehicleAllowed(carId, plate, owner, faction);
        if (!allowed && !insideLeaving) {
            List<SeenVeh> l = seen.computeIfAbsent(gid, k -> new ArrayList<SeenVeh>());
            l.removeIf(s -> s.carId == carId);
            SeenVeh sv = new SeenVeh();
            sv.carId = carId;
            sv.plate = plate;
            sv.owner = owner;
            sv.at = now;
            l.add(sv);
            while (l.size() > 6) l.remove(0);
            g.log(now, plate.isEmpty() ? "vehicul #" + carId : plate, "Vehicul neautorizat respins");
            return;
        }
        if (g.motion != Gate.Motion.CLOSED) return;
        String deny = operate(g, insideLeaving && !allowed ? Gate.Via.INSIDE : Gate.Via.VEHICLE, false, plate.isEmpty() ? "vehicul #" + carId : plate, Boolean.TRUE);
        if (deny != null) g.log(now, plate, "Vehicul autorizat, dar poarta refuză: " + deny);
    }

    List<SeenVeh> seenVehicles(int gateId) {
        List<SeenVeh> l = seen.get(gateId);
        return l == null ? new ArrayList<SeenVeh>() : l;
    }

    // ------------------------------------------------------------------ creare / inregistrare

    /** Inregistreaza poarta din blocurile date. Intoarce poarta sau (prin {@code err[0]}) motivul esecului. */
    Gate register(Player p, GateType type, List<int[]> blocks, int ix, int iz, String[] err) {
        GateGeometry q = GateGeometry.of(blocks);
        if (q == null) {
            err[0] = "Nicio celulă de poartă.";
            return null;
        }
        String prob = q.problem(type);
        if (prob != null) {
            err[0] = prob;
            return null;
        }
        World w = p.getWorld();
        Location center = new Location(w, (q.x0 + q.x1 + 1) / 2.0, q.y0 + 0.5, (q.z0 + q.z1 + 1) / 2.0);
        String house = "";
        String owner = p.getUniqueId().toString();
        String ownerName = p.getName();
        HousesModule hm = HousesModule.instance;
        boolean staff = staff(p);
        if (hm != null) {
            String prop = hm.propertyAt(center);
            if (prop != null) {
                UUID holder = hm.holderAt(center);
                if (!staff && !hm.memberAt(p.getUniqueId(), center)) {
                    err[0] = "Poarta e pe o proprietate care nu e a ta.";
                    return null;
                }
                house = prop;
                if (holder != null) {
                    owner = holder.toString();
                    org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(holder);
                    ownerName = op.getName() == null ? ownerName : op.getName();
                }
            } else if (!staff && cfg.getBoolean("build.require-property", false)) {
                err[0] = "Poarta trebuie construită pe o proprietate (casă) a ta.";
                return null;
            }
        }
        if (!staff && reg.ownedBy(owner).size() >= cfg.getInt("limits.gates-per-player", 6)) {
            err[0] = "Ai atins limita de porți (" + cfg.getInt("limits.gates-per-player", 6) + ").";
            return null;
        }
        for (Gate o : reg.all()) {
            if (!o.world.equals(w.getName())) continue;
            for (int[] a : o.blocks) for (int[] b : blocks) if (a[0] == b[0] && a[1] == b[1] && a[2] == b[2]) {
                err[0] = "Blocurile aparțin deja porții #" + o.id + ".";
                return null;
            }
        }
        Gate g = reg.create(type.label + " #" + (reg.all().size() + 1), type, owner, ownerName, now());
        g.world = w.getName();
        g.blocks.addAll(blocks);
        g.house = house;
        g.ix = Integer.signum(ix);
        g.iz = Integer.signum(iz);
        geoCache.remove(g.id);
        pushed.put(g.id, false);
        modSet(g, false);
        pushZones();
        broadcast(g);
        save(true);
        return g;
    }

    /** Sterge poarta; blocurile ei din lume NU se sterg (doar inregistrarea). */
    boolean deleteGate(Gate g, String who) {
        boolean open = g.motion != Gate.Motion.CLOSED;
        if (open) {
            // lasam blocurile "deschise" ar bloca definitiv trecerea invers: le inchidem ca sa fie din nou solide
            modSet(g, false);
        }
        int id = g.id;
        boolean ok = reg.delete(id, who, now());
        geoCache.remove(id);
        pushed.remove(id);
        pushZones();
        for (Player p : Bukkit.getOnlinePlayers()) syncTo(p);
        save(true);
        return ok;
    }

    // ------------------------------------------------------------------ comanda /fcgate

    private boolean command(CommandSender s, String[] a) {
        if (!(s instanceof Player)) {
            // doar consola: raport de vehicul din mod
            if (a.length >= 4 && "veh".equalsIgnoreCase(a[0])) {
                vehicle(a[1], a[2], a[3]);
                return true;
            }
            s.sendMessage("§7Porti: " + reg.all().size() + ", telecomenzi: " + countRemotes() + ", tichete deschise: " + reg.openTickets().size());
            return true;
        }
        Player p = (Player) s;
        if (!guiLimit.tryAcquire(p.getUniqueId() + ":cmd", now())) return true;
        if (a.length >= 1 && "admin".equalsIgnoreCase(a[0])) {
            if (!staff(p)) {
                p.sendMessage("§cNu ai permisiunea.");
                return true;
            }
            ui.openAdmin(p);
            return true;
        }
        if (a.length >= 1 && ("tichete".equalsIgnoreCase(a[0]) || "repara".equalsIgnoreCase(a[0]))) {
            if (!electrician(p) && !staff(p)) {
                p.sendMessage("§cDoar electricienii în tură pot vedea intervențiile.");
                return true;
            }
            ui.openTickets(p);
            return true;
        }
        ui.openList(p);
        return true;
    }

    private int countRemotes() {
        int n = 0;
        for (Gate g : reg.all()) n += reg.remotesOf(g.id).size();
        return n;
    }

    // ------------------------------------------------------------------ RateLimit pentru GUI

    boolean guiOk(Player p) {
        return guiLimit.tryAcquire(p.getUniqueId() + ":gui", now());
    }
}
