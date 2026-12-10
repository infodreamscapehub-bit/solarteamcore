package ro.solarstudios.flowcity.bridge.hype;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.potion.PotionType;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.eadmin.Db;
import ro.solarstudios.flowcity.bridge.hype.HypeDb.PlayerData;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * Hype-lite: HUD (stare), ATM, joburi si sete. Logica de server; clientul doar afiseaza si cere actiuni.
 * Actiuni client -> server: state_req, atm_req, atm_deposit, atm_withdraw, atm_transfer, jobs_req, job_select, job_leave.
 * Server -> client: state, atm, jobs, msg, earn, open, hud_toggle.
 */
public final class HypeModule extends JsonModule implements Listener {
    private static final class JobDef {
        String id;
        String name;
        String desc;
        String summary;
        String category = "Diverse";
        String difficulty = "Usor";
        List<String> tasks = new ArrayList<>();
        boolean hasLoc;
        double lx;
        double ly;
        double lz;
        String locName = "";
        int limitPerMinute;
        Delivery delivery;
        final JobRules rules = new JobRules();
    }

    private static final class Point {
        String name;
        String world;
        double x;
        double y;
        double z;

        double dist(Point o) {
            return Math.sqrt((x - o.x) * (x - o.x) + (z - o.z) * (z - o.z));
        }
    }

    private static final class Delivery {
        final List<Point> pickups = new ArrayList<>();
        final List<Point> drops = new ArrayList<>();
        double radius = 4;
        double basePay = 10;
        double per100m = 4;
        long xp = 6;
        String item = "coletul";
    }

    private static final class Trip {
        final JobDef job;
        final Point from;
        final Point to;
        final long startedAt = System.currentTimeMillis();

        Trip(JobDef job, Point from, Point to) {
            this.job = job;
            this.from = from;
            this.to = to;
        }
    }

    private final Map<UUID, Trip> trips = new HashMap<>();
    private final java.util.Random rnd = new java.util.Random();

    /** Instanta activa, pentru modulele care scriu in istoricul bancar (PayDay, benzinarie). */
    public static HypeModule instance;

    private YamlConfiguration cfg;
    private HypeDb hdb;
    private AtmService atm;
    private PlacedSet placed;
    private final Map<String, JobDef> jobs = new LinkedHashMap<>();
    private final Map<UUID, PlayerData> data = new HashMap<>();
    private final Set<UUID> ready = new HashSet<>();
    private final Map<UUID, Long> lastAction = new HashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();

    @Override
    public String id() {
        return "hype";
    }

