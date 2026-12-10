package ro.solarstudios.flowcity.docs;

import com.google.gson.JsonObject;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Primaria: cerere de buletin in 3 pasi (date personale, nastere si adresa, confirmare) cu previzualizare live a cartelei,
 * plus reinnoire si duplicat pentru cine are deja buletin. Serverul valideaza tot si ia taxa prin popup-ul de plata.
 * Design nou (FTheme/FUi); logica si mesajele catre server sunt neschimbate.
 */
public final class PrimarieScreen extends FScreen {
    private static final int W = 580;
    private static final int H = 336;
    private static final Pattern BIRTH = Pattern.compile("\\d{1,2}\\.\\d{1,2}\\.\\d{4}");
    private static final String[] STEPS = {"Date", "Naștere", "Confirmare"};

    private final long born = System.currentTimeMillis();
    private JsonObject state;
    private String sex = "M";
    private int step;
    private int stepDir = 1;
    private long stepAt;
    private String dTitle = "";
    private String dBody = "";
    private String dOk = "";
    private Runnable dAct;

    PrimarieScreen(JsonObject d) {
        super("Primaria", W, H);
        this.state = d;
    }

    void update(JsonObject d) {
        this.state = d;
        dAct = null;
        closeModal();
    }

    void result(boolean ok, String m) {
        toast(m, !ok);
        dAct = null;
        closeModal();
    }

    private boolean hasId() {
        return state.has("buletin") && state.get("buletin").isJsonObject();
    }

    private String v(String id) {
        return text(id).trim();
    }

    // ------------------------------------------------------------------ logica formularului

    private boolean valid(int s) {
        if (s == 0) return !v("surname").isEmpty() && !v("name").isEmpty();
        if (s == 1) return BIRTH.matcher(v("birth")).matches() && !v("place").isEmpty() && !v("addr").isEmpty();
        return true;
    }

    private String hint(int s) {
        if (s == 0) return valid(0) ? "" : "Completează numele și prenumele.";
        if (s == 1) {
            if (!BIRTH.matcher(v("birth")).matches()) return "Data nașterii: zz.ll.aaaa (ex. 07.03.1998).";
            return valid(1) ? "" : "Completează locul nașterii și adresa.";
        }
        return "";
    }

    private boolean reachable(int s) {
        for (int k = 0; k < s; k++) if (!valid(k)) return false;
        return true;
    }

    private void go(int s) {
        blur();
        int n = Math.max(0, Math.min(2, s));
        if (n == step) return;
        stepDir = n > step ? 1 : -1;
        step = n;
        stepAt = System.currentTimeMillis();
    }

    private void submit() {
        DocsClient.apply(v("surname"), v("name"), v("birth"), v("place"), v("addr"), sex);
    }

    private void ask(String title, String body, String ok, Runnable action) {
        blur();
        dTitle = title;
        dBody = body;
        dOk = ok;
        dAct = action;
        openModal(() -> {
            Runnable a = dAct;
            dAct = null;
            if (a != null) a.run();
        });
    }

    private JsonObject prices() {
        return state.has("prices") && state.get("prices").isJsonObject() ? state.getAsJsonObject("prices") : new JsonObject();
    }

    private double priceNew() {
        return JsonClientModule.num(prices(), "buletin", 150);
    }

    private void askApply() {
        ask("Confirmi cererea?", "Taxa de " + lei(priceNew()) + " se plătește în fereastra următoare.", "Cere buletin", this::submit);
    }

    @Override
    protected void onInputEnter(String id) {
        if (hasId() || modalActive()) return;
        if (step < 2) {
            if (valid(step)) go(step + 1);
        } else {
            askApply();
        }
    }

    private static String orDash(String s) {
        return s == null || s.trim().isEmpty() ? "-" : s.trim();
    }

