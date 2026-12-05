package ro.solarstudios.flowcity.bridge.tactical;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.items.Rules;
import ro.solarstudios.flowcity.bridge.mdt.MdtModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * Acces la vestele FlowCity Tactical Gear (item din FlowCityCore): un jucator neautorizat nu poate echipa o vesta
 * oficiala (permisiune sau job FlowCity Jobs in tura, din vests.yml). Verificarea e facuta pe server: la click in
 * inventar, la click-dreapta cu vesta in mana si, ca plasa de siguranta, periodic pe vesta deja purtata (dispenser,
 * alte pluginuri). Comenzi: /tgear (lista), /tgear give, /tgear reload, jurnal de distribuire in tactical/log.tsv.
 * Protectia/durabilitatea sunt in modul (flowcity-tactical.toml), nu aici.
 */
public final class TacticalModule extends JsonModule {
    private static final String PREFIX = "FLOWCITYCORE_";

    private static final class Vest {
        String id;
        boolean enabled;
        String faction;
        String tier;
        int minRank;
        List<String> perms = new ArrayList<>();
        List<String> jobs = new ArrayList<>();
    }

    private YamlConfiguration cfg;
    private final Map<String, Vest> vests = new LinkedHashMap<>();
    private final Map<Material, Vest> byMaterial = new HashMap<>();
    private BukkitTask sweep;

    @Override
    public String id() {
        return "tactical";
    }

    private final Listener listener = new Listener() {
        @EventHandler(ignoreCancelled = true)
        public void onClick(InventoryClickEvent e) {
            if (!(e.getWhoClicked() instanceof Player)) return;
            Player p = (Player) e.getWhoClicked();
            Vest incoming = null;
            if (e.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.ARMOR && e.getClickedInventory() instanceof PlayerInventory) {
                incoming = vestOf(e.getCursor());
                if (incoming == null && (e.getClick().isKeyboardClick() || e.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND)) {
                    int btn = e.getHotbarButton();
                    if (btn >= 0) incoming = vestOf(p.getInventory().getItem(btn));
                }
            } else if (e.isShiftClick() && e.getClickedInventory() != null && e.getClickedInventory().getType() == InventoryType.PLAYER) {
                incoming = vestOf(e.getCurrentItem());
                if (incoming != null && vestOf(p.getInventory().getChestplate()) != null) incoming = null; // slotul e ocupat, nu se echipeaza
                if (incoming != null && p.getInventory().getChestplate() != null) incoming = null;
            }
            if (incoming != null && !can(p, incoming)) {
                e.setCancelled(true);
                deny(p, incoming);
            }
        }

        @EventHandler(ignoreCancelled = true)
        public void onUse(PlayerInteractEvent e) {
            if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
            ItemStack it = e.getItem();
            Vest v = vestOf(it);
            if (v != null && !can(e.getPlayer(), v)) {
                e.setCancelled(true);
                deny(e.getPlayer(), v);
            }
        }
    };

    @Override
    protected void onEnable() {
        Commands.permission("flowcity.tactical.use", "Lista vestelor tale (/tgear)", PermissionDefault.TRUE);
        Commands.permission("flowcity.tactical.admin", "/tgear give / reload", PermissionDefault.OP);
        Commands.permission("flowcity.tactical.bypass", "Poate purta orice vesta", PermissionDefault.OP);
        for (String p : new String[] {"command", "swat", "supervisor"}) {
            Commands.permission("flowcity.tactical." + p, "Acces la vestele " + p, PermissionDefault.FALSE);
        }
        load();
        on("adm.get", (p, d) -> {
            if (admin(p)) sendState(p);
        });
        on("adm.save", (p, d) -> {
            if (admin(p)) saveVest(p, d);
        });
        on("adm.give", (p, d) -> {
            if (admin(p)) giveFromGui(p, d);
        });
        on("adm.prot", (p, d) -> {
            if (admin(p)) saveProtection(p, d);
        });
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        Commands.register(plugin, "tgear", "flowcity.tactical.use", (s, c, l, a) -> {
            command(s, a);
            return true;
        }, (s, c, l, a) -> {
            List<String> o = new ArrayList<>();
            if (a.length == 1) {
                o.add("list");
                o.add("debug");
                if (s.hasPermission("flowcity.tactical.admin")) {
                    o.add("give");
                    o.add("reload");
                }
            } else if (a.length == 2 && a[0].equalsIgnoreCase("give")) {
                for (Player p : Bukkit.getOnlinePlayers()) o.add(p.getName());
            } else if (a.length == 3 && a[0].equalsIgnoreCase("give")) {
                o.addAll(vests.keySet());
            }
            return Commands.filter(o, a.length == 0 ? "" : a[a.length - 1]);
        });
    }

