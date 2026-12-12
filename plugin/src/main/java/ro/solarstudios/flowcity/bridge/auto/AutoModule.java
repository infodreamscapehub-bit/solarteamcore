package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.fpay.FlowPayModule;
import ro.solarstudios.flowcity.bridge.mdt.MdtModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.pay.PayModule;
import ro.solarstudios.flowcity.bridge.permits.PermitsModule;

/**
 * FLOWCITY AUTO: dealerul premium (partea de plugin). Catalogul vine din hype.yml + auto.yml + FAdmin si din ce exista REAL in
 * modul de vehicule (capabilitatile le raporteaza modul). Banii trec prin economia existenta (PayModule / FLOWCITY PAY), achizitia
 * e atomica ({@link PurchaseFlow}), finantarea merge prin FLOWCITY PAY ({@link Financing}), iar test drive-ul nu creeaza proprietate.
 * Canal "auto": client -> server: open, fav, quote, buy, td.start, td.end, contracts, contract.payoff, adm.get, adm.op;
 * server -> client: open, state, quote, res, contracts, td, adm. Clientul doar afiseaza; serverul recalculeaza tot.
 */
public final class AutoModule extends JsonModule {
    public static volatile AutoModule instance;
    private static final SecureRandom RNG = new SecureRandom();

    YamlConfiguration cfg;
    YamlConfiguration hype;
    AutoStore store;
    boolean modOk;
    final Map<String, VehCaps> caps = new LinkedHashMap<>();
    final Map<String, JsonObject> capsJson = new LinkedHashMap<>();
    final TestDriveBook book = new TestDriveBook();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, Long> last = new HashMap<>();
    private final Map<String, Location> tdReturn = new HashMap<>();

    static final class Session {
        final Location loc;
        final String showroom;
        final long at;

        Session(Location loc, String showroom, long at) {
            this.loc = loc;
            this.showroom = showroom;
            this.at = at;
        }
    }

    @Override
    public String id() {
        return "auto";
    }

    // ------------------------------------------------------------------ pornire

    @Override
    protected void onEnable() {
        cfg = ModConfig.load(plugin, "auto");
        if (!cfg.getBoolean("enabled", true)) return;
        hype = ModConfig.load(plugin, "hype");
        store = new AutoStore(new File(plugin.getDataFolder(), "auto-data.json"), plugin.getLogger());
        store.load();
        instance = this;
        Commands.permission("flowcity.auto.internal", "Raspunsuri mod -> plugin (intern)", PermissionDefault.OP);
        Commands.permission("flowcity.auto.admin", "FAdmin: Dealership / Tuning Management", PermissionDefault.OP);
        Commands.register(plugin, "fcauto", "flowcity.auto.internal", (s, c, l, a) -> {
            if (a.length >= 3 && "rep".equalsIgnoreCase(a[0])) {
                try {
                    ModLink.deliver(Integer.parseInt(a[1]), a[2]);
                } catch (NumberFormatException ignored) {
                    // raspuns invalid
                }
            }
            return true;
        }, null);
        on("open", (p, j) -> open(p, str(j, "showroom", "")));
        on("fav", this::fav);
        on("quote", this::quote);
        on("buy", this::buy);
        on("td.start", this::tdStart);
        on("td.end", (p, j) -> tdEnd(p.getUniqueId(), "ENDED", true));
        on("contracts", (p, j) -> sendContracts(p));
        on("contract.payoff", this::payoff);
        on("adm.get", (p, j) -> AutoAdmin.get(this, p, j));
        on("adm.op", (p, j) -> AutoAdmin.op(this, p, j));
        Bukkit.getScheduler().runTaskLater(plugin, this::refreshCaps, 100L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickFast, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickSlow, 1200L, 1200L);
    }

    @Override
    public void disable() {
        for (UUID u : new ArrayList<>(bars.keySet())) removeBar(u);
        if (store != null) store.save();
        instance = null;
    }

    @Override
    public void onQuit(Player p) {
        sessions.remove(p.getUniqueId());
        if (book.get(p.getUniqueId().toString()) != null) tdEnd(p.getUniqueId(), "LEFT", false);
    }

    /** true = serverul poate folosi dealerul nou (modul raspunde). */
    public boolean available() {
        return instance != null && modOk;
    }

    void reload() {
        cfg = ModConfig.load(plugin, "auto");
        refreshCaps();
    }

    public void refreshCaps() {
        JsonObject r = ModLink.call("catalog", "");
        modOk = ModLink.ok(r);
        caps.clear();
        capsJson.clear();
        if (!modOk) {
            plugin.getLogger().warning("FLOWCITY AUTO: modul de vehicule nu raspunde (fccars auto catalog); dealerul clasic ramane activ.");
            return;
        }
        for (JsonElement e : r.getAsJsonArray("vehicles")) {
            JsonObject v = e.getAsJsonObject();
            VehCaps c = VehCaps.from(v);
            if (c.type.isEmpty()) continue;
            caps.put(c.type, c);
            capsJson.put(c.type, v);
        }
        plugin.getLogger().info("FLOWCITY AUTO: " + caps.size() + " vehicule reale in mod.");
    }

    // ------------------------------------------------------------------ catalog

    static final class Entry {
        String key;
        String entity = "";
        String name = "";
        String desc = "";
        String category = "";
        String edition = "";
        double price;
        int stock;
        boolean enabled = true;
        String engine = "iron";
        String wheels = "standard";
    }

    static final class Showroom {
        String id;
        String name = "FLOWCITY AUTO";
        boolean enabled = true;
        final Set<String> categories = new HashSet<>();
        final Set<String> vehicles = new HashSet<>();
        double radius = 12;
        int garage;
        int defStock = 5;
        int restockMin = 30;
        int restockAmt = 1;
        final List<String> route = new ArrayList<>();
        Location td;
        Location ret;
    }

