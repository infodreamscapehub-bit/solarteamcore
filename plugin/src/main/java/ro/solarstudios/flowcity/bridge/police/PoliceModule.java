package ro.solarstudios.flowcity.bridge.police;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * Legatura bodycam &lt;-&gt; clientul care inregistreaza video. Serverul porneste/opreste captura pe client, primeste raportul final
 * (fisier, marime, durata, SHA-256) si il pastreaza ca dovada (metadate). Videoclipul ramane pe calculatorul ofiterului: limita
 * mesajelor client-&gt;server (~30 KB) nu permite upload; vizionarea live nu e implementata.
 */
public final class PoliceModule extends JsonModule {
    public static volatile PoliceModule INSTANCE;
    /** sesiune -> ofiter, pentru sesiunile pornite de server si inca nepredate. */
    private final Map<Long, UUID> pending = new HashMap<Long, UUID>();
    private PoliceAdmin admin;

    @Override
    public String id() {
        return "police";
    }

    @Override
    protected void onEnable() {
        INSTANCE = this;
        plugin.db().run(c -> {
            try (Statement st = c.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS fc_bodycam_file (session INTEGER PRIMARY KEY, officer TEXT NOT NULL, officer_name TEXT NOT NULL, file TEXT NOT NULL DEFAULT '', bytes INTEGER NOT NULL DEFAULT 0, frames INTEGER NOT NULL DEFAULT 0, ms INTEGER NOT NULL DEFAULT 0, sha TEXT NOT NULL DEFAULT '', w INTEGER NOT NULL DEFAULT 0, h INTEGER NOT NULL DEFAULT 0, fps INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL, error TEXT NOT NULL DEFAULT '', ts INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0, purged INTEGER NOT NULL DEFAULT 0, locked INTEGER NOT NULL DEFAULT 0)");
                try {
                    st.execute("ALTER TABLE fc_bodycam_file ADD COLUMN case_ref TEXT NOT NULL DEFAULT ''");
                } catch (java.sql.SQLException dup) {
                    // coloana exista deja
                }
                st.execute("CREATE TABLE IF NOT EXISTS fc_bodycam_dev (serial TEXT PRIMARY KEY, battery REAL NOT NULL, ts INTEGER NOT NULL)");
            }
            return null;
        });
        on("rec.done", (p, d) -> done(p, d));
        admin = new PoliceAdmin(plugin, this);
        on("adm.get", (p, d) -> admin.get(p));
        on("adm.delete", (p, d) -> admin.delete(p, (long) num(d, "session", 0), d));
        on("adm.unlock", (p, d) -> admin.unlock(p, (long) num(d, "session", 0), d));
        on("adm.release", (p, d) -> admin.release(p, str(d, "uuid", ""), d));
        on("ev.list", (p, d) -> evList(p));
        on("ev.view", (p, d) -> evView(p, (long) num(d, "session", 0)));
        on("ev.attach", (p, d) -> evAttach(p, (long) num(d, "session", 0), str(d, "ref", "")));
        Bukkit.getScheduler().runTaskTimer(plugin, this::retention, 20L * 600, 20L * 3600);
    }

    // ------------------------------------------------------------------ API folosit de BodycamHandler

    public void startRec(Player p, long session, int maxSeconds) {
        pending.put(session, p.getUniqueId());
        JsonObject o = new JsonObject();
        o.addProperty("session", session);
        o.addProperty("fps", plugin.getConfig().getInt("bodycam.fps", 5));
        o.addProperty("w", plugin.getConfig().getInt("bodycam.width", 320));
        o.addProperty("h", plugin.getConfig().getInt("bodycam.height", 180));
        o.addProperty("quality", plugin.getConfig().getDouble("bodycam.quality", 0.6));
        o.addProperty("maxSeconds", maxSeconds);
        send(p, "rec.start", o);
    }

