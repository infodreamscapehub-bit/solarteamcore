package ro.solarstudios.flowcity.bridge.police;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.FlowCityBridge;
import ro.solarstudios.flowcity.bridge.eadmin.FAdminLevel;
import ro.solarstudios.flowcity.bridge.eadmin.FAdminModule;
import ro.solarstudios.flowcity.bridge.items.CuffRegistry;
import ro.solarstudios.flowcity.bridge.items.CuffsHandler;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.module.Modules;

/** FAdmin: BODYCAM MANAGEMENT si HANDCUFFS MANAGEMENT. Fiecare actiune cere dreptul, are motiv obligatoriu si intra in jurnalul FAdmin. */
final class PoliceAdmin {
    private final FlowCityBridge plugin;
    private final PoliceModule mod;

    PoliceAdmin(FlowCityBridge plugin, PoliceModule mod) {
        this.plugin = plugin;
        this.mod = mod;
    }

    static boolean may(Player p) {
        return p.isOp() || p.hasPermission("flowcity.police.admin") || PolicePerms.has(p, PolicePerms.BODYCAM_MANAGE);
    }

    private void audit(Player admin, String action, UUID target, String targetName, String oldV, String newV, String reason) {
        try {
            FAdminModule fa = (FAdminModule) Modules.get("fadm");
            if (fa != null && fa.log != null) fa.log.add(admin.getName(), FAdminLevel.of(admin), action, target, targetName, oldV, newV, reason);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("[police] jurnal FAdmin: " + e);
        }
    }

    private CuffsHandler cuffs() {
        FlowCityItemActions fx = FlowCityItemActions.instance;
        return fx == null ? null : (CuffsHandler) fx.handler("catuse");
    }

    /** Limita de stocare pe ofiter (MB); 0 = fara limita. */
    long limitBytes() {
        return Math.max(0, plugin.getConfig().getLong("bodycam.max-mb-per-officer", 200)) * 1024L * 1024L;
    }