    private static String tierOf(String engineId) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^vehicle:(wood_|stone_|iron_|gold_|diamond_|netherite_)?[a-z]+_engine$").matcher(engineId == null ? "" : engineId);
        if (!m.matches() || m.group(1) == null) return "iron";
        String t = m.group(1).replace("_", "");
        return t.equals("wood") || t.equals("stone") ? "iron" : t;
    }

    private static String wheelsOf(String id) {
        String p = id == null ? "" : id.replace("fvehicle:", "").replace("vehicle:", "").replace("_wheel", "");
        return p.equals("sports") || p.equals("racing") ? "sports" : p.equals("off_road") || p.equals("all_terrain") ? "off_road" : "standard";
    }

    static String pathOf(String entity) {
        int i = entity.indexOf(':');
        return i >= 0 ? entity.substring(i + 1) : entity;
    }

    private void fill(Entry e, ConfigurationSection c) {
        if (c == null) return;
        if (c.isSet("entity")) e.entity = c.getString("entity", e.entity);
        if (c.isSet("name")) e.name = c.getString("name", e.name);
        if (c.isSet("desc")) e.desc = c.getString("desc", e.desc);
        if (c.isSet("category")) e.category = c.getString("category", e.category);
        if (c.isSet("edition")) e.edition = c.getString("edition", e.edition);
        if (c.isSet("price")) e.price = c.getDouble("price", e.price);
        if (c.isSet("stock")) e.stock = c.getInt("stock", e.stock);
        if (c.isSet("engine")) e.engine = tierOf(c.getString("engine", ""));
        if (c.isSet("wheels")) e.wheels = wheelsOf(c.getString("wheels", ""));
        if (c.getBoolean("hidden", false)) e.enabled = false;
    }

    private void fill(Entry e, JsonObject o) {
        if (o.has("entity")) e.entity = AutoStore.s(o, "entity");
        if (o.has("name")) e.name = AutoStore.s(o, "name");
        if (o.has("desc")) e.desc = AutoStore.s(o, "desc");
        if (o.has("category")) e.category = AutoStore.s(o, "category");
        if (o.has("edition")) e.edition = AutoStore.s(o, "edition");
        if (o.has("price")) e.price = AutoStore.d(o, "price");
        if (o.has("stock")) e.stock = (int) AutoStore.d(o, "stock");
        if (o.has("enabled")) e.enabled = o.get("enabled").getAsBoolean();
    }

    /** Toate intrarile din catalog (si cele dezactivate), fara filtrare dupa showroom. */
    List<Entry> entries(boolean onlySellable) {
        Map<String, Entry> out = new LinkedHashMap<>();
        ConfigurationSection hv = hype.getConfigurationSection("dealership.vehicles");
        if (hv != null) {
            for (String k : hv.getKeys(false)) {
                Entry e = new Entry();
                e.key = k;
                e.entity = "fvehicle:" + k;
                e.name = k;
                fill(e, hv.getConfigurationSection(k));
                out.put(k, e);
            }
        }
        ConfigurationSection cv = cfg.getConfigurationSection("catalog");
        if (cv != null) {
            for (String k : cv.getKeys(false)) {
                Entry e = out.get(k);
                if (e == null) {
                    e = new Entry();
                    e.key = k;
                    e.entity = "fvehicle:" + k;
                    e.name = k;
                    out.put(k, e);
                }
                fill(e, cv.getConfigurationSection(k));
            }
        }
        JsonObject ov = store.obj("catalog");
        for (Map.Entry<String, JsonElement> en : ov.entrySet()) {
            JsonObject o = en.getValue().getAsJsonObject();
            if (o.has("removed") && o.get("removed").getAsBoolean()) {
                out.remove(en.getKey());
                continue;
            }
            Entry e = out.get(en.getKey());
            if (e == null) {
                e = new Entry();
                e.key = en.getKey();
                e.name = en.getKey();
                out.put(e.key, e);
            }
            fill(e, o);
        }
        Map<String, String> byPath = new HashMap<>();
        ConfigurationSection ac = cfg.getConfigurationSection("auto-category");
        if (ac != null) for (String k : ac.getKeys(false)) byPath.put(k, ac.getString(k, ""));
        List<Entry> list = new ArrayList<>();
        for (Entry e : out.values()) {
            VehCaps c = caps.get(e.entity);
            e.category = AutoRules.categoryFor(e.category, pathOf(e.entity), c == null ? "land" : c.family, byPath);
            if (onlySellable && (!e.enabled || e.price <= 0 || c == null)) continue;
            list.add(e);
        }
        return list;
    }

    Entry entry(String key) {
        for (Entry e : entries(false)) if (e.key.equals(key)) return e;
        return null;
    }

    Showroom showroom(String id) {
        Map<String, Showroom> all = showrooms();
        if (id != null && all.containsKey(id)) return all.get(id);
        for (Showroom s : all.values()) if (s.enabled) return s;
        return null;
    }

    Map<String, Showroom> showrooms() {
        Map<String, Showroom> out = new LinkedHashMap<>();
        ConfigurationSection sc = cfg.getConfigurationSection("showrooms");
        if (sc != null) {
            for (String id : sc.getKeys(false)) {
                ConfigurationSection c = sc.getConfigurationSection(id);
                if (c == null) continue;
                Showroom s = new Showroom();
                s.id = id;
                s.name = c.getString("name", "FLOWCITY AUTO");
                s.enabled = c.getBoolean("enabled", true);
                for (String x : c.getStringList("categories")) s.categories.add(x.toUpperCase(Locale.ROOT));
                s.vehicles.addAll(c.getStringList("vehicles"));
                s.radius = Math.max(3, c.getDouble("npc-radius", 12));
                s.garage = c.getInt("delivery-garage", 0);
                s.defStock = c.getInt("default-stock", 5);
                s.restockMin = Math.max(1, c.getInt("restock-minutes", 30));
                s.restockAmt = Math.max(0, c.getInt("restock-amount", 1));
                s.route.addAll(c.getStringList("route"));
                s.td = loc(c.getConfigurationSection("testdrive"));
                s.ret = loc(c.getConfigurationSection("return"));
                out.put(id, s);
            }
        }
        JsonObject ov = store.obj("showrooms");
        for (Map.Entry<String, JsonElement> en : ov.entrySet()) {
            JsonObject o = en.getValue().getAsJsonObject();
            if (o.has("removed") && o.get("removed").getAsBoolean()) {
                out.remove(en.getKey());
                continue;
            }
            Showroom s = out.get(en.getKey());
            if (s == null) {
                s = new Showroom();
                s.id = en.getKey();
                out.put(s.id, s);
            }
            if (o.has("name")) s.name = AutoStore.s(o, "name");
            if (o.has("enabled")) s.enabled = o.get("enabled").getAsBoolean();
            if (o.has("categories")) {
                s.categories.clear();
                for (JsonElement e : o.getAsJsonArray("categories")) s.categories.add(e.getAsString().toUpperCase(Locale.ROOT));
            }
            if (o.has("vehicles")) {
                s.vehicles.clear();
                for (JsonElement e : o.getAsJsonArray("vehicles")) s.vehicles.add(e.getAsString());
            }
            if (o.has("radius")) s.radius = Math.max(3, AutoStore.d(o, "radius"));
            if (o.has("garage")) s.garage = (int) AutoStore.d(o, "garage");
            if (o.has("stock")) s.defStock = (int) AutoStore.d(o, "stock");
            if (o.has("td")) s.td = locJson(o.getAsJsonObject("td"));
            if (o.has("ret")) s.ret = locJson(o.getAsJsonObject("ret"));
        }
        return out;
    }

    private static Location loc(ConfigurationSection c) {
        if (c == null || !c.isSet("x")) return null;
        org.bukkit.World w = Bukkit.getWorld(c.getString("world", ""));
        if (w == null && !Bukkit.getWorlds().isEmpty()) w = Bukkit.getWorlds().get(0);
        return w == null ? null : new Location(w, c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), (float) c.getDouble("yaw", 0), 0f);
    }

    private static Location locJson(JsonObject o) {
        org.bukkit.World w = Bukkit.getWorld(AutoStore.s(o, "world"));
        return w == null ? null : new Location(w, AutoStore.d(o, "x"), AutoStore.d(o, "y"), AutoStore.d(o, "z"), (float) AutoStore.d(o, "yaw"), 0f);
    }

    static JsonObject locToJson(Location l) {
        JsonObject o = new JsonObject();
        o.addProperty("world", l.getWorld().getName());
        o.addProperty("x", Math.round(l.getX() * 100) / 100.0);
        o.addProperty("y", Math.round(l.getY() * 100) / 100.0);
        o.addProperty("z", Math.round(l.getZ() * 100) / 100.0);
        o.addProperty("yaw", Math.round(l.getYaw()));
        return o;
    }

    private boolean listed(Showroom sr, Entry e) {
        if (!sr.vehicles.isEmpty() && !sr.vehicles.contains(e.key)) return false;
        return sr.categories.isEmpty() || sr.categories.contains(e.category);
    }

    // ------------------------------------------------------------------ stoc

    int maxStock(Showroom sr, Entry e) {
        return e.stock != 0 ? e.stock : sr.defStock;
    }

    /** Stocul curent; -1 = nelimitat. */
    int stockOf(Showroom sr, Entry e) {
        int max = maxStock(sr, e);
        if (max <= 0) return -1;
        JsonObject st = store.obj("stock");
        String k = sr.id + "|" + e.key;
        int cur = st.has(k) ? st.get(k).getAsInt() : max;
        return Math.max(0, Math.min(max, cur));
    }

    void setStock(Showroom sr, Entry e, int n) {
        store.obj("stock").addProperty(sr.id + "|" + e.key, Math.max(0, n));
        store.touch();
    }

    private void restock() {
        long now = System.currentTimeMillis();
        JsonObject meta = store.obj("restock");
        for (Showroom sr : showrooms().values()) {
            long lastAt = meta.has(sr.id) ? meta.get(sr.id).getAsLong() : now;
            if (!meta.has(sr.id)) {
                meta.addProperty(sr.id, now);
                continue;
            }
            if (sr.restockAmt <= 0 || now - lastAt < sr.restockMin * 60_000L) continue;
            meta.addProperty(sr.id, now);
            for (Entry e : entries(true)) {
                int max = maxStock(sr, e);
                if (max <= 0) continue;
                int cur = stockOf(sr, e);
                if (cur < max) setStock(sr, e, Math.min(max, cur + sr.restockAmt));
            }
        }
        store.touch();
    }

    // ------------------------------------------------------------------ preturi

    /** Pretul unei optiuni: suprascrierea din FAdmin (auto-data.json > prices) are prioritate fata de auto.yml. */
    double priceOf(String key, double def) {
        JsonObject ov = store.obj("prices");
        if (ov.has(key) && ov.get(key).isJsonPrimitive()) {
            try {
                return Math.max(0, ov.get(key).getAsDouble());
            } catch (NumberFormatException ignored) {
                // suprascriere invalida: se ia valoarea din config
            }
        }
        return Math.max(0, cfg.getDouble("options." + key, def));
    }

    UpgradeRules.Prices prices() {
        final YamlConfiguration c = cfg;
        return new UpgradeRules.Prices() {
            public double paint() {
                return priceOf("paint", 1500);
            }

            public double rim() {
                return priceOf("rim", 700);
            }

            public double engine(String tier) {
                return priceOf("engine." + tier, 0);
            }

            public double wheels(String type) {
                return priceOf("wheels." + type, 0);
            }

            public double cosmetic(String slot, String model) {
                return priceOf("cosmetic", 800);
            }

            public double plate() {
                return Math.max(0, c.getDouble("plate.custom-fee", 2500));
            }
        };
    }

    Financing.Terms terms() {
        Financing.Terms t = new Financing.Terms();
        t.minDownPct = cfg.getDouble("financing.min-down-percent", 10);
        t.minMonths = Math.max(1, cfg.getInt("financing.min-installments", 3));
        t.maxMonths = Math.max(t.minMonths, cfg.getInt("financing.max-installments", 24));
        t.ratePctPerInstallment = Math.max(0, cfg.getDouble("financing.rate-percent-per-installment", 0.8));
        t.lateFeePct = Math.max(0, cfg.getDouble("financing.late-fee-percent", 2));
        t.graceHours = Math.max(0, cfg.getInt("financing.grace-hours", 24));
        t.defaultAfterMissed = Math.max(1, cfg.getInt("financing.default-after-missed", 3));
        t.intervalMs = Math.max(1, cfg.getInt("financing.interval-hours", 48)) * 3600_000L;
        return t;
    }

    VehCfg baseCfg(Entry e, VehCaps c) {
        VehCfg v = new VehCfg();
        v.color = c.color;
        v.engine = c.supportsEngineUpgrade() && c.tiers.contains(e.engine) ? e.engine : (c.tiers.isEmpty() ? "" : c.tiers.get(0));
        v.wheels = c.wheelTypes.contains(e.wheels) ? e.wheels : (c.wheelTypes.isEmpty() ? "" : c.wheelTypes.get(0));
        return v;
    }

    private double plateFee() {
        return Math.max(0, cfg.getDouble("plate.custom-fee", 2500));
    }

    private boolean plateTaken(String plate) {
        if (MdtModule.instance != null && MdtModule.instance.plateTaken(plate)) return true;
        JsonArray pu = store.arr("purchases");
        for (JsonElement e : pu) if (plate.equals(AutoStore.s(e.getAsJsonObject(), "plate"))) return true;
        return false;
    }

    String newPlate() {
        String prefix = cfg.getString("plate.prefix", "FC");
        for (int i = 0; i < 80; i++) {
            String p = AutoRules.randomPlate(RNG, prefix);
            if (!plateTaken(p)) return p;
        }
        return AutoRules.randomPlate(RNG, prefix) + RNG.nextInt(9);
    }

    // ------------------------------------------------------------------ sesiune + vedere

    private boolean near(Player p, Showroom sr) {
        Session s = sessions.get(p.getUniqueId());
        if (s == null || !s.showroom.equals(sr.id) || System.currentTimeMillis() - s.at > 30 * 60_000L) return false;
        return s.loc.getWorld() != null && s.loc.getWorld().equals(p.getWorld()) && s.loc.distanceSquared(p.getLocation()) <= sr.radius * sr.radius;
    }

    /** Deschide dealerul pentru jucator. false = nu se poate (mod fara suport / dezactivat): apelantul poate folosi dealerul clasic. */
    public boolean open(Player p, String showroomId) {
        if (!available() || !cfg.getBoolean("enabled", true)) return false;
        if (!plugin.channel().hasMod(p)) return false;
        Showroom sr = showroom(showroomId);
        if (sr == null || !sr.enabled) return false;
        sessions.put(p.getUniqueId(), new Session(p.getLocation().clone(), sr.id, System.currentTimeMillis()));
        send(p, "open", view(p, sr));
        return true;
    }

    private int ownedCount(Player p) {
        JsonObject r = ModLink.call("carlist", p.getUniqueId().toString());
        return ModLink.ok(r) && r.has("cars") ? r.getAsJsonArray("cars").size() : 0;
    }

    private JsonObject balances(Player p) {
        JsonObject o = new JsonObject();
        o.addProperty("money", plugin.money().balance(p.getUniqueId()));
        o.addProperty("bank", plugin.bank().balance(p.getUniqueId()));
        o.addProperty("card", PayModule.instance != null && PayModule.instance.cardOk(p));
        return o;
    }

    private JsonObject view(Player p, Showroom sr) {
        JsonObject o = balances(p);
        JsonObject s = new JsonObject();
        s.addProperty("id", sr.id);
        s.addProperty("name", sr.name);
        o.add("showroom", s);
        o.addProperty("owned", ownedCount(p));
        JsonArray vs = new JsonArray();
        Set<String> cats = new HashSet<>();
        for (Entry e : entries(true)) {
            if (!listed(sr, e)) continue;
            cats.add(e.category);
            vs.add(entryJson(sr, e));
        }
        o.add("vehicles", vs);
        JsonArray cs = new JsonArray();
        for (int i = 0; i < AutoRules.CATEGORIES.length; i++) {
            if (!cats.contains(AutoRules.CATEGORIES[i])) continue;
            JsonObject c = new JsonObject();
            c.addProperty("id", AutoRules.CATEGORIES[i]);
            c.addProperty("label", AutoRules.CATEGORY_LABEL[i]);
            cs.add(c);
        }
        o.add("categories", cs);
        JsonArray fv = new JsonArray();
        JsonObject favs = store.obj("favs");
        if (favs.has(p.getUniqueId().toString())) fv = favs.getAsJsonArray(p.getUniqueId().toString());
        o.add("favs", fv);
        o.addProperty("tax", cfg.getDouble("tax-percent", 19));
        o.addProperty("regFee", cfg.getDouble("registration-fee", 150));
        o.addProperty("plateFee", plateFee());
        o.addProperty("plateCustom", cfg.getBoolean("plate.custom-allowed", true));
        o.addProperty("platePrefix", cfg.getString("plate.prefix", "FC"));
        Financing.Terms t = terms();
        JsonObject f = new JsonObject();
        f.addProperty("enabled", cfg.getBoolean("financing.enabled", true));
        f.addProperty("minDown", t.minDownPct);
        f.addProperty("minMonths", t.minMonths);
        f.addProperty("maxMonths", t.maxMonths);
        f.addProperty("rate", t.ratePctPerInstallment);
        f.addProperty("lateFee", t.lateFeePct);
        f.addProperty("intervalHours", t.intervalMs / 3600_000L);
        f.addProperty("defaultAfter", t.defaultAfterMissed);
        o.add("fin", f);
        JsonObject td = new JsonObject();
        td.addProperty("enabled", cfg.getBoolean("testdrive.enabled", true));
        td.addProperty("seconds", cfg.getInt("testdrive.seconds", 180));
        JsonArray route = new JsonArray();
        for (String r : sr.route) route.add(r);
        td.add("route", route);
        JsonArray blocked = new JsonArray();
        for (String b : cfg.getStringList("testdrive.blocked-categories")) blocked.add(b.toUpperCase(Locale.ROOT));
        td.add("blocked", blocked);
        TestDriveBook.Td act = book.get(p.getUniqueId().toString());
        if (act != null) td.addProperty("left", TestDriveBook.remainingMs(act, System.currentTimeMillis()));
        o.add("td", td);
        o.addProperty("contracts", contractsOf(p.getUniqueId()).size());
        return o;
    }

    private JsonObject entryJson(Showroom sr, Entry e) {
        JsonObject j = new JsonObject();
        VehCaps c = caps.get(e.entity);
        j.addProperty("key", e.key);
        j.addProperty("entity", e.entity);
        j.addProperty("name", e.name);
        j.addProperty("desc", e.desc);
        j.addProperty("category", e.category);
        j.addProperty("edition", e.edition);
        j.addProperty("price", e.price);
        j.addProperty("stock", stockOf(sr, e));
        j.addProperty("baseEngine", baseCfg(e, c).engine);
        j.addProperty("baseWheels", baseCfg(e, c).wheels);
        j.add("caps", capsJson.get(e.entity));
        UpgradeRules.Prices pr = prices();
        JsonObject opt = new JsonObject();
        opt.addProperty("paint", pr.paint());
        opt.addProperty("rim", pr.rim());
        opt.addProperty("cosmetic", pr.cosmetic("", ""));
        JsonObject eng = new JsonObject();
        for (String t : UpgradeRules.ENGINE_ORDER) eng.addProperty(t, pr.engine(t));
        opt.add("engine", eng);
        JsonObject wh = new JsonObject();
        for (String w : c.wheelTypes) wh.addProperty(w, pr.wheels(w));
        opt.add("wheels", wh);
        j.add("opt", opt);
        return j;
    }

    private void sendState(Player p) {
        JsonObject o = balances(p);
        o.addProperty("owned", ownedCount(p));
        Showroom sr = null;
        Session s = sessions.get(p.getUniqueId());
        if (s != null) sr = showroom(s.showroom);
        JsonObject st = new JsonObject();
        if (sr != null) for (Entry e : entries(true)) if (listed(sr, e)) st.addProperty(e.key, stockOf(sr, e));
        o.add("stocks", st);
        o.addProperty("contracts", contractsOf(p.getUniqueId()).size());
        send(p, "state", o);
    }

    private void fav(Player p, JsonObject j) {
        String key = AutoStore.s(j, "key");
        if (entry(key) == null) return;
        JsonObject favs = store.obj("favs");
        String u = p.getUniqueId().toString();
        JsonArray a = favs.has(u) ? favs.getAsJsonArray(u) : new JsonArray();
        JsonArray n = new JsonArray();
        boolean on = bool(j, "on", true);
        boolean had = false;
        for (JsonElement e : a) {
            if (e.getAsString().equals(key)) {
                had = true;
                if (!on) continue;
            }
            n.add(e);
        }
        if (on && !had && n.size() < 60) n.add(key);
        favs.add(u, n);
        store.touch();
    }

    // ------------------------------------------------------------------ oferta + achizitie

    private static final class Order {
        Entry e;
        VehCaps caps;
        VehCfg want;
        UpgradeRules.Result up;
        AutoRules.Quote q;
        String plate;
        boolean custom;
    }

    private String build(Player p, Showroom sr, JsonObject j, Order o) {
        o.e = entry(str(j, "key", ""));
        if (o.e == null || !o.e.enabled || o.e.price <= 0 || !listed(sr, o.e)) return "Vehiculul nu e de vanzare aici.";
        o.caps = caps.get(o.e.entity);
        if (o.caps == null) return "Vehiculul nu exista pe server.";
        o.want = VehCfg.from(j.has("config") && j.get("config").isJsonObject() ? j.getAsJsonObject("config") : new JsonObject());
        VehCfg base = baseCfg(o.e, o.caps);
        String plate = o.want.plate;
        o.want.plate = "";
        o.up = UpgradeRules.evaluate(o.caps, base, o.want, prices());
        if (o.up.error != null) return o.up.error;
        o.custom = false;
        if (!plate.isEmpty()) {
            if (!cfg.getBoolean("plate.custom-allowed", true)) return "Numerele personalizate nu sunt permise.";
            if (!AutoRules.validPlate(plate)) return "Numar invalid (format: " + cfg.getString("plate.prefix", "FC") + "-12-ABC).";
            if (plateTaken(plate)) return "Numarul " + plate + " e deja inmatriculat.";
            o.custom = true;
        }
        o.plate = o.custom ? plate : "";
        o.q = AutoRules.quote(o.e.price, o.up.parts, cfg.getDouble("tax-percent", 19), cfg.getDouble("registration-fee", 150), o.custom ? plateFee() : 0);
        return null;
    }

    private void res(Player p, String act, boolean ok, String msg, JsonObject extra) {
        JsonObject o = extra == null ? new JsonObject() : extra;
        o.addProperty("act", act);
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "res", o);
    }

    private JsonObject quoteJson(Order o, boolean finance, double down, int months) {
        JsonObject q = new JsonObject();
        q.addProperty("ok", true);
        q.addProperty("key", o.e.key);
        JsonArray lines = new JsonArray();
        for (String[] l : o.q.lines) {
            JsonArray r = new JsonArray();
            r.add(l[0]);
            r.add(Double.parseDouble(l[1]));
            lines.add(r);
        }
        q.add("lines", lines);
        q.addProperty("total", o.q.total);
        q.addProperty("tax", o.q.tax);
        JsonArray ul = new JsonArray();
        for (UpgradeRules.Line l : o.up.lines) {
            JsonArray r = new JsonArray();
            r.add(l.label);
            r.add(l.cost);
            ul.add(r);
        }
        q.add("options", ul);
        if (finance) {
            Financing.Terms t = terms();
            String err = Financing.check(o.q.total, down, months, t);
            if (err != null) {
                q.addProperty("finErr", err);
            } else {
                Financing.Contract c = Financing.create("preview", "", "", o.e.key, o.q.total, down, months, System.currentTimeMillis(), t);
                JsonObject f = new JsonObject();
                f.addProperty("down", c.down);
                f.addProperty("financed", c.financed);
                f.addProperty("interest", c.interest);
                f.addProperty("total", c.total);
                f.addProperty("months", c.months);
                f.addProperty("installment", c.items.get(0).amount);
                f.addProperty("first", c.items.get(0).due);
                q.add("fin", f);
            }
        }
        return q;
    }

    private void quote(Player p, JsonObject j) {
        Session s = sessions.get(p.getUniqueId());
        Showroom sr = s == null ? null : showroom(s.showroom);
        if (sr == null) return;
        Order o = new Order();
        String err = build(p, sr, j, o);
        if (err != null) {
            JsonObject q = new JsonObject();
            q.addProperty("ok", false);
            q.addProperty("msg", err);
            send(p, "quote", q);
            return;
        }
        send(p, "quote", quoteJson(o, bool(j, "finance", false), num(j, "down", 0), (int) num(j, "months", 12)));
    }

    private boolean throttled(Player p, long ms) {
        long now = System.currentTimeMillis();
        if (now - last.getOrDefault(p.getUniqueId(), 0L) < ms) return true;
        last.put(p.getUniqueId(), now);
        return false;
    }

    private void buy(Player p, JsonObject j) {
        if (throttled(p, 1200)) return;
        Session s = sessions.get(p.getUniqueId());
        final Showroom sr = s == null ? null : showroom(s.showroom);
        if (sr == null || !near(p, sr)) {
            res(p, "buy", false, "Ai plecat de la showroom. Vorbeste din nou cu vanzatorul.", null);
            return;
        }
        if (book.get(p.getUniqueId().toString()) != null) {
            res(p, "buy", false, "Termina test drive-ul inainte sa cumperi.", null);
            return;
        }
        final Order o = new Order();
        String err = build(p, sr, j, o);
        if (err != null) {
            res(p, "buy", false, err, null);
            return;
        }
        final boolean finance = bool(j, "finance", false);
        final String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        final double down = AutoRules.round(num(j, "down", 0));
        final int months = (int) num(j, "months", 12);
        Financing.Terms t = terms();
        if (finance) {
            if (!cfg.getBoolean("financing.enabled", true)) {
                res(p, "buy", false, "Finantarea nu e disponibila.", null);
                return;
            }
            String fe = Financing.check(o.q.total, down, months, t);
            if (fe != null) {
                res(p, "buy", false, fe, null);
                return;
            }
            int active = 0;
            for (Financing.Contract c : contractsOf(p.getUniqueId())) {
                if (Financing.DEFAULT.equals(c.status)) {
                    res(p, "buy", false, "Ai un contract in default. Reglementeaza-l inainte de o noua finantare.", null);
                    return;
                }
                if (!Financing.PAID.equals(c.status)) active++;
            }
            if (active >= cfg.getInt("financing.max-active-contracts", 3)) {
                res(p, "buy", false, "Ai deja " + active + " contracte active (maxim).", null);
                return;
            }
        }
        int maxCars = Math.max(1, hype.getInt("sell.max-cars-per-player", 10));
        if (ownedCount(p) >= maxCars) {
            res(p, "buy", false, "Ai atins limita de " + maxCars + " vehicule.", null);
            return;
        }
        String plate = o.plate.isEmpty() ? newPlate() : o.plate;
        final String vuuid = UUID.randomUUID().toString();
        final String purchaseId = "P" + store.next("purchase");
        final String contractId = finance ? "C" + store.next("contract") : "";
        final String key = p.getUniqueId() + ":" + str(j, "idem", purchaseId);
        final double charge = finance ? down : o.q.total;
        final String fplate = plate;
        final JsonObject deliverRes = new JsonObject();
        final PayModule.Charge[] paid = new PayModule.Charge[1];
        PurchaseFlow.Ports ports = new PurchaseFlow.Ports() {
            public boolean idemDone(String k) {
                return store.obj("idem").has(k);
            }

            public boolean reserveStock(String s2, String v) {
                int cur = stockOf(sr, o.e);
                if (cur == 0) return false;
                if (cur > 0) setStock(sr, o.e, cur - 1);
                return true;
            }

            public void releaseStock(String s2, String v) {
                if (stockOf(sr, o.e) >= 0) setStock(sr, o.e, stockOf(sr, o.e) + 1);
            }

            public boolean charge(double amount, String m) {
                if (PayModule.instance == null) return false;
                PayModule.Charge c = PayModule.instance.charge(p, m, amount, o.e.name);
                if (!c.ok) {
                    deliverRes.addProperty("why", c.message);
                    return false;
                }
                paid[0] = c;
                return true;
            }

            public void refund(double amount, String m) {
                if (PayModule.instance != null && paid[0] != null) PayModule.instance.refund(p.getUniqueId(), paid[0].card, amount);
            }

            public boolean deliver() {
                JsonObject spec = new JsonObject();
                spec.addProperty("owner", p.getUniqueId().toString());
                spec.addProperty("ownerName", p.getName());
                spec.addProperty("type", o.e.entity);
                spec.addProperty("name", o.e.name);
                spec.addProperty("plate", fplate);
                spec.addProperty("vuuid", vuuid);
                spec.addProperty("garage", sr.garage);
                spec.addProperty("showroom", sr.id);
                spec.addProperty("price", o.q.total);
                spec.addProperty("sale", purchaseId);
                spec.addProperty("contract", contractId);
                JsonObject cfgJ = o.want.toJson();
                if (!cfgJ.has("engine") && !baseCfg(o.e, o.caps).engine.isEmpty()) cfgJ.addProperty("engine", baseCfg(o.e, o.caps).engine);
                if (!cfgJ.has("wheels") && !baseCfg(o.e, o.caps).wheels.isEmpty()) cfgJ.addProperty("wheels", baseCfg(o.e, o.caps).wheels);
                spec.add("config", cfgJ);
                JsonObject r = ModLink.call("deliver", spec);
                if (!ModLink.ok(r)) {
                    deliverRes.addProperty("why", r != null && r.has("msg") ? r.get("msg").getAsString() : "Modul nu a putut crea vehiculul.");
                    return false;
                }
                deliverRes.add("r", r);
                return true;
            }

            public void rollbackDelivery() {
                JsonObject u = new JsonObject();
                u.addProperty("vuuid", vuuid);
                ModLink.call("undeliver", u);
            }

            public void record() {
                JsonObject r = deliverRes.has("r") ? deliverRes.getAsJsonObject("r") : new JsonObject();
                JsonObject pu = new JsonObject();
                pu.addProperty("id", purchaseId);
                pu.addProperty("ts", System.currentTimeMillis());
                pu.addProperty("buyer", p.getUniqueId().toString());
                pu.addProperty("buyerName", p.getName());
                pu.addProperty("showroom", sr.id);
                pu.addProperty("key", o.e.key);
                pu.addProperty("vehicle", o.e.name);
                pu.addProperty("vuuid", vuuid);
                pu.addProperty("carId", AutoStore.d(r, "car"));
                pu.addProperty("plate", fplate);
                pu.addProperty("base", o.q.base);
                pu.addProperty("options", o.q.options);
                pu.addProperty("tax", o.q.tax);
                pu.addProperty("fees", o.q.regFee + o.q.plateFee);
                pu.addProperty("total", o.q.total);
                pu.addProperty("method", finance ? "FINANCE+" + method : method);
                pu.addProperty("contract", contractId);
                pu.add("config", o.want.toJson());
                store.append("purchases", pu, 5000);
                JsonObject own = new JsonObject();
                own.addProperty("ts", System.currentTimeMillis());
                own.addProperty("vuuid", vuuid);
                own.addProperty("plate", fplate);
                own.addProperty("owner", p.getUniqueId().toString());
                own.addProperty("ownerName", p.getName());
                own.addProperty("event", "PURCHASE");
                own.addProperty("price", o.q.total);
                store.append("ownership", own, 20000);
                if (finance) {
                    Financing.Contract c = Financing.create(contractId, vuuid, p.getUniqueId().toString(), o.e.name, o.q.total, down, months, System.currentTimeMillis(), t);
                    store.append("contracts", AutoStore.toJson(c), 5000);
                }
                store.obj("idem").addProperty(key, purchaseId);
                store.touch();
                store.save();
                if (MdtModule.instance != null) MdtModule.instance.registerVehicle(p, o.e.name, fplate);
            }
        };
        PurchaseFlow.Result r = PurchaseFlow.run(key, sr.id, o.e.key, charge, method, ports);
        if (!r.ok) {
            String why = deliverRes.has("why") ? deliverRes.get("why").getAsString() : r.msg;
            res(p, "buy", false, r.code.equals("FAIL") || r.code.equals("FUNDS") ? why : r.msg, null);
            sendState(p);
            return;
        }
        if (r.duplicate) {
            res(p, "buy", true, r.msg, null);
            return;
        }
        JsonObject rc = new JsonObject();
        rc.addProperty("id", purchaseId);
        rc.addProperty("vehicle", o.e.name);
        rc.addProperty("plate", fplate);
        rc.addProperty("vuuid", vuuid);
        rc.addProperty("total", o.q.total);
        rc.addProperty("paid", charge);
        rc.addProperty("method", method);
        rc.addProperty("contract", contractId);
        JsonObject extra = new JsonObject();
        extra.add("receipt", rc);
        extra.add("quote", quoteJson(o, finance, down, months));
        String msg = "Felicitari! " + o.e.name + " (" + fplate + ") te asteapta in garaj.";
        NotifyApi.send(p, NotifyCategory.VEHICLE, NotifyCategory.Prio.IMPORTANT, "Vehicul cumparat", o.e.name + " - " + fplate + ". Cheia ti-a fost data la garaj.");
        if (finance) NotifyApi.send(p, NotifyCategory.PAY_RECURRING, NotifyCategory.Prio.NORMAL, "Contract de finantare", "Contract " + contractId + ": " + months + " rate. Detalii in dealer > Contracte.");
        res(p, "buy", true, msg, extra);
        sendState(p);
    }

    // ------------------------------------------------------------------ finantare

    List<Financing.Contract> contractsOf(UUID u) {
        List<Financing.Contract> out = new ArrayList<>();
        for (JsonElement e : store.arr("contracts")) {
            JsonObject o = e.getAsJsonObject();
            if (u.toString().equals(AutoStore.s(o, "buyer"))) out.add(AutoStore.contractFrom(o));
        }
        return out;
    }

    private void saveContract(Financing.Contract c) {
        JsonArray a = store.arr("contracts");
        for (int i = 0; i < a.size(); i++) {
            if (c.id.equals(AutoStore.s(a.get(i).getAsJsonObject(), "id"))) {
                a.set(i, AutoStore.toJson(c));
                store.touch();
                return;
            }
        }
    }

    private void sendContracts(Player p) {
        JsonArray arr = new JsonArray();
        for (Financing.Contract c : contractsOf(p.getUniqueId())) {
            JsonObject o = AutoStore.toJson(c);
            o.addProperty("remaining", c.remaining());
            arr.add(o);
        }
        JsonObject o = new JsonObject();
        o.add("contracts", arr);
        send(p, "contracts", o);
    }

    private void payoff(Player p, JsonObject j) {
        if (throttled(p, 1500)) return;
        String id = str(j, "id", "");
        for (Financing.Contract c : contractsOf(p.getUniqueId())) {
            if (!c.id.equals(id)) continue;
            if (Financing.PAID.equals(c.status)) {
                res(p, "payoff", false, "Contractul e deja achitat.", null);
                return;
            }
            double rest = c.remaining();
            FlowPayModule fp = FlowPayModule.instance;
            String tx = fp == null ? null : fp.autoDebit(p.getUniqueId(), rest, "Rate masina", "Achitare anticipata contract " + c.id, "payoff:" + c.id);
            if (tx == null) {
                res(p, "payoff", false, "Fonduri insuficiente in contul FLOWCITY PAY (" + rest + " lei).", null);
                return;
            }
            for (Financing.Installment i : c.items) {
                if (!"PAID".equals(i.status)) {
                    i.status = "PAID";
                    i.paidAt = System.currentTimeMillis();
                    i.tx = tx;
                }
            }
            c.status = Financing.PAID;
            saveContract(c);
            store.save();
            NotifyApi.send(p, NotifyCategory.PAY_RECURRING, NotifyCategory.Prio.NORMAL, "Contract achitat", "Contractul " + c.id + " a fost achitat anticipat (" + rest + " lei).");
            res(p, "payoff", true, "Contract achitat.", null);
            sendContracts(p);
            return;
        }
        res(p, "payoff", false, "Contract negasit.", null);
    }

    private void processContracts() {
        Financing.Terms t = terms();
        long now = System.currentTimeMillis();
        long remind = Math.max(1, cfg.getInt("financing.reminder-hours", 24)) * 3600_000L;
        JsonArray arr = store.arr("contracts");
        for (int idx = 0; idx < arr.size(); idx++) {
            final Financing.Contract c = AutoStore.contractFrom(arr.get(idx).getAsJsonObject());
            if (Financing.PAID.equals(c.status) || Financing.DEFAULT.equals(c.status)) continue;
            final UUID u;
            try {
                u = UUID.fromString(c.buyer);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            boolean changed = false;
            for (Financing.Installment in : c.items) {
                if (!"PAID".equals(in.status) && !in.reminded && in.due > now && in.due - now <= remind) {
                    in.reminded = true;
                    changed = true;
                    NotifyApi.send(u, NotifyCategory.PAY_BILL_DUE, NotifyCategory.Prio.NORMAL, "Rata de masina scadenta curand",
                        c.vehicle + ": rata " + in.n + "/" + c.months + " de " + in.amount + " lei se incaseaza din contul FLOWCITY PAY.");
                }
            }
            List<Financing.Event> ev = Financing.process(c, now, new Financing.Debit() {
                public boolean debit(double amount, String k) {
                    FlowPayModule fp = FlowPayModule.instance;
                    return fp != null && fp.autoDebit(u, amount, "Rate masina", "Rata " + k.substring(k.indexOf(':') + 1) + "/" + c.months + " - " + c.vehicle, "rate:" + k) != null;
                }
            }, t);
            for (Financing.Event e : ev) {
                changed = true;
                switch (e.kind) {
                    case "PAID":
                        NotifyApi.send(u, NotifyCategory.PAY_RECURRING, NotifyCategory.Prio.NORMAL, "Rata achitata", c.vehicle + ": rata " + e.n + "/" + c.months + " - " + e.amount + " lei.");
                        break;
                    case "LATE":
                        NotifyApi.send(u, NotifyCategory.PAY_FUNDS, NotifyCategory.Prio.HIGH, "Rata restanta", c.vehicle + ": rata " + e.n + " nu a putut fi incasata (" + e.amount + " lei). Alimenteaza contul FLOWCITY PAY.");
                        break;
                    case "DONE":
                        NotifyApi.send(u, NotifyCategory.SUCCESS, NotifyCategory.Prio.NORMAL, "Contract incheiat", c.vehicle + " e achitat integral.");
                        break;
                    case "DEFAULT":
                        NotifyApi.send(u, NotifyCategory.ERROR, NotifyCategory.Prio.CRITICAL, "Contract in default", c.vehicle + ": prea multe rate ratate. Datorie ramasa: " + e.amount + " lei.");
                        store.audit("system", "DEALER_DEFAULT", c.id, c.vehicle + " " + c.buyer);
                        if ("pound".equalsIgnoreCase(cfg.getString("financing.default-action", "none"))) {
                            JsonObject f = new JsonObject();
                            f.addProperty("vuuid", c.vuuid);
                            f.addProperty("reason", "Contract de finantare nerespectat (" + c.id + ")");
                            ModLink.call("pound", f);
                        }
                        break;
                    default:
                        break;
                }
            }
            if (changed) arr.set(idx, AutoStore.toJson(c));
        }
        store.touch();
    }

    /** Masina cu contract nelichidat nu se poate vinde/transfera (folosit de vanzarea din garaj). */
    public boolean saleBlocked(String plate) {
        if (store == null) return false;
        for (JsonElement e : store.arr("purchases")) {
            JsonObject p = e.getAsJsonObject();
            if (!plate.equals(AutoStore.s(p, "plate")) || AutoStore.s(p, "contract").isEmpty()) continue;
            for (JsonElement ce : store.arr("contracts")) {
                JsonObject co = ce.getAsJsonObject();
                if (AutoStore.s(co, "id").equals(AutoStore.s(p, "contract"))) return Financing.blocksTransfer(AutoStore.contractFrom(co));
            }
        }
        return false;
    }

    /** Evidenta proprietatii la vanzari/transferuri facute din alte module (garaj). */
    public void noteTransfer(String plate, UUID from, String fromName, UUID to, String toName, double price, String event) {
        if (store == null) return;
        JsonObject own = new JsonObject();
        own.addProperty("ts", System.currentTimeMillis());
        own.addProperty("plate", plate);
        own.addProperty("owner", to == null ? "DEALER" : to.toString());
        own.addProperty("ownerName", toName == null ? "Dealer" : toName);
        own.addProperty("from", from == null ? "" : from.toString());
        own.addProperty("fromName", fromName == null ? "" : fromName);
        own.addProperty("event", event);
        own.addProperty("price", price);
        store.append("ownership", own, 20000);
        store.touch();
    }

    // ------------------------------------------------------------------ test drive

    private void tdStart(Player p, JsonObject j) {
        if (throttled(p, 1500)) return;
        Session s = sessions.get(p.getUniqueId());
        Showroom sr = s == null ? null : showroom(s.showroom);
        if (sr == null || !near(p, sr)) {
            res(p, "td", false, "Ai plecat de la showroom.", null);
            return;
        }
        if (!cfg.getBoolean("testdrive.enabled", true)) {
            res(p, "td", false, "Test drive indisponibil.", null);
            return;
        }
        Entry e = entry(str(j, "key", ""));
        if (e == null || !e.enabled || !listed(sr, e) || caps.get(e.entity) == null) {
            res(p, "td", false, "Vehiculul nu e disponibil.", null);
            return;
        }
        for (String b : cfg.getStringList("testdrive.blocked-categories")) {
            if (b.equalsIgnoreCase(e.category)) {
                res(p, "td", false, "Aceasta categorie nu are test drive.", null);
                return;
            }
        }
        if (book.activeCount() >= cfg.getInt("testdrive.max-active", 3)) {
            res(p, "td", false, "Prea multe test drive-uri in desfasurare. Revino imediat.", null);
            return;
        }
        String permit = cfg.getString("testdrive.license-permit", "");
        boolean lic = permit.isEmpty() || PermitsModule.instance == null || PermitsModule.instance.has(p, permit);
        String id = p.getUniqueId().toString();
        long now = System.currentTimeMillis();
        String why = book.canStart(id, now, cfg.getInt("testdrive.cooldown-seconds", 300), lic, p.isInsideVehicle());
        if (why != null) {
            res(p, "td", false, why, null);
            return;
        }
        int secs = Math.max(30, cfg.getInt("testdrive.seconds", 180));
        TestDriveBook.Td td = book.start(id, e.key, now, secs);
        Location from = sr.td != null ? sr.td : p.getLocation();
        Location back = sr.ret != null ? sr.ret : p.getLocation();
        JsonObject spec = new JsonObject();
        spec.addProperty("player", id);
        spec.addProperty("type", e.entity);
        spec.addProperty("until", td.endsAt);
        spec.add("at", locToJson(from));
        spec.add("back", locToJson(back));
        JsonObject r = ModLink.call("td.spawn", spec);
        if (!ModLink.ok(r)) {
            book.end(id, now, "FAILED");
            res(p, "td", false, r != null && r.has("msg") ? r.get("msg").getAsString() : "Nu am putut pregati vehiculul de test.", null);
            return;
        }
        tdReturn.put(id, back);
        BossBar bar = Bukkit.createBossBar("Test drive: " + e.name, BarColor.YELLOW, BarStyle.SOLID);
        bar.addPlayer(p);
        bars.put(p.getUniqueId(), bar);
        JsonObject log = new JsonObject();
        log.addProperty("id", td.id);
        log.addProperty("ts", now);
        log.addProperty("player", p.getName());
        log.addProperty("uuid", id);
        log.addProperty("vehicle", e.name);
        log.addProperty("seconds", secs);
        log.addProperty("showroom", sr.id);
        store.append("tests", log, 2000);
        NotifyApi.send(p, NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Test drive", e.name + ": ai " + secs + " secunde. Vehiculul nu iti apartine.");
        JsonObject o = new JsonObject();
        o.addProperty("left", td.endsAt - now);
        res(p, "td", true, "Test drive pornit pentru " + e.name + ".", o);
    }

    private void removeBar(UUID u) {
        BossBar b = bars.remove(u);
        if (b != null) b.removeAll();
    }

    /** Opreste testul: vehiculul temporar dispare, jucatorul e adus inapoi; nimic nu intra in garaj sau in proprietati. */
    public void tdEnd(UUID u, String status, boolean notify) {
        TestDriveBook.Td td = book.end(u.toString(), System.currentTimeMillis(), status);
        removeBar(u);
        tdReturn.remove(u.toString());
        JsonObject spec = new JsonObject();
        spec.addProperty("player", u.toString());
        ModLink.call("td.end", spec);
        Player p = Bukkit.getPlayer(u);
        if (p != null && notify && td != null) {
            NotifyApi.send(p, NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Test drive terminat", "Vehiculul a fost returnat. Daca ti-a placut, il poti cumpara.");
            JsonObject o = new JsonObject();
            o.addProperty("left", 0);
            res(p, "td", true, "Test drive terminat.", o);
        }
    }

    private void tickFast() {
        long now = System.currentTimeMillis();
        for (TestDriveBook.Td t : book.expire(now)) {
            UUID u = UUID.fromString(t.player);
            tdEndAfterExpire(u);
        }
        for (Map.Entry<UUID, BossBar> en : new HashMap<>(bars).entrySet()) {
            TestDriveBook.Td td = book.get(en.getKey().toString());
            if (td == null) {
                removeBar(en.getKey());
                continue;
            }
            long left = TestDriveBook.remainingMs(td, now);
            long total = Math.max(1, td.endsAt - td.startedAt);
            en.getValue().setProgress(Math.max(0, Math.min(1, left / (double) total)));
            en.getValue().setTitle("Test drive: " + (left / 60000) + ":" + String.format("%02d", (left / 1000) % 60) + " ramas");
            en.getValue().setColor(left < 30_000 ? BarColor.RED : BarColor.YELLOW);
        }
    }

    private void tdEndAfterExpire(UUID u) {
        removeBar(u);
        tdReturn.remove(u.toString());
        JsonObject spec = new JsonObject();
        spec.addProperty("player", u.toString());
        ModLink.call("td.end", spec);
        Player p = Bukkit.getPlayer(u);
        if (p != null) {
            NotifyApi.send(p, NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Test drive terminat", "Timpul a expirat: vehiculul a fost returnat.");
            JsonObject o = new JsonObject();
            o.addProperty("left", 0);
            res(p, "td", true, "Timpul a expirat. Vehiculul a fost returnat.", o);
        }
    }

    private void tickSlow() {
        try {
            restock();
            processContracts();
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("FLOWCITY AUTO tick: " + ex);
        }
        store.save();
    }

    // ------------------------------------------------------------------ utilitare pentru admin / tuning

    boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.auto.admin");
    }

    public AutoStore store() {
        return store;
    }

    public YamlConfiguration config() {
        return cfg;
    }

    public Map<String, VehCaps> capsMap() {
        return caps;
    }

    public void sendTo(Player p, String action, JsonObject o) {
        send(p, action, o);
    }
}
