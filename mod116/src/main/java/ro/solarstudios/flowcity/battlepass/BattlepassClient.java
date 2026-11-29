package ro.solarstudios.flowcity.battlepass;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.compat.RegisterKeyMappingsEvent;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Battlepass (client): primeste starea de la server (nivel, obiective, recompense) si deschide meniul cu tasta B. */
public final class BattlepassClient extends JsonClientModule {
    private static BattlepassClient instance;
    public static KeyBinding openKey;

    static boolean enabled = true;
    static boolean running = true;
    static boolean premium;
    static boolean premiumBuyable = true;
    static boolean isAdmin;
    static double premiumCost;
    static String season = "";
    static String seasonEnd = "";
    static long xp;
    static int per = 100;
    static int max = 30;
    static int lv;
    static int seasonNo;
    static int claimable;
    static final List<String> badges = new ArrayList<>();
    static final List<String> purchases = new ArrayList<>();
    /** Animatii: nivel nou (pentru stea si ecran), recompensa rara tocmai luata. */
    static long levelUpAt;
    static int levelUpTo;
    static long rareAt;
    static String rareLabel = "";
    static String rareRarity = "RARE";
    static boolean stateSeen;
    /** Cinematica Level Up venita de la server: interval de niveluri, nivel special (configurat), momentul. */
    static long luAt;
    static int luFrom;
    static int luTo;
    static int luSpecial;
    static String status = "PUBLISHED";
    static boolean preview;
    static boolean visible = true;
    static String seasonId = "";
    static String descr = "";
    static String theme = "aurora";
    static int endsInDays = -1;
    static long dailyReset;
    static long weeklyReset;
    static long stateAt;
    static final List<String> benefits = new ArrayList<>();
    static final List<Integer> special = new ArrayList<>();
    static final List<SeasonRow> seasonRows = new ArrayList<>();

    static final class SeasonRow {
        String id = "";
        int no;
        String name = "";
        String status = "";
        boolean current;
        int levels;
        String end = "";
        String theme = "aurora";
        int myLevel;
        boolean myPremium;
        int myClaimed;
    }
    static long lastAsk;

    static final class Obj {
        String period;
        String label;
        String type = "";
        String cat = "daily";
        long n;
        long t;
        int xp;
        boolean done;
    }

    static final class Reward {
        int lv;
        String free = "";
        String premium = "";
        boolean freeClaimed;
        boolean premiumClaimed;
        boolean freeRare;
        boolean premiumRare;
        String freeRarity = "COMMON";
        String premiumRarity = "COMMON";
        String freeType = "";
        String premiumType = "";
        String freeMat = "";
        String premiumMat = "";
        String freeDescr = "";
        String premiumDescr = "";
        double freeAmount;
        double premiumAmount;
    }

    /** Datele editorului de administrare. */
    static final class Mission {
        String id = "";
        String type = "";
        String job = "";
        long target = 1;
        int xp;
        String label = "";
    }

    static final class AdminSeason {
        String id = "";
        String name = "";
        String descr = "";
        String start = "";
        String end = "";
        int levels = 30;
        int xpPerLevel = 100;
        double premiumCost;
        boolean enabled = true;
        boolean running = true;
        String status = "PUBLISHED";
        String theme = "aurora";
        String special = "";
        String benefits = "";
    }
    static final List<String> auditRows = new ArrayList<>();

    static final class PRow {
        String uuid = "";
        String name = "";
        long xp;
        int lv;
        boolean premium;
        String free = "";
        String prem = "";
        final List<String> purchases = new ArrayList<>();
    }

    static final List<PRow> adminPlayers = new ArrayList<>();
    static int adminPlayersTotal;
    static int adminPlayersPage;
    static boolean canEdit = true;
    static boolean canPlayers;
    static boolean canXp;
    static boolean canPremium;
    static final AdminSeason adminSeason = new AdminSeason();
    static final List<Reward> adminRewards = new ArrayList<>();
    static final List<Mission> adminDaily = new ArrayList<>();
    static final List<Mission> adminWeekly = new ArrayList<>();
    static boolean adminLoaded;

