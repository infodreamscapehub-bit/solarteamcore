package ro.solarstudios.flowcity.bridge.interact;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.docs.DocsModule;
import ro.solarstudios.flowcity.bridge.eadmin.FAdminLevel;
import ro.solarstudios.flowcity.bridge.eadmin.LpApi;
import ro.solarstudios.flowcity.bridge.fjobs.FJobDef;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.items.CuffsHandler;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.items.ItemKit;
import ro.solarstudios.flowcity.bridge.items.MedicalHandlers;
import ro.solarstudios.flowcity.bridge.medical.MedicalModule;
import ro.solarstudios.flowcity.bridge.module.Modules;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;

/**
 * Interactiunea dintre jucatori (tasta G in mod). Clientul detecteaza jucatorul din cadru si cere meniul; TOT ce conteaza se decide aici:
 * distanta, linia de vedere, starea ambilor jucatori (incatusat / doborat), rolul (fondator, staff, politie, EMS...), pauzele si
 * cererile cu confirmare (schimb, grup, buletin, urmarire, perchezitie). Actiunile sunt un registru extensibil: alt modul poate adauga
 * propria actiune cu {@link #register(Act)}. Config: interact.yml.
 */
public final class InteractModule extends ro.solarstudios.flowcity.bridge.module.JsonModule {
    public static InteractModule instance;

    // ------------------------------------------------------------------ registrul de actiuni

    /** Disponibilitate: null = ascunsa pentru acest jucator, "" = activa, altfel text = vizibila dar blocata (motivul). */
    public interface Avail {
        String test(Ctx c);
    }

    public interface Run {
        void run(Ctx c);
    }

    /** Contextul unei actiuni: cine, pe cine, rolurile lor si datele introduse de jucator. */
    public static final class Ctx {
        public final InteractModule m;
        public final Player actor;
        public final Player target;
        public final Set<String> aRoles;
        public final Set<String> tRoles;
        public String text = "";
        public int amount = 1;

        Ctx(InteractModule m, Player actor, Player target) {
            this.m = m;
            this.actor = actor;
            this.target = target;
            this.aRoles = m.rolesOf(actor);
            this.tRoles = m.rolesOf(target);
        }

        public boolean has(String role) {
            return aRoles.contains(role);
        }

        public void ok(String msg) {
            m.msg(actor, msg, true);
        }

        public void err(String msg) {
            m.msg(actor, msg, false);
        }
    }

    /** O actiune din meniu. {@code input}: "" (fara), "text" sau "amount". */
    public static final class Act {
        public final String id;
        public final String cat;
        public final String label;
        public final String icon;
        public final String input;
        public final String hint;
        final Avail avail;
        final Run run;
        final boolean clientOnly;

        public Act(String id, String cat, String label, String icon, String input, String hint, boolean clientOnly, Avail avail, Run run) {
            this.id = id;
            this.cat = cat;
            this.label = label;
            this.icon = icon;
            this.input = input;
            this.hint = hint;
            this.clientOnly = clientOnly;
            this.avail = avail;
            this.run = run;
        }
    }

    private static final Map<String, Act> ACTS = new LinkedHashMap<>();
    /** Categoriile din meniu: id -> eticheta, in ordinea afisarii. */
    private static final Map<String, String> CATS = new LinkedHashMap<>();

    static {
        CATS.put("social", "Social");
        CATS.put("police", "Poliție");
        CATS.put("medical", "Medical");
        CATS.put("staff", "Staff");
    }

    public static void register(Act a) {
        ACTS.put(a.id, a);
    }

    public static void category(String id, String label) {
        CATS.put(id, label);
    }

    // ------------------------------------------------------------------ stare

    /** O cerere in asteptare adresata unui jucator (acceptare / refuz). */
    private static final class Req {
        final String kind;
        final UUID from;
        final UUID to;
        final long expires;
        final String text;
        final ItemStack offer;

        Req(String kind, UUID from, UUID to, long expires, String text, ItemStack offer) {
            this.kind = kind;
            this.from = from;
            this.to = to;
            this.expires = expires;
            this.text = text;
            this.offer = offer;
        }
    }

    private static final class Follow {
        final UUID target;
        final long until;

        Follow(UUID target, long until) {
            this.target = target;
            this.until = until;
        }
    }

    private YamlConfiguration cfg;
    private final Map<UUID, Req> pending = new HashMap<>();
    private final Map<UUID, Follow> follows = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> lastTarget = new HashMap<>();
    /** Grupuri: membru -> conducator. */
    private final Map<UUID, UUID> party = new HashMap<>();
    private BukkitTask ticker;

