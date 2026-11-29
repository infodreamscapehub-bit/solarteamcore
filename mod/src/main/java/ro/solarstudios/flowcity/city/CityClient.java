package ro.solarstudios.flowcity.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "city": terminal Servicii, Wallet, examen, verificare MDT si administrare FAdmin. Serverul decide totul. */
public final class CityClient extends JsonClientModule {
    private static CityClient instance;

    private CityClient() {
        on("state", d -> {
            CityState.applyState(d);
            if (bool(d, "open", false)) {
                Minecraft mc = Minecraft.getInstance();
                if (!(mc.screen instanceof CityScreen)) mc.setScreen(new CityScreen());
            }
        });
        on("result", d -> CityState.message(bool(d, "ok", false), str(d, "msg", "")));
        on("exam", d -> {
            CityState.exam = d;
            CityState.examResult = null;
            Minecraft.getInstance().setScreen(new ExamScreen());
        });
        on("exam.result", d -> CityState.examResult = d);
        on("route", d -> CityState.route = d);
        on("show", d -> Minecraft.getInstance().setScreen(new DocCardScreen(CityState.doc(d))));
        on("verify.result", CityState::applyVerify);
        on("adm", CityState::applyAdmin);
    }

    @Override
    public String id() {
        return "city";
    }

    /** Apelat din ClientInit.register(). */
    public static void register() {
        instance = new CityClient();
        ClientModules.register(instance);
    }

    static void post(String action, JsonObject body) {
        if (instance != null) instance.send(action, body == null ? new JsonObject() : body);
    }

    public static void openTerminal() {
        post("open", null);
    }

    public static void openWallet() {
        post("wallet.get", null);
        Minecraft.getInstance().setScreen(new WalletScreen());
    }

    public static void openVerify() {
        CityState.verify.clear();
        Minecraft.getInstance().setScreen(new CityVerifyScreen());
    }

    /** Apelat din FAdmin: cere datele si deschide ecranul. */
    public static void openAdmin() {
        post("adm.get", null);
        Minecraft.getInstance().setScreen(new CityAdminScreen());
    }

    static void apply(String type, String kind, String pay) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.addProperty("kind", kind);
        o.addProperty("pay", pay);
        post("apply", o);
    }

    static void app(String action, String appId) {
        JsonObject o = new JsonObject();
        o.addProperty("app", appId);
        post(action, o);
    }

    static void show(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        post("show", o);
    }

    static void verify(String q) {
        JsonObject o = new JsonObject();
        o.addProperty("q", q);
        post("verify", o);
    }

    static void submitExam(String appId, int[] answers) {
        JsonObject o = new JsonObject();
        o.addProperty("app", appId);
        JsonArray a = new JsonArray();
        for (int v : answers) a.add(v);
        o.add("answers", a);
        post("exam.submit", o);
    }
}
