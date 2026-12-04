package ro.solarstudios.flowcity.bridge.tactical;

import java.io.File;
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
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        Commands.register(plugin, "tgear", "flowcity.tactical.use", (s, c, l, a) -> {
            command(s, a);
            return true;
        }, (s, c, l, a) -> {
            List<String> o = new ArrayList<>();
            if (a.length == 1) {
                o.add("list");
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

    private void deny(Player p, Vest v) {
        p.sendMessage(color(cfg.getString("messages.denied", "&cNu ai voie să porți această vestă oficială.")));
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
            default:
                list(s);
        }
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
}
