package ro.solarstudios.flowcity.bridge.cityservices;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.AppState;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Application;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Approval;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Audit;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Def;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Hist;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Kind;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.License;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Status;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Stored;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.docs.DocsModule;
import ro.solarstudios.flowcity.bridge.hype.HypeModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.pay.PayModule;
import ro.solarstudios.flowcity.bridge.permits.PermitsModule;

/**
 * Servicii Primarie / Licente: cerere -> taxa -> examen teoretic -> examen practic (traseu) -> aprobare -> emitere, plus reinnoire,
 * duplicat, istoric, expirare cu notificari, Wallet (documentele jucatorului) si verificare MDT. Regulile sunt in {@link CityStore}/{@link CityRules}
 * (pure, testate); aici e doar legatura cu Bukkit, economia existenta (PayModule: cash sau card), NotifyApi si PermitsModule.
 *
 * Canal "city": server -> client: state, exam, exam.result, route, result, verify.result, show, adm; client -> server: open, apply, cancel,
 * exam.start, exam.submit, route.start, route.stop, wallet.get, show, verify, adm.get, adm.decide, adm.practical, adm.lic, adm.def.
 * Raspunsurile corecte ale testului NU pleaca niciodata spre client; documentele pe care le vede alt jucator sau politia vin mereu de la server.
 */
public final class CityServicesModule extends JsonModule {
    public static CityServicesModule instance;

    private static final class Q {
        String q;
        List<String> opts = new ArrayList<>();
        int answer;
    }

    private static final class Exam {
        String appId;
        int[] key;
        long until;
    }

    private static final class Run {
        String appId;
        CityRules.Route route;
        List<CityRules.Checkpoint> pts;
        Player player;
    }

    private final CityStore store = new CityStore();
    private final Map<String, List<Q>> bank = new HashMap<>();
    private final Map<String, List<CityRules.Checkpoint>> routes = new HashMap<>();
    private final Map<String, Integer> routeLimit = new HashMap<>();
    private final Map<String, String> approvers = new HashMap<>();
    private final Map<UUID, Exam> exams = new HashMap<>();
    private final Map<UUID, Run> runs = new HashMap<>();
    private final Map<UUID, Long> lastVerify = new HashMap<>();
    private final Set<String> granted = new HashSet<>();
    private final Random rnd = new Random();
    private YamlConfiguration cfg;
    private YamlConfiguration data;
    private File dataFile;
    private boolean saveScheduled;
    private String verifyPerm = "flowcity.politie.officer";
    private final List<BukkitTask> tasks = new ArrayList<>();

    @Override
    public String id() {
        return "city";
    }

    // ------------------------------------------------------------------ API pentru alte module

    /** Documentul gestionat aici e valabil acum? (ACTIVE / EXPIRING). */
    public boolean valid(UUID owner, String type) {
        return store.valid(owner, type, System.currentTimeMillis());
    }

    /** Id-ul de permis (permits.yml) este legat de un document de aici? Atunci valabilitatea lui se decide aici, nu doar prin LuckPerms. */
    public String typeForPermit(String permitId) {
        for (Def d : store.defs()) if (!d.permit.isEmpty() && d.permit.equalsIgnoreCase(permitId)) return d.id;
        return null;
    }

    public Status statusOf(UUID owner, String type) {
        return store.statusOf(owner, type, System.currentTimeMillis());
    }

