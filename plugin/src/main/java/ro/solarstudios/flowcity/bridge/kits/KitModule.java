package ro.solarstudios.flowcity.bridge.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.auto.ModLink;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.mdt.MdtModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;

/**
 * FlowCity Kituri: meniul de kituri (GENERAL / DEPARTAMENT / SPECIAL), revendicarea sigura si administrarea din FAdmin.
 * Clientul doar cere ("claim kit X" cu un ID de operatiune); UUID-ul, accesul, cooldown-ul, locul din inventar si acordarea
 * se decid pe server ({@link KitEngine}); itemele reale se construiesc in mod ({@code KitServer}, apelat prin {@link ModLink}).
 */
public final class KitModule extends JsonModule implements KitEngine.Delivery {
    public static final String PERM_USE = "flowcity.kit.use";
    public static final String PERM_ADMIN = "flowcity.kit.admin";
    public static volatile KitModule instance;

    private YamlConfiguration cfg;
    private KitStore store;
    private KitEngine engine;

    @Override
    public String id() {
        return "kits";
    }

    @Override
    protected void onEnable() {
        instance = this;
        cfg = ModConfig.load(plugin, "kits");
        if (!cfg.getBoolean("enabled", true)) return;
        Commands.permission(PERM_USE, "Foloseste meniul de kituri", PermissionDefault.TRUE);
        Commands.permission(PERM_ADMIN, "Administreaza kiturile din FAdmin", PermissionDefault.OP);
        store = new KitStore(plugin.getDataFolder().toPath().resolve("kits"));
        try {
            store.load();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Kituri: nu pot citi datele (" + e + "). Pornesc cu kiturile implicite; datele vechi raman pe disc.");
        }
        if (!store.hasDefs()) {
            for (KitDef d : KitDefaults.all()) store.putKit(d);
            save();
        }
        ZoneId zone;
        try {
            String tz = cfg.getString("timezone", "");
            zone = tz == null || tz.trim().isEmpty() ? ZoneId.systemDefault() : ZoneId.of(tz.trim());
        } catch (RuntimeException e) {
            zone = ZoneId.systemDefault();
        }
        migrateFcItems();
        engine = new KitEngine(store, this, zone, System::currentTimeMillis);
        engine.configure(cfg.getString("full-inventory", "store"), cfg.getLong("min-gap-ms", 700), cfg.getInt("max-stored", 20));
        for (String[] u : store.uncertain()) {
            plugin.getLogger().warning("Kituri: revendicare neconfirmata (cadere de server?) jucator " + u[0] + " kit " + u[1] + " op " + u[2]
                + ". Cooldown-ul ramane consumat; adminul il poate reseta din FAdmin > Kituri.");
            store.setStatus(UUID.fromString(u[0]), u[1], "UNCERTAIN");
        }
        on("list", (p, j) -> send(p, "state", state(p)));
        on("claim", (p, j) -> claim(p, str(j, "kit", ""), str(j, "op", "")));
        on("collect", (p, j) -> collect(p, str(j, "id", "")));
        on("adm.get", (p, j) -> {
            if (admin(p)) send(p, "adm.state", adminState(p));
        });
        on("adm.save", (p, j) -> adminSave(p, j));
        on("adm.delete", (p, j) -> adminDelete(p, j));
        on("adm.toggle", (p, j) -> adminToggle(p, j));
        on("adm.reset", (p, j) -> adminReset(p, j));
        on("adm.history", (p, j) -> adminHistory(p, j));
        on("adm.search", (p, j) -> adminSearch(p, j));
        on("adm.claims", (p, j) -> adminClaims(p, j));
        Commands.register(plugin, "kituri", PERM_USE, (s, c, l, a) -> {
            if (!(s instanceof Player)) {
                s.sendMessage("Doar in joc.");
                return true;
            }
            Player p = (Player) s;
            if (!plugin.channel().hasMod(p)) {
                p.sendMessage("§cMeniul de kituri cere modul FlowCity instalat.");
                return true;
            }
            send(p, "open", state(p));
            return true;
        }, null);
    }

