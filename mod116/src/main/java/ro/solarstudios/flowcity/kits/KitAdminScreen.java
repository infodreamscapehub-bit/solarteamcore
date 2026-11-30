package ro.solarstudios.flowcity.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.item.ItemStack;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FAdmin > KIT MANAGEMENT: creeaza / editeaza / sterge kituri, itemi DIN REGISTRUL REAL (cautare), cantitati, cooldown, acces (permisiune, joburi,
 * grade MDT, UUID-uri), bani, activare, resetare cooldown cu motiv, istoric si previzualizare live. Serverul valideaza totul la salvare
 * (un id care nu exista in registre nu se poate salva).
 */
public final class KitAdminScreen extends FScreen {
    private static final int W = 780;
    private static final int H = 450;
    private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM HH:mm");
    private static final String[] CAT = {"general", "department", "special"};
    private static final String[] CAT_L = {"GENERAL", "DEPARTAMENT", "SPECIAL"};
    private static final String[] RAR = {"common", "rare", "epic", "legendary"};
    private static final String[] RAR_L = {"COMUN", "RAR", "EPIC", "LEGENDAR"};
    private static final String[] CD = {"ONCE", "HOURS", "DAILY", "WEEKLY"};
    private static final String[] CD_L = {"O DATĂ", "ORE", "ZILNIC", "SĂPT."};
    private static final String[] FULL = {"", "store", "deny"};
    private static final String[] FULL_L = {"IMPLICIT", "DEPOZIT", "REFUZ"};
    private static final String[] TYPES = {"ITEM", "GUN", "AMMO", "ATTACH", "FCITEM"};
    private static final String[] TYPE_L = {"ITEM", "ARMĂ", "MUNIȚIE", "ATAȘAMENT", "FLOWCITY"};

    private int scroll;
    private JsonObject edit;
    private boolean creating;
    private boolean adding;
    private boolean hist;
    private int addType;
    private int itemScroll;
    private long lastSearch;
    private String lastQ = "\u0000";

    public KitAdminScreen() {
        super("Kit Management", W, H);
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
    }

    private static void a(JsonObject o, String k, String v) {
        o.addProperty(k, v);
    }

    // ------------------------------------------------------------------ incarcare in formular

    private void load(JsonObject kit, boolean isNew) {
        edit = new JsonParserCopy().copy(kit);
        creating = isNew;
        adding = false;
        itemScroll = 0;
        setText("id", KitClient.s(kit, "id"));
        setText("name", KitClient.s(kit, "name"));
        setText("desc", KitClient.s(kit, "desc"));
        setText("perm", KitClient.s(kit, "permission"));
        setText("jobs", join(KitClient.arr(kit, "jobs")));
        setText("rmin", String.valueOf((int) KitClient.d(kit, "rankMin")));
        setText("rmax", String.valueOf((int) KitClient.d(kit, "rankMax")));
        setText("lmin", String.valueOf((int) KitClient.d(kit, "minLevel")));
        setText("lmax", String.valueOf((int) KitClient.d(kit, "maxLevel")));
        setText("money", String.valueOf((int) KitClient.d(kit, "money")));
        setText("icon", KitClient.s(kit, "icon"));
        setText("uuids", join(KitClient.arr(kit, "uuids")));
        setText("hours", String.valueOf((int) KitClient.d(kit, "hours")));
        setText("hour", String.valueOf((int) KitClient.d(kit, "resetHour")));
        setText("wday", String.valueOf((int) KitClient.d(kit, "weekday")));
    }

    private static String join(JsonArray a) {
        StringBuilder b = new StringBuilder();
        for (JsonElement e : a) b.append(b.length() > 0 ? "," : "").append(e.getAsString());
        return b.toString();
    }

    private static JsonArray split(String s) {
        JsonArray a = new JsonArray();
        for (String p : s.split("[,; ]+")) if (!p.trim().isEmpty()) a.add(new com.google.gson.JsonPrimitive(p.trim()));
        return a;
    }

