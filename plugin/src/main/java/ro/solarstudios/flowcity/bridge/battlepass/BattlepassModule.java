package ro.solarstudios.flowcity.bridge.battlepass;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import ro.solarstudios.flowcity.bridge.battlepass.BattlepassRules.Rarity;
import ro.solarstudios.flowcity.bridge.notify.NotifyAction;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.claims.ClaimStore;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.eadmin.FAdminLevel;
import ro.solarstudios.flowcity.bridge.eadmin.FAdminModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.module.Modules;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;

/**
 * Battlepass 2.0: sezoane cu perioada si numar de niveluri, doua trasee de recompense (FREE si PREMIUM),
 * misiuni zilnice si saptamanale al caror progres vine din evenimente REALE (joburi FJobs, kilometri condusi,
 * alimentari, cumparaturi, telefon) si editor de administrare in GUI.
 * Progresul si recompensele revendicate se salveaza in battlepass-data.yml, pe sezon; configurarea in battlepass.yml.
 * Ce nu incape in inventar ajunge in {@link ClaimStore}, deci nu se pierde si nu se poate dubla.
 */
public final class BattlepassModule extends JsonModule {
    private static BattlepassModule instance;

    /** Setari generale (battlepass.yml); sezonul, recompensele si misiunile stau in fisiere proprii. */
    private YamlConfiguration cfg;
    private YamlConfiguration seasons;
    private YamlConfiguration rewards;
    private YamlConfiguration missions;
    private YamlConfiguration perms;
    private YamlConfiguration data;
    private ProgressStore store;
    private File dataFile;
    private boolean dirty;
    private ClaimStore claims;
    private final BattlepassRules.AntiFarm antiFarm = new BattlepassRules.AntiFarm();

    /** Tipurile de misiune care au o sursa reala de progres. */
    private static final String MISSION_TYPES = "missions|actions|earn|xp|hours|drive|fuel|shop|phone|taxi|repair|ems|police|shift|news|event";
    /** Tipurile de recompensa care chiar pot fi acordate. */
    private static final List<String> REWARD_TYPES = java.util.Arrays.asList("money", "bank", "item", "fcitem", "xp", "command", "badge");

    /** Tipurile de misiune legate de joburile de roleplay (a treia categorie din Centrul de misiuni). */
    private static final java.util.Set<String> ROLEPLAY = new java.util.HashSet<String>(java.util.Arrays.asList(
        "taxi", "repair", "ems", "police", "shift", "news", "event", "missions", "actions"));

    private static final class Obj {
        String id;
        String type;
        String job;
        long target;
        int xp;
        String label;
    }

    @Override
    public String id() {
        return "battlepass";
    }

    @Override
    protected void onEnable() {
        instance = this;
        loadConfigs();
        claims = new ClaimStore(plugin);
        dataFile = new File(plugin.getDataFolder(), "battlepass-data.yml");
        store = ProgressStore.load(dataFile);
        data = store.raw();
        on("open", (p, j) -> sendState(p));
        on("claim", (p, j) -> {
            if (usable(p)) claim(p, integer(j, "level", 0), str(j, "track", "free"));
        });
        on("claimAll", (p, j) -> {
            if (usable(p)) claimAll(p);
        });
        on("claimStored", (p, j) -> {
            if (usable(p)) claims.claimAll(p, "battlepass", () -> sendState(p));
        });
        on("buyPremium", (p, j) -> {
            if (usable(p)) buyPremium(p, bool(j, "confirm", false));
        });
        on("preview", (p, j) -> {
            if (can(p, "admin")) sendState(p, Math.max(0, Math.min(maxLevel(), integer(j, "level", 0))), bool(j, "premium", false));
        });
        on("admin", (p, j) -> {
            if (can(p, "players") || can(p, "xp") || can(p, "premium") || admin(p)) sendAdmin(p);
        });
        on("admin_event", this::adminEvent);
        on("admin_season", this::adminSeason);
        on("admin_reward", this::adminReward);
        on("admin_mission", this::adminMission);
        on("admin_players", this::adminPlayers);
        on("admin_xp", this::adminXp);
        on("admin_premium", this::adminPremium);
        Commands.permission(node("use"), "Foloseste Battle Pass", PermissionDefault.TRUE);
        Commands.permission(node("admin"), "Editeaza battlepass-ul (sezoane, recompense, misiuni)", PermissionDefault.OP);
        Commands.permission(node("players"), "Vede progresul jucatorilor in Battle Pass", PermissionDefault.OP);
        Commands.permission(node("xp"), "Acorda / corecteaza XP Battle Pass", PermissionDefault.OP);
        Commands.permission(node("premium"), "Administreaza Premium Battle Pass", PermissionDefault.OP);
        registerDriveCommand();
        Bukkit.getScheduler().runTaskTimer(plugin, this::flush, 20L * 60, 20L * 60);
        Bukkit.getScheduler().runTaskTimer(plugin, this::hoursTick, 20L * 60, 20L * 60);
    }

    @Override
    public void disable() {
        flush();
        instance = null;
    }

    @Override
    public void onClientReady(Player p) {
        sendState(p);
    }

    private void flush() {
        if (!dirty && !store.dirty()) return;
        dirty = false;
        store.touch();
        try {
            store.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Battlepass: nu pot salva progresul: " + e);
        }
    }

    private void saveCfg() {
        ModConfig.save(cfg, plugin, "battlepass");
        ModConfig.save(seasons, plugin, "battlepass-seasons");
        ModConfig.save(rewards, plugin, "battlepass-rewards");
        ModConfig.save(missions, plugin, "battlepass-missions");
    }

    private static final String[][] SPLIT = {{"battlepass-seasons", "season"}, {"battlepass-rewards", "rewards"}, {"battlepass-missions", "daily", "weekly"}};

    /**
     * Incarca configurarea din fisierele separate. Un battlepass.yml vechi (cu sezon/recompense/misiuni in el) e migrat o singura data
     * in fisierele noi; progresul (battlepass-data.yml) nu se atinge.
     */
    private void loadConfigs() {
        File base = new File(plugin.getDataFolder(), "battlepass.yml");
        if (base.exists()) {
            YamlConfiguration legacy = YamlConfiguration.loadConfiguration(base);
            boolean migrated = false;
            for (String[] sp : SPLIT) {
                File nf = new File(plugin.getDataFolder(), sp[0] + ".yml");
                if (nf.exists()) continue;
                YamlConfiguration out = new YamlConfiguration();
                boolean any = false;
                for (int i = 1; i < sp.length; i++) {
                    if (legacy.contains(sp[i])) {
                        out.set(sp[i], legacy.get(sp[i]));
                        any = true;
                    }
                }
                if (any) {
                    try {
                        out.save(nf);
                        migrated = true;
                    } catch (IOException e) {
                        plugin.getLogger().warning("Battlepass: migrare " + sp[0] + " esuata: " + e);
                    }
                }
            }
            if (migrated) {
                for (String[] sp : SPLIT) for (int i = 1; i < sp.length; i++) legacy.set(sp[i], null);
                try {
                    legacy.save(base);
                } catch (IOException e) {
                    plugin.getLogger().warning("Battlepass: nu pot curata battlepass.yml: " + e);
                }
                plugin.getLogger().info("Battlepass: configurarea veche a fost mutata in battlepass-seasons/rewards/missions.yml (progresul e neatins).");
            }
        }
        cfg = ModConfig.load(plugin, "battlepass");
        seasons = ModConfig.load(plugin, "battlepass-seasons");
        rewards = ModConfig.load(plugin, "battlepass-rewards");
        missions = ModConfig.load(plugin, "battlepass-missions");
        perms = ModConfig.load(plugin, "battlepass-permissions");
    }