    @Override
    public String id() {
        return "interact";
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        cfg = ModConfig.load(plugin, "interact");
        Commands.permission("flowcity.interact", "Meniul de interactiune dintre jucatori (tasta G)", org.bukkit.permissions.PermissionDefault.TRUE);
        Commands.permission("flowcity.interact.immune", "Imun la actiunile coercitive (catuse, perchezitie, escortare)", org.bukkit.permissions.PermissionDefault.FALSE);
        defineActions();

        on("target", (p, j) -> {
            Player t = reachable(p, str(j, "uuid", ""), cfg.getDouble("range", 6.0));
            long now = System.currentTimeMillis();
            Long last = lastTarget.get(p.getUniqueId());
            if (last != null && now - last < 150) return; // protectie la flood
            lastTarget.put(p.getUniqueId(), now);
            if (t == null) return;
            send(p, "info", info(t, false));
        });
        on("open", (p, j) -> {
            if (!p.hasPermission("flowcity.interact")) return;
            Player t = reachable(p, str(j, "uuid", ""), cfg.getDouble("range", 6.0));
            if (t == null) {
                msg(p, "Jucătorul nu mai e în raza ta.", false);
                return;
            }
            send(p, "menu", menu(new Ctx(this, p, t)));
        });
        on("act", (p, j) -> {
            Act a = ACTS.get(str(j, "id", ""));
            if (a == null || a.clientOnly) return;
            Player t = reachable(p, str(j, "uuid", ""), cfg.getDouble("act-range", 4.5));
            if (t == null) {
                msg(p, "Jucătorul e prea departe sau nu îl mai vezi.", false);
                return;
            }
            Ctx c = new Ctx(this, p, t);
            c.text = clean(str(j, "text", ""), cfg.getInt("text-max", 160));
            c.amount = Math.max(1, Math.min(64, integer(j, "amount", 1)));
            String why = availability(a, c);
            if (why == null) return;
            if (!why.isEmpty()) {
                msg(p, why, false);
                return;
            }
            if (!a.input.isEmpty() && "text".equals(a.input) && c.text.isEmpty()) {
                msg(p, "Scrie ceva înainte să trimiți.", false);
                return;
            }
            try {
                a.run.run(c);
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("interact/" + a.id + ": " + ex);
                msg(p, "Eroare internă.", false);
            }
        });
        on("respond", (p, j) -> respond(p, bool(j, "accept", false)));
        on("followstop", (p, j) -> endFollow(p.getUniqueId(), "Ai oprit urmărirea."));

        Commands.register(plugin, "interact", null, (s, cmd, l, a) -> {
            if (!(s instanceof Player)) return true;
            Player p = (Player) s;
            if (a.length > 0 && (a[0].equalsIgnoreCase("accept") || a[0].equalsIgnoreCase("da"))) respond(p, true);
            else if (a.length > 0 && (a[0].equalsIgnoreCase("deny") || a[0].equalsIgnoreCase("nu"))) respond(p, false);
            else p.sendMessage("§7Folosește tasta §fG§7 pe un jucător. Cerere primită: §f/interact accept§7 sau §f/interact deny§7.");
            return true;
        }, null, "inter");

        ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    @Override
    public void onClientReady(Player p) {
        JsonObject o = new JsonObject();
        o.addProperty("range", cfg.getDouble("range", 6.0));
        o.addProperty("enabled", p.hasPermission("flowcity.interact"));
        send(p, "cfg", o);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
        instance = null;
    }

    @Override
    public void onQuit(Player p) {
        UUID u = p.getUniqueId();
        pending.remove(u);
        pending.values().removeIf(r -> r.from.equals(u));
        follows.remove(u);
        follows.values().removeIf(f -> f.target.equals(u));
        leaveParty(u);
    }

    // ------------------------------------------------------------------ roluri

    /** Rolurile unui jucator, din permisiuni / joburi (interact.yml, "roles"). Fondatorul = nivel Owner FAdmin. */
    public Set<String> rolesOf(Player p) {
        Set<String> out = new HashSet<>();
        FAdminLevel lvl = FAdminLevel.of(p);
        if (lvl != null) out.add("staff");
        if (lvl == FAdminLevel.OWNER || p.hasPermission("flowcity.interact.founder")) out.add("founder");
        String shift = FJobsModule.shiftJob(p);
        for (String role : new String[] {"police", "ems", "fire", "security", "mechanic"}) {
            for (String perm : cfg.getStringList("roles." + role + ".permissions")) {
                if (p.hasPermission(perm)) {
                    out.add(role);
                    break;
                }
            }
            if (!shift.isEmpty()) for (String job : cfg.getStringList("roles." + role + ".jobs")) if (job.equalsIgnoreCase(shift)) out.add(role);
        }
        return out;
    }

    private String factionOf(Set<String> roles) {
        for (String role : new String[] {"police", "ems", "fire", "security", "mechanic"}) {
            if (roles.contains(role)) return cfg.getString("roles." + role + ".label", role);
        }
        return cfg.getString("roles.civil.label", "Civil");
    }

    private String rankOf(Player p, Set<String> roles) {
        String g = null;
        try {
            g = LpApi.primaryGroup(p.getUniqueId());
        } catch (Throwable ignored) {
            // fara LuckPerms
        }
        if (g != null && !g.isEmpty()) {
            String mapped = cfg.getString("ranks." + g.toLowerCase(Locale.ROOT), null);
            if (mapped != null) return mapped;
        }
        if (roles.contains("founder")) return cfg.getString("ranks.owner", "Fondator");
        if (g == null || g.isEmpty() || g.equalsIgnoreCase("default")) return cfg.getString("ranks.default", "Cetățean");
        return Character.toUpperCase(g.charAt(0)) + g.substring(1);
    }

    private String jobOf(Player p) {
        FJobsModule m = FJobsModule.instance;
        if (m == null) return "";
        String id = m.currentJobId(p);
        if (id == null || id.isEmpty()) return "";
        FJobDef d = m.jobDef(id);
        return d == null || d.name == null ? id : d.name;
    }

    /** Date publice despre un jucator, pentru eticheta de deasupra (full = false) sau profil (full = true). */
    private JsonObject info(Player t, boolean full) {
        Set<String> roles = rolesOf(t);
        JsonObject o = new JsonObject();
        o.addProperty("uuid", t.getUniqueId().toString());
        o.addProperty("name", t.getName());
        o.addProperty("id", plugin.ids().idOf(t.getUniqueId()));
        o.addProperty("job", jobOf(t));
        o.addProperty("faction", factionOf(roles));
        o.addProperty("rank", rankOf(t, roles));
        o.addProperty("online", t.isOnline());
        JsonArray rs = new JsonArray();
        for (String r : roles) rs.add(r);
        o.add("roles", rs);
        JsonArray st = new JsonArray();
        if (cuffed(t)) st.add("cuffed");
        if (!MedicalHandlers.downedState(t.getUniqueId()).isEmpty()) st.add("downed");
        if (!FJobsModule.shiftJob(t).isEmpty()) st.add("shift");
        o.add("state", st);
        if (full) {
            UUID lead = party.get(t.getUniqueId());
            if (lead != null) {
                Player lp = Bukkit.getPlayer(lead);
                o.addProperty("group", (lp == null ? "?" : lp.getName()) + " (" + partySize(lead) + ")");
            }
            DocsModule docs = DocsModule.instance;
            if (docs != null) {
                o.addProperty("hasId", docs.valid(t.getUniqueId(), "buletin"));
                o.addProperty("hasLicense", docs.valid(t.getUniqueId(), "permis"));
            }
        }
        return o;
    }

    // ------------------------------------------------------------------ verificari comune

    /** Tinta daca e un jucator real, in raza, vizibil si cu linie de vedere; altfel null. */
    private Player reachable(Player p, String uuid, double range) {
        UUID u;
        try {
            u = UUID.fromString(uuid);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Player t = Bukkit.getPlayer(u);
        if (t == null || t == p || !t.isOnline() || t.isDead() || p.isDead()) return null;
        if (!t.getWorld().equals(p.getWorld())) return null;
        if (p.getGameMode() == GameMode.SPECTATOR || t.getGameMode() == GameMode.SPECTATOR) return null;
        if (!p.canSee(t)) return null;
        if (p.getLocation().distanceSquared(t.getLocation()) > range * range) return null;
        return p.hasLineOfSight(t) ? t : null;
    }

    private static boolean cuffed(Player t) {
        FlowCityItemActions fx = FlowCityItemActions.instance;
        if (fx == null) return false;
        FlowCityItemActions.Handler h = fx.handler("catuse");
        return h instanceof CuffsHandler && ((CuffsHandler) h).isCuffed(t.getUniqueId());
    }

    private boolean immune(Player t) {
        return t.hasPermission("flowcity.interact.immune");
    }

    /** null = ascunsa, "" = ok, text = motivul blocarii. Se aplica si la afisare, si la executie. */
    private String availability(Act a, Ctx c) {
        if (!cfg.getBoolean("actions." + a.id + ".enabled", true)) return null;
        String perm = cfg.getString("actions." + a.id + ".permission", "");
        if (!perm.isEmpty() && !c.actor.hasPermission(perm)) return null;
        // un jucator incatusat sau la pamant nu poate initia nimic (in afara de a cere ajutor)
        if (!a.id.equals("help") && !a.id.equals("report")) {
            if (cuffed(c.actor)) return "Ești încătușat.";
            if (!MedicalHandlers.downedState(c.actor.getUniqueId()).isEmpty()) return "Ești la pământ.";
        }
        String r = a.avail.test(c);
        return r;
    }

    private JsonObject menu(Ctx c) {
        JsonObject o = new JsonObject();
        o.add("target", info(c.target, true));
        JsonArray acts = new JsonArray();
        Set<String> cats = new HashSet<>();
        for (Act a : ACTS.values()) {
            String why = availability(a, c);
            if (why == null) continue;
            JsonObject j = new JsonObject();
            j.addProperty("id", a.id);
            j.addProperty("cat", a.cat);
            j.addProperty("label", a.label);
            j.addProperty("icon", a.icon);
            j.addProperty("input", a.input);
            j.addProperty("hint", a.hint);
            j.addProperty("client", a.clientOnly);
            j.addProperty("enabled", why.isEmpty());
            if (!why.isEmpty()) j.addProperty("reason", why);
            acts.add(j);
            cats.add(a.cat);
        }
        o.add("actions", acts);
        JsonArray cs = new JsonArray();
        for (Map.Entry<String, String> e : CATS.entrySet()) {
            if (!cats.contains(e.getKey())) continue;
            JsonObject j = new JsonObject();
            j.addProperty("id", e.getKey());
            j.addProperty("label", e.getValue());
            cs.add(j);
        }
        o.add("cats", cs);
        o.addProperty("canGive", !c.actor.getInventory().getItemInMainHand().getType().isAir());
        return o;
    }

    // ------------------------------------------------------------------ mesaje catre jucator

    void msg(Player p, String text, boolean ok) {
        JsonObject o = new JsonObject();
        o.addProperty("text", text);
        o.addProperty("ok", ok);
        if (plugin.channel().hasMod(p)) send(p, "msg", o);
        else p.sendMessage((ok ? "§a" : "§c") + text);
    }

    private void bar(Player p, String text) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(text));
    }

