package ro.solarstudios.flowcity.kits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Meniul de kituri FlowCity. Design original: titlu mare, panou central pe un soclu inclinat, panouri secundare estompate in spate,
 * randuri cu miniatura + nume + descriere + CLAIM cu colt taiat. Previzualizarea arata iconitele reale ale itemelor din kit.
 * Clientul nu decide nimic: butonul trimite "claim" cu un ID de operatiune, iar serverul verifica totul.
 */
public final class KitScreen extends FScreen {
    private static final int W = 640;
    private static final int H = 400;
    private static final String[] CATS = {"general", "department", "special"};
    private static final String[] CAT_LABEL = {"GENERAL", "DEPARTAMENT", "SPECIAL"};
    private static final int ROWS = 5;
    private static final float ROW_H = 44f;

    private int cat;
    private int scroll;
    private String sel = "";
    private boolean storageTab;
    private boolean refreshed;

    public KitScreen() {
        super("Kituri", W, H);
    }

    @Override
    public void removed() {
        super.removed();
        FTheme.accent = FTheme.ACCENT;
    }

    private List<JsonObject> visible() {
        List<JsonObject> l = new ArrayList<>();
        for (JsonElement e : KitClient.arr(KitClient.data, "kits")) {
            JsonObject k = e.getAsJsonObject();
            if (CATS[cat].equals(KitClient.s(k, "category"))) l.add(k);
        }
        return l;
    }

    private JsonObject find(String id) {
        for (JsonElement e : KitClient.arr(KitClient.data, "kits")) {
            JsonObject k = e.getAsJsonObject();
            if (KitClient.s(k, "id").equals(id)) return k;
        }
        return null;
    }

