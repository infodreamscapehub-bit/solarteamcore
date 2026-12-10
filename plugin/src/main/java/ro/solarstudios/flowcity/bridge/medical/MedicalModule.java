package ro.solarstudios.flowcity.bridge.medical;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.eadmin.Db;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;
import ro.solarstudios.flowcity.bridge.pay.PayModule;

/**
 * FlowCity Medical: donare de sange (inregistrare, programari, procedura cu animatie, istoric, stocuri, recompense),
 * spital (programari, fise medicale, internare/externare, farmacie), SMURD (apeluri, unitati, dispatch) si administrare.
 * Date in eadmin.db; permisiuni LuckPerms flowcity.medical.* (vezi medical.yml). Clientul (fila SPITAL) primeste starea
 * completa a jucatorului dupa fiecare operatie, deci toti jucatorii vad aceleasi date (sincronizat prin server).
 */
public final class MedicalModule extends JsonModule {
    private static final String P_USE = "flowcity.medical.use";
    private static final String P_STAFF = "flowcity.medical.staff";
    private static final String P_DOCTOR = "flowcity.medical.doctor";
    private static final String P_ADMIN = "flowcity.medical.admin";

    private YamlConfiguration cfg;
    private Db db;
    private final ZoneId zone = ZoneId.systemDefault();
    private final Map<UUID, Proc> procs = new HashMap<>();
    private final Map<UUID, Long> lastCall = new HashMap<>();

    private static final class Center {
        int id;
        String name;
        String world;
        double x, y, z, radius;
        boolean open;
        double reward;
    }

    private static final class Proc {
        Center center;
        int left;
        int total;
        String staff = "";
        int task = -1;
    }

