package ro.solarstudios.flowcity.store;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "store": catalog, cos, chitanta si administrare. Stocul, preturile si cerintele de documente sunt decise doar de server. */
public final class StoreClient extends JsonClientModule {
    private static StoreClient instance;

    static JsonObject catalog;
    static JsonObject receipt;
    static JsonObject admin;
    static String msg = "";
    static boolean msgOk;
    static long msgAt;
    /** Cosul (id produs -> cantitate); se goleste la deschiderea altui magazin. */
    static final Map<String, Integer> cart = new LinkedHashMap<>();
    static String cartStore = "";

    private StoreClient() {
        on("open", d -> {
            catalog = d;
            String id = str(d.getAsJsonObject("store"), "id", "");
            if (!id.equals(cartStore)) {
                cart.clear();
                cartStore = id;
                receipt = null;
            }
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof StoreScreen)) mc.setScreen(new StoreScreen());
        });
        on("result", d -> {
            msg = str(d, "msg", "");
            msgOk = bool(d, "ok", false);
            msgAt = System.currentTimeMillis();
        });
        on("receipt", d -> {
            receipt = d;
            cart.clear();
        });
        on("adm", d -> admin = d);
    }

    @Override
    public String id() {
        return "store";
    }

    public static void register() {
        instance = new StoreClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }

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

    /** Apelat din FAdmin. */
    public static void openAdmin() {
        admin = null;
        post("adm.get", null);
        Minecraft.getInstance().setScreen(new StoreAdminScreen());
    }

    static void checkout() {
        JsonArray lines = new JsonArray();
        for (Map.Entry<String, Integer> e : cart.entrySet()) {
            JsonObject l = new JsonObject();
            l.addProperty("id", e.getKey());
            l.addProperty("qty", e.getValue());
            lines.add(l);
        }
        JsonObject o = new JsonObject();
        o.add("lines", lines);
        post("checkout", o);
    }

    static void restock(String product, int qty) {
        JsonObject o = new JsonObject();
        o.addProperty("product", product);
        o.addProperty("qty", qty);
        post("restock", o);
    }

    static void price(String product, double price) {
        JsonObject o = new JsonObject();
        o.addProperty("product", product);
        o.addProperty("price", price);
        post("price", o);
    }

    static void payout(double amount) {
        JsonObject o = new JsonObject();
        o.addProperty("amount", amount);
        post("payout", o);
    }

    static void adm(String store, String op, String k1, String v1, String k2, String v2, String k3, String v3) {
        JsonObject o = new JsonObject();
        o.addProperty("store", store);
        o.addProperty("op", op);
        if (k1 != null) put(o, k1, v1);
        if (k2 != null) put(o, k2, v2);
        if (k3 != null) put(o, k3, v3);
        post("adm.op", o);
    }

    private static void put(JsonObject o, String k, String v) {
        if ("true".equals(v) || "false".equals(v)) o.addProperty(k, Boolean.parseBoolean(v));
        else {
            try {
                o.addProperty(k, Double.parseDouble(v));
            } catch (NumberFormatException e) {
                o.addProperty(k, v);
            }
        }
    }
}
