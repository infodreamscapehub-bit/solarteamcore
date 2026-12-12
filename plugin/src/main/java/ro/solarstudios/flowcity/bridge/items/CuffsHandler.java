package ro.solarstudios.flowcity.bridge.items;

import com.google.gson.JsonObject;
import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ro.solarstudios.flowcity.bridge.auto.ModLink;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;
import ro.solarstudios.flowcity.bridge.police.CuffHistory;
import ro.solarstudios.flowcity.bridge.police.CuffRules;
import ro.solarstudios.flowcity.bridge.police.PolicePerms;

/**
 * Catuse: politistul incatuseaza (activitate de cateva secunde, la distanta mica), escorteaza si elibereaza. Cat e incatusat, jucatorul
 * nu poate folosi iteme, lovi, sparge/pune blocuri, conduce sau da comenzi (in afara celor permise). Starea se salveaza in fisier:
 * ramane si dupa deconectare sau restart; eliberarea automata (implicit 30 min) previne blocarea. Serverul decide totul.
 */
public final class CuffsHandler implements FlowCityItemActions.Handler, Listener {
    private FlowCityItemActions fx;
    private CuffRegistry reg;
    private CuffHistory hist;
    /** Suspecti urcati de un politist intr-un vehicul: nu pot cobori singuri. */
    private final Set<UUID> seated = new HashSet<UUID>();
    /** Suspectul care e urcat chiar acum (VehicleEnterEvent nu trebuie blocat pentru el). */
    private volatile UUID seatingNow;

    @Override
    public String id() {
        return "catuse";
    }

    @Override
    public void enable(FlowCityItemActions fx) {
        this.fx = fx;
        this.reg = new CuffRegistry(new File(fx.plugin.getDataFolder(), "items/cuffs.tsv"));
        this.hist = new CuffHistory(fx.idb);
        this.hist.closeStaleEscorts();
        Bukkit.getPluginManager().registerEvents(this, fx.plugin);
        Bukkit.getScheduler().runTaskTimer(fx.plugin, new Runnable() {
            @Override
            public void run() {
                tick();
            }
        }, 20L, 20L);
    }

    public boolean isCuffed(UUID u) {
        return reg != null && reg.isCuffed(u);
    }

    public List<UUID> all() {
        return reg.all();
    }

    private void tick() {
        // modul (sistemul medical EGK, vehiculele) vede catusele prin eticheta flowcity.handcuffed
        for (org.bukkit.entity.Player p : Bukkit.getOnlinePlayers()) {
            boolean c = reg.isCuffed(p.getUniqueId());
            if (c) p.addScoreboardTag("flowcity.handcuffed"); else p.removeScoreboardTag("flowcity.handcuffed");
        }
        long max = Math.round(fx.cfg.getDouble("items.catuse.auto-release-minutes", 30) * 60_000.0);
        for (UUID u : reg.expired(System.currentTimeMillis(), max)) {
            Player t = Bukkit.getPlayer(u);
            CuffRegistry.Cuff cc = reg.get(u);
            UUID byOf = cc == null ? null : cc.by;
            doRelease(u, t, null, "eliberare automata");
            if (t != null) t.sendMessage("§aCatusele ti-au fost scoase (timp expirat).");
            if (byOf != null) notifyUser(byOf, NotifyModule.Type.INFO, "Catuse expirate", "Catusele au expirat automat.");
        }
        for (UUID u : reg.all()) {
            Player t = Bukkit.getPlayer(u);
            if (t != null) effects(t);
        }
    }