    public void stopRec(Player p, long session, String reason) {
        if (p == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("session", session);
        o.addProperty("reason", reason);
        send(p, "rec.stop", o);
    }

    public void hud(Player p, String battery) {
        JsonObject o = new JsonObject();
        o.addProperty("battery", battery);
        send(p, "hud", o);
    }

    /** true daca jucatorul are modul (deci poate inregistra video). */
    public boolean canRecord(Player p) {
        return plugin.channel().hasMod(p);
    }

    // ------------------------------------------------------------------ raport de la client

    private void done(final Player p, JsonObject d) {
        final long sid = (long) num(d, "session", 0);
        UUID owner = pending.remove(sid);
        if (owner == null || !owner.equals(p.getUniqueId())) return; // doar sesiunea proprie, pornita de server
        final String status = str(d, "status", "FAILED");
        final long bytes = (long) num(d, "bytes", 0), frames = (long) num(d, "frames", 0), ms = (long) num(d, "ms", 0);
        final String sha = str(d, "sha", "");
        String bad = PoliceRules.validateReport(status, bytes, frames, ms, sha);
        final String st = bad == null ? status : "FAILED";
        final String err = bad != null ? bad : str(d, "error", "");
        final String file = str(d, "file", "").replaceAll("[^A-Za-z0-9_.-]", "");
        final long w = (long) num(d, "w", 0), h = (long) num(d, "h", 0), fps = (long) num(d, "fps", 0);
        final String name = p.getName();
        final String uid = p.getUniqueId().toString();
        plugin.db().run(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT OR REPLACE INTO fc_bodycam_file(session,officer,officer_name,file,bytes,frames,ms,sha,w,h,fps,status,error,ts) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setLong(1, sid);
                ps.setString(2, uid);
                ps.setString(3, name);
                ps.setString(4, file);
                ps.setLong(5, bytes);
                ps.setLong(6, frames);
                ps.setLong(7, ms);
                ps.setString(8, sha);
                ps.setLong(9, w);
                ps.setLong(10, h);
                ps.setLong(11, fps);
                ps.setString(12, st);
                ps.setString(13, err.length() > 200 ? err.substring(0, 200) : err);
                ps.setLong(14, System.currentTimeMillis());
                ps.executeUpdate();
            }
            return null;
        });
        if (admin != null) admin.enforceQuota(uid);
        if ("COMPLETE".equals(st)) p.sendMessage("§aInregistrare bodycam #" + sid + " salvata (" + (bytes / 1024) + " KB, " + (ms / 1000) + " s). SHA-256: " + sha.substring(0, 12) + "...");
        else if ("EMPTY".equals(st)) p.sendMessage("§eBodycam #" + sid + ": nu s-a capturat niciun cadru.");
        else p.sendMessage("§cBodycam #" + sid + ": inregistrarea video a esuat" + (err.isEmpty() ? "." : " (" + err + ")."));
    }

    // ------------------------------------------------------------------ dovezi (MDT)

    private boolean mayView(Player p) {
        return PolicePerms.has(p, PolicePerms.EVIDENCE_VIEW) || PolicePerms.has(p, PolicePerms.BODYCAM_VIEW);
    }

    private static JsonObject row(ResultSet rs) throws java.sql.SQLException {
        JsonObject o = new JsonObject();
        o.addProperty("session", rs.getLong("session"));
        o.addProperty("officer", rs.getString("officer_name"));
        o.addProperty("status", rs.getString("status"));
        o.addProperty("bytes", rs.getLong("bytes"));
        o.addProperty("ms", rs.getLong("ms"));
        o.addProperty("frames", rs.getLong("frames"));
        o.addProperty("sha", rs.getString("sha"));
        o.addProperty("file", rs.getString("file"));
        o.addProperty("ts", rs.getLong("ts"));
        o.addProperty("locked", rs.getInt("locked") != 0);
        o.addProperty("deleted", rs.getInt("deleted") != 0);
        o.addProperty("ref", rs.getString("case_ref"));
        return o;
    }

    private void evList(final Player p) {
        final boolean all = mayView(p);
        final String uid = p.getUniqueId().toString();
        plugin.db().async(c -> {
            JsonArray a = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM fc_bodycam_file " + (all ? "" : "WHERE officer=? ") + "ORDER BY ts DESC LIMIT 80")) {
                if (!all) ps.setString(1, uid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) a.add(row(rs));
                }
            }
            return a;
        }).whenComplete((a, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("all", all);
            o.addProperty("manage", PolicePerms.has(p, PolicePerms.BODYCAM_MANAGE));
            o.add("items", err != null || a == null ? new JsonArray() : a);
            send(p, "ev.list", o);
        }));
    }

    private void audit(Player p, long session, String action, String detail) {
        FlowCityItemActions fx = FlowCityItemActions.instance;
        if (fx != null) new CuffHistory(fx.idb).access(p.getUniqueId(), p.getName(), session, action, detail);
    }

    private void evView(final Player p, final long session) {
        final boolean all = mayView(p);
        final String uid = p.getUniqueId().toString();
        plugin.db().async(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM fc_bodycam_file WHERE session=?")) {
                ps.setLong(1, session);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    if (!all && !uid.equals(rs.getString("officer"))) return null;
                    return row(rs);
                }
            }
        }).whenComplete((o, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || o == null) {
                p.sendMessage("§cDovada nu exista sau nu ai acces la ea.");
                return;
            }
            audit(p, session, "VIEW", "detalii");
            send(p, "ev.detail", o);
        }));
    }

    /** Ataseaza o inregistrare la un caz: ramane blocata (nu mai expira) si nu poate fi stearsa de proprietar. Doar cine vede dovezile. */
    private void evAttach(final Player p, final long session, String refRaw) {
        if (!mayView(p)) {
            p.sendMessage("§cNu ai dreptul sa atasezi dovezi (flowcity.police.evidence.view).");
            return;
        }
        final String ref = refRaw.replaceAll("[^A-Za-z0-9 _#.-]", "").trim();
        if (ref.isEmpty()) {
            p.sendMessage("§cScrie numarul sau numele cazului.");
            return;
        }
        final String shown = ref.length() > 40 ? ref.substring(0, 40) : ref;
        plugin.db().async(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET locked=1, case_ref=? WHERE session=? AND deleted=0 AND status='COMPLETE'")) {
                ps.setString(1, shown);
                ps.setLong(2, session);
                return ps.executeUpdate();
            }
        }).whenComplete((n, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || n == null || n == 0) {
                p.sendMessage("§cNu pot atasa: inregistrarea nu e completa sau a fost stearsa.");
                return;
            }
            audit(p, session, "ATTACH", shown);
            p.sendMessage("§aDovada #" + session + " a fost atasata la cazul " + shown + " si blocata.");
            evView(p, session);
        }));
    }

    /** Dovezile atasate unui dosar sunt blocate (nu expira); restul expira dupa retentie si sunt sterse si de pe client. */
    private void retention() {
        final int days = plugin.getConfig().getInt("bodycam.retention-days", 30);
        if (days <= 0) return;
        final long limit = System.currentTimeMillis() - days * 86_400_000L;
        plugin.db().run(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET deleted=1 WHERE deleted=0 AND locked=0 AND ts<?")) {
                ps.setLong(1, limit);
                ps.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void onClientReady(final Player p) {
        final String uid = p.getUniqueId().toString();
        plugin.db().async(c -> {
            List<Long> ids = new ArrayList<Long>();
            try (PreparedStatement ps = c.prepareStatement("SELECT session FROM fc_bodycam_file WHERE officer=? AND deleted=1 AND purged=0")) {
                ps.setString(1, uid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ids.add(rs.getLong(1));
                }
            }
            if (!ids.isEmpty()) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET purged=1 WHERE officer=? AND deleted=1")) {
                    ps.setString(1, uid);
                    ps.executeUpdate();
                }
            }
            return ids;
        }).whenComplete((ids, err) -> {
            if (err != null || ids == null || ids.isEmpty()) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                JsonArray a = new JsonArray();
                for (Long l : ids) a.add(l);
                JsonObject o = new JsonObject();
                o.add("sessions", a);
                send(p, "purge", o);
            });
        });
    }

    @Override
    public void onQuit(Player p) {
        pending.values().removeIf(u -> u.equals(p.getUniqueId()));
    }
}
