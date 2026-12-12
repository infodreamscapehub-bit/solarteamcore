package ro.solarstudios.flowcity.bridge.fjobs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Waterlogged;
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
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.FlowCityBridge;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.fjobs.act.BuilderActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.BusActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.Challenges;
import ro.solarstudios.flowcity.bridge.fjobs.act.CourierActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.ElectricianActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.FJobsApi;
import ro.solarstudios.flowcity.bridge.fjobs.act.FarmerActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.FisherActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.GarbageActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.JobActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.LumberjackActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.MechanicActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.MinerActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.DairyActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.PostmanActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.TaxiActivity;
import ro.solarstudios.flowcity.bridge.fjobs.act.WindowsActivity;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.hype.HypeMath;
import ro.solarstudios.flowcity.bridge.hype.JobRules;
import ro.solarstudios.flowcity.bridge.hype.PlacedSet;
import ro.solarstudios.flowcity.bridge.hype.RateWindow;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;

/**
 * FlowCity Jobs (FJobs): Job Center, joburi cu tura, XP si niveluri, plati si progres. TOT e validat pe server:
 * clientul trimite doar intentii (hire, quit, start, end, req) si, pentru admini, modificari de configurare.
 *
 * Canal "fjobs". Client -> server: req, close, hire, quit, start, end, adm_set, adm_point, adm_reload.
 * Server -> client: open, data, prof, msg, earn.
 *
 * Activitati (campul "activity" din fjobs.yml):
 *  - rules: evenimente Bukkit (break / place / fish / trash) cu plata + XP per material (miner, padurar, pescar, fermier, gunoier, constructor);
 *  - delivery: ridici de la un punct si livrezi la altul (curier, livrator, postas, camionagiu, muncitor portuar, manipulant marfa);
 *  - route: treci prin checkpoint-uri in ordine (sofer autobuz, electrician, spalator geamuri, pompier, salvamar, salubritate);
 *  - external: lucrul se face in alt sistem (taxi, mecanic, politie, EMS); FJobs tine doar evidenta angajarii;
 *  - none: fara logica inca -> status "in pregatire", jobul nu se poate lua.
 * Joburile cu delivery/route sunt "READY" doar cand adminul a setat punctele (din GUI, stand in joc).
 */
public final class FJobsModule extends JsonModule implements Listener, FJobsApi {
    private static final class Trip {
        final String job;
        final FJobDef.Point from;
        final FJobDef.Point to;
        final long startedAt = System.currentTimeMillis();

        Trip(String job, FJobDef.Point from, FJobDef.Point to) {
            this.job = job;
            this.from = from;
            this.to = to;
        }
    }

    private static final class RouteRun {
        final String job;
        int next;
        long lastAt;
        int shownFor = -1;

        RouteRun(String job) {
            this.job = job;
            this.lastAt = System.currentTimeMillis();
        }
    }

    /** Instanta activa (si pentru modulele care au nevoie de nivelul profesional, ex. PayDay). */
    public static volatile FJobsModule instance;

    public static final String PERM_USE = "flowcity.fjobs.use";
    public static final String PERM_ADMIN = "flowcity.fjobs.admin";
    public static final String PERM_PREMIUM = "flowcity.fjobs.premium";

    private YamlConfiguration cfg;
    private YamlConfiguration over;
    private File overFile;
    private FJobsData store;
    private PlacedSet placed;
    private final Map<String, FJobDef> jobs = new LinkedHashMap<>();
    private final Map<UUID, Trip> trips = new HashMap<>();
    private final Map<UUID, RouteRun> routes = new HashMap<>();
    private final Map<UUID, Map<String, RateWindow>> rates = new HashMap<>();
    private final Map<UUID, Long> lastAction = new HashMap<>();
    private final Map<UUID, Long> lastOp = new HashMap<>();
    private final Map<UUID, Long> warnedLevel = new HashMap<>();
    private final Set<UUID> viewers = new HashSet<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private final java.util.Random rnd = new java.util.Random();
    private final Map<String, JobActivity> acts = new LinkedHashMap<>();
    private FJobsGear gear;
    private final Set<UUID> panelViewers = new HashSet<>();
    private Challenges challenges;
    private long lastActErr;

    @Override
    public String id() {
        return "fjobs";
    }

    /** Definitia unui job dupa id (pentru integrari: ex. portile platesc electricianul la reparatie). */
    public FJobDef jobDef(String id) {
        return id == null ? null : jobs.get(id.toLowerCase(Locale.ROOT));
    }

    /** Jucatorul e in tura acum? Folosit de battlepass pentru misiunile pe ore lucrate. */
    public static boolean inShift(Player p) {
        FJobsModule m = instance;
        if (m == null || m.store == null) return false;
        FJobsData.Profile pr = m.store.peek(p.getUniqueId());
        return pr != null && pr.inShift();
    }

    /** Jobul FJobs in care e jucatorul chiar acum (doar cat timp e in tura), sau "" daca nu lucreaza. Folosit de framework-ul de iteme. */
    public static String shiftJob(Player p) {
        FJobsModule m = instance;
        if (m == null || m.store == null) return "";
        FJobsData.Profile pr = m.store.peek(p.getUniqueId());
        return pr != null && pr.inShift() ? pr.job : "";
    }

    /** Id-ul jobului curent al jucatorului ("" daca nu are job); folosit de kituri. */
    public String currentJobId(Player p) {
        FJobsData.Profile pr = store == null ? null : store.peek(p.getUniqueId());
        return pr == null || pr.job == null ? "" : pr.job;
    }