    /** Datele din formular ca un document, pentru previzualizarea cartelei (valori de umplere, nu date reale). */
    private JsonObject preview() {
        JsonObject o = new JsonObject();
        Minecraft mc = Minecraft.getInstance();
        o.addProperty("type", "buletin");
        o.addProperty("owner", mc.player != null ? mc.player.getName().getString() : "");
        o.addProperty("serie", "--");
        o.addProperty("numar", "------");
        o.addProperty("cnp", "-------------");
        o.addProperty("surname", orDash(text("surname")));
        o.addProperty("name", orDash(text("name")));
        o.addProperty("sex", sex);
        o.addProperty("birth", orDash(text("birth")));
        o.addProperty("birthPlace", orDash(text("place")));
        o.addProperty("address", orDash(text("addr")));
        o.addProperty("issuer", "Primăria FlowCity");
        o.addProperty("expiresStr", "la emitere");
        o.addProperty("expired", false);
        return o;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (modalActive() && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            closeModal();
            dAct = null;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        FTheme.accent = FTheme.ACCENT;
        long now = System.currentTimeMillis();
        float open = FTheme.ease((now - born) / 300f);
        g.pose().pushPose();
        g.pose().translate(0, (1f - open) * 10f, 0);
        Gfx.alpha = Math.max(0.02f, open);
        try {
            shell(g);
            top(g, "Primăria", "FlowCity · Evidența populației", mx, my);
            balance(g, "CASH", JsonClientModule.num(state, "money", 0), W - 46, 18);
            if (hasId()) owned(g, now, mx, my);
            else form(g, now, mx, my);
        } finally {
            Gfx.alpha = 1f;
            g.pose().popPose();
        }
        drawModal(g, dTitle, dBody, dOk, "Anulează", false, mx, my);
    }

    private void owned(GuiGraphics g, long now, int mx, int my) {
        JsonObject b = state.getAsJsonObject("buletin");
        boolean expired = JsonClientModule.bool(b, "expired", false);
        double pDup = JsonClientModule.num(prices(), "duplicat", 100);
        double pRen = JsonClientModule.num(prices(), "reinnoire", 100);
        Gfx.scrim(g, 18 + 154, 64 + 198, 130, 10, 0x55000000);
        g.pose().pushPose();
        try {
            g.pose().translate(18, 66, 0);
            g.pose().scale(1.1f, 1.1f, 1f);
            DocViewScreen.card(g, b, 0, 0, now);
        } finally {
            g.pose().popPose();
        }
        float x = 350;
        float w = W - 18 - x;
        card(g, x, 66, w, 244);
        FTheme.caption(g, "ACȚIUNI", x + 16, 90, FTheme.FAINT);
        btn(g, "pr-ren", "Reînnoiește", "chev-up", x + 16, 100, w - 32, 30, FUi.PRIMARY, expired, mx, my,
            () -> ask("Reînnoiești buletinul?", "Taxa de " + lei(pRen) + " se plătește în fereastra următoare.", "Reînnoiește", DocsClient::renew));
        t(g, expired ? lei(pRen) + " · valabilitate nouă" : "Disponibil după expirare", x + 16, 146, 6.4f, expired ? FTheme.MUTED : FTheme.FAINT);
        btn(g, "pr-dup", "Duplicat", "card", x + 16, 160, w - 32, 30, FUi.SOFT, true, mx, my,
            () -> ask("Ceri un duplicat?", "Taxa de " + lei(pDup) + ". Seria buletinului se schimbă.", "Cere duplicat", DocsClient::duplicate));
        t(g, lei(pDup) + " · buletin pierdut", x + 16, 206, 6.4f, FTheme.MUTED);
        FTheme.divider(g, x + 16, 222, w - 32);
        t(g, "Seria se schimbă la duplicat.", x + 16, 240, 6.4f, FTheme.FAINT);
        t(g, "Arată actele cu /buletin", x + 16, 252, 6.4f, FTheme.FAINT);
    }

    private void field(GuiGraphics g, String id, String label, String hint, float x, float y, float w, int max, int mx, int my) {
        boolean f = focused(id);
        boolean hov = inr(mx, my, x, y, w, 24);
        float ht = FUi.hot("pf-" + id, hov || f);
        FTheme.caption(g, label, x, y - 5, FTheme.FAINT);
        FTheme.panel(g, x, y, w, 24, 8f, FTheme.mix(FTheme.BG, FTheme.BG2, ht), f ? FTheme.ACCENT : FTheme.mix(FTheme.LINE, 0xFF49505D, ht));
        String val = text(id);
        boolean caret = f && (System.currentTimeMillis() / 500) % 2 == 0;
        if (val.isEmpty() && !f) t(g, hint, x + 10, y + 15.4f, 7f, FTheme.FAINT);
        else t(g, clip(val, w - 24, 7.6f, false) + (caret ? "|" : ""), x + 10, y + 15.4f, 7.6f, FTheme.TEXT);
        hit((int) x, (int) y, (int) w, 24, () -> focusField(id, max));
    }

    private void form(GuiGraphics g, long now, int mx, int my) {
        double pNew = priceNew();
        // pasii
        float cx = 18;
        for (int i = 0; i < 3; i++) {
            final int si = i;
            boolean on = i == step;
            boolean ok = reachable(i);
            String lab = (i + 1) + "  " + STEPS[i];
            float cw = FUi.chipWidth(lab, 20, false);
            FUi.chip(g, "pst" + i, lab, cx, 62, cw, 20, on, i < step ? FTheme.OK : 0, mx, my);
            if (ok) hit((int) cx, 62, (int) cw, 20, () -> go(si));
            cx += cw + 6;
        }

        float fx = 18;
        float fy = 92;
        float fw = 280;
        card(g, fx, fy, fw, 226);
        float e = FTheme.ease((System.currentTimeMillis() - stepAt) / 260f);
        float slide = (1f - e) * 14f * stepDir;
        g.pose().pushPose();
        g.pose().translate(slide, 0, 0);
        float lx = fx + 16;
        float lw = fw - 32;
        if (step == 0) {
            field(g, "surname", "NUME DE FAMILIE", "ex. Popescu", lx, fy + 28, lw, 40, mx, my);
            field(g, "name", "PRENUME", "ex. Andrei", lx, fy + 78, lw, 40, mx, my);
            FTheme.caption(g, "SEX", lx, fy + 134, FTheme.FAINT);
            float hw = (lw - 8) / 2f;
            btn(g, "sx-m", "Masculin", null, lx, fy + 142, hw, 26, "M".equals(sex) ? FUi.PRIMARY : FUi.SOFT, true, mx, my, () -> sex = "M");
            btn(g, "sx-f", "Feminin", null, lx + hw + 8, fy + 142, hw, 26, "F".equals(sex) ? FUi.PRIMARY : FUi.SOFT, true, mx, my, () -> sex = "F");
        } else if (step == 1) {
            field(g, "birth", "DATA NAȘTERII (ZZ.LL.AAAA)", "ex. 07.03.1998", lx, fy + 28, lw, 10, mx, my);
            field(g, "place", "LOCUL NAȘTERII", "oraș", lx, fy + 78, lw, 30, mx, my);
            field(g, "addr", "DOMICILIU", "strada, număr", lx, fy + 128, lw, 60, mx, my);
        } else {
            String[][] rows = {
                {"NUME", (v("surname") + " " + v("name")).trim()},
                {"SEX", "M".equals(sex) ? "Masculin" : "Feminin"},
                {"NĂSCUT", v("birth")},
                {"LOCUL", v("place")},
                {"DOMICILIU", v("addr")},
                {"TAXĂ", lei(pNew)}};
            float y = fy + 30;
            for (int i = 0; i < rows.length; i++) {
                FTheme.caption(g, rows[i][0], lx, y, FTheme.FAINT);
                tx(g, clip(rows[i][1], lw - 80, 7.8f, true), lx + 76, y, 7.8f, i == rows.length - 1 ? FTheme.OK : FTheme.TEXT);
                FTheme.divider(g, lx, y + 7, lw);
                y += 22;
            }
        }
        g.pose().popPose();
        String hint = step < 2 ? hint(step) : "Verifică datele înainte de a trimite cererea.";
        if (!hint.isEmpty()) t(g, clip(hint, lw, 6.4f, false), lx, fy + 186, 6.4f, step < 2 ? FTheme.GOLD : FTheme.MUTED);
        float by = fy + 226 - 36;
        if (step > 0) btn(g, "pr-back", "Înapoi", "chev-left", lx, by, 92, 26, FUi.SOFT, true, mx, my, () -> go(step - 1));
        if (step < 2) btn(g, "pr-next", "Înainte", "chev-right", lx + lw - 108, by, 108, 26, FUi.PRIMARY, valid(step), mx, my, () -> go(step + 1));
        else btn(g, "pr-go", "Cere buletin", null, lx + lw - 124, by, 124, 26, FUi.PRIMARY, true, mx, my, this::askApply);

        // previzualizare live
        float rx = 314;
        Gfx.scrim(g, rx + 115, 92 + 148, 100, 8, 0x55000000);
        g.pose().pushPose();
        try {
            g.pose().translate(rx + 2, 94, 0);
            g.pose().scale(0.88f, 0.88f, 1f);
            DocViewScreen.card(g, preview(), 0, 0, now);
        } finally {
            g.pose().popPose();
        }
        FTheme.caption(g, "PREVIZUALIZARE LIVE", rx, 262, FTheme.FAINT);
        card(g, rx, 270, W - 18 - rx, 48);
        FTheme.caption(g, "TAXĂ BULETIN", rx + 14, 288, FTheme.FAINT);
        tx(g, lei(pNew), rx + 14, 308, 11f, FTheme.TEXT);
        tr(g, "emis pe loc, după plată", W - 18 - 14, 308, 6.4f, FTheme.MUTED);
    }
}