    void get(final Player p) {
        if (!may(p)) return;
        final long limit = limitBytes();
        plugin.db().async(c -> {
            JsonObject o = new JsonObject();
            JsonArray rows = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement("SELECT session,officer_name,status,bytes,ms,sha,ts,locked,deleted,case_ref FROM fc_bodycam_file ORDER BY ts DESC LIMIT 120");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject r = new JsonObject();
                    r.addProperty("session", rs.getLong(1));
                    r.addProperty("officer", rs.getString(2));
                    r.addProperty("status", rs.getString(3));
                    r.addProperty("bytes", rs.getLong(4));
                    r.addProperty("ms", rs.getLong(5));
                    r.addProperty("sha", rs.getString(6));
                    r.addProperty("ts", rs.getLong(7));
                    r.addProperty("locked", rs.getInt(8) != 0);
                    r.addProperty("deleted", rs.getInt(9) != 0);
                    r.addProperty("ref", rs.getString(10));
                    rows.add(r);
                }
            }
            o.add("bodycam", rows);
            JsonArray use = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement("SELECT officer_name, COUNT(*), SUM(bytes) FROM fc_bodycam_file WHERE deleted=0 GROUP BY officer ORDER BY SUM(bytes) DESC LIMIT 30");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject r = new JsonObject();
                    r.addProperty("officer", rs.getString(1));
                    r.addProperty("count", rs.getLong(2));
                    r.addProperty("bytes", rs.getLong(3));
                    use.add(r);
                }
            }
            o.add("usage", use);
            o.add("hist", CuffHistory.recent(c, null, 40));
            return o;
        }).whenComplete((o, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            JsonObject out = err != null || o == null ? new JsonObject() : o;
            JsonArray cuffs = new JsonArray();
            CuffsHandler h = cuffs();
            if (h != null) {
                for (UUID u : h.all()) {
                    CuffRegistry.Cuff cf = h.registry().get(u);
                    if (cf == null) continue;
                    JsonObject r = new JsonObject();
                    org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(u);
                    org.bukkit.OfflinePlayer by = Bukkit.getOfflinePlayer(cf.by);
                    r.addProperty("uuid", u.toString());
                    r.addProperty("name", op.getName() == null ? u.toString().substring(0, 8) : op.getName());
                    r.addProperty("by", by.getName() == null ? "?" : by.getName());
                    r.addProperty("since", cf.since);
                    r.addProperty("escort", cf.escort != null);
                    r.addProperty("online", op.isOnline());
                    cuffs.add(r);
                }
            }
            out.add("cuffs", cuffs);
            out.addProperty("limitMb", limit / (1024L * 1024L));
            send(p, "adm.data", out);
        }));
    }

    private void send(Player p, String action, JsonObject o) {
        mod.send(p, action, o);
    }

    private static String reason(JsonObject d) {
        String r = d.has("reason") && d.get("reason").isJsonPrimitive() ? d.get("reason").getAsString().trim() : "";
        return r.length() > 120 ? r.substring(0, 120) : r;
    }

    /** Sterge manual o inregistrare (si cea blocata): motiv obligatoriu, in jurnal; clientul isi sterge fisierul la urmatoarea conectare. */
    void delete(final Player p, final long session, JsonObject d) {
        if (!may(p)) return;
        final String why = reason(d);
        if (why.length() < 3) {
            p.sendMessage("§cScrie un motiv (minim 3 caractere).");
            return;
        }
        plugin.db().async(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET deleted=1, locked=0 WHERE session=? AND deleted=0")) {
                ps.setLong(1, session);
                return ps.executeUpdate();
            }
        }).whenComplete((n, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || n == null || n == 0) {
                p.sendMessage("§cInregistrarea nu exista sau e deja stearsa.");
                return;
            }
            audit(p, "BODYCAM_DELETE", null, "#" + session, "", "deleted", why);
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx != null) new CuffHistory(fx.idb).access(p.getUniqueId(), p.getName(), session, "ADMIN_DELETE", why);
            p.sendMessage("§aInregistrarea #" + session + " a fost marcata pentru stergere.");
            get(p);
        }));
    }

    void unlock(final Player p, final long session, JsonObject d) {
        if (!may(p)) return;
        final String why = reason(d);
        if (why.length() < 3) {
            p.sendMessage("§cScrie un motiv (minim 3 caractere).");
            return;
        }
        plugin.db().async(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET locked=0, case_ref='' WHERE session=? AND deleted=0")) {
                ps.setLong(1, session);
                return ps.executeUpdate();
            }
        }).whenComplete((n, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || n == null || n == 0) return;
            audit(p, "BODYCAM_UNLOCK", null, "#" + session, "locked", "unlocked", why);
            p.sendMessage("§aDovada #" + session + " a fost deblocata (poate expira dupa retentie).");
            get(p);
        }));
    }

    void release(Player p, String uuid, JsonObject d) {
        if (!may(p)) return;
        String why = reason(d);
        if (why.length() < 3) {
            p.sendMessage("§cScrie un motiv (minim 3 caractere).");
            return;
        }
        CuffsHandler h = cuffs();
        UUID u;
        try {
            u = UUID.fromString(uuid);
        } catch (IllegalArgumentException e) {
            return;
        }
        if (h != null && h.adminReleaseId(u, p.getName())) {
            audit(p, "CUFF_RELEASE", u, Bukkit.getOfflinePlayer(u).getName(), "cuffed", "released", why);
            Player t = Bukkit.getPlayer(u);
            if (t != null) t.sendMessage("§aCatusele ti-au fost scoase.");
            p.sendMessage("§aSuspect eliberat.");
        } else {
            p.sendMessage("§7Nu e incatusat.");
        }
        get(p);
    }

    /** Dupa o inregistrare noua: daca ofiterul depaseste limita, cele mai vechi inregistrari NEBLOCATE se marcheaza pentru stergere. */
    void enforceQuota(final String officerUuid) {
        final long limit = limitBytes();
        if (limit <= 0) return;
        plugin.db().run(c -> {
            long total = 0;
            List<long[]> rows = new java.util.ArrayList<long[]>();
            try (PreparedStatement ps = c.prepareStatement("SELECT session,bytes,locked FROM fc_bodycam_file WHERE officer=? AND deleted=0 ORDER BY ts ASC")) {
                ps.setString(1, officerUuid);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)});
                        total += rs.getLong(2);
                    }
                }
            }
            for (long[] r : rows) {
                if (total <= limit) break;
                if (r[2] != 0) continue; // dovezile blocate nu se sterg automat
                try (PreparedStatement ps = c.prepareStatement("UPDATE fc_bodycam_file SET deleted=1 WHERE session=?")) {
                    ps.setLong(1, r[0]);
                    ps.executeUpdate();
                }
                total -= r[1];
            }
            return null;
        });
    }
}