    /** Milisecunde ramase pana la urmatoarea revendicare, numarate local de la primirea starii (serverul reverifica oricum). */
    private static long left(JsonObject k) {
        double r = KitClient.d(k, "remaining");
        if (r < 0) return -1;
        return Math.max(0, (long) r - (System.currentTimeMillis() - KitClient.dataAt));
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        FTheme.accent = KitUi.CYAN;
        long now = System.currentTimeMillis();
        // ---- fundal: panouri secundare estompate + soclu inclinat
        KitUi.skew(g, 2, 74, 118, 290, 16, KitUi.a(KitUi.NAVY2, 110));
        KitUi.skew(g, W - 120, 74, 118, 290, -16, KitUi.a(KitUi.NAVY2, 110));
        for (int i = 0; i < 5; i++) {
            Gfx.rrect(g, 20 + i * 2, 104 + i * 46, 76, 28, 6, KitUi.a(KitUi.CYAN, 14));
            Gfx.rrect(g, W - 96 - i * 2, 104 + i * 46, 76, 28, 6, KitUi.a(KitUi.ORANGE, 12));
        }
        Gfx.poly(g, new float[] {96, 60, W - 96, 60, W - 60, H - 22, 60, H - 22}, KitUi.a(KitUi.CYAN, 22));
        // ---- titlu
        Gfx.text(g, "KIT MENU", W / 2f, 44, 30f, KitUi.TEXT, 1, true, 1.5f);
        Gfx.rrect(g, W / 2f - 150, 52, 90, 2, 1, KitUi.a(KitUi.CYAN, 200));
        Gfx.rrect(g, W / 2f + 60, 52, 90, 2, 1, KitUi.a(KitUi.ORANGE, 200));

        JsonObject data = KitClient.data;
        if (data == null) {
            FUi.empty(g, "clock", "Se încarcă...", "", W / 2f, H / 2f, 300);
            return;
        }
        // ---- panou central
        final float x0 = 80;
        final float y0 = 62;
        final float pw0 = 480;
        final float ph0 = 300;
        KitUi.cutBox(g, x0 - 1, y0 - 1, pw0 + 2, ph0 + 2, 16, KitUi.a(KitUi.CYAN, 120), KitUi.NAVY, 1.4f);
        KitUi.logo(g, x0 + 14, y0 + 11, 18);
        tx(g, "Kituri FlowCity", x0 + 40, y0 + 22, 10.5f, KitUi.TEXT);
        t(g, "Alege un kit și revendică-l.", x0 + 41, y0 + 33, 6.4f, KitUi.MUTED);
        // CLOSE (rosu, colt taiat)
        float cx = x0 + pw0 - 84;
        boolean hc = inr(mx, my, cx, y0 + 11, 70, 22);
        KitUi.cutBox(g, cx, y0 + 11, 70, 22, 6, hc ? 0xFFFF7A7E : KitUi.RED, hc ? KitUi.a(KitUi.RED, 80) : KitUi.a(KitUi.RED, 36), 1.2f);
        tc(g, "CLOSE", cx + 35, y0 + 25.6f, 7.4f, KitUi.TEXT);
        hit((int) cx, (int) (y0 + 11), 70, 22, this::onClose);
        Gfx.rrect(g, x0 + 14, y0 + 40, pw0 - 28, 1, 0, KitUi.a(KitUi.CYAN, 70));

        // ---- categorii
        float tx = x0 + 14;
        JsonArray stg = KitClient.arr(data, "storage");
        for (int i = 0; i < CATS.length; i++) {
            final int n = i;
            tx += chipAt(g, "kc" + i, CAT_LABEL[i], tx, y0 + 48, 18, !storageTab && cat == i, mx, my, () -> {
                cat = n;
                scroll = 0;
                storageTab = false;
                sel = "";
            });
        }
        if (stg.size() > 0) {
            chipAt(g, "kcs", "DEPOZIT (" + stg.size() + ")", tx, y0 + 48, 18, storageTab, mx, my, () -> {
                storageTab = true;
                scroll = 0;
            });
        }
        if (!KitClient.b(data, "modOk")) t(g, "Serverul de moduri nu răspunde: kiturile cu iteme sunt oprite.", x0 + 300, y0 + 60, 6.2f, KitUi.ORANGE);

        // ---- lista
        final float lx = x0 + 12;
        final float ly = y0 + 74;
        final float lw = 270;
        if (storageTab) storage(g, stg, lx, ly, lw, mx, my);
        else list(g, lx, ly, lw, mx, my);

        // ---- previzualizare
        if (!storageTab) preview(g, x0 + 296, ly - 2, 172, mx, my);

        // ---- mesaj de stare
        if (!KitClient.msg.isEmpty() && now - KitClient.msgAt < 5200) {
            int c = KitClient.msgOk ? KitUi.CYAN : KitUi.ORANGE;
            String m = clip(KitClient.msg, pw0 - 40, 7f, true);
            tc(g, m, W / 2f, y0 + ph0 - 8, 7f, c);
        }
    }

    // ------------------------------------------------------------------ lista de kituri

    private void list(GuiGraphics g, float lx, float ly, float lw, int mx, int my) {
        List<JsonObject> kits = visible();
        if (kits.isEmpty()) {
            FUi.empty(g, "layers", "Niciun kit aici", "Administrația poate adăuga kituri din FAdmin.", lx + lw / 2f, ly + 100, 240);
            return;
        }
        if (sel.isEmpty() || find(sel) == null || !CATS[cat].equals(KitClient.s(find(sel), "category"))) sel = KitClient.s(kits.get(0), "id");
        scroll = Math.max(0, Math.min(scroll, Math.max(0, kits.size() - ROWS)));
        for (int r = 0; r < ROWS && scroll + r < kits.size(); r++) {
            final JsonObject k = kits.get(scroll + r);
            float y = ly + r * ROW_H;
            row(g, k, lx, y, lw, mx, my);
        }
        FUi.scrollbar(g, lx + lw + 2, ly, ROWS * ROW_H, kits.size() * ROW_H, ROWS * ROW_H, scroll * ROW_H);
    }

