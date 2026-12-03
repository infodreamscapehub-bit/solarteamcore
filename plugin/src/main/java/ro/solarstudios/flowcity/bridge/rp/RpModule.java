package ro.solarstudios.flowcity.bridge.rp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * Sistem de roleplay in chat: /me, /do, /try, /ame, /ooc, /dice, /coin. Mesajele ajung doar la jucatorii din raza
 * (textul se estompeaza cu distanta), iar /me, /do, /try, /ame afiseaza si un balon deasupra capului. Totul se
 * configureaza din rp.yml. Staff-ul cu flowcity.rp.spy poate vedea mesajele de la orice distanta (/rp spy).
 * Textul jucatorului e curatat de coduri de culoare si limitat ca lungime.
 */
public final class RpModule extends JsonModule {
    private static final String TAG = "fc_rp_bubble";
    private static final Random RNG = new Random();

    private static final class Bubble {
        ArmorStand stand;
        BukkitTask task;
    }

    private YamlConfiguration cfg;
    private final Map<UUID, Long> last = new HashMap<>();
    private final Map<UUID, Bubble> bubbles = new HashMap<>();
    private final Set<UUID> spies = new HashSet<>();
    private final List<String> baseCmds = new ArrayList<>();

    @Override
    public String id() {
        return "rp";
    }

    private final Listener deaths = new Listener() {
        @EventHandler
        public void onDeath(PlayerDeathEvent e) {
            clear(e.getEntity());
        }
    };

    @Override
    public void onClientReady(Player p) {
        send(p, "cfg", clientCfg());
    }

    @Override
    protected void onEnable() {
        plugin.getServer().getPluginManager().registerEvents(deaths, plugin);
        Commands.permission("flowcity.rp.use", "Comenzile RP (/me, /do, /try...)", PermissionDefault.TRUE);
        Commands.permission("flowcity.rp.bypass", "Fara pauza intre comenzile RP", PermissionDefault.OP);
        Commands.permission("flowcity.rp.spy", "Vede mesajele RP de la orice distanta (/rp spy)", PermissionDefault.OP);
        Commands.permission("flowcity.rp.admin", "/rp reload", PermissionDefault.OP);
        load();
        sweep();
        register();
        Bukkit.getScheduler().runTaskLater(plugin, this::takeOver, 40L);
    }

    @Override
    public void disable() {
        for (UUID u : new ArrayList<>(bubbles.keySet())) removeBubble(u);
        sweep();
    }