    private static int num(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Citeste formularul in obiectul de editare (clientul nu valideaza: serverul o face). */
    private JsonObject collect() {
        JsonObject o = new JsonParserCopy().copy(edit);
        a(o, "id", creating ? text("id").trim().toLowerCase().replaceAll("[^a-z0-9_]", "_") : KitClient.s(edit, "id"));
        a(o, "name", text("name"));
        a(o, "desc", text("desc"));
        a(o, "permission", text("perm").trim());
        o.add("jobs", split(text("jobs").toLowerCase()));
        o.addProperty("rankMin", num(text("rmin"), 0));
        o.addProperty("rankMax", num(text("rmax"), 0));
        o.addProperty("minLevel", num(text("lmin"), 0));
        o.addProperty("maxLevel", num(text("lmax"), 0));
        o.addProperty("money", num(text("money"), 0));
        a(o, "icon", text("icon").trim());
        o.add("uuids", split(text("uuids")));
        o.addProperty("hours", num(text("hours"), 24));
        o.addProperty("resetHour", num(text("hour"), 0));
        o.addProperty("weekday", num(text("wday"), 1));
        return o;
    }

    private static JsonObject blank() {
        JsonObject k = new JsonObject();
        k.addProperty("id", "");
        k.addProperty("name", "Kit nou");
        k.addProperty("desc", "");
        k.addProperty("category", "general");
        k.addProperty("rarity", "common");
        k.addProperty("cd", "HOURS");
        k.addProperty("hours", 24);
        k.addProperty("enabled", true);
        k.addProperty("requireId", false);
        k.addProperty("fullInventory", "");
        k.add("items", new JsonArray());
        k.add("jobs", new JsonArray());
        k.add("uuids", new JsonArray());
        return k;
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = KitUi.CYAN;
        top(g, "KIT MANAGEMENT", "Kituri, iteme din registrul real, cooldown, acces, istoric", mx, my);
        JsonObject adm = KitClient.admin;
        if (adm == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        if (!KitClient.b(adm, "modOk")) t(g, "Serverul de moduri nu răspunde: nu pot verifica itemele.", 300, 44, 6.6f, FTheme.WARN);
        list(g, adm, mx, my);
        if (edit == null) {
            FUi.empty(g, "layers", "Alege un kit sau creează unul nou", "Itemele se aleg doar din registrul real al serverului.", 400, 230, 320);
        } else {
            editor(g, mx, my);
            if (hist) history(g, 556, 62, 206, 340);
            else preview(g, 556, 62, 206, mx, my);
            if (adding) addPanel(g, mx, my);
        }
        if (!KitClient.msg.isEmpty() && System.currentTimeMillis() - KitClient.msgAt < 8000) {
            t(g, clip(KitClient.msg, W - 40, 7.2f, true), 18, H - 6, 7.2f, KitClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
        drawModal(g, "Ștergi kitul?", "Kitul dispare pentru toți. Istoricul revendicărilor rămâne.", "ȘTERGE", "RENUNȚĂ", true, mx, my);
    }

    private void list(GuiGraphics g, JsonObject adm, int mx, int my) {
        btn(g, "ka-new", "+ KIT NOU", null, 18, 58, 100, 20, FUi.PRIMARY, true, mx, my, () -> load(blank(), true));
        btn(g, "ka-all", "ISTORIC", null, 124, 58, 84, 20, hist ? FUi.PRIMARY : FUi.GHOST, true, mx, my, () -> {
            hist = !hist;
            if (hist && edit != null) histReq(KitClient.s(edit, "id"), "");
        });
        JsonArray ks = KitClient.arr(adm, "kits");
        int rows = 15;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ks.size() - rows)));
        for (int r = 0; r < rows && scroll + r < ks.size(); r++) {
            final JsonObject k = ks.get(scroll + r).getAsJsonObject();
            float y = 84 + r * 24;
            boolean on = edit != null && !creating && KitClient.s(k, "id").equals(KitClient.s(edit, "id"));
            Gfx.rrect(g, 18, y, 190, 22, 7f, on ? FTheme.alpha(KitUi.CYAN, 52) : FTheme.BG2);
            Gfx.disc(g, 29, y + 11, 3f, KitClient.b(k, "enabled") ? FTheme.OK : FTheme.FAINT);
            t(g, clip(KitClient.s(k, "name"), 120, 7.2f, true), 38, y + 14, 7.2f, KitClient.b(k, "enabled") ? FTheme.TEXT : FTheme.FAINT);
            if (!KitClient.s(k, "unavailable").isEmpty()) tr(g, "INDISP.", 202, y + 14, 5.6f, FTheme.WARN);
            else tr(g, KitClient.s(k, "category").substring(0, 3).toUpperCase(), 202, y + 14, 5.6f, FTheme.FAINT);
            hit(18, (int) y, 190, 22, () -> {
                load(k, false);
                if (hist) histReq(KitClient.s(k, "id"), "");
            });
        }
        FUi.scrollbar(g, 210, 84, rows * 24, ks.size() * 24, rows * 24, scroll * 24);
    }

    private static void histReq(String kit, String player) {
        JsonObject b = new JsonObject();
        b.addProperty("kit", kit);
        b.addProperty("player", player);
        KitClient.post("adm.history", b);
    }

    private void editor(GuiGraphics g, int mx, int my) {
        float x = 226;
        float y = 58;
        t(g, "ID", x, y + 6, 5.8f, FTheme.FAINT);
        if (creating) input(g, "id", "ex. police_cadet", x, y + 10, 92, 18, 32, mx, my);
        else {
            Gfx.rrect(g, x, y + 10, 92, 18, 9, FTheme.BG2);
            t(g, clip(KitClient.s(edit, "id"), 80, 6.8f, true), x + 8, y + 22, 6.8f, FTheme.MUTED);
        }
        t(g, "NUME", x + 100, y + 6, 5.8f, FTheme.FAINT);
        input(g, "name", "Nume", x + 100, y + 10, 130, 18, 40, mx, my);
        t(g, "ICONIȚĂ (id item)", x + 238, y + 6, 5.8f, FTheme.FAINT);
        input(g, "icon", "minecraft:bread", x + 238, y + 10, 84, 18, 40, mx, my);
        t(g, "DESCRIERE", x, y + 38, 5.8f, FTheme.FAINT);
        input(g, "desc", "Descriere scurtă", x, y + 42, 322, 18, 120, mx, my);

        float cx = x;
        for (int i = 0; i < CAT.length; i++) {
            final String v = CAT[i];
            cx += chipAt(g, "ka-c" + i, CAT_L[i], cx, y + 68, 16, v.equals(KitClient.s(edit, "category")), mx, my, () -> a(edit, "category", v));
        }
        cx = x;
        for (int i = 0; i < RAR.length; i++) {
            final String v = RAR[i];
            cx += chipAt(g, "ka-r" + i, RAR_L[i], cx, y + 88, 16, v.equals(KitClient.s(edit, "rarity")), mx, my, () -> a(edit, "rarity", v));
        }
        cx = x;
        t(g, "COOLDOWN", x, y + 116, 5.8f, FTheme.FAINT);
        for (int i = 0; i < CD.length; i++) {
            final String v = CD[i];
            cx += chipAt(g, "ka-d" + i, CD_L[i], cx, y + 120, 16, v.equals(KitClient.s(edit, "cd")), mx, my, () -> a(edit, "cd", v));
        }
        String cd = KitClient.s(edit, "cd");
        if ("HOURS".equals(cd)) {
            t(g, "ORE", cx + 4, y + 132, 5.8f, FTheme.FAINT);
            input(g, "hours", "24", cx + 22, y + 119, 44, 18, 4, mx, my);
        } else if ("DAILY".equals(cd) || "WEEKLY".equals(cd)) {
            t(g, "ORA", cx + 4, y + 132, 5.8f, FTheme.FAINT);
            input(g, "hour", "6", cx + 22, y + 119, 34, 18, 2, mx, my);
            if ("WEEKLY".equals(cd)) {
                t(g, "ZIUA (1=lu)", cx + 62, y + 132, 5.8f, FTheme.FAINT);
                input(g, "wday", "1", cx + 100, y + 119, 30, 18, 1, mx, my);
            }
        }
        t(g, "PERMISIUNE", x, y + 150, 5.8f, FTheme.FAINT);
        input(g, "perm", "flowcity.kit.ems", x, y + 154, 150, 18, 60, mx, my);
        t(g, "JOBURI (virgulă)", x + 158, y + 150, 5.8f, FTheme.FAINT);
        input(g, "jobs", "farmer,taxi", x + 158, y + 154, 164, 18, 60, mx, my);
        t(g, "GRAD MDT min / max", x, y + 182, 5.8f, FTheme.FAINT);
        input(g, "rmin", "0", x, y + 186, 40, 18, 1, mx, my);
        input(g, "rmax", "0", x + 46, y + 186, 40, 18, 1, mx, my);
        t(g, "NIVEL JOB min / max", x + 100, y + 182, 5.8f, FTheme.FAINT);
        input(g, "lmin", "0", x + 100, y + 186, 40, 18, 3, mx, my);
        input(g, "lmax", "0", x + 146, y + 186, 40, 18, 3, mx, my);
        t(g, "BANI (lei)", x + 200, y + 182, 5.8f, FTheme.FAINT);
        input(g, "money", "0", x + 200, y + 186, 80, 18, 8, mx, my);
        t(g, "UUID-URI AUTORIZATE (gol = oricine)", x, y + 214, 5.8f, FTheme.FAINT);
        input(g, "uuids", "uuid, uuid...", x, y + 218, 322, 18, 200, mx, my);
        t(g, "INVENTAR PLIN", x, y + 246, 5.8f, FTheme.FAINT);
        cx = x;
        for (int i = 0; i < FULL.length; i++) {
            final String v = FULL[i];
            cx += chipAt(g, "ka-f" + i, FULL_L[i], cx, y + 250, 16, v.equals(KitClient.s(edit, "fullInventory")), mx, my, () -> a(edit, "fullInventory", v));
        }
        boolean en = KitClient.b(edit, "enabled");
        t(g, "ACTIV", x + 200, y + 262, 5.8f, FTheme.FAINT);
        FUi.toggle(g, "ka-en", x + 226, y + 249, en, mx, my);
        hit((int) x + 224, (int) y + 247, 38, 22, () -> edit.addProperty("enabled", !KitClient.b(edit, "enabled")));
        boolean rid = KitClient.b(edit, "requireId");
        t(g, "CERE ID", x + 270, y + 262, 5.8f, FTheme.FAINT);
        FUi.toggle(g, "ka-rid", x + 296, y + 249, rid, mx, my);
        hit((int) x + 294, (int) y + 247, 38, 22, () -> edit.addProperty("requireId", !KitClient.b(edit, "requireId")));

        // iteme
        float iy = y + 278;
        t(g, "ITEME (" + KitClient.arr(edit, "items").size() + ")", x, iy, 5.8f, FTheme.FAINT);
        btn(g, "ka-add", "+ ADAUGĂ", null, x + 250, iy - 10, 72, 16, FUi.SOFT, true, mx, my, () -> {
            adding = true;
            lastQ = "\u0000";
            setText("q", "");
            KitClient.search = null;
        });
        JsonArray its = KitClient.arr(edit, "items");
        int vis = 3;
        itemScroll = Math.max(0, Math.min(itemScroll, Math.max(0, its.size() - vis)));
        for (int r = 0; r < vis && itemScroll + r < its.size(); r++) {
            final int idx = itemScroll + r;
            final JsonObject row = its.get(idx).getAsJsonObject();
            float ry = iy + 4 + r * 19;
            Gfx.rrect(g, x, ry, 322, 17, 6, FTheme.BG2);
            ItemStack st = KitClient.stack(row);
            if (!st.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 4, ry + 0.5f, 0);
                g.pose().scale(0.9f, 0.9f, 1f);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
            }
            t(g, clip(KitClient.s(row, "type").substring(0, 1) + " · " + KitClient.s(row, "id"), 190, 6.4f, true), x + 22, ry + 11.4f, 6.4f, st.isEmpty() ? FTheme.WARN : FTheme.TEXT);
            iconBtn(g, "ka-m" + idx, "minus", x + 232, ry + 1, 15, false, mx, my, () -> bump(row, -step(row)));
            tc(g, String.valueOf((int) KitClient.d(row, "count")), x + 262, ry + 11.4f, 6.8f, FTheme.TEXT);
            iconBtn(g, "ka-p" + idx, "plus", x + 277, ry + 1, 15, false, mx, my, () -> bump(row, step(row)));
            iconBtn(g, "ka-x" + idx, "close", x + 300, ry + 1, 15, false, mx, my, () -> {
                JsonArray n = new JsonArray();
                for (int i = 0; i < KitClient.arr(edit, "items").size(); i++) if (i != idx) n.add(KitClient.arr(edit, "items").get(i));
                edit.add("items", n);
            });
        }
        // actiuni
        btn(g, "ka-save", creating ? "CREEAZĂ KITUL" : "SALVEAZĂ", null, x, H - 40, 110, 22, FUi.PRIMARY, true, mx, my, this::save);
        if (!creating) btn(g, "ka-del", "ȘTERGE", null, x + 118, H - 40, 84, 22, FUi.DANGER, true, mx, my, () -> openModal(() -> {
            JsonObject b = new JsonObject();
            b.addProperty("id", KitClient.s(edit, "id"));
            KitClient.post("adm.delete", b);
            edit = null;
        }));
        if (!creating) {
            input(g, "rp", "jucător / UUID", 556, H - 70, 100, 18, 36, mx, my);
            input(g, "rr", "motiv (obligatoriu)", 660, H - 70, 102, 18, 60, mx, my);
            btn(g, "ka-reset", "RESETEAZĂ COOLDOWN", null, 556, H - 46, 206, 20, FUi.SOFT, true, mx, my, () -> {
                JsonObject b = new JsonObject();
                b.addProperty("player", text("rp"));
                b.addProperty("kit", KitClient.s(edit, "id"));
                b.addProperty("reason", text("rr"));
                KitClient.post("adm.reset", b);
            });
        }
    }

