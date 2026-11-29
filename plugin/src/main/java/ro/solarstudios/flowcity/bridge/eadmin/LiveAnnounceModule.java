package ro.solarstudios.flowcity.bridge.eadmin;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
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
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Kind;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Live;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Platform;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceKinds.Section;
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
        // tip + date de transmisiune/link (lipsesc la anunturile vechi)
        String kind = "";
        String creator = "";
        String desc = "";
        String game = "";
        String url = "";
        String thumb = "";
        String streamId = "";
        /** Transmisiunea e confirmata live (API oficial sau confirmarea fondatorului). Fara asta nu scriem LIVE. */
        boolean live;
        boolean mc = true;
        boolean discord;
        boolean auto;
        /** A pornit prima afisare (deduplicare, Discord, thumbnail facute o singura data). */
        boolean started;
        String discordStatus = "";
    }

    /** Setarile din GUI (announce-settings.json): platforme, conturi oficiale, detectare. Secretele raman doar in announcements.yml. */
    static final class PlatSet {
        boolean enabled = true;
        boolean discord;
        String account = "";
    }

    static final class Settings {
        Map<String, PlatSet> platforms = new LinkedHashMap<String, PlatSet>();
        boolean detect;
        /** Ultimul id de transmisiune anuntat per platforma (sa nu repetam dupa restart). */
        Map<String, String> last = new HashMap<String, String>();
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
    private Settings settings = new Settings();
    private File settingsFile;
    private final AnnounceKinds.Dedup dedup = new AnnounceKinds.Dedup();
    private long dedupMs = 6 * 3600_000L;
    private boolean animations = true;
    private List<String> socialDomains = AnnounceKinds.DEFAULT_SOCIAL;
    /** Thumbnail-urile descarcate (JPEG in base64), per id de anunt; cel mult 12 in memorie. */
    private final Map<Long, String> thumbs = new LinkedHashMap<Long, String>();
    /** Iconitele oficiale ale platformelor (PNG in base64), puse de owner in announce-icons/. */
    private final Map<String, String> icons = new LinkedHashMap<String, String>();
    private LiveDetector detector;
    private final Map<Platform, Long> lastPoll = new HashMap<Platform, Long>();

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
        settingsFile = new File(plugin.getDataFolder(), "announce-settings.json");
        load();
        loadSettings();
        loadIcons();
        detector = new LiveDetector(new LiveDetector.Cfg() {
            @Override
            public String twitchClientId() {
                return cfg.getString("detect.twitch.client-id", "").trim();
            }

            @Override
            public String twitchClientSecret() {
                return cfg.getString("detect.twitch.client-secret", "").trim();
            }

            @Override
            public String youtubeKey() {
                return cfg.getString("detect.youtube.api-key", "").trim();
            }
        });
        on("info", (p, j) -> pushInfo(p));
        on("send", (p, j) -> doSend(p, j));
        on("cancel", (p, j) -> cancel(p, (long) num(j, "id", -1)));
        on("stop", (p, j) -> stop(p, bool(j, "all", false)));
        on("end", (p, j) -> end(p, (long) num(j, "id", -1)));
        on("set", (p, j) -> setSetting(p, str(j, "k", ""), str(j, "v", "")));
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
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::detectTick, 600L, 600L);
    }

    @Override
    public void onClientReady(Player p) {
        if (!icons.isEmpty()) {
            JsonObject io = new JsonObject();
            for (Map.Entry<String, String> e : icons.entrySet()) io.addProperty(e.getKey(), e.getValue());
            send(p, "icons", io);
        }
        // un jucator care intra in timpul unui anunt il vede cu timpul ramas
        LiveQueue.Item a = queue.active();
        if (a == null) return;
        Rec r = rec(a.id);
        if (r == null || !r.mc || !receives(p, Cat.parse(r.cat))) return;
        int left = (int) Math.max(1, (a.endsAt - System.currentTimeMillis() + 999) / 1000);
        if (left > 0) {
            send(p, "show", showJson(r, left));
            pushThumbTo(p, r.id);
        }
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
        animations = cfg.getBoolean("animations", true);
        dedupMs = Math.max(1, cfg.getInt("limits.live-dedup-hours", 6)) * 3600_000L;
        List<String> sd = cfg.getStringList("social-domains");
        socialDomains = sd == null || sd.isEmpty() ? AnnounceKinds.DEFAULT_SOCIAL : sd;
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
        JsonArray kinds = new JsonArray();
        for (Kind k : Kind.values()) {
            JsonObject e = new JsonObject();
            e.addProperty("id", k.name());
            e.addProperty("label", k.label);
            e.addProperty("section", k.section.name());
            e.addProperty("live", k.isLive());
            e.addProperty("link", k.hasLink());
            e.addProperty("catFree", k.catFree);
            e.addProperty("cat", k.cat.id);
            e.addProperty("secs", cfg.getInt("kinds." + k.name() + ".secs", k.secs));
            e.addProperty("sound", cfg.getBoolean("kinds." + k.name() + ".sound", true));
            e.addProperty("allowed", kindAllowed(p, rt, k));
            if (k.platform != null) e.addProperty("platform", k.platform.name());
            kinds.add(e);
        }
        o.add("kinds", kinds);
        JsonArray sects = new JsonArray();
        for (Section sc : Section.values()) {
            JsonObject e = new JsonObject();
            e.addProperty("id", sc.name());
            e.addProperty("label", sc.label);
            e.addProperty("discord", webhookFor(sc) != null);
            sects.add(e);
        }
        o.add("sections", sects);
        JsonObject st = new JsonObject();
        st.addProperty("detect", settings.detect);
        JsonObject pls = new JsonObject();
        for (Platform pf : Platform.values()) {
            PlatSet ps = plat(pf);
            JsonObject e = new JsonObject();
            e.addProperty("label", pf.label);
            e.addProperty("enabled", ps.enabled);
            e.addProperty("discord", ps.discord);
            e.addProperty("account", ps.account);
            e.addProperty("autoSupported", LiveDetector.supported(pf));
            e.addProperty("autoReady", LiveDetector.supported(pf) && LiveDetector.configured(pf, detectorCfg()));
            e.addProperty("hasIcon", icons.containsKey(pf.name()));
            pls.add(pf.name(), e);
        }
        st.add("platforms", pls);
        o.add("settings", st);
        o.addProperty("animations", animations);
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
                if (!r.kind.isEmpty()) {
                    e.addProperty("kind", r.kind);
                    e.addProperty("live", r.live);
                    e.addProperty("creator", r.creator);
                    e.addProperty("url", r.url);
                    e.addProperty("mc", r.mc);
                    e.addProperty("discord", r.discord);
                    e.addProperty("discordStatus", r.discordStatus);
                    e.addProperty("auto", r.auto);
                    e.addProperty("nextAt", r.nextAt);
                }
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
        // tipul anuntului: fixeaza categoria (cu exceptia tipurilor oficiale) si cere propriile date
        Kind kind = Kind.parse(str(j, "kind", ""));
        Live lv = new Live();
        if (kind != null) {
            if (!kindAllowed(p, rt, kind)) {
                reply(p, false, "Nu poți trimite anunțuri de tip „" + kind.label + "”.");
                plugin.getLogger().warning("[anunt] tip refuzat (" + kind + "): " + p.getName());
                return;
            }
            if (!kind.catFree) d.cat = kind.cat;
            if (kind == Kind.FOUNDER) d.sender = "FOUNDERS";
            if (kind.isLive() && "INSTITUTION".equals(d.sender)) d.sender = "SELF";
            lv.creator = AnnounceKinds.clean(str(j, "creator", ""), 200);
            lv.desc = AnnounceKinds.clean(str(j, "desc", ""), 1000);
            lv.game = AnnounceKinds.clean(str(j, "game", ""), 200);
            lv.url = str(j, "url", "").trim();
            lv.thumb = str(j, "thumb", "").trim();
            lv.confirmed = kind.isLive() && bool(j, "confirmed", false);
            lv.toMc = bool(j, "mc", true);
            lv.toDiscord = bool(j, "discord", false);
            if (kind.isLive() && d.text.isEmpty()) d.text = AnnounceRules.sanitize(kind.defaultText(lv.creator), 5000);
            if (lv.toDiscord && webhookFor(kind.section) == null) {
                reply(p, false, "Discord nu e configurat pentru secțiunea " + kind.section.label + " (webhook în announcements.yml).");
                return;
            }
            String ve = AnnounceKinds.validate(kind, lv, socialDomains);
            if (ve != null) {
                reply(p, false, ve);
                return;
            }
        }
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
        if (kind != null) {
            r.kind = kind.name();
            r.creator = lv.creator;
            r.desc = lv.desc;
            r.game = lv.game;
            r.url = lv.url;
            r.thumb = lv.thumb;
            r.live = lv.confirmed;
            r.mc = lv.toMc;
            r.discord = lv.toDiscord;
        }
        String key = kind != null && kind.isLive() ? AnnounceKinds.dedupKey(kind, lv) : "";
        String result;
        if (scheduled) {
            r.status = "SCHEDULED";
            r.nextAt = now + d.delayMin * 60_000L;
            r.left = d.repeat;
            recs.add(r);
            pending.add(entryOf(r));
            result = "Anunț programat.";
        } else {
            if (!key.isEmpty() && !dedup.acquire(key, now, dedupMs)) {
                seq--;
                reply(p, false, "Există deja un anunț pentru această transmisiune (încheie-l din Istoric înainte să-l trimiți din nou).");
                return;
            }
            LiveQueue.Step st = null;
            if (r.mc) {
                st = queue.submit(r.id, eff, r.secs, now);
                if (st == null) {
                    if (!key.isEmpty()) dedup.release(key);
                    seq--;
                    reply(p, false, "Coada de anunțuri e plină. Încearcă peste câteva secunde.");
                    return;
                }
            }
            r.status = r.mc ? "SENT" : "DISCORD";
            r.started = true;
            recs.add(r);
            if (st != null) {
                apply(st);
                result = queue.active() != null && queue.active().id == r.id ? "Anunț trimis LIVE." : "Anunț pus la coadă (" + queue.queued() + " în așteptare).";
            } else {
                result = "Anunț trimis pe Discord.";
            }
            afterStart(r);
        }
        lastSent.put(p.getUniqueId(), now);
        save();
        audit(p, "announce.send", r, "[" + r.cat + "/" + r.prio + (kind == null ? "" : "/" + kind) + ", " + r.status + "]");
        plugin.getLogger().info("[anunt] #" + r.id + " de la " + p.getName() + " (" + r.cat + (kind == null ? "" : "/" + kind) + ", " + r.status + "): " + d.title);
        reply(p, true, result);
        pushInfoToViewers();
    }

    /** Poate trimite tipul? Tip activ in config, platforma activata, fondator pentru FOUNDER, drept pe categoria tipului. */
    private boolean kindAllowed(Player p, Rights rt, Kind k) {
        if (!rt.broadcast) return false;
        if (!cfg.getBoolean("kinds." + k.name() + ".enabled", true)) return false;
        if (k.isLive() && !plat(k.platform).enabled) return false;
        if (k == Kind.FOUNDER && !rt.founder) return false;
        return canCat(p, rt, k.cat);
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

    // ---- setari (GUI) ----

    private PlatSet plat(Platform p) {
        PlatSet ps = settings.platforms.get(p.name());
        if (ps == null) {
            ps = new PlatSet();
            settings.platforms.put(p.name(), ps);
        }
        return ps;
    }

    private void loadSettings() {
        settings = new Settings();
        if (settingsFile.exists()) {
            try {
                Settings s = gson.fromJson(new String(Files.readAllBytes(settingsFile.toPath()), StandardCharsets.UTF_8), Settings.class);
                if (s != null) settings = s;
            } catch (Exception e) {
                plugin.getLogger().warning("announce-settings.json nu s-a putut citi: " + e);
            }
        }
        if (settings.platforms == null) settings.platforms = new LinkedHashMap<String, PlatSet>();
        if (settings.last == null) settings.last = new HashMap<String, String>();
        for (Platform pf : Platform.values()) {
            PlatSet ps = plat(pf);
            if (ps.account == null) ps.account = "";
            // implicit: platformele pot fi preluate din announcements.yml (platforms.<P>.account / enabled)
            if (ps.account.isEmpty()) ps.account = cfg.getString("platforms." + pf.name() + ".account", "").trim();
        }
    }

    private void saveSettings() {
        try {
            plugin.getDataFolder().mkdirs();
            Files.write(settingsFile.toPath(), gson.toJson(settings).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            plugin.getLogger().warning("announce-settings.json nu s-a putut salva: " + e);
        }
    }

    private void setSetting(Player p, String k, String v) {
        Rights rt = rights(p);
        if (!rt.manage) {
            reply(p, false, "Doar managerii pot schimba setările anunțurilor.");
            plugin.getLogger().warning("[anunt] setare refuzată: " + p.getName());
            return;
        }
        boolean on = "true".equalsIgnoreCase(v) || "1".equals(v);
        String msg;
        if ("detect".equals(k)) {
            settings.detect = on;
            msg = on ? "Detectarea automată a transmisiunilor e pornită." : "Detectarea automată e oprită.";
        } else if (k.startsWith("platform.")) {
            String[] parts = k.split("\\.");
            Platform pf = parts.length == 3 ? Platform.parse(parts[1]) : null;
            if (pf == null) {
                reply(p, false, "Setare necunoscută.");
                return;
            }
            PlatSet ps = plat(pf);
            if ("enabled".equals(parts[2])) {
                ps.enabled = on;
                msg = pf.label + (on ? " activat." : " dezactivat.");
            } else if ("discord".equals(parts[2])) {
                ps.discord = on;
                msg = "Discord pentru " + pf.label + (on ? " activat." : " dezactivat.");
            } else if ("account".equals(parts[2])) {
                String acc = v == null ? "" : v.trim();
                if (!acc.isEmpty() && !acc.matches("[A-Za-z0-9_.@-]{1,64}")) {
                    reply(p, false, "Cont invalid (litere, cifre, _ . - @; max 64).");
                    return;
                }
                if (!acc.isEmpty() && LiveDetector.supported(pf) && !LiveDetector.validAccount(pf, acc)) {
                    reply(p, false, pf == Platform.YOUTUBE ? "La YouTube trebuie ID-ul canalului (începe cu UC, 24 de caractere)." : "Numele de utilizator Twitch e invalid.");
                    return;
                }
                ps.account = acc;
                msg = "Cont " + pf.label + " salvat.";
            } else {
                reply(p, false, "Setare necunoscută.");
                return;
            }
        } else {
            reply(p, false, "Setare necunoscută.");
            return;
        }
        saveSettings();
        audit(p, "announce.settings", null, "[" + k + "]");
        reply(p, true, msg);
        pushInfoToViewers();
    }

    private LiveDetector.Cfg detectorCfg() {
        return new LiveDetector.Cfg() {
            @Override
            public String twitchClientId() {
                return cfg.getString("detect.twitch.client-id", "").trim();
            }

            @Override
            public String twitchClientSecret() {
                return cfg.getString("detect.twitch.client-secret", "").trim();
            }

            @Override
            public String youtubeKey() {
                return cfg.getString("detect.youtube.api-key", "").trim();
            }
        };
    }

    // ---- iconite oficiale (puse de owner) ----

    /** announce-icons/&lt;platforma&gt;.png (max 64 KB, PNG, cel mult 128x128): trimise clientilor ca sa inlocuiasca pictograma desenata. */
    private void loadIcons() {
        icons.clear();
        File dir = new File(plugin.getDataFolder(), "announce-icons");
        if (!dir.isDirectory()) {
            dir.mkdirs();
            return;
        }
        for (Platform pf : Platform.values()) {
            File f = new File(dir, pf.name().toLowerCase(Locale.ROOT) + ".png");
            if (!f.isFile()) continue;
            try {
                byte[] b = Files.readAllBytes(f.toPath());
                if (b.length > 64 * 1024 || b.length < 16 || (b[0] & 0xFF) != 0x89 || b[1] != 'P') {
                    plugin.getLogger().warning("[anunt] " + f.getName() + " ignorat (PNG de max 64 KB).");
                    continue;
                }
                int w = ((b[16] & 0xFF) << 24) | ((b[17] & 0xFF) << 16) | ((b[18] & 0xFF) << 8) | (b[19] & 0xFF);
                int h = ((b[20] & 0xFF) << 24) | ((b[21] & 0xFF) << 16) | ((b[22] & 0xFF) << 8) | (b[23] & 0xFF);
                if (w < 8 || h < 8 || w > 128 || h > 128) {
                    plugin.getLogger().warning("[anunt] " + f.getName() + " ignorat (dimensiuni 8..128 px).");
                    continue;
                }
                icons.put(pf.name(), Base64.getEncoder().encodeToString(b));
            } catch (Exception e) {
                plugin.getLogger().warning("[anunt] iconița " + f.getName() + ": " + e);
            }
        }
    }

    // ---- Discord ----

    /** Webhook-ul sectiunii (discord.webhooks.&lt;sectiune&gt; sau .default), doar daca e un URL de webhook Discord valid. */
    private String webhookFor(Section sc) {
        String u = cfg.getString("discord.webhooks." + sc.name().toLowerCase(Locale.ROOT), "").trim();
        if (u.isEmpty()) u = cfg.getString("discord.webhooks.default", "").trim();
        return AnnounceNet.isDiscordWebhook(u) ? u : null;
    }

    private void postDiscord(final Rec r) {
        final Kind k = Kind.parse(r.kind);
        if (k == null) return;
        final String hook = webhookFor(k.section);
        if (hook == null) {
            r.discordStatus = "NECONFIGURAT";
            return;
        }
        final Live l = new Live();
        l.creator = r.creator;
        l.desc = r.desc;
        l.game = r.game;
        l.url = r.url;
        l.thumb = r.thumb;
        l.confirmed = r.live;
        String icon = k.isLive() ? cfg.getString("discord.icons." + k.platform.name(), "").trim() : "";
        if (!icon.isEmpty() && AnnounceKinds.checkUrl(icon, null, "Iconița") != null) icon = "";
        final String payload = DiscordEmbed.payload(k, r.title, r.text, r.from, l, System.currentTimeMillis(), icon).toString();
        r.discordStatus = "TRIMIS...";
        final long id = r.id;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                String status;
                try {
                    int code = AnnounceNet.post(hook, "application/json", payload, null, null);
                    status = code >= 200 && code < 300 ? "OK" : "EROARE " + code;
                } catch (Exception e) {
                    status = "EROARE rețea";
                }
                final String st = status;
                Bukkit.getScheduler().runTask(plugin, new Runnable() {
                    @Override
                    public void run() {
                        Rec rr = rec(id);
                        if (rr != null) rr.discordStatus = st;
                        if (!"OK".equals(st)) plugin.getLogger().warning("[anunt] Discord #" + id + ": " + st);
                        save();
                        pushInfoToViewers();
                    }
                });
            }
        });
    }

    // ---- thumbnail ----

    private void fetchThumb(final Rec r) {
        if (r.thumb.isEmpty() || !r.mc) return;
        final long id = r.id;
        final String url = r.thumb;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, new Runnable() {
            @Override
            public void run() {
                final byte[] jpg = AnnounceNet.fetchThumb(url);
                Bukkit.getScheduler().runTask(plugin, new Runnable() {
                    @Override
                    public void run() {
                        if (jpg == null) {
                            plugin.getLogger().info("[anunt] thumbnail indisponibil pentru #" + id);
                            return;
                        }
                        thumbs.put(id, Base64.getEncoder().encodeToString(jpg));
                        while (thumbs.size() > 12) thumbs.remove(thumbs.keySet().iterator().next());
                        LiveQueue.Item a = queue.active();
                        if (a != null && a.id == id) {
                            for (Player pl : Bukkit.getOnlinePlayers()) pushThumbTo(pl, id);
                        }
                    }
                });
            }
        });
    }

    private void pushThumbTo(Player p, long id) {
        String b64 = thumbs.get(id);
        Rec r = rec(id);
        if (b64 == null || r == null || !receives(p, Cat.parse(r.cat))) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("data", b64);
        send(p, "thumb", o);
    }

    /** Prima afisare a unui anunt: Discord + thumbnail, o singura data. */
    private void afterStart(Rec r) {
        if (r.discord) postDiscord(r);
        fetchThumb(r);
    }

    // ---- incheiere / arhivare ----

    private void end(Player p, long id) {
        Rec r = rec(id);
        Rights rt = rights(p);
        if (r == null || r.kind.isEmpty() || "ENDED".equals(r.status)) {
            reply(p, false, "Anunțul nu poate fi încheiat.");
            return;
        }
        if (!rt.broadcast || (!rt.manage && !p.getUniqueId().toString().equals(r.byUuid))) {
            reply(p, false, "Doar cine a trimis anunțul sau managerii îl pot încheia.");
            return;
        }
        archive(r, p.getName());
        audit(p, "announce.end", r, "");
        reply(p, true, "Transmisiune marcată ca încheiată (arhivată).");
        pushInfoToViewers();
    }

    /** Marcheaza anuntul ca incheiat: deduplicarea se elibereaza, programarile ramase se anuleaza, banda activa se opreste. */
    private void archive(Rec r, String by) {
        Kind k = Kind.parse(r.kind);
        if (k != null && k.isLive()) {
            Live l = new Live();
            l.url = r.url;
            l.creator = r.creator;
            l.streamId = r.streamId;
            dedup.release(AnnounceKinds.dedupKey(k, l));
        }
        for (Iterator<Entry> it = pending.iterator(); it.hasNext(); ) if (it.next().id == r.id) it.remove();
        LiveQueue.Item a = queue.active();
        if (a != null && a.id == r.id) apply(queue.stopActive(System.currentTimeMillis()));
        r.status = "ENDED";
        r.stoppedBy = by;
        save();
    }

    // ---- detectare automata (API-uri oficiale) ----

    private long pollEveryMs(Platform p) {
        if (p == Platform.YOUTUBE) return Math.max(600, cfg.getInt("detect.youtube.interval-seconds", 900)) * 1000L;
        return Math.max(60, cfg.getInt("detect.twitch.interval-seconds", 120)) * 1000L;
    }

    /** Ruleaza ASINCRON la fiecare 30 s; apeleaza API-ul doar cand a trecut intervalul platformei. */
    private void detectTick() {
        if (!settings.detect || detector == null) return;
        long now = System.currentTimeMillis();
        LiveDetector.Cfg c = detectorCfg();
        for (final Platform pf : Platform.values()) {
            if (!LiveDetector.supported(pf) || !LiveDetector.configured(pf, c)) continue;
            PlatSet ps = plat(pf);
            if (!ps.enabled || !LiveDetector.validAccount(pf, ps.account)) continue;
            Long lp = lastPoll.get(pf);
            if (lp != null && now - lp < pollEveryMs(pf)) continue;
            lastPoll.put(pf, now);
            LiveDetector.Found f = null;
            boolean ok = true;
            try {
                f = detector.poll(pf, ps.account, now);
            } catch (Exception e) {
                ok = false;
                plugin.getLogger().warning("[anunt] detectare " + pf.label + ": " + e.getMessage());
            }
            if (!ok) continue;
            final LiveDetector.Found found = f;
            Bukkit.getScheduler().runTask(plugin, new Runnable() {
                @Override
                public void run() {
                    onDetected(pf, found);
                }
            });
        }
    }

    private void onDetected(Platform pf, LiveDetector.Found f) {
        String last = settings.last.containsKey(pf.name()) ? settings.last.get(pf.name()) : "";
        boolean ended = detector.confirmEnded(pf, f == null);
        if (f != null) {
            if (!f.streamId.equals(last)) {
                settings.last.put(pf.name(), f.streamId);
                saveSettings();
                autoPublish(f);
            }
        } else if (ended && !last.isEmpty()) {
            settings.last.remove(pf.name());
            saveSettings();
            for (Rec r : recs) {
                Kind rk = Kind.parse(r.kind);
                if (r.auto && rk != null && rk.platform == pf && last.equals(r.streamId) && !"ENDED".equals(r.status)) {
                    archive(r, "API");
                    plugin.getLogger().info("[anunt] transmisiune încheiată (" + pf.label + "): #" + r.id);
                }
            }
            pushInfoToViewers();
        }
    }

    /** Anunt generat din detectarea oficiala: transmisiunea e confirmata de API, deci poate scrie LIVE. */
    private void autoPublish(LiveDetector.Found f) {
        Kind k = f.platform == Platform.YOUTUBE ? Kind.YOUTUBE_LIVE : f.platform == Platform.TWITCH ? Kind.TWITCH_LIVE : null;
        if (k == null || !kindEnabled(k)) return;
        Live l = new Live();
        l.creator = AnnounceKinds.clean(f.creator, AnnounceKinds.CREATOR_MAX);
        l.game = AnnounceKinds.clean(f.game, AnnounceKinds.GAME_MAX);
        l.url = f.url;
        l.thumb = f.thumb;
        l.streamId = f.streamId;
        l.confirmed = true;
        l.auto = true;
        l.toMc = true;
        l.toDiscord = plat(f.platform).discord && webhookFor(k.section) != null;
        String title = AnnounceRules.sanitize(f.title.isEmpty() ? l.creator + " e live" : f.title, limits.titleMax);
        String ve = AnnounceKinds.validate(k, l, socialDomains);
        if (ve != null || title.isEmpty()) {
            plugin.getLogger().warning("[anunt] transmisiune detectată dar refuzată: " + ve);
            return;
        }
        long now = System.currentTimeMillis();
        String key = AnnounceKinds.dedupKey(k, l);
        if (!dedup.acquire(key, now, dedupMs)) return;
        Rec r = new Rec();
        r.id = ++seq;
        r.ts = now;
        r.title = title;
        r.text = AnnounceRules.sanitize(k.defaultText(l.creator), limits.textMax);
        r.sender = "FOUNDERS";
        r.cat = Cat.GENERAL.id;
        r.from = founders;
        r.by = "Detectare automată";
        r.prio = Prio.IMPORTANT.name();
        r.secs = Math.max(limits.secsMin, Math.min(limits.secsMax, cfg.getInt("kinds." + k.name() + ".secs", k.secs)));
        r.sound = cfg.getBoolean("kinds." + k.name() + ".sound", true);
        r.kind = k.name();
        r.creator = l.creator;
        r.game = l.game;
        r.url = l.url;
        r.thumb = l.thumb;
        r.streamId = l.streamId;
        r.live = true;
        r.mc = true;
        r.discord = l.toDiscord;
        r.auto = true;
        LiveQueue.Step st = queue.submit(r.id, Prio.IMPORTANT, r.secs, now);
        if (st == null) {
            dedup.release(key);
            seq--;
            plugin.getLogger().warning("[anunt] coada plină, transmisiunea detectată nu a fost anunțată.");
            return;
        }
        r.status = "SENT";
        r.started = true;
        recs.add(r);
        apply(st);
        afterStart(r);
        save();
        plugin.getLogger().info("[anunt] #" + r.id + " transmisiune detectată automat: " + k.label + " " + l.creator);
        pushInfoToViewers();
    }

    private boolean kindEnabled(Kind k) {
        return cfg.getBoolean("kinds." + k.name() + ".enabled", true) && (!k.isLive() || plat(k.platform).enabled);
    }

    // ---- difuzare ----

    private void tick() {
        long now = System.currentTimeMillis();
        boolean dirty = false;
        if (!pending.isEmpty()) {
            for (Entry e : AnnounceRules.due(pending, now)) {
                Rec r = rec(e.id);
                if (r == null) continue;
                Kind k = Kind.parse(r.kind);
                if (!r.started) {
                    // prima afisare: deduplicare (doar LIVE), Discord si thumbnail o singura data
                    if (k != null && k.isLive()) {
                        Live l = new Live();
                        l.url = r.url;
                        l.creator = r.creator;
                        l.streamId = r.streamId;
                        if (!dedup.acquire(AnnounceKinds.dedupKey(k, l), now, dedupMs)) {
                            for (Iterator<Entry> it = pending.iterator(); it.hasNext(); ) if (it.next().id == r.id) it.remove();
                            r.status = "SKIPPED";
                            dirty = true;
                            continue;
                        }
                    }
                    r.started = true;
                    afterStart(r);
                }
                if (r.mc) {
                    LiveQueue.Step st = queue.submit(r.id, Prio.parse(r.prio), r.secs, now);
                    if (st != null) apply(st);
                }
                r.nextAt = e.nextAt;
                r.left = e.left;
                if (!pending.contains(e)) r.status = r.mc ? "SENT" : "DISCORD";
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
        o.addProperty("anim", animations);
        if (!r.kind.isEmpty()) {
            o.addProperty("kind", r.kind);
            o.addProperty("creator", r.creator);
            o.addProperty("game", r.game);
            o.addProperty("url", r.url);
            o.addProperty("live", r.live);
            o.addProperty("ts", r.ts);
            o.addProperty("hasThumb", !r.thumb.isEmpty());
            Kind k = Kind.parse(r.kind);
            if (k != null && k.platform != null) o.addProperty("platform", k.platform.name());
        }
        return o;
    }

    private static String soundFor(Rec r) {
        Kind k = Kind.parse(r.kind);
        if ("URGENT".equals(r.prio) || k == Kind.EMERGENCY) return "minecraft:block.note_block.bell";
        if (k == null) return "minecraft:entity.experience_orb.pickup";
        switch (k) {
            case FOUNDER:
                return "minecraft:ui.toast.challenge_complete";
            case MAINTENANCE:
                return "minecraft:block.note_block.bass";
            case EVENT_STARTING:
                return "minecraft:entity.player.levelup";
            case YOUTUBE_LIVE:
            case TIKTOK_LIVE:
            case TWITCH_LIVE:
            case KICK_LIVE:
                return "minecraft:block.note_block.pling";
            default:
                return "minecraft:entity.experience_orb.pickup";
        }
    }

    private void broadcast(Rec r, int secs) {
        Cat cat = Cat.parse(r.cat);
        Kind kind = Kind.parse(r.kind);
        String col = "URGENT".equals(r.prio) ? "§c" : "IMPORTANT".equals(r.prio) ? "§6" : "§e";
        String tag = kind == null ? cat.label.toUpperCase() : kind.isLive() ? (r.live ? "LIVE · " : "") + kind.platform.label.toUpperCase() : kind.label.toUpperCase();
        JsonObject show = showJson(r, secs);
        String snd = soundFor(r);
        boolean urgent = "URGENT".equals(r.prio);
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (!receives(pl, cat)) {
                if (plugin.channel().hasMod(pl)) send(pl, "stop", new JsonObject());
                continue;
            }
            if (plugin.channel().hasMod(pl)) {
                send(pl, "show", show);
                pushThumbTo(pl, r.id);
            } else if (r.secs > 0) {
                pl.sendMessage("");
                pl.sendMessage(col + "§l[" + tag + "] §f" + r.title);
                for (String line : r.text.split("\n")) pl.sendMessage("§f" + line);
                if (!r.url.isEmpty()) pl.sendMessage("§b" + r.url);
                pl.sendMessage("§7— " + r.from);
                pl.sendMessage("");
            }
            if (r.sound) FlowCityItemActions.snd(pl, snd, 0.7f, urgent ? 0.8f : 1.1f);
        }
    }
}