    public CityStore store() {
        return store;
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        dataFile = new File(plugin.getDataFolder(), "cityservices-data.yml");
        loadData();
        loadConfig();
        store.setExternal((u, t) -> DocsModule.instance != null && DocsModule.instance.valid(u, t));
        on("open", (p, j) -> sendState(p, true));
        on("wallet.get", (p, j) -> sendState(p, false));
        on("apply", this::apply);
        on("cancel", this::cancel);
        on("exam.start", this::examStart);
        on("exam.submit", this::examSubmit);
        on("route.start", this::routeStart);
        on("route.stop", (p, j) -> stopRun(p, "Traseu oprit."));
        on("show", this::show);
        on("verify", this::verify);
        on("adm.get", (p, j) -> sendAdmin(p));
        on("adm.decide", this::admDecide);
        on("adm.practical", this::admPractical);
        on("adm.lic", this::admLicense);
        on("adm.def", this::admDef);
        Commands.permission("flowcity.cityservices.admin", "Administreaza Serviciile Primariei", org.bukkit.permissions.PermissionDefault.OP);
        Commands.permission("flowcity.cityservices.clerk", "Aproba cereri de licente", org.bukkit.permissions.PermissionDefault.FALSE);
        Commands.register(plugin, "servicii", null, (s, c, l, a) -> {
            if (a.length >= 1 && "reload".equalsIgnoreCase(a[0])) {
                if (!(s instanceof Player) || isAdmin((Player) s)) {
                    loadData();
                    loadConfig();
                    s.sendMessage("§aServicii reincarcate: " + store.defs().size() + " tipuri.");
                } else {
                    s.sendMessage("§cNu ai permisiunea.");
                }
                return true;
            }
            if (a.length >= 2 && "open".equalsIgnoreCase(a[0])) { // NPC / consola: servicii open <jucator>
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t != null) sendState(t, true);
                return true;
            }
            if (s instanceof Player) sendState((Player) s, true);
            return true;
        }, null, "primarie2");
        long period = Math.max(1, cfg.getInt("settings.notify-minutes", 5)) * 1200L;
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 200L, period));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::pollRoutes, 40L, 10L));
    }

    @Override
    public void disable() {
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        saveNow();
        exams.clear();
        runs.clear();
        instance = null;
    }

    @Override
    public void onClientReady(Player p) {
        sendState(p, false);
    }

    @Override
    public void onQuit(Player p) {
        exams.remove(p.getUniqueId());
        runs.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ config + date

    private void loadConfig() {
        cfg = ModConfig.load(plugin, "cityservices");
        ConfigurationSection ov = data == null ? null : data.getConfigurationSection("overrides");
        Map<String, Def> defs = new LinkedHashMap<>();
        ConfigurationSection ts = cfg.getConfigurationSection("types");
        if (ts != null) {
            for (String id : ts.getKeys(false)) {
                ConfigurationSection s = ts.getConfigurationSection(id);
                if (s == null) continue;
                Def d = new Def();
                d.id = id.toLowerCase(Locale.ROOT);
                d.name = s.getString("name", id);
                d.desc = s.getString("desc", "");
                d.issuer = s.getString("issuer", "Primaria FlowCity");
                d.icon = s.getString("icon", "minecraft:paper");
                d.theme = s.getString("theme", "slate");
                d.code = s.getString("code", "DOC");
                d.fee = Math.max(0, s.getDouble("fee", 0));
                d.renewFee = Math.max(0, s.getDouble("renew-fee", d.fee / 2));
                d.duplicateFee = Math.max(0, s.getDouble("duplicate-fee", 0));
                d.validDays = Math.max(1, s.getInt("valid-days", 60));
                d.warnDays = Math.max(0, s.getInt("warn-days", 7));
                d.renewWindowDays = Math.max(0, s.getInt("renew-window-days", 14));
                d.theoryQuestions = Math.max(0, s.getInt("theory-questions", 0));
                d.theoryPassPct = Math.max(1, Math.min(100, s.getInt("theory-pass-pct", 70)));
                d.theorySeconds = Math.max(30, s.getInt("theory-seconds", 300));
                d.practical = s.getBoolean("practical", false);
                d.approval = "manual".equalsIgnoreCase(s.getString("approval", "auto")) ? Approval.MANUAL : Approval.AUTO;
                d.requires = new ArrayList<>(s.getStringList("requires"));
                d.permit = PermitsModule.norm(s.getString("permit", ""));
                d.cooldownHours = Math.max(0, s.getInt("cooldown-hours", 0));
                ConfigurationSection o = ov == null ? null : ov.getConfigurationSection(d.id);
                if (o != null) { // modificari facute din FAdmin
                    d.fee = Math.max(0, o.getDouble("fee", d.fee));
                    d.renewFee = Math.max(0, o.getDouble("renew-fee", d.renewFee));
                    d.duplicateFee = Math.max(0, o.getDouble("duplicate-fee", d.duplicateFee));
                    d.validDays = Math.max(1, o.getInt("valid-days", d.validDays));
                    d.approval = "manual".equalsIgnoreCase(o.getString("approval", d.approval.name())) ? Approval.MANUAL : Approval.AUTO;
                }
                defs.put(d.id, d);
            }
        }
        store.setDefs(defs);
        store.setRefundPct(cfg.getDouble("settings.refund-percent", 50));
        verifyPerm = cfg.getString("settings.verify-permission", "flowcity.politie.officer");
        approvers.clear();
        ConfigurationSection ap = cfg.getConfigurationSection("approvers");
        if (ap != null) for (String k : ap.getKeys(false)) approvers.put(k.toLowerCase(Locale.ROOT), ap.getString(k, ""));
        bank.clear();
        ConfigurationSection ex = cfg.getConfigurationSection("exams");
        if (ex != null) {
            for (String type : ex.getKeys(false)) {
                List<Q> list = new ArrayList<>();
                for (Map<?, ?> m : ex.getMapList(type)) {
                    Q q = new Q();
                    q.q = String.valueOf(m.get("q"));
                    Object opts = m.get("options");
                    if (opts instanceof List) for (Object o : (List<?>) opts) q.opts.add(String.valueOf(o));
                    Object ans = m.get("answer");
                    q.answer = ans instanceof Number ? ((Number) ans).intValue() : 0;
                    if (q.opts.size() >= 2 && q.answer >= 0 && q.answer < q.opts.size()) list.add(q);
                }
                bank.put(type.toLowerCase(Locale.ROOT), list);
            }
        }
        routes.clear();
        routeLimit.clear();
        ConfigurationSection rs = cfg.getConfigurationSection("routes");
        if (rs != null) {
            for (String type : rs.getKeys(false)) {
                ConfigurationSection r = rs.getConfigurationSection(type);
                if (r == null) continue;
                String world = r.getString("world", "");
                List<CityRules.Checkpoint> pts = new ArrayList<>();
                for (Map<?, ?> m : r.getMapList("points")) {
                    pts.add(new CityRules.Checkpoint(world, dbl(m.get("x")), dbl(m.get("y")), dbl(m.get("z")), Math.max(2, dbl(m.get("r")))));
                }
                if (!pts.isEmpty()) {
                    routes.put(type.toLowerCase(Locale.ROOT), pts);
                    routeLimit.put(type.toLowerCase(Locale.ROOT), Math.max(30, r.getInt("limit-seconds", 300)));
                }
            }
        }
    }

    private static double dbl(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0;
    }

    private void loadData() {
        data = YamlConfiguration.loadConfiguration(dataFile);
        List<License> ls = new ArrayList<>();
        ConfigurationSection lsec = data.getConfigurationSection("licenses");
        if (lsec != null) {
            for (String id : lsec.getKeys(false)) {
                ConfigurationSection s = lsec.getConfigurationSection(id);
                if (s == null) continue;
                try {
                    License l = new License();
                    l.id = id;
                    l.serie = s.getString("serie", id);
                    l.owner = UUID.fromString(s.getString("owner", ""));
                    l.ownerName = s.getString("name", "?");
                    l.type = s.getString("type", "");
                    l.issued = s.getLong("issued");
                    l.expires = s.getLong("expires");
                    l.stored = parseStored(s.getString("stored", "ACTIVE"));
                    l.reason = s.getString("reason", "");
                    l.renewals = s.getInt("renewals");
                    l.duplicates = s.getInt("duplicates");
                    l.notified = s.getInt("notified");
                    for (Map<?, ?> h : s.getMapList("history")) {
                        l.history.add(new Hist(((Number) h.get("at")).longValue(), String.valueOf(h.get("action")), String.valueOf(h.get("by")), String.valueOf(h.get("note"))));
                    }
                    ls.add(l);
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("Document invalid in cityservices-data.yml: " + id);
                }
            }
        }
        List<Application> as = new ArrayList<>();
        ConfigurationSection asec = data.getConfigurationSection("apps");
        if (asec != null) {
            for (String id : asec.getKeys(false)) {
                ConfigurationSection s = asec.getConfigurationSection(id);
                if (s == null) continue;
                try {
                    Application a = new Application();
                    a.id = id;
                    a.owner = UUID.fromString(s.getString("owner", ""));
                    a.ownerName = s.getString("name", "?");
                    a.type = s.getString("type", "");
                    a.kind = Kind.valueOf(s.getString("kind", "NEW"));
                    a.state = AppState.valueOf(s.getString("state", "PENDING_EXAM"));
                    a.created = s.getLong("created");
                    a.updated = s.getLong("updated");
                    a.fee = s.getDouble("fee");
                    a.theoryDone = s.getBoolean("theory");
                    a.practicalDone = s.getBoolean("practical");
                    a.theoryScore = s.getInt("score", -1);
                    a.note = s.getString("note", "");
                    a.decidedBy = s.getString("by", "");
                    a.licenseId = s.getString("license", "");
                    a.card = s.getBoolean("card");
                    as.add(a);
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("Cerere invalida in cityservices-data.yml: " + id);
                }
            }
        }
        List<Audit> au = new ArrayList<>();
        for (Map<?, ?> m : data.getMapList("audit")) {
            au.add(new Audit(((Number) m.get("at")).longValue(), String.valueOf(m.get("by")), String.valueOf(m.get("action")),
                String.valueOf(m.get("target")), String.valueOf(m.get("reason"))));
        }
        granted.clear();
        granted.addAll(data.getStringList("granted"));
        store.load(ls, as, au, data.getLong("seq", 100000));
    }

    private static Stored parseStored(String s) {
        try {
            return Stored.valueOf(s);
        } catch (IllegalArgumentException e) {
            return Stored.ACTIVE;
        }
    }

    private void scheduleSave() {
        if (saveScheduled) return;
        saveScheduled = true;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            saveScheduled = false;
            saveNow();
        }, 60L);
    }

    private void saveNow() {
        if (data == null) return;
        YamlConfiguration out = new YamlConfiguration();
        ConfigurationSection ov = data.getConfigurationSection("overrides");
        if (ov != null) out.set("overrides", ov);
        out.set("seq", store.seq());
        out.set("granted", new ArrayList<>(granted));
        for (License l : store.allLicenses()) {
            String b = "licenses." + l.id;
            out.set(b + ".serie", l.serie);
            out.set(b + ".owner", l.owner.toString());
            out.set(b + ".name", l.ownerName);
            out.set(b + ".type", l.type);
            out.set(b + ".issued", l.issued);
            out.set(b + ".expires", l.expires);
            out.set(b + ".stored", l.stored.name());
            out.set(b + ".reason", l.reason);
            out.set(b + ".renewals", l.renewals);
            out.set(b + ".duplicates", l.duplicates);
            out.set(b + ".notified", l.notified);
            List<Map<String, Object>> hs = new ArrayList<>();
            for (Hist h : l.history) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("at", h.at);
                m.put("action", h.action);
                m.put("by", h.by);
                m.put("note", h.note);
                hs.add(m);
            }
            out.set(b + ".history", hs);
        }
        for (Application a : store.allApps()) {
            String b = "apps." + a.id;
            out.set(b + ".owner", a.owner.toString());
            out.set(b + ".name", a.ownerName);
            out.set(b + ".type", a.type);
            out.set(b + ".kind", a.kind.name());
            out.set(b + ".state", a.state.name());
            out.set(b + ".created", a.created);
            out.set(b + ".updated", a.updated);
            out.set(b + ".fee", a.fee);
            out.set(b + ".theory", a.theoryDone);
            out.set(b + ".practical", a.practicalDone);
            out.set(b + ".score", a.theoryScore);
            out.set(b + ".note", a.note);
            out.set(b + ".by", a.decidedBy);
            out.set(b + ".license", a.licenseId);
            out.set(b + ".card", a.card);
        }
        List<Map<String, Object>> au = new ArrayList<>();
        for (Audit a : store.audit()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("at", a.at);
            m.put("by", a.by);
            m.put("action", a.action);
            m.put("target", a.target);
            m.put("reason", a.reason);
            au.add(m);
        }
        out.set("audit", au);
        data = out;
        try {
            plugin.getDataFolder().mkdirs();
            out.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Nu pot salva cityservices-data.yml: " + e);
        }
    }

    // ------------------------------------------------------------------ plata (economia existenta)

    private final class PlayerLedger implements CityStore.Ledger {
        final Player p;
        final String method;
        String error = "";

        PlayerLedger(Player p, String method) {
            this.p = p;
            this.method = method;
        }

        @Override
        public boolean charge(UUID who, double amount) {
            PayModule pm = PayModule.instance;
            if (pm == null) {
                error = "Plata nu e disponibila.";
                return false;
            }
            PayModule.Charge c = pm.charge(p, method, amount, "Taxa Primarie");
            if (!c.ok) error = c.message;
            else if ("card".equals(method) && HypeModule.instance != null) HypeModule.instance.logTx(who, "TAXA", -amount, "Primaria");
            return c.ok;
        }

        @Override
        public void refund(UUID who, double amount) {}
    }

    private final class Refunder implements CityStore.Ledger {
        final boolean card;

        Refunder(boolean card) {
            this.card = card;
        }

        @Override
        public boolean charge(UUID who, double amount) {
            return false;
        }

        @Override
        public void refund(UUID who, double amount) {
            if (PayModule.instance != null) PayModule.instance.refund(who, card, amount);
            if (card && HypeModule.instance != null) HypeModule.instance.logTx(who, "RAMBURSARE", amount, "Primaria");
        }
    }

    // ------------------------------------------------------------------ JSON

    private JsonObject docJson(License l, long now) {
        Def d = store.def(l.type);
        JsonObject o = new JsonObject();
        Status s = CityRules.status(l, now, d == null ? 7 : d.warnDays);
        o.addProperty("id", l.id);
        o.addProperty("serie", l.serie);
        o.addProperty("type", l.type);
        o.addProperty("name", d == null ? l.type : d.name);
        o.addProperty("issuer", d == null ? "" : d.issuer);
        o.addProperty("theme", d == null ? "slate" : d.theme);
        o.addProperty("icon", d == null ? "minecraft:paper" : d.icon);
        o.addProperty("owner", l.ownerName);
        o.addProperty("status", s == null ? "EXPIRED" : s.name());
        o.addProperty("issued", l.issued);
        o.addProperty("expires", l.expires);
        o.addProperty("daysLeft", CityRules.daysLeft(l, now));
        o.addProperty("renewals", l.renewals);
        o.addProperty("duplicates", l.duplicates);
        o.addProperty("reason", l.reason);
        JsonArray h = new JsonArray();
        for (int i = l.history.size() - 1; i >= 0 && h.size() < 12; i--) {
            Hist x = l.history.get(i);
            JsonObject e = new JsonObject();
            e.addProperty("at", x.at);
            e.addProperty("action", x.action);
            e.addProperty("by", x.by);
            e.addProperty("note", x.note);
            h.add(e);
        }
        o.add("history", h);
        return o;
    }

    private JsonObject appJson(Application a) {
        Def d = store.def(a.type);
        JsonObject o = new JsonObject();
        o.addProperty("id", a.id);
        o.addProperty("type", a.type);
        o.addProperty("typeName", d == null ? a.type : d.name);
        o.addProperty("kind", a.kind.name());
        o.addProperty("state", a.state.name());
        o.addProperty("owner", a.ownerName);
        o.addProperty("fee", a.fee);
        o.addProperty("theoryNeeded", d != null && a.kind == Kind.NEW && d.theoryQuestions > 0);
        o.addProperty("theoryDone", a.theoryDone);
        o.addProperty("theoryScore", a.theoryScore);
        o.addProperty("practicalNeeded", d != null && a.kind == Kind.NEW && d.practical);
        o.addProperty("practicalDone", a.practicalDone);
        o.addProperty("routeAvailable", routes.containsKey(a.type));
        o.addProperty("note", a.note);
        o.addProperty("created", a.created);
        o.addProperty("updated", a.updated);
        return o;
    }

    private JsonObject defJson(Def d, Player p, long now) {
        JsonObject o = new JsonObject();
        o.addProperty("id", d.id);
        o.addProperty("name", d.name);
        o.addProperty("desc", d.desc);
        o.addProperty("issuer", d.issuer);
        o.addProperty("icon", d.icon);
        o.addProperty("theme", d.theme);
        o.addProperty("fee", d.fee);
        o.addProperty("renewFee", d.renewFee);
        o.addProperty("duplicateFee", d.duplicateFee);
        o.addProperty("validDays", d.validDays);
        o.addProperty("renewWindowDays", d.renewWindowDays);
        o.addProperty("theoryQuestions", d.theoryQuestions);
        o.addProperty("theoryPassPct", d.theoryPassPct);
        o.addProperty("practical", d.practical);
        o.addProperty("approval", d.approval.name());
        JsonArray req = new JsonArray();
        JsonArray miss = new JsonArray();
        for (String r : d.requires) {
            Def rd = store.def(r);
            String label = rd != null ? rd.name : "buletin".equals(r) ? "Buletin" : r;
            req.add(label);
            if (p != null && !store.valid(p.getUniqueId(), r, now)) miss.add(label);
        }
        o.add("requires", req);
        o.add("missing", miss);
        return o;
    }

    private void sendState(Player p, boolean open) {
        long now = System.currentTimeMillis();
        JsonObject o = new JsonObject();
        o.addProperty("open", open);
        o.addProperty("now", now);
        JsonArray types = new JsonArray();
        for (Def d : store.defs()) types.add(defJson(d, p, now));
        o.add("types", types);
        JsonArray docs = new JsonArray();
        for (License l : store.licensesOf(p.getUniqueId())) docs.add(docJson(l, now));
        o.add("docs", docs);
        JsonArray apps = new JsonArray();
        List<Application> mine = store.appsOf(p.getUniqueId());
        for (int i = mine.size() - 1; i >= 0 && apps.size() < 15; i--) apps.add(appJson(mine.get(i)));
        o.add("apps", apps);
        o.addProperty("cash", plugin.money().balance(p.getUniqueId()));
        o.addProperty("bank", plugin.bank().balance(p.getUniqueId()));
        o.addProperty("card", PayModule.instance != null && PayModule.instance.cardOk(p));
        o.addProperty("buletin", DocsModule.instance != null && DocsModule.instance.valid(p.getUniqueId(), "buletin"));
        send(p, "state", o);
    }

    private void result(Player p, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "result", o);
    }

    private static String errText(String code) {
        if (code.startsWith("missing:")) return "Iti lipseste un document necesar: " + code.substring(8) + ".";
        switch (code) {
            case "unknown_type": return "Document necunoscut.";
            case "already_open": return "Ai deja o cerere deschisa pentru acest document.";
            case "already_valid": return "Ai deja acest document valabil.";
            case "revoked": return "Documentul tau a fost revocat. Mergi la un functionar.";
            case "suspended": return "Documentul tau e suspendat.";
            case "no_license": return "Nu ai acest document.";
            case "too_early": return "Reinnoirea se poate face doar aproape de expirare.";
            case "expired": return "Documentul a expirat: depune o cerere noua sau reinnoieste-l.";
            case "cooldown": return "Cererea ta a fost respinsa recent. Incearca mai tarziu.";
            case "no_money": return "Nu ai destui bani pentru taxa.";
            case "reason_required": return "Motivul este obligatoriu.";
            case "bad_state": return "Operatiunea nu mai e posibila in starea curenta.";
            case "same_state": return "Documentul e deja in aceasta stare.";
            default: return "Operatiune refuzata.";
        }
    }

    // ------------------------------------------------------------------ cerere

    private void apply(Player p, JsonObject j) {
        String type = str(j, "type", "").toLowerCase(Locale.ROOT);
        Kind kind;
        try {
            kind = Kind.valueOf(str(j, "kind", "NEW").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            result(p, false, "Cerere invalida.");
            return;
        }
        String method = "card".equals(str(j, "pay", "cash")) ? "card" : "cash";
        PlayerLedger led = new PlayerLedger(p, method);
        CityStore.Result r = store.submit(p.getUniqueId(), p.getName(), type, kind, System.currentTimeMillis(), led);
        if (!r.ok) {
            result(p, false, "no_money".equals(r.code) && !led.error.isEmpty() ? led.error : errText(r.code));
            sendState(p, false);
            return;
        }
        r.app.card = "card".equals(method);
        Def d = store.def(type);
        scheduleSave();
        if (r.license != null) {
            onLicenseChanged(r.license, "Document emis", d.name + " este acum valabil.");
            result(p, true, kind == Kind.DUPLICATE ? "Duplicat emis." : kind == Kind.RENEW ? "Document reinnoit." : "Document emis.");
        } else if (r.app.state == AppState.PENDING_APPROVAL) {
            result(p, true, "Cerere depusa. Asteapta aprobarea unui functionar.");
            notifyApprovers(d, p.getName());
        } else {
            result(p, true, "Cerere inregistrata. Sustine examenul din meniu.");
        }
        sendState(p, false);
    }

    private void cancel(Player p, JsonObject j) {
        CityStore.Result r = store.cancel(str(j, "app", ""), p.getUniqueId(), System.currentTimeMillis());
        result(p, r.ok, r.ok ? "Cerere anulata (taxa nu se returneaza)." : errText(r.code));
        scheduleSave();
        sendState(p, false);
    }

    private Application myOpenApp(Player p, String id) {
        Application a = store.app(id);
        if (a == null || !a.owner.equals(p.getUniqueId()) || a.state != AppState.PENDING_EXAM) return null;
        return a;
    }

    // ------------------------------------------------------------------ examen teoretic

    private void examStart(Player p, JsonObject j) {
        Application a = myOpenApp(p, str(j, "app", ""));
        Def d = a == null ? null : store.def(a.type);
        if (a == null || d == null || a.theoryDone || d.theoryQuestions <= 0) {
            result(p, false, "Nu ai de sustinut un test teoretic.");
            return;
        }
        List<Q> all = bank.get(a.type);
        if (all == null || all.isEmpty()) {
            result(p, false, "Testul nu e configurat. Anunta un administrator.");
            return;
        }
        int[] idx = CityRules.pick(all.size(), d.theoryQuestions, rnd);
        Exam ex = new Exam();
        ex.appId = a.id;
        ex.key = new int[idx.length];
        ex.until = System.currentTimeMillis() + d.theorySeconds * 1000L + 3000L;
        JsonArray qs = new JsonArray();
        for (int i = 0; i < idx.length; i++) {
            Q q = all.get(idx[i]);
            // amestecam variantele; cheia ramane doar aici
            List<Integer> order = new ArrayList<>();
            for (int k = 0; k < q.opts.size(); k++) order.add(k);
            java.util.Collections.shuffle(order, rnd);
            JsonObject o = new JsonObject();
            o.addProperty("q", q.q);
            JsonArray opts = new JsonArray();
            for (int k = 0; k < order.size(); k++) {
                opts.add(q.opts.get(order.get(k)));
                if (order.get(k) == q.answer) ex.key[i] = k;
            }
            o.add("options", opts);
            qs.add(o);
        }
        exams.put(p.getUniqueId(), ex);
        JsonObject o = new JsonObject();
        o.addProperty("app", a.id);
        o.addProperty("type", a.type);
        o.addProperty("name", d.name);
        o.addProperty("seconds", d.theorySeconds);
        o.addProperty("passPct", d.theoryPassPct);
        o.add("questions", qs);
        send(p, "exam", o);
    }

    private void examSubmit(Player p, JsonObject j) {
        Exam ex = exams.remove(p.getUniqueId());
        if (ex == null || !ex.appId.equals(str(j, "app", ""))) {
            result(p, false, "Nu ai un test activ.");
            return;
        }
        Application a = myOpenApp(p, ex.appId);
        Def d = a == null ? null : store.def(a.type);
        if (a == null || d == null) {
            result(p, false, "Cererea nu mai e valabila.");
            return;
        }
        int[] given = new int[ex.key.length];
        java.util.Arrays.fill(given, -1);
        com.google.gson.JsonElement arr = j.get("answers");
        long now = System.currentTimeMillis();
        boolean late = now > ex.until;
        if (!late && arr != null && arr.isJsonArray()) {
            JsonArray ja = arr.getAsJsonArray();
            for (int i = 0; i < given.length && i < ja.size(); i++) {
                try {
                    given[i] = ja.get(i).getAsInt();
                } catch (RuntimeException e) {
                    given[i] = -1;
                }
            }
        }
        int pct = late ? 0 : CityRules.scorePct(given, ex.key);
        CityStore.Result r = store.recordTheory(a.id, pct, now);
        scheduleSave();
        JsonObject o = new JsonObject();
        o.addProperty("app", a.id);
        o.addProperty("pct", pct);
        o.addProperty("passPct", d.theoryPassPct);
        o.addProperty("passed", r.ok && !"failed".equals(r.code));
        o.addProperty("late", late);
        send(p, "exam.result", o);
        if (r.license != null) onLicenseChanged(r.license, "Document emis", d.name + " este acum valabil.");
        else if (r.app != null && r.app.state == AppState.PENDING_APPROVAL) notifyApprovers(d, p.getName());
        sendState(p, false);
    }

    // ------------------------------------------------------------------ examen practic

    private void routeStart(Player p, JsonObject j) {
        Application a = myOpenApp(p, str(j, "app", ""));
        Def d = a == null ? null : store.def(a.type);
        List<CityRules.Checkpoint> pts = a == null ? null : routes.get(a.type);
        if (a == null || d == null || a.practicalDone || !d.practical) {
            result(p, false, "Nu ai de sustinut un examen practic.");
            return;
        }
        if (a.kind == Kind.NEW && d.theoryQuestions > 0 && !a.theoryDone) {
            result(p, false, "Treci intai testul teoretic.");
            return;
        }
        if (pts == null) {
            result(p, false, "Examenul practic il sustii cu un instructor (se noteaza din FAdmin).");
            return;
        }
        Run r = new Run();
        r.appId = a.id;
        r.pts = pts;
        r.player = p;
        r.route = new CityRules.Route(pts, System.currentTimeMillis(), routeLimit.get(a.type) * 1000L);
        runs.put(p.getUniqueId(), r);
        sendRoute(p, r, "start");
    }

    private void sendRoute(Player p, Run r, String ev) {
        JsonObject o = new JsonObject();
        o.addProperty("event", ev);
        o.addProperty("app", r.appId);
        o.addProperty("next", r.route.next());
        o.addProperty("total", r.route.total());
        if (!r.route.done()) {
            CityRules.Checkpoint c = r.pts.get(r.route.next());
            o.addProperty("x", c.x);
            o.addProperty("y", c.y);
            o.addProperty("z", c.z);
            o.addProperty("r", c.r);
        }
        send(p, "route", o);
    }

    private void stopRun(Player p, String msg) {
        Run r = runs.remove(p.getUniqueId());
        if (r != null) {
            sendRoute(p, r, "stop");
            result(p, false, msg);
        }
    }

    private void pollRoutes() {
        if (runs.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Run r : new ArrayList<>(runs.values())) {
            Player p = r.player;
            if (p == null || !p.isOnline()) {
                runs.values().remove(r);
                continue;
            }
            if (r.route.expired(now)) {
                runs.remove(p.getUniqueId());
                store.recordPractical(r.appId, false, now);
                scheduleSave();
                sendRoute(p, r, "fail");
                result(p, false, "Timp depasit. Examenul practic nu a fost trecut.");
                sendState(p, false);
                continue;
            }
            org.bukkit.Location l = p.getLocation();
            if (!r.route.done()) {
                CityRules.Checkpoint nx = r.pts.get(r.route.next());
                double dx = nx.x - l.getX(), dz = nx.z - l.getZ();
                int secs = (int) Math.max(0, r.route.secondsLeft(now));
                p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, new net.md_5.bungee.api.chat.TextComponent(
                    "§bExamen: punctul " + (r.route.next() + 1) + "/" + r.route.total() + " §7· §f" + (int) Math.sqrt(dx * dx + dz * dz) + " m §7· §e" + secs + "s"));
            }
            if (r.route.update(l.getWorld() == null ? "" : l.getWorld().getName(), l.getX(), l.getY(), l.getZ(), now)) {
                if (r.route.done()) {
                    runs.remove(p.getUniqueId());
                    CityStore.Result res = store.recordPractical(r.appId, true, now);
                    scheduleSave();
                    sendRoute(p, r, "done");
                    Def d = res.app == null ? null : store.def(res.app.type);
                    if (res.license != null && d != null) onLicenseChanged(res.license, "Document emis", d.name + " este acum valabil.");
                    else if (res.app != null && d != null && res.app.state == AppState.PENDING_APPROVAL) notifyApprovers(d, p.getName());
                    result(p, true, "Examen practic trecut.");
                    sendState(p, false);
                } else {
                    sendRoute(p, r, "point");
                }
            }
        }
    }

    // ------------------------------------------------------------------ afisare + verificare

    private void show(Player p, JsonObject j) {
        License l = store.license(str(j, "id", ""));
        if (l == null || !l.owner.equals(p.getUniqueId())) return;
        long now = System.currentTimeMillis();
        JsonObject d = docJson(l, now);
        int n = 0;
        for (Player t : p.getWorld().getPlayers()) {
            if (t.equals(p) || t.getLocation().distanceSquared(p.getLocation()) > 25) continue;
            send(t, "show", d);
            n++;
        }
        result(p, true, n == 0 ? "Nu e nimeni aproape." : "Documentul a fost aratat (" + n + ").");
    }

    private boolean canVerify(Player p) {
        return p.isOp() || p.hasPermission("flowcity.mdt.use") || (!verifyPerm.isEmpty() && p.hasPermission(verifyPerm)) || isAdmin(p);
    }

    private void verify(Player p, JsonObject j) {
        if (!canVerify(p)) return;
        long now = System.currentTimeMillis();
        Long last = lastVerify.get(p.getUniqueId());
        if (last != null && now - last < 700) return;
        lastVerify.put(p.getUniqueId(), now);
        String q = str(j, "q", "").trim();
        JsonObject o = new JsonObject();
        o.addProperty("q", q);
        JsonArray res = new JsonArray();
        if (q.length() >= 2) {
            String qn = q.replace(" ", "").toLowerCase(Locale.ROOT);
            for (License l : store.allLicenses()) {
                if (l.id.toLowerCase(Locale.ROOT).equals(qn) || l.serie.replace(" ", "").toLowerCase(Locale.ROOT).equals(qn)
                    || l.ownerName.equalsIgnoreCase(q) || l.owner.toString().equalsIgnoreCase(q)) {
                    res.add(docJson(l, now));
                    if (res.size() >= 20) break;
                }
            }
        }
        o.add("results", res);
        send(p, "verify.result", o);
        store.recordAudit(now, p.getName(), "verify", q, res.size() + " rezultate");
        scheduleSave();
    }

    // ------------------------------------------------------------------ administrare (FAdmin) - fiecare operatie re-verifica drepturile

    public boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.cityservices.admin");
    }

    private boolean canDecide(Player p, String type) {
        if (isAdmin(p)) return true;
        String perm = approvers.get(type);
        return perm != null && !perm.isEmpty() && p.hasPermission(perm);
    }

    public boolean canSeeAdmin(Player p) {
        if (isAdmin(p)) return true;
        for (String perm : approvers.values()) if (!perm.isEmpty() && p.hasPermission(perm)) return true;
        return false;
    }

    private void sendAdmin(Player p) {
        if (!canSeeAdmin(p)) return;
        long now = System.currentTimeMillis();
        JsonObject o = new JsonObject();
        o.addProperty("now", now);
        o.addProperty("admin", isAdmin(p));
        JsonArray apps = new JsonArray();
        List<Application> all = store.allApps();
        int shown = 0;
        for (int i = all.size() - 1; i >= 0 && shown < 150; i--) {
            Application a = all.get(i);
            boolean open = a.state == AppState.PENDING_APPROVAL || a.state == AppState.PENDING_EXAM;
            if (!open && shown >= 60) continue;
            if (!canDecide(p, a.type)) continue;
            JsonObject e = appJson(a);
            e.addProperty("canDecide", true);
            apps.add(e);
            shown++;
        }
        o.add("apps", apps);
        JsonArray docs = new JsonArray();
        List<License> ls = store.allLicenses();
        ls.sort((x, y) -> Long.compare(y.issued, x.issued));
        for (License l : ls) {
            if (docs.size() >= 200) break;
            if (canDecide(p, l.type)) docs.add(docJson(l, now));
        }
        o.add("docs", docs);
        JsonArray defs = new JsonArray();
        for (Def d : store.defs()) {
            JsonObject e = defJson(d, null, now);
            e.addProperty("canEdit", isAdmin(p));
            defs.add(e);
        }
        o.add("types", defs);
        JsonArray au = new JsonArray();
        List<Audit> al = store.audit();
        for (int i = al.size() - 1; i >= 0 && au.size() < 80; i--) {
            Audit a = al.get(i);
            JsonObject e = new JsonObject();
            e.addProperty("at", a.at);
            e.addProperty("by", a.by);
            e.addProperty("action", a.action);
            e.addProperty("target", a.target);
            e.addProperty("reason", a.reason);
            au.add(e);
        }
        o.add("audit", au);
        send(p, "adm", o);
    }

    private void admDecide(Player p, JsonObject j) {
        Application a = store.app(str(j, "app", ""));
        if (a == null || !canDecide(p, a.type)) return;
        boolean ok = bool(j, "ok", false);
        String reason = str(j, "reason", "").trim();
        long now = System.currentTimeMillis();
        CityStore.Result r = ok ? store.approve(a.id, p.getName(), reason, now) : store.reject(a.id, p.getName(), reason, now, new Refunder(a.card));
        if (!r.ok) {
            result(p, false, errText(r.code));
            return;
        }
        Def d = store.def(a.type);
        if (ok && r.license != null) onLicenseChanged(r.license, "Cerere aprobata", (d == null ? a.type : d.name) + " a fost aprobat.");
        else if (!ok) {
            NotifyApi.send(a.owner, NotifyCategory.ERROR, NotifyCategory.Prio.HIGH, "Cerere respinsa", (d == null ? a.type : d.name) + ": " + reason);
        }
        scheduleSave();
        result(p, true, ok ? "Cerere aprobata." : "Cerere respinsa.");
        sendAdmin(p);
        Player owner = Bukkit.getPlayer(a.owner);
        if (owner != null) sendState(owner, false);
    }

    private void admPractical(Player p, JsonObject j) {
        Application a = store.app(str(j, "app", ""));
        if (a == null || !canDecide(p, a.type)) return;
        Def d = store.def(a.type);
        if (d == null || !d.practical || a.state != AppState.PENDING_EXAM) {
            result(p, false, errText("bad_state"));
            return;
        }
        boolean pass = bool(j, "pass", false);
        long now = System.currentTimeMillis();
        CityStore.Result r = store.recordPractical(a.id, pass, now);
        store.recordAudit(now, p.getName(), "practical:" + (pass ? "pass" : "fail"), a.id, str(j, "reason", ""));
        if (r.license != null) onLicenseChanged(r.license, "Document emis", d.name + " este acum valabil.");
        else if (r.app != null && r.app.state == AppState.PENDING_APPROVAL) notifyApprovers(d, a.ownerName);
        else if (!pass) NotifyApi.send(a.owner, NotifyCategory.WARNING, NotifyCategory.Prio.IMPORTANT, "Examen practic nepromovat", d.name + ": incearca din nou cu instructorul.");
        scheduleSave();
        sendAdmin(p);
        Player owner = Bukkit.getPlayer(a.owner);
        if (owner != null) sendState(owner, false);
    }

    private void admLicense(Player p, JsonObject j) {
        License l = store.license(str(j, "id", ""));
        if (l == null || !canDecide(p, l.type)) return;
        String act = str(j, "act", "");
        Stored to = "suspend".equals(act) ? Stored.SUSPENDED : "revoke".equals(act) ? Stored.REVOKED : "reinstate".equals(act) ? Stored.ACTIVE : null;
        if (to == null) return;
        CityStore.Result r = store.setStored(l.id, to, p.getName(), str(j, "reason", ""), System.currentTimeMillis());
        if (!r.ok) {
            result(p, false, errText(r.code));
            return;
        }
        Def d = store.def(l.type);
        String nm = d == null ? l.type : d.name;
        if (to == Stored.ACTIVE) onLicenseChanged(l, "Document reactivat", nm + " e din nou valabil.");
        else {
            syncPermit(l);
            NotifyApi.send(l.owner, NotifyCategory.ALERT_CENTER, NotifyCategory.Prio.CRITICAL,
                to == Stored.SUSPENDED ? "Document suspendat" : "Document revocat", nm + ": " + l.reason);
        }
        scheduleSave();
        result(p, true, "Document actualizat.");
        sendAdmin(p);
        Player owner = Bukkit.getPlayer(l.owner);
        if (owner != null) sendState(owner, false);
    }

    private void admDef(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        Def d = store.def(str(j, "id", ""));
        if (d == null) return;
        double fee = Math.max(0, Math.min(1_000_000, num(j, "fee", d.fee)));
        double renew = Math.max(0, Math.min(1_000_000, num(j, "renewFee", d.renewFee)));
        double dup = Math.max(0, Math.min(1_000_000, num(j, "duplicateFee", d.duplicateFee)));
        int days = Math.max(1, Math.min(3650, integer(j, "validDays", d.validDays)));
        Approval ap = "MANUAL".equalsIgnoreCase(str(j, "approval", d.approval.name())) ? Approval.MANUAL : Approval.AUTO;
        d.fee = fee;
        d.renewFee = renew;
        d.duplicateFee = dup;
        d.validDays = days;
        d.approval = ap;
        if (data == null) data = new YamlConfiguration();
        String b = "overrides." + d.id + ".";
        data.set(b + "fee", fee);
        data.set(b + "renew-fee", renew);
        data.set(b + "duplicate-fee", dup);
        data.set(b + "valid-days", days);
        data.set(b + "approval", ap.name());
        store.recordAudit(System.currentTimeMillis(), p.getName(), "def", d.id, "taxa " + fee + ", valabil " + days + "z, " + ap);
        scheduleSave();
        result(p, true, "Setari salvate.");
        sendAdmin(p);
    }

    // ------------------------------------------------------------------ legatura cu permisele, notificari, expirare

    private void onLicenseChanged(License l, String title, String text) {
        syncPermit(l);
        NotifyApi.send(l.owner, NotifyCategory.SUCCESS, NotifyCategory.Prio.IMPORTANT, title, text);
        scheduleSave();
    }

    /** Acorda/retrage permisul LuckPerms (PermitsModule) in functie de valabilitatea documentului. */
    private void syncPermit(License l) {
        Def d = store.def(l.type);
        if (d == null || d.permit.isEmpty() || PermitsModule.instance == null) return;
        boolean g = store.valid(l.owner, l.type, System.currentTimeMillis());
        boolean had = granted.contains(l.id);
        OfflinePlayer off = Bukkit.getOfflinePlayer(l.owner);
        if (g && !had) {
            PermitsModule.instance.grant(off, d.permit, "primarie");
            granted.add(l.id);
            scheduleSave();
        } else if (!g && had) {
            PermitsModule.instance.revoke(off, d.permit);
            granted.remove(l.id);
            scheduleSave();
        }
    }

    private void notifyApprovers(Def d, String applicant) {
        String perm = approvers.get(d.id);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isAdmin(p) || (perm != null && !perm.isEmpty() && p.hasPermission(perm))) {
                NotifyApi.send(p, NotifyCategory.INFO, NotifyCategory.Prio.NORMAL, "Cerere noua", applicant + " a depus: " + d.name);
            }
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (License l : store.allLicenses()) syncPermit(l);
        for (License l : store.dueNotices(now, u -> Bukkit.getPlayer(u) != null)) {
            Def d = store.def(l.type);
            String nm = d == null ? l.type : d.name;
            Status s = CityRules.status(l, now, d == null ? 7 : d.warnDays);
            if (s == Status.EXPIRING) {
                NotifyApi.send(l.owner, NotifyCategory.WARNING, NotifyCategory.Prio.IMPORTANT, "Document expira curand",
                    nm + " mai e valabil " + CityRules.daysLeft(l, now) + " zile. Reinnoieste-l de la Primarie.");
            } else {
                NotifyApi.send(l.owner, NotifyCategory.ERROR, NotifyCategory.Prio.HIGH, "Document expirat", nm + " a expirat. Reinnoieste-l ca sa folosesti din nou drepturile.");
            }
            scheduleSave();
        }
    }
}