    @Override
    public String id() {
        return "medical";
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        db = plugin.db();
        try {
            db.async(c -> {
                try (Statement st = c.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS med_centers (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, world TEXT NOT NULL, x REAL NOT NULL, y REAL NOT NULL, z REAL NOT NULL, radius REAL NOT NULL DEFAULT 6, open INTEGER NOT NULL DEFAULT 1, reward REAL NOT NULL DEFAULT -1)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_donors (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, blood TEXT NOT NULL, registered INTEGER NOT NULL, last INTEGER NOT NULL DEFAULT 0, total INTEGER NOT NULL DEFAULT 0, ml INTEGER NOT NULL DEFAULT 0)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_donations (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, name TEXT NOT NULL, center INTEGER NOT NULL, ml INTEGER NOT NULL, blood TEXT NOT NULL, ts INTEGER NOT NULL, staff TEXT NOT NULL DEFAULT '')");
                    st.execute("CREATE INDEX IF NOT EXISTS idx_med_don ON med_donations(uuid, id)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_stock (center INTEGER NOT NULL, blood TEXT NOT NULL, units INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(center, blood))");
                    st.execute("CREATE TABLE IF NOT EXISTS med_stock_log (id INTEGER PRIMARY KEY AUTOINCREMENT, center INTEGER NOT NULL, blood TEXT NOT NULL, delta INTEGER NOT NULL, reason TEXT NOT NULL, actor TEXT NOT NULL, ts INTEGER NOT NULL)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_appts (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, name TEXT NOT NULL, center INTEGER NOT NULL, kind TEXT NOT NULL, slot INTEGER NOT NULL, status TEXT NOT NULL, staff TEXT NOT NULL DEFAULT '', created INTEGER NOT NULL)");
                    st.execute("CREATE INDEX IF NOT EXISTS idx_med_appt ON med_appts(uuid, id)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_records (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, name TEXT NOT NULL, ts INTEGER NOT NULL, author TEXT NOT NULL, kind TEXT NOT NULL, diagnosis TEXT NOT NULL DEFAULT '', text TEXT NOT NULL DEFAULT '')");
                    st.execute("CREATE INDEX IF NOT EXISTS idx_med_rec ON med_records(uuid, id)");
                    st.execute("CREATE TABLE IF NOT EXISTS med_admissions (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, name TEXT NOT NULL, center INTEGER NOT NULL, ward TEXT NOT NULL DEFAULT '', reason TEXT NOT NULL DEFAULT '', ts_in INTEGER NOT NULL, ts_out INTEGER NOT NULL DEFAULT 0, by_who TEXT NOT NULL DEFAULT '', summary TEXT NOT NULL DEFAULT '')");
                    st.execute("CREATE TABLE IF NOT EXISTS med_units (id INTEGER PRIMARY KEY AUTOINCREMENT, callsign TEXT NOT NULL UNIQUE, status TEXT NOT NULL DEFAULT 'disponibila', crew TEXT NOT NULL DEFAULT '')");
                    st.execute("CREATE TABLE IF NOT EXISTS med_calls (id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, uuid TEXT NOT NULL, name TEXT NOT NULL, world TEXT NOT NULL, x REAL NOT NULL, y REAL NOT NULL, z REAL NOT NULL, text TEXT NOT NULL, priority INTEGER NOT NULL DEFAULT 2, status TEXT NOT NULL DEFAULT 'deschis', unit INTEGER NOT NULL DEFAULT 0, report TEXT NOT NULL DEFAULT '', closed INTEGER NOT NULL DEFAULT 0)");
                    try {
                        st.execute("ALTER TABLE med_calls ADD COLUMN kind TEXT NOT NULL DEFAULT 'general'");
                    } catch (SQLException ignored) {
                        // coloana exista deja
                    }
                    try {
                        st.execute("ALTER TABLE med_calls ADD COLUMN by_name TEXT NOT NULL DEFAULT ''");
                    } catch (SQLException ignored) {
                        // coloana exista deja
                    }
                    st.execute("CREATE TABLE IF NOT EXISTS med_staff (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, rank TEXT NOT NULL, center INTEGER NOT NULL DEFAULT 0)");
                }
                return null;
            }).get(8, TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().severe("Medical: nu pot porni baza de date: " + e);
            return;
        }
        cfg = ModConfig.load(plugin, "medical");
        Commands.permission(P_USE, "Foloseste sistemul medical (donare, programari, SMURD)", PermissionDefault.TRUE);
        Commands.permission(P_STAFF, "Personal medical: dispatch, programari, stoc, note", PermissionDefault.OP);
        Commands.permission(P_DOCTOR, "Medic: consultatii, diagnostic, internare/externare", PermissionDefault.OP);
        Commands.permission(P_ADMIN, "Administreaza sistemul medical", PermissionDefault.OP);

        on("refresh", (p, j) -> sendState(p, false));
        on("register", this::register);
        on("unregister", (p, j) -> mut(p, c -> {
            exec(c, "DELETE FROM med_donors WHERE uuid=?", p.getUniqueId().toString());
            return "Nu mai esti inregistrat ca donator. Istoricul donarilor ramane.";
        }));
        on("book", this::book);
        on("appt_cancel", this::apptCancel);
        on("appt_status", this::apptStatus);
        on("donate_start", (p, j) -> donateStart(p, p, integer(j, "center", 0)));
        on("donate_for", this::donateFor);
        on("donate_cancel", (p, j) -> cancelProc(p.getUniqueId(), "Procedura anulata. Nu se intampla nimic, poti reveni oricand."));
        on("patient", this::patient);
        on("record_add", this::recordAdd);
        on("admit", this::admit);
        on("discharge", this::discharge);
        on("stock_use", this::stockUse);
        on("stock_adjust", this::stockAdjust);
        on("pharm_buy", this::pharmBuy);
        on("call", (p, j) -> call(p, str(j, "text", ""), integer(j, "priority", 0), str(j, "kind", "general")));
        on("call_update", this::callUpdate);
        on("unit_save", this::unitSave);
        on("unit_delete", this::unitDelete);
        on("center_save", this::centerSave);
        on("center_delete", this::centerDelete);
        on("cfg_save", this::cfgSave);
        on("staff_set", this::staffSet);
        on("staff_remove", this::staffRemove);

        Commands.register(plugin, "spital", null, (s, c, l, a) -> {
            if (!(s instanceof Player)) {
                s.sendMessage("Comanda e pentru jucatori.");
                return true;
            }
            Player p = (Player) s;
            if (a.length >= 1 && "reload".equalsIgnoreCase(a[0])) {
                if (!admin(p)) return true;
                cfg = ModConfig.load(plugin, "medical");
                p.sendMessage("§aConfigurarea medicala reincarcata.");
                return true;
            }
            if (!p.hasPermission(P_USE)) {
                p.sendMessage("§cNu ai permisiunea.");
                return true;
            }
            if (plugin.channel().hasMod(p)) sendState(p, true);
            else p.sendMessage("§7Sistemul medical foloseste interfata modului FlowCity. Pentru urgente: §e/smurd <descriere>§7.");
            return true;
        }, null, "medical", "donare");
        Commands.register(plugin, "smurd", null, (s, c, l, a) -> {
            if (!(s instanceof Player)) {
                s.sendMessage("Comanda e pentru jucatori.");
                return true;
            }
            Player p = (Player) s;
            if (a.length == 0) {
                p.sendMessage("§7Folosire: §e/smurd <ce s-a intamplat>");
                return true;
            }
            call(p, String.join(" ", a), 0, "general");
            return true;
        }, null, "ambulanta");
    }

    @Override
    public void onClientReady(Player p) {
        // starea se cere cand se deschide ecranul; nimic de trimis la intrare
    }

    @Override
    public void disable() {
        for (UUID u : new ArrayList<>(procs.keySet())) cancelProc(u, null);
    }

    // ------------------------------------------------------------------ permisiuni

    private boolean admin(Player p) {
        if (p.hasPermission(P_ADMIN)) return true;
        note(p, false, "Nu ai permisiunea de administrare medicala (" + P_ADMIN + ").");
        return false;
    }

    private static boolean isAdmin(Player p) {
        return p.hasPermission(P_ADMIN);
    }

    private static boolean isDoctor(Player p) {
        return p.hasPermission(P_DOCTOR) || isAdmin(p);
    }

    private static boolean isStaff(Player p) {
        return p.hasPermission(P_STAFF) || p.hasPermission("flowcity.ems.officer") || isDoctor(p);
    }

    private boolean staff(Player p) {
        if (isStaff(p)) return true;
        note(p, false, "Doar personalul medical poate face asta (" + P_STAFF + ").");
        return false;
    }

    private boolean doctor(Player p) {
        if (isDoctor(p)) return true;
        note(p, false, "Doar medicii pot face asta (" + P_DOCTOR + ").");
        return false;
    }

    // ------------------------------------------------------------------ utilitare SQL / mesaje

    private static int exec(Connection c, String sql, Object... a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < a.length; i++) ps.setObject(i + 1, a[i]);
            return ps.executeUpdate();
        }
    }

    private static long one(Connection c, String sql, Object... a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < a.length; i++) ps.setObject(i + 1, a[i]);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : -1;
            }
        }
    }

    private static JsonArray rows(Connection c, String sql, Object... a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < a.length; i++) ps.setObject(i + 1, a[i]);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                JsonArray out = new JsonArray();
                while (rs.next()) {
                    JsonObject o = new JsonObject();
                    for (int k = 1; k <= md.getColumnCount(); k++) {
                        Object v = rs.getObject(k);
                        String n = md.getColumnLabel(k);
                        if (v instanceof Number) o.addProperty(n, (Number) v);
                        else o.addProperty(n, v == null ? "" : v.toString());
                    }
                    out.add(o);
                }
                return out;
            }
        }
    }

    private static Center center(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, name, world, x, y, z, radius, open, reward FROM med_centers WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Center ce = new Center();
                ce.id = rs.getInt(1);
                ce.name = rs.getString(2);
                ce.world = rs.getString(3);
                ce.x = rs.getDouble(4);
                ce.y = rs.getDouble(5);
                ce.z = rs.getDouble(6);
                ce.radius = rs.getDouble(7);
                ce.open = rs.getInt(8) == 1;
                ce.reward = rs.getDouble(9);
                return ce;
            }
        }
    }

    private void note(Player p, boolean ok, String text) {
        if (p == null || !p.isOnline()) return;
        if (plugin.channel().hasMod(p)) {
            JsonObject o = new JsonObject();
            o.addProperty("ok", ok);
            o.addProperty("text", text);
            send(p, "msg", o);
        } else {
            p.sendMessage((ok ? "§a" : "§c") + text);
        }
    }

    /** Ruleaza o operatie pe thread-ul DB; rezultatul "!text" = eroare, "text" = succes, null = tacut. Apoi retrimite starea. */
    private void mut(Player p, Db.SqlFn<String> fn) {
        db.async(fn).whenComplete((r, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                note(p, false, "Eroare interna, incearca din nou.");
                return;
            }
            if (r != null) note(p, !r.startsWith("!"), r.startsWith("!") ? r.substring(1) : r);
            sendState(p, false);
        }));
    }

    // ------------------------------------------------------------------ starea trimisa clientului

    private void sendState(Player p, boolean open) {
        final UUID u = p.getUniqueId();
        final boolean st = isStaff(p);
        final boolean doc = isDoctor(p);
        final boolean ad = isAdmin(p);
        final long now = System.currentTimeMillis();
        db.async(c -> buildState(c, u, st, doc, ad, now)).whenComplete((o, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || o == null || !p.isOnline()) return;
            send(p, open ? "open" : "state", o);
        }));
    }

    private JsonObject buildState(Connection c, UUID u, boolean st, boolean doc, boolean ad, long now) throws SQLException {
        String id = u.toString();
        JsonObject o = new JsonObject();
        JsonObject perms = new JsonObject();
        perms.addProperty("staff", st);
        perms.addProperty("doctor", doc);
        perms.addProperty("admin", ad);
        o.add("perms", perms);
        o.add("centers", rows(c, "SELECT id, name, world, x, y, z, radius, open, reward FROM med_centers ORDER BY id"));
        o.add("stock", rows(c, "SELECT center, blood, units FROM med_stock"));
        JsonArray donor = rows(c, "SELECT blood, registered, last, total, ml FROM med_donors WHERE uuid=?", id);
        if (donor.size() > 0) o.add("donor", donor.get(0));
        o.add("myDonations", rows(c, "SELECT d.ts, d.ml, d.blood, COALESCE(c.name, '?') AS center FROM med_donations d LEFT JOIN med_centers c ON c.id = d.center WHERE d.uuid=? ORDER BY d.id DESC LIMIT 20", id));
        o.add("myAppts", rows(c, "SELECT a.id, a.kind, a.slot, a.status, COALESCE(c.name, '?') AS center, a.center AS cid FROM med_appts a LEFT JOIN med_centers c ON c.id = a.center WHERE a.uuid=? ORDER BY a.id DESC LIMIT 15", id));
        o.add("myRecords", rows(c, "SELECT ts, author, kind, diagnosis, text FROM med_records WHERE uuid=? ORDER BY id DESC LIMIT 30", id));
        JsonArray mc = rows(c, "SELECT id, ts, text, priority, status, unit, kind FROM med_calls WHERE uuid=? AND closed=0 ORDER BY id DESC LIMIT 1", id);
        if (mc.size() > 0) o.add("myCall", mc.get(0));
        // programari: sloturi libere
        int cap = Math.max(1, cfg.getInt("appointments.capacity", 2));
        Map<Long, Integer> byCenterless = new HashMap<>();
        JsonArray taken = rows(c, "SELECT center, slot, COUNT(*) AS n FROM med_appts WHERE slot>=? AND status IN ('pending','confirmed') GROUP BY center, slot", now);
        o.add("taken", taken);
        o.addProperty("capacity", cap);
        JsonArray slots = new JsonArray();
        for (long t : MedicalRules.slots(now, cfg.getInt("appointments.start-hour", 8), cfg.getInt("appointments.end-hour", 22),
            cfg.getInt("appointments.step-minutes", 30), Math.max(1, cfg.getInt("appointments.show-slots", 10)),
            cfg.getInt("appointments.lead-minutes", 10), zone, byCenterless, cap)) slots.add(t);
        o.add("slots", slots);
        o.addProperty("cooldownHours", cfg.getDouble("donation.cooldown-hours", 72));
        o.addProperty("lowStock", cfg.getInt("donation.low-stock", 3));
        o.addProperty("requireStaff", cfg.getBoolean("donation.require-staff", false));
        o.addProperty("procSeconds", cfg.getInt("donation.procedure-seconds", 25));
        o.addProperty("now", now);
        JsonArray bloods = new JsonArray();
        for (String b : MedicalRules.BLOOD) bloods.add(b);
        o.add("bloods", bloods);
        JsonArray kinds = new JsonArray();
        for (String k : cfg.getStringList("records.kinds")) kinds.add(k);
        o.add("kinds", kinds);
        JsonArray staffKinds = new JsonArray();
        for (String k : cfg.getStringList("records.staff-kinds")) staffKinds.add(k);
        o.add("staffKinds", staffKinds);
        // farmacie
        JsonArray ph = new JsonArray();
        ConfigurationSection ps = cfg.getConfigurationSection("pharmacy");
        if (ps != null) {
            for (String k : ps.getKeys(false)) {
                boolean so = ps.getBoolean(k + ".staff-only", false);
                if (so && !st) continue;
                JsonObject e = new JsonObject();
                e.addProperty("id", k);
                e.addProperty("name", ps.getString(k + ".name", k));
                e.addProperty("price", ps.getDouble(k + ".price", 0));
                e.addProperty("staffOnly", so);
                ph.add(e);
            }
        }
        o.add("pharmacy", ph);
        if (st) {
            o.add("calls", rows(c, "SELECT id, ts, name, world, x, y, z, text, priority, status, unit, report, kind, by_name FROM med_calls WHERE closed=0 ORDER BY priority DESC, id LIMIT 40"));
            o.add("units", rows(c, "SELECT id, callsign, status, crew FROM med_units ORDER BY callsign"));
            o.add("queue", rows(c, "SELECT a.id, a.uuid, a.name, a.kind, a.slot, a.status, COALESCE(c.name, '?') AS center, COALESCE(d.blood, '') AS blood FROM med_appts a LEFT JOIN med_centers c ON c.id = a.center LEFT JOIN med_donors d ON d.uuid = a.uuid WHERE a.status IN ('pending','confirmed') AND a.slot < ? ORDER BY a.slot LIMIT 60", now + 3 * 86_400_000L));
            o.add("admissions", rows(c, "SELECT m.id, m.name, COALESCE(c.name, '?') AS center, m.ward, m.reason, m.ts_in FROM med_admissions m LEFT JOIN med_centers c ON c.id = m.center WHERE m.ts_out=0 ORDER BY m.id DESC LIMIT 40"));
            o.add("recentDonations", rows(c, "SELECT d.name, d.blood, d.ts, COALESCE(c.name, '?') AS center FROM med_donations d LEFT JOIN med_centers c ON c.id = d.center ORDER BY d.id DESC LIMIT 12"));
            o.add("donors", rows(c, "SELECT COUNT(*) AS n, COALESCE(SUM(total),0) AS donations FROM med_donors"));
        }
        if (ad) {
            o.add("staffList", rows(c, "SELECT name, rank, center FROM med_staff ORDER BY name"));
            JsonArray ranks = new JsonArray();
            ConfigurationSection rs = cfg.getConfigurationSection("ranks");
            if (rs != null) {
                for (String k : rs.getKeys(false)) {
                    JsonObject r = new JsonObject();
                    r.addProperty("id", k);
                    r.addProperty("label", rs.getString(k + ".label", k));
                    ranks.add(r);
                }
            }
            o.add("ranks", ranks);
            JsonObject cf = new JsonObject();
            cf.addProperty("cooldownHours", cfg.getDouble("donation.cooldown-hours", 72));
            cf.addProperty("procedureSeconds", cfg.getInt("donation.procedure-seconds", 25));
            cf.addProperty("rewardMoney", cfg.getDouble("donation.reward-money", 250));
            cf.addProperty("walkIn", cfg.getBoolean("donation.walk-in", true));
            cf.addProperty("requireStaff", cfg.getBoolean("donation.require-staff", false));
            cf.addProperty("lowStock", cfg.getInt("donation.low-stock", 3));
            o.add("cfg", cf);
            o.add("stockLog", rows(c, "SELECT l.blood, l.delta, l.reason, l.actor, l.ts, COALESCE(c.name, '?') AS center FROM med_stock_log l LEFT JOIN med_centers c ON c.id = l.center ORDER BY l.id DESC LIMIT 15"));
        }
        return o;
    }

    // ------------------------------------------------------------------ donator + programari

    private void register(Player p, JsonObject j) {
        final String blood = MedicalRules.blood(str(j, "blood", ""));
        if (blood == null) {
            note(p, false, "Alege o grupa de sange valida.");
            return;
        }
        if (!bool(j, "consent", false)) {
            note(p, false, "Donarea e voluntara: bifeaza acordul ca sa te inregistrezi.");
            return;
        }
        final String id = p.getUniqueId().toString();
        final String name = p.getName();
        final long now = System.currentTimeMillis();
        mut(p, c -> {
            exec(c, "INSERT INTO med_donors(uuid, name, blood, registered) VALUES (?,?,?,?) "
                + "ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, blood=excluded.blood", id, name, blood, now);
            return "Inregistrat ca donator (grupa " + blood + "). Multumim!";
        });
    }

    private void book(Player p, JsonObject j) {
        final int centerId = integer(j, "center", 0);
        final String kind = "consultatie".equals(str(j, "kind", "donare")) ? "consultatie" : "donare";
        final long slot = (long) num(j, "slot", 0);
        final String id = p.getUniqueId().toString();
        final String name = p.getName();
        final long now = System.currentTimeMillis();
        final int cap = Math.max(1, cfg.getInt("appointments.capacity", 2));
        final int maxActive = Math.max(1, cfg.getInt("appointments.max-active", 3));
        mut(p, c -> {
            Center ce = center(c, centerId);
            if (ce == null || !ce.open) return "!Centrul nu exista sau e inchis.";
            if ("donare".equals(kind) && one(c, "SELECT COUNT(*) FROM med_donors WHERE uuid=?", id) < 1) return "!Inregistreaza-te mai intai ca donator.";
            if (one(c, "SELECT COUNT(*) FROM med_appts WHERE uuid=? AND status IN ('pending','confirmed') AND slot>=?", id, now - 1_800_000L) >= maxActive) {
                return "!Ai deja " + maxActive + " programari active.";
            }
            Map<Long, Integer> taken = new HashMap<>();
            for (com.google.gson.JsonElement e : rows(c, "SELECT slot, COUNT(*) AS n FROM med_appts WHERE center=? AND slot>=? AND status IN ('pending','confirmed') GROUP BY slot", centerId, now)) {
                taken.put(e.getAsJsonObject().get("slot").getAsLong(), e.getAsJsonObject().get("n").getAsInt());
            }
            List<Long> ok = MedicalRules.slots(now, cfg.getInt("appointments.start-hour", 8), cfg.getInt("appointments.end-hour", 22),
                cfg.getInt("appointments.step-minutes", 30), 200, cfg.getInt("appointments.lead-minutes", 10), zone, taken, cap);
            if (!ok.contains(slot)) return "!Intervalul nu mai e disponibil. Alege altul.";
            if (one(c, "SELECT COUNT(*) FROM med_appts WHERE uuid=? AND slot=? AND status IN ('pending','confirmed')", id, slot) > 0) return "!Ai deja o programare la ora aceea.";
            exec(c, "INSERT INTO med_appts(uuid, name, center, kind, slot, status, created) VALUES (?,?,?,?,?,'pending',?)", id, name, centerId, kind, slot, now);
            return "Programare creata la " + ce.name + ".";
        });
    }

    private void apptCancel(Player p, JsonObject j) {
        final long id = (long) num(j, "id", -1);
        final String uuid = p.getUniqueId().toString();
        final boolean st = isStaff(p);
        mut(p, c -> {
            int n = st ? exec(c, "UPDATE med_appts SET status='cancelled' WHERE id=? AND status IN ('pending','confirmed')", id)
                : exec(c, "UPDATE med_appts SET status='cancelled' WHERE id=? AND uuid=? AND status IN ('pending','confirmed')", id, uuid);
            return n > 0 ? "Programare anulata." : "!Programarea nu poate fi anulata.";
        });
    }

    private void apptStatus(Player p, JsonObject j) {
        if (!staff(p)) return;
        final long id = (long) num(j, "id", -1);
        final String status = str(j, "status", "");
        if (!MedicalRules.apptStatus(status)) {
            note(p, false, "Stare invalida.");
            return;
        }
        final String who = p.getName();
        mut(p, c -> {
            int n = exec(c, "UPDATE med_appts SET status=?, staff=? WHERE id=?", status, who, id);
            return n > 0 ? "Programare actualizata: " + status + "." : "!Programarea nu exista.";
        });
    }

    // ------------------------------------------------------------------ procedura de donare

    private void donateFor(Player staffP, JsonObject j) {
        if (!staff(staffP)) return;
        Player donor = Bukkit.getPlayerExact(str(j, "name", ""));
        if (donor == null) {
            note(staffP, false, "Jucatorul nu e online.");
            return;
        }
        donateStart(donor, staffP, integer(j, "center", 0));
    }

    /** Porneste procedura pentru {@code donor}; {@code by} e donorul insusi sau membrul personalului care a pornit-o. */
    private void donateStart(Player donor, Player by, int centerId) {
        final boolean self = donor == by;
        if (self && cfg.getBoolean("donation.require-staff", false)) {
            note(by, false, "Procedura trebuie pornita de un membru al personalului medical.");
            return;
        }
        if (procs.containsKey(donor.getUniqueId())) {
            note(by, false, "O procedura e deja in curs.");
            return;
        }
        final String id = donor.getUniqueId().toString();
        final long now = System.currentTimeMillis();
        final boolean walkIn = cfg.getBoolean("donation.walk-in", true);
        final double cooldown = cfg.getDouble("donation.cooldown-hours", 72);
        db.async(c -> {
            Center ce = center(c, centerId);
            if (ce == null || !ce.open) return new Object[] {"Centrul nu exista sau e inchis.", null};
            JsonArray d = rows(c, "SELECT blood, last FROM med_donors WHERE uuid=?", id);
            if (d.size() == 0) return new Object[] {"Donatorul nu e inregistrat.", null};
            long left = MedicalRules.cooldownLeft(d.get(0).getAsJsonObject().get("last").getAsLong(), now, cooldown);
            if (left > 0) return new Object[] {"Poti dona din nou peste " + fmt(left) + ".", null};
            if (!walkIn && one(c, "SELECT COUNT(*) FROM med_appts WHERE uuid=? AND center=? AND kind='donare' AND status IN ('pending','confirmed') AND slot BETWEEN ? AND ?",
                id, centerId, now - 1_800_000L, now + 1_800_000L) < 1) {
                return new Object[] {"Ai nevoie de o programare activa la acest centru.", null};
            }
            return new Object[] {null, ce};
        }).whenComplete((r, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || r == null) {
                note(by, false, "Eroare interna.");
                return;
            }
            Object[] res = (Object[]) r;
            if (res[0] != null) {
                note(by, false, (self ? "" : donor.getName() + ": ") + res[0]);
                return;
            }
            Center ce = (Center) res[1];
            if (!donor.isOnline() || procs.containsKey(donor.getUniqueId())) return;
            if (!inCenter(donor, ce)) {
                note(by, false, (self ? "Trebuie sa fii la " : donor.getName() + " trebuie sa fie la ") + ce.name + " (max " + (int) ce.radius + " blocuri).");
                return;
            }
            beginProc(donor, ce, self ? "" : by.getName());
        }));
    }

    private static boolean inCenter(Player p, Center ce) {
        Location l = p.getLocation();
        if (l.getWorld() == null || !l.getWorld().getName().equals(ce.world)) return false;
        return MedicalRules.within(l.getX() - ce.x, l.getY() - ce.y, l.getZ() - ce.z, ce.radius);
    }

    private void beginProc(Player donor, Center ce, String staffName) {
        final Proc pr = new Proc();
        pr.center = ce;
        pr.total = Math.max(5, cfg.getInt("donation.procedure-seconds", 25));
        pr.left = pr.total;
        pr.staff = staffName;
        procs.put(donor.getUniqueId(), pr);
        final UUID u = donor.getUniqueId();
        sendProc(donor, pr);
        note(donor, true, "Procedura de donare a inceput. Ramai langa centru " + pr.total + " secunde.");
        pr.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player d = Bukkit.getPlayer(u);
            if (d == null || !d.isOnline()) {
                cancelProc(u, null);
                return;
            }
            if (!inCenter(d, pr.center)) {
                cancelProc(u, "Procedura intrerupta: te-ai departat de centru. Nu se intampla nimic, poti reveni oricand.");
                return;
            }
            pr.left--;
            if (pr.left % 5 == 0) d.getWorld().spawnParticle(Particle.HEART, d.getLocation().add(0, 2.1, 0), 1, 0.2, 0.1, 0.2, 0);
            if (pr.left <= 0) {
                finishProc(d, pr);
                return;
            }
            sendProc(d, pr);
        }, 20L, 20L).getTaskId();
    }

    private void sendProc(Player d, Proc pr) {
        JsonObject o = new JsonObject();
        o.addProperty("left", pr.left);
        o.addProperty("total", pr.total);
        o.addProperty("center", pr.center.name);
        o.addProperty("staff", pr.staff);
        o.addProperty("ml", cfg.getInt("donation.ml", 450));
        send(d, "proc", o);
    }

    private void cancelProc(UUID u, String why) {
        Proc pr = procs.remove(u);
        if (pr == null) return;
        if (pr.task >= 0) Bukkit.getScheduler().cancelTask(pr.task);
        Player d = Bukkit.getPlayer(u);
        if (d == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("left", -1);
        send(d, "proc", o);
        if (why != null) note(d, false, why);
    }

    private void finishProc(Player d, Proc pr) {
        procs.remove(d.getUniqueId());
        if (pr.task >= 0) Bukkit.getScheduler().cancelTask(pr.task);
        final String id = d.getUniqueId().toString();
        final String name = d.getName();
        final long now = System.currentTimeMillis();
        final int ml = cfg.getInt("donation.ml", 450);
        final int units = Math.max(1, cfg.getInt("donation.units", 1));
        final Center ce = pr.center;
        final String staffName = pr.staff;
        final double reward = ce.reward >= 0 ? ce.reward : cfg.getDouble("donation.reward-money", 250);
        db.async(c -> {
            JsonArray dn = rows(c, "SELECT blood FROM med_donors WHERE uuid=?", id);
            if (dn.size() == 0) return null;
            String blood = dn.get(0).getAsJsonObject().get("blood").getAsString();
            exec(c, "INSERT INTO med_donations(uuid, name, center, ml, blood, ts, staff) VALUES (?,?,?,?,?,?,?)", id, name, ce.id, ml, blood, now, staffName);
            exec(c, "UPDATE med_donors SET last=?, total=total+1, ml=ml+?, name=? WHERE uuid=?", now, ml, name, id);
            exec(c, "INSERT INTO med_stock(center, blood, units) VALUES (?,?,?) ON CONFLICT(center, blood) DO UPDATE SET units = units + excluded.units", ce.id, blood, units);
            exec(c, "INSERT INTO med_stock_log(center, blood, delta, reason, actor, ts) VALUES (?,?,?,?,?,?)", ce.id, blood, units, "donare " + name, staffName.isEmpty() ? name : staffName, now);
            exec(c, "UPDATE med_appts SET status='done', staff=? WHERE uuid=? AND center=? AND kind='donare' AND status IN ('pending','confirmed') AND slot BETWEEN ? AND ?", staffName, id, ce.id, now - 1_800_000L, now + 1_800_000L);
            return blood;
        }).whenComplete((blood, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            JsonObject end = new JsonObject();
            end.addProperty("left", 0);
            send(d, "proc", end);
            if (err != null || blood == null) {
                note(d, false, "Donarea nu a putut fi inregistrata.");
                return;
            }
            if (reward > 0) plugin.money().deposit(d.getUniqueId(), reward);
            for (String cmd : cfg.getStringList("donation.reward-commands")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", name).replace("%amount%", String.valueOf((long) reward)));
            }
            String text = "Ai donat " + ml + " ml (" + blood + ") la " + ce.name + (reward > 0 ? ". Recompensa: " + (long) reward + "$." : ".") + " Multumim!";
            NotifyModule nm = NotifyModule.get();
            if (nm != null) nm.send(d, NotifyModule.Type.OK, "Donare finalizata", text);
            note(d, true, text);
            plugin.getLogger().info("Medical: " + name + " a donat la " + ce.name + " (" + blood + ").");
            sendState(d, false);
        }));
    }

    // ------------------------------------------------------------------ pacienti, fise, internari

    private OfflinePlayer lookup(Player asker, String name) {
        String n = MedicalRules.clean(name, 16);
        if (n.isEmpty()) {
            note(asker, false, "Scrie numele jucatorului.");
            return null;
        }
        Player on = Bukkit.getPlayerExact(n);
        if (on != null) return on;
        OfflinePlayer op = Bukkit.getOfflinePlayer(n);
        if (!op.hasPlayedBefore()) {
            note(asker, false, "Jucatorul '" + n + "' nu a mai intrat pe server.");
            return null;
        }
        return op;
    }

    private void patient(Player p, JsonObject j) {
        if (!staff(p)) return;
        final OfflinePlayer op = lookup(p, str(j, "name", ""));
        if (op == null) return;
        final String id = op.getUniqueId().toString();
        final String nm = op.getName() == null ? str(j, "name", "?") : op.getName();
        db.async(c -> {
            JsonObject o = new JsonObject();
            o.addProperty("name", nm);
            JsonArray d = rows(c, "SELECT blood, last, total, ml FROM med_donors WHERE uuid=?", id);
            if (d.size() > 0) o.add("donor", d.get(0));
            o.add("records", rows(c, "SELECT ts, author, kind, diagnosis, text FROM med_records WHERE uuid=? ORDER BY id DESC LIMIT 40", id));
            o.add("admissions", rows(c, "SELECT m.id, COALESCE(c.name,'?') AS center, m.ward, m.reason, m.ts_in, m.ts_out, m.summary FROM med_admissions m LEFT JOIN med_centers c ON c.id = m.center WHERE m.uuid=? ORDER BY m.id DESC LIMIT 15", id));
            o.add("donations", rows(c, "SELECT ts, ml, blood FROM med_donations WHERE uuid=? ORDER BY id DESC LIMIT 10", id));
            return o;
        }).whenComplete((o, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || o == null) {
                note(p, false, "Eroare interna.");
                return;
            }
            send(p, "patient", o);
        }));
    }

    private void recordAdd(Player p, JsonObject j) {
        if (!staff(p)) return;
        final String kind = MedicalRules.clean(str(j, "kind", "nota"), 24).toLowerCase(Locale.ROOT);
        List<String> allowed = isDoctor(p) ? cfg.getStringList("records.kinds") : cfg.getStringList("records.staff-kinds");
        if (!allowed.contains(kind)) {
            note(p, false, "Nu poti scrie intrari de tip '" + kind + "'.");
            return;
        }
        final String text = MedicalRules.clean(str(j, "text", ""), 400);
        final String diag = MedicalRules.clean(str(j, "diagnosis", ""), 80);
        if (text.isEmpty() && diag.isEmpty()) {
            note(p, false, "Scrie un diagnostic sau o descriere.");
            return;
        }
        final OfflinePlayer op = lookup(p, str(j, "name", ""));
        if (op == null) return;
        final String id = op.getUniqueId().toString();
        final String nm = op.getName() == null ? str(j, "name", "?") : op.getName();
        final String author = p.getName();
        final long now = System.currentTimeMillis();
        db.async(c -> {
            exec(c, "INSERT INTO med_records(uuid, name, ts, author, kind, diagnosis, text) VALUES (?,?,?,?,?,?,?)", id, nm, now, author, kind, diag, text);
            return null;
        }).whenComplete((v, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                note(p, false, "Eroare interna.");
                return;
            }
            note(p, true, "Intrare adaugata in fisa lui " + nm + ".");
            Player t = Bukkit.getPlayer(op.getUniqueId());
            if (t != null && t != p) note(t, true, "Fisa ta medicala a fost actualizata de " + author + ".");
            patient(p, jsonName(nm));
        }));
    }

    private static JsonObject jsonName(String n) {
        JsonObject o = new JsonObject();
        o.addProperty("name", n);
        return o;
    }

    private void admit(Player p, JsonObject j) {
        if (!doctor(p)) return;
        final OfflinePlayer op = lookup(p, str(j, "name", ""));
        if (op == null) return;
        final int centerId = integer(j, "center", 0);
        final String ward = MedicalRules.clean(str(j, "ward", ""), 24);
        final String reason = MedicalRules.clean(str(j, "reason", ""), 200);
        final String id = op.getUniqueId().toString();
        final String nm = op.getName() == null ? str(j, "name", "?") : op.getName();
        final String by = p.getName();
        final long now = System.currentTimeMillis();
        mut(p, c -> {
            if (center(c, centerId) == null) return "!Alege un centru medical.";
            if (one(c, "SELECT COUNT(*) FROM med_admissions WHERE uuid=? AND ts_out=0", id) > 0) return "!" + nm + " este deja internat.";
            exec(c, "INSERT INTO med_admissions(uuid, name, center, ward, reason, ts_in, by_who) VALUES (?,?,?,?,?,?,?)", id, nm, centerId, ward, reason, now, by);
            exec(c, "INSERT INTO med_records(uuid, name, ts, author, kind, diagnosis, text) VALUES (?,?,?,?,'internare',?,?)", id, nm, now, by, reason, "Internat" + (ward.isEmpty() ? "" : " in " + ward));
            return nm + " a fost internat.";
        });
    }

    private void discharge(Player p, JsonObject j) {
        if (!doctor(p)) return;
        final long id = (long) num(j, "id", -1);
        final String summary = MedicalRules.clean(str(j, "summary", ""), 300);
        final String by = p.getName();
        final long now = System.currentTimeMillis();
        mut(p, c -> {
            JsonArray a = rows(c, "SELECT uuid, name FROM med_admissions WHERE id=? AND ts_out=0", id);
            if (a.size() == 0) return "!Internarea nu exista sau e deja incheiata.";
            JsonObject r = a.get(0).getAsJsonObject();
            exec(c, "UPDATE med_admissions SET ts_out=?, summary=? WHERE id=?", now, summary, id);
            exec(c, "INSERT INTO med_records(uuid, name, ts, author, kind, diagnosis, text) VALUES (?,?,?,?,'externare','',?)",
                r.get("uuid").getAsString(), r.get("name").getAsString(), now, by, summary.isEmpty() ? "Externat." : summary);
            return r.get("name").getAsString() + " a fost externat.";
        });
    }

    // ------------------------------------------------------------------ stocuri

    private void stockUse(Player p, JsonObject j) {
        if (!staff(p)) return;
        final int centerId = integer(j, "center", 0);
        final String blood = MedicalRules.blood(str(j, "blood", ""));
        final int units = Math.max(1, Math.min(50, integer(j, "units", 1)));
        final String reason = MedicalRules.clean(str(j, "reason", "transfuzie"), 80);
        final String who = p.getName();
        final long now = System.currentTimeMillis();
        if (blood == null) {
            note(p, false, "Grupa invalida.");
            return;
        }
        mut(p, c -> {
            int n = exec(c, "UPDATE med_stock SET units = units - ? WHERE center=? AND blood=? AND units >= ?", units, centerId, blood, units);
            if (n < 1) return "!Stoc insuficient de " + blood + " la acest centru.";
            exec(c, "INSERT INTO med_stock_log(center, blood, delta, reason, actor, ts) VALUES (?,?,?,?,?,?)", centerId, blood, -units, reason.isEmpty() ? "transfuzie" : reason, who, now);
            return "Scazut " + units + " unitate(i) " + blood + " din stoc.";
        });
    }

    private void stockAdjust(Player p, JsonObject j) {
        if (!admin(p)) return;
        final int centerId = integer(j, "center", 0);
        final String blood = MedicalRules.blood(str(j, "blood", ""));
        final int delta = Math.max(-1000, Math.min(1000, integer(j, "delta", 0)));
        final String who = p.getName();
        final long now = System.currentTimeMillis();
        if (blood == null || delta == 0) {
            note(p, false, "Alege grupa si o valoare diferita de 0.");
            return;
        }
        mut(p, c -> {
            if (center(c, centerId) == null) return "!Centrul nu exista.";
            if (delta < 0) {
                int n = exec(c, "UPDATE med_stock SET units = units + ? WHERE center=? AND blood=? AND units + ? >= 0", delta, centerId, blood, delta);
                if (n < 1) return "!Stocul nu poate fi negativ.";
            } else {
                exec(c, "INSERT INTO med_stock(center, blood, units) VALUES (?,?,?) ON CONFLICT(center, blood) DO UPDATE SET units = units + excluded.units", centerId, blood, delta);
            }
            exec(c, "INSERT INTO med_stock_log(center, blood, delta, reason, actor, ts) VALUES (?,?,?,'ajustare admin',?,?)", centerId, blood, delta, who, now);
            return "Stoc ajustat: " + (delta > 0 ? "+" : "") + delta + " " + blood + ".";
        });
    }

    // ------------------------------------------------------------------ farmacie

    private void pharmBuy(Player p, JsonObject j) {
        final String id = str(j, "id", "");
        ConfigurationSection s = cfg.getConfigurationSection("pharmacy." + id);
        if (s == null) {
            note(p, false, "Produsul nu exista.");
            return;
        }
        if (s.getBoolean("staff-only", false) && !isStaff(p)) {
            note(p, false, "Produs rezervat personalului medical.");
            return;
        }
        final String name = s.getString("name", id);
        final double price = Math.max(0, s.getDouble("price", 0));
        final String command = s.getString("command", "");
        if (command.isEmpty()) {
            note(p, false, "Produsul nu e configurat.");
            return;
        }
        PayModule pay = PayModule.instance;
        if (pay == null) {
            note(p, false, "Plata nu e disponibila.");
            return;
        }
        pay.request(p, "Farmacie: " + name, price, () -> {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", p.getName()));
            note(p, true, "Ai cumparat: " + name + ".");
            return true;
        }, reason -> note(p, false, reason));
    }

    // ------------------------------------------------------------------ SMURD: apeluri, unitati, dispatch

    /** Apel SMURD facut de {@code caller} pentru un om aflat langa el (meniul de interactiune); aceleasi verificari ca la apelul normal. */
    public void callFor(Player caller, Player patient) {
        call(caller, "Persoana ranita: " + patient.getName(), 0, "general");
    }

    private void call(Player p, String raw, int priority, String rawKind) {
        if (!p.hasPermission(P_USE)) {
            note(p, false, "Nu ai permisiunea.");
            return;
        }
        final String kind = MedicalRules.kind(rawKind);
        final String text = MedicalRules.callText(kind, raw);
        if (text.isEmpty()) {
            note(p, false, "Descrie pe scurt ce s-a intamplat.");
            return;
        }
        long now = System.currentTimeMillis();
        long cd = cfg.getInt("emergency.call-cooldown-seconds", 45) * 1000L;
        Long last = lastCall.get(p.getUniqueId());
        if (last != null && now - last < cd) {
            note(p, false, "Ai sunat deja de curand. Asteapta " + ((cd - (now - last)) / 1000 + 1) + " secunde.");
            return;
        }
        final int pr = MedicalRules.priority(kind, priority);
        final Location l = p.getLocation();
        final String id = p.getUniqueId().toString();
        final String name = p.getName();
        final String world = l.getWorld() == null ? "world" : l.getWorld().getName();
        db.async(c -> {
            if (one(c, "SELECT COUNT(*) FROM med_calls WHERE uuid=? AND closed=0", id) > 0) return -1L;
            exec(c, "INSERT INTO med_calls(ts, uuid, name, world, x, y, z, text, priority, kind) VALUES (?,?,?,?,?,?,?,?,?,?)", now, id, name, world, l.getX(), l.getY(), l.getZ(), text, pr, kind);
            return one(c, "SELECT last_insert_rowid()");
        }).whenComplete((callId, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || callId == null) {
                note(p, false, "Eroare interna.");
                return;
            }
            if (callId < 0) {
                note(p, false, "Ai deja un apel activ. Un echipaj este anuntat.");
                return;
            }
            lastCall.put(p.getUniqueId(), System.currentTimeMillis());
            note(p, true, "Apel SMURD trimis (#" + callId + "). Ramai pe loc, echipajul a fost anuntat.");
            String msg = "#" + callId + " [" + MedicalRules.kindLabel(kind) + " P" + pr + "] " + name + ": " + text + " (" + (int) l.getX() + ", " + (int) l.getY() + ", " + (int) l.getZ() + ")";
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (!alertable(o)) continue;
                o.sendMessage("§c[SMURD] §fApel nou " + msg);
                NotifyModule nm = NotifyModule.get();
                if (nm != null) nm.send(o, NotifyModule.Type.WARN, "Apel SMURD - " + MedicalRules.kindLabel(kind), "P" + pr + "  " + name + ": " + text);
                sendState(o, false);
            }
            plugin.getLogger().info("Medical: apel SMURD " + msg);
            sendState(p, false);
        }));
    }

    private boolean alertable(Player o) {
        for (String perm : cfg.getStringList("emergency.notify-permissions")) if (o.hasPermission(perm)) return true;
        return isStaff(o);
    }

    private void callUpdate(Player p, JsonObject j) {
        if (!staff(p)) return;
        final long id = (long) num(j, "id", -1);
        final String status = str(j, "status", "");
        final long unit = (long) num(j, "unit", 0);
        final String report = MedicalRules.clean(str(j, "report", ""), 300);
        if (!MedicalRules.callStatus(status)) {
            note(p, false, "Stare invalida.");
            return;
        }
        final boolean close = "inchis".equals(status);
        final String who = p.getName();
        db.async(c -> {
            JsonArray a = rows(c, "SELECT uuid, name FROM med_calls WHERE id=? AND closed=0", id);
            if (a.size() == 0) return null;
            if (unit > 0 && one(c, "SELECT COUNT(*) FROM med_units WHERE id=?", unit) < 1) return null;
            exec(c, "UPDATE med_calls SET status=?, unit=CASE WHEN ?>0 THEN ? ELSE unit END, report=CASE WHEN ?<>'' THEN ? ELSE report END, closed=?, by_name=? WHERE id=?",
                status, unit, unit, report, report, close ? 1 : 0, who, id);
            if (unit > 0) exec(c, "UPDATE med_units SET status=? WHERE id=?", close ? "disponibila" : "ocupata", unit);
            else if (close) exec(c, "UPDATE med_units SET status='disponibila' WHERE id=(SELECT unit FROM med_calls WHERE id=?)", id);
            return a.get(0).getAsJsonObject();
        }).whenComplete((o, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || o == null) {
                note(p, false, "Apelul sau unitatea nu exista.");
                return;
            }
            Player caller = Bukkit.getPlayer(UUID.fromString(o.get("uuid").getAsString()));
            if (caller != null) {
                note(caller, true, "SMURD: apelul tau a trecut la starea '" + status + "'.");
                sendState(caller, false);
            }
            note(p, true, "Apel #" + id + ": " + status + ".");
            plugin.getLogger().info("Medical: " + who + " a setat apelul #" + id + " pe '" + status + "'.");
            for (Player o2 : Bukkit.getOnlinePlayers()) if (o2 != caller && isStaff(o2)) sendState(o2, false);
        }));
    }

    private void unitSave(Player p, JsonObject j) {
        if (!staff(p)) return;
        final long id = (long) num(j, "id", 0);
        final String callsign = MedicalRules.clean(str(j, "callsign", ""), 20).toUpperCase(Locale.ROOT);
        final String crew = MedicalRules.clean(str(j, "crew", ""), 80);
        final String status = "indisponibila".equals(str(j, "status", "")) ? "indisponibila" : ("ocupata".equals(str(j, "status", "")) ? "ocupata" : "disponibila");
        if (callsign.isEmpty()) {
            note(p, false, "Da un indicativ unitatii (ex. SMURD-1).");
            return;
        }
        mut(p, c -> {
            if (id > 0) {
                exec(c, "UPDATE med_units SET callsign=?, crew=?, status=? WHERE id=?", callsign, crew, status, id);
            } else {
                if (one(c, "SELECT COUNT(*) FROM med_units WHERE callsign=?", callsign) > 0) return "!Exista deja o unitate cu acest indicativ.";
                exec(c, "INSERT INTO med_units(callsign, crew, status) VALUES (?,?,?)", callsign, crew, status);
            }
            return "Unitate salvata: " + callsign + ".";
        });
    }

    private void unitDelete(Player p, JsonObject j) {
        if (!admin(p)) return;
        final long id = (long) num(j, "id", -1);
        mut(p, c -> {
            exec(c, "UPDATE med_calls SET unit=0 WHERE unit=?", id);
            exec(c, "DELETE FROM med_units WHERE id=?", id);
            return "Unitate stearsa.";
        });
    }

    // ------------------------------------------------------------------ administrare

    private void centerSave(Player p, JsonObject j) {
        if (!admin(p)) return;
        final int id = integer(j, "id", 0);
        final String name = MedicalRules.clean(str(j, "name", ""), 32);
        final double radius = Math.max(2, Math.min(40, num(j, "radius", 6)));
        final boolean open = bool(j, "open", true);
        final double reward = num(j, "reward", -1);
        final boolean here = bool(j, "here", id <= 0);
        final Location l = p.getLocation();
        final String world = l.getWorld() == null ? "world" : l.getWorld().getName();
        if (name.isEmpty()) {
            note(p, false, "Da un nume centrului.");
            return;
        }
        final String who = p.getName();
        mut(p, c -> {
            if (id > 0) {
                if (here) exec(c, "UPDATE med_centers SET name=?, world=?, x=?, y=?, z=?, radius=?, open=?, reward=? WHERE id=?", name, world, l.getX(), l.getY(), l.getZ(), radius, open ? 1 : 0, reward, id);
                else exec(c, "UPDATE med_centers SET name=?, radius=?, open=?, reward=? WHERE id=?", name, radius, open ? 1 : 0, reward, id);
            } else {
                exec(c, "INSERT INTO med_centers(name, world, x, y, z, radius, open, reward) VALUES (?,?,?,?,?,?,?,?)", name, world, l.getX(), l.getY(), l.getZ(), radius, open ? 1 : 0, reward);
            }
            plugin.getLogger().info("Medical: " + who + " a salvat centrul '" + name + "'.");
            return "Centru salvat: " + name + (id <= 0 || here ? " (locatia ta curenta)." : ".");
        });
    }

    private void centerDelete(Player p, JsonObject j) {
        if (!admin(p)) return;
        final int id = integer(j, "id", -1);
        mut(p, c -> {
            if (one(c, "SELECT COUNT(*) FROM med_admissions WHERE center=? AND ts_out=0", id) > 0) return "!Centrul are pacienti internati.";
            exec(c, "DELETE FROM med_stock WHERE center=?", id);
            exec(c, "UPDATE med_appts SET status='cancelled' WHERE center=? AND status IN ('pending','confirmed')", id);
            exec(c, "DELETE FROM med_centers WHERE id=?", id);
            return "Centru sters (programarile active au fost anulate).";
        });
    }

    private void cfgSave(Player p, JsonObject j) {
        if (!admin(p)) return;
        cfg.set("donation.cooldown-hours", Math.max(0, Math.min(720, num(j, "cooldownHours", 72))));
        cfg.set("donation.procedure-seconds", Math.max(5, Math.min(300, integer(j, "procedureSeconds", 25))));
        cfg.set("donation.reward-money", Math.max(0, Math.min(1_000_000, num(j, "rewardMoney", 250))));
        cfg.set("donation.walk-in", bool(j, "walkIn", true));
        cfg.set("donation.require-staff", bool(j, "requireStaff", false));
        cfg.set("donation.low-stock", Math.max(0, Math.min(1000, integer(j, "lowStock", 3))));
        ModConfig.save(cfg, plugin, "medical");
        plugin.getLogger().info("Medical: " + p.getName() + " a salvat setarile.");
        note(p, true, "Setari salvate.");
        sendState(p, false);
    }

    private void staffSet(Player p, JsonObject j) {
        if (!admin(p)) return;
        final String rank = str(j, "rank", "");
        ConfigurationSection rs = cfg.getConfigurationSection("ranks." + rank);
        if (rs == null) {
            note(p, false, "Grad necunoscut.");
            return;
        }
        final OfflinePlayer op = lookup(p, str(j, "name", ""));
        if (op == null) return;
        final String nm = op.getName() == null ? str(j, "name", "?") : op.getName();
        final String id = op.getUniqueId().toString();
        final int center = integer(j, "center", 0);
        final List<String> cmds = rs.getStringList("on-set");
        mut(p, c -> {
            exec(c, "INSERT INTO med_staff(uuid, name, rank, center) VALUES (?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, rank=excluded.rank, center=excluded.center", id, nm, rank, center);
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (String cmd : cmds) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", nm));
            });
            return nm + " are acum gradul " + rs.getString("label", rank) + (cmds.isEmpty() ? ". (Permisiunile se dau din LuckPerms sau din comenzile 'on-set' din medical.yml.)" : ".");
        });
    }

    private void staffRemove(Player p, JsonObject j) {
        if (!admin(p)) return;
        final String name = MedicalRules.clean(str(j, "name", ""), 16);
        mut(p, c -> {
            int n = exec(c, "DELETE FROM med_staff WHERE LOWER(name)=LOWER(?)", name);
            return n > 0 ? name + " a fost scos din evidenta personalului." : "!Nu exista in evidenta.";
        });
    }

    private static String fmt(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        if (h >= 24) return (h / 24) + "z " + (h % 24) + "h";
        if (h > 0) return h + "h " + m + "m";
        return Math.max(1, m) + " min";
    }
}