    /** Nivelul profesional la jobul curent (0 daca nu are job). */
    public int currentJobLevel(Player p) {
        FJobsData.Profile pr = store == null ? null : store.peek(p.getUniqueId());
        if (pr == null || pr.job == null || pr.job.isEmpty()) return 0;
        return jobLevel(pr, pr.job);
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        Commands.permission(PERM_USE, "Foloseste FlowCity Jobs", PermissionDefault.TRUE);
        Commands.permission(PERM_ADMIN, "Administreaza FlowCity Jobs din interfata", PermissionDefault.OP);
        Commands.permission(PERM_PREMIUM, "Acces la joburile premium", PermissionDefault.FALSE);

        cfg = ModConfig.load(plugin, "fjobs");
        overFile = new File(plugin.getDataFolder(), "fjobs-admin.yml");
        challenges = new Challenges(this);
        for (JobActivity a : new JobActivity[] {new ElectricianActivity(this), new WindowsActivity(this), new GarbageActivity(this), new CourierActivity(this),
            new TaxiActivity(this), new BusActivity(this), new MechanicActivity(this), new FisherActivity(this), new FarmerActivity(this), new MinerActivity(this),
            new LumberjackActivity(this), new BuilderActivity(this), new PostmanActivity(this), new DairyActivity(this)}) {
            acts.put(a.kind(), a);
        }
        loadAll();
        store = new FJobsData(new File(plugin.getDataFolder(), "fjobs-data.yml"), plugin.getLogger(), cfg.getInt("settings.history-max", 40));
        store.load();

        on("req", (p, j) -> sendData(p, true));
        on("close", (p, j) -> viewers.remove(p.getUniqueId()));
        on("hire", (p, j) -> hire(p, str(j, "id", "")));
        on("quit", (p, j) -> quit(p));
        on("start", (p, j) -> startShift(p));
        on("end", (p, j) -> endShift(p, "Tura incheiata."));
        on("pause", (p, j) -> pauseShift(p, true));
        on("resume", (p, j) -> pauseShift(p, false));
        on("top", (p, j) -> sendTop(p, str(j, "by", "earned")));
        on("shop", (p, j) -> sendShop(p));
        on("shop_buy", this::shopBuy);
        on("panel", (p, j) -> openPanel(p));
        on("panel_close", (p, j) -> panelViewers.remove(p.getUniqueId()));
        on("panel_act", this::panelAct);
        on("opt", this::panelOpt);
        on("job_op", this::jobOp);
        on("mg_answer", (p, j) -> challenges.answer(p, j));
        on("mg_cancel", (p, j) -> challenges.cancel(p));
        on("adm_set", this::admSet);
        on("adm_point", this::admPoint);
        on("adm_reload", (p, j) -> {
            if (!isAdmin(p)) return;
            loadAll();
            msg(p, true, "Joburile au fost reincarcate din fjobs.yml.");
            pushToViewers();
        });

        gear = new FJobsGear(this);
        Bukkit.getPluginManager().registerEvents(gear, plugin);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        registerCommands();
        registerPapi();

        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> store.save(false, plugin), 3600L, 3600L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> placed.purge(System.currentTimeMillis()), 1200L, 1200L));
        plugin.getLogger().info("FJobs: " + jobs.size() + " joburi (" + countReady() + " functionale, restul extern sau in pregatire).");
    }

    @Override
    public void disable() {
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        if (store != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                FJobsData.Profile pr = store.peek(p.getUniqueId());
                if (pr != null && pr.inShift()) closeShift(p, pr, false, "Tura incheiata (oprire server).");
            }
            store.save(true, null);
        }
        for (JobActivity a : acts.values()) {
            try {
                a.shutdown();
            } catch (RuntimeException ignored) {
                // oprire: nu blocam dezactivarea
            }
        }
        acts.clear();
        panelViewers.clear();
        jobs.clear();
        trips.clear();
        routes.clear();
        viewers.clear();
        instance = null;
    }

    private int countReady() {
        int n = 0;
        for (FJobDef j : jobs.values()) if (j.status() == FJobDef.Status.READY) n++;
        return n;
    }

    private void loadAll() {
        cfg = ModConfig.load(plugin, "fjobs");
        over = overFile.exists() ? YamlConfiguration.loadConfiguration(overFile) : new YamlConfiguration();
        long ttl = (long) (cfg.getDouble("settings.placed-ttl-minutes", 180) * 60_000L);
        placed = new PlacedSet(ttl, cfg.getInt("settings.placed-max", 60000));
        jobs.clear();
        if (gear != null) gear.invalidate();
        ConfigurationSection list = cfg.getConfigurationSection("jobs");
        if (list == null) return;
        for (String id : list.getKeys(false)) {
            ConfigurationSection s = list.getConfigurationSection(id);
            if (s == null) continue;
            FJobDef j = FJobDef.parse(id, s);
            applyOverrides(j);
            // inlocuite de joburile EGK din FlowCityCore (meniul /jobs): raman in config, dar nu se mai pot lua
            if (REPLACED_BY_EGK.contains(id)) j.active = false;
            jobs.put(j.id, j);
            recheck(j);
        }
    }

    private static final java.util.Set<String> REPLACED_BY_EGK = new java.util.HashSet<String>(java.util.Arrays.asList("miner", "lumberjack", "fisher",
        "farmer", "garbage", "electrician", "courier", "food_delivery", "trucker"));

    /** Recalculeaza daca activitatea proprie a jobului are tot ce-i trebuie (puncte setate). */
    private void recheck(FJobDef j) {
        if (!j.custom()) return;
        JobActivity a = acts.get(j.kind);
        j.customMissing = a == null ? "tip de activitate necunoscut: " + j.kind : a.missing(j);
    }

    private void applyOverrides(FJobDef j) {
        ConfigurationSection o = over.getConfigurationSection("jobs." + j.id);
        if (o == null) return;
        if (o.contains("active")) j.active = o.getBoolean("active");
        if (o.contains("premium")) j.premium = o.getBoolean("premium");
        if (o.contains("est-pay")) j.estPay = clamp(o.getDouble("est-pay"), 0, 100000);
        if (o.contains("est-minutes")) j.estMinutes = (int) clamp(o.getInt("est-minutes"), 1, 600);
        if (o.contains("min-level")) j.minLevel = (int) clamp(o.getInt("min-level"), 0, 100);
        if (o.contains("req-xp")) j.reqXp = (long) clamp(o.getLong("req-xp"), 0, 10_000_000);
        if (o.contains("max-employees")) j.maxEmployees = (int) clamp(o.getInt("max-employees"), 0, 500);
        if (o.contains("pay-multiplier")) j.payMultiplier = clamp(o.getDouble("pay-multiplier"), 0, 10);
        if (o.contains("pickups")) {
            ensureDelivery(j);
            j.delivery.pickups.clear();
            FJobDef.readPoints(o.getMapList("pickups"), j.delivery.pickups);
        }
        if (o.contains("drops")) {
            ensureDelivery(j);
            j.delivery.drops.clear();
            FJobDef.readPoints(o.getMapList("drops"), j.delivery.drops);
        }
        ConfigurationSection os = o.getConfigurationSection("stations");
        if (os != null) {
            for (String k : os.getKeys(false)) {
                List<FJobDef.Point> l = new ArrayList<>();
                FJobDef.readPoints(os.getMapList(k), l);
                j.stations.put(k, l);
            }
        }
        ConfigurationSection oc = o.getConfigurationSection("conf");
        if (oc != null && j.conf != null) {
            for (String k : oc.getKeys(true)) {
                if (!oc.isConfigurationSection(k)) j.conf.set(k, oc.get(k));
            }
        }
        if (o.contains("route")) {
            ensureRoute(j);
            j.route.points.clear();
            FJobDef.readPoints(o.getMapList("route"), j.route.points);
        }
    }

    private static void ensureDelivery(FJobDef j) {
        if (j.delivery == null) j.delivery = new FJobDef.Delivery();
    }

    private static void ensureRoute(FJobDef j) {
        if (j.route == null) j.route = new FJobDef.Route();
    }

    private static double clamp(double v, double lo, double hi) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    private void saveOver() {
        try {
            over.save(overFile);
        } catch (Exception e) {
            plugin.getLogger().warning("FJobs: nu pot salva fjobs-admin.yml: " + e);
        }
    }

    // ------------------------------------------------------------------ setari / progres

    private double xpBase() {
        return cfg.getDouble("settings.xp-base", 100);
    }

    private double xpGrowth() {
        return cfg.getDouble("settings.xp-growth", 1.35);
    }

    private int maxLevel() {
        return cfg.getInt("settings.max-level", 50);
    }

    private double bonusPerLevel() {
        return cfg.getDouble("settings.bonus-per-level", 0.03);
    }

    private int jobLevel(FJobsData.Profile pr, String job) {
        Long xp = pr.xp.get(job);
        return HypeMath.levelFor(xp == null ? 0 : xp, xpBase(), xpGrowth(), maxLevel());
    }

    private int profileLevel(FJobsData.Profile pr) {
        return HypeMath.levelFor(pr.totalXp(), cfg.getDouble("settings.profile-xp-base", 150), cfg.getDouble("settings.profile-xp-growth", 1.3),
            cfg.getInt("settings.profile-max-level", 100));
    }

    private boolean creative(Player p) {
        GameMode g = p.getGameMode();
        return g == GameMode.CREATIVE || g == GameMode.SPECTATOR;
    }

    private boolean throttled(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastAction.get(p.getUniqueId());
        if (last != null && now - last < 400) return true;
        lastAction.put(p.getUniqueId(), now);
        return false;
    }

    private FJobsData.Profile prof(Player p) {
        FJobsData.Profile pr = store.get(p.getUniqueId(), p.getName());
        if (!pr.loadedOnline) {
            pr.loadedOnline = true;
            if (pr.shiftStart > 0) {   // tura ramasa dintr-o oprire neasteptata: nu se credita
                pr.shiftStart = 0;
                pr.shiftEarned = 0;
                pr.shiftXp = 0;
                pr.shiftMissions = 0;
                pr.dirty = true;
            }
        }
        return pr;
    }

    // ------------------------------------------------------------------ angajare / tura

    /** Motivul pentru care jucatorul nu poate lua jobul acum (sau "" daca poate). */
    private String whyNot(Player p, FJobsData.Profile pr, FJobDef j) {
        if (!j.active) return "Jobul este dezactivat.";
        if (j.premium) {
            if (!cfg.getBoolean("settings.premium-enabled", false)) return "Joburile premium nu sunt active pe server.";
            if (!p.hasPermission(PERM_PREMIUM)) return "Necesita acces premium.";
        }
        if (j.status() == FJobDef.Status.PREPARING) return j.statusNote();
        if (!j.requiresPermission.isEmpty() && !p.hasPermission(j.requiresPermission)) {
            return j.requiresNote.isEmpty() ? "Necesita o facțiune sau o permisiune." : j.requiresNote;
        }
        int pl = profileLevel(pr);
        if (pl < j.minLevel) return "Nivel profesional " + j.minLevel + " necesar (ai " + pl + ").";
        if (pr.totalXp() < j.reqXp) return "Experienta necesara: " + j.reqXp + " XP (ai " + pr.totalXp() + ").";
        if (j.maxEmployees > 0 && !j.id.equals(pr.job) && store.employees(j.id) >= j.maxEmployees) {
            return "Locuri ocupate (" + store.employees(j.id) + "/" + j.maxEmployees + ").";
        }
        return "";
    }

    private long cooldownLeft(FJobsData.Profile pr) {
        long cd = (long) (cfg.getDouble("settings.change-cooldown-minutes", 30) * 60_000L);
        if (pr.job.isEmpty()) return 0;
        return HypeMath.cooldownLeft(pr.changedAt, cd, System.currentTimeMillis());
    }

    private void hire(Player p, String id) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        FJobDef j = jobs.get(id.toLowerCase(Locale.ROOT));
        if (j == null) {
            msg(p, false, "Job necunoscut.");
            return;
        }
        if (j.id.equals(pr.job)) {
            msg(p, false, "Ai deja acest job.");
            return;
        }
        String why = whyNot(p, pr, j);
        if (!why.isEmpty()) {
            msg(p, false, why);
            sendData(p, false);
            return;
        }
        if (pr.inShift()) {
            msg(p, false, "Termina tura inainte sa schimbi jobul.");
            return;
        }
        long left = cooldownLeft(pr);
        if (left > 0) {
            msg(p, false, "Poti schimba jobul peste " + HypeMath.formatLeft(left) + ".");
            return;
        }
        if (!pr.job.isEmpty()) {
            FJobDef old = jobs.get(pr.job);
            store.addHistory(pr, "quit", pr.job, "Ai plecat de la " + (old == null ? pr.job : old.name), 0);
        }
        pr.job = j.id;
        pr.changedAt = System.currentTimeMillis();
        pr.dirty = true;
        trips.remove(p.getUniqueId());
        routes.remove(p.getUniqueId());
        store.addHistory(pr, "hire", j.id, "Te-ai angajat ca " + j.name, 0);
        msg(p, true, "Acum lucrezi ca " + j.name + ".");
        plugin.notifications().send(p, NotifyModule.Type.JOB, "Angajat", j.name);
        sendData(p, false);
    }

    private void quit(Player p) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        if (pr.job.isEmpty()) {
            msg(p, false, "Nu ai niciun job.");
            return;
        }
        if (pr.inShift()) {
            msg(p, false, "Termina tura inainte sa demisionezi.");
            return;
        }
        long left = cooldownLeft(pr);
        if (left > 0) {
            msg(p, false, "Poti demisiona peste " + HypeMath.formatLeft(left) + ".");
            return;
        }
        FJobDef old = jobs.get(pr.job);
        store.addHistory(pr, "quit", pr.job, "Ai demisionat de la " + (old == null ? pr.job : old.name), 0);
        pr.job = "";
        pr.changedAt = System.currentTimeMillis();
        pr.dirty = true;
        trips.remove(p.getUniqueId());
        routes.remove(p.getUniqueId());
        msg(p, true, "Ai demisionat.");
        sendData(p, false);
    }

    private void startShift(Player p) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        FJobDef j = pr.job.isEmpty() ? null : jobs.get(pr.job);
        if (j == null) {
            msg(p, false, "Nu ai niciun job.");
            return;
        }
        if (pr.inShift()) {
            msg(p, false, "Esti deja in tura.");
            return;
        }
        if (j.status() == FJobDef.Status.EXTERNAL) {
            msg(p, false, j.statusNote());
            return;
        }
        if (j.status() != FJobDef.Status.READY || !j.active) {
            msg(p, false, j.active ? j.statusNote() : "Jobul este dezactivat.");
            return;
        }
        if (creative(p)) {
            msg(p, false, "Nu poti incepe tura in creative.");
            return;
        }
        JobActivity gateAct = actOf(j);
        if (gateAct instanceof ro.solarstudios.flowcity.bridge.fjobs.act.ShiftGate) {
            String why;
            try {
                why = ((ro.solarstudios.flowcity.bridge.fjobs.act.ShiftGate) gateAct).canStart(p, j);
            } catch (RuntimeException ex) {
                actError("canStart", j, ex);
                why = null;
            }
            if (why != null) {
                msg(p, false, why);
                return;
            }
        }
        gear.giveKit(p, j);
        if (cfg.getBoolean("settings.gear.require-to-start", true)) {
            String miss = gear.missingRequired(p, j);
            if (miss != null) {
                msg(p, false, "Iti trebuie echipament ca sa incepi tura: " + miss + ". Il iei din Panou -> Echipament.");
                return;
            }
        }
        pr.shiftStart = System.currentTimeMillis();
        pr.pausedAt = 0;
        pr.pausedMs = 0;
        pr.shiftEarned = 0;
        pr.shiftXp = 0;
        pr.shiftMissions = 0;
        pr.dirty = true;
        trips.remove(p.getUniqueId());
        routes.remove(p.getUniqueId());
        JobActivity act = actOf(j);
        if (act != null) {
            try {
                act.start(p, j);
            } catch (RuntimeException ex) {
                actError("start", j, ex);
            }
        }
        msg(p, true, "Tura a inceput. Spor!");
        plugin.notifications().send(p, NotifyModule.Type.JOB, "Tura inceputa", j.name);
        sendData(p, false);
    }

    private void endShift(Player p, String note) {
        FJobsData.Profile pr = prof(p);
        if (!pr.inShift()) {
            if (note != null && !note.isEmpty() && "Tura incheiata.".equals(note)) msg(p, false, "Nu esti in tura.");
            return;
        }
        long worked = Math.max(0, pr.activeMs(System.currentTimeMillis()) / 1000);
        double fee = cfg.getDouble("settings.abandon-penalty", 0);
        boolean early = fee > 0 && worked < cfg.getInt("settings.min-shift-seconds", 0);
        closeShift(p, pr, true, note);
        if (early) {   // abandon: tura inchisa prea repede, se retine o taxa (maxim cat are jucatorul in cont)
            double take = Math.min(fee, plugin.money().balance(p.getUniqueId()));
            if (take > 0 && plugin.money().withdraw(p.getUniqueId(), take)) {
                msg(p, false, "Ai abandonat tura prea repede: taxa de abandon " + String.format(java.util.Locale.US, "%.2f", take) + ".");
            }
        }
        sendData(p, false);
    }

    private void closeShift(Player p, FJobsData.Profile pr, boolean notify, String note) {
        long now = System.currentTimeMillis();
        long sec = Math.max(0, pr.activeMs(now) / 1000);   // doar timpul lucrat efectiv (fara pauze)
        FJobDef j = jobs.get(pr.job);
        JobActivity endAct = actOf(j);
        if (endAct != null) {
            try {
                endAct.end(p, j);
            } catch (RuntimeException ex) {
                actError("end", j, ex);
            }
        }
        if (j != null) gear.onEnd(p, j);
        double earned = pr.shiftEarned;
        // bonus de performanta: castig/ora peste tinta, dupa un minim de timp lucrat
        double bonus = 0;
        long minMin = cfg.getLong("settings.shift-bonus.min-minutes", 10);
        double target = cfg.getDouble("settings.shift-bonus.per-hour-target", 300);
        double pct = cfg.getDouble("settings.shift-bonus.percent", 10);
        if (sec >= minMin * 60 && sec > 0 && pct > 0 && earned > 0) {
            double perHour = earned / (sec / 3600.0);
            if (perHour >= target) bonus = HypeMath.round2(earned * pct / 100.0);
        }
        if (bonus > 0) {
            plugin.money().deposit(p.getUniqueId(), bonus);
            pr.totalEarned = HypeMath.round2(pr.totalEarned + bonus);
            Double e = pr.earned.get(pr.job);
            pr.earned.put(pr.job, HypeMath.round2((e == null ? 0 : e) + bonus));
        }
        pr.totalSeconds += sec;
        pr.totalShifts++;
        pr.shifts.merge(pr.job, 1, Integer::sum);
        String name = j == null ? pr.job : j.name;
        String text = name + ": " + HypeMath.formatLeft(sec * 1000L) + ", " + pr.shiftMissions + " misiuni, +" + (long) pr.shiftEarned + "$"
            + (bonus > 0 ? " (+" + (long) bonus + "$ bonus)" : "");
        store.addHistory(pr, "shift", pr.job, text, HypeMath.round2(earned + bonus));
        pr.shiftStart = 0;
        pr.pausedAt = 0;
        pr.pausedMs = 0;
        pr.shiftEarned = 0;
        pr.shiftXp = 0;
        pr.shiftMissions = 0;
        pr.dirty = true;
        trips.remove(p.getUniqueId());
        routes.remove(p.getUniqueId());
        // tura incheiata normal si lucrata cel putin 5 minute efective: misiune Battle Pass
        if (notify && sec >= 300) ro.solarstudios.flowcity.bridge.battlepass.BattlepassModule.activity(p, "shift");
        if (notify) {
            ro.solarstudios.flowcity.bridge.notify.NotifyApi.send(p, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.JOB_DONE, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio.NORMAL, "Tura incheiata", text);
            if (note != null && !note.isEmpty()) msg(p, true, note);
        }
    }

    // ------------------------------------------------------------------ pauza / ranguri / clasament

    /** Pauza / reluare: in pauza nu se platesc actiuni si timpul nu se numara; pauza prea lunga inchide tura. */
    private void pauseShift(Player p, boolean pause) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        if (!pr.inShift()) {
            msg(p, false, "Nu esti in tura.");
            return;
        }
        long now = System.currentTimeMillis();
        if (pause) {
            if (pr.pausedAt > 0) {
                msg(p, false, "Tura este deja in pauza.");
                return;
            }
            pr.pausedAt = now;
            msg(p, true, "Tura e in pauza (maxim " + (long) cfg.getDouble("settings.max-pause-minutes", 15) + " min).");
            plugin.notifications().send(p, NotifyModule.Type.JOB, "Pauza", "Tura este in pauza.");
        } else {
            if (pr.pausedAt <= 0) {
                msg(p, false, "Tura nu este in pauza.");
                return;
            }
            pr.pausedMs += now - pr.pausedAt;
            pr.pausedAt = 0;
            msg(p, true, "Tura a fost reluata.");
        }
        pr.dirty = true;
        sendData(p, false);
    }

    /** Rangurile (nivel minim -> nume), din settings.ranks; implicit 1 Incepator, 5 Angajat, 10 Profesionist, 20 Expert. */
    private java.util.TreeMap<Integer, String> ranks() {
        java.util.TreeMap<Integer, String> m = new java.util.TreeMap<>();
        ConfigurationSection rs = cfg.getConfigurationSection("settings.ranks");
        if (rs != null) {
            for (String k : rs.getKeys(false)) {
                try {
                    m.put(Integer.parseInt(k.trim()), rs.getString(k, k));
                } catch (NumberFormatException ignored) {
                    // cheie invalida
                }
            }
        }
        if (m.isEmpty()) {
            m.put(1, "Incepator");
            m.put(5, "Angajat");
            m.put(10, "Profesionist");
            m.put(20, "Expert");
        }
        return m;
    }

    /** Primul punct de lucru configurat al jobului (livrare, ruta sau statie), pentru "Locatia jobului" in interfata. */
    private FJobDef.Point firstPoint(FJobDef j) {
        if (j.delivery != null && !j.delivery.pickups.isEmpty()) return j.delivery.pickups.get(0);
        if (j.route != null && !j.route.points.isEmpty()) return j.route.points.get(0);
        if (j.custom()) {
            JobActivity ka = acts.get(j.kind);
            if (ka != null) {
                for (String[] k : ka.stationKinds()) {
                    List<FJobDef.Point> l = j.stationList(k[0]);
                    if (!l.isEmpty()) return l.get(0);
                }
            }
        }
        return null;
    }

    private String rankFor(int level) {
        Map.Entry<Integer, String> e = ranks().floorEntry(Math.max(1, level));
        return e == null ? "" : e.getValue();
    }

    /** Clasamentul angajatilor (toti jucatorii cu profil, si offline), dupa bani castigati / misiuni / XP. */
    private void sendTop(Player p, String by) {
        if (throttled(p)) return;
        final String key = "missions".equals(by) || "xp".equals(by) ? by : "earned";
        List<FJobsData.Profile> all = new ArrayList<>();
        for (FJobsData.Profile pr : store.all()) if (pr.totalShifts > 0 || pr.totalEarned > 0 || pr.totalXp() > 0) all.add(pr);
        all.sort((a, b) -> {
            if ("missions".equals(key)) return Integer.compare(b.totalMissions, a.totalMissions);
            if ("xp".equals(key)) return Long.compare(b.totalXp(), a.totalXp());
            return Double.compare(b.totalEarned, a.totalEarned);
        });
        JsonArray arr = new JsonArray();
        int mine = -1;
        for (int i = 0; i < all.size(); i++) {
            FJobsData.Profile pr = all.get(i);
            if (pr.uuid.equals(p.getUniqueId())) mine = i + 1;
            if (i >= 15) continue;
            JsonObject o = new JsonObject();
            FJobDef jd = pr.job.isEmpty() ? null : jobs.get(pr.job);
            int lvl = profileLevel(pr);
            o.addProperty("pos", i + 1);
            o.addProperty("name", pr.name.isEmpty() ? "?" : pr.name);
            o.addProperty("job", jd == null ? "-" : jd.name);
            o.addProperty("level", lvl);
            o.addProperty("rank", rankFor(lvl));
            o.addProperty("earned", pr.totalEarned);
            o.addProperty("missions", pr.totalMissions);
            o.addProperty("xp", pr.totalXp());
            o.addProperty("hours", pr.totalSeconds / 3600.0);
            o.addProperty("me", pr.uuid.equals(p.getUniqueId()));
            arr.add(o);
        }
        JsonObject o = new JsonObject();
        o.addProperty("by", key);
        o.add("items", arr);
        o.addProperty("mine", mine);
        o.addProperty("total", all.size());
        send(p, "top", o);
    }

    // ------------------------------------------------------------------ magazin profesional

    /** Magazinul profesional: echipamentul tuturor joburilor (pe categorii), starea celui detinut si istoricul achizitiilor. */
    private void sendShop(Player p) {
        FJobsData.Profile pr = prof(p);
        JsonObject o = new JsonObject();
        JsonArray js = new JsonArray();
        for (FJobDef jd : jobs.values()) {
            if (!jd.active || gear.defs(jd).isEmpty()) continue;
            JsonObject e = new JsonObject();
            e.addProperty("id", jd.id);
            e.addProperty("name", jd.name);
            e.addProperty("group", jd.group);
            e.addProperty("icon", jd.icon);
            e.addProperty("mine", jd.id.equals(pr.job));
            e.addProperty("level", jobLevel(pr, jd.id));
            e.add("items", gear.state(p, jd));
            js.add(e);
        }
        o.add("jobs", js);
        o.addProperty("cash", plugin.money().balance(p.getUniqueId()));
        o.addProperty("current", pr.job);
        JsonArray hist = new JsonArray();
        long now = System.currentTimeMillis();
        for (int i = pr.history.size() - 1; i >= 0 && hist.size() < 30; i--) {
            FJobsData.Entry en = pr.history.get(i);
            if (!"buy".equals(en.type)) continue;
            JsonObject h = new JsonObject();
            h.addProperty("ageSec", Math.max(0, (now - en.at) / 1000));
            h.addProperty("job", en.job);
            h.addProperty("text", en.text);
            h.addProperty("money", en.money);
            hist.add(h);
        }
        o.add("history", hist);
        send(p, "shop", o);
    }

    /** Cumparare din magazinul profesional: doar pentru jobul curent; pretul, nivelul si limita le verifica FJobsGear.buy. */
    private void shopBuy(Player p, JsonObject j) {
        if (throttled(p) || creative(p)) return;
        FJobsData.Profile pr = prof(p);
        FJobDef jd = jobs.get(str(j, "job", "").toLowerCase(Locale.ROOT));
        if (jd == null || !jd.id.equals(pr.job)) {
            msg(p, false, "Poti cumpara doar echipamentul jobului tau actual.");
            return;
        }
        String id = str(j, "id", "");
        FJobsGear.Def d = gear.def(jd, id);
        int qty = (int) Math.max(1, Math.min(8, num(j, "qty", 1)));
        double before = plugin.money().balance(p.getUniqueId());
        if (d != null && gear.buy(p, jd, id, qty)) {
            double paid = HypeMath.round2(Math.max(0, before - plugin.money().balance(p.getUniqueId())));
            int amount = d.pack * (d.consumable ? qty : 1);
            store.addHistory(pr, "buy", jd.id, "Cumparat " + d.name + (amount > 1 ? " x" + amount : "") + " (" + jd.name + ")", paid);
            pr.dirty = true;
        }
        sendShop(p);
        sendData(p, false);
    }

    // ------------------------------------------------------------------ plata / XP

    /** Plateste o actiune (cu bonus de nivel) si acorda XP. Doar in tura. Intoarce banii primiti. */
    private double payOut(Player p, FJobsData.Profile pr, FJobDef jd, double rawPay, long rawXp, boolean mission) {
        long before = pr.xp.getOrDefault(jd.id, 0L);
        int lvlBefore = HypeMath.levelFor(before, xpBase(), xpGrowth(), maxLevel());
        int plvlBefore = profileLevel(pr);
        FJobsGear.Fx gfx = gear.apply(p, jd, mission, rawPay, rawXp);
        rawXp = Math.round(rawXp * gfx.xp);
        double pay = HypeMath.round2(HypeMath.payWithBonus(rawPay, lvlBefore, bonusPerLevel()) * jd.payMultiplier * gfx.pay);
        if (pay > 0) {
            if (holdDeposit) addCounter(p, jd.id + ".held", Math.round(pay * 100));
            else plugin.money().deposit(p.getUniqueId(), pay);
        }
        long after = before + Math.max(0, rawXp);
        pr.xp.put(jd.id, after);
        pr.earned.merge(jd.id, pay, (a, b) -> HypeMath.round2(a + b));
        pr.totalEarned = HypeMath.round2(pr.totalEarned + pay);
        pr.shiftEarned = HypeMath.round2(pr.shiftEarned + pay);
        pr.shiftXp += Math.max(0, rawXp);
        if (mission) {
            pr.totalMissions++;
            pr.shiftMissions++;
            pr.missions.merge(jd.id, 1, Integer::sum);
        }
        pr.dirty = true;
        int lvlAfter = HypeMath.levelFor(after, xpBase(), xpGrowth(), maxLevel());
        if (lvlAfter > lvlBefore) levelUp(p, pr, jd, lvlAfter);
        int plvlAfter = profileLevel(pr);
        if (plvlAfter > plvlBefore) {
            plugin.notifications().send(p, NotifyModule.Type.JOB, "Nivel profesional " + plvlAfter, "Ai deblocat joburi noi in Job Center.");
            store.addHistory(pr, "level", "", "Nivel profesional " + plvlAfter, 0);
        }
        ro.solarstudios.flowcity.bridge.battlepass.BattlepassModule.progress(p, jd.id, mission, pay, rawXp);
        JsonObject o = new JsonObject();
        o.addProperty("pay", pay);
        o.addProperty("xp", rawXp);
        o.addProperty("job", jd.id);
        send(p, "earn", o);
        sendProf(p, pr);
        return pay;
    }

    private void levelUp(Player p, FJobsData.Profile pr, FJobDef jd, int newLevel) {
        String key = jd.id + ":" + newLevel;
        double money = 0;
        ConfigurationSection lr = cfg.getConfigurationSection("settings.level-rewards");
        if (lr != null && lr.contains(String.valueOf(newLevel)) && !pr.rewarded.contains(key)) {
            money = Math.max(0, lr.getDouble(String.valueOf(newLevel)));
            pr.rewarded.add(key);
            if (money > 0) plugin.money().deposit(p.getUniqueId(), money);
        }
        String text = jd.name + " - nivel " + newLevel + (money > 0 ? " (+" + (long) money + "$)" : "");
        ro.solarstudios.flowcity.bridge.notify.NotifyApi.send(p, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.JOB_LEVEL, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio.IMPORTANT, "Nivel nou!", text);
        store.addHistory(pr, "level", jd.id, text, money);
        pr.dirty = true;
    }

    /** Verificari comune: jucatorul e in tura, jobul e READY si e activ. */
    private FJobDef working(Player p, FJobsData.Profile pr, String activity) {
        if (pr == null || !pr.inShift() || creative(p)) return null;
        FJobDef jd = jobs.get(pr.job);
        if (jd == null || !jd.active || jd.status() != FJobDef.Status.READY) return null;
        if ("custom".equals(activity)) {
            if (!jd.custom() || !acts.containsKey(jd.kind)) return null;
        } else if (!activity.equals(jd.activity) || jd.custom()) {
            return null;
        }
        if (cfg.getBoolean("settings.no-fly", true) && p.isFlying()) return null;
        return jd;
    }

    private boolean reward(Player p, FJobsData.Profile pr, FJobDef jd, JobRules.Rule r) {
        int lvl = jobLevel(pr, jd.id);
        int need = jd.minLevelOf(r);
        if (lvl < need) {
            long now = System.currentTimeMillis();
            Long last = warnedLevel.get(p.getUniqueId());
            if (last == null || now - last > 8000) {
                warnedLevel.put(p.getUniqueId(), now);
                p.sendMessage("§eAceasta activitate se deblocheaza la nivelul " + need + " al jobului " + jd.name + ".");
            }
            return false;
        }
        long now = System.currentTimeMillis();
        Map<String, RateWindow> m = rates.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>());
        RateWindow w = m.get(jd.id);
        if (w == null) {
            w = new RateWindow(jd.limitPerMinute, 60_000L);
            m.put(jd.id, w);
        }
        if (!w.tryAcquire(now)) {
            if (w.firstBlock()) p.sendMessage("§eAi atins limita de castig pe minut pentru acest job. Mai asteapta putin.");
            return false;
        }
        payOut(p, pr, jd, r.pay, r.xp, false);
        return true;
    }

    private static boolean underwater(Block b) {
        if (b.getBlockData() instanceof Waterlogged && ((Waterlogged) b.getBlockData()).isWaterlogged()) return true;
        Material up = b.getRelative(BlockFace.UP).getType();
        return up == Material.WATER || up == Material.KELP_PLANT || up == Material.KELP || up == Material.SEAGRASS || up == Material.TALL_SEAGRASS;
    }

    // ------------------------------------------------------------------ evenimente (activitatea "rules")

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        FJobDef cj = working(p, pr, "custom");
        if (cj != null) {
            try {
                acts.get(cj.kind).onBreak(p, cj, e);
            } catch (RuntimeException ex) {
                actError("break", cj, ex);
            }
            return;
        }
        FJobDef jd = working(p, pr, "rules");
        if (jd == null || !jd.rules.handles("break")) return;
        Block b = e.getBlock();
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
        reward(p, pr, jd, r);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        long now = System.currentTimeMillis();
        String key = PlacedSet.key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
        boolean already = placed.contains(key, now);
        placed.mark(key, now);   // anti-farm: blocurile puse de jucatori nu platesc la spargere, iar repunerea pe aceeasi pozitie nu plateste
        Player p = e.getPlayer();
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        FJobDef cj = working(p, pr, "custom");
        if (cj != null) {
            try {
                acts.get(cj.kind).onPlace(p, cj, e);
            } catch (RuntimeException ex) {
                actError("place", cj, ex);
            }
            return;
        }
        FJobDef jd = working(p, pr, "rules");
        if (jd == null || already || !jd.rules.handles("place")) return;
        JobRules.Rule r = jd.rules.find("place", b.getType().name());
        if (r != null) reward(p, pr, jd, r);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        Player p = e.getPlayer();
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        FJobDef cj = working(p, pr, "custom");
        if (cj != null) {
            try {
                acts.get(cj.kind).onFish(p, cj, e);
            } catch (RuntimeException ex) {
                actError("fish", cj, ex);
            }
            return;
        }
        FJobDef jd = working(p, pr, "rules");
        Entity c = e.getCaught();
        if (jd == null || !(c instanceof Item) || !jd.rules.handles("fish")) return;
        JobRules.Rule r = jd.rules.find("fish", ((Item) c).getItemStack().getType().name());
        if (r != null) reward(p, pr, jd, r);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND || e.getClickedBlock() == null) return;
        Player p = e.getPlayer();
        FJobDef cj = customJob(p);
        if (cj != null) {
            try {
                acts.get(cj.kind).onInteract(p, cj, e);
            } catch (RuntimeException ex) {
                actError("interact", cj, ex);
            }
            return;
        }
        if (!e.getClickedBlock().getType().name().equals(cfg.getString("settings.trash-block", "CAULDRON"))) return;
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        FJobDef jd = working(p, pr, "rules");
        ItemStack it = e.getItem();
        if (jd == null || it == null || it.getType() == Material.AIR || !jd.rules.handles("trash")) return;
        JobRules.Rule r = jd.rules.find("trash", it.getType().name());
        if (r == null) return;
        e.setCancelled(true);
        if (reward(p, pr, jd, r)) {
            it.setAmount(it.getAmount() - 1);
            p.getInventory().setItemInMainHand(it.getAmount() <= 0 ? null : it);
        }
    }

    // ------------------------------------------------------------------ livrari si rute (tick la 1s)

    private static boolean near(Player p, FJobDef.Point pt, double radius) {
        if (!p.getWorld().getName().equals(pt.world)) return false;
        double dx = p.getLocation().getX() - pt.x;
        double dz = p.getLocation().getZ() - pt.z;
        double dy = p.getLocation().getY() - pt.y;
        return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= 6;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        long maxShift = (long) cfg.getDouble("settings.max-shift-minutes", 120) * 60_000L;
        for (Player p : Bukkit.getOnlinePlayers()) {
            FJobsData.Profile pr = store.peek(p.getUniqueId());
            if (pr == null || !pr.inShift()) continue;
            if (maxShift > 0 && pr.activeMs(now) > maxShift) {
                closeShift(p, pr, true, "Tura a durat prea mult si a fost incheiata automat.");
                sendData(p, false);
                continue;
            }
            if (pr.pausedAt > 0) {
                long maxPause = (long) cfg.getDouble("settings.max-pause-minutes", 15) * 60_000L;
                if (maxPause > 0 && now - pr.pausedAt > maxPause) {
                    closeShift(p, pr, true, "Pauza a durat prea mult: tura a fost incheiata.");
                    sendData(p, false);
                }
                continue;   // in pauza activitatea nu ruleaza
            }
            if (creative(p)) continue;
            FJobDef jd = jobs.get(pr.job);
            if (jd == null || !jd.active) continue;
            if ("delivery".equals(jd.activity)) tickDelivery(p, pr, jd, now);
            else if ("route".equals(jd.activity)) tickRoute(p, pr, jd, now);
            else if (jd.custom() && jd.status() == FJobDef.Status.READY) {
                JobActivity a = acts.get(jd.kind);
                if (a != null && !(cfg.getBoolean("settings.no-fly", true) && p.isFlying())) {
                    try {
                        a.tick(p, jd, now);
                    } catch (RuntimeException ex) {
                        actError("tick", jd, ex);
                    }
                }
            }
        }
        if (challenges != null) challenges.tick(now);
    }

    private JobActivity actOf(FJobDef j) {
        return j != null && j.custom() ? acts.get(j.kind) : null;
    }

    private void actError(String where, FJobDef j, RuntimeException ex) {
        long now = System.currentTimeMillis();
        if (now - lastActErr > 5000) {
            lastActErr = now;
            plugin.getLogger().warning("FJobs: eroare in " + where + " la jobul " + (j == null ? "?" : j.id) + ": " + ex);
            ex.printStackTrace();
        }
    }

    /** Jobul propriu (kind) in care jucatorul e acum in tura, sau null. */
    private FJobDef customJob(Player p) {
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        return working(p, pr, "custom");
    }

    private void tickDelivery(Player p, FJobsData.Profile pr, FJobDef jd, long now) {
        FJobDef.Delivery dv = jd.delivery;
        if (dv == null || jd.status() != FJobDef.Status.READY) return;
        Trip t = trips.get(p.getUniqueId());
        if (t != null && !t.job.equals(jd.id)) {
            trips.remove(p.getUniqueId());
            t = null;
        }
        if (t == null) {
            for (FJobDef.Point from : dv.pickups) {
                if (!near(p, from, dv.radius)) continue;
                FJobDef.Point to = pickDrop(dv, from);
                if (to == null) break;
                trips.put(p.getUniqueId(), new Trip(jd.id, from, to));
                ro.solarstudios.flowcity.bridge.notify.NotifyApi.send(p, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.JOB_NEW, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio.NORMAL, "Livrare noua",
                    "Du " + dv.item + " la " + to.name + " (X " + (int) to.x + ", Z " + (int) to.z + ").");
                gpsTo(p, to.x, to.z, to.name);
                break;
            }
        } else if (near(p, t.to, dv.radius)) {
            trips.remove(p.getUniqueId());
            double dist = t.from.dist(t.to);
            long minMs = (long) (dist / dv.minSpeed * 1000);
            if (now - t.startedAt < minMs) {
                msg(p, false, "Livrare prea rapida: nu a fost platita.");
                return;
            }
            double pay = HypeMath.round2(dv.basePay + dv.per100m * (dist / 100.0));
            payOut(p, pr, jd, pay, dv.xp, true);
            plugin.notifications().send(p, NotifyModule.Type.JOB, "Livrare incheiata", t.to.name + " - " + Math.round(dist) + " m");
        }
    }

    private FJobDef.Point pickDrop(FJobDef.Delivery dv, FJobDef.Point from) {
        List<FJobDef.Point> pool = new ArrayList<>();
        for (FJobDef.Point pt : dv.drops) if (pt.world.equals(from.world) && pt.dist(from) >= 40) pool.add(pt);
        if (pool.isEmpty()) for (FJobDef.Point pt : dv.drops) if (pt.world.equals(from.world)) pool.add(pt);
        return pool.isEmpty() ? null : pool.get(rnd.nextInt(pool.size()));
    }

    private void tickRoute(Player p, FJobsData.Profile pr, FJobDef jd, long now) {
        FJobDef.Route r = jd.route;
        if (r == null || jd.status() != FJobDef.Status.READY) return;
        RouteRun run = routes.get(p.getUniqueId());
        if (run == null || !run.job.equals(jd.id)) {
            run = new RouteRun(jd.id);
            routes.put(p.getUniqueId(), run);
        }
        if (run.next >= r.points.size()) run.next = 0;
        FJobDef.Point target = r.points.get(run.next);
        if (run.shownFor != run.next) {
            run.shownFor = run.next;
            gpsTo(p, target.x, target.z, target.name);
            plugin.notifications().send(p, NotifyModule.Type.JOB, jd.name, "Mergi la " + target.name + " (" + (run.next + 1) + "/" + r.points.size() + ").");
        }
        if (!near(p, target, r.radius)) return;
        boolean first = run.next == 0;
        double sec = (now - run.lastAt) / 1000.0;
        run.lastAt = now;
        if (!first && sec < r.minSecondsPerPoint) {
            msg(p, false, "Ai ajuns prea repede la punct: nu a fost platit.");
        } else {
            payOut(p, pr, jd, r.payPerPoint, r.xpPerPoint, false);
        }
        run.next++;
        if (run.next >= r.points.size()) {
            payOut(p, pr, jd, r.completeBonus, r.completeXp, true);
            plugin.notifications().send(p, NotifyModule.Type.JOB, "Ruta terminata", jd.name + ": bonus de finalizare. Ruta o ia de la capat.");
            run.next = 0;
        }
    }

    private void gpsTo(Player p, double x, double z, String name) {
        if (!cfg.getBoolean("settings.gps-integration", true)) return;
        try {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gps set " + p.getName() + " " + (int) x + " " + (int) z + " " + name.replaceAll("[^A-Za-z0-9 _.-]", ""));
        } catch (RuntimeException ignored) {
            // GPS-ul e optional
        }
    }

    // ------------------------------------------------------------------ date catre client

    private JsonObject profJson(Player p, FJobsData.Profile pr) {
        JsonObject m = new JsonObject();
        int pl = profileLevel(pr);
        int pmax = cfg.getInt("settings.profile-max-level", 100);
        double pb = cfg.getDouble("settings.profile-xp-base", 150);
        double pg = cfg.getDouble("settings.profile-xp-growth", 1.3);
        m.addProperty("name", p.getName());
        m.addProperty("job", pr.job);
        FJobDef cjn = jobs.get(pr.job);
        m.addProperty("jobName", cjn == null ? "" : cjn.name);
        m.addProperty("level", pl);
        m.addProperty("xp", HypeMath.xpIntoLevel(pr.totalXp(), pb, pg, pmax));
        m.addProperty("xpNeed", pl >= pmax ? 0 : HypeMath.xpForLevel(pl, pb, pg));
        m.addProperty("totalXp", pr.totalXp());
        m.addProperty("totalEarned", pr.totalEarned);
        m.addProperty("shifts", pr.totalShifts);
        m.addProperty("missions", pr.totalMissions);
        m.addProperty("seconds", pr.totalSeconds);
        m.addProperty("inShift", pr.inShift());
        m.addProperty("shiftSec", pr.inShift() ? pr.activeMs(System.currentTimeMillis()) / 1000 : 0);
        m.addProperty("paused", pr.inShift() && pr.pausedAt > 0);
        m.addProperty("pauseSec", pr.inShift() && pr.pausedAt > 0 ? (System.currentTimeMillis() - pr.pausedAt) / 1000 : 0);
        m.addProperty("maxPauseMin", cfg.getDouble("settings.max-pause-minutes", 15));
        m.addProperty("rank", rankFor(pl));
        m.addProperty("shiftXp", pr.shiftXp);
        m.addProperty("uuid", p.getUniqueId().toString());
        m.addProperty("shiftEarned", pr.shiftEarned);
        m.addProperty("shiftMissions", pr.shiftMissions);
        m.addProperty("cooldownMs", cooldownLeft(pr));
        m.addProperty("cash", plugin.money().balance(p.getUniqueId()));
        if (!pr.job.isEmpty()) {
            int jl = jobLevel(pr, pr.job);
            long total = pr.xp.getOrDefault(pr.job, 0L);
            m.addProperty("jobLevel", jl);
            m.addProperty("jobXp", HypeMath.xpIntoLevel(total, xpBase(), xpGrowth(), maxLevel()));
            m.addProperty("jobXpNeed", jl >= maxLevel() ? 0 : HypeMath.xpForLevel(jl, xpBase(), xpGrowth()));
            m.addProperty("jobRank", rankFor(jl));
        }
        return m;
    }

    private void sendProf(Player p, FJobsData.Profile pr) {
        if (viewers.contains(p.getUniqueId())) send(p, "prof", profJson(p, pr));
    }

    private void sendData(Player p, boolean register) {
        FJobsData.Profile pr = prof(p);
        if (register) viewers.add(p.getUniqueId());
        JsonObject o = new JsonObject();
        o.add("me", profJson(p, pr));
        o.addProperty("admin", isAdmin(p));
        o.addProperty("premiumOn", cfg.getBoolean("settings.premium-enabled", false));
        o.addProperty("bonus", bonusPerLevel());
        o.addProperty("maxShiftMin", cfg.getDouble("settings.max-shift-minutes", 120));
        JsonArray arr = new JsonArray();
        List<FJobDef> hireable = new ArrayList<>();
        for (FJobDef j : jobs.values()) {
            if ("external".equals(j.activity)) continue; // facțiuni (Poliție, SMURD/EMS): nu apar în Job Center
            JsonObject e = new JsonObject();
            int lvl = jobLevel(pr, j.id);
            long total = pr.xp.getOrDefault(j.id, 0L);
            String why = whyNot(p, pr, j);
            e.addProperty("id", j.id);
            e.addProperty("name", j.name);
            e.addProperty("icon", j.icon);
            e.addProperty("category", j.category);
            e.addProperty("group", j.group);
            e.addProperty("desc", j.desc);
            e.addProperty("difficulty", j.difficulty);
            e.addProperty("estPay", j.estPay);
            e.addProperty("estMinutes", j.estMinutes);
            e.addProperty("minLevel", j.minLevel);
            e.addProperty("reqXp", j.reqXp);
            e.addProperty("max", j.maxEmployees);
            e.addProperty("employees", store.employees(j.id));
            e.addProperty("active", j.active);
            e.addProperty("premium", j.premium);
            e.addProperty("payMult", j.payMultiplier);
            e.addProperty("status", j.status().name());
            e.addProperty("note", j.statusNote());
            e.addProperty("activity", j.activity);
            e.addProperty("level", lvl);
            e.addProperty("rank", rankFor(lvl));
            JsonArray ga = new JsonArray();
            for (FJobsGear.Def gd : gear.defs(j)) {
                if (!gd.enabled) continue;
                JsonObject go = new JsonObject();
                go.addProperty("id", gd.id);
                go.addProperty("name", gd.name);
                go.addProperty("required", gd.required);
                go.addProperty("price", gd.price);
                go.addProperty("minLevel", gd.minLevel);
                ga.add(go);
            }
            e.add("gear", ga);
            e.addProperty("xp", HypeMath.xpIntoLevel(total, xpBase(), xpGrowth(), maxLevel()));
            e.addProperty("xpNeed", lvl >= maxLevel() ? 0 : HypeMath.xpForLevel(lvl, xpBase(), xpGrowth()));
            e.addProperty("earned", pr.earned.getOrDefault(j.id, 0.0));
            e.addProperty("shifts", pr.shifts.getOrDefault(j.id, 0));
            e.addProperty("missions", pr.missions.getOrDefault(j.id, 0));
            e.addProperty("canHire", why.isEmpty() && !j.id.equals(pr.job));
            e.addProperty("why", why);
            if (j.delivery != null) {
                e.addProperty("pickups", j.delivery.pickups.size());
                e.addProperty("drops", j.delivery.drops.size());
            }
            if (j.route != null) e.addProperty("route", j.route.points.size());
            if (!gear.defs(j).isEmpty()) e.addProperty("hasGear", true);
            if (j.custom()) {
                e.addProperty("kind", j.kind);
                JobActivity ka = acts.get(j.kind);
                JsonArray sk = new JsonArray();
                if (ka != null) {
                    for (String[] k : ka.stationKinds()) {
                        JsonObject so = new JsonObject();
                        so.addProperty("k", k[0]);
                        so.addProperty("label", k[1]);
                        so.addProperty("n", j.stationList(k[0]).size());
                        sk.add(so);
                    }
                }
                e.add("stations", sk);
            }
            JsonArray ts = new JsonArray();
            for (String t : j.tasks) ts.add(t);
            e.add("tasks", ts);
            FJobDef.Point lp = firstPoint(j);
            if (lp != null) {
                JsonObject lo = new JsonObject();
                lo.addProperty("name", lp.name);
                lo.addProperty("world", lp.world);
                lo.addProperty("x", lp.x);
                lo.addProperty("y", lp.y);
                lo.addProperty("z", lp.z);
                e.add("loc", lo);
            }
            arr.add(e);
            if (why.isEmpty() && !j.id.equals(pr.job)) hireable.add(j);
        }
        o.add("jobs", arr);
        JsonArray hist = new JsonArray();
        long now = System.currentTimeMillis();
        for (int i = pr.history.size() - 1; i >= 0 && hist.size() < 40; i--) {
            FJobsData.Entry en = pr.history.get(i);
            JsonObject h = new JsonObject();
            h.addProperty("ageSec", Math.max(0, (now - en.at) / 1000));
            h.addProperty("type", en.type);
            h.addProperty("job", en.job);
            h.addProperty("text", en.text);
            h.addProperty("money", en.money);
            hist.add(h);
        }
        o.add("history", hist);
        List<FJobDef> rec = new ArrayList<>(hireable);
        Collections.sort(rec, (a, b) -> Double.compare(b.estPay, a.estPay));
        JsonArray ra = new JsonArray();
        for (int i = 0; i < Math.min(3, rec.size()); i++) ra.add(rec.get(i).id);
        o.add("recommended", ra);
        List<FJobDef> pop = new ArrayList<>(jobs.values());
        Collections.sort(pop, (a, b) -> Integer.compare(store.employees(b.id), store.employees(a.id)));
        JsonArray pa = new JsonArray();
        for (int i = 0; i < pop.size() && pa.size() < 3; i++) {
            if (store.employees(pop.get(i).id) > 0) pa.add(pop.get(i).id);
        }
        o.add("popular", pa);
        JsonArray rk = new JsonArray();
        for (Map.Entry<Integer, String> re : ranks().entrySet()) {
            JsonObject ro = new JsonObject();
            ro.addProperty("level", re.getKey());
            ro.addProperty("name", re.getValue());
            rk.add(ro);
        }
        o.add("ranks", rk);
        JsonArray lr = new JsonArray();
        ConfigurationSection lrs = cfg.getConfigurationSection("settings.level-rewards");
        if (lrs != null) {
            List<Integer> lv = new ArrayList<>();
            for (String k : lrs.getKeys(false)) {
                try {
                    lv.add(Integer.parseInt(k));
                } catch (NumberFormatException ignored) {
                    // cheie invalida in config
                }
            }
            Collections.sort(lv);
            for (int k : lv) {
                JsonObject ro = new JsonObject();
                ro.addProperty("level", k);
                ro.addProperty("money", lrs.getDouble(String.valueOf(k)));
                lr.add(ro);
            }
        }
        o.add("levelRewards", lr);
        JsonObject sl = new JsonObject();
        sl.addProperty("used", pr.job.isEmpty() ? 0 : 1);
        sl.addProperty("max", 1);
        o.add("slots", sl);
        send(p, "data", o);
    }

    private void pushToViewers() {
        for (UUID u : new ArrayList<>(viewers)) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || !p.isOnline()) viewers.remove(u);
            else sendData(p, false);
        }
    }

    @Override
    public void msg(Player p, boolean ok, String text) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("text", text);
        send(p, "msg", o);
        if (!plugin.channel().hasMod(p)) p.sendMessage((ok ? "§a" : "§c") + text);
    }

    /** Placeholdere PlaceholderAPI (%flowcity_job%, %flowcity_job_level% ...), doar daca PAPI exista. */
    private void registerPapi() {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return;
        try {
            new JobPlaceholders(plugin, this).register();
            plugin.getLogger().info("FJobs: placeholdere PlaceholderAPI inregistrate (%flowcity_job_*%).");
        } catch (Throwable t) {
            plugin.getLogger().warning("FJobs: PlaceholderAPI gasit, dar inregistrarea a esuat: " + t);
        }
    }

    private void openFor(Player p) {
        openFor(p, null);
    }

    /** Deschide Job Center; cu jobId, deschide direct detaliile acelui job (pentru NPC-uri: fjobs open <jucator> <job>). */
    private void openFor(Player p, String jobId) {
        if (!plugin.channel().hasMod(p)) {
            p.sendMessage("§cJob Center necesita modul FlowCity instalat pe client.");
            return;
        }
        JsonObject o = new JsonObject();
        o.addProperty("page", "home");
        if (jobId != null && jobs.containsKey(jobId.toLowerCase(java.util.Locale.ROOT))) o.addProperty("job", jobId.toLowerCase(java.util.Locale.ROOT));
        send(p, "open", o);
        sendData(p, true);
    }

    // ------------------------------------------------------------------ administrare (din GUI)

    private void admSet(Player p, JsonObject j) {
        if (!isAdmin(p)) {
            msg(p, false, "Nu ai permisiunea de administrare.");
            return;
        }
        if (throttled(p)) return;
        FJobDef jd = jobs.get(str(j, "id", "").toLowerCase(Locale.ROOT));
        String field = str(j, "field", "");
        if (jd == null) {
            msg(p, false, "Job necunoscut.");
            return;
        }
        String base = "jobs." + jd.id + ".";
        switch (field) {
            case "active":
                jd.active = bool(j, "value", jd.active);
                over.set(base + "active", jd.active);
                break;
            case "premium":
                jd.premium = bool(j, "value", jd.premium);
                over.set(base + "premium", jd.premium);
                break;
            case "estPay":
                jd.estPay = clamp(Math.round(num(j, "value", jd.estPay) * 100) / 100.0, 0, 100000);
                over.set(base + "est-pay", jd.estPay);
                break;
            case "estMinutes":
                jd.estMinutes = (int) clamp(integer(j, "value", jd.estMinutes), 1, 600);
                over.set(base + "est-minutes", jd.estMinutes);
                break;
            case "minLevel":
                jd.minLevel = (int) clamp(integer(j, "value", jd.minLevel), 0, 100);
                over.set(base + "min-level", jd.minLevel);
                break;
            case "reqXp":
                jd.reqXp = (long) clamp(num(j, "value", jd.reqXp), 0, 10_000_000);
                over.set(base + "req-xp", jd.reqXp);
                break;
            case "max":
                jd.maxEmployees = (int) clamp(integer(j, "value", jd.maxEmployees), 0, 500);
                over.set(base + "max-employees", jd.maxEmployees);
                break;
            case "payMult":
                jd.payMultiplier = clamp(Math.round(num(j, "value", jd.payMultiplier) * 100) / 100.0, 0, 10);
                over.set(base + "pay-multiplier", jd.payMultiplier);
                break;
            default:
                msg(p, false, "Camp necunoscut.");
                return;
        }
        saveOver();
        plugin.getLogger().info("[fjobs] " + p.getName() + " a setat " + jd.id + "." + field);
        msg(p, true, jd.name + ": " + field + " actualizat.");
        pushToViewers();
    }

    private void admPoint(Player p, JsonObject j) {
        if (!isAdmin(p)) {
            msg(p, false, "Nu ai permisiunea de administrare.");
            return;
        }
        if (throttled(p)) return;
        FJobDef jd = jobs.get(str(j, "id", "").toLowerCase(Locale.ROOT));
        String kind = str(j, "kind", "");
        String op = str(j, "op", "");
        if (jd == null) {
            msg(p, false, "Job necunoscut.");
            return;
        }
        List<FJobDef.Point> list;
        String key;
        if ("pickups".equals(kind) || "drops".equals(kind)) {
            if (!"delivery".equals(jd.activity)) {
                msg(p, false, "Jobul nu foloseste livrari.");
                return;
            }
            ensureDelivery(jd);
            list = "pickups".equals(kind) ? jd.delivery.pickups : jd.delivery.drops;
            key = kind;
        } else if ("route".equals(kind)) {
            if (!"route".equals(jd.activity)) {
                msg(p, false, "Jobul nu foloseste rute.");
                return;
            }
            ensureRoute(jd);
            list = jd.route.points;
            key = "route";
        } else if (jd.custom() && stationKindOk(jd, kind)) {
            list = jd.stations.computeIfAbsent(kind, k -> new ArrayList<>());
            key = "stations." + kind;
        } else {
            msg(p, false, "Tip de punct necunoscut.");
            return;
        }
        if ("add".equals(op)) {
            if (list.size() >= 64) {
                msg(p, false, "Maxim 64 de puncte.");
                return;
            }
            FJobDef.Point pt = new FJobDef.Point();
            String nm = str(j, "name", "").trim().replaceAll("[^\\p{L}\\p{N} _.-]", "");
            if (!nm.isEmpty()) pt.name = nm.substring(0, Math.min(40, nm.length()));
            else if (jd.custom() && key.startsWith("stations.")) pt.name = stationName(jd, kind, Math.max(1, Math.min(99, integer(j, "group", 1))), list);
            else pt.name = "Punct " + (list.size() + 1);
            pt.world = p.getWorld().getName();
            pt.x = p.getLocation().getX();
            pt.y = p.getLocation().getY();
            pt.z = p.getLocation().getZ();
            list.add(pt);
        } else if ("remove".equals(op)) {
            int idx = integer(j, "index", -1);
            if (idx < 0 || idx >= list.size()) {
                msg(p, false, "Index invalid.");
                return;
            }
            list.remove(idx);
        } else if ("pop".equals(op)) {
            if (list.isEmpty()) {
                msg(p, false, "Nu sunt puncte de sters.");
                return;
            }
            list.remove(list.size() - 1);
        } else if ("clear".equals(op)) {
            list.clear();
        } else {
            msg(p, false, "Operatie necunoscuta.");
            return;
        }
        over.set("jobs." + jd.id + "." + key, FJobDef.writePoints(list));
        saveOver();
        routes.clear();
        trips.clear();
        recheck(jd);
        plugin.getLogger().info("[fjobs] " + p.getName() + " " + op + " " + key + " la " + jd.id + " (acum " + list.size() + ")");
        msg(p, true, jd.name + ": " + key + " = " + list.size() + " puncte.");
        pushToViewers();
    }

    /** Numele implicit al unui punct: tipar din fjobs.yml (station-names.<tip>) sau cel implicit; {g} = grupul ales, {n} = numarul in grup. */
    private String stationName(FJobDef jd, String kind, int group, List<FJobDef.Point> list) {
        Map<String, String> def = new HashMap<>();
        def.put("panel", "Tablou {n}");
        def.put("platform", "Cladire {g} - platforma");
        def.put("window", "Cladire {g} - geam {n}");
        def.put("bin", "Ruta {g} - container {n}");
        def.put("truck", "Camion {n}");
        def.put("depot", "Depozit {n}");
        def.put("address", "Adresa {n}");
        def.put("stand", "Statie taxi {n}");
        def.put("destination", "Destinatie {n}");
        def.put("stop", "Linia {g} - statia {n}");
        def.put("bay", "Box {n}");
        def.put("parts", "Magazin piese {n}");
        def.put("spot", "Loc pescuit {n}");
        def.put("market", "Piata {n}");
        def.put("plot", "Lot {n}");
        def.put("zone", "Zona {n}");
        def.put("forest", "Padure {n}");
        def.put("site", "Santier {n}");
        def.put("supply", "Depozit materiale {n}");
        def.put("post", "Oficiu postal {n}");
        def.put("mailbox", "Strada {g} - cutia {n}");
        String pat = jd.cs("station-names." + kind, def.getOrDefault(kind, "Punct {n}"));
        String base = pat.replace("{g}", String.valueOf(group));
        if (!base.contains("{n}")) return base;
        String prefix = base.substring(0, base.indexOf("{n}"));
        int n = 1;
        for (FJobDef.Point q : list) if (q.name.startsWith(prefix)) n++;
        return base.replace("{n}", String.valueOf(n));
    }

    private boolean stationKindOk(FJobDef jd, String kind) {
        JobActivity a = acts.get(jd.kind);
        if (a == null) return false;
        for (String[] k : a.stationKinds()) if (k[0].equals(kind)) return true;
        return false;
    }

    // ------------------------------------------------------------------ panoul jobului + optiuni

    private void openPanel(Player p) {
        FJobsData.Profile pr = prof(p);
        FJobDef jd = pr.job.isEmpty() ? null : jobs.get(pr.job);
        JobActivity a = actOf(jd);
        if (a == null) {
            if (jd == null || gear.defs(jd).isEmpty()) {
                msg(p, false, "Jobul tau nu are panou dedicat.");
                return;
            }
            panelViewers.add(p.getUniqueId());
            sendGenericPanel(p, jd);
            sendProf(p, pr);
            return;
        }
        panelViewers.add(p.getUniqueId());
        sendPanel(p, jd, a);
        sendProf(p, pr);
    }

    /** Panou minimal pentru joburile fara activitate proprie: stare, obiective scurte si echipamentul (gear). */
    private void sendGenericPanel(Player p, FJobDef jd) {
        FJobsData.Profile pr = prof(p);
        JsonObject o = new JsonObject();
        o.addProperty("job", jd.name);
        o.addProperty("status", pr.inShift() ? "in tura" : "in afara turei");
        o.addProperty("level", jobLevel(pr, jd.id));
        JsonArray obj = new JsonArray();
        obj.add(jd.desc == null || jd.desc.isEmpty() ? "Munceste in tura ca sa castigi bani si XP." : jd.desc);
        obj.add("Echipamentul (unelte si consumabile) se cumpara din pagina ECHIPAMENT.");
        o.add("objectives", obj);
        o.add("stats", new JsonArray());
        o.add("buttons", new JsonArray());
        o.add("rewards", new JsonArray());
        o.add("tips", new JsonArray());
        o.addProperty("ready", jd.status() == FJobDef.Status.READY);
        o.addProperty("inShift", pr.inShift());
        o.addProperty("note", jd.statusNote());
        o.add("gear", gear.state(p, jd));
        o.addProperty("admin", isAdmin(p));
        send(p, "panel", o);
    }

    private void sendPanel(Player p, FJobDef jd, JobActivity a) {
        try {
            JsonObject o = a.panel(p, jd);
            o.addProperty("ready", jd.status() == FJobDef.Status.READY);
            o.addProperty("inShift", prof(p).inShift());
            o.addProperty("note", jd.statusNote());
            o.add("gear", gear.state(p, jd));
            o.addProperty("admin", isAdmin(p));
            send(p, "panel", o);
        } catch (RuntimeException ex) {
            actError("panel", jd, ex);
        }
    }

    private void panelAct(Player p, JsonObject j) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        FJobDef jd = pr.job.isEmpty() ? null : jobs.get(pr.job);
        JobActivity a = actOf(jd);
        if (a == null) return;
        if (!pr.inShift()) {
            msg(p, false, "Porneste tura ca sa folosesti aceasta actiune.");
            return;
        }
        try {
            a.action(p, jd, str(j, "act", ""), j);
        } catch (RuntimeException ex) {
            actError("action", jd, ex);
        }
        if (panelViewers.contains(p.getUniqueId())) sendPanel(p, jd, a);
    }

    /** Operatie directa a activitatii (mini-jocuri, cumparaturi): fara retrimiterea panoului, cu limita proprie de ritm. Activitatea valideaza tot. */
    private void jobOp(Player p, JsonObject j) {
        long now = System.currentTimeMillis();
        Long last = lastOp.get(p.getUniqueId());
        if (last != null && now - last < 70) return;
        lastOp.put(p.getUniqueId(), now);
        FJobsData.Profile pr = prof(p);
        FJobDef jd = pr.job.isEmpty() ? null : jobs.get(pr.job);
        String gact = str(j, "act", "");
        if (jd != null && gact.startsWith("gear_")) {
            gearOp(p, jd, gact, j);
            return;
        }
        JobActivity a = actOf(jd);
        if (a == null || !jd.active || creative(p)) return;
        try {
            a.action(p, jd, str(j, "act", ""), j);
        } catch (RuntimeException ex) {
            actError("op", jd, ex);
        }
    }

    /** Cumparare / administrare echipament (gear_buy, gear_admin_price|toggle|required). Validat integral aici. */
    private void gearOp(Player p, FJobDef jd, String act, JsonObject j) {
        if (creative(p)) return;
        String id = str(j, "id", "");
        boolean ok;
        if ("gear_buy".equals(act)) {
            ok = gear.buy(p, jd, id, (int) Math.max(1, Math.min(8, j.has("qty") && j.get("qty").isJsonPrimitive() ? j.get("qty").getAsDouble() : 1)));
        } else if (act.startsWith("gear_admin_")) {
            double v = 0;
            try {
                v = j.has("value") && j.get("value").isJsonPrimitive() ? j.get("value").getAsDouble() : 0;
            } catch (RuntimeException ignored) {
                v = 0;
            }
            ok = gear.admin(p, jd, act.substring("gear_admin_".length()), id, v);
        } else {
            return;
        }
        if (ok || panelViewers.contains(p.getUniqueId())) refreshPanel(p);
    }

    private void panelOpt(Player p, JsonObject j) {
        if (throttled(p)) return;
        FJobsData.Profile pr = prof(p);
        FJobDef jd = pr.job.isEmpty() ? null : jobs.get(pr.job);
        JobActivity a = actOf(jd);
        if (a == null) return;
        try {
            a.setOption(p, jd, str(j, "key", ""), str(j, "value", ""));
        } catch (RuntimeException ex) {
            actError("option", jd, ex);
        }
        if (panelViewers.contains(p.getUniqueId())) sendPanel(p, jd, a);
    }

    // ------------------------------------------------------------------ FJobsApi (folosit de activitati)

    // ------------------------------------------------------------------ API pentru FAdmin (apelat pe thread-ul principal)

    /** Reincarca joburile din fjobs.yml (FAdmin > Editor). */
    public void adminReload() {
        loadAll();
        pushToViewers();
    }

    /** Joburile definite: [id, nume, activ]. */
    public List<String[]> adminJobs() {
        List<String[]> out = new ArrayList<>();
        for (FJobDef j : jobs.values()) out.add(new String[] {j.id, j.name, j.active ? "1" : "0"});
        return out;
    }

    /** Angajatii unui job (include jucatorii offline): [uuid, nume, nivel, xp, castig total pe job, in tura]. */
    public List<String[]> adminEmployees(String jobId) {
        List<String[]> out = new ArrayList<>();
        for (FJobsData.Profile pr : store.all()) {
            if (!jobId.equals(pr.job)) continue;
            Long xp = pr.xp.get(jobId);
            Double earned = pr.earned.get(jobId);
            out.add(new String[] {pr.uuid.toString(), pr.name, String.valueOf(jobLevel(pr, jobId)), String.valueOf(xp == null ? 0 : xp),
                String.valueOf(Math.round((earned == null ? 0 : earned) * 100.0) / 100.0), pr.inShift() ? "1" : "0"});
        }
        out.sort((a, b) -> Integer.compare(Integer.parseInt(b[2]), Integer.parseInt(a[2])));
        return out;
    }

    /** Jobul curent al unui jucator ("" = niciunul), sau null daca nu are profil. */
    public String adminJobOf(UUID u) {
        FJobsData.Profile pr = store.peek(u);
        return pr == null ? null : pr.job;
    }

    /** Progresul unui jucator: pe job [id, nume, nivel, xp, castig, ture, misiuni]. */
    public List<String[]> adminProgress(UUID u) {
        List<String[]> out = new ArrayList<>();
        FJobsData.Profile pr = store.peek(u);
        if (pr == null) return out;
        for (FJobDef j : jobs.values()) {
            Long xp = pr.xp.get(j.id);
            if (xp == null && !j.id.equals(pr.job)) continue;
            Double e = pr.earned.get(j.id);
            Integer sh = pr.shifts.get(j.id);
            Integer mi = pr.missions.get(j.id);
            out.add(new String[] {j.id, j.name, String.valueOf(jobLevel(pr, j.id)), String.valueOf(xp == null ? 0 : xp),
                String.valueOf(Math.round((e == null ? 0 : e) * 100.0) / 100.0), String.valueOf(sh == null ? 0 : sh), String.valueOf(mi == null ? 0 : mi)});
        }
        return out;
    }

    /** Muta un jucator la alt job (sau "" = concediat). Nu tine cont de cooldown / tura. Intoarce null daca a mers, altfel motivul. */
    public String adminSetJob(UUID u, String name, String jobId, String by) {
        FJobDef j = jobId.isEmpty() ? null : jobs.get(jobId.toLowerCase(Locale.ROOT));
        if (!jobId.isEmpty() && j == null) return "Job necunoscut.";
        FJobsData.Profile pr = store.get(u, name);
        if (jobId.equals(pr.job)) return "Are deja acest job.";
        if (!pr.job.isEmpty()) {
            FJobDef old = jobs.get(pr.job);
            store.addHistory(pr, "quit", pr.job, "Mutat de staff (" + by + ") de la " + (old == null ? pr.job : old.name), 0);
        }
        pr.shiftStart = 0;
        pr.shiftEarned = 0;
        pr.shiftXp = 0;
        pr.shiftMissions = 0;
        pr.job = jobId.isEmpty() ? "" : j.id;
        pr.changedAt = System.currentTimeMillis();
        pr.dirty = true;
        trips.remove(u);
        routes.remove(u);
        if (j != null) store.addHistory(pr, "hire", j.id, "Angajat de staff (" + by + ") ca " + j.name, 0);
        Player on = Bukkit.getPlayer(u);
        if (on != null) sendData(on, false);
        return null;
    }

    /** Seteaza nivelul (gradul) unui jucator la un job: xp-ul devine minimul nivelului. Intoarce nivelul vechi sau -1 daca jobul nu exista. */
    public int adminSetLevel(UUID u, String name, String jobId, int level) {
        FJobDef j = jobs.get(jobId.toLowerCase(Locale.ROOT));
        if (j == null) return -1;
        FJobsData.Profile pr = store.get(u, name);
        int old = jobLevel(pr, j.id);
        int lv = Math.max(1, Math.min(maxLevel(), level));
        long xp = 0;
        for (int i = 1; i < lv; i++) xp += HypeMath.xpForLevel(i, xpBase(), xpGrowth());
        pr.xp.put(j.id, xp);
        pr.dirty = true;
        store.addHistory(pr, "level", j.id, "Nivel setat de staff: " + lv, 0);
        Player on = Bukkit.getPlayer(u);
        if (on != null) sendData(on, false);
        return old;
    }

    @Override
    public FlowCityBridge plugin() {
        return plugin;
    }

    @Override
    public YamlConfiguration cfg() {
        return cfg;
    }

    @Override
    public java.util.Random rnd() {
        return rnd;
    }

    @Override
    public int jobLevel(Player p, String jobId) {
        return jobLevel(prof(p), jobId);
    }

    @Override
    public double pay(Player p, FJobDef jd, double rawPay, long rawXp, boolean mission) {
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        if (pr == null || !pr.inShift() || !jd.id.equals(pr.job) || !jd.active) return -1;
        if (pr.pausedAt > 0) return -1;   // in pauza nu se plateste nimic (HUD-ul arata PAUZA)
        if (!mission && rawPay > 0 && jd.limitPerMinute > 0) {
            long now = System.currentTimeMillis();
            RateWindow w = rates.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>()).computeIfAbsent(jd.id, k -> new RateWindow(jd.limitPerMinute, 60_000L));
            if (!w.tryAcquire(now)) {
                if (w.firstBlock()) p.sendMessage("§eAi atins limita de castig pe minut pentru acest job. Mai asteapta putin.");
                return -1;
            }
        }
        return payOut(p, pr, jd, Math.max(0, rawPay), Math.max(0, rawXp), mission);
    }

    private boolean holdDeposit;

    @Override
    public double payHeld(Player p, FJobDef jd, double rawPay, long rawXp, boolean mission) {
        holdDeposit = true;
        try {
            return pay(p, jd, rawPay, rawXp, mission);
        } finally {
            holdDeposit = false;
        }
    }

    @Override
    public double held(Player p, FJobDef jd) {
        return counter(p, jd.id + ".held") / 100.0;
    }

    @Override
    public double claimHeld(Player p, FJobDef jd, boolean bank) {
        long c = counter(p, jd.id + ".held");
        if (c <= 0) return 0;
        addCounter(p, jd.id + ".held", -c);
        double amt = c / 100.0;
        if (bank) plugin.money().deposit(p.getUniqueId(), amt);
        else plugin.money().depositBills(p, amt);
        return amt;
    }

    @Override
    public List<FJobDef.Point> stations(FJobDef jd, String kind) {
        return jd.stationList(kind);
    }

    @Override
    public void toast(Player p, String title, String text) {
        plugin.notifications().send(p, NotifyModule.Type.JOB, title, text);
    }

    @Override
    public void hud(Player p, JsonObject hud) {
        send(p, "hud", hud);
    }

    @Override
    public void gps(Player p, FJobDef.Point pt) {
        if (pt != null) gpsTo(p, pt.x, pt.z, pt.name);
    }

    @Override
    public boolean isPlaced(Block b) {
        return placed.contains(PlacedSet.key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()), System.currentTimeMillis());
    }

    @Override
    public Challenges challenges() {
        return challenges;
    }

    @Override
    public String opt(Player p, FJobDef jd, String key, String def) {
        String v = prof(p).opts.get(jd.id + "." + key);
        return v == null ? def : v;
    }

    @Override
    public void setOpt(Player p, FJobDef jd, String key, String value) {
        FJobsData.Profile pr = prof(p);
        pr.opts.put(jd.id + "." + key, value);
        pr.dirty = true;
    }

    @Override
    public long counter(Player p, String key) {
        Long v = prof(p).counters.get(key);
        return v == null ? 0 : v;
    }

    @Override
    public void addCounter(Player p, String key, long delta) {
        FJobsData.Profile pr = prof(p);
        long v = Math.max(0, pr.counters.getOrDefault(key, 0L) + delta);
        if (v == 0) pr.counters.remove(key);
        else pr.counters.put(key, v);
        pr.dirty = true;
    }

    @Override
    public void clearCounters(Player p, String prefix) {
        FJobsData.Profile pr = prof(p);
        pr.counters.keySet().removeIf(k -> k.startsWith(prefix));
        pr.dirty = true;
    }

    @Override
    public boolean isAdmin(Player p) {
        return p.hasPermission(PERM_ADMIN);
    }

    @Override
    public JsonObject jobInfo(Player p) {
        return profJson(p, prof(p));
    }

    @Override
    public void setConf(FJobDef jd, String path, Object value) {
        if (jd == null || jd.conf == null || path == null) return;
        jd.conf.set(path, value);
        over.set("jobs." + jd.id + ".conf." + path, value);
        saveOver();
        recheck(jd);
        pushToViewers();
    }

    @Override
    public FJobDef working(Player p) {
        return customJob(p);
    }

    @Override
    public void refreshPanel(Player p) {
        if (!panelViewers.contains(p.getUniqueId())) return;
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        FJobDef jd = pr == null || pr.job.isEmpty() ? null : jobs.get(pr.job);
        JobActivity a = actOf(jd);
        if (a != null) sendPanel(p, jd, a);
        else if (jd != null && !gear.defs(jd).isEmpty()) sendGenericPanel(p, jd);
    }

    // ------------------------------------------------------------------ comenzi (doar deschiderea; administrarea e in GUI)

    private void registerCommands() {
        Commands.register(plugin, "fjobs", PERM_USE, (s, c, l, a) -> {
            if (a.length >= 2 && "open".equalsIgnoreCase(a[0])) {   // pentru NPC-uri: /npc command add fjobs open <p> -c
                if (s instanceof Player && !s.hasPermission(PERM_ADMIN)) {
                    s.sendMessage("§cNu ai permisiunea.");
                    return true;
                }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) {
                    s.sendMessage("§cJucator offline.");
                    return true;
                }
                openFor(t, a.length >= 3 ? a[2] : null);
                return true;
            }
            if (!(s instanceof Player)) {
                s.sendMessage("Doar jucatorii pot deschide Job Center. NPC: fjobs open <jucator> [job]");
                return true;
            }
            openFor((Player) s);
            return true;
        }, (s, c, l, a) -> a.length == 1 ? Commands.filter(Arrays.asList("open"), a[0]) : new ArrayList<String>(), "job", "joburi");
    }

    // ------------------------------------------------------------------ ciclu de viata jucator

    @Override
    public void onClientReady(Player p) {
        prof(p);
    }

    @Override
    public void onQuit(Player p) {
        viewers.remove(p.getUniqueId());
        trips.remove(p.getUniqueId());
        routes.remove(p.getUniqueId());
        rates.remove(p.getUniqueId());
        lastAction.remove(p.getUniqueId());
        warnedLevel.remove(p.getUniqueId());
        panelViewers.remove(p.getUniqueId());
        lastOp.remove(p.getUniqueId());
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        if (pr != null) {
            if (pr.inShift()) closeShift(p, pr, false, null);
            pr.loadedOnline = false;
        }
        for (JobActivity a : acts.values()) {
            try {
                a.quit(p);
            } catch (RuntimeException ex) {
                actError("quit", null, ex);
            }
        }
        if (challenges != null) challenges.drop(p);
    }

    public static JsonObject hud(Player p) {
        FJobsModule m = instance;
        return m == null ? null : m.hudInfo(p);
    }

    /** Pentru HUD (HypeModule): jobul, nivelul si XP-ul curent al jucatorului, sau null daca nu are job. */
    public JsonObject hudInfo(Player p) {
        if (store == null) return null;
        FJobsData.Profile pr = store.peek(p.getUniqueId());
        if (pr == null || pr.job.isEmpty()) return null;
        FJobDef j = jobs.get(pr.job);
        if (j == null) return null;
        int lvl = jobLevel(pr, j.id);
        long total = pr.xp.getOrDefault(j.id, 0L);
        JsonObject o = new JsonObject();
        o.addProperty("job", j.name);
        o.addProperty("level", lvl);
        o.addProperty("xp", HypeMath.xpIntoLevel(total, xpBase(), xpGrowth(), maxLevel()));
        o.addProperty("xpNeed", lvl >= maxLevel() ? 0 : HypeMath.xpForLevel(lvl, xpBase(), xpGrowth()));
        return o;
    }
}
