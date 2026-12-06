package ro.solarstudios.flowcity.bridge.winter;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;

/**
 * FlowCity Winter: ninsoare (flag trimis clientului, care deseneaza particulele), frig cu incalzire (haine de piele, foc, ceai cald),
 * calendar de advent 1-24 decembrie cu recompense salvate in DB. Config: winter.yml. Admin: permisiunea flowcity.winter.admin.
 */
public final class WinterModule extends JsonModule {
    private static final String P_ADMIN = "flowcity.winter.admin";
    private static final Set<Material> HEAT = new HashSet<>();

    static {
        for (String n : new String[] {"CAMPFIRE", "SOUL_CAMPFIRE", "FIRE", "SOUL_FIRE", "LAVA", "MAGMA_BLOCK", "FURNACE", "BLAST_FURNACE", "SMOKER"}) {
            Material m = Material.getMaterial(n);
            if (m != null) HEAT.add(m);
        }
    }

    private YamlConfiguration cfg;
    private final Map<UUID, Double> warmth = new HashMap<>();
    private int task = -1;

    @Override
    public String id() {
        return "winter";
    }

    private ZoneId zone() {
        try {
            return ZoneId.of(cfg.getString("timezone", "Europe/Bucharest"));
        } catch (Exception e) {
            return ZoneId.systemDefault();
        }
    }

    private LocalDate today() {
        return LocalDate.now(zone());
    }

    private boolean snow() {
        return cfg.getBoolean("enabled", true) && WinterRules.snowOn(cfg.getString("snow.mode", "auto"), today());
    }

    @Override
    protected void onEnable() {
        try {
            plugin.db().async(c -> {
                try (Statement st = c.createStatement()) {
                    st.execute("CREATE TABLE IF NOT EXISTS winter_claims (uuid TEXT NOT NULL, year INTEGER NOT NULL, day INTEGER NOT NULL, ts INTEGER NOT NULL, PRIMARY KEY(uuid, year, day))");
                }
                return null;
            }).get(8, TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().severe("Winter: baza de date: " + e);
            return;
        }
        cfg = ModConfig.load(plugin, "winter");
        Commands.permission(P_ADMIN, "Administreaza modulul Winter (ninsoare, frig)", PermissionDefault.OP);
        on("state", (p, j) -> sendState(p));
        on("claim", (p, j) -> claim(p, integer(j, "day", 0)));
        on("snow_mode", (p, j) -> {
            if (!p.hasPermission(P_ADMIN)) return;
            String m = str(j, "mode", "auto").toLowerCase();
            if (!m.equals("on") && !m.equals("off") && !m.equals("auto")) return;
            cfg.set("snow.mode", m);
            ModConfig.save(cfg, plugin, "winter");
            pushAll();
        });
        on("cold_toggle", (p, j) -> {
            if (!p.hasPermission(P_ADMIN)) return;
            cfg.set("cold.enabled", !cfg.getBoolean("cold.enabled", true));
            ModConfig.save(cfg, plugin, "winter");
            pushAll();
        });
        Commands.register(plugin, "iarna", null, (s, c, l, a) -> {
            if (a.length >= 1 && s.hasPermission(P_ADMIN)) {
                if ("reload".equalsIgnoreCase(a[0])) {
                    cfg = ModConfig.load(plugin, "winter");
                    s.sendMessage("§aWinter: configurare reincarcata.");
                    return true;
                }
                if ("snow".equalsIgnoreCase(a[0]) && a.length >= 2) {
                    cfg.set("snow.mode", a[1].toLowerCase());
                    ModConfig.save(cfg, plugin, "winter");
                    s.sendMessage("§aNinsoare: " + a[1]);
                    pushAll();
                    return true;
                }
            }
            if (!(s instanceof Player)) return true;
            Player p = (Player) s;
            if (plugin.channel().hasMod(p)) sendState(p);
            else p.sendMessage("§7Calendarul de advent foloseste interfata modului FlowCity.");
            return true;
        }, null, "winter", "advent");
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 100L, 100L).getTaskId();
    }

    @Override
    public void disable() {
        if (task >= 0) Bukkit.getScheduler().cancelTask(task);
    }

    // ------------------------------------------------------------------ frig