    /**
     * Scrie o linie in istoricul de tranzactii al jucatorului (cel aratat la ATM si in aplicatia bancara).
     * Folosit de PayDay (tip PAYDAY) si de benzinarie (FUEL / FUEL_CASH).
     */
    public void logTx(UUID u, String type, double amount, String other) {
        if (hdb == null) return;
        long now = System.currentTimeMillis();
        PlayerData d = data.get(u);
        if (d != null) {
            d.history.add(0, new HypeDb.AtmEntry(type, amount, 0, other, now, plugin.bank().balance(u)));
            while (d.history.size() > 100) d.history.remove(d.history.size() - 1);
        }
        hdb.addTx(u, type, amount, 0, other == null ? "" : other, now, plugin.bank().balance(u));
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        cfg = ModConfig.load(plugin, "hype");
        try {
            Db db = new Db(new File(plugin.getDataFolder(), "hype.db"), plugin.getLogger());
            hdb = new HypeDb(db);
            hdb.init();
        } catch (Exception e) {
            plugin.getLogger().severe("Hype: nu pot porni baza de date: " + e);
            return;
        }
        atm = new AtmService(plugin, hdb, cfg);
        pins = new AtmPins(plugin.getDataFolder());
        atm.loadBlocks();
        atm.setLookup(data::get);
        loadJobs();

        on("state_req", (p, j) -> pushState(p, true));
        on("atm_req", (p, j) -> {
            if (!atm.cardOk(p)) {
                noCard(p);
                return;
            }
            sendAtm(p, null, true);
        });
        // info fara card (ecranul bancii e deschis din /banca): soldurile si cardul, fara operatii
        on("atm_info", (p, j) -> sendAtm(p, null, false));
        on("atm_card", (p, j) -> {
            PlayerData d = dataOf(p);
            if (d == null || throttled(p)) return;
            AtmService.Result r = atm.setCardBlocked(p, d, bool(j, "blocked", false));
            sendAtm(p, r, false);
        });
        on("atm_lookup", (p, j) -> {
            if (throttled(p)) return;
            String q = str(j, "name", "").trim();
            String found = atm.lookupName(q);
            JsonObject o = new JsonObject();
            o.addProperty("q", q);
            o.addProperty("found", found != null && !found.equalsIgnoreCase(p.getName()));
            o.addProperty("name", found == null ? "" : found);
            o.addProperty("self", found != null && found.equalsIgnoreCase(p.getName()));
            send(p, "atm_lookup", o);
        });
        on("pin_state", (p, j) -> sendPin(p, null, true));
        on("pin_lock", (p, j) -> {
            pins.lock(p.getUniqueId());
            sendPin(p, null, true);
        });
        on("pin_verify", (p, j) -> {
            if (throttled(p)) return;
            UUID u = p.getUniqueId();
            if (!pins.has(u)) {
                sendPin(p, null, true);
                return;
            }
            if (pins.lockLeft(u) > 0) {
                sendPin(p, "Prea multe incercari. Asteapta.", false);
                return;
            }
            boolean ok = pins.verify(u, str(j, "pin", ""));
            sendPin(p, ok ? "PIN corect." : (pins.lockLeft(u) > 0 ? "PIN gresit. Cardul e blocat temporar." : "PIN gresit."), ok);
        });
        on("pin_set", (p, j) -> {
            if (throttled(p)) return;
            UUID u = p.getUniqueId();
            if (pins.has(u) && !pins.unlocked(u)) {
                sendPin(p, "Deblocheaza mai intai cu PIN-ul actual.", false);
                return;
            }
            String pin = str(j, "pin", "");
            if (!AtmPinRules.valid(pin)) {
                sendPin(p, "PIN-ul are 4 cifre.", false);
                return;
            }
            if (AtmPinRules.weak(pin)) {
                sendPin(p, "PIN prea simplu (0000, 1234...). Alege altul.", false);
                return;
            }
            pins.set(u, pin);
            sendPin(p, "PIN salvat.", true);
        });
        on("atm_deposit", (p, j) -> atmOp(p, "deposit", j));
        on("atm_withdraw", (p, j) -> atmOp(p, "withdraw", j));
        on("atm_transfer", (p, j) -> atmOp(p, "transfer", j));
        on("jobs_req", (p, j) -> sendJobs(p));
        on("job_select", (p, j) -> selectJob(p, str(j, "id", "")));
        on("job_leave", (p, j) -> leaveJob(p));

        Bukkit.getPluginManager().registerEvents(this, plugin);
        registerCommands();

        // push de stare la 2s, drain de sete la 5s, salvare la 3 minute, curatare blocuri puse la 1 minut
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tickState, 40L, 40L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tickThirst, 100L, 100L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tickDelivery, 20L, 20L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::saveDirty, 3600L, 3600L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> placed.purge(System.currentTimeMillis()), 1200L, 1200L));

        for (Player p : Bukkit.getOnlinePlayers()) loadPlayer(p);
    }

    @Override
    public void disable() {
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        if (hdb != null) {
            for (PlayerData d : data.values()) if (d.loaded) hdb.save(d);
            hdb.raw().close();
        }
        data.clear();
        ready.clear();
    }

    private void loadJobs() {
        jobs.clear();
        long ttl = (long) (cfg.getDouble("jobs.placed-ttl-minutes", 180) * 60_000L);
        placed = new PlacedSet(ttl, cfg.getInt("jobs.placed-max", 60000));
        ConfigurationSection list = cfg.getConfigurationSection("jobs.list");
        if (list == null) return;
        for (String id : list.getKeys(false)) {
            ConfigurationSection s = list.getConfigurationSection(id);
            if (s == null) continue;
            JobDef j = new JobDef();
            j.id = id.toLowerCase(Locale.ROOT);
            j.name = s.getString("name", id);
            j.desc = s.getString("desc", "");
            j.summary = s.getString("summary", "");
            j.limitPerMinute = s.getInt("limit-per-minute", 0);
            j.category = s.getString("category", "Diverse");
            j.difficulty = s.getString("difficulty", "Usor");
            j.tasks = new ArrayList<>(s.getStringList("tasks"));
            ConfigurationSection loc = s.getConfigurationSection("location");
            if (loc != null && loc.contains("x") && loc.contains("z")) {
                j.hasLoc = true;
                j.lx = loc.getDouble("x");
                j.ly = loc.getDouble("y", 64);
                j.lz = loc.getDouble("z");
                j.locName = loc.getString("name", j.name);
            }
            ConfigurationSection ds = s.getConfigurationSection("delivery");
            if (ds != null) {
                Delivery dv = new Delivery();
                dv.radius = ds.getDouble("radius", 4);
                dv.basePay = ds.getDouble("base-pay", 10);
                dv.per100m = ds.getDouble("per-100m", 4);
                dv.xp = ds.getLong("xp", 6);
                dv.item = ds.getString("item", "coletul");
                readPoints(ds.getMapList("pickups"), dv.pickups);
                readPoints(ds.getMapList("drops"), dv.drops);
                j.delivery = dv;
            }
            for (Map<?, ?> m : s.getMapList("rules")) {
                Object ev = m.get("event");
                Object mats = m.get("materials");
                if (ev == null || !(mats instanceof List)) continue;
                List<String> ms = new ArrayList<>();
                for (Object o : (List<?>) mats) ms.add(String.valueOf(o));
                double pay = m.get("pay") instanceof Number ? ((Number) m.get("pay")).doubleValue() : 0;
                long xp = m.get("xp") instanceof Number ? ((Number) m.get("xp")).longValue() : 0;
                boolean mature = Boolean.TRUE.equals(m.get("mature"));
                boolean under = Boolean.TRUE.equals(m.get("underwater"));
                boolean pc = !Boolean.FALSE.equals(m.get("placed-check"));
                j.rules.add(new JobRules.Rule(String.valueOf(ev), ms, pay, xp, mature, under, pc));
            }
            jobs.put(j.id, j);
        }
    }

    private static void readPoints(List<Map<?, ?>> in, List<Point> out) {
        for (Map<?, ?> m : in) {
            Point pt = new Point();
            pt.name = String.valueOf(m.get("name") == null ? "Punct" : m.get("name"));
            pt.world = String.valueOf(m.get("world") == null ? "world" : m.get("world"));
            pt.x = m.get("x") instanceof Number ? ((Number) m.get("x")).doubleValue() : 0;
            pt.y = m.get("y") instanceof Number ? ((Number) m.get("y")).doubleValue() : 64;
            pt.z = m.get("z") instanceof Number ? ((Number) m.get("z")).doubleValue() : 0;
            out.add(pt);
        }
    }

    private static List<Map<String, Object>> writePoints(List<Point> pts) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Point pt : pts) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("name", pt.name);
            m.put("world", pt.world);
            m.put("x", pt.x);
            m.put("y", pt.y);
            m.put("z", pt.z);
            out.add(m);
        }
        return out;
    }

    // ------------------------------------------------------------------ date jucator

    private void loadPlayer(Player p) {
        final UUID u = p.getUniqueId();
        if (data.containsKey(u)) return;
        PlayerData placeholder = new PlayerData(u);
        data.put(u, placeholder);
        hdb.load(u, HypeMath.dayStart(System.currentTimeMillis())).whenComplete((d, err) ->
            Bukkit.getScheduler().runTask(plugin, () -> {
                Player pl = Bukkit.getPlayer(u);
                if (err != null || d == null || pl == null) {
                    data.remove(u);
                    if (err != null) plugin.getLogger().warning("Hype: nu pot incarca " + u + ": " + err);
                    return;
                }
                d.loaded = true;
                data.put(u, d);
                if (ready.contains(u)) pushState(pl, true);
            }));
    }

    private PlayerData dataOf(Player p) {
        PlayerData d = data.get(p.getUniqueId());
        return d != null && d.loaded ? d : null;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        loadPlayer(e.getPlayer());
    }

    @EventHandler
    public void onQuitEvent(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        PlayerData d = data.remove(u);
        if (d != null && d.loaded) hdb.save(d);
        ready.remove(u);
        lastAction.remove(u);
        pins.forget(u);
    }

    @Override
    public void onClientReady(Player p) {
        ready.add(p.getUniqueId());
        if (dataOf(p) != null) pushState(p, true);
    }

    @Override
    public void onQuit(Player p) {
        ready.remove(p.getUniqueId());
    }

    private void saveDirty() {
        for (PlayerData d : data.values()) if (d.loaded && d.dirty) hdb.save(d);
    }

    // ------------------------------------------------------------------ stare / HUD

    /** Factiunea afisata in HUD, din permisiunile existente (politie / SMURD); gol pentru civili si pentru operatori. */
    private static String factionOf(Player p) {
        if (p.isOp()) return "";
        if (p.hasPermission("flowcity.mdt.use") || p.hasPermission("flowcity.mdt.admin")) return "POLITIE";
        if (p.hasPermission("flowcity.ems.officer") || p.hasPermission("flowcity.medical.doctor") || p.hasPermission("flowcity.medical.staff")) return "SMURD";
        return "";
    }

    private String rankOf(Player p) {
        String raw = rankRaw(p);
        return raw == null ? rankFallback(p) : RankText.plain(raw);
    }

    /** Rangul cu coduri de culoare (birdflop, &#RRGGBB, gradient...) din LuckPerms; null daca LuckPerms nu da nimic. */
    private String rankRaw(Player p) {
        if (cfg.getBoolean("hud.luckperms.enabled", true)) {
            String lp = LuckPermsRank.of(p.getUniqueId(), cfg.getString("hud.luckperms.mode", "group"), cfg.getBoolean("hud.luckperms.colors", true));
            if (lp != null) return lp;
        }
        return null;
    }

    private String rankFallback(Player p) {
        for (Map<?, ?> m : cfg.getMapList("hud.ranks")) {
            Object perm = m.get("perm");
            Object name = m.get("name");
            if (perm != null && name != null && p.hasPermission(String.valueOf(perm))) return String.valueOf(name);
        }
        return cfg.getString("hud.default-rank", "Jucator");
    }

    private int levelOf(PlayerData d, String job) {
        Long xp = d.xp.get(job);
        return HypeMath.levelFor(xp == null ? 0 : xp, cfg.getDouble("jobs.xp-base", 100), cfg.getDouble("jobs.xp-growth", 1.35), cfg.getInt("jobs.max-level", 50));
    }

    private JsonObject buildState(Player p, PlayerData d) {
        JsonObject o = new JsonObject();
        UUID u = p.getUniqueId();
        o.addProperty("name", p.getName());
        o.addProperty("cash", plugin.money().balance(u));
        o.addProperty("bank", plugin.bank().balance(u));
        o.addProperty("rank", rankOf(p));
        String rawRank = rankRaw(p);
        if (rawRank != null && cfg.getBoolean("hud.luckperms.colors", true)) o.add("rankSegs", RankText.segments(rawRank));
        if (cfg.getBoolean("hud.luckperms.enabled", true)) {
            boolean colors = cfg.getBoolean("hud.luckperms.colors", true);
            if (cfg.getBoolean("hud.luckperms.show-prefix", false)) {
                String pre = LuckPermsRank.of(u, "prefix", colors);
                if (pre != null) {
                    o.addProperty("prefix", RankText.plain(pre));
                    if (colors) o.add("prefixSegs", RankText.segments(pre));
                }
            }
            if (cfg.getBoolean("hud.luckperms.show-suffix", false)) {
                String suf = LuckPermsRank.of(u, "suffix", colors);
                if (suf != null) {
                    o.addProperty("suffix", RankText.plain(suf));
                    if (colors) o.add("suffixSegs", RankText.segments(suf));
                }
            }
        }
        o.addProperty("nameFormat", cfg.getString("hud.luckperms.name-format", "{prefix}{name}{suffix}"));
        o.addProperty("defaultStyle", Math.max(1, Math.min(3, cfg.getInt("hud.default-style", 1))));
        o.addProperty("id", plugin.ids().idOf(u));
        o.addProperty("faction", factionOf(p));
        o.addProperty("online", Bukkit.getOnlinePlayers().size());
        o.addProperty("playMin", p.getStatistic(Statistic.PLAY_ONE_MINUTE) / 1200);
        JobDef jd = d.job == null || !jobsOn() ? null : jobs.get(d.job);
        o.addProperty("job", jd == null ? "" : jd.name);
        int max = cfg.getInt("jobs.max-level", 50);
        if (!jobsOn()) {
            JsonObject fj = ro.solarstudios.flowcity.bridge.fjobs.FJobsModule.hud(p);
            if (fj != null) {
                o.addProperty("job", fj.get("job").getAsString());
                o.addProperty("level", fj.get("level").getAsInt());
                o.addProperty("xp", fj.get("xp").getAsLong());
                o.addProperty("xpNeed", fj.get("xpNeed").getAsLong());
            }
        }
        if (jd != null) {
            int lvl = levelOf(d, jd.id);
            double base = cfg.getDouble("jobs.xp-base", 100);
            double growth = cfg.getDouble("jobs.xp-growth", 1.35);
            Long xp = d.xp.get(jd.id);
            long total = xp == null ? 0 : xp;
            o.addProperty("level", lvl);
            o.addProperty("xp", HypeMath.xpIntoLevel(total, base, growth, max));
            o.addProperty("xpNeed", lvl >= max ? 0 : HypeMath.xpForLevel(lvl, base, growth));
        }
        boolean thirst = cfg.getBoolean("thirst.enabled", true);
        o.addProperty("thirstOn", thirst);
        o.addProperty("thirst", (int) Math.round(Math.max(0, Math.min(100, d.thirst))));
        return o;
    }

    private void pushState(Player p, boolean force) {
        PlayerData d = dataOf(p);
        if (d == null) return;
        JsonObject s = buildState(p, d);
        String str = s.toString();
        if (!force && str.equals(d.lastState)) return;
        d.lastState = str;
        send(p, "state", s);
    }

    private void tickState() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ready.contains(p.getUniqueId())) pushState(p, false);
        }
    }

    private void msg(Player p, boolean ok, String text) {
        if (plugin.channel().hasMod(p)) {
            JsonObject o = new JsonObject();
            o.addProperty("ok", ok);
            o.addProperty("text", text);
            send(p, "msg", o);
        } else {
            p.sendMessage((ok ? "§a" : "§c") + text);
        }
    }

    /** Fara card: mesaj in chat + notificare pe client + sunet. */
    private void noCard(Player p) {
        String why = atm.cardMsg(p);
        p.sendMessage("\u00a7c" + why);
        if (plugin.channel().hasMod(p)) plugin.channel().toast(p, why, true);
        try {
            p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
        } catch (RuntimeException | LinkageError ignored) {
            // fara sunet
        }
    }

    private AtmPins pins;

    private boolean throttled(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastAction.get(p.getUniqueId());
        if (last != null && now - last < 250) return true;
        lastAction.put(p.getUniqueId(), now);
        return false;
    }

    // ------------------------------------------------------------------ ATM

    private void sendAtm(Player p, AtmService.Result r, boolean open) {
        PlayerData d = dataOf(p);
        if (d == null) return;
        JsonObject o = atm.data(p, d);
        if (r != null) {
            o.addProperty("ok", r.ok);
            o.addProperty("message", r.message);
        }
        o.addProperty("open", open);
        send(p, "atm", o);
    }

    private void sendPin(Player p, String msg, boolean ok) {
        UUID u = p.getUniqueId();
        JsonObject o = new JsonObject();
        o.addProperty("set", pins.has(u));
        o.addProperty("unlocked", pins.unlocked(u));
        o.addProperty("lock", pins.lockLeft(u));
        o.addProperty("tries", pins.triesLeft(u));
        o.addProperty("ok", ok);
        o.addProperty("msg", msg == null ? "" : msg);
        send(p, "atm_pin", o);
    }

    private void atmOp(Player p, String kind, JsonObject j) {
        PlayerData d = dataOf(p);
        if (d == null || throttled(p)) return;
        if (!pins.unlocked(p.getUniqueId())) {
            sendAtm(p, new AtmService.Result(false, "Introdu PIN-ul cardului."), false);
            sendPin(p, null, false);
            return;
        }
        double amount = num(j, "amount", -1);
        AtmService.Result r;
        if ("deposit".equals(kind)) r = atm.deposit(p, d, amount);
        else if ("withdraw".equals(kind)) r = atm.withdraw(p, d, amount);
        else {
            String to = str(j, "to", "").trim();
            Player tp = Bukkit.getPlayerExact(to);
            r = atm.transfer(p, d, to, amount, tp == null ? null : dataOf(tp), str(j, "note", ""));
        }
        d.lastState = "";
        sendAtm(p, r, false);
    }

    /** Varianta text (fara modul pe client): /atm, /atm deposit|withdraw <suma>, /atm transfer <jucator> <suma>. */
    private void atmCommand(Player p, String[] a) {
        PlayerData d = dataOf(p);
        if (d == null) {
            p.sendMessage("§cDatele tale se incarca, mai incearca.");
            return;
        }
        if (a.length == 0) {
            if (plugin.channel().hasMod(p)) {
                if (!atm.canUse(p)) {
                    p.sendMessage("§cTrebuie sa fii langa un ATM.");
                    return;
                }
                if (!atm.cardOk(p)) {
                    noCard(p);
                    return;
                }
                sendAtm(p, null, true);
            } else {
                p.sendMessage("§bCash: §f$" + Fmt.money(plugin.money().balance(p.getUniqueId()))
                    + " §7| §bBanca: §f$" + Fmt.money(plugin.bank().balance(p.getUniqueId())));
                p.sendMessage("§7Folosire: /atm <deposit|withdraw> <suma> | /atm transfer <jucator> <suma>");
            }
            return;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (!pins.unlocked(p.getUniqueId())) {
            p.sendMessage("§cAi PIN pe card. Deblocheaz-o din ecranul ATM.");
            return;
        }
        try {
            AtmService.Result r = null;
            if (("deposit".equals(sub) || "withdraw".equals(sub)) && a.length >= 2) {
                double amt = Double.parseDouble(a[1]);
                r = "deposit".equals(sub) ? atm.deposit(p, d, amt) : atm.withdraw(p, d, amt);
            } else if ("transfer".equals(sub) && a.length >= 3) {
                Player tp = Bukkit.getPlayerExact(a[1]);
                r = atm.transfer(p, d, a[1], Double.parseDouble(a[2]), tp == null ? null : dataOf(tp));
            }
            if (r == null) {
                p.sendMessage("§7Folosire: /atm <deposit|withdraw> <suma> | /atm transfer <jucator> <suma>");
                return;
            }
            d.lastState = "";
            p.sendMessage((r.ok ? "§a" : "§c") + r.message);
        } catch (NumberFormatException ex) {
            p.sendMessage("§cSuma invalida.");
        }
    }

    private final java.util.Map<java.util.UUID, Long> lastItemUse = new java.util.HashMap<>();

    private boolean itemRate(Player p, long ms) {
        long now = System.currentTimeMillis();
        Long last = lastItemUse.get(p.getUniqueId());
        if (last != null && now - last < ms) return false;
        lastItemUse.put(p.getUniqueId(), now);
        return true;
    }

    /** Numele itemului din mod ("flowcitycore:lanterna") sau "". */
    private static String itemKey(org.bukkit.inventory.ItemStack it) {
        if (it == null || it.getType() == org.bukkit.Material.AIR) return "";
        try {
            return it.getType().getKey().toString().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException | LinkageError e) {
            return it.getType().name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Click dreapta cu un item FlowCity in mana: cardul bancar arata contul, lanterna da lumina. */
    @EventHandler(ignoreCancelled = true)
    public void onItemUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        org.bukkit.inventory.ItemStack it = e.getItem();
        if (it == null) return;
        Player p = e.getPlayer();
        if (atm != null && AtmService.isCard(it)) {
            e.setCancelled(true);
            if (!itemRate(p, 800)) return;
            if (!p.hasPermission("flowcity.hype.atm")) {
                p.sendMessage("\u00a7cNu ai acces la serviciile bancare.");
                return;
            }
            java.util.UUID owner = atm.cardOwner(it);
            if (owner == null && atm.bindEnabled()) {
                atm.bindCard(p, it);
                owner = p.getUniqueId();
            }
            if (owner != null && !owner.equals(p.getUniqueId())) {
                p.sendMessage("\u00a7cCardul bancar apartine altui jucator.");
                return;
            }
            p.sendMessage("\u00a7b\u00a7lCARD BANCAR");
            p.sendMessage("\u00a77Titular: \u00a7f" + p.getName());
            p.sendMessage("\u00a77Cont: \u00a7a$" + Fmt.money(plugin.bank().balance(p.getUniqueId()))
                + "  \u00a77Cash: \u00a7f$" + Fmt.money(plugin.money().balance(p.getUniqueId())));
            p.sendMessage("\u00a78Cardul nu are sold propriu: foloseste banii din cont.");
            return;
        }
        if ("flowcitycore:lanterna".equals(itemKey(it))) {
            e.setCancelled(true);
            if (!itemRate(p, 600)) return;
            boolean on = p.hasPotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);
            if (on) {
                p.removePotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION);
                plugin.channel().toast(p, "Lanterna: oprita.", false);
            } else {
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.NIGHT_VISION,
                    cfg.getInt("jobs.lantern-seconds", 240) * 20, 0, true, false, false));
                plugin.channel().toast(p, "Lanterna: aprinsa.", false);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND || e.getClickedBlock() == null) return;
        Player p = e.getPlayer();
        Block b = e.getClickedBlock();
        if (atm != null && atm.isAtmBlock(b.getLocation())) {
            e.setCancelled(true);
            if (!p.hasPermission("flowcity.hype.atm")) {
                p.sendMessage("§cNu ai acces la ATM.");
                return;
            }
            if (atm.cardBlocked(p.getUniqueId())) {
                noCard(p);
                return;
            }
            if (!atm.cardInHand(p)) {
                noCard(p);
                return;
            }
            String why = atm.cardOwnerCheck(p);
            if (why != null) {
                p.sendMessage("\u00a7c" + why);
                return;
            }
            atmCommand(p, new String[0]);
            return;
        }
        // Gunoier: click dreapta cu un obiect pe cazan
        if (jobsOn() && b.getType().name().equals(cfg.getString("jobs.trash-block", "CAULDRON"))) {
            PlayerData d = dataOf(p);
            JobDef jd = d == null || d.job == null ? null : jobs.get(d.job);
            ItemStack it = e.getItem();
            if (jd == null || it == null || it.getType() == Material.AIR || !jd.rules.handles("trash")) return;
            JobRules.Rule r = jd.rules.find("trash", it.getType().name());
            if (r == null) return;
            e.setCancelled(true);
            if (reward(p, d, jd, r)) {
                it.setAmount(it.getAmount() - 1);
                p.getInventory().setItemInMainHand(it.getAmount() <= 0 ? null : it);
            }
        }
    }

    // ------------------------------------------------------------------ joburi

    private boolean creative(Player p) {
        GameMode g = p.getGameMode();
        return g == GameMode.CREATIVE || g == GameMode.SPECTATOR;
    }

    private static boolean underwater(Block b) {
        if (b.getBlockData() instanceof Waterlogged && ((Waterlogged) b.getBlockData()).isWaterlogged()) return true;
        Material up = b.getRelative(BlockFace.UP).getType();
        return up == Material.WATER || up == Material.KELP_PLANT || up == Material.KELP || up == Material.SEAGRASS || up == Material.TALL_SEAGRASS;
    }

    /** Plateste o actiune de job (rata limitata, bonus de nivel). Intoarce true daca s-a platit. */
    private boolean reward(Player p, PlayerData d, JobDef jd, JobRules.Rule r) {
        long now = System.currentTimeMillis();
        RateWindow w = d.rates.get(jd.id);
        if (w == null) {
            w = new RateWindow(jd.limitPerMinute, 60_000L);
            d.rates.put(jd.id, w);
        }
        if (!w.tryAcquire(now)) {
            if (w.firstBlock()) p.sendMessage("§eAi atins limita de castig pe minut pentru acest job. Mai asteapta putin.");
            return false;
        }
        payOut(p, d, jd, r.pay, r.xp);
        return true;
    }

    /** Plateste suma (cu bonus de nivel) si acorda XP; folosit de reguli si de livrari. */
    private void payOut(Player p, PlayerData d, JobDef jd, double rawPay, long rawXp) {
        double base = cfg.getDouble("jobs.xp-base", 100);
        double growth = cfg.getDouble("jobs.xp-growth", 1.35);
        int max = cfg.getInt("jobs.max-level", 50);
        Long old = d.xp.get(jd.id);
        long before = old == null ? 0 : old;
        int lvlBefore = HypeMath.levelFor(before, base, growth, max);
        double pay = HypeMath.payWithBonus(rawPay, lvlBefore, cfg.getDouble("jobs.bonus-per-level", 0.03));
        if (pay > 0) plugin.money().deposit(p.getUniqueId(), pay);
        long after = before + rawXp;
        d.xp.put(jd.id, after);
        Double e = d.earned.get(jd.id);
        d.earned.put(jd.id, HypeMath.round2((e == null ? 0 : e) + pay));
        d.dirty = true;
        d.lastState = "";
        int lvlAfter = HypeMath.levelFor(after, base, growth, max);
        if (lvlAfter > lvlBefore) {
            plugin.notifications().send(p, ro.solarstudios.flowcity.bridge.notify.NotifyModule.Type.JOB, "Nivel nou!", jd.name + " - nivel " + lvlAfter);
        }
        if (plugin.channel().hasMod(p)) {
            JsonObject o = new JsonObject();
            o.addProperty("pay", pay);
            o.addProperty("xp", rawXp);
            send(p, "earn", o);
        } else {
            p.sendMessage("§7+§a$" + Fmt.money(pay) + " §8| §b+" + rawXp + " XP");
        }
    }

    private JobDef activeJob(Player p, PlayerData d, String event) {
        if (d == null || d.job == null || creative(p)) return null;
        JobDef jd = jobs.get(d.job);
        return jd != null && jd.rules.handles(event) ? jd : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (!jobsOn()) return;
        Player p = e.getPlayer();
        PlayerData d = dataOf(p);
        Block b = e.getBlock();
        JobDef jd = activeJob(p, d, "break");
        if (jd == null) return;
        JobRules.Rule r = jd.rules.find("break", b.getType().name());
        if (r == null) return;
        long now = System.currentTimeMillis();
        String key = PlacedSet.key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
        if (r.placedCheck && placed.contains(key, now)) return;
        if (r.mature) {
            if (!(b.getBlockData() instanceof Ageable)) return;
            Ageable a = (Ageable) b.getBlockData();
            if (a.getAge() < a.getMaximumAge()) return;
        }
        if (r.underwater && !underwater(b)) return;
        reward(p, d, jd, r);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (!jobsOn()) return;
        Block b = e.getBlockPlaced();
        long now = System.currentTimeMillis();
        String key = PlacedSet.key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
        boolean already = placed.contains(key, now);
        placed.mark(key, now); // anti-farm: blocurile puse de jucatori nu platesc la spargere
        Player p = e.getPlayer();
        PlayerData d = dataOf(p);
        JobDef jd = activeJob(p, d, "place");
        if (jd == null || already) return;
        JobRules.Rule r = jd.rules.find("place", b.getType().name());
        if (r != null) reward(p, d, jd, r);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (!jobsOn()) return;
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        Player p = e.getPlayer();
        PlayerData d = dataOf(p);
        JobDef jd = activeJob(p, d, "fish");
        Entity c = e.getCaught();
        if (jd == null || !(c instanceof Item)) return;
        JobRules.Rule r = jd.rules.find("fish", ((Item) c).getItemStack().getType().name());
        if (r != null) reward(p, d, jd, r);
    }

    private void sendJobs(Player p) {
        PlayerData d = dataOf(p);
        if (d == null) return;
        double base = cfg.getDouble("jobs.xp-base", 100);
        double growth = cfg.getDouble("jobs.xp-growth", 1.35);
        int max = cfg.getInt("jobs.max-level", 50);
        JsonObject o = new JsonObject();
        o.addProperty("current", d.job == null ? "" : d.job);
        long cdMs = (long) (cfg.getDouble("jobs.change-cooldown-minutes", 60) * 60_000L);
        o.addProperty("cooldownMs", HypeMath.cooldownLeft(d.changedAt, cdMs, System.currentTimeMillis()));
        o.addProperty("bonus", cfg.getDouble("jobs.bonus-per-level", 0.03));
        JsonArray arr = new JsonArray();
        for (JobDef jd : jobs.values()) {
            JsonObject j = new JsonObject();
            Long xp = d.xp.get(jd.id);
            long total = xp == null ? 0 : xp;
            int lvl = HypeMath.levelFor(total, base, growth, max);
            j.addProperty("id", jd.id);
            j.addProperty("name", jd.name);
            j.addProperty("desc", jd.desc);
            j.addProperty("summary", jd.summary);
            j.addProperty("category", jd.category);
            if (jd.delivery != null) j.addProperty("delivery", true);
            j.addProperty("difficulty", jd.difficulty);
            JsonArray ts = new JsonArray();
            for (String t : jd.tasks) ts.add(t);
            j.add("tasks", ts);
            if (jd.hasLoc) {
                j.addProperty("hasLoc", true);
                j.addProperty("lx", jd.lx);
                j.addProperty("lz", jd.lz);
                j.addProperty("locName", jd.locName);
            }
            j.addProperty("level", lvl);
            j.addProperty("xp", HypeMath.xpIntoLevel(total, base, growth, max));
            j.addProperty("xpNeed", lvl >= max ? 0 : HypeMath.xpForLevel(lvl, base, growth));
            Double er = d.earned.get(jd.id);
            j.addProperty("earned", er == null ? 0 : er);
            arr.add(j);
        }
        o.add("jobs", arr);
        send(p, "jobs", o);
    }

    private void selectJob(Player p, String id) {
        PlayerData d = dataOf(p);
        if (d == null || throttled(p)) return;
        JobDef jd = jobs.get(id.toLowerCase(Locale.ROOT));
        if (jd == null) {
            msg(p, false, "Job necunoscut.");
            return;
        }
        if (jd.id.equals(d.job)) {
            msg(p, false, "Ai deja acest job.");
            return;
        }
        long cdMs = (long) (cfg.getDouble("jobs.change-cooldown-minutes", 60) * 60_000L);
        long left = d.job == null ? 0 : HypeMath.cooldownLeft(d.changedAt, cdMs, System.currentTimeMillis());
        if (left > 0) {
            msg(p, false, "Poti schimba jobul peste " + HypeMath.formatLeft(left) + ".");
            sendJobs(p);
            return;
        }
        d.job = jd.id;
        d.changedAt = System.currentTimeMillis();
        d.dirty = true;
        d.lastState = "";
        hdb.save(d);
        msg(p, true, "Acum lucrezi ca " + jd.name + ".");
        sendJobs(p);
    }

    private void leaveJob(Player p) {
        PlayerData d = dataOf(p);
        if (d == null || throttled(p)) return;
        if (d.job == null) {
            msg(p, false, "Nu ai niciun job.");
            return;
        }
        long cdMs = (long) (cfg.getDouble("jobs.change-cooldown-minutes", 60) * 60_000L);
        long left = HypeMath.cooldownLeft(d.changedAt, cdMs, System.currentTimeMillis());
        if (left > 0) {
            msg(p, false, "Poti parasi jobul peste " + HypeMath.formatLeft(left) + ".");
            return;
        }
        d.job = null;
        d.changedAt = System.currentTimeMillis();
        d.dirty = true;
        d.lastState = "";
        hdb.save(d);
        msg(p, true, "Ai parasit jobul.");
        sendJobs(p);
    }

    private void jobCommand(Player p, String[] a) {
        PlayerData d = dataOf(p);
        if (d == null) {
            p.sendMessage("§cDatele tale se incarca, mai incearca.");
            return;
        }
        String sub = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        if (sub.isEmpty() && plugin.channel().hasMod(p)) {
            JsonObject o = new JsonObject();
            o.addProperty("screen", "jobs");
            send(p, "open", o);
            sendJobs(p);
        } else if ("select".equals(sub) || "alege".equals(sub)) {
            if (a.length < 2) p.sendMessage("§7Folosire: /job select <id>");
            else selectJob(p, a[1]);
        } else if ("leave".equals(sub) || "paraseste".equals(sub)) {
            leaveJob(p);
        } else {
            p.sendMessage("§bJoburi disponibile:");
            for (JobDef jd : jobs.values()) {
                p.sendMessage("§8- §f" + jd.id + " §7(" + jd.name + ", nivel " + levelOf(d, jd.id) + ") §8" + jd.summary);
            }
            JobDef cur = d.job == null ? null : jobs.get(d.job);
            p.sendMessage("§7Job curent: §f" + (cur == null ? "niciunul" : cur.name) + " §8| §7/job select <id> | /job leave");
        }
    }

    // ------------------------------------------------------------------ sete

    private void tickThirst() {
        if (!cfg.getBoolean("thirst.enabled", true)) return;
        long now = System.currentTimeMillis();
        double perMin = cfg.getDouble("thirst.drain-per-minute", 4.0);
        double sprint = cfg.getDouble("thirst.sprint-multiplier", 2.5);
        double swim = cfg.getDouble("thirst.swim-multiplier", 1.5);
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData d = dataOf(p);
            if (d == null || p.isDead() || creative(p)) continue;
            double mult = 1.0;
            if (p.isSprinting()) mult = Math.max(mult, sprint);
            if (p.isSwimming()) mult = Math.max(mult, swim);
            // caldura (biomuri calde: desert, savana etc.)
            double heatAt = cfg.getDouble("thirst.heat-temperature", 1.0);
            try {
                if (p.getLocation().getBlock().getTemperature() >= heatAt) mult *= cfg.getDouble("thirst.heat-multiplier", 1.5);
            } catch (RuntimeException ignored) {
                // biom necunoscut
            }
            double before = d.thirst;
            d.thirst = Math.max(0, d.thirst - perMin * mult * 5.0 / 60.0);
            if (Math.round(before) != Math.round(d.thirst)) d.dirty = true;
            double warn = cfg.getDouble("thirst.warn-below", 20);
            if (d.thirst < warn && d.thirst > 0 && now - d.lastThirstWarn > 30_000L) {
                d.lastThirstWarn = now;
                p.sendMessage("§bTi-e sete! §7Bea apa sau mananca fructe (/sete).");
            }
            double slowBelow = cfg.getDouble("thirst.slowness-below", 10);
            if (d.thirst < slowBelow) {
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOW, 120, 0, true, false, true));
            }
            if (d.thirst <= 0) {
                long interval = cfg.getInt("thirst.damage-interval-seconds", 5) * 1000L;
                if (now - d.lastThirstDamage >= interval) {
                    d.lastThirstDamage = now;
                    boolean lethal = cfg.getBoolean("thirst.lethal", false);
                    double minHp = cfg.getDouble("thirst.min-health", 2.0);
                    double dmg = cfg.getDouble("thirst.damage-at-zero", 1.0);
                    if (lethal || p.getHealth() - dmg >= minHp) p.damage(dmg);
                }
            }
        }
    }

    private static boolean isWaterBottle(ItemStack it) {
        if (it.getType() != Material.POTION || !(it.getItemMeta() instanceof PotionMeta)) return false;
        PotionMeta pm = (PotionMeta) it.getItemMeta();
        return pm.getBasePotionData() != null && pm.getBasePotionData().getType() == PotionType.WATER;
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        Player p = e.getPlayer();
        PlayerData d = dataOf(p);
        if (d == null || !cfg.getBoolean("thirst.enabled", true)) return;
        ItemStack it = e.getItem();
        String key = isWaterBottle(it) ? "WATER_BOTTLE" : it.getType().name();
        double add = cfg.getDouble("thirst.items." + key, 0);
        if (add <= 0) return;
        d.thirst = Math.min(100, d.thirst + add);
        d.dirty = true;
        d.lastState = "";
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        PlayerData d = dataOf(e.getPlayer());
        if (d == null) return;
        d.thirst = cfg.getDouble("thirst.respawn-value", 60);
        d.dirty = true;
        d.lastState = "";
    }

    // ------------------------------------------------------------------ comenzi

    private void registerCommands() {
        Commands.permission("flowcity.hype.atm", "Foloseste ATM-ul", PermissionDefault.TRUE);
        Commands.permission("flowcity.hype.job", "Foloseste joburile", PermissionDefault.TRUE);
        Commands.permission("flowcity.hype.admin", "Administrare Hype", PermissionDefault.OP);

        Commands.register(plugin, "atm", "flowcity.hype.atm", (s, c, l, a) -> playerOnly(s, p -> atmCommand(p, a)), null);
        if (jobsOn()) Commands.register(plugin, "job", "flowcity.hype.job", (s, c, l, a) -> playerOnly(s, p -> jobCommand(p, a)),
            (s, c, l, a) -> a.length == 1 ? Commands.filter(java.util.Arrays.asList("select", "leave", "list"), a[0])
                : a.length == 2 && "select".equalsIgnoreCase(a[0]) ? Commands.filter(new ArrayList<>(jobs.keySet()), a[1])
                : new ArrayList<String>(), "joburi");
        Commands.register(plugin, "sete", null, (s, c, l, a) -> playerOnly(s, p -> {
            PlayerData d = dataOf(p);
            if (d == null) return;
            p.sendMessage("§bSete: §f" + Math.round(d.thirst) + "§7/100");
        }), null, "thirst");
        Commands.register(plugin, "hud", null, (s, c, l, a) -> playerOnly(s, p -> {
            if (plugin.channel().hasMod(p)) {
                JsonObject o = new JsonObject();
                if (a.length > 0 && a[0].equalsIgnoreCase("fundal")) o.addProperty("mode", "bg");
                else if (a.length > 0 && a[0].equalsIgnoreCase("craciun")) o.addProperty("mode", "xmas");
                send(p, "hud_toggle", o);
            } else p.sendMessage("§cHUD-ul necesita modul FlowCity instalat pe client.");
        }), (s, c, l, a) -> a.length == 1 ? Commands.filter(java.util.Arrays.asList("fundal", "craciun"), a[0]) : java.util.Collections.<String>emptyList());
        Commands.register(plugin, "hype", "flowcity.hype.admin", (s, c, l, a) -> {
            hypeAdmin(s, a);
            return true;
        }, (s, c, l, a) -> a.length == 1 ? Commands.filter(java.util.Arrays.asList("atm", "jobloc", "delivery", "reload"), a[0])
            : a.length == 2 && "atm".equalsIgnoreCase(a[0]) ? Commands.filter(java.util.Arrays.asList("set", "remove", "list"), a[1])
            : new ArrayList<String>());
    }

    private interface PlayerCmd {
        void run(Player p);
    }

    private boolean playerOnly(CommandSender s, PlayerCmd cmd) {
        if (!(s instanceof Player)) {
            s.sendMessage("Doar jucatorii pot folosi aceasta comanda.");
            return true;
        }
        cmd.run((Player) s);
        return true;
    }

    // ------------------------------------------------------------------ livrari (curier, pizzaiolo, camionist)

    private static boolean near(Player p, Point pt, double radius) {
        if (!p.getWorld().getName().equals(pt.world)) return false;
        double dx = p.getLocation().getX() - pt.x;
        double dz = p.getLocation().getZ() - pt.z;
        double dy = p.getLocation().getY() - pt.y;
        return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= 6;
    }

    /** Motorul vechi de joburi (hype.yml jobs.*) e inlocuit de FJobs; ramane doar daca jobs.enabled: true. */
    private boolean jobsOn() {
        return cfg.getBoolean("jobs.enabled", true);
    }

    private void tickDelivery() {
        if (!jobsOn()) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData d = data.get(p.getUniqueId());
            if (d == null || !d.loaded) continue;
            JobDef jd = d.job == null ? null : jobs.get(d.job);
            Trip t = trips.get(p.getUniqueId());
            if (t != null && (jd == null || jd != t.job)) {
                trips.remove(p.getUniqueId());
                t = null;
            }
            if (jd == null || jd.delivery == null || creative(p)) continue;
            Delivery dv = jd.delivery;
            if (t == null) {
                for (Point from : dv.pickups) {
                    if (!near(p, from, dv.radius)) continue;
                    Point to = pickDrop(dv, from);
                    if (to == null) break;
                    trips.put(p.getUniqueId(), new Trip(jd, from, to));
                    plugin.notifications().send(p, ro.solarstudios.flowcity.bridge.notify.NotifyModule.Type.JOB,
                        "Livrare noua", "Du " + dv.item + " la " + to.name + " (X " + (int) to.x + ", Z " + (int) to.z + ").");
                    break;
                }
            } else if (near(p, t.to, dv.radius)) {
                trips.remove(p.getUniqueId());
                double dist = t.from.dist(t.to);
                long minMs = (long) (dist / 30.0 * 1000);   // sub ~108 km/h: nu platim teleportarile
                if (System.currentTimeMillis() - t.startedAt < minMs) {
                    msg(p, false, "Livrare prea rapida: nu a fost platita.");
                    continue;
                }
                double pay = HypeMath.round2(dv.basePay + dv.per100m * (dist / 100.0));
                payOut(p, d, jd, pay, dv.xp);
                plugin.notifications().send(p, ro.solarstudios.flowcity.bridge.notify.NotifyModule.Type.JOB,
                    "Livrare incheiata", t.to.name + " - " + Math.round(dist) + " m");
            }
        }
    }

    private Point pickDrop(Delivery dv, Point from) {
        List<Point> pool = new ArrayList<>();
        for (Point pt : dv.drops) if (pt.world.equals(from.world) && pt.dist(from) >= 40) pool.add(pt);
        if (pool.isEmpty()) for (Point pt : dv.drops) if (pt.world.equals(from.world)) pool.add(pt);
        return pool.isEmpty() ? null : pool.get(rnd.nextInt(pool.size()));
    }

    /** /hype delivery <job> <pickup|drop> <add [nume]|list|clear> */
    private void deliveryAdmin(CommandSender s, String[] a) {
        if (!(s instanceof Player) || a.length < 4) {
            s.sendMessage("§7/hype delivery <job> <pickup|drop> <add [nume]|list|clear> (din joc)");
            return;
        }
        Player p = (Player) s;
        JobDef jd = jobs.get(a[1].toLowerCase(Locale.ROOT));
        if (jd == null || jd.delivery == null) {
            p.sendMessage("§cJobul nu are livrari configurate (sectiunea delivery din hype.yml).");
            return;
        }
        boolean pickup = a[2].equalsIgnoreCase("pickup");
        List<Point> list = pickup ? jd.delivery.pickups : jd.delivery.drops;
        String sub = a[3].toLowerCase(Locale.ROOT);
        if ("list".equals(sub)) {
            p.sendMessage("§b" + (pickup ? "Puncte de ridicare" : "Puncte de livrare") + ": §f" + list.size());
            for (Point pt : list) p.sendMessage("§7- §f" + pt.name + " §8(" + Math.round(pt.x) + ", " + Math.round(pt.y) + ", " + Math.round(pt.z) + ")");
            return;
        }
        String key = "jobs.list." + jd.id + ".delivery." + (pickup ? "pickups" : "drops");
        if ("clear".equals(sub)) {
            cfg.set(key, new ArrayList<>());
        } else if ("add".equals(sub)) {
            Point pt = new Point();
            pt.name = a.length >= 5 ? String.join(" ", java.util.Arrays.copyOfRange(a, 4, a.length)) : (pickup ? "Depozit" : "Adresa") + " " + (list.size() + 1);
            pt.world = p.getWorld().getName();
            pt.x = Math.round(p.getLocation().getX() * 10) / 10.0;
            pt.y = Math.round(p.getLocation().getY() * 10) / 10.0;
            pt.z = Math.round(p.getLocation().getZ() * 10) / 10.0;
            list.add(pt);
            cfg.set(key, writePoints(list));
        } else {
            p.sendMessage("§cFolosire: add [nume] | list | clear");
            return;
        }
        ModConfig.save(cfg, plugin, "hype");
        loadJobs();
        p.sendMessage("§aSalvat.");
    }

    private void hypeAdmin(CommandSender s, String[] a) {
        if (a.length >= 1 && "reload".equalsIgnoreCase(a[0])) {
            cfg = ModConfig.load(plugin, "hype");
            loadJobs();
            atm.reload(cfg);
            s.sendMessage("§aHype reincarcat.");
            return;
        }
        if (a.length >= 2 && "atm".equalsIgnoreCase(a[0])) {
            String sub = a[1].toLowerCase(Locale.ROOT);
            if ("list".equals(sub)) {
                s.sendMessage("§bATM-uri inregistrate: §f" + atm.atmCount());
                return;
            }
            if (!(s instanceof Player)) {
                s.sendMessage("Doar jucatorii pot folosi aceasta comanda.");
                return;
            }
            Player p = (Player) s;
            Block b = p.getTargetBlockExact(6);
            if (b == null) {
                p.sendMessage("§cPriveste un bloc (max 6 blocuri).");
                return;
            }
            if ("set".equals(sub)) {
                p.sendMessage(atm.setAtmBlock(b.getLocation(), true) ? "§aATM adaugat pe " + b.getType().name().toLowerCase(Locale.ROOT) + "." : "§eBlocul e deja un ATM.");
            } else if ("remove".equals(sub)) {
                p.sendMessage(atm.setAtmBlock(b.getLocation(), false) ? "§aATM sters." : "§eBlocul nu e un ATM.");
            }
            return;
        }
        if (a.length >= 1 && "delivery".equalsIgnoreCase(a[0])) {
            deliveryAdmin(s, a);
            return;
        }
        if (a.length >= 2 && "jobloc".equalsIgnoreCase(a[0])) {
            if (!(s instanceof Player)) {
                s.sendMessage("Doar jucatorii pot folosi aceasta comanda.");
                return;
            }
            Player p = (Player) s;
            String id = a[1].toLowerCase(Locale.ROOT);
            JobDef jd = jobs.get(id);
            if (jd == null) {
                p.sendMessage("§cJob necunoscut. Joburi: " + String.join(", ", jobs.keySet()));
                return;
            }
            String base = "jobs.list." + id + ".location";
            if (a.length >= 3 && "clear".equalsIgnoreCase(a[2])) cfg.set(base, null);
            else {
                cfg.set(base + ".x", Math.round(p.getLocation().getX() * 10) / 10.0);
                cfg.set(base + ".y", Math.round(p.getLocation().getY() * 10) / 10.0);
                cfg.set(base + ".z", Math.round(p.getLocation().getZ() * 10) / 10.0);
                cfg.set(base + ".name", a.length >= 3 ? String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length)) : jd.name);
            }
            ModConfig.save(cfg, plugin, "hype");
            loadJobs();
            p.sendMessage("§aLocatia jobului " + jd.name + " a fost actualizata.");
            return;
        }
        s.sendMessage("§7/hype atm <set|remove|list> | /hype jobloc <job> [nume|clear] | /hype reload");
    }
}
