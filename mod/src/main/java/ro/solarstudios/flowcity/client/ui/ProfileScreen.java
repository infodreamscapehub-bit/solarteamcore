package ro.solarstudios.flowcity.client.ui;

import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.hype.HypeClient;
import ro.solarstudios.flowcity.hype.HypeState;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Profilul jucatorului: ID FlowCity, rank (LuckPerms), cash si banca cu contoare animate, job cu nivel si progres,
 * facțiune, plus scurtaturi spre banca, joburi si setari. Citeste doar starea deja trimisa de server (HypeState).
 */
public final class ProfileScreen extends FScreen {
    private static final int W = 560;
    private static final int H = 330;

    private final Screen parent;
    private final long born = System.currentTimeMillis();
    private float shownCash = -1f;
    private float shownBank = -1f;

    public ProfileScreen() {
        this(null);
    }

    public ProfileScreen(Screen parent) {
        super("Profil", W, H);
        this.parent = parent;
        HypeClient.request("state_req", new JsonObject());
    }

    @Override
    public void onClose() {
        FTheme.reset();
        Minecraft.getInstance().setScreen(parent);
    }

    private static String str(String k) {
        return JsonClientModule.str(HypeState.state, k, "");
    }

    /** Contor care urca/coboara lin spre valoarea reala (instant daca animatiile sunt oprite). */
    private static float count(float shown, float target) {
        if (shown < 0f || Motion.off()) return target;
        return FTheme.to(shown, target, 0.016f, 7f);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        FTheme.accent = FTheme.ACCENT;
        float open = FTheme.ease((System.currentTimeMillis() - born) / 300f);
        g.pose().pushPose();
        g.pose().translate(0, (1f - open) * 10f, 0);
        Gfx.alpha = Math.max(0.02f, open);
        try {
            shell(g);
            top(g, "Profil", "Datele tale pe FlowCity", mx, my);
            JsonObject s = HypeState.state;
            if (!s.has("cash")) {
                FUi.loading(g, W / 2f, H / 2f, (System.currentTimeMillis() - born) / 1000f, FTheme.ACCENT);
                tc(g, "Se încarcă profilul…", W / 2f, H / 2f + 26, 7.6f, FTheme.MUTED);
                return;
            }
            identity(g, 18, 62, 250, mx, my);
            money(g, 282, 62, W - 282 - 18, mx, my);
            job(g, 282, 168, W - 282 - 18, mx, my);
            actions(g, 18, 262, mx, my);
        } finally {
            Gfx.alpha = 1f;
            g.pose().popPose();
        }
    }

    private void identity(GuiGraphics g, float x, float y, float w, int mx, int my) {
        card(g, x, y, w, 188);
        Minecraft mc = Minecraft.getInstance();
        float fx = x + 16;
        float fy = y + 16;
        Gfx.rrect(g, fx - 2, fy - 2, 52, 52, 10f, FTheme.ACCENT);
        Gfx.rrect(g, fx - 1, fy - 1, 50, 50, 9f, FTheme.BG);
        if (mc.player != null) PlayerFaceRenderer.draw(g, mc.player.getSkinTextureLocation(), Math.round(fx + 2), Math.round(fy + 2), 44);
        String name = str("name");
        if (name.isEmpty() && mc.player != null) name = mc.player.getName().getString();
        tx(g, clip(name, w - 88, 11f, true), fx + 62, fy + 18, 11f, FTheme.TEXT);
        String rank = str("rank");
        if (!rank.isEmpty()) {
            float rw = pill(g, clip(rank, w - 100, 6.4f, true), fx + 62, fy + 28, FTheme.GOLD);
        }
        int id = JsonClientModule.integer(HypeState.state, "id", 0);
        float ry = y + 82;
        info(g, "ID FLOWCITY", id > 0 ? String.format(Locale.ROOT, "FLW-%05d", id) : "—", x + 16, ry, w - 32, FTheme.TEXT);
        String fac = str("faction");
        info(g, "FACȚIUNE", fac.isEmpty() ? "Civil" : fac, x + 16, ry + 34, w - 32, fac.isEmpty() ? FTheme.MUTED : FTheme.GOLD);
        info(g, "ONLINE ACUM", JsonClientModule.integer(HypeState.state, "online", 0) + " jucători", x + 16, ry + 68, w - 32, FTheme.TEXT);
    }

