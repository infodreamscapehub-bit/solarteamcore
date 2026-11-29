package ro.solarstudios.flowcity.bridge.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.eadmin.Db;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * Sistemul comun de notificari (API unic pentru toate modulele): categorii cu pozitie, prioritate, animatie si sunet, actiuni
 * reale verificate pe server, grupare de duplicate, limitare de ritm, istoric/arhiva per jucator, preferinte per UUID si
 * administrare din FAdmin. Pe client: toast-uri pe 5 pozitii + centru de notificari; fara modul: mesaj in chat.
 *
 * <p>API pentru alte module: {@link NotifyApi} (sau {@code plugin.notifications().send(...)} cu tipurile vechi, care se
 * mapeaza automat pe categorii). Canal "notify": client -> server: history, markRead, markAll, clear, act, prefs.get, prefs.set,
 * adm.*; server -> client: catalog, prefs, push, history, unread, open, url, adm.
 */
public final class NotifyModule extends JsonModule implements Listener {
    public enum Type {
        INFO("§b"), OK("§a"), WARN("§e"), BAD("§c"), MONEY("§6"), JOB("§d"), NEWS("§9"), PAYDAY("§a");

        final String color;

        Type(String color) {
            this.color = color;
        }
    }

    /** Un handler de actiune pe server (ex. "bp.claimall"): ruleaza pe thread-ul principal, doar pentru jucatorul care a primit notificarea. */
    public interface ActionHandler {
        void run(Player p, String arg);
    }

    /** Descrierea unei notificari (construita de {@link NotifyApi}). */
    public static final class Spec {
        public UUID to;
        public NotifyCategory cat = NotifyCategory.INFO;
        public NotifyCategory.Prio prio;
        public String title = "";
        public String text = "";
        public NotifyAction action;
        public String key = "";
        public String sound;
        public String app = "";
        /** Previzualizare/test: se trimite pe ecran dar nu se salveaza in istoric. */
        public boolean ephemeral;
        public boolean bypassLimits;
    }

    private static final class LogEntry {
        final long ts = System.currentTimeMillis();
        String who = "";
        String cat = "";
        String title = "";
        String outcome = "";
    }

    private static NotifyModule instance;

    private Db db;
    private int maxKept = 60;
    private int maxArchive = 200;
    private NotifyConfig config = new NotifyConfig();
    private NotifyRules.RateLimiter limiter = new NotifyRules.RateLimiter(4, 8);
    private NotifyRules.Grouper grouper = new NotifyRules.Grouper(4000);
    private final Map<UUID, NotifyPrefs> prefs = new ConcurrentHashMap<>();
    private final Map<String, ActionHandler> handlers = new HashMap<>();
    private final Map<String, String> handlerPerm = new HashMap<>();
    private final Map<UUID, Long> lastAct = new ConcurrentHashMap<>();
    private final Deque<LogEntry> log = new ArrayDeque<>();
    private final Deque<LogEntry> errors = new ArrayDeque<>();
    private long sent;
    private long grouped;
    private long quiet;
    private File configFile;

    public static NotifyModule get() {
        return instance;
    }

    @Override
    public String id() {
        return "notify";
    }

