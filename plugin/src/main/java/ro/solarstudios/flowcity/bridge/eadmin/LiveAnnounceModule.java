package ro.solarstudios.flowcity.bridge.eadmin;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Cat;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Draft;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Entry;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Limits;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Prio;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Rights;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.module.Modules;

/**
 * Anunturi LIVE pentru cetateni (modul "announce"): categorii (GENERAL, POLICE, EMS, FIRE, CITY, EVENT, EMERGENCY, STAFF), prioritate,
 * coada, oprire, programare, istoric persistent cu cine a transmis. Drepturile vin din LuckPerms (flowcity.announcements.view/create/
 * broadcast/manage + nodurile de categorie). Regulile sunt in {@link AnnounceRules} si {@link LiveQueue}; aici sunt reteaua,
 * persistenta (announcements.json), difuzarea (banda pe client, text in chat pentru cei fara mod) si jurnalul FAdmin.
 */
public final class LiveAnnounceModule extends JsonModule {
    public static final String P_VIEW = "flowcity.announcements.view";
    public static final String P_CREATE = "flowcity.announcements.create";
    public static final String P_BROADCAST = "flowcity.announcements.broadcast";
    public static final String P_MANAGE = "flowcity.announcements.manage";
    /** Nodul vechi al fondatorilor, pastrat pentru compatibilitate. */
    public static final String P_FOUNDER = "flowcity.announce.founder";
    private static final int HISTORY_MAX = 150;

    /** O inregistrare din istoric (si starea unui anunt programat). */
    static final class Rec {
        long id;
        long ts;
        String title = "";
        String text = "";
        String from = "";
        String by = "";
        String byUuid = "";
        String sender = "SELF";
        String cat = "GENERAL";
        String prio = "INFO";
        String status = "SENT";
        int secs = 8;
        boolean sound = true;
        boolean closable = true;
        int every;
        long nextAt;
        int left;
        String stoppedBy = "";
    }

    private final Gson gson = new Gson();
    private final List<Rec> recs = new ArrayList<Rec>();
    private final List<Entry> pending = new ArrayList<Entry>();
    private final Map<UUID, Long> lastSent = new HashMap<UUID, Long>();
    private final Limits limits = new Limits();
    private final Map<Cat, Boolean> restricted = new EnumMap<Cat, Boolean>(Cat.class);
    private LiveQueue queue = new LiveQueue(8);
    private YamlConfiguration cfg;
    private File file;
    private String founders = "Fondatorii FlowCity";
    private int minLevel = FAdminLevel.MANAGER.ordinal();
    private long seq;

    @Override
    public String id() {
        return "announce";
    }

