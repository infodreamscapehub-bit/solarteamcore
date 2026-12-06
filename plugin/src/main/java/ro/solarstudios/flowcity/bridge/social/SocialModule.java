package ro.solarstudios.flowcity.bridge.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import org.bukkit.permissions.PermissionDefault;

/** Reteaua sociala FlowCity (aplicatia "Social" din telefon): postari scurte, like-uri, stergere de autor sau moderator. */
public final class SocialModule extends JsonModule {
    private static final int MAX_LEN = 140;
    private static final long COOLDOWN_MS = 20_000L;
    private static final String P_MOD = "flowcity.social.admin";
    private final Map<UUID, Long> last = new HashMap<>();

    @Override
    public String id() {
        return "social";
    }

    /** Scoate caracterele de control si codurile de culoare, taie la lungime. */
    static String clean(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '§' || Character.isISOControl(c)) continue;
            b.append(c);
        }
        String t = b.toString().trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    @Override
    protected void onEnable() {
        try {
            plugin.db().async(c -> {
                try (Statement st = c.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS soc_posts (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL, name TEXT NOT NULL, text TEXT NOT NULL, ts INTEGER NOT NULL)");
                    st.execute("CREATE TABLE IF NOT EXISTS soc_likes (post INTEGER NOT NULL, uuid TEXT NOT NULL, PRIMARY KEY(post, uuid))");
                }
                return null;
            }).get(8, TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().severe("Social: baza de date: " + e);
            return;
        }
        Commands.permission(P_MOD, "Moderator Social: sterge orice postare", PermissionDefault.OP);
        on("feed", (p, j) -> feed(p));
        on("post", (p, j) -> {
            String text = clean(str(j, "text", ""), MAX_LEN);
            if (text.isEmpty()) {
                msg(p, false, "Scrie ceva inainte sa postezi.");
                return;
            }
            long now = System.currentTimeMillis();
            Long l = last.get(p.getUniqueId());
            if (l != null && now - l < COOLDOWN_MS) {
                msg(p, false, "Asteapta " + ((COOLDOWN_MS - (now - l)) / 1000 + 1) + " secunde intre postari.");
                return;
            }
            last.put(p.getUniqueId(), now);
            final String id = p.getUniqueId().toString();
            final String name = p.getName();
            plugin.db().async(c -> {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO soc_posts(uuid, name, text, ts) VALUES (?,?,?,?)")) {
                    ps.setString(1, id);
                    ps.setString(2, name);
                    ps.setString(3, text);
                    ps.setLong(4, now);
                    ps.executeUpdate();
                }
                return null;
            }).whenComplete((v, e) -> Bukkit.getScheduler().runTask(plugin, () -> feed(p)));
        });
        on("like", (p, j) -> {
            final long post = (long) num(j, "id", -1);
            final String id = p.getUniqueId().toString();
            plugin.db().async(c -> {
                int n;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM soc_likes WHERE post=? AND uuid=?")) {
                    ps.setLong(1, post);
                    ps.setString(2, id);
                    n = ps.executeUpdate();
                }
                if (n == 0) {
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO soc_likes(post, uuid) SELECT id, ? FROM soc_posts WHERE id=?")) {
                        ps.setString(1, id);
                        ps.setLong(2, post);
                        ps.executeUpdate();
                    }
                }
                return null;
            }).whenComplete((v, e) -> Bukkit.getScheduler().runTask(plugin, () -> feed(p)));
        });
        on("delete", (p, j) -> {
            final long post = (long) num(j, "id", -1);
            final String id = p.getUniqueId().toString();
            final boolean mod = p.hasPermission(P_MOD);
            plugin.db().async(c -> {
                int n;
                try (PreparedStatement ps = c.prepareStatement(mod ? "DELETE FROM soc_posts WHERE id=?" : "DELETE FROM soc_posts WHERE id=? AND uuid=?")) {
                    ps.setLong(1, post);
                    if (!mod) ps.setString(2, id);
                    n = ps.executeUpdate();
                }
                if (n > 0) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM soc_likes WHERE post=?")) {
                        ps.setLong(1, post);
                        ps.executeUpdate();
                    }
                }
                return n;
            }).whenComplete((n, e) -> Bukkit.getScheduler().runTask(plugin, () -> {
                if (e == null && n != null && n == 0) msg(p, false, "Nu poti sterge aceasta postare.");
                feed(p);
            }));
        });
    }

    private void msg(Player p, boolean ok, String text) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("text", text);
        send(p, "msg", o);
    }

    private void feed(Player p) {
        if (!p.isOnline()) return;
        final String id = p.getUniqueId().toString();
        final boolean mod = p.hasPermission(P_MOD);
        plugin.db().async(c -> {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement(
                "SELECT p.id, p.uuid, p.name, p.text, p.ts, (SELECT COUNT(*) FROM soc_likes l WHERE l.post=p.id) AS likes, "
                    + "(SELECT COUNT(*) FROM soc_likes l WHERE l.post=p.id AND l.uuid=?) AS liked FROM soc_posts p ORDER BY p.id DESC LIMIT 40")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        JsonObject e = new JsonObject();
                        e.addProperty("id", rs.getLong(1));
                        e.addProperty("mine", id.equals(rs.getString(2)));
                        e.addProperty("name", rs.getString(3));
                        e.addProperty("text", rs.getString(4));
                        e.addProperty("ts", rs.getLong(5));
                        e.addProperty("likes", rs.getInt(6));
                        e.addProperty("liked", rs.getInt(7) > 0);
                        a.add(e);
                    }
                }
            }
            o.add("posts", a);
            o.addProperty("mod", mod);
            return o;
        }).whenComplete((o, e) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (e == null && o != null && p.isOnline()) send(p, "feed", o);
        }));
    }
}