    /** Numele nodului de permisiune (configurabil in battlepass-permissions.yml). */
    private String node(String key) {
        String v = perms == null ? null : perms.getString("nodes." + key);
        return v == null || v.trim().isEmpty() ? "flowcity.battlepass." + key : v.trim();
    }

    /** Permisiunea de folosire (implicit toti jucatorii) + sistemul pornit. */
    private boolean usable(Player p) {
        if (!enabled()) return false;
        if (p.isOp() || p.hasPermission(node("use"))) return true;
        plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Nu ai permisiunea (" + node("use") + ").");
        return false;
    }

    private boolean canAdmin(Player p) {
        return p.isOp() || p.hasPermission(node("admin"));
    }

    private boolean can(Player p, String key) {
        return canAdmin(p) || p.hasPermission(node(key));
    }

    // ------------------------------------------------------------------ sezon si config

    private boolean enabled() {
        return cfg.getBoolean("enabled", true);
    }

    private String seasonId() {
        String s = seasons.getString("season.id", "s1");
        return s == null || s.trim().isEmpty() ? "s1" : s.trim();
    }

    /** Numarul sezonului: setat in config sau cifrele din id (s3 -> 3). */
    private int seasonNo() {
        int n = seasons.getInt("season.number", 0);
        if (n > 0) return n;
        String digits = seasonId().replaceAll("[^0-9]", "");
        try {
            return digits.isEmpty() ? 1 : Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private String seasonName() {
        return seasons.getString("season.name", "Sezonul 1");
    }

    private int xpPerLevel() {
        return Math.max(10, Math.min(100000, seasons.getInt("season.xp-per-level", cfg.getInt("xp-per-level", 100))));
    }

    private int maxLevel() {
        return Math.max(1, Math.min(200, seasons.getInt("season.levels", cfg.getInt("max-level", 30))));
    }

    private double premiumCost() {
        return Math.max(0, seasons.getDouble("season.premium-cost", 50000));
    }

    private ZoneId zone() {
        try {
            return ZoneId.of(cfg.getString("timezone", "Europe/Bucharest"));
        } catch (RuntimeException e) {
            return ZoneId.of("Europe/Bucharest");
        }
    }

    private LocalDate dateOf(String key) {
        String v = seasons.getString("season." + key, "");
        if (v == null || v.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(v.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Sezonul e in desfasurare? In afara perioadei progresul se opreste, dar recompensele deja deblocate se pot lua. */
    /** Sezon publicat si in perioada lui (progresul si cumpararea merg doar atunci). */
    private boolean seasonRunning() {
        if (!BattlepassRules.progressAllowed(status(), true)) return false;
        LocalDate now = LocalDate.now(zone());
        LocalDate s = dateOf("start");
        LocalDate e = dateOf("end");
        if (s != null && now.isBefore(s)) return false;
        return e == null || !now.isAfter(e);
    }

    private String dayKey() {
        return BattlepassRules.dayKey(LocalDate.now(zone()));
    }

    private String weekKey() {
        return BattlepassRules.weekKey(LocalDate.now(zone()));
    }

    private List<Obj> pool(String section) {
        List<Obj> out = new ArrayList<>();
        for (Map<?, ?> m : missions.getMapList(section)) {
            try {
                Obj o = new Obj();
                o.id = String.valueOf(m.get("id"));
                o.type = String.valueOf(m.get("type")).toLowerCase(Locale.ROOT);
                o.job = m.get("job") == null ? "" : String.valueOf(m.get("job"));
                o.target = Math.max(1, Long.parseLong(String.valueOf(m.get("target"))));
                o.xp = Math.max(0, Integer.parseInt(String.valueOf(m.get("xp"))));
                o.label = m.get("label") == null ? o.id : String.valueOf(m.get("label"));
                if (!o.type.matches(MISSION_TYPES)) continue;
                out.add(o);
            } catch (RuntimeException ignored) {
                // intrare invalida in config: o sar
            }
        }
        return out;
    }

    /** Aceleasi obiective pentru toti jucatorii in aceeasi zi/saptamana (seed = cheia perioadei). */
    private List<Obj> pick(String section, String key, int count) {
        List<Obj> all = pool(section);
        Collections.sort(all, (a, b) -> a.id.compareTo(b.id));
        Collections.shuffle(all, new Random(key.hashCode() * 31L + section.hashCode()));
        return new ArrayList<>(all.subList(0, Math.min(Math.max(0, count), all.size())));
    }

    private List<Obj> daily() {
        return pick("daily", dayKey(), cfg.getInt("daily-count", 3));
    }

    private List<Obj> weekly() {
        return pick("weekly", weekKey(), cfg.getInt("weekly-count", 3));
    }

    // ------------------------------------------------------------------ date jucator (pe sezon)

    private String base(UUID u) {
        return "players." + u + "." + seasonId() + ".";
    }

    /** Reseteaza progresul perioadei cand s-a schimbat ziua / saptamana. */
    private void rollover(UUID u) {
        String b = base(u);
        if (!dayKey().equals(data.getString(b + "dayKey", ""))) {
            data.set(b + "dayKey", dayKey());
            data.set(b + "day", null);
            dirty = true;
        }
        if (!weekKey().equals(data.getString(b + "weekKey", ""))) {
            data.set(b + "weekKey", weekKey());
            data.set(b + "week", null);
            dirty = true;
        }
    }

    private int levelOf(long xp) {
        return BattlepassRules.levelOf(xp, xpPerLevel(), maxLevel());
    }

    private boolean premium(UUID u) {
        return data.getBoolean(base(u) + "premium", false);
    }

    // ------------------------------------------------------------------ surse reale de progres

    /** Apelat din FJobsModule.payOut la fiecare actiune platita in tura. */
    public static void progress(Player p, String jobId, boolean mission, double pay, long xp) {
        if (instance != null && instance.enabled()) instance.apply(p, jobId, mission, pay, xp, 0, 0, 0, 0, 0, "");
    }

    /** Metri condusi, raportati de mod prin comanda de consola {@code fcbp drive}. */
    public static void drove(Player p, long meters) {
        if (instance != null && instance.enabled() && meters > 0) instance.apply(p, "", false, 0, 0, 0, meters, 0, 0, 0, "");
    }

    /** Litri alimentati la benzinarie (apelat din CarsModule dupa plata). */
    public static void fueled(Player p, long liters) {
        if (instance != null && instance.enabled() && liters > 0) instance.apply(p, "", false, 0, 0, 0, 0, liters, 0, 0, "");
    }

    /** O cumparatura din magazin. */
    public static void bought(Player p, int items) {
        if (instance != null && instance.enabled() && items > 0) instance.apply(p, "", false, 0, 0, 0, 0, 0, items, 0, "");
    }

    /** Telefonul a fost deschis. */
    public static void phoneUsed(Player p) {
        if (instance != null && instance.enabled()) instance.apply(p, "", false, 0, 0, 0, 0, 0, 0, 1, "");
    }

    /**
     * O activitate RP reala dintr-un alt sistem (cursa de taxi incasata, reparatie, interventie EMS, tura incheiata, stire publicata...).
     * Se numara o singura data pe apel, cu pauza si plafon zilnic pe tip (battlepass-missions.yml, sectiunea anti-farm).
     */
    public static void activity(Player p, String type) {
        if (instance != null && instance.enabled() && p != null && type != null) instance.act(p, type.toLowerCase(Locale.ROOT));
    }

    private void act(Player p, String type) {
        if (!seasonRunning() || !hasType(type)) return;
        long cd = missions.getLong("anti-farm." + type + ".cooldown-seconds", defaultCooldown(type)) * 1000L;
        int cap = missions.getInt("anti-farm." + type + ".daily-cap", defaultCap(type));
        if (!antiFarm.allow(p.getUniqueId(), type, System.currentTimeMillis(), cd, cap, dayKey())) return;
        apply(p, "", false, 0, 0, 0, 0, 0, 0, 0, type);
    }

    private static long defaultCooldown(String type) {
        switch (type) {
            case "taxi": return 90;
            case "repair": return 30;
            case "ems": return 30;
            case "police": return 60;
            case "shift": return 600;
            case "news": return 120;
            default: return 0;
        }
    }

    private static int defaultCap(String type) {
        switch (type) {
            case "taxi": return 20;
            case "repair": return 30;
            case "ems": return 30;
            case "police": return 20;
            case "shift": return 6;
            case "news": return 10;
            case "event": return 3;
            default: return 0;
        }
    }

    /** Minute lucrate: la fiecare minut, pentru jucatorii aflati in tura. */
    private void hoursTick() {
        if (!enabled() || !seasonRunning()) return;
        if (!hasType("hours")) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ro.solarstudios.flowcity.bridge.fjobs.FJobsModule.inShift(p)) apply(p, "", false, 0, 0, 1, 0, 0, 0, 0, "");
        }
    }

    private boolean hasType(String type) {
        for (Obj o : daily()) if (o.type.equals(type)) return true;
        for (Obj o : weekly()) if (o.type.equals(type)) return true;
        return false;
    }

    /** XP de battlepass din alta sursa (ex. premiu la roata). Intoarce false daca sistemul e oprit. */
    public static boolean grantXp(Player p, int xp, String why) {
        if (instance == null || !instance.enabled() || xp <= 0) return false;
        instance.addXp(p, xp, why);
        instance.dirty = true;
        instance.sendState(p);
        return true;
    }

    /** Niveluri intregi de battlepass (se traduc in XP-ul necesar). */
    public static boolean grantLevels(Player p, int levels, String why) {
        if (instance == null || !instance.enabled() || levels <= 0) return false;
        return grantXp(p, levels * instance.xpPerLevel(), why);
    }

    /** XP-ul necesar unui nivel, pentru etichetele altor sisteme. */
    public static int xpForOneLevel() {
        return instance == null ? 100 : instance.xpPerLevel();
    }

    private void apply(Player p, String jobId, boolean mission, double pay, long xp,
                       long minutes, long meters, long liters, long items, long phone, String act) {
        if (!seasonRunning()) return;
        UUID u = p.getUniqueId();
        rollover(u);
        boolean changed = false;
        changed |= applyTo(p, "day", daily(), jobId, mission, pay, xp, minutes, meters, liters, items, phone, act);
        changed |= applyTo(p, "week", weekly(), jobId, mission, pay, xp, minutes, meters, liters, items, phone, act);
        if (changed) {
            dirty = true;
            sendState(p);
        }
    }

    private boolean applyTo(Player p, String store, List<Obj> objs, String jobId, boolean mission, double pay, long xp,
                            long minutes, long meters, long liters, long items, long phone, String act) {
        boolean changed = false;
        String b = base(p.getUniqueId()) + store + ".";
        for (Obj o : objs) {
            if (!o.job.isEmpty() && !o.job.equalsIgnoreCase(jobId)) continue;
            if (data.getBoolean(b + o.id + ".done", false)) continue;
            long add;
            switch (o.type) {
                case "missions":
                    add = mission ? 1 : 0;
                    break;
                case "actions":
                    add = jobId.isEmpty() ? 0 : 1;
                    break;
                case "earn":
                    add = Math.round(pay);
                    break;
                case "hours":
                    add = minutes;
                    break;
                case "drive":
                    add = meters;
                    break;
                case "fuel":
                    add = liters;
                    break;
                case "shop":
                    add = items;
                    break;
                case "phone":
                    add = phone;
                    break;
                case "xp":
                    add = Math.max(0, xp);
                    break;
                default:
                    // taxi / repair / ems / police / shift / news / event: o activitate = 1, doar daca vine exact acel tip
                    add = !act.isEmpty() && act.equals(o.type) ? 1 : 0;
                    break;
            }
            if (add <= 0) continue;
            long now = Math.min(o.target, data.getLong(b + o.id + ".n", 0) + add);
            data.set(b + o.id + ".n", now);
            changed = true;
            if (now >= o.target) {
                data.set(b + o.id + ".done", true);
                ro.solarstudios.flowcity.bridge.notify.NotifyApi.send(p, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.BP_MISSION, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio.NORMAL, "Misiune terminata", o.label + " (+" + o.xp + " XP)", ro.solarstudios.flowcity.bridge.notify.NotifyAction.open("battlepass", "Deschide Battle Pass"));
                addXp(p, o.xp, o.label);
            }
        }
        return changed;
    }

    private BattlepassRules.SeasonStatus status() {
        return BattlepassRules.parseStatus(seasons.getString("season.status", "published"));
    }

    private String theme() {
        String t = seasons.getString("season.theme", "aurora");
        return t == null || t.isEmpty() ? "aurora" : t;
    }

    private List<Integer> specialLevels() {
        List<Integer> l = seasons.getIntegerList("season.special-levels");
        if (l.isEmpty() && !seasons.contains("season.special-levels")) return java.util.Arrays.asList(10, 25, 50);
        List<Integer> out = new ArrayList<Integer>();
        for (Integer v : l) if (v != null && v >= 1 && v <= maxLevel()) out.add(v);
        return out;
    }

    /** Jucatorii normali nu vad si nu progreseaza intr-un sezon draft; staff-ul cu drept de admin il poate previzualiza. */
    private boolean seasonVisibleTo(Player p) {
        return BattlepassRules.playersCanSee(status()) || can(p, "admin");
    }

    private boolean progressOpen() {
        return seasonRunning();
    }

    private Rarity rarityOf(int level, String track) {
        ConfigurationSection r = rewardSec(level, track);
        if (r == null) return Rarity.COMMON;
        Boolean flag = r.contains("rare") ? Boolean.valueOf(r.getBoolean("rare")) : null;
        return BattlepassRules.rarityOf(r.getString("rarity", ""), flag, r.getString("type", "money"),
            r.getDouble("amount", r.getDouble("money", 0)), rewards.getDouble("rare-from-amount", 20000));
    }

    /** Notificare de recompensa disponibila, o singura data pe nivel atins (anti-repetare, persistent). */
    private void notifyRewards(Player p, int level) {
        UUID u = p.getUniqueId();
        String k = base(u) + "notified_level";
        int last = data.getInt(k, 0);
        int n = claimableNow(u, seasonId(), level).size();
        if (!BattlepassRules.shouldNotifyReward(last, level, n)) return;
        data.set(k, level);
        store.touch();
        NotifyApi.send(p, NotifyCategory.BP_REWARD, NotifyCategory.Prio.IMPORTANT, "Recompensă disponibilă",
            n == 1 ? "Ai o recompensă de colectat în Battle Pass." : "Ai " + n + " recompense de colectat în Battle Pass.",
            NotifyAction.open("battlepass", "Colectează"));
    }

    private void addXp(Player p, int xp, String why) {
        String k = base(p.getUniqueId()) + "xp";
        long before = data.getLong(k, 0);
        long after = before + xp;
        data.set(k, after);
        ro.solarstudios.flowcity.bridge.notify.NotifyApi.send(p, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.BP_XP, ro.solarstudios.flowcity.bridge.notify.NotifyCategory.Prio.LOW, "Battlepass +" + xp + " XP", why);
        int lb = levelOf(before);
        int la = levelOf(after);
        if (la > lb) {
            NotifyApi.send(p, NotifyCategory.BP_LEVEL, NotifyCategory.Prio.IMPORTANT, "Battle Pass nivel " + la,
                "Ai avansat la nivelul " + la + ".", NotifyAction.open("battlepass", "Deschide"));
            notifyRewards(p, la);
            JsonObject ev = new JsonObject();
            ev.addProperty("from", lb);
            ev.addProperty("to", la);
            JsonArray sp = new JsonArray();
            for (int l : specialLevels()) if (l > lb && l <= la) sp.add(l);
            ev.add("special", sp);
            send(p, "levelup", ev);
        }
    }

    // ------------------------------------------------------------------ premium

    private void buyPremium(Player p, boolean confirm) {
        UUID u = p.getUniqueId();
        if (!confirm) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Confirma achizitia din meniul Battle Pass.");
            return;
        }
        if (!seasonRunning()) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Sezonul nu e in desfasurare.");
            return;
        }
        if (premium(u)) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Ai deja pass-ul premium in acest sezon.");
            return;
        }
        if (!seasons.getBoolean("season.premium-buyable", true)) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Pass-ul premium nu se poate cumpara acum.");
            return;
        }
        double cost = premiumCost();
        if (cost > 0) {
            if (plugin.money().balance(u) < cost) {
                plugin.notifications().send(p, NotifyModule.Type.BAD, "Fonduri insuficiente",
                    "Pass-ul premium costa " + (long) cost + "$ (cash).");
                return;
            }
            if (!plugin.money().withdraw(u, cost)) {
                plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Plata nu a reusit.");
                return;
            }
            plugin.service().logTransaction(u, "BP_PREMIUM", -cost, "BATTLEPASS", p.getWorld().getName());
        }
        store.setPremium(u, seasonId(), true);
        store.addPurchase(u, seasonId(), System.currentTimeMillis(), cost, "BUY", seasonName());
        flush();
        NotifyApi.send(p, NotifyCategory.BP_SEASON, NotifyCategory.Prio.IMPORTANT, "Premium activat",
            "Ai deblocat traseul premium pentru " + seasonName() + ".", NotifyAction.open("battlepass", "Vezi recompensele"));
        notifyRewards(p, levelOf(store.xp(u, seasonId())));
        sendState(p);
    }

    // ------------------------------------------------------------------ recompense

    private ConfigurationSection rewardSec(int level, String track) {
        ConfigurationSection r = rewards.getConfigurationSection("rewards." + level + "." + track);
        if (r != null) return r;
        // compatibilitate cu formatul vechi: rewards.<nivel>.money / .label / .command = traseul FREE
        if ("free".equals(track)) return rewards.getConfigurationSection("rewards." + level);
        return null;
    }

    private String rewardLabel(int level, String track) {
        ConfigurationSection r = rewardSec(level, track);
        if (r == null) return "";
        String l = r.getString("label", "");
        if (l != null && !l.isEmpty()) return l;
        String type = r.getString("type", r.contains("money") ? "money" : "");
        double amount = r.getDouble("amount", r.getDouble("money", 0));
        switch (type) {
            case "money":
                return (long) amount + "$";
            case "bank":
                return (long) amount + "$ banca";
            case "item":
                return (long) amount + "x " + String.valueOf(r.getString("material", "")).toLowerCase(Locale.ROOT).replace('_', ' ');
            case "xp":
                return (long) amount + " XP";
            case "fcitem":
                return (long) Math.max(1, amount) + "x " + String.valueOf(r.getString("item", "")).replace('_', ' ');
            case "badge":
                return "Badge " + r.getString("badge", "");
            case "command":
                return "premiu special";
            default:
                return amount > 0 ? (long) amount + "$" : "";
        }
    }

    private boolean hasReward(int level, String track) {
        return !rewardLabel(level, track).isEmpty();
    }

    /** Revendica o recompensa. Intoarce true daca s-a acordat (false = refuzat, deja luata, lipsa nivel/premium). */
    private boolean claim(Player p, int level, String track) {
        return claim(p, level, track, true);
    }

    private boolean claim(Player p, int level, String track, boolean refresh) {
        if (!"free".equals(track) && !"premium".equals(track)) return false;
        if (!BattlepassRules.playersCanSee(status())) return false; // sezon draft: nimic de colectat
        UUID u = p.getUniqueId();
        String sid = seasonId();
        long xp = store.xp(u, sid);
        if (level < 1 || level > maxLevel() || levelOf(xp) < level) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Nu ai ajuns la nivelul " + level + ".");
            return false;
        }
        boolean prem = "premium".equals(track);
        if (prem && !store.premium(u, sid)) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Recompensa e pe traseul premium.");
            return false;
        }
        if (!hasReward(level, track)) return false;
        // marcam INAINTE de acordare: a doua revendicare (click dublu, pachet repetat) nu mai da nimic
        if (!store.markClaimed(u, sid, prem, level)) {
            plugin.notifications().send(p, NotifyModule.Type.WARN, "Battlepass", "Recompensa nivelului " + level + " e deja luata.");
            return false;
        }
        flush();
        String what = give(p, rewardSec(level, track), rewardLabel(level, track));
        NotifyApi.send(p, NotifyCategory.BP_CLAIMED, NotifyCategory.Prio.NORMAL, "Recompensă colectată · nivel " + level, what);
        JsonObject ev = new JsonObject();
        ev.addProperty("level", level);
        ev.addProperty("track", track);
        ev.addProperty("label", what);
        ev.addProperty("rare", isRare(level, track));
        ev.addProperty("rarity", rarityOf(level, track).name());
        send(p, "claimed", ev);
        if (refresh) sendState(p);
        return true;
    }

    /** CLAIM ALL: doar ce e deja deblocat (nivel atins; premium doar cu pass), o singura data fiecare. */
    private void claimAll(Player p) {
        UUID u = p.getUniqueId();
        String sid = seasonId();
        long xp = store.xp(u, sid);
        List<int[]> todo = claimableNow(u, sid, levelOf(xp));
        if (todo.isEmpty()) {
            plugin.notifications().send(p, NotifyModule.Type.INFO, "Battlepass", "Nu ai recompense de luat acum.");
            return;
        }
        int n = 0;
        for (int[] t : todo) {
            if (claim(p, t[0], t[1] == 1 ? "premium" : "free", false)) n++;
        }
        if (n > 1) plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", "Ai luat " + n + " recompense.");
        sendState(p);
    }

    private List<int[]> claimableNow(UUID u, String sid, int level) {
        int max = maxLevel();
        boolean[] hf = new boolean[max + 1];
        boolean[] hp = new boolean[max + 1];
        for (int l = 1; l <= max; l++) {
            hf[l] = hasReward(l, "free");
            hp[l] = hasReward(l, "premium");
        }
        return BattlepassRules.claimable(level, max, store.premium(u, sid), hf, hp, store.claimed(u, sid, false), store.claimed(u, sid, true));
    }

    /** Recompensa "rara" = marcata rare: true in config sau valoare mare; clientul face o animatie speciala. */
    private boolean isRare(int level, String track) {
        return BattlepassRules.isShowy(rarityOf(level, track));
    }

    /** Acorda o recompensa si intoarce descrierea ei. */
    private String give(Player p, ConfigurationSection r, String label) {
        if (r == null) return label;
        UUID u = p.getUniqueId();
        String type = r.getString("type", r.contains("money") ? "money" : "money");
        double amount = r.getDouble("amount", r.getDouble("money", 0));
        switch (type) {
            case "bank":
                if (amount > 0) plugin.bank().deposit(u, amount);
                break;
            case "item": {
                Material m = Material.matchMaterial(String.valueOf(r.getString("material", "")));
                int n = (int) Math.max(1, amount);
                if (m != null && m.isItem()) {
                    int stored = claims.giveOrStore(p, "battlepass", n + "x " + ClaimStore.nice(m), m, n);
                    if (stored > 0) return label + " (" + stored + " te asteapta)";
                } else {
                    plugin.getLogger().warning("Battlepass: material invalid la o recompensa: " + r.getString("material", ""));
                }
                break;
            }
            case "fcitem": {
                // item FlowCity real (radio, camera, trusa...): il da modulul de iteme, cu serial
                String id = String.valueOf(r.getString("item", "")).trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
                if (!id.isEmpty()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "fcitem give " + p.getName() + " " + id + " " + (int) Math.max(1, Math.min(16, amount)));
                }
                break;
            }
            case "badge": {
                String bid = String.valueOf(r.getString("badge", label)).trim();
                if (!bid.isEmpty()) {
                    List<String> have = new ArrayList<>(data.getStringList(base(u) + "badges"));
                    if (!have.contains(bid)) {
                        have.add(bid);
                        data.set(base(u) + "badges", have);
                        dirty = true;
                    }
                }
                String cmd = String.valueOf(r.getString("command", "")).trim();
                while (cmd.startsWith("/")) cmd = cmd.substring(1).trim();
                if (!cmd.isEmpty()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", p.getName()));
                break;
            }
            case "xp":
                p.giveExp((int) Math.max(1, amount));
                break;
            case "command": {
                String cmd = String.valueOf(r.getString("command", "")).trim();
                while (cmd.startsWith("/")) cmd = cmd.substring(1).trim();
                if (!cmd.isEmpty()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", p.getName()));
                }
                break;
            }
            default:
                if (amount > 0) plugin.money().deposit(u, amount);
                break;
        }
        // formatul vechi putea avea si o comanda pe langa bani
        String extra = r.getString("command", "");
        if (!"command".equals(type) && extra != null && !extra.trim().isEmpty()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), extra.trim().replace("%player%", p.getName()));
        }
        return label;
    }

    // ------------------------------------------------------------------ administrare (GUI)

    private boolean admin(Player p) {
        if (canAdmin(p)) return true;
        plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Nu ai permisiunea de editare.");
        return false;
    }

    private boolean need(Player p, String key) {
        if (can(p, key)) return true;
        plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Nu ai permisiunea (" + node(key) + ").");
        return false;
    }

    /** Jurnal FAdmin (persistent): cine, ce, asupra cui, valoarea veche/noua, motivul. */
    private void audit(Player admin, String action, UUID target, String targetName, String oldV, String newV, String reason) {
        try {
            FAdminModule fa = (FAdminModule) Modules.get("fadm");
            if (fa != null && fa.log != null) {
                fa.log.add(admin.getName(), FAdminLevel.of(admin), action, target, targetName, oldV, newV, reason);
            }
        } catch (RuntimeException e) {
            plugin.getLogger().warning("[battlepass] jurnal FAdmin: " + e);
        }
        List<String> log = new ArrayList<String>(data.getStringList("audit"));
        log.add(System.currentTimeMillis() + "|" + admin.getName() + "|" + action + "|" + clean(oldV == null ? "" : oldV, 40).replace('|', '/')
            + "|" + clean(newV == null ? "" : newV, 40).replace('|', '/') + "|" + clean(reason == null ? "" : reason, 60).replace('|', '/'));
        while (log.size() > 200) log.remove(0);
        data.set("audit", log);
        store.touch();
        plugin.getLogger().info("[battlepass] " + admin.getName() + " " + action + " " + (targetName == null ? "" : targetName) + " " + oldV + " -> " + newV + " " + reason);
    }

    private void sendAdmin(Player p) {
        JsonObject o = new JsonObject();
        JsonObject s = new JsonObject();
        s.addProperty("id", seasonId());
        s.addProperty("name", seasonName());
        s.addProperty("descr", seasons.getString("season.descr", ""));
        s.addProperty("start", seasons.getString("season.start", ""));
        s.addProperty("end", seasons.getString("season.end", ""));
        s.addProperty("levels", maxLevel());
        s.addProperty("xpPerLevel", xpPerLevel());
        s.addProperty("premiumCost", premiumCost());
        s.addProperty("enabled", enabled());
        s.addProperty("running", seasonRunning());
        s.addProperty("status", status().name());
        s.addProperty("theme", theme());
        StringBuilder sp = new StringBuilder();
        for (int l : specialLevels()) sp.append(sp.length() == 0 ? "" : ",").append(l);
        s.addProperty("special", sp.toString());
        s.addProperty("benefits", String.join("|", seasons.getStringList("season.benefits")));
        o.add("season", s);
        JsonArray au = new JsonArray();
        List<String> al = data.getStringList("audit");
        for (int i = al.size() - 1; i >= 0 && au.size() < 40; i--) au.add(al.get(i));
        o.add("audit", au);
        JsonArray rw = new JsonArray();
        for (int l = 1; l <= maxLevel(); l++) {
            JsonObject r = new JsonObject();
            r.addProperty("level", l);
            r.addProperty("free", rewardLabel(l, "free"));
            r.addProperty("premium", rewardLabel(l, "premium"));
            r.addProperty("freeRarity", rarityOf(l, "free").name());
            r.addProperty("premiumRarity", rarityOf(l, "premium").name());
            rw.add(r);
        }
        o.add("rewards", rw);
        o.add("daily", missionsJson("daily"));
        o.add("weekly", missionsJson("weekly"));
        o.addProperty("types", MISSION_TYPES);
        o.addProperty("rewardTypes", String.join("|", REWARD_TYPES));
        o.addProperty("canEdit", canAdmin(p));
        o.addProperty("canPlayers", can(p, "players"));
        o.addProperty("canXp", can(p, "xp"));
        o.addProperty("canPremium", can(p, "premium"));
        send(p, "admin", o);
    }

    private JsonArray missionsJson(String section) {
        JsonArray a = new JsonArray();
        for (Map<?, ?> m : missions.getMapList(section)) {
            JsonObject j = new JsonObject();
            j.addProperty("id", String.valueOf(m.get("id")));
            j.addProperty("type", String.valueOf(m.get("type")));
            j.addProperty("job", m.get("job") == null ? "" : String.valueOf(m.get("job")));
            j.addProperty("target", m.get("target") == null ? 1 : Long.parseLong(String.valueOf(m.get("target"))));
            j.addProperty("xp", m.get("xp") == null ? 0 : Integer.parseInt(String.valueOf(m.get("xp"))));
            j.addProperty("label", m.get("label") == null ? "" : String.valueOf(m.get("label")));
            a.add(j);
        }
        return a;
    }

    private static String clean(String s, int max) {
        String t = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    /** Sezonul: nume, descriere, perioada, numar de niveluri, XP pe nivel, cost premium, pornit/oprit. */
    private void adminSeason(Player p, JsonObject j) {
        if (!admin(p)) return;
        if (j.has("newId")) {
            // sezon nou: progresul vechi ramane in fisier sub cheia lui, deci istoricul nu se pierde
            String nid = clean(str(j, "newId", ""), 16).replaceAll("[^A-Za-z0-9_-]", "");
            if (nid.isEmpty()) {
                plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "ID de sezon invalid.");
                return;
            }
            archiveCurrent();
            String old = seasonId();
            seasons.set("season.id", nid);
            // sezonul nou porneste ca DRAFT: il construiesti linistit si il publici cand e gata
            seasons.set("season.status", "draft");
            seasons.set("season.number", seasonNoOf(old) + 1);
            seasons.set("season.start", "");
            seasons.set("season.end", "");
            audit(p, "battlepass.season.new", null, null, old, nid, "sezon nou (draft), cel vechi arhivat");
        }
        if (j.has("name")) seasons.set("season.name", clean(str(j, "name", seasonName()), 32));
        if (j.has("descr")) seasons.set("season.descr", clean(str(j, "descr", ""), 96));
        if (j.has("start")) seasons.set("season.start", cleanDate(str(j, "start", "")));
        if (j.has("end")) seasons.set("season.end", cleanDate(str(j, "end", "")));
        if (j.has("status")) {
            BattlepassRules.SeasonStatus ns = BattlepassRules.parseStatus(str(j, "status", "published"));
            BattlepassRules.SeasonStatus os = status();
            if (ns != os) {
                if (ns == BattlepassRules.SeasonStatus.ARCHIVED) archiveCurrent();
                seasons.set("season.status", ns.name().toLowerCase(Locale.ROOT));
                audit(p, "battlepass.season.status", null, null, os.name(), ns.name(), seasonId());
                if (ns == BattlepassRules.SeasonStatus.PUBLISHED && os == BattlepassRules.SeasonStatus.DRAFT) {
                    for (Player o : Bukkit.getOnlinePlayers()) {
                        NotifyApi.send(o, NotifyCategory.BP_SEASON, NotifyCategory.Prio.IMPORTANT, seasonName() + " a început",
                            "Un nou sezon Battle Pass e disponibil.", NotifyAction.open("battlepass", "Deschide"));
                    }
                }
            }
        }
        if (j.has("theme")) seasons.set("season.theme", clean(str(j, "theme", "aurora"), 16).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", ""));
        if (j.has("special")) seasons.set("season.special-levels", BattlepassRules.parseLevels(str(j, "special", ""), maxLevel()));
        if (j.has("benefits")) {
            List<String> bl = new ArrayList<String>();
            for (String line : str(j, "benefits", "").split("\\|")) {
                String t = clean(line, 48);
                if (!t.isEmpty() && bl.size() < 8) bl.add(t);
            }
            seasons.set("season.benefits", bl);
        }
        if (j.has("levels")) seasons.set("season.levels", (int) Math.max(1, Math.min(200, num(j, "levels", 30))));
        if (j.has("xpPerLevel")) seasons.set("season.xp-per-level", (int) Math.max(10, Math.min(100000, num(j, "xpPerLevel", 100))));
        if (j.has("premiumCost")) seasons.set("season.premium-cost", Math.max(0, Math.min(10_000_000, num(j, "premiumCost", 0))));
        if (j.has("enabled")) cfg.set("enabled", bool(j, "enabled", true));
        saveCfg();
        audit(p, "battlepass.season", null, null, "", seasonId(), "setari sezon salvate");
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", "Sezon salvat.");
        sendAdmin(p);
        for (Player o : Bukkit.getOnlinePlayers()) sendState(o);
    }

    private int seasonNoOf(String id) {
        ConfigurationSection h = seasons.getConfigurationSection("history." + id);
        return h != null ? h.getInt("no", 0) : seasonNo();
    }

    private static String cleanDate(String s) {
        String t = s == null ? "" : s.trim();
        if (t.isEmpty()) return "";
        try {
            return LocalDate.parse(t).toString();
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** Recompensa unui nivel, pe un traseu. Tip gol = sterge recompensa. */
    private void adminReward(Player p, JsonObject j) {
        if (!admin(p)) return;
        int level = integer(j, "level", 0);
        String track = str(j, "track", "free");
        if (level < 1 || level > maxLevel() || (!"free".equals(track) && !"premium".equals(track))) return;
        String path = "rewards." + level + "." + track;
        String type = str(j, "type", "").toLowerCase(Locale.ROOT);
        if (type.isEmpty()) {
            audit(p, "battlepass.reward.del", null, null, rewardLabel(level, track), "", "nivel " + level + " " + track);
            rewards.set(path, null);
            saveCfg();
            sendAdmin(p);
            return;
        }
        if (!REWARD_TYPES.contains(type)) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Tip de recompensa invalid.");
            return;
        }
        double amount = Math.max(0, Math.min(10_000_000, num(j, "amount", 0)));
        String material = clean(str(j, "material", ""), 48);
        String command = clean(str(j, "command", ""), 180);
        while (command.startsWith("/")) command = command.substring(1).trim();
        if ("item".equals(type)) {
            Material m = Material.matchMaterial(material);
            if (m == null || !m.isItem()) {
                plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Material invalid: " + material);
                return;
            }
            material = m.name();
            if (amount < 1) amount = 1;
        }
        if ("command".equals(type) && command.isEmpty()) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Scrie comanda recompensei.");
            return;
        }
        if ("fcitem".equals(type) && clean(str(j, "item", ""), 32).isEmpty()) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Scrie id-ul itemului FlowCity (vezi /fcitem list).");
            return;
        }
        if ("badge".equals(type) && clean(str(j, "badge", ""), 32).isEmpty()) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Scrie numele badge-ului / titlului.");
            return;
        }
        rewards.set(path + ".type", type);
        rewards.set(path + ".amount", amount);
        rewards.set(path + ".material", "item".equals(type) ? material : null);
        rewards.set(path + ".command", "command".equals(type) ? command : null);
        rewards.set(path + ".label", clean(str(j, "label", ""), 32));
        if ("fcitem".equals(type)) rewards.set(path + ".item", clean(str(j, "item", ""), 32).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", ""));
        if ("badge".equals(type)) rewards.set(path + ".badge", clean(str(j, "badge", ""), 32));
        if (j.has("rare")) rewards.set(path + ".rare", bool(j, "rare", false));
        if (j.has("rarity")) {
            Rarity rr = BattlepassRules.parseRarity(str(j, "rarity", ""));
            rewards.set(path + ".rarity", rr == null ? null : rr.name());
        }
        if (j.has("descr")) rewards.set(path + ".descr", clean(str(j, "descr", ""), 80));
        saveCfg();
        audit(p, "battlepass.reward", null, null, "", type + " " + amount, "nivel " + level + " " + track);
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", "Recompensa nivelului " + level + " salvata.");
        sendAdmin(p);
    }

    /** Adauga / modifica / sterge o misiune zilnica sau saptamanala. */
    @SuppressWarnings("unchecked")
    private void adminMission(Player p, JsonObject j) {
        if (!admin(p)) return;
        String section = "weekly".equals(str(j, "section", "daily")) ? "weekly" : "daily";
        String id = clean(str(j, "id", ""), 24).replaceAll("[^A-Za-z0-9_-]", "");
        if (id.isEmpty()) return;
        List<Map<?, ?>> cur = missions.getMapList(section);
        List<Map<String, Object>> out = new ArrayList<>();
        boolean remove = bool(j, "remove", false);
        boolean found = false;
        for (Map<?, ?> m : cur) {
            if (id.equals(String.valueOf(m.get("id")))) {
                found = true;
                if (remove) continue;
                out.add(missionMap(j, id, section));
            } else {
                out.add((Map<String, Object>) m);
            }
        }
        if (!found && !remove) {
            if (out.size() >= 24) {
                plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Maxim 24 de misiuni pe sectiune.");
                return;
            }
            out.add(missionMap(j, id, section));
        }
        missions.set(section, out);
        saveCfg();
        audit(p, remove ? "battlepass.mission.del" : "battlepass.mission", null, null, "", id, section);
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", remove ? "Misiune stearsa." : "Misiune salvata.");
        sendAdmin(p);
    }

    private Map<String, Object> missionMap(JsonObject j, String id, String section) {
        String type = str(j, "type", "actions").toLowerCase(Locale.ROOT);
        if (!type.matches(MISSION_TYPES)) type = "actions";
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", id);
        m.put("type", type);
        String job = clean(str(j, "job", ""), 24);
        if (!job.isEmpty()) m.put("job", job);
        m.put("target", (long) Math.max(1, Math.min(10_000_000L, num(j, "target", 1))));
        m.put("xp", (int) Math.max(0, Math.min(100000, num(j, "xp", 10))));
        String label = clean(str(j, "label", ""), 48);
        m.put("label", label.isEmpty() ? id : label);
        return m;
    }

    // ------------------------------------------------------------------ administrare jucatori (XP, premium, progres)

    private UUID uuidOf(JsonObject j) {
        try {
            return UUID.fromString(str(j, "uuid", ""));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String nameOf(UUID u) {
        org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(u);
        return op.getName() == null ? u.toString().substring(0, 8) : op.getName();
    }

    /** Progresul jucatorilor din sezonul activ: cautare dupa nume, cel mai mare nivel primul, pagini de 12. */
    private void adminPlayers(Player p, JsonObject j) {
        if (!need(p, "players")) return;
        String q = clean(str(j, "q", ""), 24).toLowerCase(Locale.ROOT);
        int page = Math.max(0, integer(j, "page", 0));
        String sid = seasonId();
        List<UUID> all = store.players(sid);
        List<UUID> hit = new ArrayList<>();
        for (UUID u : all) {
            if (q.isEmpty() || nameOf(u).toLowerCase(Locale.ROOT).contains(q) || u.toString().startsWith(q)) hit.add(u);
        }
        Collections.sort(hit, (a, b) -> Long.compare(store.xp(b, sid), store.xp(a, sid)));
        JsonObject o = new JsonObject();
        o.addProperty("total", hit.size());
        o.addProperty("page", page);
        JsonArray rows = new JsonArray();
        for (int i = page * 12; i < Math.min(hit.size(), page * 12 + 12); i++) {
            UUID u = hit.get(i);
            JsonObject r = new JsonObject();
            r.addProperty("uuid", u.toString());
            r.addProperty("name", nameOf(u));
            long xp = store.xp(u, sid);
            r.addProperty("xp", xp);
            r.addProperty("level", levelOf(xp));
            r.addProperty("premium", store.premium(u, sid));
            r.addProperty("claimedFree", store.claimed(u, sid, false).size());
            r.addProperty("claimedPremium", store.claimed(u, sid, true).size());
            r.addProperty("claimedFreeList", join(store.claimed(u, sid, false)));
            r.addProperty("claimedPremiumList", join(store.claimed(u, sid, true)));
            JsonArray pu = new JsonArray();
            for (String line : store.purchases(u, sid)) pu.add(line);
            r.add("purchases", pu);
            rows.add(r);
        }
        o.add("rows", rows);
        send(p, "admin_players", o);
    }

    private static String join(java.util.Collection<Integer> c) {
        StringBuilder b = new StringBuilder();
        for (Integer i : c) b.append(b.length() == 0 ? "" : ",").append(i);
        return b.toString();
    }

    /** Acorda sau corecteaza XP (delta sau valoare exacta), cu motiv obligatoriu; auditat. */
    private void adminXp(Player p, JsonObject j) {
        if (!need(p, "xp")) return;
        UUID u = uuidOf(j);
        String reason = clean(str(j, "reason", ""), 80);
        if (u == null || reason.length() < 3) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Alege jucatorul si scrie un motiv (min. 3 caractere).");
            return;
        }
        String sid = seasonId();
        long before = store.xp(u, sid);
        long after;
        if (j.has("set")) after = (long) Math.max(0, Math.min(10_000_000L, num(j, "set", before)));
        else after = before + (long) Math.max(-1_000_000, Math.min(1_000_000, num(j, "delta", 0)));
        after = Math.max(0, Math.min((long) xpPerLevel() * maxLevel(), after));
        if (after == before) {
            plugin.notifications().send(p, NotifyModule.Type.INFO, "Battlepass", "XP-ul ramane neschimbat.");
            return;
        }
        store.setXp(u, sid, after);
        flush();
        audit(p, "battlepass.xp", u, nameOf(u), String.valueOf(before), String.valueOf(after), reason);
        Player t = Bukkit.getPlayer(u);
        if (t != null) {
            plugin.notifications().send(t, NotifyModule.Type.INFO, "Battlepass", "XP ajustat de staff: " + before + " -> " + after + ".");
            sendState(t);
        }
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", nameOf(u) + ": " + before + " -> " + after + " XP.");
        adminPlayers(p, j);
    }

    /** Acorda / retrage accesul Premium (fara plata), cu motiv; auditat si trecut in istoricul de achizitii. */
    private void adminPremium(Player p, JsonObject j) {
        if (!need(p, "premium")) return;
        UUID u = uuidOf(j);
        String reason = clean(str(j, "reason", ""), 80);
        if (u == null || reason.length() < 3) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Alege jucatorul si scrie un motiv (min. 3 caractere).");
            return;
        }
        boolean on = bool(j, "on", true);
        String sid = seasonId();
        boolean was = store.premium(u, sid);
        if (was == on) {
            plugin.notifications().send(p, NotifyModule.Type.INFO, "Battlepass", "Premium e deja " + (on ? "activ" : "oprit") + ".");
            return;
        }
        store.setPremium(u, sid, on);
        store.addPurchase(u, sid, System.currentTimeMillis(), 0, on ? "GRANT" : "REVOKE", p.getName() + ": " + reason);
        flush();
        audit(p, "battlepass.premium", u, nameOf(u), String.valueOf(was), String.valueOf(on), reason);
        Player t = Bukkit.getPlayer(u);
        if (t != null) {
            plugin.notifications().send(t, NotifyModule.Type.INFO, "Battlepass", on ? "Ai primit accesul Premium." : "Accesul Premium a fost retras.");
            sendState(t);
        }
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", nameOf(u) + ": premium " + (on ? "acordat" : "retras") + ".");
        adminPlayers(p, j);
    }

    /**
     * Participare la un eveniment, confirmata de staff: toti jucatorii aflati in raza adminului primesc o participare ("event").
     * Singura sursa pentru misiunile de tip event (nu exista alt sistem de evenimente).
     */
    private void adminEvent(Player p, JsonObject j) {
        if (!need(p, "xp")) return;
        String name = clean(str(j, "name", ""), 40);
        if (name.length() < 3) {
            plugin.notifications().send(p, NotifyModule.Type.BAD, "Battlepass", "Scrie numele evenimentului (min. 3 caractere).");
            return;
        }
        double radius = Math.max(5, Math.min(200, num(j, "radius", cfg.getDouble("event-radius", 60))));
        int n = 0;
        for (Player t : Bukkit.getOnlinePlayers()) {
            if (t.equals(p) || !t.getWorld().equals(p.getWorld()) || t.getLocation().distanceSquared(p.getLocation()) > radius * radius) continue;
            act(t, "event");
            n++;
        }
        audit(p, "battlepass.event", null, null, "", n + " jucatori", name + " (raza " + (int) radius + ")");
        plugin.notifications().send(p, NotifyModule.Type.OK, "Battlepass", "Participare inregistrata pentru " + n + " jucatori.");
    }

    /** Comanda doar pentru consola: modul raporteaza metrii condusi. */
    private void registerDriveCommand() {
        Commands.register(plugin, "fcbp", null, (s, c, l, a) -> {
            if (s instanceof Player) return true;   // doar consola (modul)
            if (a.length >= 3 && a[0].equalsIgnoreCase("drive")) {
                Player p = Bukkit.getPlayerExact(a[1]);
                if (p == null) return true;
                try {
                    drove(p, Long.parseLong(a[2]));
                } catch (NumberFormatException ignored) {
                    // raport invalid
                }
            }
            return true;
        }, (s, c, l, a) -> new ArrayList<String>());
    }

    // ------------------------------------------------------------------ stare

    private JsonArray objJson(Player p, String section, String store, List<Obj> objs) {
        JsonArray a = new JsonArray();
        String b = base(p.getUniqueId()) + store + ".";
        for (Obj o : objs) {
            JsonObject j = new JsonObject();
            j.addProperty("p", section);
            j.addProperty("cat", ROLEPLAY.contains(o.type) ? "roleplay" : section);
            j.addProperty("label", o.label);
            j.addProperty("type", o.type);
            j.addProperty("n", data.getLong(b + o.id + ".n", 0));
            j.addProperty("t", o.target);
            j.addProperty("xp", o.xp);
            j.addProperty("done", data.getBoolean(b + o.id + ".done", false));
            a.add(j);
        }
        return a;
    }

    private long secondsToMidnight() {
        java.time.ZonedDateTime now = java.time.ZonedDateTime.now(zone());
        return Math.max(0, java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(zone())).getSeconds());
    }

    private int daysLeft() {
        LocalDate e = dateOf("end");
        if (e == null) return -1;
        return (int) Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(zone()), e));
    }

    /** Detalii pentru previzualizarea recompensei: tip, material (model de item real), cantitate, descriere. */
    private void describe(JsonObject r, String track, ConfigurationSection sec) {
        if (sec == null) return;
        String type = sec.getString("type", sec.contains("money") ? "money" : "");
        r.addProperty(track + "Type", type);
        r.addProperty(track + "Amount", sec.getDouble("amount", sec.getDouble("money", 0)));
        if ("item".equals(type)) r.addProperty(track + "Mat", String.valueOf(sec.getString("material", "")).toLowerCase(Locale.ROOT));
        String d = sec.getString("descr", "");
        if (d != null && !d.isEmpty()) r.addProperty(track + "Descr", d);
    }

    /** Sezonul curent + istoricul (arhiva) cu nivelul final al jucatorului in fiecare. */
    private JsonArray seasonsJson(UUID u) {
        JsonArray a = new JsonArray();
        JsonObject cur = new JsonObject();
        cur.addProperty("id", seasonId());
        cur.addProperty("no", seasonNo());
        cur.addProperty("name", seasonName());
        cur.addProperty("status", status().name());
        cur.addProperty("current", true);
        cur.addProperty("levels", maxLevel());
        cur.addProperty("end", seasons.getString("season.end", ""));
        cur.addProperty("theme", theme());
        cur.addProperty("myLevel", levelOf(store.xp(u, seasonId())));
        cur.addProperty("myPremium", store.premium(u, seasonId()));
        cur.addProperty("myClaimed", store.claimed(u, seasonId(), false).size() + store.claimed(u, seasonId(), true).size());
        a.add(cur);
        ConfigurationSection h = seasons.getConfigurationSection("history");
        if (h != null) {
            List<String> keys = new ArrayList<String>(h.getKeys(false));
            Collections.reverse(keys);
            for (String k : keys) {
                if (k.equals(seasonId())) continue;
                ConfigurationSection s = h.getConfigurationSection(k);
                if (s == null) continue;
                JsonObject e = new JsonObject();
                e.addProperty("id", k);
                e.addProperty("no", s.getInt("no", 0));
                e.addProperty("name", s.getString("name", k));
                e.addProperty("status", "ARCHIVED");
                e.addProperty("current", false);
                int lv = s.getInt("levels", 30);
                int per = Math.max(10, s.getInt("xp-per-level", 100));
                e.addProperty("levels", lv);
                e.addProperty("end", s.getString("end", ""));
                e.addProperty("theme", s.getString("theme", "aurora"));
                e.addProperty("myLevel", BattlepassRules.levelOf(store.xp(u, k), per, lv));
                e.addProperty("myPremium", store.premium(u, k));
                e.addProperty("myClaimed", store.claimed(u, k, false).size() + store.claimed(u, k, true).size());
                a.add(e);
            }
        }
        return a;
    }

    /** Muta sezonul curent in arhiva (istoric) pastrand setarile lui de afisare; progresul jucatorilor ramane sub id-ul lui. */
    private void archiveCurrent() {
        String id = seasonId();
        String b = "history." + id + ".";
        seasons.set(b + "no", seasonNo());
        seasons.set(b + "name", seasonName());
        seasons.set(b + "levels", maxLevel());
        seasons.set(b + "xp-per-level", xpPerLevel());
        seasons.set(b + "end", seasons.getString("season.end", ""));
        seasons.set(b + "theme", theme());
    }

    private void sendState(Player p) {
        sendState(p, -1, false);
    }

    /** previewLevel >= 0 = mod previzualizare (doar staff): nivel simulat, nimic nu se salveaza si nu se poate colecta. */
    private void sendState(Player p, int previewLevel, boolean previewPremium) {
        UUID u = p.getUniqueId();
        rollover(u);
        boolean preview = previewLevel >= 0 && can(p, "admin");
        boolean visible = seasonVisibleTo(p);
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled());
        o.addProperty("running", seasonRunning());
        o.addProperty("status", status().name());
        o.addProperty("preview", preview);
        o.addProperty("visible", visible);
        o.addProperty("season", seasonName());
        o.addProperty("seasonId", seasonId());
        o.addProperty("seasonNo", seasonNo());
        o.addProperty("seasonEnd", seasons.getString("season.end", ""));
        o.addProperty("seasonStart", seasons.getString("season.start", ""));
        o.addProperty("descr", seasons.getString("season.descr", ""));
        o.addProperty("theme", theme());
        o.addProperty("endsInDays", daysLeft());
        JsonArray ben = new JsonArray();
        for (String b : seasons.getStringList("season.benefits")) ben.add(b);
        o.add("benefits", ben);
        JsonArray spl = new JsonArray();
        for (int l : specialLevels()) spl.add(l);
        o.add("special", spl);
        o.add("seasons", seasonsJson(u));
        o.addProperty("dailyReset", secondsToMidnight());
        o.addProperty("weeklyReset", secondsToMidnight() + 86400L * (7 - LocalDate.now(zone()).getDayOfWeek().getValue()));
        boolean prem = preview ? previewPremium : premium(u);
        o.addProperty("premium", prem);
        o.addProperty("premiumCost", premiumCost());
        o.addProperty("premiumBuyable", seasons.getBoolean("season.premium-buyable", true));
        o.addProperty("admin", can(p, "admin") || can(p, "players") || can(p, "xp") || can(p, "premium"));
        long xp = preview ? (long) previewLevel * xpPerLevel() : data.getLong(base(u) + "xp", 0);
        o.addProperty("xp", xp);
        o.addProperty("per", xpPerLevel());
        o.addProperty("max", maxLevel());
        o.addProperty("level", levelOf(xp));
        o.addProperty("claimable", preview || !visible ? 0 : claimableNow(u, seasonId(), levelOf(xp)).size());
        JsonArray badges = new JsonArray();
        for (String b : data.getStringList(base(u) + "badges")) badges.add(b);
        o.add("badges", badges);
        JsonArray buys = new JsonArray();
        List<String> pl = store.purchases(u, seasonId());
        for (int i = Math.max(0, pl.size() - 6); i < pl.size(); i++) buys.add(pl.get(i));
        o.add("purchases", buys);
        JsonArray obj = objJson(p, "daily", "day", daily());
        obj.addAll(objJson(p, "weekly", "week", weekly()));
        o.add("objectives", obj);
        List<Integer> freeC = preview ? new ArrayList<Integer>() : new ArrayList<Integer>(store.claimed(u, seasonId(), false));
        List<Integer> premC = preview ? new ArrayList<Integer>() : new ArrayList<Integer>(store.claimed(u, seasonId(), true));
        JsonArray rw = new JsonArray();
        for (int l = 1; l <= (visible ? maxLevel() : 0); l++) {
            JsonObject r = new JsonObject();
            r.addProperty("l", l);
            r.addProperty("free", rewardLabel(l, "free"));
            r.addProperty("premium", rewardLabel(l, "premium"));
            r.addProperty("freeClaimed", freeC.contains(l));
            r.addProperty("premiumClaimed", premC.contains(l));
            r.addProperty("freeRare", hasReward(l, "free") && isRare(l, "free"));
            r.addProperty("premiumRare", hasReward(l, "premium") && isRare(l, "premium"));
            r.addProperty("freeRarity", rarityOf(l, "free").name());
            r.addProperty("premiumRarity", rarityOf(l, "premium").name());
            describe(r, "free", rewardSec(l, "free"));
            describe(r, "premium", rewardSec(l, "premium"));
            rw.add(r);
        }
        o.add("rewards", rw);
        send(p, "state", o);
    }
}