    private void info(GuiGraphics g, String label, String val, float x, float y, float w, int col) {
        FTheme.caption(g, label, x, y, FTheme.FAINT);
        tx(g, clip(val, w, 9f, true), x, y + 14, 9f, col);
        FTheme.divider(g, x, y + 22, w);
    }

    private void money(GuiGraphics g, float x, float y, float w, int mx, int my) {
        float cw = (w - 12) / 2f;
        double cash = JsonClientModule.num(HypeState.state, "cash", 0);
        double bank = JsonClientModule.num(HypeState.state, "bank", 0);
        shownCash = count(shownCash, (float) cash);
        shownBank = count(shownBank, (float) bank);
        moneyCard(g, "CASH", shownCash, x, y, cw, FTheme.OK);
        moneyCard(g, "BANCĂ", shownBank, x + cw + 12, y, cw, FTheme.ACCENT);
        card(g, x, y + 84, w, 70);
        FTheme.caption(g, "TOTAL", x + 16, y + 106, FTheme.FAINT);
        tx(g, lei(shownCash + shownBank), x + 16, y + 134, 15f, FTheme.GOLD);
    }

    private void moneyCard(GuiGraphics g, String label, float v, float x, float y, float w, int col) {
        card(g, x, y, w, 72);
        Gfx.rrect(g, x + 14, y, 26, 2, 1f, col);
        FTheme.caption(g, label, x + 14, y + 24, FTheme.FAINT);
        tx(g, clip(lei(v), w - 28, 11f, true), x + 14, y + 52, 11f, FTheme.TEXT);
    }

    private void job(GuiGraphics g, float x, float y, float w, int mx, int my) {
        card(g, x, y, w, 80);
        FTheme.caption(g, "JOB", x + 16, y + 22, FTheme.FAINT);
        String job = str("job");
        if (job.isEmpty()) {
            tx(g, "Șomer", x + 16, y + 44, 9f, FTheme.MUTED);
            t(g, "Alege un job din centrul de joburi.", x + 16, y + 60, 6.6f, FTheme.FAINT);
            return;
        }
        tx(g, clip(job, w - 110, 9f, true), x + 16, y + 44, 9f, FTheme.TEXT);
        int lvl = JsonClientModule.integer(HypeState.state, "level", 1);
        long xp = JsonClientModule.lng(HypeState.state, "xp", 0);
        long need = JsonClientModule.lng(HypeState.state, "xpNeed", 0);
        pill(g, "Nivel " + lvl, x + w - 16 - (Gfx.width("Nivel " + lvl, 6.4f, true) + 10f), y + 14, FTheme.ACCENT);
        float frac = need <= 0 ? 1f : Math.min(1f, (float) xp / need);
        FUi.progress(g, "Progres nivel", need <= 0 ? "MAX" : num(xp) + " / " + num(need) + " XP", x + 16, y + 62, w - 32, frac, FTheme.ACCENT);
    }

    private void actions(GuiGraphics g, float x, float y, int mx, int my) {
        btn(g, "pf-bank", "Bancă", "card", x, y, 118, 30, FUi.PRIMARY, true, mx, my,
            () -> Minecraft.getInstance().setScreen(new ro.solarstudios.flowcity.bank.FlowBankScreen()));
        btn(g, "pf-jobs", "Joburi", "list", x + 126, y, 118, 30, FUi.SOFT, true, mx, my, ro.solarstudios.flowcity.fjobs.FJobsClient::open);
        btn(g, "pf-set", "Setări", "gear", x + 252, y, 118, 30, FUi.SOFT, true, mx, my,
            () -> Minecraft.getInstance().setScreen(new FlowSettingsScreen(this)));
    }
}
