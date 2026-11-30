package ro.solarstudios.flowcity.bridge.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Definitia unui kit (configurabila din FAdmin). Fara Bukkit, ca sa fie testabila. */
public final class KitDef {
    public static final String GENERAL = "general";
    public static final String DEPARTMENT = "department";
    public static final String SPECIAL = "special";
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{2,32}");

    /** Tipul de cooldown. */
    public enum Cd { ONCE, HOURS, DAILY, WEEKLY }

    public String id = "";
    public String name = "";
    public String desc = "";
    public String category = GENERAL;
    /** Iconita kitului: "namespace:path" sau "@backpack.small|medium|large"; gol = primul item din kit. */
    public String icon = "";
    public boolean enabled = true;
    /** common | rare | epic | legendary (efect special la revendicare). */
    public String rarity = "common";
    public int order = 100;
    public List<KitItem> items = new ArrayList<>();
    public int money;

    public Cd cd = Cd.HOURS;
    /** Cd.HOURS: ore intre revendicari. */
    public int hours = 24;
    /** Cd.DAILY / Cd.WEEKLY: ora fixa de resetare (0-23, timpul serverului). */
    public int resetHour;
    /** Cd.WEEKLY: ziua de resetare, 1 = luni ... 7 = duminica. */
    public int weekday = 1;

    /** Permisiunea necesara (LuckPerms); gol = oricine. */
    public String permission = "";
    /** Joburi FlowCity Jobs acceptate (gol = oricare). */
    public List<String> jobs = new ArrayList<>();
    /** Nivel profesional minim/maxim la jobul curent (0 = fara limita). */
    public int minLevel;
    public int maxLevel;
    /** Gradul MDT (politie): minim/maxim (0 = fara limita; cand e setat, jucatorul trebuie sa fie ofiter). */
    public int rankMin;
    public int rankMax;
    /** Doar aceste UUID-uri (ex. kitul fondatorului); gol = fara restrictie. */
    public List<String> uuids = new ArrayList<>();
    /** Cere un ID FlowCity (jucatorul a intrat si a primit numar permanent). */
    public boolean requireId;
    /** "store" (depozit de revendicare) / "deny" / "" = valoarea globala din kits.yml. */
    public String fullInventory = "";

    // ---- constructori fluenti (folositi de KitDefaults)
    public KitDef money(int m) {
        this.money = m;
        return this;
    }

    public KitDef reset(int hour) {
        this.resetHour = hour;
        return this;
    }

    public KitDef rank(int min, int max) {
        this.rankMin = min;
        this.rankMax = max;
        return this;
    }

    public KitDef job(String j) {
        this.jobs.add(j);
        return this;
    }

    public KitDef rarity(String r) {
        this.rarity = r;
        return this;
    }

    public KitDef requireId() {
        this.requireId = true;
        return this;
    }

    public static boolean validId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    public static String normId(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }

    /** Corecteaza valorile nesigure (limite, enum-uri); nu arunca. */
    public void sanitize() {
        id = normId(id);
        if (name == null || name.trim().isEmpty()) name = id;
        if (desc == null) desc = "";
        if (name.length() > 40) name = name.substring(0, 40);
        if (desc.length() > 120) desc = desc.substring(0, 120);
        if (!GENERAL.equals(category) && !DEPARTMENT.equals(category) && !SPECIAL.equals(category)) category = GENERAL;
        String r = rarity == null ? "" : rarity.toLowerCase(Locale.ROOT);
        rarity = "rare".equals(r) || "epic".equals(r) || "legendary".equals(r) ? r : "common";
        if (cd == null) cd = Cd.HOURS;
        hours = Math.max(1, Math.min(24 * 365, hours));
        resetHour = Math.max(0, Math.min(23, resetHour));
        weekday = Math.max(1, Math.min(7, weekday));
        money = Math.max(0, Math.min(10_000_000, money));
        minLevel = Math.max(0, minLevel);
        maxLevel = Math.max(0, maxLevel);
        rankMin = Math.max(0, rankMin);
        rankMax = Math.max(0, rankMax);
        if (permission == null) permission = "";
        if (icon == null) icon = "";
        if (fullInventory == null) fullInventory = "";
        if (!"store".equals(fullInventory) && !"deny".equals(fullInventory)) fullInventory = "";
        if (items == null) items = new ArrayList<>();
        for (KitItem k : items) k.clamp();
        if (items.size() > 40) items = new ArrayList<>(items.subList(0, 40));
        if (jobs == null) jobs = new ArrayList<>();
        if (uuids == null) uuids = new ArrayList<>();
    }

    /** null = valid; altfel motivul. */
    public String problem() {
        if (!validId(id)) return "ID invalid (litere mici, cifre si _, 2-32 caractere).";
        if (items.isEmpty() && money <= 0) return "Kitul nu are nimic de oferit (adauga itemi sau bani).";
        for (KitItem k : items) if (k.id.isEmpty()) return "Rand fara item.";
        for (String u : uuids) {
            try {
                UUID.fromString(u);
            } catch (IllegalArgumentException e) {
                return "UUID invalid: " + u;
            }
        }
        return null;
    }