    /**
     * Instalarile facute inainte de itemele FlowCity cu serial au kiturile implicite fara statie/catuse/bodycam. O SINGURA data (marcaj pe disc)
     * se ADAUGA randurile FCITEM implicite la kiturile implicite care nu au inca niciunul; nimic din ce au editat adminii nu se sterge.
     */
    private void migrateFcItems() {
        java.nio.file.Path mark = plugin.getDataFolder().toPath().resolve("kits").resolve(".fc-items-migrated");
        if (java.nio.file.Files.exists(mark)) return;
        try {
            boolean changed = false;
            for (KitDef def : KitDefaults.all()) {
                KitDef cur = store.kit(def.id);
                if (cur == null) continue;
                boolean has = false;
                for (KitItem k : cur.items) if (!k.isModStack()) has = true;
                if (has) continue;
                for (KitItem k : def.items) {
                    if (!k.isModStack()) {
                        cur.items.add(new KitItem(k.type, k.id, k.count));
                        changed = true;
                    }
                }
            }
            if (changed) save();
            java.nio.file.Files.createDirectories(mark.getParent());
            java.nio.file.Files.write(mark, "1".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Kituri: nu am putut adauga itemele FlowCity la kiturile existente (" + e + "). Le poti adauga din FAdmin > Kituri.");
        }
    }

    // ------------------------------------------------------------------ Delivery (spre mod)

    @Override
    public Map<String, String> scan(List<KitItem> rows) {
        JsonObject spec = new JsonObject();
        JsonArray a = new JsonArray();
        for (KitItem k : rows) a.add(k.toJson());
        spec.add("items", a);
        JsonObject r = ModLink.callRoot("kit", "scan", spec);
        if (!ModLink.ok(r)) return null;
        Map<String, String> out = new java.util.LinkedHashMap<>();
        if (r.has("missing")) for (Map.Entry<String, JsonElement> e : r.getAsJsonObject("missing").entrySet()) out.put(e.getKey(), e.getValue().getAsString());
        return out;
    }

    @Override
    public KitEngine.GiveResult give(UUID u, KitDef.Bundle b) {
        Player p = Bukkit.getPlayer(u);
        if (p == null || !p.isOnline()) return KitEngine.GiveResult.fail("OFFLINE", "Jucătorul nu e conectat.");
        List<KitItem> fc = new ArrayList<>();
        List<KitItem> rest = new ArrayList<>();
        for (KitItem k : b.items) (k.isModStack() ? rest : fc).add(k);
        List<String> lines = new ArrayList<>();
        // 1) itemele FlowCity cu serial (atomic; la esec se anuleaza tot, serialele se sterg). Primele, ca modul sa vada locul ramas.
        FcGrant.Outcome granted = null;
        FcPort port = new FcPort(p);
        if (!fc.isEmpty()) {
            granted = FcGrant.grant(port, u, fc);
            if (!granted.ok) return KitEngine.GiveResult.fail(granted.code, granted.msg);
            for (FcGrant.Minted m : granted.placed) lines.add("1x " + m.name);
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions f0 = fx();
            for (String id : granted.skipped) lines.add("deja ai: " + (f0 == null ? id : fcName(f0, id)));
        }
        // 2) restul (iteme/arme/munitie/rucsac) prin mod, tot atomic
        if (!rest.isEmpty()) {
            KitDef.Bundle mb = new KitDef.Bundle();
            mb.kit = b.kit;
            mb.name = b.name;
            mb.money = 0;
            mb.items.addAll(rest);
            JsonObject spec = new JsonObject();
            spec.addProperty("player", u.toString());
            spec.add("bundle", mb.toJson());
            JsonObject r = ModLink.callRoot("kit", "give", spec);
            if (r == null || !ModLink.ok(r)) {
                if (granted != null) FcGrant.rollback(port, u, granted);
                if (r == null) return KitEngine.GiveResult.fail("ERR", "Serverul de moduri nu răspunde.");
                return KitEngine.GiveResult.fail(r.has("code") ? r.get("code").getAsString() : "ERR", r.has("msg") ? r.get("msg").getAsString() : "");
            }
            if (r.has("lines")) for (JsonElement e : r.getAsJsonArray("lines")) lines.add(e.getAsString());
        }
        if (granted != null) {
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx = fx();
            if (fx != null) for (FcGrant.Minted m : granted.placed) fx.log(p, m.itemId, "ISSUE", u, p.getName(), "kit " + b.kit + ", serial " + m.serial);
        }
        return KitEngine.GiveResult.ok(lines);
    }

    // ------------------------------------------------------------------ iteme FlowCity (cu serial)

    /** Itemele care se emit prin alte fluxuri (probe, fotografii) sau interne: nu au sens intr-un kit. */
    private static final java.util.Set<String> FC_EXCLUDED = new java.util.HashSet<>(java.util.Arrays.asList("proba_amprenta", "fotografie"));

    private static ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx() {
        ro.solarstudios.flowcity.bridge.items.ItemsModule im = ro.solarstudios.flowcity.bridge.items.ItemsModule.instance;
        return im == null ? null : im.actions();
    }

    static String fcName(ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx, String id) {
        return fx.name(id).replaceAll("[&§][0-9a-fk-or]", "");
    }

    @Override
    public String fcMissing(String id) {
        return fcProblem(fx(), id);
    }

    static String fcProblem(ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx, String id) {
        if (fx == null) return "Modulul de iteme FlowCity nu e activ pe server.";
        if (id == null || id.startsWith("_") || FC_EXCLUDED.contains(id) || fx.handler(id) == null) return "Item FlowCity necunoscut: " + id;
        return null;
    }

    /** Puntea FcGrant spre framework-ul de iteme (emitere cu serial) si inventarul Bukkit. */
    private static final class FcPort implements FcGrant.Port {
        private final Player p;

        FcPort(Player p) {
            this.p = p;
        }

        @Override
        public FcGrant.Minted mint(UUID owner, String itemId) {
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx = fx();
            if (fcProblem(fx, itemId) != null) return null;
            org.bukkit.inventory.ItemStack it = fx.create(itemId, owner);
            if (it == null) return null;
            return new FcGrant.Minted(itemId, ro.solarstudios.flowcity.bridge.items.ItemKit.serialOf(it), it, fcName(fx, itemId));
        }

        @Override
        public boolean place(UUID owner, FcGrant.Minted m) {
            return p.getInventory().addItem((org.bukkit.inventory.ItemStack) m.stack).isEmpty();
        }

        @Override
        public void remove(UUID owner, FcGrant.Minted m) {
            org.bukkit.inventory.PlayerInventory inv = p.getInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                org.bukkit.inventory.ItemStack it = inv.getItem(i);
                if (it != null && m.serial.equals(ro.solarstudios.flowcity.bridge.items.ItemKit.serialOf(it))) inv.setItem(i, null);
            }
        }

        @Override
        public void forget(String serial) {
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx = fx();
            if (fx != null) fx.serials.forget(serial);
        }

        @Override
        public boolean has(UUID owner, String itemId) {
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx = fx();
            if (fx == null) return false;
            for (org.bukkit.inventory.ItemStack it : p.getInventory().getContents()) {
                if (it == null || !itemId.equals(ro.solarstudios.flowcity.bridge.items.ItemKit.idOf(it))) continue;
                if (fx.serials.validate(ro.solarstudios.flowcity.bridge.items.ItemKit.serialOf(it), itemId) == ro.solarstudios.flowcity.bridge.items.Serials.Check.OK) return true;
            }
            return false;
        }
    }