    @Override
    public void disable() {
        if (sweep != null) sweep.cancel();
    }

    private void load() {
        cfg = ModConfig.load(plugin, "tactical-gear");
        YamlConfiguration v = ModConfig.load(plugin, "vests");
        vests.clear();
        byMaterial.clear();
        ConfigurationSection sec = v.getConfigurationSection("vests");
        int missing = 0;
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                ConfigurationSection s = sec.getConfigurationSection(id);
                if (s == null) continue;
                Vest x = new Vest();
                x.id = id;
                x.enabled = s.getBoolean("enabled", true) && cfg.getBoolean("categories." + s.getString("faction", "civil"), true);
                x.faction = s.getString("faction", "civil");
                x.tier = s.getString("tier", "STANDARD");
                x.minRank = s.getInt("min-rank", 0);
                x.perms = new ArrayList<>(s.getStringList("permissions"));
                x.jobs = new ArrayList<>(s.getStringList("jobs"));
                vests.put(id, x);
                Material m = Material.matchMaterial(PREFIX + id.toUpperCase(Locale.ROOT));
                if (m != null) byMaterial.put(m, x);
                else missing++;
            }
        }
        plugin.getLogger().info("Tactical Gear: " + byMaterial.size() + "/" + vests.size() + " veste legate de iteme (FLOWCITYCORE_VEST_*).");
        if (missing > 0) {
            plugin.getLogger().info("Tactical Gear: " + missing + " vesta/veste nu au item pe server (FlowCityCore vechi pe server?).");
        }
        if (sweep != null) sweep.cancel();
        int ticks = Math.max(20, cfg.getInt("sweep-ticks", 40));
        sweep = Bukkit.getScheduler().runTaskTimer(plugin, this::sweepAll, ticks, ticks);
    }

    private Vest vestOf(ItemStack it) {
        if (it == null || it.getType() == Material.AIR) return null;
        return byMaterial.get(it.getType());
    }

    /** True daca jucatorul are voie sa poarte vesta (vesta activa si permisiune / job potrivit; liste goale = libera). */
    private boolean can(Player p, Vest v) {
        if (!cfg.getBoolean("enabled", true)) return true;
        if (p.hasPermission("flowcity.tactical.bypass")) return true;
        if (!v.enabled) return false;
        if (v.minRank > 0) {
            MdtModule mdt = MdtModule.instance;
            if (mdt == null || mdt.kitRank(p.getUniqueId()) < v.minRank) return false;
        }
        if (v.perms.isEmpty() && v.jobs.isEmpty()) return true;
        if (Rules.hasAny(p::hasPermission, v.perms)) return true;
        if (!v.jobs.isEmpty()) {
            String job = FJobsModule.shiftJob(p);
            if (job != null && !job.isEmpty() && v.jobs.contains(job)) return true;
        }
        return false;
    }

    /** Motivul pentru care jucatorul nu poate purta vesta, sau null daca poate. */
    private String why(Player p, Vest v) {
        if (!cfg.getBoolean("enabled", true) || p.hasPermission("flowcity.tactical.bypass")) return null;
        if (!v.enabled) return "vesta sau categoria ei (" + v.faction + ") e dezactivată în vests.yml / tactical-gear.yml";
        if (v.minRank > 0) {
            MdtModule mdt = MdtModule.instance;
            int r = mdt == null ? 0 : mdt.kitRank(p.getUniqueId());
            if (r < v.minRank) return "cere grad MDT " + v.minRank + " (tu: " + r + ")";
        }
        if (v.perms.isEmpty() && v.jobs.isEmpty()) return null;
        if (Rules.hasAny(p::hasPermission, v.perms)) return null;
        String job = FJobsModule.shiftJob(p);
        if (!v.jobs.isEmpty() && job != null && !job.isEmpty() && v.jobs.contains(job)) return null;
        return "lipsește permisiunea (" + String.join(" / ", v.perms) + ") sau jobul în tură (" + String.join(" / ", v.jobs) + ")";
    }

    private void deny(Player p, Vest v) {
        String r = why(p, v);
        p.sendMessage(color(cfg.getString("messages.denied", "&cNu ai voie să porți această vestă oficială.") + (r == null ? "" : " &7(" + r + ")")));
    }

    private void sweepAll() {
        if (!cfg.getBoolean("enabled", true)) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            ItemStack chest = p.getInventory().getChestplate();
            Vest v = vestOf(chest);
            if (v == null || can(p, v)) continue;
            p.getInventory().setChestplate(null);
            if ("drop".equalsIgnoreCase(cfg.getString("unauthorized-action", "return"))) {
                p.getWorld().dropItemNaturally(p.getLocation(), chest);
            } else {
                Map<Integer, ItemStack> left = p.getInventory().addItem(chest);
                for (ItemStack r : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), r);
            }
            deny(p, v);
        }
    }

    // ------------------------------------------------------------------ comenzi

    private void command(CommandSender s, String[] a) {
        String sub = a.length == 0 ? "list" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload":
                if (!s.hasPermission("flowcity.tactical.admin")) {
                    s.sendMessage(color("&cNu ai permisiunea."));
                    return;
                }
                load();
                s.sendMessage(color("&aTactical Gear reîncărcat: " + vests.size() + " veste."));
                return;
            case "give":
                give(s, a);
                return;
            case "debug":
                debug(s);
                return;
            default:
                list(s);
        }
    }

    private void debug(CommandSender s) {
        s.sendMessage(color("&6Tactical Gear: " + byMaterial.size() + " / " + vests.size() + " veste legate de iteme."));
        if (!(s instanceof Player)) return;
        Player p = (Player) s;
        ItemStack hand = p.getInventory().getItemInMainHand();
        s.sendMessage(color("&7În mână: &f" + hand.getType().name()));
        Vest hv = vestOf(hand);
        if (hv == null) {
            s.sendMessage(color("&7Itemul din mână nu e o vestă cunoscută (material neasociat în vests.yml)."));
            if (byMaterial.isEmpty()) s.sendMessage(color("&cNicio vestă nu are item pe server: FlowCityCore de pe server nu are vestele (jar vechi?)."));
        } else {
            String r = why(p, hv);
            s.sendMessage(color("&7Vestă: &f" + hv.id + " &7· poți purta: " + (r == null ? "&aDA" : "&cNU &7- " + r)));
        }
        ItemStack chest = p.getInventory().getChestplate();
        s.sendMessage(color("&7Pe piept: &f" + (chest == null ? "nimic" : chest.getType().name())));
    }

    private void list(CommandSender s) {
        StringBuilder ok = new StringBuilder();
        StringBuilder no = new StringBuilder();
        for (Vest v : vests.values()) {
            boolean can = !(s instanceof Player) || can((Player) s, v);
            (can ? ok : no).append(v.id).append(", ");
        }
        s.sendMessage(color("&6Veste disponibile pentru tine: &f" + trim(ok)));
        if (no.length() > 0) s.sendMessage(color("&7Restricționate: " + trim(no)));
    }

    private static String trim(StringBuilder b) {
        return b.length() == 0 ? "-" : b.substring(0, b.length() - 2);
    }

    private void give(CommandSender s, String[] a) {
        if (!s.hasPermission("flowcity.tactical.admin")) {
            s.sendMessage(color("&cNu ai permisiunea."));
            return;
        }
        if (a.length < 3) {
            s.sendMessage(color("&eFolosire: /tgear give <jucător> <vestă>"));
            return;
        }
        Player t = Bukkit.getPlayerExact(a[1]);
        Vest v = vests.get(a[2].toLowerCase(Locale.ROOT));
        if (t == null || v == null) {
            s.sendMessage(color("&cJucător sau vestă necunoscută."));
            return;
        }
        Material m = Material.matchMaterial(PREFIX + v.id.toUpperCase(Locale.ROOT));
        if (m == null) {
            s.sendMessage(color("&cItemul nu există pe server (FlowCityCore pe server nu are vestele)."));
            return;
        }
        Map<Integer, ItemStack> left = t.getInventory().addItem(new ItemStack(m));
        for (ItemStack r : left.values()) t.getWorld().dropItemNaturally(t.getLocation(), r);
        log(s.getName(), t, v);
        s.sendMessage(color("&aI-ai dat lui " + t.getName() + " vesta " + v.id + "."));
    }

    private void log(String admin, Player target, Vest v) {
        File dir = new File(plugin.getDataFolder(), "tactical");
        if (!dir.exists() && !dir.mkdirs()) return;
        try (FileWriter w = new FileWriter(new File(dir, "log.tsv"), true)) {
            w.write(System.currentTimeMillis() + "\t" + admin + "\t" + target.getName() + "\t" + target.getUniqueId() + "\t" + v.id + "\n");
        } catch (IOException ex) {
            plugin.getLogger().warning("Tactical Gear: nu pot scrie jurnalul: " + ex.getMessage());
        }
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    // ------------------------------------------------------------------ FAdmin > Tactical Gear (GUI)

    private static final String[] TIERS = {"LIGHT", "STANDARD", "HEAVY", "SPECIAL"};
    private static final int[] D_DEF = {2, 4, 6, 5};
    private static final double[] D_TOUGH = {0, 0.5, 2, 1};
    private static final double[] D_KB = {0, 0, 0.1, 0};
    private static final int[] D_DUR = {200, 350, 550, 450};
    private static final double[] D_BULLET = {0.10, 0.25, 0.45, 0.35};

    private boolean admin(Player p) {
        if (p.hasPermission("flowcity.tactical.admin")) return true;
        result(p, false, "Nu ai permisiunea flowcity.tactical.admin.");
        return false;
    }

    private void result(Player p, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "adm.result", o);
    }

    private File toml() {
        return new File("config", "flowcity-vests.toml");
    }

    /** Citeste valorile din toml-ul modului (cheie simpla, sectiuni [LIGHT]...). Lipsa = valoarea implicita. */
    private Map<String, String> readToml() {
        Map<String, String> m = new HashMap<>();
        File f = toml();
        if (!f.isFile()) return m;
        try {
            String sec = "";
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.startsWith("#") || t.isEmpty()) continue;
                if (t.startsWith("[") && t.endsWith("]")) {
                    sec = t.substring(1, t.length() - 1).trim();
                    continue;
                }
                int eq = t.indexOf('=');
                if (eq > 0) m.put(sec + "." + t.substring(0, eq).trim(), t.substring(eq + 1).trim());
            }
        } catch (IOException ignore) {
            // raman valorile implicite
        }
        return m;
    }

    private static double dbl(Map<String, String> m, String k, double def) {
        try {
            return Double.parseDouble(m.getOrDefault(k, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean bool(Map<String, String> m, String k, boolean def) {
        String v = m.get(k);
        return v == null ? def : v.equalsIgnoreCase("true");
    }

    private void sendState(Player p) {
        JsonObject o = new JsonObject();
        JsonArray va = new JsonArray();
        for (Vest v : vests.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("id", v.id);
            j.addProperty("enabled", v.enabled);
            j.addProperty("faction", v.faction);
            j.addProperty("tier", v.tier);
            j.addProperty("minRank", v.minRank);
            j.addProperty("perms", String.join(",", v.perms));
            j.addProperty("jobs", String.join(",", v.jobs));
            va.add(j);
        }
        o.add("vests", va);
        Map<String, String> m = readToml();
        JsonArray ta = new JsonArray();
        for (int i = 0; i < 4; i++) {
            JsonObject t = new JsonObject();
            t.addProperty("name", TIERS[i]);
            t.addProperty("defense", (int) dbl(m, TIERS[i] + ".defense", D_DEF[i]));
            t.addProperty("toughness", dbl(m, TIERS[i] + ".toughness", D_TOUGH[i]));
            t.addProperty("knockback", dbl(m, TIERS[i] + ".knockbackResistance", D_KB[i]));
            t.addProperty("durability", (int) dbl(m, TIERS[i] + ".durability", D_DUR[i]));
            t.addProperty("bullet", dbl(m, TIERS[i] + ".bulletResistance", D_BULLET[i]));
            ta.add(t);
        }
        o.add("tiers", ta);
        o.addProperty("wearOn", bool(m, "WEAR.enabled", true));
        o.addProperty("wearStart", dbl(m, "WEAR.startRatio", 0.75));
        o.addProperty("wearMin", dbl(m, "WEAR.minFactor", 0.4));
        o.addProperty("wearDiv", dbl(m, "WEAR.bypassDivisor", 4.0));
        o.addProperty("taczOn", bool(m, "TACZ.enabled", true));
        o.addProperty("tomlOk", toml().isFile());
        o.add("hist", history());
        send(p, "adm.state", o);
    }

    private JsonArray history() {
        JsonArray a = new JsonArray();
        File f = new File(new File(plugin.getDataFolder(), "tactical"), "log.tsv");
        if (!f.isFile()) return a;
        try {
            List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            for (int i = lines.size() - 1; i >= 0 && a.size() < 40; i--) {
                String[] c = lines.get(i).split("\t");
                if (c.length < 5) continue;
                JsonObject j = new JsonObject();
                j.addProperty("t", c[0]);
                j.addProperty("admin", c[1]);
                j.addProperty("player", c[2]);
                j.addProperty("vest", c[4]);
                a.add(j);
            }
        } catch (IOException ignore) {
            // fara istoric
        }
        return a;
    }

    private static List<String> csv(String s, boolean lower) {
        List<String> r = new ArrayList<>();
        if (s == null) return r;
        for (String x : s.split("[,; ]+")) {
            String t = x.trim();
            if (!t.isEmpty() && t.length() < 80) r.add(lower ? t.toLowerCase(Locale.ROOT) : t);
        }
        return r;
    }

    private void saveVest(Player p, JsonObject d) {
        String id = str(d, "id", "");
        if (!vests.containsKey(id)) {
            result(p, false, "Vestă necunoscută.");
            return;
        }
        File f = new File(plugin.getDataFolder(), "vests.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        String base = "vests." + id + ".";
        y.set(base + "enabled", bool(d, "enabled", true));
        y.set(base + "min-rank", Math.max(0, Math.min(6, integer(d, "minRank", 0))));
        y.set(base + "permissions", csv(str(d, "perms", ""), false));
        y.set(base + "jobs", csv(str(d, "jobs", ""), true));
        try {
            y.save(f);
        } catch (IOException e) {
            result(p, false, "Nu pot scrie vests.yml: " + e.getMessage());
            return;
        }
        load();
        result(p, true, "Salvat: " + id);
        sendState(p);
    }

    private void giveFromGui(Player p, JsonObject d) {
        Player t = Bukkit.getPlayerExact(str(d, "player", ""));
        Vest v = vests.get(str(d, "id", ""));
        if (t == null || v == null) {
            result(p, false, "Jucător offline sau vestă necunoscută.");
            return;
        }
        Material m = Material.matchMaterial(PREFIX + v.id.toUpperCase(Locale.ROOT));
        if (m == null) {
            result(p, false, "Itemul nu există pe server.");
            return;
        }
        Map<Integer, ItemStack> left = t.getInventory().addItem(new ItemStack(m));
        for (ItemStack r : left.values()) t.getWorld().dropItemNaturally(t.getLocation(), r);
        log(p.getName(), t, v);
        result(p, true, "I-ai dat lui " + t.getName() + " vesta " + v.id + ".");
        sendState(p);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Scrie config/flowcity-vests.toml (Forge il reciteste singur; durabilitatea se aplica la repornire). */
    private void saveProtection(Player p, JsonObject d) {
        StringBuilder b = new StringBuilder("# Scris din FAdmin > Tactical Gear. Vezi TACTICAL-GEAR.md pentru semnificatii.\n");
        JsonArray ta = d.has("tiers") && d.get("tiers").isJsonArray() ? d.getAsJsonArray("tiers") : new JsonArray();
        for (int i = 0; i < 4; i++) {
            JsonObject t = i < ta.size() ? ta.get(i).getAsJsonObject() : new JsonObject();
            b.append("[").append(TIERS[i]).append("]\n");
            b.append("\tdefense = ").append((int) clamp(num(t, "defense", D_DEF[i]), 0, 20)).append("\n");
            b.append("\ttoughness = ").append(clamp(num(t, "toughness", D_TOUGH[i]), 0, 20)).append("\n");
            b.append("\tknockbackResistance = ").append(clamp(num(t, "knockback", D_KB[i]), 0, 1)).append("\n");
            b.append("\tdurability = ").append((int) clamp(num(t, "durability", D_DUR[i]), 1, 5000)).append("\n");
            b.append("\tbulletResistance = ").append(clamp(num(t, "bullet", D_BULLET[i]), 0, 0.9)).append("\n");
        }
        b.append("[WEAR]\n\tenabled = ").append(bool(d, "wearOn", true)).append("\n");
        b.append("\tstartRatio = ").append(clamp(num(d, "wearStart", 0.75), 0.05, 1)).append("\n");
        b.append("\tminFactor = ").append(clamp(num(d, "wearMin", 0.4), 0, 1)).append("\n");
        b.append("\tbypassDivisor = ").append(clamp(num(d, "wearDiv", 4), 0.5, 100)).append("\n");
        b.append("[TACZ]\n\tenabled = ").append(bool(d, "taczOn", true)).append("\n");
        File f = toml();
        try {
            File dir = f.getParentFile();
            if (dir != null && !dir.isDirectory() && !dir.mkdirs()) throw new IOException("folderul config lipseste");
            Files.write(f.toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            result(p, false, "Nu pot scrie config/flowcity-vests.toml: " + e.getMessage());
            return;
        }
        result(p, true, "Protecție salvată (se aplică imediat; durabilitatea la repornire).");
        sendState(p);
    }
}
