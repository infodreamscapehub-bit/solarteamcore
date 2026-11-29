package ro.solarstudios.flowcity.bridge.stores;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitTask;
import ro.solarstudios.flowcity.bridge.battlepass.BattlepassModule;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.pay.PayModule;
import ro.solarstudios.flowcity.bridge.permits.PermitsModule;

/**
 * Magazine premium: catalog pe categorii, cos, stoc PE SERVER (rezervat atomic, confirmat dupa plata), preturi de achizitie/vanzare cu istoric,
 * proprietari, manageri, angajati cu salariu, casa si facturi. Plata trece prin PayModule (economia existenta). Documentele cerute
 * ("requires") se verifica pe server, la deschidere si la plata, prin PermitsModule (care tine cont de valabilitatea din Servicii Primarie).
 *
 * Canal "store": server -> client: open, receipt, result, adm; client -> server: checkout, restock, price, payout, adm.get, adm.store, adm.op.
 */
public final class StoresModule extends JsonModule implements Listener {
    public static StoresModule instance;

    static final class Prod {
        String id;
        String name;
        String item;
        String desc = "";
        String slot = "";
        String color = "";
        String cat = "";
        int amount = 1;
        int min;
        double price;
        double buy;
        int stock0 = 50;
        boolean custom;
        List<String> tags = new ArrayList<>();
        List<String> requires = new ArrayList<>();
        List<String> commands = new ArrayList<>();
    }

    static final class Point {
        String world;
        int x;
        int y;
        int z;
    }

    static final class Store {
        String id;
        String type = "market";
        String title;
        String tagline = "";
        List<String> requires = new ArrayList<>();
        final List<String> catNames = new ArrayList<>();
        final Map<String, Prod> prods = new LinkedHashMap<>();
        final List<Point> points = new ArrayList<>();
        final StockBook stock = new StockBook();
        StoreBooks books;
        final Map<String, Boolean> enabled = new HashMap<>();
    }

    private static final class Session {
        final String store;
        final Location loc;
        final long at = System.currentTimeMillis();

        Session(String store, Location loc) {
            this.store = store;
            this.loc = loc;
        }
    }

    private static final class Hold {
        final StockBook.Reservation res;
        final StockBook book;
        final long until;

        Hold(StockBook book, StockBook.Reservation res, long until) {
            this.book = book;
            this.res = res;
            this.until = until;
        }
    }

    private static final Pattern ITEM_ID = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");
    private static final Pattern PID = Pattern.compile("^[a-z0-9_]{1,32}$");

    private final Map<String, Store> stores = new LinkedHashMap<>();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final List<Hold> holds = new ArrayList<>();
    private final List<String[]> audit = new ArrayList<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private YamlConfiguration cfg;
    private YamlConfiguration data;
    private File dataFile;
    private boolean saveScheduled;
    private double radius = 10;
    private int maxLine = 64;
    private long holdMs = 120_000;