    private boolean heatNear(Player p) {
        Block b = p.getLocation().getBlock();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (HEAT.contains(b.getRelative(dx, dy, dz).getType())) return true;
                }
            }
        }
        return false;
    }

    private int warmPieces(Player p) {
        List<String> prefixes = cfg.getStringList("cold.warm-armor");
        int n = 0;
        for (ItemStack it : p.getInventory().getArmorContents()) {
            if (it == null || it.getType() == Material.AIR) continue;
            String name = it.getType().name();
            for (String pre : prefixes) {
                if (name.startsWith(pre)) {
                    n++;
                    break;
                }
            }
        }
        return n;
    }

    private void tick() {
        boolean winter = cfg.getBoolean("enabled", true);
        boolean snow = snow();
        boolean coldOn = winter && cfg.getBoolean("cold.enabled", true);
        double drain = cfg.getDouble("cold.drain", 4);
        double regen = cfg.getDouble("cold.regen", 8);
        for (Player p : Bukkit.getOnlinePlayers()) {
            double w = warmth.getOrDefault(p.getUniqueId(), 100.0);
            boolean cold = false;
            if (coldOn) {
                World world = p.getWorld();
                if (world.getEnvironment() == World.Environment.NORMAL && !p.isDead()) {
                    cold = snow || p.getLocation().getBlock().getTemperature() < 0.15;
                }
            }
            boolean outdoors = p.getLocation().getBlock().getLightFromSky() >= 12;
            boolean tea = p.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE);
            boolean heat = cold && outdoors && !tea && heatNear(p);
            double n = WinterRules.nextWarmth(w, cold, outdoors, heat, tea, warmPieces(p), drain, regen);
            warmth.put(p.getUniqueId(), n);
            if (n <= 20 && cold) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 140, 0, false, false));
                if (n <= 0 && p.getHealth() > 4 && !p.isDead()) p.damage(1.0);
            }
            if (plugin.channel().hasMod(p)) sendTemp(p, n, cold, snow, winter);
        }
        warmth.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
    }

    private void sendTemp(Player p, double w, boolean cold, boolean snow, boolean enabled) {
        JsonObject o = new JsonObject();
        o.addProperty("warmth", (int) Math.round(w));
        o.addProperty("cold", cold);
        o.addProperty("snow", snow);
        o.addProperty("enabled", enabled);
        send(p, "temp", o);
    }

    private void pushAll() {
        boolean snow = snow();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!plugin.channel().hasMod(p)) continue;
            sendTemp(p, warmth.getOrDefault(p.getUniqueId(), 100.0), false, snow, cfg.getBoolean("enabled", true));
            sendState(p);
        }
    }

    @Override
    public void onClientReady(Player p) {
        sendTemp(p, 100, false, snow(), cfg.getBoolean("enabled", true));
    }

    // ------------------------------------------------------------------ advent

    private ConfigurationSection reward(int day) {
        ConfigurationSection s = cfg.getConfigurationSection("advent.days." + day);
        return s != null ? s : cfg.getConfigurationSection("advent.default");
    }

    private void sendState(Player p) {
        final String id = p.getUniqueId().toString();
        final LocalDate now = today();
        final int year = now.getYear();
        final int today = WinterRules.adventDay(now);
        final boolean admin = p.hasPermission(P_ADMIN);
        final boolean catchUp = cfg.getBoolean("advent.catch-up", false);
        plugin.db().async(c -> {
            JsonArray claimed = new JsonArray();
            try (PreparedStatement ps = c.prepareStatement("SELECT day FROM winter_claims WHERE uuid=? AND year=?")) {
                ps.setString(1, id);
                ps.setInt(2, year);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) claimed.add(rs.getInt(1));
                }
            }
            return claimed;
        }).whenComplete((claimed, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null || claimed == null || !p.isOnline()) return;
            JsonObject o = new JsonObject();
            o.addProperty("today", today);
            o.addProperty("enabled", cfg.getBoolean("enabled", true) && cfg.getBoolean("advent.enabled", true));
            o.addProperty("catchUp", catchUp);
            o.add("claimed", claimed);
            JsonArray days = new JsonArray();
            for (int d = 1; d <= 24; d++) {
                ConfigurationSection r = reward(d);
                JsonObject e = new JsonObject();
                e.addProperty("day", d);
                e.addProperty("label", r == null ? "" : r.getString("label", ""));
                e.addProperty("money", r == null ? 0 : r.getDouble("money", 0));
                days.add(e);
            }
            o.add("days", days);
            o.addProperty("admin", admin);
            o.addProperty("snowMode", cfg.getString("snow.mode", "auto"));
            o.addProperty("coldOn", cfg.getBoolean("cold.enabled", true));
            send(p, "state", o);
        }));
    }

    private void msg(Player p, boolean ok, String text) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("text", text);
        send(p, "msg", o);
    }

    private void claim(Player p, int day) {
        if (!cfg.getBoolean("enabled", true) || !cfg.getBoolean("advent.enabled", true)) {
            msg(p, false, "Calendarul de advent este oprit.");
            return;
        }
        final LocalDate now = today();
        final int today = WinterRules.adventDay(now);
        final int year = now.getYear();
        final boolean catchUp = cfg.getBoolean("advent.catch-up", false);
        final String id = p.getUniqueId().toString();
        final long ts = System.currentTimeMillis();
        plugin.db().async(c -> {
            boolean claimed;
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM winter_claims WHERE uuid=? AND year=? AND day=?")) {
                ps.setString(1, id);
                ps.setInt(2, year);
                ps.setInt(3, day);
                try (ResultSet rs = ps.executeQuery()) {
                    claimed = rs.next() && rs.getInt(1) > 0;
                }
            }
            String why = WinterRules.claimCheck(day, today, catchUp, claimed);
            if (why != null) return why;
            try (PreparedStatement ps = c.prepareStatement("INSERT OR IGNORE INTO winter_claims(uuid, year, day, ts) VALUES (?,?,?,?)")) {
                ps.setString(1, id);
                ps.setInt(2, year);
                ps.setInt(3, day);
                ps.setLong(4, ts);
                if (ps.executeUpdate() < 1) return "Ai deschis deja aceasta usa.";
            }
            return null;
        }).whenComplete((why, err) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (err != null) {
                msg(p, false, "Eroare interna.");
                return;
            }
            if (why != null) {
                msg(p, false, why);
                return;
            }
            ConfigurationSection r = reward(day);
            double money = r == null ? 0 : Math.max(0, r.getDouble("money", 0));
            String label = r == null ? "" : r.getString("label", "");
            if (money > 0) plugin.money().deposit(p.getUniqueId(), money);
            if (r != null) {
                for (String cmd : r.getStringList("commands")) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", p.getName()));
                }
            }
            String text = "Usa " + day + " deschisa!" + (label.isEmpty() ? "" : " " + label + ".") + (money > 0 ? " +" + (long) money + "$" : "");
            NotifyModule nm = NotifyModule.get();
            if (nm != null) nm.send(p, NotifyModule.Type.OK, "Calendar de advent", text);
            msg(p, true, text);
            sendState(p);
        }));
    }
}