    private void row(GuiGraphics g, JsonObject k, float x, float y, float w, int mx, int my) {
        final String id = KitClient.s(k, "id");
        boolean on = id.equals(sel);
        boolean hov = inr(mx, my, x, y, w, ROW_H - 4);
        String state = KitClient.s(k, "state");
        long left = left(k);
        if ("COOLDOWN".equals(state) && left == 0 && !refreshed) {
            refreshed = true;
            KitClient.post("list", null); // cooldown-ul s-a terminat: cerem starea din nou (serverul decide)
        }
        if (left != 0) refreshed = false;
        boolean ready = "READY".equals(state) || ("COOLDOWN".equals(state) && left == 0);
        int accent = KitUi.rarityColor(KitClient.s(k, "rarity"));
        Gfx.rrect(g, x, y, w, ROW_H - 4, 6, on ? KitUi.a(KitUi.CYAN, 30) : hov ? KitUi.a(KitUi.NAVY3, 200) : KitUi.a(KitUi.NAVY2, 170));
        if (on) Gfx.rrect(g, x, y + 4, 2.4f, ROW_H - 12, 1, KitUi.CYAN);
        // miniatura
        Gfx.rrect(g, x + 7, y + 3, 34, 34, 6, KitUi.a(accent, 40));
        Gfx.rrect(g, x + 8, y + 4, 32, 32, 5, KitUi.NAVY);
        ItemStack ic = KitClient.iconOf(k);
        if (!ic.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(x + 11, y + 7, 0);
            g.pose().scale(1.5f, 1.5f, 1f);
            g.renderItem(ic, 0, 0);
            g.pose().popPose();
        } else {
            tc(g, "?", x + 24, y + 26, 12f, KitUi.FAINT);
        }
        if (!ready && !"COOLDOWN".equals(state)) Gfx.rrect(g, x + 8, y + 4, 32, 32, 5, KitUi.a(KitUi.NAVY, 150));
        tx(g, clip(KitClient.s(k, "name"), w - 130, 8.4f, true), x + 50, y + 15, 8.4f, ready || "COOLDOWN".equals(state) ? KitUi.TEXT : KitUi.MUTED);
        String sub = ready || "COOLDOWN".equals(state) ? KitClient.s(k, "desc") : KitClient.s(k, "reason");
        t(g, clip(sub, w - 132, 6.2f, true), x + 50, y + 26, 6.2f, ready || "COOLDOWN".equals(state) ? KitUi.MUTED : KitUi.ORANGE);
        // CLAIM
        float bx = x + w - 66;
        float by = y + 9;
        long age = System.currentTimeMillis() - KitClient.resultAt;
        JsonObject lr = KitClient.lastResult;
        boolean justDone = lr != null && KitClient.b(lr, "ok") && id.equals(KitClient.s(lr, "kit")) && age < 2600;
        if (justDone) {
            KitUi.cutBox(g, bx, by, 58, 20, 6, KitUi.CYAN, KitUi.a(KitUi.CYAN, 90 + (int) (50 * Math.sin(age / 90.0))), 1.2f);
            tc(g, "CONFIRMED", bx + 29, by + 13.4f, 6.4f, KitUi.TEXT);
        } else if (ready) {
            boolean hb = inr(mx, my, bx, by, 58, 20);
            boolean busy = KitClient.busy();
            KitUi.cutBox(g, bx, by, 58, 20, 6, busy ? KitUi.a(KitUi.CYAN, 120) : hb ? 0xFF7DE8F8 : KitUi.CYAN, hb && !busy ? KitUi.a(KitUi.CYAN, 70) : KitUi.a(KitUi.CYAN, 22), 1.2f);
            tc(g, busy ? "CLAIM ENABLED" : "CLAIM", bx + 29, by + 13.4f, busy ? 5.6f : 7.6f, busy ? KitUi.CYAN : KitUi.TEXT);
            if (!busy) hit((int) bx, (int) by, 58, 20, () -> {
                sel = id;
                KitClient.claim(id);
            });
        } else if ("COOLDOWN".equals(state)) {
            KitUi.cutBox(g, bx, by, 58, 20, 6, KitUi.FAINT, KitUi.a(KitUi.NAVY, 220), 1f);
            tc(g, KitClient.time(left), bx + 29, by + 13.4f, 6.8f, KitUi.MUTED);
        } else if ("CLAIMED".equals(state)) {
            KitUi.cutBox(g, bx, by, 58, 20, 6, KitUi.FAINT, KitUi.a(KitUi.NAVY, 220), 1f);
            tc(g, "PRIMIT", bx + 29, by + 13.4f, 6.8f, KitUi.MUTED);
        } else {
            KitUi.cutBox(g, bx, by, 58, 20, 6, KitUi.a(KitUi.ORANGE, 120), KitUi.a(KitUi.NAVY, 220), 1f);
            tc(g, "UNAVAILABLE".equals(state) ? "INDISP." : "BLOCAT", bx + 29, by + 13.4f, 6.6f, KitUi.ORANGE);
        }
        Gfx.rrect(g, x + 6, y + ROW_H - 4, w - 12, 1, 0, KitUi.a(KitUi.CYAN, on ? 150 : 70));
        hit((int) x, (int) y, (int) w, (int) (ROW_H - 4), () -> sel = id);
    }