    @Override
    public String id() {
        return "store";
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        instance = this;
        dataFile = new File(plugin.getDataFolder(), "stores-data.yml");
        loadAll();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        on("checkout", this::checkout);
        on("restock", this::restock);
        on("price", this::setPrice);
        on("payout", this::payout);
        on("adm.get", (p, j) -> sendAdmin(p, ""));
        on("adm.store", (p, j) -> sendAdmin(p, str(j, "id", "")));
        on("adm.op", this::admOp);
        Commands.permission("flowcity.stores.admin", "Administreaza magazinele", org.bukkit.permissions.PermissionDefault.OP);
        Commands.register(plugin, "magazin", null, (s, c, l, a) -> {
            if (a.length >= 1 && "reload".equalsIgnoreCase(a[0])) {
                if (s instanceof Player && !isAdmin((Player) s)) {
                    s.sendMessage("§cNu ai permisiunea.");
                    return true;
                }
                saveNow();
                loadAll();
                s.sendMessage("§aMagazine reincarcate: " + stores.keySet());
                return true;
            }
            if (a.length >= 3 && "open".equalsIgnoreCase(a[0])) {
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) {
                    s.sendMessage("§cJucator offline.");
                    return true;
                }
                open(t, a[2].toLowerCase(Locale.ROOT), t.getLocation());
                return true;
            }
            s.sendMessage("§7Folosire: /magazin open <jucator> <id> | /magazin reload   Magazine: " + stores.keySet());
            return true;
        }, null, "store");
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::sweepHolds, 400L, 400L));
        long pm = Math.max(1, cfg.getInt("settings.payroll-minutes", 60)) * 1200L;
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::runPayroll, pm, pm));
    }

    @Override
    public void disable() {
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        for (Hold h : holds) h.book.release(h.res);
        holds.clear();
        saveNow();
        sessions.clear();
        instance = null;
    }

    @Override
    public void onQuit(Player p) {
        sessions.remove(p.getUniqueId());
    }

    public boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.stores.admin");
    }

    // ------------------------------------------------------------------ incarcare

    private void loadAll() {
        cfg = ModConfig.load(plugin, "stores");
        data = YamlConfiguration.loadConfiguration(dataFile);
        radius = Math.max(3, cfg.getDouble("settings.radius", 10));
        maxLine = Math.max(1, Math.min(999, cfg.getInt("settings.max-per-line", 64)));
        holdMs = Math.max(20, cfg.getInt("settings.hold-seconds", 120)) * 1000L;
        stores.clear();
        ConfigurationSection ss = cfg.getConfigurationSection("stores");
        if (ss != null) {
            for (String sid : ss.getKeys(false)) {
                ConfigurationSection s = ss.getConfigurationSection(sid);
                if (s == null) continue;
                Store st = new Store();
                st.id = sid.toLowerCase(Locale.ROOT);
                st.type = s.getString("type", "market").toLowerCase(Locale.ROOT);
                st.title = s.getString("title", sid);
                st.tagline = s.getString("tagline", "");
                for (String r : s.getStringList("requires")) st.requires.add(PermitsModule.norm(r));
                for (Map<?, ?> pt : s.getMapList("points")) {
                    Point p = new Point();
                    p.world = String.valueOf(pt.get("world"));
                    p.x = intOf(pt.get("x"));
                    p.y = intOf(pt.get("y"));
                    p.z = intOf(pt.get("z"));
                    st.points.add(p);
                }
                for (Map<?, ?> cm : s.getMapList("categories")) {
                    String cn = String.valueOf(cm.get("name"));
                    st.catNames.add(cn);
                    Object list = cm.get("products");
                    if (!(list instanceof List)) continue;
                    for (Object o : (List<?>) list) {
                        if (!(o instanceof Map)) continue;
                        Prod pr = readProd((Map<?, ?>) o, cn);
                        if (pr != null) st.prods.put(pr.id, pr);
                    }
                }
                st.books = new StoreBooks(st.id);
                overlay(st);
                stores.put(st.id, st);
            }
        }
        audit.clear();
        for (Map<?, ?> m : data.getMapList("audit")) {
            audit.add(new String[] {String.valueOf(m.get("at")), String.valueOf(m.get("by")), String.valueOf(m.get("store")), String.valueOf(m.get("note"))});
        }
    }

    private static int intOf(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }

    private static double dblOf(Object o, double def) {
        return o instanceof Number ? ((Number) o).doubleValue() : def;
    }

    private static List<String> listOf(Object o) {
        List<String> r = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<?>) o) r.add(String.valueOf(x));
        return r;
    }

    private Prod readProd(Map<?, ?> m, String cat) {
        Prod p = new Prod();
        p.id = String.valueOf(m.get("id")).toLowerCase(Locale.ROOT);
        if (!PID.matcher(p.id).matches()) return null;
        p.name = String.valueOf(m.get("name"));
        p.item = String.valueOf(m.get("item")).toLowerCase(Locale.ROOT);
        p.cat = cat;
        p.amount = Math.max(1, intOf(m.get("amount") == null ? 1 : m.get("amount")));
        p.price = Math.max(0.01, dblOf(m.get("price"), 1));
        p.buy = Math.max(0, dblOf(m.get("buy"), p.price * 0.5));
        p.stock0 = m.get("stock") == null ? 50 : intOf(m.get("stock"));
        p.min = Math.max(0, intOf(m.get("min")));
        if (m.get("desc") != null) p.desc = String.valueOf(m.get("desc"));
        if (m.get("slot") != null) p.slot = String.valueOf(m.get("slot"));
        if (m.get("color") != null) p.color = String.valueOf(m.get("color"));
        p.tags = listOf(m.get("tags"));
        for (String r : listOf(m.get("requires"))) p.requires.add(PermitsModule.norm(r));
        p.commands = listOf(m.get("commands"));
        return p;
    }

    /** Aplica peste definitii starea salvata (stoc, preturi, casa, personal, produse adaugate din FAdmin). */
    private void overlay(Store st) {
        String b = "stores." + st.id;
        ConfigurationSection cs = data.getConfigurationSection(b + ".custom");
        if (cs != null) {
            for (String pid : cs.getKeys(false)) {
                ConfigurationSection c = cs.getConfigurationSection(pid);
                if (c == null) continue;
                Prod p = new Prod();
                p.id = pid;
                p.name = c.getString("name", pid);
                p.item = c.getString("item", "minecraft:stone");
                p.cat = c.getString("cat", st.catNames.isEmpty() ? "General" : st.catNames.get(0));
                p.amount = Math.max(1, c.getInt("amount", 1));
                p.price = c.getDouble("price", 1);
                p.buy = c.getDouble("buy", 0);
                p.stock0 = c.getInt("stock", 0);
                p.min = c.getInt("min", 0);
                p.custom = true;
                if (!st.catNames.contains(p.cat)) st.catNames.add(p.cat);
                st.prods.put(pid, p);
            }
        }
        for (Prod p : st.prods.values()) {
            String k = b + ".stock." + p.id;
            int qty = data.contains(k + ".qty") ? data.getInt(k + ".qty") : p.stock0;
            double sell = data.contains(k + ".sell") ? data.getDouble(k + ".sell") : p.price;
            double buy = data.contains(k + ".buy") ? data.getDouble(k + ".buy") : p.buy;
            int min = data.contains(k + ".min") ? data.getInt(k + ".min") : p.min;
            st.stock.define(p.id, qty, buy, sell, min);
            st.enabled.put(p.id, !data.contains(k + ".enabled") || data.getBoolean(k + ".enabled"));
        }
        UUID owner = null;
        try {
            String o = data.getString(b + ".owner", "");
            if (!o.isEmpty()) owner = UUID.fromString(o);
        } catch (IllegalArgumentException ignored) {
            owner = null;
        }
        List<StoreBooks.Staff> staff = new ArrayList<>();
        for (Map<?, ?> m : data.getMapList(b + ".staff")) {
            try {
                staff.add(StoreBooks.newStaff(UUID.fromString(String.valueOf(m.get("id"))), String.valueOf(m.get("name")),
                    StoreBooks.Role.valueOf(String.valueOf(m.get("role"))), dblOf(m.get("salary"), 0), dblOf(m.get("owed"), 0)));
            } catch (IllegalArgumentException ignored) {
                // inregistrare invalida
            }
        }
        List<StoreBooks.Invoice> inv = new ArrayList<>();
        for (Map<?, ?> m : data.getMapList(b + ".invoices")) {
            inv.add(StoreBooks.newInvoice(String.valueOf(m.get("no")), (long) dblOf(m.get("at"), 0), String.valueOf(m.get("buyer")), dblOf(m.get("total"), 0), String.valueOf(m.get("summary"))));
        }
        List<StoreBooks.Tx> txs = new ArrayList<>();
        for (Map<?, ?> m : data.getMapList(b + ".txs")) {
            txs.add(StoreBooks.newTx((long) dblOf(m.get("at"), 0), String.valueOf(m.get("kind")), dblOf(m.get("amount"), 0), String.valueOf(m.get("note"))));
        }
        st.books.restore(owner, data.getString(b + ".ownerName", ""), data.getDouble(b + ".till"), data.getDouble(b + ".sales"), data.getInt(b + ".seq"), staff, inv, txs);
    }

    private void scheduleSave() {
        if (saveScheduled) return;
        saveScheduled = true;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            saveScheduled = false;
            saveNow();
        }, 60L);
    }

    private void saveNow() {
        if (data == null) return;
        YamlConfiguration out = new YamlConfiguration();
        for (Store st : stores.values()) {
            String b = "stores." + st.id;
            for (Prod p : st.prods.values()) {
                StockBook.Entry e = st.stock.entry(p.id);
                if (e == null) continue;
                String k = b + ".stock." + p.id;
                out.set(k + ".qty", e.qty);
                out.set(k + ".sell", e.sellPrice);
                out.set(k + ".buy", e.buyPrice);
                out.set(k + ".min", e.minStock);
                out.set(k + ".enabled", !Boolean.FALSE.equals(st.enabled.get(p.id)));
                if (p.custom) {
                    String c = b + ".custom." + p.id;
                    out.set(c + ".name", p.name);
                    out.set(c + ".item", p.item);
                    out.set(c + ".cat", p.cat);
                    out.set(c + ".amount", p.amount);
                    out.set(c + ".price", e.sellPrice);
                    out.set(c + ".buy", e.buyPrice);
                    out.set(c + ".stock", e.qty);
                    out.set(c + ".min", e.minStock);
                }
            }
            StoreBooks bk = st.books;
            out.set(b + ".owner", bk.owner() == null ? "" : bk.owner().toString());
            out.set(b + ".ownerName", bk.ownerName());
            out.set(b + ".till", bk.till());
            out.set(b + ".sales", bk.totalSales());
            out.set(b + ".seq", bk.seq());
            List<Map<String, Object>> sl = new ArrayList<>();
            for (StoreBooks.Staff s : bk.staff()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", s.id.toString());
                m.put("name", s.name);
                m.put("role", s.role.name());
                m.put("salary", s.salary);
                m.put("owed", s.owed);
                sl.add(m);
            }
            out.set(b + ".staff", sl);
            List<Map<String, Object>> il = new ArrayList<>();
            List<StoreBooks.Invoice> invs = bk.invoices();
            for (int i = Math.max(0, invs.size() - 200); i < invs.size(); i++) {
                StoreBooks.Invoice v = invs.get(i);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("no", v.no);
                m.put("at", v.at);
                m.put("buyer", v.buyer);
                m.put("total", v.total);
                m.put("summary", v.summary);
                il.add(m);
            }
            out.set(b + ".invoices", il);
            List<Map<String, Object>> tl = new ArrayList<>();
            List<StoreBooks.Tx> txs = bk.txs();
            for (int i = Math.max(0, txs.size() - 300); i < txs.size(); i++) {
                StoreBooks.Tx v = txs.get(i);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("at", v.at);
                m.put("kind", v.kind);
                m.put("amount", v.amount);
                m.put("note", v.note);
                tl.add(m);
            }
            out.set(b + ".txs", tl);
        }
        List<Map<String, Object>> al = new ArrayList<>();
        for (String[] a : audit) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("at", a[0]);
            m.put("by", a[1]);
            m.put("store", a[2]);
            m.put("note", a[3]);
            al.add(m);
        }
        out.set("audit", al);
        data = out;
        try {
            plugin.getDataFolder().mkdirs();
            out.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Nu pot salva stores-data.yml: " + e);
        }
    }

    private void log(String by, String store, String note) {
        audit.add(new String[] {String.valueOf(System.currentTimeMillis()), by, store, note});
        if (audit.size() > 300) audit.subList(0, audit.size() - 300).clear();
        scheduleSave();
    }

    // ------------------------------------------------------------------ punct fizic

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Location l = e.getClickedBlock().getLocation();
        for (Store st : stores.values()) {
            for (Point p : st.points) {
                if (l.getWorld() != null && l.getWorld().getName().equals(p.world) && l.getBlockX() == p.x && l.getBlockY() == p.y && l.getBlockZ() == p.z) {
                    e.setCancelled(true);
                    open(e.getPlayer(), st.id, e.getPlayer().getLocation());
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ catalog

    private String blocked(Player p, Store st, Prod pr) {
        PermitsModule pm = PermitsModule.instance;
        List<String> need = new ArrayList<>(st.requires);
        for (String r : pr.requires) if (!need.contains(r)) need.add(r);
        for (String r : need) {
            if (pm == null || !pm.has(p, r)) {
                return "Ai nevoie de documentul \"" + (pm == null ? r : pm.nameOf(r)) + "\" valabil. Il obții de la Servicii Primărie.";
            }
        }
        return null;
    }

    private String permitName(String id) {
        PermitsModule pm = PermitsModule.instance;
        return pm == null ? id : pm.nameOf(id);
    }

    private StoreBooks.Role roleOf(Player p, Store st) {
        return st.books.roleOf(p.getUniqueId());
    }

    private boolean canManage(Player p, Store st) {
        return isAdmin(p) || st.books.canManage(p.getUniqueId());
    }

    private void open(Player p, String id, Location at) {
        Store st = stores.get(id);
        if (st == null) {
            p.sendMessage("§cMagazin necunoscut: " + id);
            return;
        }
        if (!plugin.channel().hasMod(p)) {
            p.sendMessage("§cMagazinul necesita modul FlowCity pe client.");
            return;
        }
        sessions.put(p.getUniqueId(), new Session(st.id, at.clone()));
        sendCatalog(p, st);
    }

    private JsonObject prodJson(Player p, Store st, Prod pr) {
        StockBook.Entry e = st.stock.entry(pr.id);
        JsonObject o = new JsonObject();
        o.addProperty("id", pr.id);
        o.addProperty("cat", pr.cat);
        o.addProperty("name", pr.name);
        o.addProperty("item", pr.item);
        o.addProperty("desc", pr.desc);
        o.addProperty("amount", pr.amount);
        o.addProperty("price", e == null ? pr.price : e.sellPrice);
        o.addProperty("stock", e == null ? 0 : e.unlimited() ? -1 : e.available());
        o.addProperty("slot", pr.slot);
        o.addProperty("color", pr.color);
        boolean on = !Boolean.FALSE.equals(st.enabled.get(pr.id));
        o.addProperty("enabled", on);
        JsonArray tags = new JsonArray();
        for (String t : pr.tags) tags.add(t);
        o.add("tags", tags);
        String why = blocked(p, st, pr);
        o.addProperty("locked", why != null);
        if (why != null) o.addProperty("lockReason", why);
        if (canManage(p, st) && e != null) {
            o.addProperty("buy", e.buyPrice);
            o.addProperty("min", e.minStock);
            o.addProperty("qty", e.qty);
        }
        return o;
    }

    private void sendCatalog(Player p, Store st) {
        JsonObject o = new JsonObject();
        JsonObject s = new JsonObject();
        s.addProperty("id", st.id);
        s.addProperty("type", st.type);
        s.addProperty("title", st.title);
        s.addProperty("tagline", st.tagline);
        s.addProperty("owner", st.books.ownerName());
        StoreBooks.Role r = roleOf(p, st);
        s.addProperty("role", r == null ? "" : r.name());
        s.addProperty("canManage", canManage(p, st));
        s.addProperty("isOwner", r == StoreBooks.Role.OWNER || isAdmin(p));
        if (canManage(p, st)) s.addProperty("till", st.books.till());
        JsonArray req = new JsonArray();
        for (String x : st.requires) req.add(permitName(x));
        s.add("requires", req);
        JsonArray cats = new JsonArray();
        for (String c : st.catNames) cats.add(c);
        s.add("cats", cats);
        o.add("store", s);
        JsonArray ps = new JsonArray();
        for (Prod pr : st.prods.values()) {
            if (Boolean.FALSE.equals(st.enabled.get(pr.id)) && !canManage(p, st)) continue;
            ps.add(prodJson(p, st, pr));
        }
        o.add("products", ps);
        o.addProperty("cash", plugin.money().balance(p.getUniqueId()));
        o.addProperty("bank", plugin.bank().balance(p.getUniqueId()));
        send(p, "open", o);
    }

    private void result(Player p, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "result", o);
    }

    private Store sessionStore(Player p) {
        Session se = sessions.get(p.getUniqueId());
        if (se == null || System.currentTimeMillis() - se.at > 30 * 60_000L || se.loc.getWorld() == null || !se.loc.getWorld().equals(p.getWorld())
            || se.loc.distanceSquared(p.getLocation()) > radius * radius) {
            return null;
        }
        return stores.get(se.store);
    }

    // ------------------------------------------------------------------ cumparare (cos)

    private void checkout(Player p, JsonObject j) {
        Store st = sessionStore(p);
        if (st == null) {
            result(p, false, "Du-te la casa magazinului și deschide-l din nou.");
            return;
        }
        com.google.gson.JsonElement le = j.get("lines");
        if (le == null || !le.isJsonArray() || le.getAsJsonArray().size() == 0 || le.getAsJsonArray().size() > 40) {
            result(p, false, "Coșul e gol.");
            return;
        }
        final Map<String, Integer> want = new LinkedHashMap<>();
        for (com.google.gson.JsonElement e : le.getAsJsonArray()) {
            if (!e.isJsonObject()) continue;
            String id = str(e.getAsJsonObject(), "id", "");
            int q = integer(e.getAsJsonObject(), "qty", 0);
            Prod pr = st.prods.get(id);
            if (pr == null || Boolean.FALSE.equals(st.enabled.get(id)) || q < 1) continue;
            Integer old = want.get(id);
            want.put(id, Math.min(maxLine, (old == null ? 0 : old) + Math.min(q, maxLine)));
        }
        if (want.isEmpty()) {
            result(p, false, "Coșul nu conține produse valide.");
            return;
        }
        for (String id : want.keySet()) {
            String why = blocked(p, st, st.prods.get(id));
            if (why != null) {
                result(p, false, why);
                return;
            }
        }
        for (Map.Entry<String, Integer> w : want.entrySet()) {
            int av = st.stock.available(w.getKey());
            if (av < w.getValue()) {
                result(p, false, "Stoc insuficient pentru " + st.prods.get(w.getKey()).name + " (disponibil: " + av + ").");
                sendCatalog(p, st);
                return;
            }
        }
        final StockBook.Reservation res = st.stock.reserve(want);
        if (res == null) {
            result(p, false, "Stocul s-a modificat. Reîncearcă.");
            sendCatalog(p, st);
            return;
        }
        double total = 0;
        int count = 0;
        StringBuilder sum = new StringBuilder();
        for (Map.Entry<String, Integer> w : want.entrySet()) {
            Prod pr = st.prods.get(w.getKey());
            total += st.stock.entry(pr.id).sellPrice * w.getValue();
            count += w.getValue();
            if (sum.length() < 120) sum.append(sum.length() > 0 ? ", " : "").append(w.getValue()).append("x ").append(pr.name);
        }
        final double totalR = Math.round(total * 100.0) / 100.0;
        final int countF = count;
        final String summary = sum.toString();
        final Hold hold = new Hold(st.stock, res, System.currentTimeMillis() + holdMs);
        holds.add(hold);
        PayModule pay = PayModule.instance;
        if (pay == null) {
            st.stock.release(res);
            result(p, false, "Plata indisponibilă.");
            return;
        }
        final Store fst = st;
        pay.request(p, st.title + ": " + count + " produse", totalR, () -> fulfil(p, fst, want, res, totalR, countF, summary), msg -> {
            fst.stock.release(res);
            result(p, false, msg);
            if (p.isOnline()) sendCatalog(p, fst);
        });
    }

    private boolean fulfil(Player p, Store st, Map<String, Integer> want, StockBook.Reservation res, double total, int count, String summary) {
        for (String id : want.keySet()) {
            String again = blocked(p, st, st.prods.get(id));
            if (again != null) {
                st.stock.release(res);
                result(p, false, again);
                return false; // banii se returneaza
            }
            Prod pr = st.prods.get(id);
            if (pr.commands.isEmpty() && pr.item.contains(":") && !pr.item.startsWith("minecraft:")
                && Material.matchMaterial(pr.item.replace(':', '_').toUpperCase(Locale.ROOT)) == null) {
                st.stock.release(res);
                result(p, false, "Produsul nu e disponibil pe server (" + pr.item + ").");
                return false;
            }
        }
        long now = System.currentTimeMillis();
        if (!st.stock.commit(res, now, p.getName())) { // rezervarea a expirat intre timp: nu livram, banii se intorc
            result(p, false, "Rezervarea a expirat. Reîncearcă.");
            return false;
        }
        JsonArray lines = new JsonArray();
        for (Map.Entry<String, Integer> w : want.entrySet()) {
            Prod pr = st.prods.get(w.getKey());
            int q = w.getValue();
            if (pr.commands.isEmpty()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "give " + p.getName() + " " + pr.item + " " + (pr.amount * q));
            } else {
                for (int n = 0; n < q; n++) {
                    for (String c : pr.commands) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", p.getName()).replace("%amount%", String.valueOf(pr.amount)));
                    }
                }
            }
            JsonObject l = new JsonObject();
            double unit = st.stock.entry(pr.id).sellPrice;
            l.addProperty("name", pr.name);
            l.addProperty("qty", q);
            l.addProperty("unit", unit);
            l.addProperty("total", Math.round(unit * q * 100.0) / 100.0);
            lines.add(l);
        }
        StoreBooks.Invoice inv = st.books.sale(now, p.getName(), total, summary);
        JsonObject r = new JsonObject();
        r.addProperty("no", inv == null ? "-" : inv.no);
        r.addProperty("store", st.title);
        r.addProperty("buyer", p.getName());
        r.addProperty("at", now);
        r.addProperty("total", total);
        r.add("lines", lines);
        send(p, "receipt", r);
        BattlepassModule.bought(p, count);
        scheduleSave();
        sendCatalog(p, st);
        return true;
    }

    private void sweepHolds() {
        long now = System.currentTimeMillis();
        for (Iterator<Hold> it = holds.iterator(); it.hasNext();) {
            Hold h = it.next();
            if (now >= h.until) {
                h.book.release(h.res); // fara efect daca rezervarea a fost deja confirmata/eliberata
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ management (proprietar / manager)

    private void restock(Player p, JsonObject j) {
        Store st = sessionStore(p);
        if (st == null || !canManage(p, st)) return;
        String id = str(j, "product", "");
        int qty = integer(j, "qty", 0);
        Prod pr = st.prods.get(id);
        StockBook.Entry e = st.stock.entry(id);
        if (pr == null || e == null || qty < 1 || qty > 5000 || e.unlimited()) {
            result(p, false, "Reaprovizionare invalidă.");
            return;
        }
        double unit = e.buyPrice;
        double cost = Math.round(unit * qty * 100.0) / 100.0;
        long now = System.currentTimeMillis();
        if (!st.books.spend(now, cost, "RESTOCK", qty + "x " + pr.name + " (" + p.getName() + ")")) {
            result(p, false, "Nu sunt destui bani în casă (" + cost + " lei necesari).");
            return;
        }
        st.stock.restock(id, qty, unit, now, p.getName());
        result(p, true, "Stoc adăugat: " + qty + " x " + pr.name + " (cost " + cost + " lei din casă).");
        scheduleSave();
        sendCatalog(p, st);
    }

    private void setPrice(Player p, JsonObject j) {
        Store st = sessionStore(p);
        if (st == null || !canManage(p, st)) return;
        String id = str(j, "product", "");
        double price = num(j, "price", 0);
        if (!st.prods.containsKey(id) || !st.stock.setSellPrice(id, price, System.currentTimeMillis(), p.getName())) {
            result(p, false, "Preț invalid.");
            return;
        }
        result(p, true, "Preț actualizat.");
        scheduleSave();
        sendCatalog(p, st);
    }

    private void payout(Player p, JsonObject j) {
        Store st = sessionStore(p);
        if (st == null) return;
        StoreBooks.Role r = roleOf(p, st);
        if (r != StoreBooks.Role.OWNER && !isAdmin(p)) {
            result(p, false, "Doar proprietarul retrage încasările.");
            return;
        }
        double amount = Math.round(num(j, "amount", 0) * 100.0) / 100.0;
        if (amount <= 0 || !st.books.withdraw(System.currentTimeMillis(), amount, p.getName())) {
            result(p, false, "Sumă invalidă sau insuficientă în casă.");
            return;
        }
        plugin.money().deposit(p.getUniqueId(), amount);
        result(p, true, "Ai retras " + amount + " lei din casă.");
        log(p.getName(), st.id, "payout " + amount);
        sendCatalog(p, st);
    }

    private void runPayroll() {
        long now = System.currentTimeMillis();
        for (Store st : stores.values()) {
            Map<UUID, Double> paid = st.books.payroll(now);
            for (Map.Entry<UUID, Double> e : paid.entrySet()) {
                plugin.money().deposit(e.getKey(), e.getValue());
                NotifyApi.send(e.getKey(), NotifyCategory.PAYDAY, NotifyCategory.Prio.NORMAL, "Salariu " + st.title, "Ai primit " + e.getValue() + " lei.");
            }
            if (!paid.isEmpty()) scheduleSave();
        }
    }

    // ------------------------------------------------------------------ FAdmin

    private void sendAdmin(Player p, String sel) {
        if (!isAdmin(p)) return;
        JsonObject o = new JsonObject();
        JsonArray ss = new JsonArray();
        for (Store st : stores.values()) {
            JsonObject s = new JsonObject();
            s.addProperty("id", st.id);
            s.addProperty("type", st.type);
            s.addProperty("title", st.title);
            s.addProperty("owner", st.books.ownerName());
            s.addProperty("till", st.books.till());
            s.addProperty("sales", st.books.totalSales());
            s.addProperty("staff", st.books.staff().size());
            s.addProperty("low", st.stock.low().size());
            ss.add(s);
        }
        o.add("stores", ss);
        Store st = stores.get(sel);
        if (st != null) {
            JsonObject d = new JsonObject();
            d.addProperty("id", st.id);
            d.addProperty("title", st.title);
            d.addProperty("owner", st.books.ownerName());
            d.addProperty("till", st.books.till());
            JsonArray ps = new JsonArray();
            for (Prod pr : st.prods.values()) {
                StockBook.Entry e = st.stock.entry(pr.id);
                JsonObject x = new JsonObject();
                x.addProperty("id", pr.id);
                x.addProperty("name", pr.name);
                x.addProperty("cat", pr.cat);
                x.addProperty("sell", e.sellPrice);
                x.addProperty("buy", e.buyPrice);
                x.addProperty("qty", e.qty);
                x.addProperty("min", e.minStock);
                x.addProperty("enabled", !Boolean.FALSE.equals(st.enabled.get(pr.id)));
                ps.add(x);
            }
            d.add("products", ps);
            JsonArray sf = new JsonArray();
            for (StoreBooks.Staff s : st.books.staff()) {
                JsonObject x = new JsonObject();
                x.addProperty("name", s.name);
                x.addProperty("role", s.role.name());
                x.addProperty("salary", s.salary);
                x.addProperty("owed", s.owed);
                sf.add(x);
            }
            d.add("staff", sf);
            JsonArray tx = new JsonArray();
            List<StoreBooks.Tx> txs = st.books.txs();
            for (int i = txs.size() - 1; i >= 0 && tx.size() < 60; i--) {
                StoreBooks.Tx t = txs.get(i);
                JsonObject x = new JsonObject();
                x.addProperty("at", t.at);
                x.addProperty("kind", t.kind);
                x.addProperty("amount", t.amount);
                x.addProperty("note", t.note);
                tx.add(x);
            }
            d.add("txs", tx);
            JsonArray mv = new JsonArray();
            List<StockBook.Move> moves = st.stock.history();
            for (int i = moves.size() - 1; i >= 0 && mv.size() < 60; i--) {
                StockBook.Move m = moves.get(i);
                JsonObject x = new JsonObject();
                x.addProperty("at", m.at);
                x.addProperty("kind", m.kind);
                x.addProperty("product", m.product);
                x.addProperty("delta", m.delta);
                x.addProperty("unit", m.unit);
                x.addProperty("by", m.by);
                mv.add(x);
            }
            d.add("moves", mv);
            o.add("detail", d);
        }
        JsonArray al = new JsonArray();
        for (int i = audit.size() - 1; i >= 0 && al.size() < 60; i--) {
            String[] a = audit.get(i);
            JsonObject x = new JsonObject();
            x.addProperty("at", Long.parseLong(a[0]));
            x.addProperty("by", a[1]);
            x.addProperty("store", a[2]);
            x.addProperty("note", a[3]);
            al.add(x);
        }
        o.add("audit", al);
        send(p, "adm", o);
    }

    private OfflinePlayer findPlayer(String name) {
        Player on = Bukkit.getPlayerExact(name);
        if (on != null) return on;
        OfflinePlayer off = Bukkit.getOfflinePlayer(name);
        return off != null && off.hasPlayedBefore() ? off : null;
    }

    private void admOp(Player p, JsonObject j) {
        if (!isAdmin(p)) return;
        Store st = stores.get(str(j, "store", ""));
        String op = str(j, "op", "");
        if (st == null) return;
        long now = System.currentTimeMillis();
        String err = null;
        switch (op) {
            case "product": {
                String id = str(j, "id", "");
                StockBook.Entry e = st.stock.entry(id);
                if (e == null) {
                    err = "Produs necunoscut.";
                    break;
                }
                if (j.has("price") && !st.stock.setSellPrice(id, num(j, "price", 0), now, p.getName())) err = "Preț invalid.";
                if (err == null && j.has("stock") && !st.stock.setQty(id, integer(j, "stock", 0), now, p.getName())) err = "Stoc invalid (sub cantitatea rezervată?).";
                if (err == null && j.has("min")) st.stock.define(id, e.qty, e.buyPrice, e.sellPrice, Math.max(0, integer(j, "min", 0)));
                if (err == null && j.has("buy")) st.stock.define(id, e.qty, Math.max(0, num(j, "buy", e.buyPrice)), e.sellPrice, e.minStock);
                if (err == null && j.has("enabled")) st.enabled.put(id, bool(j, "enabled", true));
                if (err == null) log(p.getName(), st.id, "product " + id);
                break;
            }
            case "newproduct": {
                String name = clean(str(j, "name", ""), 40);
                String item = str(j, "item", "").trim().toLowerCase(Locale.ROOT);
                String cat = clean(str(j, "cat", ""), 30);
                double price = num(j, "price", 0);
                int stock = integer(j, "stock", 0);
                if (name.isEmpty() || !ITEM_ID.matcher(item).matches() || !(price > 0) || price > 10_000_000d || stock < -1 || stock > 1_000_000) {
                    err = "Date produs invalide (nume, id item, preț, stoc).";
                    break;
                }
                String pid = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
                if (pid.isEmpty()) pid = "produs";
                if (pid.length() > 24) pid = pid.substring(0, 24);
                String base = pid;
                for (int n = 2; st.prods.containsKey(pid); n++) pid = base + "_" + n;
                Prod pr = new Prod();
                pr.id = pid;
                pr.name = name;
                pr.item = item;
                pr.cat = cat.isEmpty() ? (st.catNames.isEmpty() ? "General" : st.catNames.get(0)) : cat;
                pr.price = price;
                pr.buy = Math.round(price * 50) / 100.0;
                pr.custom = true;
                if (!st.catNames.contains(pr.cat)) st.catNames.add(pr.cat);
                st.prods.put(pid, pr);
                st.stock.define(pid, stock, pr.buy, price, 0);
                st.enabled.put(pid, true);
                log(p.getName(), st.id, "newproduct " + pid);
                break;
            }
            case "restock": {
                String id = str(j, "id", "");
                int q = integer(j, "qty", 0);
                StockBook.Entry e = st.stock.entry(id);
                if (e == null || q < 1 || q > 100000 || e.unlimited()) {
                    err = "Reaprovizionare invalidă.";
                    break;
                }
                boolean fromTill = bool(j, "fromTill", false);
                if (fromTill && !st.books.spend(now, Math.round(e.buyPrice * q * 100.0) / 100.0, "RESTOCK", q + "x " + id + " (" + p.getName() + ")")) {
                    err = "Nu sunt destui bani în casă.";
                    break;
                }
                st.stock.restock(id, q, e.buyPrice, now, p.getName());
                log(p.getName(), st.id, "restock " + id + " +" + q + (fromTill ? " (din casă)" : " (gratuit)"));
                break;
            }
            case "owner": {
                String nm = str(j, "name", "").trim();
                if (nm.isEmpty()) {
                    st.books.setOwner(null, "");
                    log(p.getName(), st.id, "owner eliminat");
                    break;
                }
                OfflinePlayer t = findPlayer(nm);
                if (t == null) {
                    err = "Jucător necunoscut: " + nm;
                    break;
                }
                st.books.setOwner(t.getUniqueId(), t.getName());
                log(p.getName(), st.id, "owner " + t.getName());
                break;
            }
            case "hire": {
                OfflinePlayer t = findPlayer(str(j, "name", ""));
                StoreBooks.Role role;
                try {
                    role = StoreBooks.Role.valueOf(str(j, "role", "EMPLOYEE").toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    role = StoreBooks.Role.EMPLOYEE;
                }
                if (t == null || !st.books.hire(t.getUniqueId(), t.getName(), role, num(j, "salary", 0))) {
                    err = "Angajare invalidă (jucător necunoscut, rol sau salariu).";
                    break;
                }
                log(p.getName(), st.id, "hire " + t.getName() + " " + role);
                break;
            }
            case "fire": {
                OfflinePlayer t = findPlayer(str(j, "name", ""));
                if (t == null || !st.books.fire(t.getUniqueId())) {
                    err = "Nu pot concedia (nu e angajat sau e proprietar).";
                    break;
                }
                log(p.getName(), st.id, "fire " + t.getName());
                break;
            }
            case "payout": {
                double amount = Math.round(num(j, "amount", 0) * 100.0) / 100.0;
                UUID owner = st.books.owner();
                if (owner == null) {
                    err = "Magazinul nu are proprietar.";
                    break;
                }
                if (amount <= 0 || !st.books.withdraw(now, amount, p.getName() + " -> proprietar")) {
                    err = "Sumă invalidă sau insuficientă în casă.";
                    break;
                }
                plugin.money().deposit(owner, amount);
                log(p.getName(), st.id, "payout " + amount);
                break;
            }
            case "payroll": {
                Map<UUID, Double> paid = st.books.payroll(now);
                for (Map.Entry<UUID, Double> e : paid.entrySet()) plugin.money().deposit(e.getKey(), e.getValue());
                log(p.getName(), st.id, "payroll " + paid.size() + " plăți");
                break;
            }
            default:
                err = "Operație necunoscută.";
        }
        if (err != null) result(p, false, err);
        else {
            result(p, true, "Salvat.");
            scheduleSave();
        }
        sendAdmin(p, st.id);
    }

    private static String clean(String s, int max) {
        String r = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
        return r.length() > max ? r.substring(0, max).trim() : r;
    }
}