    private static int step(JsonObject row) {
        String t = KitClient.s(row, "type");
        return "AMMO".equals(t) ? 10 : 1;
    }

    private static void bump(JsonObject row, int d) {
        int c = (int) KitClient.d(row, "count") + d;
        row.addProperty("count", Math.max(1, Math.min(2304, c)));
    }

    private void save() {
        JsonObject b = new JsonObject();
        b.add("kit", collect());
        b.addProperty("create", creating);
        KitClient.post("adm.save", b);
        if (creating) creating = false;
    }

    // ------------------------------------------------------------------ cautare in registrul real

    private void addPanel(GuiGraphics g, int mx, int my) {
        float x = 226;
        float y = 80;
        float w = 322;
        float h = 330;
        hit(0, 0, W, H, () -> {});
        Gfx.rrect(g, x - 4, y - 4, w + 8, h + 8, 12, FTheme.LINE);
        Gfx.rrect(g, x - 3, y - 3, w + 6, h + 6, 11, FTheme.BG);
        tx(g, "ADAUGĂ DIN REGISTRUL REAL", x + 8, y + 14, 8.4f, FTheme.TEXT);
        iconBtn(g, "ka-sx", "close", x + w - 24, y + 4, 16, false, mx, my, () -> adding = false);
        float cx = x + 8;
        for (int i = 0; i < TYPES.length; i++) {
            final int n = i;
            cx += chipAt(g, "ka-t" + i, TYPE_L[i], cx, y + 24, 16, addType == i, mx, my, () -> {
                addType = n;
                lastQ = "\u0000";
                KitClient.search = null;
            });
        }
        input(g, "q", "caută după nume sau id", x + 8, y + 46, w - 16, 18, 40, mx, my);
        String q = text("q");
        long now = System.currentTimeMillis();
        if (!q.equals(lastQ) && now - lastSearch > 250) {
            lastQ = q;
            lastSearch = now;
            JsonObject b = new JsonObject();
            b.addProperty("q", q);
            b.addProperty("type", TYPES[addType]);
            KitClient.post("adm.search", b);
        }
        JsonObject s = KitClient.search;
        if (s == null) {
            t(g, "Se caută...", x + 10, y + 86, 7f, FTheme.MUTED);
            return;
        }
        JsonArray rows = KitClient.arr(s, "rows");
        if (rows.size() == 0) t(g, "Nimic găsit în registru.", x + 10, y + 86, 7f, FTheme.MUTED);
        for (int r = 0; r < 12 && r < rows.size(); r++) {
            final JsonObject row = rows.get(r).getAsJsonObject();
            float ry = y + 72 + r * 21;
            JsonObject probe = new JsonObject();
            probe.addProperty("type", TYPES[addType]);
            probe.addProperty("id", KitClient.s(row, "id"));
            ItemStack st = KitClient.stack(probe);
            boolean hov = inr(mx, my, x + 6, ry, w - 12, 19);
            Gfx.rrect(g, x + 6, ry, w - 12, 19, 6, hov ? FTheme.PANEL_HI : FTheme.BG2);
            if (!st.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 10, ry + 1.5f, 0);
                g.pose().scale(0.9f, 0.9f, 1f);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
            }
            t(g, clip(KitClient.s(row, "name"), 130, 6.8f, true), x + 30, ry + 12.6f, 6.8f, FTheme.TEXT);
            tr(g, clip(KitClient.s(row, "id"), 140, 5.8f, true), x + w - 12, ry + 12.4f, 5.8f, FTheme.FAINT);
            hit((int) x + 6, (int) ry, (int) w - 12, 19, () -> {
                JsonObject n = new JsonObject();
                n.addProperty("type", TYPES[addType]);
                n.addProperty("id", KitClient.s(row, "id"));
                n.addProperty("count", "AMMO".equals(TYPES[addType]) ? 30 : 1);
                if ("GUN".equals(TYPES[addType])) n.addProperty("ammo", -1);
                JsonArray cur = KitClient.arr(edit, "items");
                cur.add(n);
                edit.add("items", cur);
                adding = false;
            });
        }
        if (TYPES[addType].equals("ITEM")) {
            btn(g, "ka-bp", "+ RUCSAC (mică/medie/mare)", null, x + 8, y + h - 26, 160, 18, FUi.GHOST, true, mx, my, () -> {
                JsonObject n = new JsonObject();
                n.addProperty("type", "ITEM");
                n.addProperty("id", "@backpack.small");
                n.addProperty("count", 1);
                JsonArray cur = KitClient.arr(edit, "items");
                cur.add(n);
                edit.add("items", cur);
                adding = false;
            });
        }
    }

    // ------------------------------------------------------------------ previzualizare live + istoric

    private void preview(GuiGraphics g, float x, float y, float w, int mx, int my) {
        Gfx.rrect(g, x, y, w, 244, 10, FTheme.BG2);
        JsonObject k = collect();
        String rar = KitClient.s(k, "rarity");
        int rc = KitUi.rarityColor(rar);
        t(g, "PREVIZUALIZARE LIVE", x + 10, y + 13, 5.8f, FTheme.FAINT);
        Gfx.disc(g, x + 30, y + 44, 18, KitUi.a(rc, 50), KitUi.a(rc, 0), 0, 0);
        ItemStack ic = KitClient.iconOf(k);
        if (!ic.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x + 14, y + 28, 0);
            g.pose().scale(2f, 2f, 1f);
            g.renderItem(ic, 0, 0);
            g.pose().popPose();
        }
        tx(g, clip(KitClient.s(k, "name"), w - 70, 8.8f, true), x + 56, y + 38, 8.8f, FTheme.TEXT);
        pill(g, KitUi.rarityLabel(rar), x + 56, y + 44, rc);
        t(g, clip(KitClient.s(k, "desc"), w - 20, 6.2f, true), x + 10, y + 72, 6.2f, FTheme.MUTED);
        JsonArray its = KitClient.arr(k, "items");
        for (int i = 0; i < its.size() && i < 8; i++) {
            JsonObject r = its.get(i).getAsJsonObject();
            ItemStack st = KitClient.stack(r);
            float ry = y + 82 + i * 18;
            if (!st.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 10, ry, 0);
                g.pose().scale(0.85f, 0.85f, 1f);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
            }
            t(g, clip((int) KitClient.d(r, "count") + "× " + KitClient.nameOf(r), w - 40, 6.4f, true), x + 28, ry + 10.6f, 6.4f, st.isEmpty() ? FTheme.WARN : FTheme.TEXT);
        }
        if (its.size() > 8) t(g, "+" + (its.size() - 8) + " alte", x + 10, y + 82 + 8 * 18 + 6, 6f, FTheme.MUTED);
        int money = (int) KitClient.d(k, "money");
        if (money > 0) tx(g, "+ " + FScreen.num(money) + " lei", x + 10, y + 236, 7f, FTheme.GOLD);
    }

    private void history(GuiGraphics g, float x, float y, float w, float h) {
        Gfx.rrect(g, x, y, w, h, 10, FTheme.BG2);
        t(g, "ISTORIC (cele mai noi)", x + 10, y + 13, 5.8f, FTheme.FAINT);
        JsonObject hs = KitClient.history;
        if (hs == null) {
            t(g, "Se încarcă...", x + 10, y + 30, 7f, FTheme.MUTED);
            return;
        }
        JsonArray rows = KitClient.arr(hs, "rows");
        if (rows.size() == 0) t(g, "Nicio înregistrare.", x + 10, y + 30, 7f, FTheme.MUTED);
        for (int i = 0; i < rows.size() && i < 19; i++) {
            JsonObject r = rows.get(i).getAsJsonObject();
            float ry = y + 24 + i * 16.4f;
            String st = KitClient.s(r, "status");
            int c = "DELIVERED".equals(st) || "COLLECTED".equals(st) ? FTheme.OK : "STORED".equals(st) ? FTheme.WARN : "RESET".equals(st) ? KitUi.CYAN : FTheme.MUTED;
            t(g, DATE.format(new Date((long) KitClient.d(r, "ts"))), x + 8, ry + 8, 5.4f, FTheme.FAINT);
            t(g, clip(KitClient.s(r, "name"), 60, 6f, true), x + 50, ry + 8, 6f, FTheme.TEXT);
            tr(g, st, x + w - 8, ry + 8, 5.6f, c);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx > ox + 226 * sc && mx < ox + 548 * sc && my > oy + 330 * sc) itemScroll -= (int) Math.signum(delta);
        else scroll -= (int) Math.signum(delta);
        return true;
    }

    /** Copie profunda simpla a unui JsonObject (editarea nu atinge starea primita de la server pana la salvare). */
    private static final class JsonParserCopy {
        JsonObject copy(JsonObject o) {
            return new com.google.gson.JsonParser().parse(o.toString()).getAsJsonObject();
        }
    }
}