    // ------------------------------------------------------------------ depozit

    private void storage(GuiGraphics g, JsonArray stg, float lx, float ly, float lw, int mx, int my) {
        if (stg.size() == 0) {
            FUi.empty(g, "layers", "Depozitul e gol", "Kiturile primite cu inventarul plin apar aici.", lx + lw / 2f, ly + 100, 240);
            return;
        }
        t(g, "Inventarul era plin: ridică kiturile de mai jos când ai loc.", lx, ly - 6, 6.4f, KitUi.MUTED);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, stg.size() - ROWS)));
        for (int r = 0; r < ROWS && scroll + r < stg.size(); r++) {
            final JsonObject p = stg.get(scroll + r).getAsJsonObject();
            float y = ly + r * ROW_H;
            Gfx.rrect(g, lx, y, lw, ROW_H - 4, 6, KitUi.a(KitUi.NAVY2, 170));
            tx(g, clip(KitClient.s(p, "name"), lw - 120, 8.4f, true), lx + 10, y + 17, 8.4f, KitUi.TEXT);
            t(g, (int) KitClient.d(p, "count") + " tipuri de iteme", lx + 10, y + 28, 6.2f, KitUi.MUTED);
            float bx = lx + lw - 76;
            boolean hb = inr(mx, my, bx, y + 9, 68, 20);
            KitUi.cutBox(g, bx, y + 9, 68, 20, 6, hb ? 0xFF7DE8F8 : KitUi.CYAN, KitUi.a(KitUi.CYAN, hb ? 70 : 22), 1.2f);
            tc(g, "RIDICĂ", bx + 34, y + 22.4f, 7.4f, KitUi.TEXT);
            final String pid = KitClient.s(p, "id");
            hit((int) bx, (int) (y + 9), 68, 20, () -> {
                if (KitClient.busy()) return;
                KitClient.pendingOp = "c" + pid;
                KitClient.pendingAt = System.currentTimeMillis();
                JsonObject b = new JsonObject();
                b.addProperty("id", pid);
                KitClient.post("collect", b);
            });
            Gfx.rrect(g, lx + 6, y + ROW_H - 4, lw - 12, 1, 0, KitUi.a(KitUi.CYAN, 70));
        }
    }

    // ------------------------------------------------------------------ previzualizare

    private void preview(GuiGraphics g, float x, float y, float w, int mx, int my) {
        JsonObject k = find(sel);
        KitUi.cutBox(g, x, y, w, 222, 10, KitUi.a(KitUi.CYAN, 60), KitUi.a(KitUi.NAVY2, 235), 1f);
        if (k == null) return;
        String rar = KitClient.s(k, "rarity");
        int rc = KitUi.rarityColor(rar);
        long age = System.currentTimeMillis() - KitClient.resultAt;
        JsonObject lr = KitClient.lastResult;
        boolean anim = lr != null && KitClient.b(lr, "ok") && sel.equals(KitClient.s(lr, "kit")) && age < 3200;
        // iconita mare cu aura
        float icx = x + w / 2f;
        float icy = y + 38;
        if (anim) {
            float p = Math.min(1f, age / 900f);
            Gfx.disc(g, icx, icy, 20 + 16 * p, KitUi.a(rc, (int) (90 * (1f - p * 0.6f))), KitUi.a(rc, 0), 0, 0);
            if (!"common".equals(rar) && age < 1800) { // efect special pentru kituri rare
                for (int i = 0; i < 12; i++) {
                    double an = i * Math.PI / 6 + age / 700.0;
                    float r0 = 24 + age / 30f;
                    Gfx.line(g, icx + (float) Math.cos(an) * r0, icy + (float) Math.sin(an) * r0, icx + (float) Math.cos(an) * (r0 + 9), icy + (float) Math.sin(an) * (r0 + 9), 1.4f, KitUi.a(rc, 200 - (int) (age / 10)));
                }
            }
        } else {
            Gfx.disc(g, icx, icy, 22, KitUi.a(rc, 40), KitUi.a(rc, 0), 0, 0);
        }
        ItemStack ic = KitClient.iconOf(k);
        if (!ic.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(icx - 20, icy - 20, 0);
            g.pose().scale(2.5f, 2.5f, 1f);
            g.renderItem(ic, 0, 0);
            g.pose().popPose();
        }
        tc(g, clip(KitClient.s(k, "name"), w - 12, 9f, true), icx, y + 78, 9f, KitUi.TEXT);
        float px0 = pill(g, KitUi.rarityLabel(rar), x + 8, y + 84, rc);
        t(g, clip(KitClient.s(k, "cdText"), w - px0 - 20, 6f, true), x + 8 + px0 + 5, y + 92.6f, 6f, KitUi.MUTED);
        Gfx.rrect(g, x + 8, y + 100, w - 16, 1, 0, KitUi.a(KitUi.CYAN, 60));
        // iteme reale
        JsonArray its = KitClient.arr(k, "items");
        int shown = anim ? (int) Math.max(0, (age - 250) / 150) : its.size();
        float iy = y + 106;
        int max = 6;
        for (int i = 0; i < its.size() && i < max; i++) {
            if (i >= shown) break;
            JsonObject r = its.get(i).getAsJsonObject();
            ItemStack st = KitClient.stack(r);
            float pop = anim && i == shown - 1 ? Math.min(1f, (age - 250 - i * 150L) / 150f) : 1f;
            Gfx.rrect(g, x + 8, iy + i * 17, w - 16, 15, 4, KitUi.a(KitUi.NAVY3, 160));
            if (!st.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(x + 11, iy + i * 17 + 0.5f, 0);
                g.pose().scale(0.8f * (0.6f + 0.4f * pop), 0.8f * (0.6f + 0.4f * pop), 1f);
                g.renderItem(st, 0, 0);
                g.pose().popPose();
            } else {
                t(g, "?", x + 14, iy + i * 17 + 10.5f, 8f, KitUi.ORANGE);
            }
            t(g, clip((int) KitClient.d(r, "count") + "× " + KitClient.nameOf(r), w - 44, 6.4f, true), x + 26, iy + i * 17 + 10.4f, 6.4f, st.isEmpty() ? KitUi.ORANGE : KitUi.TEXT);
        }
        if (its.size() > max) t(g, "+" + (its.size() - max) + " alte iteme", x + 10, iy + max * 17 + 8, 6.2f, KitUi.MUTED);
        int money = (int) KitClient.d(k, "money");
        if (money > 0 && (!anim || shown >= its.size())) tx(g, "+ " + num(money) + " lei în cont", x + 10, y + 214, 7f, KitUi.GOLD);
        if (anim && age > 250 + its.size() * 150L) tr(g, "CONFIRMED", x + w - 10, y + 214, 7.2f, KitUi.CYAN);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }
}