    private void effects(Player t) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 60, 2, false, false, false), true);
        t.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, 60, 128, false, false, false), true);
    }

    private boolean right(Player p, String right) {
        return PolicePerms.has(p, right) || "police".equalsIgnoreCase(FJobsModule.shiftJob(p));
    }

    private void hist(String event, Player target, UUID targetId, Player officer, String detail) {
        hist.event(event, targetId, target == null ? "" : target.getName(), officer == null ? null : officer.getUniqueId(), officer == null ? "" : officer.getName(), detail);
    }

    private void notifyUser(UUID to, NotifyModule.Type type, String title, String msg) {
        if (to == null) return;
        Player p = Bukkit.getPlayer(to);
        if (p != null) fx.plugin.notifications().send(p.getUniqueId(), type, title, msg);
    }

    private void endEscort(UUID target, Player officerOrNull, String why) {
        CuffRegistry.Cuff c = reg.get(target);
        boolean had = c != null && c.escort != null;
        reg.setEscort(target, null);
        fx.setEscort(target, null);
        if (had) {
            hist.escortEnd(target);
            Player t = Bukkit.getPlayer(target);
            hist("ESCORT_END", t, target, officerOrNull, why);
        }
    }

    private void doRelease(UUID target, Player t, Player by, String why) {
        CuffRegistry.Cuff c = reg.get(target);
        String key = c == null ? "" : c.key;
        endEscort(target, by, why);
        reg.release(target);
        seated.remove(target);
        if (!key.isEmpty()) fx.serials.revoke(key);
        if (t != null) {
            t.removePotionEffect(PotionEffectType.SLOW);
            t.removePotionEffect(PotionEffectType.JUMP);
        }
        hist("RELEASE", t, target, by, why);
        fx.log(by, "catuse", "RELEASE", target, t == null ? target.toString() : t.getName(), why);
    }

    /** Eliberare de catre un admin (comanda /fcitem release sau panoul de admin). */
    public boolean adminRelease(Player t, String admin) {
        if (!reg.isCuffed(t.getUniqueId())) return false;
        doRelease(t.getUniqueId(), t, null, "admin " + admin);
        t.sendMessage("§aCatusele ti-au fost scoase.");
        return true;
    }

    /** Eliberare administrativa pentru un jucator offline (din FAdmin). */
    public boolean adminReleaseId(UUID target, String admin) {
        if (!reg.isCuffed(target)) return false;
        doRelease(target, Bukkit.getPlayer(target), null, "admin " + admin);
        return true;
    }

    public CuffRegistry registry() {
        return reg;
    }

    public CuffHistory history() {
        return hist;
    }

    /** Eliberarea cu o cheie: cheia cu serialul incatusarii, sau cheia de rezerva (deschide orice). */
    boolean releaseWithKey(final FlowCityItemActions.Ctx c, final Player target, final boolean spare) {
        final Player officer = c.player;
        final CuffRegistry.Cuff cuff = reg.get(target.getUniqueId());
        if (cuff == null) {
            c.err(target.getName() + " nu e incatusat.");
            return true;
        }
        if (!c.near(target)) {
            c.err(target.getName() + " e prea departe.");
            return true;
        }
        boolean holdsKey = spare || (c.serial != null && c.serial.equals(cuff.key));
        if (!CuffRules.releaseAllowed(right(officer, PolicePerms.RELEASE), holdsKey, false, false) || !holdsKey) {
            c.err("Cheia nu se potriveste cu aceste catuse.");
            hist("RELEASE_DENIED", target, target.getUniqueId(), officer, "cheie gresita");
            return true;
        }
        if (!c.ready("key", 1500)) return true;
        c.start("Deschizi catusele", c.num("release-seconds", 2) * 1000L, check(c, target, true), new Runnable() {
            @Override
            public void run() {
                if (!reg.isCuffed(target.getUniqueId())) return;
                doRelease(target.getUniqueId(), target, officer, (spare ? "cheie de rezerva " : "cheie ") + officer.getName());
                c.ok("L-ai eliberat pe " + target.getName() + ".");
                target.sendMessage("§a" + officer.getName() + " ti-a scos catusele.");
                notifyUser(cuff.by, NotifyModule.Type.INFO, "Suspect eliberat", target.getName() + " a fost eliberat cu cheia de " + officer.getName() + ".");
            }
        });
        return true;
    }

    private void giveKey(Player officer, Player target) {
        if (!fx.cfg.getBoolean("items.catuse.give-key", true)) return;
        org.bukkit.inventory.ItemStack key = fx.create("cheie_catuse", officer.getUniqueId());
        if (key == null) return;
        String serial = ItemKit.serialOf(key);
        if (serial != null) reg.setKey(target.getUniqueId(), serial);
        java.util.Map<Integer, org.bukkit.inventory.ItemStack> left = officer.getInventory().addItem(key);
        for (org.bukkit.inventory.ItemStack it : left.values()) officer.getWorld().dropItemNaturally(officer.getLocation(), it);
        officer.sendMessage("§7Ai primit cheia catuselor lui " + target.getName() + ".");
    }

    // ------------------------------------------------------------------ utilizare

    @Override
    public boolean onUsePlayer(final FlowCityItemActions.Ctx c, final Player target) {
        final Player officer = c.player;
        if (target.equals(officer)) return true;
        if (!c.near(target)) {
            c.err(target.getName() + " e prea departe.");
            return true;
        }
        if (!c.ready("use", 1500)) return true;
        final boolean cuffed = reg.isCuffed(target.getUniqueId());
        if (cuffed) {
            if (c.sneaking()) {
                toggleEscort(c, target);
                return true;
            }
            if (!CuffRules.releaseAllowed(right(officer, PolicePerms.RELEASE), false, officer.hasPermission("flowcity.items.admin"), fx.cfg.getBoolean("items.catuse.staff-override", false))) {
                c.err("Nu ai dreptul sa elibereze catusele (flowcity.police.handcuffs.release).");
                hist("RELEASE_DENIED", target, target.getUniqueId(), officer, "fara drept");
                return true;
            }
            c.start("Scoti catusele", c.num("release-seconds", 2) * 1000L, check(c, target, true), new Runnable() {
                @Override
                public void run() {
                    if (!reg.isCuffed(target.getUniqueId())) return;
                    doRelease(target.getUniqueId(), target, officer, "eliberat de " + officer.getName());
                    c.ok("L-ai eliberat pe " + target.getName() + ".");
                    target.sendMessage("§a" + officer.getName() + " ti-a scos catusele.");
                }
            });
            return true;
        }
        if (!right(officer, PolicePerms.CUFFS)) {
            c.err("Nu ai dreptul sa incatusezi (flowcity.police.handcuffs).");
            return true;
        }
        if (target.getGameMode() == GameMode.SPECTATOR || target.getGameMode() == GameMode.CREATIVE) {
            c.err("Nu poti incatusa acest jucator.");
            return true;
        }
        if (target.isInsideVehicle()) {
            c.err("Cobora-l din vehicul inainte sa-l incatusezi.");
            return true;
        }
        if (!c.flag("cuff-officers", false) && target.hasPermission("flowcity.politie.officer")) {
            c.err("Nu poti incatusa un coleg.");
            return true;
        }
        c.start("Incatusezi pe " + target.getName(), c.num("cuff-seconds", 3) * 1000L, check(c, target, false), new Runnable() {
            @Override
            public void run() {
                if (!reg.cuff(target.getUniqueId(), officer.getUniqueId(), System.currentTimeMillis())) {
                    c.err(target.getName() + " e deja incatusat.");
                    return;
                }
                effects(target);
                giveKey(officer, target);
                hist("CUFF", target, target.getUniqueId(), officer, "incatusat");
                c.ok("L-ai incatusat pe " + target.getName() + ". Shift + click dreapta = escorteaza.");
                target.sendMessage("§cAi fost incatusat de " + officer.getName() + ".");
                FlowCityItemActions.snd(target, "minecraft:block.chain.place", 1f, 1f);
                c.log("CUFF", target, "incatusat");
            }
        });
        return true;
    }

    private java.util.function.Supplier<String> check(final FlowCityItemActions.Ctx c, final Player target, final boolean wantCuffed) {
        return new java.util.function.Supplier<String>() {
            @Override
            public String get() {
                if (!target.isOnline()) return "tinta s-a deconectat";
                if (!c.near(target)) return "tinta s-a departat";
                if (reg.isCuffed(target.getUniqueId()) != wantCuffed) return "starea tintei s-a schimbat";
                return null;
            }
        };
    }

    private void toggleEscort(FlowCityItemActions.Ctx c, Player target) {
        UUID cur = fx.escortOf(target.getUniqueId());
        if (cur != null && cur.equals(c.player.getUniqueId())) {
            endEscort(target.getUniqueId(), c.player, "oprit de politist");
            c.ok("Ai oprit escortarea.");
            c.log("ESCORT_STOP", target, "");
        } else if (cur != null) {
            c.err("E deja escortat de altcineva.");
        } else {
            if (!right(c.player, PolicePerms.ESCORT)) {
                c.err("Nu ai dreptul sa escortezi (flowcity.police.handcuffs.escort).");
                return;
            }
            if (seated.contains(target.getUniqueId()) || target.isInsideVehicle()) {
                c.err("E intr-un vehicul: foloseste Shift + click dreapta pe vehicul ca sa-l cobori.");
                return;
            }
            if (!CuffRules.canStartEscort(reg.escortedBy(c.player.getUniqueId()).size(), c.num("max-escort", 1))) {
                c.err("Poti escorta un singur suspect o data.");
                return;
            }
            reg.setEscort(target.getUniqueId(), c.player.getUniqueId());
            fx.setEscort(target.getUniqueId(), c.player.getUniqueId());
            hist.escortStart(target.getUniqueId(), target.getName(), c.player.getUniqueId(), c.player.getName(), "walk");
            hist("ESCORT_START", target, target.getUniqueId(), c.player, "");
            c.ok("Il escortezi pe " + target.getName() + ". Click dreapta pe un vehicul = il urci.");
            c.log("ESCORT_START", target, "");
        }
    }

    // ------------------------------------------------------------------ transport in vehicule

    @Override
    public boolean onUseEntity(FlowCityItemActions.Ctx c, Entity veh) {
        Player officer = c.player;
        if (!right(officer, PolicePerms.ESCORT)) {
            c.err("Nu ai dreptul sa transporti suspecti (flowcity.police.handcuffs.escort).");
            return true;
        }
        if (!c.ready("veh", 1200)) return true;
        if (c.sneaking()) {
            unseatFrom(c, veh);
            return true;
        }
        List<CuffRegistry.Cuff> mine = reg.escortedBy(officer.getUniqueId());
        if (mine.isEmpty()) {
            c.err("Nu escortezi pe nimeni. Shift + click dreapta pe suspect, apoi click pe vehicul.");
            return true;
        }
        Player target = Bukkit.getPlayer(mine.get(0).target);
        if (target == null || !target.isOnline()) {
            c.err("Suspectul nu e online.");
            return true;
        }
        double range = c.dbl("vehicle-range", 4.0);
        if (!CuffRules.inRange(target.getLocation().distanceSquared(veh.getLocation()), range) || !c.near(veh)) {
            c.err("Suspectul sau tu sunteti prea departe de vehicul.");
            return true;
        }
        String type;
        try {
            type = veh.getType().getKey().toString();
        } catch (RuntimeException | LinkageError ex) {
            type = veh.getClass().getSimpleName();
        }
        if (!CuffRules.vehicleAllowed(type, fx.cfg.getStringList("items.catuse.vehicle-types"))) {
            c.err("Acest vehicul nu e permis pentru transport.");
            return true;
        }
        JsonObject in = new JsonObject();
        in.addProperty("vehicle", veh.getUniqueId().toString());
        in.addProperty("player", target.getName());
        seatingNow = target.getUniqueId();
        JsonObject r;
        try {
            r = ModLink.call("cuff.seat", in);
        } finally {
            seatingNow = null;
        }
        if (r == null || !r.has("ok") || !r.get("ok").getAsBoolean()) {
            String why = r != null && r.has("msg") ? r.get("msg").getAsString() : "modul nu a raspuns";
            c.err("Nu pot urca suspectul: " + why + ".");
            hist("SEAT_FAIL", target, target.getUniqueId(), officer, why);
            return true;
        }
        int seat = r.has("seat") ? r.get("seat").getAsInt() : -1;
        endEscort(target.getUniqueId(), officer, "urcat in vehicul");
        seated.add(target.getUniqueId());
        hist("SEAT", target, target.getUniqueId(), officer, "loc " + seat + " " + type);
        c.ok("Suspectul a fost urcat pe locul " + seat + ".");
        c.log("SEAT", target, "loc " + seat);
        notifyUser(target.getUniqueId(), NotifyModule.Type.WARN, "Transportat", "Ai fost urcat intr-un vehicul de " + officer.getName() + ".");
        return true;
    }

    private void unseatFrom(FlowCityItemActions.Ctx c, Entity veh) {
        int n = 0;
        for (Entity pass : veh.getPassengers()) {
            if (!(pass instanceof Player) || !reg.isCuffed(pass.getUniqueId())) continue;
            Player t = (Player) pass;
            JsonObject in = new JsonObject();
            in.addProperty("player", t.getName());
            JsonObject r = ModLink.call("cuff.unseat", in);
            if (r != null && r.has("ok") && r.get("ok").getAsBoolean()) {
                seated.remove(t.getUniqueId());
                hist("UNSEAT", t, t.getUniqueId(), c.player, "coborat");
                n++;
            }
        }
        if (n == 0) c.err("Niciun suspect incatusat in acest vehicul.");
        else c.ok("Ai coborat " + n + " suspect(i).");
    }

    // ------------------------------------------------------------------ restrictii pentru cel incatusat

    private boolean bound(Player p) {
        return reg != null && reg.isCuffed(p.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent e) {
        if (bound(e.getPlayer())) {
            e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
            e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (bound(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreak(BlockBreakEvent e) {
        if (bound(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlace(BlockPlaceEvent e) {
        if (bound(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(PlayerDropItemEvent e) {
        if (bound(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player && bound((Player) e.getWhoClicked())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onAttack(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player && bound((Player) e.getDamager())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onVehicle(VehicleEnterEvent e) {
        if (e.getEntered() instanceof Player && bound((Player) e.getEntered()) && !e.getEntered().getUniqueId().equals(seatingNow)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onVehicleExit(VehicleExitEvent e) {
        if (e.getExited() instanceof Player && seated.contains(e.getExited().getUniqueId()) && bound((Player) e.getExited())) {
            e.setCancelled(true);
            ((Player) e.getExited()).sendMessage("§cEsti incatusat: nu poti cobori singur.");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSprint(PlayerToggleSprintEvent e) {
        if (e.isSprinting() && bound(e.getPlayer())) {
            e.setCancelled(true);
            e.getPlayer().setSprinting(false);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        if (!bound(e.getPlayer())) return;
        String cmd = e.getMessage().substring(1).split(" ")[0].toLowerCase(java.util.Locale.ROOT);
        for (String ok : fx.cfg.getStringList("items.catuse.allowed-commands")) if (ok.equalsIgnoreCase(cmd)) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage("§cEsti incatusat: nu poti folosi comenzi.");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (bound(e.getPlayer())) {
            e.getPlayer().sendMessage("§cEsti inca incatusat. Un politist te poate elibera.");
            effects(e.getPlayer());
            seated.remove(e.getPlayer().getUniqueId());
            CuffRegistry.Cuff cf = reg.get(e.getPlayer().getUniqueId());
            if (cf != null) notifyUser(cf.by, NotifyModule.Type.INFO, "Suspect reconectat", e.getPlayer().getName() + " a revenit pe server, inca incatusat.");
        }
    }

    @EventHandler
    public void onQuitCuffed(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        if (!bound(p)) return;
        endEscort(p.getUniqueId(), null, "suspect deconectat");
        seated.remove(p.getUniqueId());
        hist("LOGOUT", p, p.getUniqueId(), null, "deconectat incatusat");
        // iesirea in timp ce esti incatusat e semnalata politiei: ramane incatusat la reintrare
        fx.log(p, "catuse", "LOGOUT_CUFFED", p.getUniqueId(), p.getName(), "deconectat incatusat");
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (o.hasPermission("flowcity.politie.officer")) {
                fx.plugin.notifications().send(o.getUniqueId(), NotifyModule.Type.WARN, "Incatusat deconectat", p.getName() + " a iesit de pe server incatusat. Ramane incatusat la reintrare.");
            }
        }
    }

    @Override
    public void onQuit(Player p) {
        // daca politistul iese, escortele lui se opresc (suspectul ramane incatusat)
        for (CuffRegistry.Cuff cf : reg.escortedBy(p.getUniqueId())) endEscort(cf.target, p, "politist deconectat");
    }
}
