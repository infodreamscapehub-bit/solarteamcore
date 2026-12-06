package ro.solarstudios.flowcity.notify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "notify": toast-uri la primire, istoric, contor de necitite. */
public final class NotifyClient extends JsonClientModule {
    private static NotifyClient instance;

    private NotifyClient() {
        on("push", d -> {
            NotifyState.Item it = parse(d);
            boolean upd = bool(d, "upd", false);
            if (it.id > 0) {
                NotifyState.history.removeIf(o -> o.id == it.id);
            }
            if (it.id > 0 || !upd) NotifyState.history.add(0, it);
            while (NotifyState.history.size() > 100) NotifyState.history.remove(NotifyState.history.size() - 1);
            if (it.id > 0) NotifyState.unread = Math.max(NotifyState.unread + (upd ? 0 : 1), integer(d, "unread", 0));
            if (!bool(d, "quiet", false)) {
                NotifyManager.show(it.cat, it.prio, it.title, it.text, str(d, "key", ""), it.cnt, it.id, it.actLabel, it.actKind, upd, str(d, "sound", ""));
            }
        });
        on("unread", d -> {
            NotifyState.unread = integer(d, "n", 0);
            if (NotifyState.unread > 0 && !NotifyState.announced) {
                NotifyManager.show("INFO", -1, "Notificari", "Ai " + NotifyState.unread + " necitite. Apasa N.", "unread", 1, 0, "", "", false, "");
            }
            NotifyState.announced = true;
        });
        on("history", d -> {
            NotifyState.history.clear();
            if (d.has("items") && d.get("items").isJsonArray()) {
                JsonArray arr = d.getAsJsonArray("items");
                for (JsonElement e : arr) if (e.isJsonObject()) NotifyState.history.add(parse(e.getAsJsonObject()));
            }
            NotifyState.unread = 0;
            Minecraft mc = Minecraft.getInstance();
            if (bool(d, "open", false) && !(mc.screen instanceof NotifyScreen)) mc.setScreen(new NotifyScreen());
        });
        on("catalog", d -> NotifyCatalog.apply(d));
        on("prefs", d -> {
            if (d.has("prefs") && d.get("prefs").isJsonObject()) NotifyPrefsState.apply(d.getAsJsonObject("prefs"));
        });
        on("open", d -> openTarget(str(d, "target", "")));
        on("url", d -> {
            String u = str(d, "url", "");
            if (u.startsWith("https://") || u.startsWith("http://")) {
                Minecraft.getInstance().keyboardHandler.setClipboard(u);
                NotifyManager.show("INFO", -1, "Link copiat", "Lipește linkul în browser (Ctrl+V).", "url", 1, 0, "", "", false, "");
            }
        });
        on("adm", d -> NotifyAdminState.apply(d));
    }

    /** Interfetele pe care serverul are voie sa le ceara clientului (lista alba din NotifyAction.OPEN_TARGETS). */
    private static void openTarget(String t) {
        Minecraft mc = Minecraft.getInstance();
        if (t.startsWith("app:")) {
            ro.solarstudios.flowcity.phone.PhoneScreen.openFor(t.substring(4));
            return;
        }
        switch (t) {
            case "battlepass":
                ro.solarstudios.flowcity.battlepass.BattlepassClient.refresh();
                mc.setScreen(new ro.solarstudios.flowcity.battlepass.BattlepassScreen());
                break;
            case "fjobs":
                ro.solarstudios.flowcity.fjobs.FJobsClient.open();
                break;
            case "gps":
                mc.setScreen(new ro.solarstudios.flowcity.gps.WorldMapScreen());
                break;
            case "phone":
                mc.setScreen(new ro.solarstudios.flowcity.phone.PhoneScreen());
                break;
            default:
                break;
        }
    }

    public static void act(long id) {
        if (instance == null || id <= 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        instance.send("act", o);
        for (NotifyState.Item it : NotifyState.history) if (it.id == id && !it.read) {
            it.read = true;
            NotifyState.unread = Math.max(0, NotifyState.unread - 1);
        }
    }

    public static void markRead(long id) {
        if (instance == null || id <= 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        instance.send("markRead", o);
        for (NotifyState.Item it : NotifyState.history) if (it.id == id && !it.read) {
            it.read = true;
            NotifyState.unread = Math.max(0, NotifyState.unread - 1);
        }
    }

    public static void markAll() {
        if (instance == null) return;
        instance.send("markAll", new JsonObject());
        for (NotifyState.Item it : NotifyState.history) it.read = true;
        NotifyState.unread = 0;
    }

    public static void savePrefs() {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.add("prefs", NotifyPrefsState.toJson());
        instance.send("prefs.set", o);
    }

    public static void requestPrefs() {
        if (instance == null) return;
        instance.send("prefs.get", new JsonObject());
    }

    public static void adminSend(String action, JsonObject body) {
        if (instance == null) return;
        instance.send(action, body == null ? new JsonObject() : body);
    }

    private static NotifyState.Item parse(JsonObject d) {
        NotifyState.Item it = new NotifyState.Item();
        it.id = lng(d, "id", 0);
        it.type = str(d, "t", "INFO");
        it.title = str(d, "title", "");
        it.text = str(d, "text", "");
        it.ts = lng(d, "ts", 0);
        it.read = bool(d, "read", false);
        it.app = str(d, "app", "");
        it.cat = str(d, "cat", NotifyCatalog.legacy(it.type).id);
        it.prio = NotifyCatalog.prioOf(str(d, "pr", "NORMAL"));
        it.cnt = Math.max(1, integer(d, "cnt", 1));
        it.actLabel = str(d, "actLabel", "");
        it.actKind = str(d, "actKind", "");
        return it;
    }

    @Override
    public String id() {
        return "notify";
    }

    @Override
    public void onLogout() {
        NotifyState.reset();
        NotifyManager.clear();
        NotifyPrefsState.reset();
    }

    /** Apelat din ClientInit.register(). */
    public static void register() {
        instance = new NotifyClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new NotifyToasts());
        MinecraftForge.EVENT_BUS.register(new NotifyKeys.Events());
    }

    public static void requestHistory(boolean open) {
        if (instance == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("open", open);
        instance.send("history", o);
    }

    public static void clearAll() {
        if (instance == null) return;
        instance.send("clear", new JsonObject());
        NotifyState.history.clear();
        NotifyState.unread = 0;
    }
}