    @Override
    public void onQuit(Player p) {
        clear(p);
        last.remove(p.getUniqueId());
        spies.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ comenzi

    private void load() {
        cfg = ModConfig.load(plugin, "rp");
    }

    private void register() {
        baseCmds.clear();
        for (String name : new String[] {"me", "do", "try", "ame", "ado", "ooc", "dice", "coin"}) {
            baseCmds.add(name);
            final String key = name;
            List<String> al = cfg.getStringList("aliases." + name);
            Commands.register(plugin, name, "flowcity.rp.use", (s, c, l, a) -> {
                run(s, key, a);
                return true;
            }, (s, c, l, a) -> new ArrayList<String>(), al.toArray(new String[0]));
        }
        Commands.register(plugin, "rp", null, (s, c, l, a) -> {
            hub(s, a);
            return true;
        }, (s, c, l, a) -> {
            List<String> o = new ArrayList<>();
            if (a.length == 1) {
                o.add("spy");
                if (s.hasPermission("flowcity.rp.admin")) o.add("reload");
            }
            return Commands.filter(o, a.length == 0 ? "" : a[0]);
        });
        takeOver();
    }

    private void takeOver() {
        for (String n : baseCmds) Commands.takeOver(plugin, n);
        Commands.takeOver(plugin, "rp");
    }

    private void hub(CommandSender s, String[] a) {
        if (a.length >= 1 && a[0].equalsIgnoreCase("reload")) {
            if (!s.hasPermission("flowcity.rp.admin")) {
                s.sendMessage(ChatColor.RED + "Nu ai permisiunea.");
                return;
            }
            load();
            for (Player pl : Bukkit.getOnlinePlayers()) send(pl, "cfg", clientCfg());
            s.sendMessage(ChatColor.GREEN + "rp.yml reincarcat.");
            return;
        }
        if (a.length >= 1 && a[0].equalsIgnoreCase("spy")) {
            if (!(s instanceof Player) || !s.hasPermission("flowcity.rp.spy")) {
                s.sendMessage(ChatColor.RED + "Nu ai permisiunea.");
                return;
            }
            UUID u = ((Player) s).getUniqueId();
            boolean on = spies.add(u);
            if (!on) spies.remove(u);
            s.sendMessage(ChatColor.of("#C4B5FD") + "Spy RP: " + (on ? ChatColor.GREEN + "pornit" : ChatColor.RED + "oprit"));
            return;
        }
        s.sendMessage(ChatColor.of("#C4B5FD") + "" + ChatColor.BOLD + "✦ FlowCity RP");
        line(s, "/me <acțiune>", "ce face personajul tău (chat + balon)");
        line(s, "/do <descriere>", "descrie mediul / ce se vede");
        line(s, "/try <acțiune>", "încerci ceva; șansa decide (" + cfg.getInt("try-chance", 50) + "%)");
        line(s, "/ame <acțiune>", "text 3D deasupra capului (acțiune), fără chat");
        line(s, "/ado <descriere>", "text 3D deasupra capului (descriere), fără chat");
        line(s, "/ooc <text>", "chat local în afara rolului  ((  ))");
        line(s, "/dice [laturi]  ·  /coin", "zar și monedă");
        if (s.hasPermission("flowcity.rp.spy")) line(s, "/rp spy", "vezi mesajele RP de la orice distanță");
    }

    private static void line(CommandSender s, String cmd, String desc) {
        s.sendMessage(ChatColor.of("#8E80C9") + cmd + ChatColor.GRAY + "  " + desc);
    }

    // ------------------------------------------------------------------ executie

    private void run(CommandSender sender, String key, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Doar jucatorii pot folosi comanda.");
            return;
        }
        Player p = (Player) sender;
        ConfigurationSection st = cfg.getConfigurationSection("styles." + key);
        if (st == null) return;
        if (!st.getBoolean("enabled", true)) {
            p.sendMessage(ChatColor.GRAY + "Comanda /" + key + " este dezactivată.");
            return;
        }
        boolean needsText = key.equals("me") || key.equals("do") || key.equals("try") || key.equals("ame") || key.equals("ado") || key.equals("ooc");
        if (needsText && args.length == 0) {
            p.sendMessage(ChatColor.of("#8E80C9") + "Folosește: /" + key + " <text>");
            return;
        }
        long now = System.currentTimeMillis();
        long cd = st.getLong("cooldown-ms", cfg.getLong("cooldown-ms", 1500));
        Long prev = last.get(p.getUniqueId());
        if (prev != null && now - prev < cd && !p.hasPermission("flowcity.rp.bypass")) {
            p.sendMessage(ChatColor.GRAY + "Încet, mai așteaptă puțin.");
            return;
        }
        last.put(p.getUniqueId(), now);

        String text = clean(String.join(" ", args), cfg.getInt("max-length", 200));
        if (needsText && text.isEmpty()) {
            p.sendMessage(ChatColor.of("#8E80C9") + "Folosește: /" + key + " <text>");
            return;
        }
        String result = "";
        String plainResult = "";
        boolean ok = true;
        String bubbleText = text;
        int sides = 0;
        if (key.equals("try")) {
            int chance = Math.max(0, Math.min(100, cfg.getInt("try-chance", 50)));
            ok = RNG.nextInt(100) < chance;
            plainResult = ok ? st.getString("success", "REUȘIT") : st.getString("fail", "EȘUAT");
            result = (ok ? ChatColor.GREEN : ChatColor.RED) + "" + ChatColor.BOLD + plainResult;
        } else if (key.equals("dice")) {
            int max = Math.max(2, st.getInt("max-sides", 1000));
            sides = st.getInt("default-sides", 6);
            if (args.length >= 1) {
                try {
                    sides = Integer.parseInt(args[0]);
                } catch (NumberFormatException e) {
                    p.sendMessage(ChatColor.of("#8E80C9") + "Folosește: /dice [număr de laturi]");
                    return;
                }
            }
            sides = Math.max(2, Math.min(max, sides));
            result = String.valueOf(1 + RNG.nextInt(sides));
            plainResult = result;
            bubbleText = result;
        } else if (key.equals("coin")) {
            result = RNG.nextBoolean() ? st.getString("heads", "CAP") : st.getString("tails", "PAJURĂ");
            plainResult = result;
            bubbleText = result;
        }

        String name = cfg.getString("name-mode", "display").equalsIgnoreCase("username") ? p.getName() : p.getDisplayName();
        name = ChatColor.stripColor(name);
        int radius = Math.max(1, st.getInt("radius", 25));
        if (st.getBoolean("chat", true)) deliver(p, st, name, text, result, sides, radius);
        if (st.getBoolean("bubble", false) && cfg.getBoolean("bubble.enabled", true)) {
            String body = key.equals("dice") || key.equals("coin") ? bubbleText : text;
            bubble(p, key, st, body, key.equals("try") ? plainResult : "", ok, radius);
        }
    }