    static final List<Obj> objectives = new ArrayList<>();
    static final List<Reward> rewards = new ArrayList<>();

    private BattlepassClient() {
        on("state", d -> {
            enabled = bool(d, "enabled", true);
            running = bool(d, "running", true);
            premium = bool(d, "premium", false);
            premiumBuyable = bool(d, "premiumBuyable", true);
            premiumCost = num(d, "premiumCost", 0);
            isAdmin = bool(d, "admin", false);
            season = str(d, "season", "");
            seasonEnd = str(d, "seasonEnd", "");
            xp = (long) num(d, "xp", 0);
            per = Math.max(1, integer(d, "per", 100));
            max = integer(d, "max", 30);
            int old = lv;
            lv = integer(d, "level", 0);
            seasonNo = integer(d, "seasonNo", 0);
            status = str(d, "status", "PUBLISHED");
            preview = bool(d, "preview", false);
            visible = bool(d, "visible", true);
            seasonId = str(d, "seasonId", "");
            descr = str(d, "descr", "");
            theme = str(d, "theme", "aurora");
            endsInDays = integer(d, "endsInDays", -1);
            dailyReset = (long) num(d, "dailyReset", 0);
            weeklyReset = (long) num(d, "weeklyReset", 0);
            stateAt = System.currentTimeMillis();
            benefits.clear();
            special.clear();
            seasonRows.clear();
            if (d.has("benefits") && d.get("benefits").isJsonArray()) for (JsonElement e : d.getAsJsonArray("benefits")) benefits.add(e.getAsString());
            if (d.has("special") && d.get("special").isJsonArray()) for (JsonElement e : d.getAsJsonArray("special")) special.add(e.getAsInt());
            if (d.has("seasons") && d.get("seasons").isJsonArray()) {
                for (JsonElement e : d.getAsJsonArray("seasons")) {
                    if (!e.isJsonObject()) continue;
                    JsonObject o = e.getAsJsonObject();
                    SeasonRow r = new SeasonRow();
                    r.id = str(o, "id", "");
                    r.no = integer(o, "no", 0);
                    r.name = str(o, "name", "");
                    r.status = str(o, "status", "");
                    r.current = bool(o, "current", false);
                    r.levels = integer(o, "levels", 30);
                    r.end = str(o, "end", "");
                    r.theme = str(o, "theme", "aurora");
                    r.myLevel = integer(o, "myLevel", 0);
                    r.myPremium = bool(o, "myPremium", false);
                    r.myClaimed = integer(o, "myClaimed", 0);
                    seasonRows.add(r);
                }
            }
            claimable = integer(d, "claimable", 0);
            if (stateSeen && lv > old && !preview) {
                levelUpAt = System.currentTimeMillis();
                levelUpTo = lv;
            }
            stateSeen = true;
            badges.clear();
            purchases.clear();
            if (d.has("badges") && d.get("badges").isJsonArray()) for (JsonElement e : d.getAsJsonArray("badges")) badges.add(e.getAsString());
            if (d.has("purchases") && d.get("purchases").isJsonArray()) for (JsonElement e : d.getAsJsonArray("purchases")) purchases.add(e.getAsString());
            objectives.clear();
            rewards.clear();
            if (d.has("objectives") && d.get("objectives").isJsonArray()) {
                for (JsonElement e : d.getAsJsonArray("objectives")) {
                    if (!e.isJsonObject()) continue;
                    JsonObject o = e.getAsJsonObject();
                    Obj x = new Obj();
                    x.period = str(o, "p", "daily");
                    x.cat = str(o, "cat", x.period);
                    x.label = str(o, "label", "?");
                    x.type = str(o, "type", "");
                    x.n = (long) num(o, "n", 0);
                    x.t = Math.max(1, (long) num(o, "t", 1));
                    x.xp = integer(o, "xp", 0);
                    x.done = bool(o, "done", false);
                    objectives.add(x);
                }
            }
            if (d.has("rewards") && d.get("rewards").isJsonArray()) {
                JsonArray a = d.getAsJsonArray("rewards");
                for (JsonElement e : a) {
                    if (!e.isJsonObject()) continue;
                    JsonObject o = e.getAsJsonObject();
                    Reward r = new Reward();
                    r.lv = integer(o, "l", 0);
                    r.free = str(o, "free", "");
                    r.premium = str(o, "premium", "");
                    r.freeClaimed = bool(o, "freeClaimed", false);
                    r.premiumClaimed = bool(o, "premiumClaimed", false);
                    r.freeRare = bool(o, "freeRare", false);
                    r.premiumRare = bool(o, "premiumRare", false);
                    r.freeRarity = str(o, "freeRarity", "COMMON");
                    r.premiumRarity = str(o, "premiumRarity", "COMMON");
                    r.freeType = str(o, "freeType", "");
                    r.premiumType = str(o, "premiumType", "");
                    r.freeMat = str(o, "freeMat", "");
                    r.premiumMat = str(o, "premiumMat", "");
                    r.freeDescr = str(o, "freeDescr", "");
                    r.premiumDescr = str(o, "premiumDescr", "");
                    r.freeAmount = num(o, "freeAmount", 0);
                    r.premiumAmount = num(o, "premiumAmount", 0);
                    rewards.add(r);
                }
            }
        });
        on("levelup", d -> {
            if (preview) return;
            luFrom = integer(d, "from", 0);
            luTo = integer(d, "to", 0);
            luSpecial = 0;
            if (d.has("special") && d.get("special").isJsonArray()) {
                for (JsonElement e : d.getAsJsonArray("special")) luSpecial = Math.max(luSpecial, e.getAsInt());
            }
            luAt = System.currentTimeMillis();
        });
        on("claimed", d -> {
            if (bool(d, "rare", false)) {
                rareAt = System.currentTimeMillis();
                rareLabel = str(d, "label", "");
                rareRarity = str(d, "rarity", "RARE");
            }
        });
        on("admin_players", d -> {
            adminPlayers.clear();
            adminPlayersTotal = integer(d, "total", 0);
            adminPlayersPage = integer(d, "page", 0);
            if (d.has("rows") && d.get("rows").isJsonArray()) {
                for (JsonElement e : d.getAsJsonArray("rows")) {
                    if (!e.isJsonObject()) continue;
                    JsonObject o = e.getAsJsonObject();
                    PRow r = new PRow();
                    r.uuid = str(o, "uuid", "");
                    r.name = str(o, "name", "?");
                    r.xp = (long) num(o, "xp", 0);
                    r.lv = integer(o, "level", 0);
                    r.premium = bool(o, "premium", false);
                    r.free = str(o, "claimedFreeList", "");
                    r.prem = str(o, "claimedPremiumList", "");
                    if (o.has("purchases") && o.get("purchases").isJsonArray()) {
                        for (JsonElement pe : o.getAsJsonArray("purchases")) r.purchases.add(pe.getAsString());
                    }
                    adminPlayers.add(r);
                }
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof BattlepassAdminScreen) ((BattlepassAdminScreen) mc.screen).refreshed();
        });
        on("admin", d -> {
            canEdit = bool(d, "canEdit", true);
            canPlayers = bool(d, "canPlayers", false);
            canXp = bool(d, "canXp", false);
            canPremium = bool(d, "canPremium", false);
            if (d.has("season") && d.get("season").isJsonObject()) {
                JsonObject o = d.getAsJsonObject("season");
                adminSeason.id = str(o, "id", "");
                adminSeason.name = str(o, "name", "");
                adminSeason.descr = str(o, "descr", "");
                adminSeason.start = str(o, "start", "");
                adminSeason.end = str(o, "end", "");
                adminSeason.levels = integer(o, "levels", 30);
                adminSeason.xpPerLevel = integer(o, "xpPerLevel", 100);
                adminSeason.premiumCost = num(o, "premiumCost", 0);
                adminSeason.enabled = bool(o, "enabled", true);
                adminSeason.running = bool(o, "running", true);
                adminSeason.status = str(o, "status", "PUBLISHED");
                adminSeason.theme = str(o, "theme", "aurora");
                adminSeason.special = str(o, "special", "");
                adminSeason.benefits = str(o, "benefits", "");
            }
            auditRows.clear();
            if (d.has("audit") && d.get("audit").isJsonArray()) for (JsonElement e : d.getAsJsonArray("audit")) auditRows.add(e.getAsString());
            adminRewards.clear();
            if (d.has("rewards") && d.get("rewards").isJsonArray()) {
                for (JsonElement e : d.getAsJsonArray("rewards")) {
                    if (!e.isJsonObject()) continue;
                    JsonObject o = e.getAsJsonObject();
                    Reward r = new Reward();
                    r.lv = integer(o, "level", 0);
                    r.free = str(o, "free", "");
                    r.premium = str(o, "premium", "");
                    r.freeRarity = str(o, "freeRarity", "COMMON");
                    r.premiumRarity = str(o, "premiumRarity", "COMMON");
                    adminRewards.add(r);
                }
            }
            readMissions(d, "daily", adminDaily);
            readMissions(d, "weekly", adminWeekly);
            adminLoaded = true;
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof BattlepassAdminScreen) ((BattlepassAdminScreen) mc.screen).refreshed();
        });
    }

    private void readMissions(JsonObject d, String key, List<Mission> out) {
        out.clear();
        if (!d.has(key) || !d.get(key).isJsonArray()) return;
        for (JsonElement e : d.getAsJsonArray(key)) {
            if (!e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            Mission m = new Mission();
            m.id = str(o, "id", "");
            m.type = str(o, "type", "");
            m.job = str(o, "job", "");
            m.target = (long) num(o, "target", 1);
            m.xp = integer(o, "xp", 0);
            m.label = str(o, "label", "");
            out.add(m);
        }
    }

    @Override
    public String id() {
        return "battlepass";
    }

    public static void register() {
        instance = new BattlepassClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new BpKeyEvents()); MinecraftForge.EVENT_BUS.register(new BattlepassHud.BpHudEvents());
    }

    public static void registerKeys(RegisterKeyMappingsEvent e) {
        openKey = new KeyBinding("key.flowcity.battlepass", GLFW.GLFW_KEY_B, "key.categories.flowcity");
        e.register(openKey);
    }

    static void claim(int level, String track) {
        JsonObject o = new JsonObject();
        o.addProperty("level", level);
        o.addProperty("track", track);
        if (instance != null) instance.send("claim", o);
    }

    static void buyPremium() {
        JsonObject o = new JsonObject();
        o.addProperty("confirm", true);
        if (instance != null) instance.send("buyPremium", o);
    }

    static void requestPreview(int level, boolean premium) {
        JsonObject o = new JsonObject();
        o.addProperty("level", level);
        o.addProperty("premium", premium);
        if (instance != null) instance.send("preview", o);
    }

    static void claimPending() {
        if (instance != null) instance.send("claimAll", new JsonObject());
    }

    /** Deschide editorul Battle Pass din FAdmin. */
    public static void openAdmin() {
        requestAdmin();
        net.minecraft.client.Minecraft.getInstance().setScreen(new BattlepassAdminScreen());
    }

    static void requestPlayers(String q, int page) {
        JsonObject o = new JsonObject();
        o.addProperty("q", q == null ? "" : q);
        o.addProperty("page", Math.max(0, page));
        if (instance != null) instance.send("admin_players", o);
    }

    static void requestAdmin() {
        if (instance != null) instance.send("admin", new JsonObject());
    }

    /** Trimite o actiune de administrare catre server. */
    static void action(String name, JsonObject o) {
        if (instance != null) instance.send(name, o);
    }

    public static void refresh() {
        if (instance != null) instance.send("open", new JsonObject());
    }

    public static final class BpKeyEvents {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || openKey == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            long now = System.currentTimeMillis();
            if (now - lastAsk > 90_000L) {
                lastAsk = now;
                refresh();
            }
            while (openKey.consumeClick()) {
                if (mc.screen != null) continue;
                refresh();
                mc.setScreen(new BattlepassScreen());
            }
        }
    }
}
