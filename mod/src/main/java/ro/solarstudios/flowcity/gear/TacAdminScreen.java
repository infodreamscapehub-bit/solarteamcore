package ro.solarstudios.flowcity.gear;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.FlowCity;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;

/**
 * FAdmin > TACTICAL GEAR: lista vestelor cu previzualizare, acces (grad MDT, permisiuni, joburi), activare, distribuire catre
 * un jucator, protectie/uzura/TaCZ pe categorii si istoricul distribuirii. Clientul doar trimite cereri; serverul valideaza.
 */
public final class TacAdminScreen extends FScreen {
    private static final int W = 780;
    private static final int H = 450;
    private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM HH:mm");
    private static final String[] TABS = {"VESTE", "PROTECȚIE", "ISTORIC"};
    private static final int AMBER = 0xFFE0A93A;

    private int tab;
    private int scroll;
    private int histScroll;
    private String sel = "";
    private boolean selEnabled = true;
    private boolean wearOn = true;
    private boolean taczOn = true;
    private int loadedVer = -1;
    private int formFor = -1;

    public TacAdminScreen() {
        super("Tactical Gear", W, H);
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
    }

    private static TacCatalog.Vest cat(String id) {
        for (TacCatalog.Vest v : TacCatalog.VESTS) if (v.id().equals(id)) return v;
        return null;
    }