    private void deliver(Player from, ConfigurationSection st, String name, String text, String result, int sides, int radius) {
        List<String> cols = st.getStringList("colors");
        String fmt = st.getString("format", "{c}{name}: {text}");
        double r2 = (double) radius * radius;
        Location at = from.getLocation();
        String icon = st.getString("icon", "");
        for (Player to : from.getWorld().getPlayers()) {
            double d2 = to.getLocation().distanceSquared(at);
            boolean inRange = d2 <= r2;
            boolean spy = !inRange && spies.contains(to.getUniqueId()) && to.hasPermission("flowcity.rp.spy");
            if (!inRange && !spy) continue;
            int tier = d2 <= r2 / 9 ? 0 : (d2 <= r2 * 4 / 9 ? 1 : 2);
            String c = hex(cols, tier);
            String line = fmt.replace("{c}", c).replace("{icon}", icon).replace("{name}", name).replace("{text}", text)
                .replace("{result}", result).replace("{sides}", String.valueOf(sides));
            line = color(line);
            to.sendMessage(spy ? ChatColor.DARK_GRAY + "[spy] " + line : line);
        }
        Bukkit.getConsoleSender().sendMessage("[RP] " + ChatColor.stripColor(color(fmt.replace("{c}", "").replace("{icon}", icon)
            .replace("{name}", name).replace("{text}", text).replace("{result}", result).replace("{sides}", String.valueOf(sides)))));
    }

    private static String hex(List<String> cols, int tier) {
        if (cols.isEmpty()) return "";
        String h = cols.get(Math.min(tier, cols.size() - 1));
        try {
            return ChatColor.of(h).toString();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    /** Scoate codurile de culoare (& si §) si caracterele de control; taie la lungimea maxima. */
    private static String clean(String s, int max) {
        String t = s.replace('§', ' ').replaceAll("&[0-9a-fk-orA-FK-OR]", "").replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (t.length() > max) t = t.substring(0, max).trim();
        return t;
    }

    // ------------------------------------------------------------------ text 3D deasupra capului

    /** Config trimis clientilor (stil, culori, animatii). */
    private JsonObject clientCfg() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", cfg.getBoolean("bubble.enabled", true));
        o.addProperty("scale", Math.max(0.4, Math.min(3.0, cfg.getDouble("bubble.scale", 1.0))));
        o.addProperty("height", Math.max(0.0, Math.min(3.0, cfg.getDouble("bubble.height", 0.75))));
        o.addProperty("fadeIn", Math.max(0, cfg.getInt("bubble.fade-in-ms", 220)));
        o.addProperty("fadeOut", Math.max(0, cfg.getInt("bubble.fade-out-ms", 450)));
        o.addProperty("bg", Math.max(0, Math.min(255, cfg.getInt("bubble.background-alpha", 96))));
        o.addProperty("stack", Math.max(1, Math.min(6, cfg.getInt("bubble.max-stack", 3))));
        JsonObject kinds = new JsonObject();
        ConfigurationSection ss = cfg.getConfigurationSection("styles");
        if (ss != null) {
            for (String k : ss.getKeys(false)) {
                ConfigurationSection s = ss.getConfigurationSection(k);
                if (s == null || !s.getBoolean("bubble", false)) continue;
                JsonObject ko = new JsonObject();
                ko.addProperty("c", s.getString("bubble-color", "#FFFFFF"));
                ko.addProperty("i", s.getString("icon", ""));
                ko.addProperty("it", s.getBoolean("italic", false));
                kinds.add(k, ko);
            }
        }
        o.add("kinds", kinds);
        return o;
    }

    /** Imparte textul pe randuri de maxim line-width caractere (maxim max-lines randuri). */
    private List<String> wrap(String text) {
        int width = Math.max(10, cfg.getInt("bubble.line-width", 28));
        int maxLines = Math.max(1, Math.min(8, cfg.getInt("bubble.max-lines", 4)));
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            while (w.length() > width) { // cuvant foarte lung: il rupem
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                out.add(w.substring(0, width));
                w = w.substring(width);
            }
            if (cur.length() + w.length() + (cur.length() > 0 ? 1 : 0) > width) {
                out.add(cur.toString());
                cur.setLength(0);
            }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) {
            out = new ArrayList<>(out.subList(0, maxLines));
            String last = out.get(maxLines - 1);
            out.set(maxLines - 1, (last.length() >= width ? last.substring(0, width - 1) : last) + "…");
        }
        return out;
    }