    @Override
    protected void onEnable() {
        Commands.permission(P_VIEW, "Vede panoul de anunțuri LIVE și istoricul", PermissionDefault.OP);
        Commands.permission(P_CREATE, "Compune anunțuri LIVE", PermissionDefault.OP);
        Commands.permission(P_BROADCAST, "Trimite anunțuri LIVE", PermissionDefault.OP);
        Commands.permission(P_MANAGE, "Oprește anunțul activ și administrează anunțurile", PermissionDefault.OP);
        Commands.permission(P_FOUNDER, "Anunțuri oficiale ale fondatorilor (compatibil)", PermissionDefault.OP);
        for (Cat c : Cat.values()) Commands.permission(c.node(), "Anunțuri LIVE în categoria " + c.label, PermissionDefault.OP);
        readConfig();
        file = new File(plugin.getDataFolder(), "announcements.json");
        load();
        on("info", (p, j) -> pushInfo(p));
        on("send", (p, j) -> doSend(p, j));
        on("cancel", (p, j) -> cancel(p, (long) num(j, "id", -1)));
        on("stop", (p, j) -> stop(p, bool(j, "all", false)));
        Commands.register(plugin, "anunt", null, (s, c, l, a) -> {
            if (!(s instanceof Player)) {
                s.sendMessage("Comanda e doar pentru jucători.");
                return true;
            }
            Player p = (Player) s;
            if (a.length > 0 && ("inchide".equalsIgnoreCase(a[0]) || "close".equalsIgnoreCase(a[0]))) {
                LiveQueue.Item cur = queue.active();
                Rec cr = cur == null ? null : rec(cur.id);
                if (cr == null || cr.closable) send(p, "stop", new JsonObject());
                else p.sendMessage("§eAcest anunț nu poate fi închis.");
                return true;
            }
            if (!rights(p).view) {
                p.sendMessage("§cNu ai acces la anunțurile LIVE.");
            } else if (plugin.channel().hasMod(p)) {
                send(p, "open", new JsonObject());
                pushInfo(p);
            } else {
                p.sendMessage("§eAnunțurile se compun din interfața modului FlowCity (instalează modul).");
            }
            return true;
        }, null, "anunturi", "fanunt", "live");
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 20L);
    }

    @Override
    public void onClientReady(Player p) {
        // un jucator care intra in timpul unui anunt il vede cu timpul ramas
        LiveQueue.Item a = queue.active();
        if (a == null) return;
        Rec r = rec(a.id);
        if (r == null || !receives(p, Cat.parse(r.cat))) return;
        int left = (int) Math.max(1, (a.endsAt - System.currentTimeMillis() + 999) / 1000);
        if (left > 0) send(p, "show", showJson(r, left));
    }

    private void readConfig() {
        cfg = ModConfig.load(plugin, "announcements");
        // formatul vechi (announce.yml al fondatorilor) ramane citit ca valori implicite
        YamlConfiguration old = null;
        File of = new File(plugin.getDataFolder(), "announce.yml");
        if (of.exists()) old = YamlConfiguration.loadConfiguration(of);
        founders = cfg.getString("founders-label", old != null ? old.getString("founders-label", "Fondatorii FlowCity") : "Fondatorii FlowCity");
        FAdminLevel lv = FAdminLevel.parse(cfg.getString("min-level", old != null ? old.getString("min-level", "manager") : "manager"));
        minLevel = (lv == null ? FAdminLevel.MANAGER : lv).ordinal();
        limits.titleMax = cfg.getInt("limits.title-max", 48);
        limits.textMax = cfg.getInt("limits.text-max", 240);
        limits.secsMin = cfg.getInt("limits.secs-min", 3);
        limits.secsMax = cfg.getInt("limits.secs-max", 60);
        limits.repeatMax = cfg.getInt("limits.repeat-max", 24);
        limits.everyMinMinutes = cfg.getInt("limits.every-min-minutes", 5);
        limits.delayMaxMinutes = cfg.getInt("limits.delay-max-minutes", 1440);
        limits.cooldownMs = cfg.getInt("limits.cooldown-seconds", 30) * 1000L;
        limits.maxPending = cfg.getInt("limits.max-pending", 10);
        limits.queueMax = Math.max(1, cfg.getInt("limits.queue-max", 8));
        queue = new LiveQueue(limits.queueMax);
        for (Cat c : Cat.values()) restricted.put(c, cfg.getBoolean("categories." + c.id + ".restricted", c.restricted));
    }

    // ---- drepturi ----

    Rights rights(Player p) {
        FAdminLevel lv = FAdminLevel.of(p);
        return AnnounceRules.rights(p.hasPermission(P_VIEW), p.hasPermission(P_CREATE), p.hasPermission(P_BROADCAST),
            p.hasPermission(P_MANAGE) || p.isOp(), p.hasPermission(P_FOUNDER), lv == null ? -1 : lv.ordinal(), minLevel);
    }

    private boolean canCat(Player p, Rights r, Cat c) {
        return AnnounceRules.canUseCategory(r, c, p.hasPermission(c.node()), Boolean.TRUE.equals(restricted.get(c)));
    }

    private boolean receives(Player p, Cat c) {
        boolean staff = FAdminLevel.of(p) != null || rights(p).any();
        return AnnounceRules.receives(c, staff);
    }

    // ---- persistenta ----

    private void load() {
        recs.clear();
        pending.clear();
        if (!file.exists()) return;
        try {
            String s = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            List<Rec> l = gson.fromJson(s, new TypeToken<List<Rec>>() {}.getType());
            if (l == null) return;
            for (Rec r : l) {
                if (r.cat == null || r.cat.isEmpty()) r.cat = "GENERAL";
                recs.add(r);
                seq = Math.max(seq, r.id);
                if ("SCHEDULED".equals(r.status)) pending.add(entryOf(r));
            }
        } catch (Exception e) {
            plugin.getLogger().warning("announcements.json nu s-a putut citi: " + e);
        }
    }

    private void save() {
        try {
            while (recs.size() > HISTORY_MAX) {
                Iterator<Rec> it = recs.iterator();
                boolean removed = false;
                while (it.hasNext()) {
                    if (!"SCHEDULED".equals(it.next().status)) {
                        it.remove();
                        removed = true;
                        break;
                    }
                }
                if (!removed) break;
            }
            plugin.getDataFolder().mkdirs();
            Files.write(file.toPath(), gson.toJson(recs).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            plugin.getLogger().warning("announcements.json nu s-a putut salva: " + e);
        }
    }

    private Entry entryOf(Rec r) {
        Entry e = new Entry();
        e.id = r.id;
        e.draft.title = r.title;
        e.draft.text = r.text;
        e.draft.sender = r.sender;
        e.draft.cat = Cat.parse(r.cat);
        e.draft.prio = Prio.parse(r.prio);
        e.draft.secs = r.secs;
        e.draft.everyMin = r.every;
        e.draft.closable = r.closable;
        e.senderName = r.by;
        e.senderUuid = r.byUuid;
        e.nextAt = r.nextAt;
        e.left = r.left;
        return e;
    }

    private Rec rec(long id) {
        for (Rec r : recs) if (r.id == id) return r;
        return null;
    }

    // ---- retea ----

    private void pushInfo(Player p) {
        Rights rt = rights(p);
        JsonObject o = new JsonObject();
        o.addProperty("view", rt.view);
        o.addProperty("create", rt.create);
        o.addProperty("broadcast", rt.broadcast);
        o.addProperty("manage", rt.manage);
        o.addProperty("founder", rt.founder);
        o.addProperty("can", rt.broadcast);
        o.addProperty("name", p.getName());
        o.addProperty("founders", founders);
        JsonObject l = new JsonObject();
        l.addProperty("titleMax", limits.titleMax);
        l.addProperty("textMax", limits.textMax);
        l.addProperty("secsMin", limits.secsMin);
        l.addProperty("secsMax", limits.secsMax);
        o.add("limits", l);
        JsonArray cats = new JsonArray();
        for (Cat c : Cat.values()) {
            JsonObject e = new JsonObject();
            e.addProperty("id", c.id);
            e.addProperty("label", c.label);
            e.addProperty("allowed", canCat(p, rt, c));
            cats.add(e);
        }
        o.add("cats", cats);
        LiveQueue.Item a = queue.active();
        if (a != null && rt.view) {
            Rec r = rec(a.id);
            if (r != null) {
                JsonObject ao = new JsonObject();
                ao.addProperty("id", r.id);
                ao.addProperty("title", r.title);
                ao.addProperty("cat", r.cat);
                ao.addProperty("from", r.from);
                ao.addProperty("by", r.by);
                ao.addProperty("left", (int) Math.max(0, (a.endsAt - System.currentTimeMillis() + 999) / 1000));
                o.add("active", ao);
            }
        }
        o.addProperty("queued", queue.queued());
        JsonArray h = new JsonArray();
        if (rt.view) {
            for (int i = recs.size() - 1; i >= 0 && h.size() < 60; i--) {
                Rec r = recs.get(i);
                JsonObject e = new JsonObject();
                e.addProperty("id", r.id);
                e.addProperty("ts", r.ts);
                e.addProperty("title", r.title);
                e.addProperty("text", r.text);
                e.addProperty("from", r.from);
                e.addProperty("by", r.by);
                e.addProperty("cat", r.cat);
                e.addProperty("prio", r.prio);
                e.addProperty("status", r.status);
                if (!r.stoppedBy.isEmpty()) e.addProperty("stoppedBy", r.stoppedBy);
                h.add(e);
            }
        }
        o.add("history", h);
        send(p, "info", o);
    }

    private void pushInfoToViewers() {
        for (Player pl : Bukkit.getOnlinePlayers()) if (plugin.channel().hasMod(pl) && rights(pl).view) pushInfo(pl);
    }

    private void reply(Player p, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("text", msg);
        send(p, "res", o);
        if (!plugin.channel().hasMod(p)) p.sendMessage((ok ? "§a" : "§c") + msg);
    }

    private void doSend(Player p, JsonObject j) {
        long now = System.currentTimeMillis();
        Rights rt = rights(p);
        if (!rt.broadcast) {
            reply(p, false, "Nu ai dreptul să trimiți anunțuri LIVE.");
            plugin.getLogger().warning("[anunt] refuzat (fără drept): " + p.getName());
            return;
        }
        Draft d = new Draft();
        d.title = AnnounceRules.sanitize(str(j, "title", ""), 1000);
        d.text = AnnounceRules.sanitize(str(j, "text", ""), 5000);
        String snd = str(j, "sender", "SELF");
        d.sender = "FOUNDERS".equals(snd) ? "FOUNDERS" : "INSTITUTION".equals(snd) ? "INSTITUTION" : "SELF";
        d.cat = Cat.parse(str(j, "cat", "GENERAL"));
        d.prio = Prio.parse(str(j, "prio", "INFO"));
        d.secs = (int) num(j, "secs", 8);
        d.delayMin = (int) num(j, "delay", 0);
        d.repeat = (int) num(j, "repeat", 1);
        d.everyMin = (int) num(j, "every", 0);
        d.closable = bool(j, "closable", true);
        if ("FOUNDERS".equals(d.sender) && !rt.founder) {
            reply(p, false, "Expeditorul „" + founders + "” e doar pentru fondatori.");
            plugin.getLogger().warning("[anunt] expeditor FOUNDERS refuzat: " + p.getName());
            return;
        }
        if (!canCat(p, rt, d.cat)) {
            reply(p, false, "Nu ai dreptul să anunți în categoria " + d.cat.label + ".");
            plugin.getLogger().warning("[anunt] categorie refuzată (" + d.cat + "): " + p.getName());
            return;
        }
        Long last = lastSent.get(p.getUniqueId());
        if (!rt.manage && !AnnounceRules.cooldownOk(last == null ? 0 : last, now, limits)) {
            reply(p, false, "Așteaptă puțin între anunțuri (" + (limits.cooldownMs / 1000) + " s).");
            return;
        }
        String err = AnnounceRules.validate(d, limits);
        if (err != null) {
            reply(p, false, err);
            return;
        }
        Prio eff = AnnounceRules.effectivePrio(d);
        boolean scheduled = d.delayMin > 0 || d.repeat > 1;
        int pend = 0;
        for (Rec r : recs) if ("SCHEDULED".equals(r.status)) pend++;
        if (scheduled && pend >= limits.maxPending) {
            reply(p, false, "Prea multe anunțuri programate (max " + limits.maxPending + ").");
            return;
        }
        Rec r = new Rec();
        r.id = ++seq;
        r.ts = now;
        r.title = d.title;
        r.text = d.text;
        r.sender = d.sender;
        r.cat = d.cat.id;
        r.from = fromLabel(d, p);
        r.by = p.getName();
        r.byUuid = p.getUniqueId().toString();
        r.prio = eff.name();
        r.secs = d.secs;
        r.sound = bool(j, "sound", true);
        r.closable = d.closable;
        r.every = d.everyMin;
        String result;
        if (scheduled) {
            r.status = "SCHEDULED";
            r.nextAt = now + d.delayMin * 60_000L;
            r.left = d.repeat;
            recs.add(r);
            pending.add(entryOf(r));
            result = "Anunț programat.";
        } else {
            LiveQueue.Step st = queue.submit(r.id, eff, r.secs, now);
            if (st == null) {
                seq--;
                reply(p, false, "Coada de anunțuri e plină. Încearcă peste câteva secunde.");
                return;
            }
            r.status = "SENT";
            recs.add(r);
            apply(st);
            result = queue.active() != null && queue.active().id == r.id ? "Anunț trimis LIVE." : "Anunț pus la coadă (" + queue.queued() + " în așteptare).";
        }
        lastSent.put(p.getUniqueId(), now);
        save();
        audit(p, "announce.send", r, "[" + r.cat + "/" + r.prio + ", " + r.status + "]");
        plugin.getLogger().info("[anunt] #" + r.id + " de la " + p.getName() + " (" + r.cat + ", " + r.status + "): " + d.title);
        reply(p, true, result);
        pushInfoToViewers();
    }

    private String fromLabel(Draft d, Player p) {
        if ("FOUNDERS".equals(d.sender)) return founders;
        if ("INSTITUTION".equals(d.sender)) return instLabel(d.cat);
        FAdminLevel lv = FAdminLevel.of(p);
        return (lv == null ? "Staff" : lv == FAdminLevel.OWNER ? "Owner" : lv.label) + " " + p.getName();
    }

    private static String instLabel(Cat c) {
        switch (c) {
            case POLICE:
                return "Poliția FlowCity";
            case EMS:
                return "EMS FlowCity";
            case FIRE:
                return "Pompierii FlowCity";
            case CITY:
                return "Primăria FlowCity";
            case EVENT:
                return "Organizatorii evenimentului";
            case EMERGENCY:
                return "Alertă oficială";
            case STAFF:
                return "Staff FlowCity";
            default:
                return "Anunț oficial";
        }
    }

    private void stop(Player p, boolean all) {
        Rights rt = rights(p);
        LiveQueue.Item a = queue.active();
        if (a == null && queue.queued() == 0) {
            reply(p, false, "Nu e niciun anunț activ.");
            return;
        }
        Rec r = a == null ? null : rec(a.id);
        boolean own = r != null && p.getUniqueId().toString().equals(r.byUuid);
        if (!rt.manage && !(rt.broadcast && own && !all)) {
            reply(p, false, "Doar cine a trimis anunțul sau managerii îl pot opri.");
            plugin.getLogger().warning("[anunt] oprire refuzată: " + p.getName());
            return;
        }
        LiveQueue.Step st = all ? queue.stopAll() : queue.stopActive(System.currentTimeMillis());
        if (r != null) {
            r.status = "STOPPED";
            r.stoppedBy = p.getName();
        }
        apply(st);
        save();
        if (r != null) audit(p, "announce.stop", r, all ? "[tot]" : "[activ]");
        else audit(p, "announce.stop", null, "[coada]");
        reply(p, true, all ? "Anunțurile au fost oprite." : "Anunțul activ a fost oprit.");
        pushInfoToViewers();
    }

    private void cancel(Player p, long id) {
        Rec r = rec(id);
        Rights rt = rights(p);
        if (r == null || !"SCHEDULED".equals(r.status)) {
            reply(p, false, "Anunțul nu mai e programat.");
            return;
        }
        if (!rt.broadcast || (!rt.manage && !p.getUniqueId().toString().equals(r.byUuid))) {
            reply(p, false, "Poți anula doar anunțurile tale.");
            return;
        }
        r.status = "CANCELLED";
        for (Iterator<Entry> it = pending.iterator(); it.hasNext(); ) if (it.next().id == id) it.remove();
        save();
        audit(p, "announce.cancel", r, "");
        reply(p, true, "Anunț anulat.");
        pushInfoToViewers();
    }

    private void audit(Player p, String action, Rec r, String extra) {
        try {
            FAdminModule fa = (FAdminModule) Modules.get("fadm");
            if (fa == null || fa.log == null) return;
            FAdminLevel lv = FAdminLevel.of(p);
            fa.log.add(p.getName(), lv, action, p.getUniqueId(), p.getName(), "",
                r == null ? extra : "#" + r.id + " " + r.title + " " + extra, r == null ? "" : r.text);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("[anunt] jurnal FAdmin: " + e);
        }
    }

    // ---- difuzare ----

    private void tick() {
        long now = System.currentTimeMillis();
        boolean dirty = false;
        if (!pending.isEmpty()) {
            for (Entry e : AnnounceRules.due(pending, now)) {
                Rec r = rec(e.id);
                if (r == null) continue;
                LiveQueue.Step st = queue.submit(r.id, Prio.parse(r.prio), r.secs, now);
                if (st != null) apply(st);
                r.nextAt = e.nextAt;
                r.left = e.left;
                if (!pending.contains(e)) r.status = "SENT";
                dirty = true;
            }
        }
        apply(queue.tick(now));
        if (dirty) save();
    }

    private void apply(LiveQueue.Step st) {
        if (st == null) return;
        if (st.show != null) {
            Rec r = rec(st.show.id);
            if (r != null) broadcast(r, st.secsLeft);
        } else if (st.stopScreens) {
            for (Player pl : Bukkit.getOnlinePlayers()) send(pl, "stop", new JsonObject());
        }
    }

    private JsonObject showJson(Rec r, int secs) {
        JsonObject o = new JsonObject();
        o.addProperty("title", r.title);
        o.addProperty("text", r.text);
        o.addProperty("from", r.from);
        o.addProperty("cat", r.cat);
        o.addProperty("prio", r.prio);
        o.addProperty("secs", secs);
        o.addProperty("closable", r.closable);
        o.addProperty("id", r.id);
        return o;
    }

    private void broadcast(Rec r, int secs) {
        Cat cat = Cat.parse(r.cat);
        String col = "URGENT".equals(r.prio) ? "§c" : "IMPORTANT".equals(r.prio) ? "§6" : "§e";
        JsonObject show = showJson(r, secs);
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (!receives(pl, cat)) {
                if (plugin.channel().hasMod(pl)) send(pl, "stop", new JsonObject());
                continue;
            }
            if (plugin.channel().hasMod(pl)) {
                send(pl, "show", show);
            } else if (r.secs > 0) {
                pl.sendMessage("");
                pl.sendMessage(col + "§l[LIVE · " + cat.label.toUpperCase() + "] §f" + r.title);
                for (String line : r.text.split("\n")) pl.sendMessage("§f" + line);
                pl.sendMessage("§7— " + r.from);
                pl.sendMessage("");
            }
            if (r.sound) {
                String snd = "URGENT".equals(r.prio) ? "minecraft:block.note_block.bell" : "minecraft:entity.experience_orb.pickup";
                FlowCityItemActions.snd(pl, snd, 0.7f, "URGENT".equals(r.prio) ? 0.8f : 1.1f);
            }
        }
    }
}