    @Override
    protected void onEnable() {
        instance = this;
        db = plugin.db();
        maxKept = Math.max(20, plugin.getConfig().getInt("notify.max-kept", 60));
        maxArchive = Math.max(50, plugin.getConfig().getInt("notify.max-archive", 200));
        configFile = new File(plugin.getDataFolder(), "notify-config.json");
        loadConfig();
        try {
            db.async(c -> {
                try (Statement st = c.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS core_notifications (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, type TEXT NOT NULL, title TEXT NOT NULL, text TEXT NOT NULL DEFAULT '', ts INTEGER NOT NULL, read INTEGER NOT NULL DEFAULT 0)");
                    st.execute("CREATE INDEX IF NOT EXISTS idx_notif_uuid ON core_notifications(uuid, id)");
                    String[] cols = {"app TEXT NOT NULL DEFAULT ''", "cat TEXT NOT NULL DEFAULT ''", "pr INTEGER NOT NULL DEFAULT 1",
                        "cnt INTEGER NOT NULL DEFAULT 1", "act TEXT NOT NULL DEFAULT ''"};
                    for (String col : cols) {
                        try {
                            st.execute("ALTER TABLE core_notifications ADD COLUMN " + col);
                        } catch (java.sql.SQLException ignored) {
                            // coloana exista deja
                        }
                    }
                    st.execute("CREATE TABLE IF NOT EXISTS core_notif_prefs (uuid TEXT PRIMARY KEY, json TEXT NOT NULL)");
                }
                return null;
            }).get(8, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().severe("Notificari: nu pot porni tabelele: " + e);
            return;
        }
        on("history", (p, j) -> sendHistory(p, bool(j, "open", false)));
        on("clear", (p, j) -> clear(p.getUniqueId()));
        on("markRead", (p, j) -> markRead(p.getUniqueId(), (long) num(j, "id", 0)));
        on("markAll", (p, j) -> markAll(p.getUniqueId()));
        on("act", (p, j) -> runAction(p, (long) num(j, "id", 0)));
        on("prefs.get", (p, j) -> sendPrefs(p));
        on("prefs.set", (p, j) -> setPrefs(p, j));
        on("adm.get", (p, j) -> adminGet(p));
        on("adm.set", (p, j) -> adminSet(p, j));
        on("adm.reset", (p, j) -> adminReset(p, j));
        on("adm.limits", (p, j) -> adminLimits(p, j));
        on("adm.test", (p, j) -> adminTest(p, j));
        on("adm.clearlog", (p, j) -> {
            if (!isAdmin(p)) return;
            synchronized (log) {
                log.clear();
                errors.clear();
            }
            adminGet(p);
        });
        Bukkit.getPluginManager().registerEvents(this, plugin);
        registerCommands();
    }

    // ------------------------------------------------------------------ configurare

    private void loadConfig() {
        try {
            if (configFile.isFile()) config = NotifyConfig.fromJson(new String(Files.readAllBytes(configFile.toPath()), StandardCharsets.UTF_8));
        } catch (Exception e) {
            error("config", "Nu pot citi notify-config.json: " + e.getMessage());
        }
        limiter = new NotifyRules.RateLimiter(config.ratePerSecond, config.rateBurst);
        grouper = new NotifyRules.Grouper(config.groupWindowMs);
    }

    private void saveConfig() {
        final String json = config.toJson();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                plugin.getDataFolder().mkdirs();
                Files.write(configFile.toPath(), json.getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                error("config", "Nu pot salva notify-config.json: " + e.getMessage());
            }
        });
    }

    public NotifyConfig config() {
        return config;
    }

    /** Inregistreaza o actiune de server pe care notificarile o pot invoca ({@link NotifyAction#server}). {@code permission} poate fi null. */
    public void registerAction(String id, String permission, ActionHandler h) {
        handlers.put(id, h);
        if (permission != null) handlerPerm.put(id, permission);
    }

    private void note(String who, NotifyCategory c, String title, String outcome) {
        LogEntry e = new LogEntry();
        e.who = who;
        e.cat = c == null ? "" : c.name();
        e.title = title == null ? "" : title;
        e.outcome = outcome;
        synchronized (log) {
            log.addFirst(e);
            while (log.size() > 300) log.removeLast();
        }
    }

    private void error(String where, String msg) {
        LogEntry e = new LogEntry();
        e.who = where;
        e.title = NotifyRules.clip(msg, 160);
        e.outcome = "ERROR";
        synchronized (log) {
            errors.addFirst(e);
            while (errors.size() > 100) errors.removeLast();
        }
        plugin.getLogger().warning("Notificari/" + where + ": " + msg);
    }

    private static boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.notify.admin");
    }

    // ------------------------------------------------------------------ API

    /** Trimite (si salveaza) o notificare. Poate fi apelat pe thread-ul principal. */
    public void send(UUID u, Type type, String title, String text) {
        send(u, type, title, text, null);
    }

    /** Ca {@link #send(UUID, Type, String, String)}, cu un sunet propriu al modului (ex. "payday"); null = sunetul implicit al categoriei. */
    public void send(UUID u, Type type, String title, String text, String sound) {
        send(u, type, title, text, sound, "");
    }

    /** Ca mai sus, cu aplicatia de telefon care se deschide la apasarea notificarii (sms, call, news, ads, bank, jobs; gol = niciuna). */
    public void send(UUID u, Type type, String title, String text, String sound, String appHint) {
        Spec s = new Spec();
        s.to = u;
        s.cat = NotifyCategory.fromLegacy(type.name());
        s.title = title;
        s.text = text;
        s.sound = sound;
        s.app = appHint == null ? "" : appHint.replaceAll("[^a-z]", "");
        if (!s.app.isEmpty() && NotifyAction.OPEN_TARGETS.contains("app:" + s.app)) {
            s.action = NotifyAction.open("app:" + s.app, appLabel(s.app));
        }
        send(s);
    }

    public void send(Player p, Type type, String title, String text) {
        send(p.getUniqueId(), type, title, text);
    }

    private static String appLabel(String app) {
        switch (app) {
            case "bank": return "Vezi tranzacția";
            case "jobs": return "Vezi jobul";
            case "news": return "Citește";
            case "sms": return "Deschide mesajul";
            default: return "Deschide";
        }
    }

    /** Punctul unic de intrare: valideaza, limiteaza, grupeaza, salveaza si trimite. */
    public void send(Spec s) {
        if (s == null || s.to == null || db == null) return;
        final NotifyCategory cat = s.cat == null ? NotifyCategory.INFO : s.cat;
        final NotifyConfig.Eff eff = config.get(cat);
        final String ti = NotifyRules.clip(s.title, 48) /* fara small caps: fontul Inter din client nu are literele ᴀᴛᴇᴘ... (apareau ca patratele) */;
        final String tx = NotifyRules.clip(s.text, 200);
        final Player online = Bukkit.getPlayer(s.to);
        final String who = online != null ? online.getName() : s.to.toString().substring(0, 8);
        if (ti.isEmpty()) return;
        if (!eff.enabled && !cat.mandatory() && !s.ephemeral) {
            note(who, cat, ti, "DEZACTIVAT");
            return;
        }
        final NotifyCategory.Prio prio = s.prio != null ? s.prio : eff.prio;
        final long now = System.currentTimeMillis();
        if (!s.bypassLimits && !limiter.allow(s.to, prio, now)) {
            note(who, cat, ti, "LIMITAT");
            return;
        }
        final boolean mod = online != null && plugin.channel().hasMod(online);
        final NotifyPrefs pf = prefsOf(s.to);
        final boolean quietPush = !pf.wants(eff);
        if (quietPush) quiet++;

        final String key = NotifyRules.Grouper.key(cat, ti, tx);
        if (!s.ephemeral) {
            NotifyRules.Grouper.Entry g = grouper.merge(s.to, key, now);
            if (g != null) {
                grouped++;
                note(who, cat, ti, "GRUPAT x" + g.count);
                final long gid = g.id;
                final int cnt = g.count;
                final String uk = s.to.toString();
                db.async(c -> {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE core_notifications SET cnt=?, ts=?, read=0 WHERE id=? AND uuid=?")) {
                        ps.setInt(1, cnt);
                        ps.setLong(2, now);
                        ps.setLong(3, gid);
                        ps.setString(4, uk);
                        ps.executeUpdate();
                    }
                    return null;
                });
                if (online != null && mod && !quietPush) {
                    JsonObject o = pushBody(gid, cat, prio, ti, tx, now, cnt, s, -1);
                    o.addProperty("upd", true);
                    send(online, "push", o);
                }
                return;
            }
        }

        if (s.ephemeral) {
            if (online != null && mod) send(online, "push", pushBody(0, cat, prio, ti, tx, now, 1, s, -1));
            note(who, cat, ti, "TEST");
            return;
        }

        final int read = online != null && !mod ? 1 : 0; // cine primeste in chat o vede deja
        final String uk = s.to.toString();
        final int keep = maxKept;
        final int keepArch = maxArchive;
        final String actEnc = s.action == null ? "" : s.action.encode();
        final String legacy = cat.legacyType();
        note(who, cat, ti, quietPush ? "SALVAT (fara afisare)" : "TRIMIS");
        sent++;
        db.async(c -> {
            long id;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO core_notifications(uuid, type, title, text, ts, read, app, cat, pr, cnt, act) VALUES (?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, uk);
                ps.setString(2, legacy);
                ps.setString(3, ti);
                ps.setString(4, tx);
                ps.setLong(5, now);
                ps.setInt(6, read);
                ps.setString(7, s.app == null ? "" : s.app);
                ps.setString(8, cat.name());
                ps.setInt(9, prio.ordinal());
                ps.setInt(10, 1);
                ps.setString(11, actEnc);
                ps.executeUpdate();
            }
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
                id = rs.next() ? rs.getLong(1) : 0;
            }
            prune(c, uk, now, keep, keepArch);
            int unread = 0;
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM core_notifications WHERE uuid=? AND read=0")) {
                ps.setString(1, uk);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) unread = rs.getInt(1);
                }
            }
            return new long[] {id, unread};
        }).whenComplete((res, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || res == null) {
                error("db", "Salvare esuata: " + err);
                return;
            }
            grouper.remember(s.to, key, res[0], now);
            Player p = Bukkit.getPlayer(s.to);
            if (p == null) return;
            if (plugin.channel().hasMod(p)) {
                send(p, "push", pushBody(res[0], cat, prio, ti, tx, now, 1, s, res[1]));
            } else if (!quietPush) {
                Type t = parse(legacy);
                p.sendMessage((t == null ? Type.INFO : t).color + "§l[!] §r§f" + ti + (tx.isEmpty() ? "" : " §7- " + tx.replace("|", " · ")));
            }
        }));
    }

    private JsonObject pushBody(long id, NotifyCategory cat, NotifyCategory.Prio prio, String ti, String tx, long ts, int cnt, Spec s, long unread) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("t", cat.legacyType());
        o.addProperty("cat", cat.name());
        o.addProperty("pr", prio.name());
        o.addProperty("title", ti);
        o.addProperty("text", tx);
        o.addProperty("ts", ts);
        o.addProperty("cnt", cnt);
        if (unread >= 0) o.addProperty("unread", unread);
        o.addProperty("app", s.app == null ? "" : s.app);
        if (s.sound != null && !s.sound.isEmpty()) o.addProperty("sound", s.sound);
        if (s.key != null && !s.key.isEmpty()) o.addProperty("key", NotifyRules.clip(s.key, 32));
        if (s.action != null) {
            o.addProperty("actLabel", s.action.label);
            o.addProperty("actKind", s.action.kind);
        }
        Player p = Bukkit.getPlayer(s.to);
        if (p != null && !s.ephemeral && !prefsOf(s.to).wants(config.get(cat))) o.addProperty("quiet", true);
        return o;
    }

    /** Sterge ce a expirat si limiteaza numarul de randuri pastrate (temporarele separat de arhiva celor importante). */
    private static void prune(java.sql.Connection c, String uk, long now, int keep, int keepArch) throws java.sql.SQLException {
        long h = 3_600_000L;
        String[] sql = {
            "DELETE FROM core_notifications WHERE uuid=? AND pr<=0 AND ts<?",
            "DELETE FROM core_notifications WHERE uuid=? AND pr=1 AND cat='SUCCESS' AND ts<?",
            "DELETE FROM core_notifications WHERE uuid=? AND pr=1 AND ts<?",
            "DELETE FROM core_notifications WHERE uuid=? AND pr>=2 AND ts<?"};
        long[] cut = {now - 6 * h, now - 12 * h, now - 72 * h, now - 60 * 24 * h};
        for (int i = 0; i < sql.length; i++) {
            try (PreparedStatement ps = c.prepareStatement(sql[i])) {
                ps.setString(1, uk);
                ps.setLong(2, cut[i]);
                ps.executeUpdate();
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
            "DELETE FROM core_notifications WHERE uuid=? AND pr<2 AND id NOT IN (SELECT id FROM core_notifications WHERE uuid=? AND pr<2 ORDER BY id DESC LIMIT ?)")) {
            ps.setString(1, uk);
            ps.setString(2, uk);
            ps.setInt(3, keep);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
            "DELETE FROM core_notifications WHERE uuid=? AND pr>=2 AND id NOT IN (SELECT id FROM core_notifications WHERE uuid=? AND pr>=2 ORDER BY id DESC LIMIT ?)")) {
            ps.setString(1, uk);
            ps.setString(2, uk);
            ps.setInt(3, keepArch);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ preferinte

    private NotifyPrefs prefsOf(UUID u) {
        NotifyPrefs p = prefs.get(u);
        return p == null ? new NotifyPrefs() : p;
    }

    private void loadPrefs(UUID u, Runnable then) {
        final String uk = u.toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT json FROM core_notif_prefs WHERE uuid=?")) {
                ps.setString(1, uk);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString(1) : "";
                }
            }
        }).whenComplete((json, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err == null) prefs.put(u, NotifyPrefs.fromJson(json));
            if (then != null) then.run();
        }));
    }

    private void sendPrefs(Player p) {
        JsonObject o = new JsonObject();
        o.add("prefs", prefsOf(p.getUniqueId()).toJson());
        send(p, "prefs", o);
    }

    private void setPrefs(Player p, JsonObject j) {
        if (!j.has("prefs") || !j.get("prefs").isJsonObject()) return;
        NotifyPrefs np = NotifyPrefs.fromJson(j.getAsJsonObject("prefs"));
        final UUID u = p.getUniqueId();
        prefs.put(u, np);
        final String json = np.toJson().toString();
        final String uk = u.toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO core_notif_prefs(uuid, json) VALUES (?,?) ON CONFLICT(uuid) DO UPDATE SET json=excluded.json")) {
                ps.setString(1, uk);
                ps.setString(2, json);
                ps.executeUpdate();
            }
            return null;
        });
        sendPrefs(p);
    }

    // ------------------------------------------------------------------ catalog

    private JsonObject catalog() {
        JsonArray cats = new JsonArray();
        for (NotifyCategory c : NotifyCategory.values()) {
            NotifyConfig.Eff e = config.get(c);
            JsonObject o = new JsonObject();
            o.addProperty("id", c.name());
            o.addProperty("g", c.group.name());
            o.addProperty("label", c.label);
            o.addProperty("icon", c.icon);
            o.addProperty("col", c.color);
            o.addProperty("pos", e.pos.name());
            o.addProperty("prio", e.prio.name());
            o.addProperty("ms", e.durMs);
            o.addProperty("snd", e.sound);
            o.addProperty("pitch", c.pitch);
            o.addProperty("vol", e.vol);
            o.addProperty("anim", c.anim.name());
            o.addProperty("en", e.enabled);
            o.addProperty("mand", c.mandatory());
            cats.add(o);
        }
        JsonArray groups = new JsonArray();
        for (NotifyCategory.Group g : NotifyCategory.Group.values()) {
            JsonObject o = new JsonObject();
            o.addProperty("id", g.name());
            o.addProperty("label", g.label);
            groups.add(o);
        }
        JsonObject root = new JsonObject();
        root.add("cats", cats);
        root.add("groups", groups);
        return root;
    }

    private void broadcastCatalog() {
        JsonObject cat = catalog();
        for (Player p : Bukkit.getOnlinePlayers()) send(p, "catalog", cat);
    }

    // ------------------------------------------------------------------ istoric

    private void sendHistory(Player p, boolean open) {
        final String key = p.getUniqueId().toString();
        final int limit = maxKept + maxArchive;
        db.async(c -> {
            JsonArray arr = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement("SELECT id, type, title, text, ts, read, app, cat, pr, cnt, act FROM core_notifications WHERE uuid=? ORDER BY id DESC LIMIT ?")) {
                ps.setString(1, key);
                ps.setInt(2, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        JsonObject o = new JsonObject();
                        o.addProperty("id", rs.getLong(1));
                        o.addProperty("t", rs.getString(2));
                        o.addProperty("title", rs.getString(3));
                        o.addProperty("text", rs.getString(4));
                        o.addProperty("ts", rs.getLong(5));
                        o.addProperty("read", rs.getInt(6) == 1);
                        o.addProperty("app", rs.getString(7) == null ? "" : rs.getString(7));
                        String cat = rs.getString(8);
                        o.addProperty("cat", cat == null || cat.isEmpty() ? NotifyCategory.fromLegacy(rs.getString(2)).name() : cat);
                        o.addProperty("pr", NotifyCategory.Prio.values()[Math.max(0, Math.min(4, rs.getInt(9)))].name());
                        o.addProperty("cnt", Math.max(1, rs.getInt(10)));
                        NotifyAction a = NotifyAction.decode(rs.getString(11));
                        if (a == null && o.get("app").getAsString().length() > 0 && NotifyAction.OPEN_TARGETS.contains("app:" + o.get("app").getAsString())) {
                            a = NotifyAction.open("app:" + o.get("app").getAsString(), appLabel(o.get("app").getAsString()));
                        }
                        if (a != null) {
                            o.addProperty("actLabel", a.label);
                            o.addProperty("actKind", a.kind);
                        }
                        arr.add(o);
                    }
                }
            }
            return arr;
        }).whenComplete((arr, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || arr == null || !p.isOnline()) return;
            if (plugin.channel().hasMod(p)) {
                JsonObject o = new JsonObject();
                o.add("items", arr);
                o.addProperty("open", open);
                send(p, "history", o);
            } else {
                if (arr.size() == 0) p.sendMessage("§7Nu ai nicio notificare.");
                int n = 0;
                for (int i = 0; i < arr.size() && n < 8; i++, n++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    Type t = parse(o.get("t").getAsString());
                    p.sendMessage((t == null ? Type.INFO : t).color + "• §f" + o.get("title").getAsString()
                        + (o.get("text").getAsString().isEmpty() ? "" : " §7- " + o.get("text").getAsString()));
                }
                markAll(p.getUniqueId());
            }
        }));
    }

    private void clear(UUID u) {
        final String key = u.toString();
        db.run(c -> {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM core_notifications WHERE uuid=?")) {
                ps.setString(1, key);
                ps.executeUpdate();
            }
            return null;
        });
        grouper.forget(u);
    }

    private void markRead(UUID u, long id) {
        if (id <= 0) return;
        final String key = u.toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE core_notifications SET read=1 WHERE uuid=? AND id=?")) {
                ps.setString(1, key);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
            return null;
        });
    }

    private void markAll(UUID u) {
        final String key = u.toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE core_notifications SET read=1 WHERE uuid=? AND read=0")) {
                ps.setString(1, key);
                ps.executeUpdate();
            }
            return null;
        });
    }

    private static Type parse(String s) {
        try {
            return Type.valueOf(s.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ actiuni (verificate pe server)

    private void runAction(Player p, long id) {
        if (id <= 0) return;
        long now = System.currentTimeMillis();
        Long last = lastAct.get(p.getUniqueId());
        if (last != null && now - last < 700) return; // anti-spam
        lastAct.put(p.getUniqueId(), now);
        final String key = p.getUniqueId().toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT act, ts FROM core_notifications WHERE uuid=? AND id=?")) {
                ps.setString(1, key);
                ps.setLong(2, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? new Object[] {rs.getString(1), rs.getLong(2)} : null;
                }
            }
        }).whenComplete((row, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || row == null || !p.isOnline()) return;
            NotifyAction a = NotifyAction.decode((String) row[0]);
            if (a == null) return;
            markRead(p.getUniqueId(), id);
            switch (a.kind) {
                case NotifyAction.OPEN: {
                    JsonObject o = new JsonObject();
                    o.addProperty("target", a.target);
                    send(p, "open", o);
                    break;
                }
                case NotifyAction.URL: {
                    JsonObject o = new JsonObject();
                    o.addProperty("url", a.target);
                    send(p, "url", o);
                    break;
                }
                case NotifyAction.SERVER: {
                    if (System.currentTimeMillis() - (Long) row[1] > 15 * 60_000L) {
                        Spec s = new Spec();
                        s.to = p.getUniqueId();
                        s.cat = NotifyCategory.WARNING;
                        s.title = "Acțiune expirată";
                        s.text = "Această notificare nu mai poate executa acțiunea.";
                        send(s);
                        return;
                    }
                    ActionHandler h = handlers.get(a.target);
                    String perm = handlerPerm.get(a.target);
                    if (h == null) {
                        error("action", "Handler lipsa: " + a.target);
                        return;
                    }
                    if (perm != null && !p.hasPermission(perm) && !p.isOp()) return;
                    try {
                        h.run(p, "");
                    } catch (RuntimeException ex) {
                        error("action", a.target + ": " + ex);
                    }
                    break;
                }
                default:
                    break;
            }
        }));
    }

    // ------------------------------------------------------------------ administrare (FAdmin > Notificari)

    private void adminGet(Player p) {
        if (!isAdmin(p)) return;
        JsonObject o = catalog();
        JsonArray lg = new JsonArray();
        JsonArray er = new JsonArray();
        synchronized (log) {
            int n = 0;
            for (LogEntry e : log) {
                if (n++ >= 120) break;
                lg.add(entry(e));
            }
            for (LogEntry e : errors) er.add(entry(e));
        }
        o.add("log", lg);
        o.add("errors", er);
        JsonObject st = new JsonObject();
        st.addProperty("sent", sent);
        st.addProperty("grouped", grouped);
        st.addProperty("limited", limiter.limitedCount());
        st.addProperty("quiet", quiet);
        st.addProperty("perSecond", config.ratePerSecond);
        st.addProperty("burst", config.rateBurst);
        st.addProperty("window", config.groupWindowMs);
        o.add("stats", st);
        send(p, "adm", o);
    }

    private static JsonObject entry(LogEntry e) {
        JsonObject o = new JsonObject();
        o.addProperty("ts", e.ts);
        o.addProperty("who", e.who);
        o.addProperty("cat", e.cat);
        o.addProperty("title", e.title);
        o.addProperty("out", e.outcome);
        return o;
    }

    private void adminSet(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        NotifyCategory c = NotifyCategory.parse(str(j, "id", ""));
        if (c == null) return;
        String err = config.set(c, str(j, "f", ""), str(j, "v", ""));
        if (err != null) {
            Spec s = new Spec();
            s.to = p.getUniqueId();
            s.cat = NotifyCategory.ERROR;
            s.title = "Notificări";
            s.text = err;
            s.bypassLimits = true;
            s.ephemeral = true;
            send(s);
        } else {
            saveConfig();
            broadcastCatalog();
        }
        adminGet(p);
    }

    private void adminReset(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        NotifyCategory c = NotifyCategory.parse(str(j, "id", ""));
        if (c == null) return;
        config.reset(c);
        saveConfig();
        broadcastCatalog();
        adminGet(p);
    }

    private void adminLimits(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        config.ratePerSecond = Math.max(0.5, Math.min(50, num(j, "perSecond", config.ratePerSecond)));
        config.rateBurst = Math.max(1, Math.min(100, num(j, "burst", config.rateBurst)));
        config.groupWindowMs = (long) Math.max(500, Math.min(30000, num(j, "window", config.groupWindowMs)));
        limiter = new NotifyRules.RateLimiter(config.ratePerSecond, config.rateBurst);
        grouper = new NotifyRules.Grouper(config.groupWindowMs);
        saveConfig();
        adminGet(p);
    }

    /** Previzualizare: trimite administratorului o notificare de proba a categoriei (nu se salveaza). */
    private void adminTest(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        NotifyCategory c = NotifyCategory.parse(str(j, "id", ""));
        if (c == null) return;
        Spec s = new Spec();
        s.to = p.getUniqueId();
        s.cat = c;
        s.title = c.label;
        s.text = sampleText(c);
        s.ephemeral = true;
        s.bypassLimits = true;
        send(s);
    }

    private static String sampleText(NotifyCategory c) {
        switch (c.group) {
            case BANKING: return "+1 500 lei|Exemplu de tranzacție FlowCity";
            case LIVE: return "FlowCity Creator transmite acum. Intră pe live!";
            case BATTLEPASS: return "Ai primit +250 XP. Continuă misiunile!";
            case ANNOUNCE: return "Acesta este un exemplu de anunț oficial.";
            case SYSTEM: return "Exemplu de mesaj de sistem.";
            default: return "Exemplu de notificare pentru previzualizare.";
        }
    }

    // ------------------------------------------------------------------ evenimente

    @Override
    public void onClientReady(Player p) {
        final UUID u = p.getUniqueId();
        loadPrefs(u, () -> {
            if (!p.isOnline()) return;
            send(p, "catalog", catalog());
            sendPrefs(p);
        });
        final String key = u.toString();
        db.async(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM core_notifications WHERE uuid=? AND read=0")) {
                ps.setString(1, key);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        }).whenComplete((n, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || n == null || !p.isOnline()) return;
            JsonObject o = new JsonObject();
            o.addProperty("n", n);
            send(p, "unread", o);
        }));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        limiter.forget(u);
        grouper.forget(u);
        lastAct.remove(u);
        prefs.remove(u);
    }

    /** Fara modul: dupa intrare le spunem cate notificari necitite are. */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        final Player p = e.getPlayer();
        loadPrefs(p.getUniqueId(), null);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || plugin.channel().hasMod(p)) return;
            final String key = p.getUniqueId().toString();
            db.async(c -> {
                try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM core_notifications WHERE uuid=? AND read=0")) {
                    ps.setString(1, key);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next() ? rs.getInt(1) : 0;
                    }
                }
            }).whenComplete((n, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
                if (err == null && n != null && n > 0 && p.isOnline()) {
                    p.sendMessage("§bAi §f" + n + " §bnotificari necitite. §7Scrie /notificari");
                }
            }));
        }, 100L);
    }

    // ------------------------------------------------------------------ comenzi

    private void registerCommands() {
        Commands.permission("flowcity.notify.admin", "Trimite notificari", PermissionDefault.OP);
        Commands.permission("flowcity.notify.founder", "Trimite anunturi oficiale (Founder, LIVE, sistem)", PermissionDefault.OP);
        Commands.register(plugin, "notificari", null, (s, c, l, a) -> {
            if (!(s instanceof Player)) {
                s.sendMessage("Doar jucatorii pot folosi aceasta comanda.");
                return true;
            }
            Player p = (Player) s;
            if (a.length > 0 && (a[0].equalsIgnoreCase("sterge") || a[0].equalsIgnoreCase("clear"))) {
                clear(p.getUniqueId());
                p.sendMessage("§aNotificarile au fost sterse.");
                return true;
            }
            sendHistory(p, true);
            return true;
        }, (s, c, l, a) -> a.length == 1 ? Commands.filter(java.util.Arrays.asList("sterge"), a[0]) : new ArrayList<String>(), "notif");

        Commands.register(plugin, "notify", "flowcity.notify.admin", (s, c, l, a) -> {
            if (a.length < 3) {
                s.sendMessage("§7Folosire: /notify <jucator|*> <tip sau categorie> <titlu> [| text]  (ex. info, ok, warn, bad, money, job, news, bank_in, bp_level...)");
                return true;
            }
            NotifyCategory cat = NotifyCategory.parse(a[1]);
            if (cat == null) {
                s.sendMessage("§cCategorie invalida. Foloseste unul din: " + categoryNames());
                return true;
            }
            boolean founder = !(s instanceof Player) || ((Player) s).isOp() || s.hasPermission("flowcity.notify.founder");
            if (cat.restricted() && !founder) {
                s.sendMessage("§cAceasta categorie (anunturi oficiale / LIVE / sistem) cere permisiunea flowcity.notify.founder.");
                return true;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < a.length; i++) sb.append(i > 2 ? " " : "").append(a[i]);
            String all = sb.toString();
            int bar = all.indexOf('|');
            String title = (bar < 0 ? all : all.substring(0, bar)).trim();
            String text = bar < 0 ? "" : all.substring(bar + 1).trim();
            if (a[0].equals("*")) {
                for (Player p : Bukkit.getOnlinePlayers()) sendTo(p.getUniqueId(), cat, title, text);
                s.sendMessage("§aTrimis catre toti jucatorii online.");
            } else {
                UUID u = plugin.ids().resolveAny(a[0]);
                if (u == null) {
                    s.sendMessage("§cJucator negasit.");
                    return true;
                }
                sendTo(u, cat, title, text);
                s.sendMessage("§aNotificare trimisa.");
            }
            return true;
        }, (s, c, l, a) -> {
            if (a.length == 1) {
                List<String> n = new ArrayList<>();
                n.add("*");
                for (Player p : Bukkit.getOnlinePlayers()) n.add(p.getName());
                return Commands.filter(n, a[0]);
            }
            if (a.length == 2) {
                List<String> n = new ArrayList<>();
                for (NotifyCategory k : NotifyCategory.values()) n.add(k.name().toLowerCase(Locale.ROOT));
                return Commands.filter(n, a[1]);
            }
            return new ArrayList<String>();
        });
    }

    private void sendTo(UUID u, NotifyCategory cat, String title, String text) {
        Spec s = new Spec();
        s.to = u;
        s.cat = cat;
        s.title = title;
        s.text = text;
        send(s);
    }

    private static String categoryNames() {
        StringBuilder sb = new StringBuilder();
        for (NotifyCategory k : NotifyCategory.values()) sb.append(sb.length() == 0 ? "" : ", ").append(k.name().toLowerCase(Locale.ROOT));
        return sb.toString();
    }
}