    /** Continutul care se livreaza (si se pastreaza in depozit, ca editarile ulterioare sa nu-l schimbe). */
    public Bundle bundle() {
        Bundle b = new Bundle();
        b.kit = id;
        b.name = name;
        for (KitItem k : items) {
            KitItem c = new KitItem(k.type, k.id, k.count);
            c.ammo = k.ammo;
            b.items.add(c);
        }
        b.money = money;
        return b;
    }

    /** Un continut de livrat. */
    public static final class Bundle {
        public String kit = "";
        public String name = "";
        public List<KitItem> items = new ArrayList<>();
        public int money;

        public JsonObject toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("kit", kit);
            o.addProperty("name", name);
            o.addProperty("money", money);
            JsonArray a = new JsonArray();
            for (KitItem k : items) a.add(k.toJson());
            o.add("items", a);
            return o;
        }

        public static Bundle fromJson(JsonObject o) {
            Bundle b = new Bundle();
            b.kit = o.has("kit") ? o.get("kit").getAsString() : "";
            b.name = o.has("name") ? o.get("name").getAsString() : b.kit;
            b.money = o.has("money") ? o.get("money").getAsInt() : 0;
            if (o.has("items")) for (JsonElement e : o.getAsJsonArray("items")) if (e.isJsonObject()) b.items.add(KitItem.fromJson(e.getAsJsonObject()));
            return b;
        }
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("name", name);
        o.addProperty("desc", desc);
        o.addProperty("category", category);
        o.addProperty("icon", icon);
        o.addProperty("enabled", enabled);
        o.addProperty("rarity", rarity);
        o.addProperty("order", order);
        o.addProperty("money", money);
        o.addProperty("cd", cd.name());
        o.addProperty("hours", hours);
        o.addProperty("resetHour", resetHour);
        o.addProperty("weekday", weekday);
        o.addProperty("permission", permission);
        o.addProperty("minLevel", minLevel);
        o.addProperty("maxLevel", maxLevel);
        o.addProperty("rankMin", rankMin);
        o.addProperty("rankMax", rankMax);
        o.addProperty("requireId", requireId);
        o.addProperty("fullInventory", fullInventory);
        JsonArray it = new JsonArray();
        for (KitItem k : items) it.add(k.toJson());
        o.add("items", it);
        JsonArray j = new JsonArray();
        for (String s : jobs) j.add(new com.google.gson.JsonPrimitive(s));
        o.add("jobs", j);
        JsonArray u = new JsonArray();
        for (String s : uuids) u.add(new com.google.gson.JsonPrimitive(s));
        o.add("uuids", u);
        return o;
    }

    public static KitDef fromJson(JsonObject o) {
        KitDef d = new KitDef();
        d.id = str(o, "id", "");
        d.name = str(o, "name", "");
        d.desc = str(o, "desc", "");
        d.category = str(o, "category", GENERAL);
        d.icon = str(o, "icon", "");
        d.enabled = !o.has("enabled") || o.get("enabled").getAsBoolean();
        d.rarity = str(o, "rarity", "common");
        d.order = num(o, "order", 100);
        d.money = num(o, "money", 0);
        try {
            d.cd = Cd.valueOf(str(o, "cd", "HOURS").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            d.cd = Cd.HOURS;
        }
        d.hours = num(o, "hours", 24);
        d.resetHour = num(o, "resetHour", 0);
        d.weekday = num(o, "weekday", 1);
        d.permission = str(o, "permission", "");
        d.minLevel = num(o, "minLevel", 0);
        d.maxLevel = num(o, "maxLevel", 0);
        d.rankMin = num(o, "rankMin", 0);
        d.rankMax = num(o, "rankMax", 0);
        d.requireId = o.has("requireId") && o.get("requireId").getAsBoolean();
        d.fullInventory = str(o, "fullInventory", "");
        if (o.has("items")) for (JsonElement e : o.getAsJsonArray("items")) if (e.isJsonObject()) d.items.add(KitItem.fromJson(e.getAsJsonObject()));
        if (o.has("jobs")) for (JsonElement e : o.getAsJsonArray("jobs")) d.jobs.add(e.getAsString().toLowerCase(Locale.ROOT));
        if (o.has("uuids")) for (JsonElement e : o.getAsJsonArray("uuids")) d.uuids.add(e.getAsString());
        d.sanitize();
        return d;
    }

    private static String str(JsonObject o, String k, String def) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def;
    }

    private static int num(JsonObject o, String k, int def) {
        try {
            return o.has(k) && !o.get(k).isJsonNull() ? (int) Math.round(o.get(k).getAsDouble()) : def;
        } catch (RuntimeException e) {
            return def;
        }
    }
}
