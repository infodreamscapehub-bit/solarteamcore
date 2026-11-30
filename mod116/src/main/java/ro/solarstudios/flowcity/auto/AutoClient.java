package ro.solarstudios.flowcity.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "auto" (dealer premium): doar afiseaza; pretul final, stocul si conditiile sunt decise de server. */
public final class AutoClient extends JsonClientModule {
    private static AutoClient instance;

    static JsonObject data;
    static JsonObject quote;
    static JsonObject contracts;
    static JsonObject admin;
    static String msg = "";
    static boolean msgOk;
    static long msgAt;
    static JsonObject receipt;
    /** ms ramase la test drive (momentul local al primirii + durata). */
    static long tdEnd;
    static long quoteAt;

    private AutoClient() {
        on("open", d -> {
            data = d;
            quote = null;
            receipt = null;
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof DealershipScreen)) mc.setScreen(new DealershipScreen());
        });
        on("state", d -> {
            if (data == null) return;
            for (String k : new String[] {"money", "bank", "card", "owned", "contracts"}) if (d.has(k)) data.add(k, d.get(k));
            if (d.has("stocks")) {
                JsonObject st = d.getAsJsonObject("stocks");
                for (JsonElement e : arr(data, "vehicles")) {
                    JsonObject v = e.getAsJsonObject();
                    String key = s(v, "key");
                    if (st.has(key)) v.add("stock", st.get(key));
                }
            }
        });
        on("quote", d -> {
            quote = d;
            quoteAt = System.currentTimeMillis();
        });
        on("res", d -> {
            msg = s(d, "msg");
            msgOk = b(d, "ok");
            msgAt = System.currentTimeMillis();
            String act = s(d, "act");
            if ("buy".equals(act) && msgOk && d.has("receipt")) receipt = d;
            if ("td".equals(act) && msgOk && d.has("left")) {
                long left = (long) d(d, "left");
                tdEnd = left > 0 ? System.currentTimeMillis() + left : 0;
                if (left > 0) Minecraft.getInstance().setScreen(null);
            }
        });
        on("contracts", d -> contracts = d);
        on("adm", d -> admin = d);
        on("adm.res", d -> {
            msg = s(d, "msg");
            msgOk = true;
            msgAt = System.currentTimeMillis();
        });
    }

    @Override
    public String id() {
        return "auto";
    }

    public static void register() {
        instance = new AutoClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }

    static JsonArray arr(JsonObject o, String k) {
        JsonElement e = o == null ? null : o.get(k);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    static JsonObject obj(JsonObject o, String k) {
        JsonElement e = o == null ? null : o.get(k);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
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
        Minecraft.getInstance().setScreen(new AutoAdminScreen());
    }
}