    private static ItemStack stack(String id) {
        var it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(FlowCity.MODID, id));
        return it == null ? ItemStack.EMPTY : new ItemStack(it);
    }

    private JsonObject cfg(String id) {
        for (var e : TacClient.arr(TacClient.state, "vests")) if (TacClient.s(e.getAsJsonObject(), "id").equals(id)) return e.getAsJsonObject();
        return null;
    }

    private static String n(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    private static double dbl(String s, double def) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private void selectVest(String id) {
        sel = id;
        JsonObject c = cfg(id);
        selEnabled = c == null || TacClient.b(c, "enabled");
        setText("rank", c == null ? "0" : String.valueOf((int) TacClient.d(c, "minRank")));
        setText("perms", TacClient.s(c, "perms"));
        setText("jobs", TacClient.s(c, "jobs"));
    }

    /** Incarca formularele din starea serverului cand soseste una noua. */
    private void sync() {
        JsonObject st = TacClient.state;
        if (st == null || loadedVer == TacClient.version) return;
        loadedVer = TacClient.version;
        JsonArray ts = TacClient.arr(st, "tiers");
        for (int i = 0; i < ts.size() && i < 4; i++) {
            JsonObject t = ts.get(i).getAsJsonObject();
            setText("d" + i, n(TacClient.d(t, "defense")));
            setText("t" + i, n(TacClient.d(t, "toughness")));
            setText("k" + i, n(TacClient.d(t, "knockback")));
            setText("u" + i, n(TacClient.d(t, "durability")));
            setText("b" + i, n(TacClient.d(t, "bullet")));
        }
        setText("ws", n(TacClient.d(st, "wearStart")));
        setText("wm", n(TacClient.d(st, "wearMin")));
        setText("wd", n(TacClient.d(st, "wearDiv")));
        wearOn = TacClient.b(st, "wearOn");
        taczOn = TacClient.b(st, "taczOn");
        if (!sel.isEmpty()) selectVest(sel);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = AMBER;
        top(g, "TACTICAL GEAR", "Veste, acces pe grad/permisiune/job, protecție, uzură, distribuire", mx, my);
        if (TacClient.state == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        sync();
        float cx = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            cx += chipAt(g, "tg-tab" + i, TABS[i], cx, 56, 16, tab == i, mx, my, () -> tab = ti);
        }
        if (tab == 0) vests(g, mx, my);
        else if (tab == 1) protection(g, mx, my);
        else history(g);
        if (!TacClient.msg.isEmpty() && System.currentTimeMillis() - TacClient.msgAt < 8000) {
            t(g, clip(TacClient.msg, W - 40, 7.2f, true), 18, H - 6, 7.2f, TacClient.msgOk ? FTheme.OK : FTheme.DANGER);
        }
    }

    // ------------------------------------------------------------------ veste

    private void vests(GuiGraphics g, int mx, int my) {
        JsonArray vs = TacClient.arr(TacClient.state, "vests");
        int rows = 14;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, vs.size() - rows)));
        for (int r = 0; r < rows && scroll + r < vs.size(); r++) {
            final JsonObject c = vs.get(scroll + r).getAsJsonObject();
            final String id = TacClient.s(c, "id");
            TacCatalog.Vest cv = cat(id);
            float y = 82 + r * 25;
            boolean on = id.equals(sel);
            Gfx.rrect(g, 18, y, 226, 23, 7f, on ? FTheme.alpha(AMBER, 52) : FTheme.BG2);
            Gfx.disc(g, 29, y + 11.5f, 3f, TacClient.b(c, "enabled") ? FTheme.OK : FTheme.FAINT);
            ItemStack st = stack(id);
            if (!st.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(38, y + 3, 0);
                g.pose().scale(0.95f, 0.95f, 1f);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
            }
            t(g, clip(cv == null ? id : cv.nameRo(), 140, 7f, true), 58, y + 15, 7f, TacClient.b(c, "enabled") ? FTheme.TEXT : FTheme.FAINT);
            tr(g, TacClient.s(c, "tier").substring(0, 3), 238, y + 15, 5.6f, FTheme.FAINT);
            hit(18, (int) y, 226, 23, () -> selectVest(id));
        }
        FUi.scrollbar(g, 246, 82, rows * 25, vs.size() * 25, rows * 25, scroll * 25);
        if (sel.isEmpty() || cfg(sel) == null) {
            FUi.empty(g, "layers", "Alege o vestă", "Accesul se decide pe server: grad MDT, permisiune sau job.", 520, 220, 320);
            return;
        }
        float x = 270;
        TacCatalog.Vest cv = cat(sel);
        ItemStack st = stack(sel);
        Gfx.rrect(g, x, 80, 150, 140, 10f, FTheme.BG2);
        if (!st.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x + 27, 100, 0);
            g.pose().scale(6f, 6f, 1f);
            g.renderItem(st, 0, 0);
            g.pose().popPose();
        }
        t(g, clip(cv == null ? sel : cv.nameRo(), 140, 7.6f, true), x + 8, 212, 7.6f, FTheme.TEXT);
        JsonObject c = cfg(sel);
        t(g, TacClient.s(c, "faction").toUpperCase() + " · " + TacClient.s(c, "tier"), x + 170, 94, 6.6f, FTheme.MUTED);
        t(g, "id: " + sel, x + 170, 108, 5.8f, FTheme.FAINT);

        float fx = x + 170;
        t(g, "GRAD MDT MINIM (0 = fără)", fx, 132, 5.8f, FTheme.FAINT);
        input(g, "rank", "0", fx, 136, 50, 18, 1, mx, my);
        t(g, "ACTIV", fx + 90, 148, 5.8f, FTheme.FAINT);
        FUi.toggle(g, "tg-en", fx + 116, 135, selEnabled, mx, my);
        hit((int) fx + 114, 133, 38, 22, () -> selEnabled = !selEnabled);
        t(g, "PERMISIUNI (oricare, virgulă)", fx, 168, 5.8f, FTheme.FAINT);
        input(g, "perms", "flowcity.politie.officer", fx, 172, 300, 18, 120, mx, my);
        t(g, "JOBURI FlowCity Jobs (în tură)", fx, 202, 5.8f, FTheme.FAINT);
        input(g, "jobs", "police", fx, 206, 300, 18, 80, mx, my);
        t(g, "Liste goale = vestă liberă. Rezultatul = (permisiune SAU job) ȘI grad.", x, 246, 5.8f, FTheme.FAINT);
        btn(g, "tg-save", "SALVEAZĂ", null, x, 258, 110, 22, FUi.PRIMARY, true, mx, my, this::saveVest);
        t(g, "DISTRIBUIE VESTA", x, 304, 5.8f, FTheme.FAINT);
        input(g, "gp", "nume jucător (online)", x, 308, 170, 18, 20, mx, my);
        btn(g, "tg-give", "DĂ VESTA", null, x + 178, 306, 100, 22, FUi.SOFT, true, mx, my, () -> {
            JsonObject b = new JsonObject();
            b.addProperty("player", text("gp").trim());
            b.addProperty("id", sel);
            TacClient.post("adm.give", b);
        });
        t(g, "Itemul real apare în inventar și în istoric; un neautorizat nu o poate echipa.", x, 346, 5.8f, FTheme.FAINT);
    }

    private void saveVest() {
        JsonObject b = new JsonObject();
        b.addProperty("id", sel);
        b.addProperty("enabled", selEnabled);
        b.addProperty("minRank", (int) dbl(text("rank"), 0));
        b.addProperty("perms", text("perms").trim());
        b.addProperty("jobs", text("jobs").trim());
        TacClient.post("adm.save", b);
    }

    // ------------------------------------------------------------------ protectie

    private void protection(GuiGraphics g, int mx, int my) {
        JsonObject st = TacClient.state;
        if (!TacClient.b(st, "tomlOk")) t(g, "config/flowcity-vests.toml nu există încă pe server (pornește serverul cu modul instalat).", 18, 84, 6.6f, FTheme.WARN);
        float x = 18;
        float y = 92;
        String[] head = {"CATEGORIE", "PROTECȚIE", "TOUGHNESS", "KNOCKBACK", "DURABILITATE*", "GLOANȚE TaCZ"};
        float[] cx = {0, 100, 170, 240, 310, 400};
        for (int i = 0; i < head.length; i++) t(g, head[i], x + cx[i], y, 5.8f, FTheme.FAINT);
        String[] names = {"LIGHT", "STANDARD", "HEAVY", "SPECIAL"};
        for (int i = 0; i < 4; i++) {
            float ry = y + 8 + i * 26;
            t(g, names[i], x, ry + 13, 7.4f, FTheme.TEXT);
            input(g, "d" + i, "4", x + 100, ry, 56, 18, 2, mx, my);
            input(g, "t" + i, "0", x + 170, ry, 56, 18, 5, mx, my);
            input(g, "k" + i, "0", x + 240, ry, 56, 18, 5, mx, my);
            input(g, "u" + i, "350", x + 310, ry, 66, 18, 4, mx, my);
            input(g, "b" + i, "0.25", x + 400, ry, 66, 18, 5, mx, my);
        }
        t(g, "Protecție: 2 = pieptar scurt, 8 = pieptar de diamant. Gloanțe: 0.25 = -25% din damage-ul TaCZ (max 0.9).", x, y + 122, 5.8f, FTheme.FAINT);
        t(g, "* durabilitatea se aplică la repornirea serverului și a clienților; restul imediat.", x, y + 134, 5.8f, FTheme.FAINT);

        float wy = y + 160;
        t(g, "UZURĂ", x, wy, 6.6f, FTheme.TEXT);
        t(g, "ACTIVĂ", x + 60, wy, 5.8f, FTheme.FAINT);
        FUi.toggle(g, "tg-wear", x + 92, wy - 12, wearOn, mx, my);
        hit((int) x + 90, (int) wy - 14, 38, 22, () -> wearOn = !wearOn);
        t(g, "SCADE SUB (din durabilitate)", x + 150, wy, 5.8f, FTheme.FAINT);
        input(g, "ws", "0.75", x + 262, wy - 11, 50, 18, 5, mx, my);
        t(g, "FACTOR LA 0%", x + 322, wy, 5.8f, FTheme.FAINT);
        input(g, "wm", "0.4", x + 380, wy - 11, 50, 18, 5, mx, my);
        t(g, "TaCZ", x, wy + 32, 6.6f, FTheme.TEXT);
        t(g, "ACTIV", x + 60, wy + 32, 5.8f, FTheme.FAINT);
        FUi.toggle(g, "tg-tacz", x + 92, wy + 20, taczOn, mx, my);
        hit((int) x + 90, (int) wy + 18, 38, 22, () -> taczOn = !taczOn);
        t(g, "DAMAGE / DURABILITATE (gloanțe care ignoră armura)", x + 150, wy + 32, 5.8f, FTheme.FAINT);
        input(g, "wd", "4", x + 400, wy + 21, 50, 18, 5, mx, my);
        t(g, "TaCZ: vesta pune atributul oficial tacz:tacz.bullet_resistance (aplicat de TaCZ); uzura o adaugă adaptorul FlowCity.", x, wy + 62, 5.8f, FTheme.FAINT);
        t(g, "Nu protejează de alte tipuri de damage (explozii, foc) peste regulile vanilla ale armurii.", x, wy + 74, 5.8f, FTheme.FAINT);
        btn(g, "tg-prot", "SALVEAZĂ PROTECȚIA", null, x, H - 46, 170, 24, FUi.PRIMARY, true, mx, my, this::saveProtection);
    }

    private void saveProtection() {
        JsonObject b = new JsonObject();
        JsonArray ts = new JsonArray();
        for (int i = 0; i < 4; i++) {
            JsonObject t = new JsonObject();
            t.addProperty("defense", dbl(text("d" + i), 4));
            t.addProperty("toughness", dbl(text("t" + i), 0));
            t.addProperty("knockback", dbl(text("k" + i), 0));
            t.addProperty("durability", dbl(text("u" + i), 350));
            t.addProperty("bullet", dbl(text("b" + i), 0.25));
            ts.add(t);
        }
        b.add("tiers", ts);
        b.addProperty("wearOn", wearOn);
        b.addProperty("wearStart", dbl(text("ws"), 0.75));
        b.addProperty("wearMin", dbl(text("wm"), 0.4));
        b.addProperty("wearDiv", dbl(text("wd"), 4));
        b.addProperty("taczOn", taczOn);
        TacClient.post("adm.prot", b);
    }

    // ------------------------------------------------------------------ istoric

    private void history(GuiGraphics g) {
        JsonArray h = TacClient.arr(TacClient.state, "hist");
        t(g, "ULTIMELE DISTRIBUIRI (" + h.size() + ")", 18, 90, 5.8f, FTheme.FAINT);
        if (h.size() == 0) {
            FUi.empty(g, "list", "Nicio distribuire încă", "Apar aici vestele date cu /tgear give sau din acest ecran.", W / 2f, 220, 320);
            return;
        }
        int rows = 15;
        histScroll = Math.max(0, Math.min(histScroll, Math.max(0, h.size() - rows)));
        for (int r = 0; r < rows && histScroll + r < h.size(); r++) {
            JsonObject e = h.get(histScroll + r).getAsJsonObject();
            float y = 98 + r * 23;
            Gfx.rrect(g, 18, y, W - 40, 21, 6f, FTheme.BG2);
            long ms = 0;
            try {
                ms = Long.parseLong(TacClient.s(e, "t"));
            } catch (NumberFormatException ignore) {
                // data necunoscuta
            }
            t(g, DATE.format(new Date(ms)), 28, y + 14, 6.4f, FTheme.MUTED);
            t(g, TacClient.s(e, "admin") + "  →  " + TacClient.s(e, "player"), 110, y + 14, 6.8f, FTheme.TEXT);
            TacCatalog.Vest cv = cat(TacClient.s(e, "vest"));
            tr(g, cv == null ? TacClient.s(e, "vest") : cv.nameRo(), W - 30, y + 14, 6.4f, FTheme.MUTED);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (tab == 0) scroll -= (int) Math.signum(delta);
        else if (tab == 2) histScroll -= (int) Math.signum(delta);
        return true;
    }
}