    private long durationMs(int len) {
        double min = cfg.getDouble("bubble.seconds-min", 3);
        double max = Math.max(min, cfg.getDouble("bubble.seconds-max", 10));
        return (long) (1000 * Math.min(max, min + len * cfg.getDouble("bubble.seconds-per-char", 0.08)));
    }

    /** Afiseaza textul 3D: pachet catre clientii cu mod din apropiere; armor stand doar pentru cei fara mod. */
    private void bubble(Player p, String key, ConfigurationSection st, String text, String result, boolean ok, int radius) {
        List<String> lines = wrap(text);
        if (lines.isEmpty() && result.isEmpty()) return;
        long ms = durationMs(text.length() + result.length());
        double r2 = (double) radius * radius;
        boolean needFallback = false;
        List<Player> targets = new ArrayList<>();
        Location at = p.getLocation();
        for (Player to : p.getWorld().getPlayers()) {
            if (to == p) continue;
            double d2 = to.getLocation().distanceSquared(at);
            if (d2 > r2 * 2.25) continue;
            if (plugin.channel().hasMod(to)) targets.add(to);
            else if (d2 <= r2) needFallback = true;
        }
        if (needFallback && cfg.getBoolean("bubble.fallback-armorstand", true)) {
            String shown = String.join(" ", lines) + (result.isEmpty() ? "" : " " + result);
            armorStand(p, hex(st.getString("bubble-color", "#FFFFFF")) + shown, shown.length(), ms);
            return; // toti vad armor stand-ul; pachetele ar dubla textul
        }
        JsonObject o = new JsonObject();
        o.addProperty("u", p.getUniqueId().toString());
        o.addProperty("k", key);
        JsonArray arr = new JsonArray();
        for (String l : lines) arr.add(l);
        o.add("l", arr);
        if (!result.isEmpty()) {
            o.addProperty("rl", result);
            o.addProperty("ok", ok);
        }
        o.addProperty("ms", ms);
        o.addProperty("r", radius);
        send(p, "bubble", o); // jucatorul isi vede propriul text in camera 3rd person
        for (Player to : targets) send(to, "bubble", o);
    }

    private static String hex(String h) {
        try {
            return ChatColor.of(h).toString();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    /** Scoate textul 3D al unui jucator de la toti clientii (moarte, deconectare) si armor stand-ul de rezerva. */
    private void clear(Player p) {
        JsonObject o = new JsonObject();
        o.addProperty("u", p.getUniqueId().toString());
        for (Player to : Bukkit.getOnlinePlayers()) send(to, "clear", o);
        removeBubble(p.getUniqueId());
    }

    // ------------------------------------------------------------------ armor stand (doar pentru clienti fara mod)

    private void armorStand(Player p, String text, int len, long ms) {
        removeBubble(p.getUniqueId());
        final double height = cfg.getDouble("bubble.height", 0.75) + 1.5;
        ArmorStand stand;
        try {
            stand = p.getWorld().spawn(p.getLocation().add(0, height, 0), ArmorStand.class, a -> {
                a.setVisible(false);
                a.setMarker(true);
                a.setGravity(false);
                a.setSmall(true);
                a.setInvulnerable(true);
                a.setBasePlate(false);
                a.setPersistent(false);
                a.setCustomName(text);
                a.setCustomNameVisible(true);
                a.addScoreboardTag(TAG);
            });
        } catch (RuntimeException e) {
            return;
        }
        final Bubble b = new Bubble();
        b.stand = stand;
        final long[] left = {Math.max(1, ms / 50)};
        final UUID id = p.getUniqueId();
        b.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player pl = Bukkit.getPlayer(id);
            if (pl == null || !pl.isOnline() || pl.isDead() || !b.stand.isValid() || --left[0] <= 0 || pl.getWorld() != b.stand.getWorld()) {
                removeBubble(id);
                return;
            }
            b.stand.teleport(pl.getLocation().add(0, height, 0));
        }, 1L, 1L);
        bubbles.put(id, b);
    }

    private void removeBubble(UUID id) {
        Bubble b = bubbles.remove(id);
        if (b == null) return;
        if (b.task != null) b.task.cancel();
        if (b.stand != null) b.stand.remove();
    }

    /** Sterge armor stand-urile ramase (de ex. dupa un crash). */
    private void sweep() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e instanceof ArmorStand && e.getScoreboardTags().contains(TAG)) e.remove();
            }
        }
    }
}