    private static String clean(String s, int max) {
        String t = s == null ? "" : s.replaceAll("[\\p{Cntrl}§&]", "").replaceAll("\\s+", " ").trim();
        return t.length() > max ? t.substring(0, max) : t;
    }

    private boolean cool(Player p, String key, long ms) {
        String k = p.getUniqueId() + ":" + key;
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(k);
        if (until != null && until > now) {
            msg(p, "Așteaptă " + ((until - now) / 1000 + 1) + "s.", false);
            return false;
        }
        cooldowns.put(k, now + ms);
        return true;
    }

    private void audit(Player actor, Player target, String action, String detail) {
        FlowCityItemActions fx = FlowCityItemActions.instance;
        if (fx != null) fx.log(actor, "interact", action, target.getUniqueId(), target.getName(), detail);
    }

    private String itemName(ItemStack it) {
        if (it == null || it.getType().isAir()) return "nimic";
        String id = ItemKit.idOf(it);
        FlowCityItemActions fx = FlowCityItemActions.instance;
        String n;
        if (id != null && fx != null) n = fx.name(id);
        else if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) n = it.getItemMeta().getDisplayName();
        else n = it.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return n.replaceAll("[§&][0-9a-fk-or]", "") + (it.getAmount() > 1 ? " x" + it.getAmount() : "");
    }

    private boolean blockedItem(ItemStack it) {
        String id = ItemKit.idOf(it);
        return id != null && cfg.getStringList("blocked-items").contains(id);
    }

    // ------------------------------------------------------------------ cereri (accept / refuz)

    private boolean request(Ctx c, String kind, String text, ItemStack offer) {
        Req old = pending.get(c.target.getUniqueId());
        long now = System.currentTimeMillis();
        if (old != null && old.expires > now) {
            c.err(c.target.getName() + " are deja o cerere în așteptare.");
            return false;
        }
        long ttl = cfg.getInt("request-seconds", 30) * 1000L;
        pending.put(c.target.getUniqueId(), new Req(kind, c.actor.getUniqueId(), c.target.getUniqueId(), now + ttl, text, offer));
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind);
        o.addProperty("from", c.actor.getName());
        o.addProperty("text", text);
        o.addProperty("seconds", (int) (ttl / 1000));
        if (plugin.channel().hasMod(c.target)) send(c.target, "request", o);
        c.target.sendMessage("§e[Interacțiune] §f" + text + " §7(/interact accept | /interact deny)");
        c.ok("Cerere trimisă către " + c.target.getName() + ".");
        return true;
    }

    private void respond(Player p, boolean accept) {
        Req r = pending.remove(p.getUniqueId());
        if (r == null) return;
        JsonObject end = new JsonObject();
        send(p, "request_end", end);
        Player from = Bukkit.getPlayer(r.from);
        if (from == null || !from.isOnline()) return;
        if (System.currentTimeMillis() > r.expires) {
            msg(p, "Cererea a expirat.", false);
            return;
        }
        if (!accept) {
            msg(from, p.getName() + " a refuzat.", false);
            return;
        }
        double range = cfg.getDouble("act-range", 4.5) + 1.5;
        if (!from.getWorld().equals(p.getWorld()) || from.getLocation().distanceSquared(p.getLocation()) > range * range) {
            msg(p, "Ați fost prea departe unul de altul.", false);
            msg(from, "Cererea a eșuat: ați fost prea departe.", false);
            return;
        }
        switch (r.kind) {
            case "trade":
                finishTrade(from, p, r.offer);
                break;
            case "group":
                joinParty(from, p);
                break;
            case "idcard":
                if (DocsModule.instance != null) DocsModule.instance.show(p, from, "buletin");
                audit(from, p, "IDCARD", "buletin aratat cu acord");
                break;
            case "follow":
                follows.put(from.getUniqueId(), new Follow(p.getUniqueId(), System.currentTimeMillis() + cfg.getInt("follow.seconds", 120) * 1000L));
                JsonObject f = new JsonObject();
                f.addProperty("uuid", p.getUniqueId().toString());
                f.addProperty("name", p.getName());
                f.addProperty("seconds", cfg.getInt("follow.seconds", 120));
                send(from, "follow", f);
                msg(from, p.getName() + " a acceptat. Îi vezi poziția pe ecran.", true);
                audit(from, p, "FOLLOW", "urmarire acceptata");
                break;
            case "search":
                doSearch(from, p, true);
                break;
            default:
                break;
        }
    }

    // ------------------------------------------------------------------ schimb / dat obiect

    private void finishTrade(Player a, Player b, ItemStack offer) {
        ItemStack ha = a.getInventory().getItemInMainHand();
        ItemStack hb = b.getInventory().getItemInMainHand();
        if (offer == null || ha == null || !ha.isSimilar(offer) || ha.getAmount() != offer.getAmount()) {
            msg(a, "Schimb anulat: nu mai ții același obiect în mână.", false);
            msg(b, "Schimb anulat: celălalt și-a schimbat obiectul.", false);
            return;
        }
        if (hb == null || hb.getType().isAir()) {
            msg(b, "Ține în mână ce vrei să dai la schimb, apoi acceptă din nou (cererea e consumată).", false);
            msg(a, b.getName() + " nu ținea nimic în mână. Schimb anulat.", false);
            return;
        }
        if (blockedItem(ha) || blockedItem(hb)) {
            msg(a, "Obiectul nu poate fi schimbat.", false);
            msg(b, "Obiectul nu poate fi schimbat.", false);
            return;
        }
        ItemStack ca = ha.clone();
        ItemStack cb = hb.clone();
        a.getInventory().setItemInMainHand(cb);
        b.getInventory().setItemInMainHand(ca);
        msg(a, "Schimb făcut: ai primit " + itemName(cb) + ".", true);
        msg(b, "Schimb făcut: ai primit " + itemName(ca) + ".", true);
        audit(a, b, "TRADE", itemName(ca) + " <-> " + itemName(cb));
    }

    private void give(Ctx c) {
        ItemStack held = c.actor.getInventory().getItemInMainHand();
        if (held == null || held.getType().isAir()) {
            c.err("Ține în mână obiectul pe care vrei să-l dai.");
            return;
        }
        if (blockedItem(held)) {
            c.err("Obiectul acesta nu poate fi dat.");
            return;
        }
        int n = Math.min(held.getAmount(), Math.max(1, c.amount));
        ItemStack part = held.clone();
        part.setAmount(n);
        Map<Integer, ItemStack> left = c.target.getInventory().addItem(part);
        int back = 0;
        for (ItemStack l : left.values()) back += l.getAmount();
        int given = n - back;
        if (given <= 0) {
            c.err(c.target.getName() + " nu are loc în inventar.");
            return;
        }
        if (given >= held.getAmount()) c.actor.getInventory().setItemInMainHand(null);
        else held.setAmount(held.getAmount() - given);
        ItemStack shown = held.clone();
        shown.setAmount(given);
        c.ok("I-ai dat lui " + c.target.getName() + ": " + itemName(shown) + ".");
        msg(c.target, c.actor.getName() + " ți-a dat " + itemName(shown) + ".", true);
        audit(c.actor, c.target, "GIVE", itemName(shown));
    }

    // ------------------------------------------------------------------ grup

    private int partySize(UUID leader) {
        int n = 0;
        for (UUID l : party.values()) if (l.equals(leader)) n++;
        return n;
    }

    private void joinParty(Player leader, Player member) {
        UUID lead = party.containsKey(leader.getUniqueId()) ? party.get(leader.getUniqueId()) : leader.getUniqueId();
        if (party.containsKey(member.getUniqueId())) {
            msg(member, "Ești deja într-un grup.", false);
            return;
        }
        if (!lead.equals(leader.getUniqueId())) {
            msg(leader, "Doar conducătorul grupului poate invita.", false);
            return;
        }
        if (partySize(lead) + (party.containsKey(lead) ? 0 : 1) >= cfg.getInt("group.max-size", 5)) {
            msg(leader, "Grupul e plin.", false);
            return;
        }
        party.put(lead, lead);
        party.put(member.getUniqueId(), lead);
        msg(leader, member.getName() + " a intrat în grup.", true);
        msg(member, "Ai intrat în grupul lui " + leader.getName() + ".", true);
        audit(leader, member, "GROUP", "join");
    }

    private void leaveParty(UUID u) {
        UUID lead = party.remove(u);
        if (lead == null) return;
        if (lead.equals(u)) {
            // conducatorul pleaca: primul membru ramas preia conducerea
            UUID next = null;
            for (Map.Entry<UUID, UUID> e : party.entrySet()) {
                if (e.getValue().equals(u)) {
                    next = e.getKey();
                    break;
                }
            }
            if (next == null) return;
            for (Map.Entry<UUID, UUID> e : party.entrySet()) if (e.getValue().equals(u)) e.setValue(next);
            lead = next;
        }
        // un grup cu un singur om nu mai e grup
        if (partySize(lead) <= 1) party.remove(lead);
    }

    // ------------------------------------------------------------------ perchezitie / vizualizari

    private void doSearch(Player cop, Player t, boolean consent) {
        List<String> rows = new ArrayList<>();
        for (ItemStack it : t.getInventory().getContents()) {
            if (it == null || it.getType().isAir()) continue;
            rows.add(itemName(it));
            if (rows.size() >= 60) break;
        }
        JsonObject o = new JsonObject();
        o.addProperty("title", "Percheziție · " + t.getName());
        JsonArray lines = new JsonArray();
        if (rows.isEmpty()) lines.add("Nu are nimic asupra lui.");
        for (String r : rows) lines.add(r);
        o.add("lines", lines);
        send(cop, "view", o);
        msg(t, "Ești percheziționat de " + cop.getName() + ".", false);
        audit(cop, t, "SEARCH", (consent ? "cu acord" : "incatusat") + ", " + rows.size() + " obiecte");
    }

    private void viewRows(Player to, String title, String... kv) {
        JsonObject o = new JsonObject();
        o.addProperty("title", title);
        JsonArray rows = new JsonArray();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            JsonObject r = new JsonObject();
            r.addProperty("k", kv[i]);
            r.addProperty("v", kv[i + 1]);
            rows.add(r);
        }
        o.add("rows", rows);
        send(to, "view", o);
    }

    // ------------------------------------------------------------------ urmarire

    private void endFollow(UUID actor, String why) {
        Follow f = follows.remove(actor);
        if (f == null) return;
        Player p = Bukkit.getPlayer(actor);
        if (p != null) {
            send(p, "follow_end", new JsonObject());
            msg(p, why, true);
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Req> e : new ArrayList<>(pending.entrySet())) {
            if (e.getValue().expires > now) continue;
            pending.remove(e.getKey());
            Player to = Bukkit.getPlayer(e.getKey());
            if (to != null) send(to, "request_end", new JsonObject());
            Player from = Bukkit.getPlayer(e.getValue().from);
            if (from != null) msg(from, "Cererea către " + (to == null ? "jucător" : to.getName()) + " a expirat.", false);
        }
        for (Map.Entry<UUID, Follow> e : new ArrayList<>(follows.entrySet())) {
            Player a = Bukkit.getPlayer(e.getKey());
            Player t = Bukkit.getPlayer(e.getValue().target);
            if (a == null) {
                follows.remove(e.getKey());
                continue;
            }
            if (t == null || now > e.getValue().until || !t.getWorld().equals(a.getWorld())
                || a.getLocation().distance(t.getLocation()) > cfg.getDouble("follow.max-distance", 120.0)) {
                endFollow(e.getKey(), "Urmărirea s-a încheiat.");
                continue;
            }
            JsonObject o = new JsonObject();
            o.addProperty("x", t.getLocation().getX());
            o.addProperty("y", t.getLocation().getY());
            o.addProperty("z", t.getLocation().getZ());
            send(a, "fpos", o);
        }
    }

    // ------------------------------------------------------------------ catalogul de actiuni

    private static final String OK = "";

    private void defineActions() {
        ACTS.clear();
        // ---- social (oricine)
        register(new Act("profile", "social", "Profil jucător", "profile", "", "", true, c -> OK, c -> {}));
        register(new Act("idcard", "social", "Vezi buletinul", "idcard", "", "", false,
            c -> c.has("police") ? null : OK,
            c -> {
                if (DocsModule.instance == null) {
                    c.err("Documentele nu sunt disponibile.");
                    return;
                }
                request(c, "idcard", c.actor.getName() + " îți cere să-i arăți buletinul.", null);
            }));
        register(new Act("message", "social", "Trimite mesaj", "message", "text", "Scrie mesajul…", false, c -> OK, c -> {
            if (!c.m.cool(c.actor, "msg", cfg.getInt("cooldown.message-seconds", 3) * 1000L)) return;
            c.target.sendMessage("§9[Mesaj] §f" + c.actor.getName() + "§7: §f" + c.text);
            NotifyModule nm = NotifyModule.get();
            if (nm != null) nm.send(c.target, NotifyModule.Type.INFO, "Mesaj de la " + c.actor.getName(), c.text);
            c.ok("Mesaj trimis.");
        }));
        register(new Act("greet", "social", "Salută", "greet", "", "", false, c -> OK, c -> {
            if (!c.m.cool(c.actor, "greet", cfg.getInt("cooldown.greet-seconds", 4) * 1000L)) return;
            String line = "§7* " + c.actor.getName() + " îl salută pe " + c.target.getName() + " *";
            double r = cfg.getDouble("greet-radius", 10.0);
            for (Player q : c.actor.getWorld().getPlayers()) {
                if (q.getLocation().distanceSquared(c.actor.getLocation()) <= r * r) {
                    q.sendMessage(line);
                    if (plugin.channel().hasMod(q)) {
                        JsonObject w = new JsonObject();
                        w.addProperty("uuid", c.actor.getUniqueId().toString());
                        send(q, "wave", w);
                    }
                }
            }
            c.m.bar(c.target, "§f" + c.actor.getName() + " te salută");
            c.ok("Ai salutat.");
        }));
        register(new Act("trade", "social", "Propune schimb", "trade", "", "", false, c -> {
            ItemStack h = c.actor.getInventory().getItemInMainHand();
            if (h == null || h.getType().isAir()) return "Ține în mână ce oferi.";
            if (c.m.blockedItem(h)) return "Obiectul nu poate fi schimbat.";
            return OK;
        }, c -> {
            ItemStack h = c.actor.getInventory().getItemInMainHand().clone();
            c.m.request(c, "trade", c.actor.getName() + " propune un schimb: oferă " + c.m.itemName(h) + ". Ține în mână ce dai la schimb, apoi acceptă.", h);
        }));
        register(new Act("give", "social", "Dă obiect", "give", "amount", "Câte bucăți?", false, c -> {
            ItemStack h = c.actor.getInventory().getItemInMainHand();
            if (h == null || h.getType().isAir()) return "Ține în mână obiectul.";
            if (c.m.blockedItem(h)) return "Obiectul nu poate fi dat.";
            return OK;
        }, c -> c.m.give(c)));
        register(new Act("group_invite", "social", "Invită în grup", "group", "", "", false, c -> {
            UUID mine = c.m.party.get(c.actor.getUniqueId());
            if (mine != null && !mine.equals(c.actor.getUniqueId())) return "Doar conducătorul poate invita.";
            if (c.m.party.containsKey(c.target.getUniqueId())) return "Este deja într-un grup.";
            return OK;
        }, c -> c.m.request(c, "group", c.actor.getName() + " te invită într-un grup.", null)));
        register(new Act("group_leave", "social", "Părăsește grupul", "leave", "", "", false,
            c -> c.m.party.containsKey(c.actor.getUniqueId()) ? OK : null,
            c -> {
                c.m.leaveParty(c.actor.getUniqueId());
                c.ok("Ai părăsit grupul.");
            }));
        register(new Act("help", "social", "Cere ajutor", "help", "", "", false, c -> OK, c -> {
            if (!c.m.cool(c.actor, "help", cfg.getInt("cooldown.help-seconds", 20) * 1000L)) return;
            org.bukkit.Location l = c.actor.getLocation();
            String where = l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ();
            c.target.sendMessage("§c[AJUTOR] §f" + c.actor.getName() + " cere ajutorul tău §7(" + where + ")");
            NotifyModule nm = NotifyModule.get();
            if (nm != null) nm.send(c.target, NotifyModule.Type.WARN, c.actor.getName() + " cere ajutor", "Locație: " + where);
            c.ok("I-ai cerut ajutor lui " + c.target.getName() + ".");
        }));
        register(new Act("follow", "social", "Urmărește", "follow", "", "", false,
            c -> c.m.follows.containsKey(c.actor.getUniqueId()) ? null : OK,
            c -> c.m.request(c, "follow", c.actor.getName() + " vrea să te urmărească (îți vede poziția " + cfg.getInt("follow.seconds", 120) + "s).", null)));
        register(new Act("follow_stop", "social", "Oprește urmărirea", "follow", "", "", false,
            c -> c.m.follows.containsKey(c.actor.getUniqueId()) ? OK : null,
            c -> c.m.endFollow(c.actor.getUniqueId(), "Ai oprit urmărirea.")));
        register(new Act("report", "social", "Raportează", "report", "text", "Motivul raportului…", false, c -> OK, c -> {
            if (c.text.length() < 5) {
                c.err("Descrie motivul (minim 5 caractere).");
                return;
            }
            Bukkit.dispatchCommand(c.actor, "report " + c.target.getName() + " " + c.text);
        }));

        // ---- politie (rol: politie)
        register(new Act("check_id", "police", "Verifică buletinul", "idcard", "", "", false, c -> c.has("police") ? OK : null, c -> {
            if (DocsModule.instance == null) {
                c.err("Documentele nu sunt disponibile.");
                return;
            }
            DocsModule.instance.show(c.target, c.actor, "buletin");
            c.m.audit(c.actor, c.target, "CHECK_ID", "buletin");
        }));
        register(new Act("check_license", "police", "Verifică permisul", "license", "", "", false, c -> c.has("police") ? OK : null, c -> {
            if (DocsModule.instance == null) return;
            DocsModule.instance.show(c.target, c.actor, "permis");
            c.m.audit(c.actor, c.target, "CHECK_LICENSE", "permis");
        }));
        register(new Act("check_gun", "police", "Verifică port-arma", "license", "", "", false, c -> c.has("police") ? OK : null, c -> {
            if (DocsModule.instance == null) return;
            DocsModule.instance.show(c.target, c.actor, "portarma");
            c.m.audit(c.actor, c.target, "CHECK_GUN", "portarma");
        }));
        register(new Act("search", "police", "Percheziționează", "search", "", "", false, c -> {
            if (!c.has("police")) return null;
            if (c.m.immune(c.target)) return "Nu poți percheziționa acest jucător.";
            return OK;
        }, c -> {
            if (cuffed(c.target)) c.m.doSearch(c.actor, c.target, false);
            else c.m.request(c, "search", c.actor.getName() + " vrea să te percheziționeze.", null);
        }));
        register(new Act("cuff", "police", "Încătușează / descătușează", "cuffs", "", "", false, c -> {
            if (!c.has("police")) return null;
            if (c.m.immune(c.target) && !cuffed(c.target)) return "Nu poți încătușa acest jucător.";
            if (!"catuse".equals(ItemKit.idOf(c.actor.getInventory().getItemInMainHand()))) return "Ține cătușele în mână.";
            return OK;
        }, c -> {
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx != null) fx.useHeldOnPlayer(c.actor, c.target, false);
        }));
        register(new Act("escort", "police", "Escortează", "escort", "", "", false, c -> {
            if (!c.has("police")) return null;
            if (!cuffed(c.target)) return "Jucătorul trebuie să fie încătușat.";
            if (!"catuse".equals(ItemKit.idOf(c.actor.getInventory().getItemInMainHand()))) return "Ține cătușele în mână.";
            return OK;
        }, c -> {
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx != null) fx.useHeldOnPlayer(c.actor, c.target, true);
        }));

        // ---- medical
        register(new Act("call_medical", "medical", "Apelează SMURD", "ambulance", "", "", false, c -> OK, c -> {
            if (!(Modules.get("medical") instanceof MedicalModule)) {
                c.err("Sistemul medical nu e activ.");
                return;
            }
            ((MedicalModule) Modules.get("medical")).callFor(c.actor, c.target);
        }));
        register(new Act("check_state", "medical", "Verifică starea", "heart", "", "", false, c -> c.has("ems") ? OK : null, c -> {
            Player t = c.target;
            double max = t.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH) == null ? 20.0
                : t.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();
            String down = MedicalHandlers.downedState(t.getUniqueId());
            c.m.viewRows(c.actor, "Stare pacient · " + t.getName(),
                "Viață", Math.round(t.getHealth() / max * 100) + "%",
                "Foame", t.getFoodLevel() * 5 + "%",
                "Conștiență", down.isEmpty() ? "Conștient" : (down.equals("STABLE") ? "La pământ, stabilizat" : down.equals("ARREST") ? "STOP CARDIAC" : "La pământ, sângerează"),
                "Încătușat", cuffed(t) ? "Da" : "Nu");
            c.m.audit(c.actor, t, "CHECK_STATE", down.isEmpty() ? "ok" : down);
        }));
        register(new Act("treat", "medical", "Începe intervenția", "treat", "", "", false, c -> {
            if (!c.has("ems")) return null;
            String held = ItemKit.idOf(c.actor.getInventory().getItemInMainHand());
            if (!"geanta_medicala".equals(held) && !"defibrilator".equals(held)) return "Ține geanta medicală sau defibrilatorul în mână.";
            return OK;
        }, c -> {
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx != null) fx.useHeldOnPlayer(c.actor, c.target, false);
        }));
        register(new Act("transport", "medical", "Transportă pacientul", "stretcher", "", "", false, c -> {
            if (!c.has("ems")) return null;
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx == null) return null;
            UUID cur = fx.escortOf(c.target.getUniqueId());
            if (cur != null && cur.equals(c.actor.getUniqueId())) return OK;
            if (cur != null) return "E transportat de altcineva.";
            if (MedicalHandlers.downedState(c.target.getUniqueId()).isEmpty()) return "Pacientul nu e la pământ.";
            return OK;
        }, c -> {
            FlowCityItemActions fx = FlowCityItemActions.instance;
            if (fx == null) return;
            UUID cur = fx.escortOf(c.target.getUniqueId());
            if (cur != null && cur.equals(c.actor.getUniqueId())) {
                fx.setEscort(c.target.getUniqueId(), null);
                c.ok("Ai oprit transportul.");
            } else {
                fx.setEscort(c.target.getUniqueId(), c.actor.getUniqueId());
                c.ok("Îl transporți pe " + c.target.getName() + ". Apasă din nou pentru a opri.");
            }
            c.m.audit(c.actor, c.target, "TRANSPORT", "toggle");
        }));

        // ---- staff / fondator
        register(new Act("admin_info", "staff", "Date staff", "admin", "", "", false, c -> c.has("staff") ? OK : null, c -> {
            Player t = c.target;
            org.bukkit.Location l = t.getLocation();
            c.m.viewRows(c.actor, "Date staff · " + t.getName(),
                "UUID", t.getUniqueId().toString(),
                "ID", String.valueOf(c.m.plugin.ids().idOf(t.getUniqueId())),
                "Grup LP", String.valueOf(LpApi.primaryGroup(t.getUniqueId())),
                "Lume", l.getWorld() == null ? "?" : l.getWorld().getName(),
                "Poziție", l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ(),
                "Mod joc", t.getGameMode().name(),
                "Roluri", String.join(", ", c.tRoles));
        }));
        register(new Act("admin_tp", "staff", "Teleport la jucător", "tp", "", "", false,
            c -> c.has("staff") && c.actor.hasPermission("flowcity.eadmin.tp") ? OK : null,
            c -> {
                c.actor.teleport(c.target.getLocation());
                c.ok("Teleportat la " + c.target.getName() + ".");
                c.m.audit(c.actor, c.target, "ADMIN_TP", "to");
            }));
        register(new Act("admin_bring", "staff", "Adu jucătorul", "tp", "", "", false,
            c -> c.has("staff") && c.actor.hasPermission("flowcity.eadmin.tp") ? OK : null,
            c -> {
                c.target.teleport(c.actor.getLocation());
                c.ok(c.target.getName() + " a fost adus la tine.");
                c.m.audit(c.actor, c.target, "ADMIN_BRING", "here");
            }));
    }
}