    @Override
    public boolean credit(UUID u, int money, String why) {
        if (money <= 0) return true;
        try {
            if (plugin.bank() == null || !plugin.bank().deposit(u, money)) return false;
            ro.solarstudios.flowcity.bridge.hype.HypeModule h = ro.solarstudios.flowcity.bridge.hype.HypeModule.instance;
            if (h != null) h.logTx(u, "KIT", money, "FlowCity Kituri");
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ subiect (date citite de server)

    private KitRules.Subject subject(Player p) {
        KitRules.Subject s = new KitRules.Subject();
        s.uuid = p.getUniqueId();
        s.name = p.getName();
        s.perm = p::hasPermission;
        FJobsModule fj = FJobsModule.instance;
        if (fj != null) {
            s.job = fj.currentJobId(p).toLowerCase(Locale.ROOT);
            s.jobLevel = fj.currentJobLevel(p);
        }
        MdtModule mdt = MdtModule.instance;
        s.rank = mdt == null ? 0 : mdt.kitRank(p.getUniqueId());
        s.hasId = plugin.ids().idOf(p.getUniqueId()) > 0;
        return s;
    }

    private boolean admin(Player p) {
        return p.isOp() || p.hasPermission(PERM_ADMIN);
    }

    private void save() {
        try {
            store.save();
        } catch (IOException e) {
            plugin.getLogger().warning("Kituri: nu pot salva: " + e);
        }
    }

    // ------------------------------------------------------------------ stare pentru meniu

    static String cdText(KitDef d) {
        switch (d.cd) {
            case ONCE:
                return "O singură dată";
            case DAILY:
                return String.format("Zilnic, la %02d:00", d.resetHour);
            case WEEKLY:
                return String.format("Săptămânal, %s %02d:00", new String[] {"", "luni", "marți", "miercuri", "joi", "vineri", "sâmbătă", "duminică"}[d.weekday], d.resetHour);
            default:
                return "La fiecare " + (d.hours % 24 == 0 && d.hours >= 24 ? d.hours / 24 + " zile" : d.hours + " ore");
        }
    }

    private JsonObject state(Player p) {
        KitRules.Subject s = subject(p);
        JsonObject o = new JsonObject();
        o.addProperty("admin", admin(p));
        JsonArray ks = new JsonArray();
        for (KitDef d : store.kits()) {
            if (!d.enabled && !admin(p)) continue;
            KitEngine.Status st = engine.status(d, s);
            // categoriile DEPARTAMENT/SPECIAL ascund kiturile pe care jucatorul nu le poate folosi niciodata? Nu: le aratam blocate, cu motivul.
            JsonObject k = d.toJson();
            k.remove("uuids");
            k.remove("permission");
            k.addProperty("state", st.state);
            k.addProperty("reason", st.reason);
            k.addProperty("remaining", st.remaining == Long.MAX_VALUE ? -1 : st.remaining);
            k.addProperty("cdText", cdText(d));
            ks.add(k);
        }
        o.add("kits", ks);
        JsonArray stg = new JsonArray();
        for (KitStore.Pending pe : store.pending(p.getUniqueId())) {
            JsonObject e = new JsonObject();
            e.addProperty("id", pe.id);
            e.addProperty("kit", pe.kit);
            e.addProperty("name", pe.bundle.name);
            e.addProperty("ts", pe.ts);
            e.addProperty("count", pe.bundle.items.size());
            stg.add(e);
        }
        o.add("storage", stg);
        o.addProperty("modOk", engine.modReachable());
        return o;
    }

    // ------------------------------------------------------------------ revendicare

    private void claim(Player p, String kit, String op) {
        KitEngine.Result r = engine.claim(subject(p), kit, op, p.getName());
        send(p, "result", r.toJson());
        if (r.ok) notifyOk(p, r);
        else if ("COOLDOWN".equals(r.code) || "DENIED".equals(r.code) || "FULL".equals(r.code)) notifyWarn(p, r.msg);
        send(p, "state", state(p));
    }

    private void collect(Player p, String id) {
        KitEngine.Result r = engine.collect(p.getUniqueId(), p.getName(), id);
        send(p, "result", r.toJson());
        if (r.ok) notifyOk(p, r);
        send(p, "state", state(p));
    }

    private void notifyOk(Player p, KitEngine.Result r) {
        if (!cfg.getBoolean("notify", true) || !NotifyApi.ready()) return;
        NotifyApi.to(p).category(NotifyCategory.SUCCESS).title("FLOWCITY").text(r.msg).key("kit-" + r.kit).send();
    }

    private void notifyWarn(Player p, String msg) {
        if (!cfg.getBoolean("notify", true) || !NotifyApi.ready()) return;
        NotifyApi.to(p).category(NotifyCategory.WARNING).title("FLOWCITY").text(msg).key("kit-warn").send();
    }

    // ------------------------------------------------------------------ administrare (FAdmin > Kituri)

    private JsonObject adminState(Player p) {
        JsonObject o = new JsonObject();
        JsonArray ks = new JsonArray();
        for (KitDef d : store.kits()) {
            JsonObject k = d.toJson();
            String un = engine.unavailable(d);
            k.addProperty("unavailable", un == null ? "" : un);
            ks.add(k);
        }
        o.add("kits", ks);
        o.addProperty("pending", store.pendingCount());
        o.addProperty("history", store.historySize());
        o.addProperty("modOk", engine.modReachable());
        return o;
    }

    private void adminSave(Player p, JsonObject j) {
        if (!admin(p)) return;
        try {
            if (!j.has("kit") || !j.get("kit").isJsonObject()) throw new IllegalArgumentException("Date lipsă.");
            KitDef d = KitDef.fromJson(j.getAsJsonObject("kit"));
            String prob = d.problem();
            if (prob != null) throw new IllegalArgumentException(prob);
            // randurile se valideaza in REGISTRUL REAL: un id inexistent nu se poate salva
            List<KitItem> rows = new ArrayList<>();
            for (KitItem k : d.items) if (k.isModStack() && !k.isToken()) rows.add(k);
            if (!rows.isEmpty()) {
                Map<String, String> miss = scan(rows);
                if (miss == null) throw new IllegalArgumentException("Serverul de moduri nu răspunde: nu pot verifica itemele.");
                if (!miss.isEmpty()) throw new IllegalArgumentException(miss.values().iterator().next());
            }
            for (KitItem k : d.items) {
                if (k.isToken() && !k.id.startsWith("@backpack.")) throw new IllegalArgumentException("Token necunoscut: " + k.id);
                if (!k.isModStack()) {
                    String why = fcMissing(k.id);
                    if (why != null) throw new IllegalArgumentException(why);
                }
            }
            boolean isNew = store.kit(d.id) == null;
            boolean create = bool(j, "create", false);
            if (create && !isNew) throw new IllegalArgumentException("Există deja un kit cu acest ID.");
            if (!create && isNew) throw new IllegalArgumentException("Kitul nu mai există.");
            store.putKit(d);
            save();
            engine.invalidate();
            audit(p, (isNew ? "creat " : "editat ") + d.id);
            JsonObject r = new JsonObject();
            r.addProperty("ok", true);
            r.addProperty("msg", "Kit salvat: " + d.name);
            send(p, "adm.result", r);
        } catch (IllegalArgumentException e) {
            err(p, e.getMessage());
        }
        send(p, "adm.state", adminState(p));
    }

    private void adminDelete(Player p, JsonObject j) {
        if (!admin(p)) return;
        String id = str(j, "id", "");
        if (store.removeKit(id)) {
            save();
            engine.invalidate();
            audit(p, "sters " + id);
        }
        send(p, "adm.state", adminState(p));
    }

    private void adminToggle(Player p, JsonObject j) {
        if (!admin(p)) return;
        KitDef d = store.kit(str(j, "id", ""));
        if (d != null) {
            d.enabled = bool(j, "enabled", true);
            save();
            audit(p, (d.enabled ? "activat " : "dezactivat ") + d.id);
        }
        send(p, "adm.state", adminState(p));
    }

    private void adminReset(Player p, JsonObject j) {
        if (!admin(p)) return;
        UUID u = resolve(str(j, "player", ""));
        String kit = str(j, "kit", "");
        String reason = str(j, "reason", "").trim();
        if (u == null) {
            err(p, "Jucător necunoscut (folosește numele exact sau UUID-ul).");
            return;
        }
        if (store.kit(kit) == null) {
            err(p, "Kit necunoscut.");
            return;
        }
        if (reason.length() < 3) {
            err(p, "Motivul e obligatoriu.");
            return;
        }
        OfflinePlayer op = Bukkit.getOfflinePlayer(u);
        boolean had = engine.adminReset(u, op.getName() == null ? u.toString() : op.getName(), kit, p.getName(), reason);
        audit(p, "reset cooldown " + kit + " pentru " + u + ": " + reason);
        JsonObject r = new JsonObject();
        r.addProperty("ok", true);
        r.addProperty("msg", had ? "Cooldown resetat." : "Nu era niciun cooldown activ pentru acest jucător.");
        send(p, "adm.result", r);
        send(p, "adm.history", historyJson(kit, u.toString(), 0));
    }

    private void adminHistory(Player p, JsonObject j) {
        if (!admin(p)) return;
        String who = str(j, "player", "");
        UUID u = who.isEmpty() ? null : resolve(who);
        send(p, "adm.history", historyJson(str(j, "kit", ""), u == null ? "" : u.toString(), integer(j, "offset", 0)));
    }

    private JsonObject historyJson(String kit, String uuid, int offset) {
        JsonObject o = new JsonObject();
        JsonArray a = new JsonArray();
        for (JsonObject e : store.history(kit, uuid, Math.max(0, offset), 60)) a.add(e);
        o.add("rows", a);
        o.addProperty("kit", kit);
        return o;
    }

    private void adminClaims(Player p, JsonObject j) {
        if (!admin(p)) return;
        send(p, "adm.history", historyJson(str(j, "kit", ""), "", 0));
    }

    private void adminSearch(Player p, JsonObject j) {
        if (!admin(p)) return;
        if ("FCITEM".equalsIgnoreCase(str(j, "type", "ITEM"))) {
            JsonObject o = new JsonObject();
            o.addProperty("type", "FCITEM");
            JsonArray rows = new JsonArray();
            ro.solarstudios.flowcity.bridge.items.FlowCityItemActions fx = fx();
            String q = str(j, "q", "").toLowerCase(Locale.ROOT).trim();
            if (fx != null) {
                for (String id : fx.ids()) {
                    if (fcMissing(id) != null) continue;
                    String name = fcName(fx, id);
                    if (!q.isEmpty() && !id.contains(q) && !name.toLowerCase(Locale.ROOT).contains(q)) continue;
                    JsonObject r = new JsonObject();
                    r.addProperty("id", id);
                    r.addProperty("name", name);
                    rows.add(r);
                }
            }
            o.add("rows", rows);
            send(p, "adm.search", o);
            return;
        }
        JsonObject spec = new JsonObject();
        spec.addProperty("q", str(j, "q", ""));
        spec.addProperty("type", str(j, "type", "ITEM"));
        JsonObject r = ModLink.callRoot("kit", "search", spec);
        JsonObject o = new JsonObject();
        o.addProperty("type", str(j, "type", "ITEM"));
        o.add("rows", ModLink.ok(r) && r.has("rows") ? r.getAsJsonArray("rows") : new JsonArray());
        send(p, "adm.search", o);
    }

    private UUID resolve(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return UUID.fromString(s.trim());
        } catch (IllegalArgumentException e) {
            Player on = Bukkit.getPlayerExact(s.trim());
            if (on != null) return on.getUniqueId();
            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) if (op.getName() != null && op.getName().equalsIgnoreCase(s.trim())) return op.getUniqueId();
            return null;
        }
    }

    private void err(Player p, String msg) {
        JsonObject r = new JsonObject();
        r.addProperty("ok", false);
        r.addProperty("msg", msg);
        send(p, "adm.result", r);
    }

    private void audit(Player p, String what) {
        plugin.getLogger().info("[Kituri] " + p.getName() + " " + what);
    }

    /** Pentru teste/integrari: motorul. */
    public KitEngine engine() {
        return engine;
    }

    // ------------------------------------------------------------------ utilitare

    static Set<String> tokens() {
        Set<String> s = new LinkedHashSet<>();
        s.add("@backpack.small");
        s.add("@backpack.medium");
        s.add("@backpack.large");
        return s;
    }
}
