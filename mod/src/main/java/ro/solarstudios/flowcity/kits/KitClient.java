package ro.solarstudios.flowcity.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "kits": doar afiseaza. Accesul, cooldown-ul, inventarul si livrarea sunt decise de server; clientul trimite doar "claim" + un ID de operatiune. */
public final class KitClient extends JsonClientModule {
    private static KitClient instance;

    static JsonObject data;
    static JsonObject admin;
    static JsonObject history;
    static JsonObject search;
    /** Momentul local al primirii starii (cooldown-urile numara de aici in jos). */
    static long dataAt;
    static String msg = "";
    static boolean msgOk;
    static long msgAt;
    /** Ultimul rezultat de revendicare (pentru animatie). */
    static JsonObject lastResult;
    static long resultAt;
    /** Operatiune in curs: blocheaza click-urile repetate pana vine raspunsul. */
    static String pendingOp = "";
    static long pendingAt;

    private KitClient() {
        on("open", d -> {
            data = d;
            dataAt = System.currentTimeMillis();
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof KitScreen)) mc.setScreen(new KitScreen());
        });
        on("state", d -> {
            data = d;
            dataAt = System.currentTimeMillis();
        });
        on("result", d -> {
            lastResult = d;
            resultAt = System.currentTimeMillis();
            pendingOp = "";
            msg = s(d, "msg");
            msgOk = b(d, "ok");
            msgAt = resultAt;
        });
        on("adm.state", d -> admin = d);
        on("adm.result", d -> {
            msg = s(d, "msg");
            msgOk = b(d, "ok");
            msgAt = System.currentTimeMillis();
        });
        on("adm.history", d -> history = d);
        on("adm.search", d -> search = d);
    }

    @Override
    public String id() {
        return "kits";
    }

    public static void register() {
        instance = new KitClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }

    /** Apelat din FAdmin. */
    public static void openAdmin() {
        admin = null;
        history = null;
        post("adm.get", null);
        Minecraft.getInstance().setScreen(new KitAdminScreen());
    }

    static void claim(String kit) {
        long now = System.currentTimeMillis();
        if (!pendingOp.isEmpty() && now - pendingAt < 4000) return; // un singur click pana vine raspunsul
        pendingOp = UUID.randomUUID().toString();
        pendingAt = now;
        JsonObject b = new JsonObject();
        b.addProperty("kit", kit);
        b.addProperty("op", pendingOp);
        post("claim", b);
    }

    static boolean busy() {
        return !pendingOp.isEmpty() && System.currentTimeMillis() - pendingAt < 4000;
    }

    // ------------------------------------------------------------------ JSON

    static JsonArray arr(JsonObject o, String k) {
        JsonElement e = o == null ? null : o.get(k);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    static String s(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    static double d(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : 0;
    }

    static boolean b(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() && o.get(k).getAsBoolean();
    }

    // ------------------------------------------------------------------ iconite reale

    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id.trim().toLowerCase(Locale.ROOT));
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return null;
        Item it = ForgeRegistries.ITEMS.getValue(rl);
        return it == null || it == Items.AIR ? null : it;
    }

    private static Item backpack(String token) {
        String size = token.substring(token.indexOf('.') + 1).toLowerCase(Locale.ROOT);
        ResourceLocation best = null;
        for (ResourceLocation k : ForgeRegistries.ITEMS.getKeys()) {
            if (k.getNamespace().contains("backpack") && k.getPath().contains(size) && (best == null || k.compareTo(best) < 0)) best = k;
        }
        return best == null ? null : item(best.toString());
    }

    /** Stiva reala pentru un rand de kit (arma/munitia/atasamentul TaCZ primesc eticheta lor, ca sa apara modelul corect). Goala daca nu exista in registrul clientului. */
    static ItemStack stack(JsonObject row) {
        String type = s(row, "type").toUpperCase(Locale.ROOT);
        String id = s(row, "id");
        String key = type + ":" + id;
        ItemStack c = CACHE.get(key);
        if (c != null) return c;
        ItemStack st = ItemStack.EMPTY;
        if (id.startsWith("@backpack.")) {
            Item it = backpack(id);
            if (it != null) st = new ItemStack(it);
        } else if ("FCITEM".equals(type)) {
            // item FlowCity cu serial: iconita e itemul modului cu acelasi id (radio, catuse, bodycam...)
            Item it = item(ro.solarstudios.flowcity.FlowCity.MODID + ":" + id);
            if (it != null) st = new ItemStack(it);
        } else if ("GUN".equals(type) || "AMMO".equals(type) || "ATTACH".equals(type)) {
            Item it = item("GUN".equals(type) ? "tacz:modern_kinetic_gun" : "AMMO".equals(type) ? "tacz:ammo" : "tacz:attachment");
            if (it != null) {
                st = new ItemStack(it);
                st.getOrCreateTag().putString("GUN".equals(type) ? "GunId" : "AMMO".equals(type) ? "AmmoId" : "AttachmentId", id);
            }
        } else {
            Item it = item(id);
            if (it != null) st = new ItemStack(it);
        }
        // doar rezultatele valide se tin in cache (registrul clientului nu se schimba in timpul jocului)
        CACHE.put(key, st);
        return st;
    }

    static String nameOf(JsonObject row) {
        ItemStack st = stack(row);
        if (!st.isEmpty()) return st.getHoverName().getString();
        String id = s(row, "id");
        return id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    /** Iconita kitului: prima arma/item din kit daca iconita e a TaCZ, altfel iconita aleasa. */
    static ItemStack iconOf(JsonObject kit) {
        String icon = s(kit, "icon");
        JsonArray its = arr(kit, "items");
        if (icon.startsWith("tacz:")) {
            for (JsonElement e : its) {
                JsonObject r = e.getAsJsonObject();
                if ("GUN".equalsIgnoreCase(s(r, "type"))) return stack(r);
            }
        }
        if (!icon.isEmpty()) {
            JsonObject r = new JsonObject();
            r.addProperty("type", "ITEM");
            r.addProperty("id", icon);
            ItemStack st = stack(r);
            if (!st.isEmpty()) return st;
        }
        if (its.size() > 0) return stack(its.get(0).getAsJsonObject());
        return ItemStack.EMPTY;
    }

    static String time(long ms) {
        if (ms < 0) return "";
        long s = Math.max(0, ms / 1000);
        long d = s / 86400;
        long h = (s % 86400) / 3600;
        long m = (s % 3600) / 60;
        if (d > 0) return d + "z " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + (s % 60) + "s";
        return s + "s";
    }
}
