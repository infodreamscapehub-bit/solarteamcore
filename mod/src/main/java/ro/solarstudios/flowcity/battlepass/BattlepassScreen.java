package ro.solarstudios.flowcity.battlepass;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Battle Pass: se deschide glisand din stanga (de la steaua aurie). Antet cu sezon/timp/nivel/XP, banda de niveluri cu
 * traseele FREE si PREMIUM (stari: blocat / in progres / completat / de revendicat / revendicat), CLAIM ALL,
 * cumparare Premium cu confirmare si misiunile zilnice/saptamanale. Totul vine de la server.
 */
public final class BattlepassScreen extends FScreen {
    private static final int W = 560;
    private static final int H = 334;
    private static final int GOLD = FTheme.GOLD;
    private final long opened = System.currentTimeMillis();
    private int scroll = -1;

    public BattlepassScreen() {
        super("Battle Pass", W, H);
    }

    private static String progress(BattlepassClient.Obj o) {
        if ("drive".equals(o.type)) return fmtKm(o.n) + " / " + fmtKm(o.t);
        if ("hours".equals(o.type)) return o.n + " / " + o.t + " min";
        if ("earn".equals(o.type)) return o.n + " / " + o.t + "$";
        return o.n + " / " + o.t;
    }

    private static String fmtKm(long meters) {
        if (meters < 1000) return meters + " m";
        return String.format(Locale.ROOT, "%.1f km", meters / 1000.0);
    }

    /** "12z 4h" pana la sfarsitul sezonului, sau "" daca data lipseste. */
    private static String timeLeft() {
        String e = BattlepassClient.seasonEnd;
        if (e == null || e.length() < 10) return "";
        try {
            long d = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(e.substring(0, 10)));
            if (d < 0) return "sezon încheiat";
            if (d == 0) return "se încheie azi";
            return "mai sunt " + d + (d == 1 ? " zi" : " zile");
        } catch (Exception ex) {
            return "";
        }
    }

    private int colsVisible() {
        return 7;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 340f);
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        g.pose().pushPose();
        g.pose().translate(-(1f - e) * (W + 60f), 0, 0);
        try {
            body(g, mx, my);
        } finally {
            g.pose().popPose();
        }
        overlays(g);
    }

    private void body(GuiGraphics g, int mx, int my) {
        shell(g);
        double now = System.currentTimeMillis() / 1000.0;
        BattlepassHud.draw(g, 14f, 6f, 0f, now);
        String sn = BattlepassClient.seasonNo > 0 ? "Sezonul " + BattlepassClient.seasonNo : "Sezon";
        tx(g, "BATTLE PASS", 62, 26, 13f, FTheme.TEXT);
        String sub = sn + (BattlepassClient.season.isEmpty() ? "" : " · " + BattlepassClient.season);
        String tl = timeLeft();
        t(g, clip(sub + (tl.isEmpty() ? "" : " · " + tl), 300, 7f, true), 62, 39, 7f, FTheme.MUTED);
        iconBtn(g, "bp-x", "close", W - 32, 14, 18, false, mx, my, this::onClose);
        float rx = W - 40;
        if (BattlepassClient.isAdmin) {
            rx -= 66;
            btn(g, "bp-admin", "EDITOR", "gear", rx, 15, 62, 16, FUi.SOFT, true, mx, my, BattlepassClient::openAdmin);
            rx -= 6;
        }
        String tier = BattlepassClient.premium ? "PREMIUM" : "FREE";
        float pw0 = Gfx.width(tier, 6.4f, true) + 10f;
        pill(g, tier, rx - pw0, 17, BattlepassClient.premium ? GOLD : FTheme.MUTED);
        FTheme.divider(g, 16, 52, W - 32);

        if (!BattlepassClient.enabled) {
            t(g, "Battle Pass-ul este dezactivat pe server.", 18, 80, 8f, FTheme.MUTED);
            return;
        }

        int lvl = BattlepassClient.level();
        long inLevel = lvl >= BattlepassClient.max ? BattlepassClient.per : BattlepassClient.xp % BattlepassClient.per;
        tx(g, "NIVEL " + lvl, 18, 70, 10f, FTheme.TEXT);
        t(g, "/ " + BattlepassClient.max, 18 + Gfx.width("NIVEL " + lvl, 10f, true) + 5, 70, 7f, FTheme.FAINT);
        String xpTxt = inLevel + " / " + BattlepassClient.per + " XP"
            + (BattlepassClient.running ? "" : " · sezon încheiat");
        tr(g, xpTxt, W - 18, 70, 7.5f, BattlepassClient.running ? FTheme.MUTED : FTheme.WARN);
        FUi.progress(g, 16, 76, W - 32, 7f, inLevel / (float) Math.max(1, BattlepassClient.per), GOLD);

        // butoane de actiune
        int pending = BattlepassClient.claimable;
        btn(g, "bp-claimall", pending > 0 ? "CLAIM ALL (" + pending + ")" : "CLAIM ALL", "check", 16, 90, 150, 20,
            pending > 0 ? FUi.PRIMARY : FUi.GHOST, pending > 0, mx, my, BattlepassClient::claimPending);
        if (BattlepassClient.premium) {
            Gfx.rrect(g, 174, 90, 170, 20, 10, FTheme.alpha(GOLD, 36));
            tc(g, "PREMIUM ACTIV · ȘTAMPILĂ PERMANENTĂ", 259, 103.6f, 6.6f, GOLD);
        } else if (BattlepassClient.premiumBuyable && BattlepassClient.running) {
            btn(g, "bp-buy", "PREMIUM · " + num(BattlepassClient.premiumCost) + "$", "star", 174, 90, 170, 20, FUi.SOFT, true, mx, my,
                () -> openModal(BattlepassClient::buyPremium));
        } else {
            Gfx.rrect(g, 174, 90, 170, 20, 10, FTheme.BG2);
            tc(g, "Premium indisponibil", 259, 103.6f, 6.6f, FTheme.FAINT);
        }

        strip(g, mx, my, lvl);
        missions(g);
        if (!BattlepassClient.badges.isEmpty() || !BattlepassClient.purchases.isEmpty()) {
            String s = BattlepassClient.badges.isEmpty() ? "" : "Insigne: " + String.join(", ", BattlepassClient.badges);
            t(g, clip(s, W - 40, 6f, true), 18, H - 6, 6f, FTheme.FAINT);
        }
        drawModal(g, "Cumpără Premium?", "Plătești " + num(BattlepassClient.premiumCost)
            + "$ din numerar. Premium rămâne activ pe tot sezonul și deblochează traseul de jos pentru toate nivelurile.",
            "CUMPĂRĂ", "ANULEAZĂ", false, mx, my);
    }

    private void strip(GuiGraphics g, int mx, int my, int lvl) {
        int n = BattlepassClient.rewards.size();
        int cols = colsVisible();
        int maxScroll = Math.max(0, n - cols);
        if (scroll < 0) scroll = Math.max(0, Math.min(maxScroll, lvl - 2));
        if (scroll > maxScroll) scroll = maxScroll;
        float x0 = 36f;
        float pitch = (W - 72f) / cols;
        float cw = pitch - 6f;
        iconBtn(g, "bp-l", "chev-left", 14, 150, 18, false, mx, my, () -> scroll = Math.max(0, scroll - cols));
        iconBtn(g, "bp-r", "chev-right", W - 32, 150, 18, false, mx, my, () -> scroll = Math.min(maxScroll, scroll + cols));
        for (int i = 0; i < cols && i + scroll < n; i++) {
            BattlepassClient.Reward r = BattlepassClient.rewards.get(i + scroll);
            float cx = x0 + i * pitch + cw / 2f;
            boolean done = r.level() <= lvl;
            boolean cur = r.level() == lvl + 1;
            if (i > 0) Gfx.rrect(g, cx - pitch, 120f, pitch - 10f, 2f, 1f, done ? FTheme.alpha(GOLD, 150) : FTheme.LINE);
            int nodeC = done ? GOLD : cur ? FTheme.SKY : FTheme.LINE;
            Gfx.disc(g, cx, 121f, 10f, FTheme.alpha(nodeC, done || cur ? 60 : 255));
            Gfx.disc(g, cx, 121f, 8.6f, done ? GOLD : FTheme.BG);
            if (cur) Gfx.ring(g, cx, 121f, 8f, 9.4f, FTheme.SKY, FTheme.SKY);
            if (done) FUi.icon(g, "check", cx, 121f, 9f, 0xFF1A1305);
            else tc(g, String.valueOf(r.level()), cx, 124f, 7.4f, cur ? FTheme.TEXT : FTheme.FAINT);
            if (done) tc(g, String.valueOf(r.level()), cx, 106f, 6.2f, FTheme.MUTED);
            cell(g, mx, my, cx - cw / 2f, 134f, cw, "free", "FREE", r.free, r.freeClaimed, done, true, r.level(), r.freeRare);
            cell(g, mx, my, cx - cw / 2f, 177f, cw, "premium", "PREMIUM", r.premium, r.premiumClaimed, done, BattlepassClient.premium,
                r.level(), r.premiumRare);
        }
        if (n > cols) {
            t(g, "niveluri " + (scroll + 1) + "–" + Math.min(n, scroll + cols) + " din " + n + " · rotița mouse-ului derulează", 38, 226f, 5.8f,
                FTheme.FAINT);
        }
    }

    private void cell(GuiGraphics g, int mx, int my, float x, float y, float w, String track, String cap, String label,
                      boolean claimed, boolean unlocked, boolean trackOk, int level, boolean rare) {
        float h = 38f;
        boolean has = label != null && !label.isEmpty();
        boolean can = has && unlocked && trackOk && !claimed;
        boolean hov = can && inr(mx, my, x, y, w, h);
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 380.0);
        int line = can ? FTheme.alpha(GOLD, (int) (120 + 110 * pulse)) : claimed ? FTheme.alpha(FTheme.OK, 120) : FTheme.LINE;
        int fill = can ? FTheme.mix(FTheme.alpha(GOLD, 30), FTheme.alpha(GOLD, 70), hov ? 1f : 0f)
            : claimed ? FTheme.alpha(FTheme.OK, 22) : FTheme.BG2;
        Gfx.rrect(g, x, y, w, h, 7f, line);
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 6f, fill);
        boolean prem = "premium".equals(track);
        t(g, cap, x + 5, y + 8.5f, 5.2f, prem ? FTheme.alpha(GOLD, 200) : FTheme.FAINT);
        if (rare && has) BattlepassHud.star(g, x + w - 7f, y + 7f, 4.2f, 1.9f, 0f, FTheme.ACCENT);
        if (!has) {
            tc(g, "—", x + w / 2f, y + 24f, 7f, FTheme.FAINT);
            return;
        }
        tc(g, clip(label, w - 6, 6.6f, true), x + w / 2f, y + 21.5f, 6.6f, unlocked ? FTheme.TEXT : FTheme.MUTED);
        String st;
        int sc2;
        if (claimed) {
            st = "LUAT";
            sc2 = FTheme.OK;
        } else if (!unlocked) {
            st = "NIVEL " + level;
            sc2 = FTheme.FAINT;
        } else if (!trackOk) {
            st = "PREMIUM";
            sc2 = FTheme.alpha(GOLD, 200);
        } else {
            st = "CLAIM";
            sc2 = GOLD;
        }
        tc(g, st, x + w / 2f, y + 33.5f, 5.6f, sc2);
        if (can) hit((int) x, (int) y, (int) w, (int) h, () -> BattlepassClient.claim(level, track));
    }

    private void missions(GuiGraphics g) {
        card(g, 16, 234, W - 32, 92);
        float colW = (W - 32 - 36) / 2f;
        for (int col = 0; col < 2; col++) {
            String period = col == 0 ? "daily" : "weekly";
            float x = 28 + col * (colW + 12);
            tx(g, col == 0 ? "ZILNICE" : "SĂPTĂMÂNALE", x, 249, 6.6f, GOLD);
            t(g, col == 0 ? "reset la miezul nopții" : "reset luni", x + colW - Gfx.width(col == 0 ? "reset la miezul nopții" : "reset luni", 5.6f, false), 249, 5.6f, FTheme.FAINT);
            float y = 256;
            int shown = 0;
            for (BattlepassClient.Obj o : BattlepassClient.objectives) {
                if (!period.equals(o.period)) continue;
                if (shown >= 4) break;
                int c = o.done ? FTheme.OK : FTheme.TEXT;
                t(g, clip(o.label, colW - 66, 6.6f, true), x, y + 8, 6.6f, c);
                tr(g, "+" + o.xp + " XP", x + colW, y + 8, 6.2f, o.done ? FTheme.OK : GOLD);
                FUi.progress(g, x, y + 11, colW - 64, 3f, o.n / (float) Math.max(1, o.t), o.done ? FTheme.OK : GOLD);
                tr(g, progress(o), x + colW, y + 15, 5.4f, FTheme.FAINT);
                y += 17.5f;
                shown++;
            }
            if (shown == 0) t(g, "Nu sunt misiuni configurate.", x, 270, 6.6f, FTheme.FAINT);
        }
    }

    /** Animatii peste ecran: nivel nou si recompensa rara. */
    private void overlays(GuiGraphics g) {
        long now = System.currentTimeMillis();
        long up = now - BattlepassClient.levelUpAt;
        if (BattlepassClient.levelUpAt > 0 && up < 2200) {
            float a = up < 300 ? up / 300f : up > 1800 ? (2200 - up) / 400f : 1f;
            String s = "NIVEL " + BattlepassClient.levelUpTo + "!";
            float w = Gfx.width(s, 11f, true) + 34f;
            float y = 56f - (1f - a) * 10f;
            Gfx.rrect(g, (W - w) / 2f, y, w, 24f, 12f, FTheme.alpha(GOLD, (int) (230 * a)));
            tc(g, s, W / 2f, y + 16.5f, 11f, FTheme.alpha(0xFF1A1305, (int) (255 * a)));
        }
        long rr = now - BattlepassClient.rareAt;
        if (BattlepassClient.rareAt > 0 && rr < 2600) {
            float a = rr < 250 ? rr / 250f : rr > 2200 ? (2600 - rr) / 400f : 1f;
            float cx = W / 2f;
            float cy = H / 2f;
            float k = Math.min(1f, rr / 900f);
            for (int i = 0; i < 14; i++) {
                double ang = i * Math.PI * 2 / 14 + rr / 900.0;
                float d = 22f + 110f * k * (0.6f + 0.4f * (i % 3) / 2f);
                BattlepassHud.star(g, cx + (float) Math.cos(ang) * d, cy + (float) Math.sin(ang) * d * 0.7f,
                    5f * (1f - k * 0.5f), 2.3f, (float) (rr * 0.2 + i * 20), FTheme.alpha(i % 2 == 0 ? GOLD : FTheme.ACCENT, (int) (230 * a * (1f - k * 0.45f))));
            }
            float w = Math.max(190f, Gfx.width(BattlepassClient.rareLabel, 9f, true) + 40f);
            Gfx.rrect(g, cx - w / 2f, cy - 24f, w, 48f, 14f, FTheme.alpha(0xFF0B0D11, (int) (235 * a)));
            Gfx.rrect(g, cx - w / 2f, cy - 24f, w, 48f, 14f, FTheme.alpha(GOLD, (int) (60 * a)));
            tc(g, "RECOMPENSĂ RARĂ", cx, cy - 6f, 6.8f, FTheme.alpha(GOLD, (int) (255 * a)));
            tc(g, clip(BattlepassClient.rareLabel, w - 20, 9f, true), cx, cy + 12f, 9f, FTheme.alpha(0xFFFFFFFF, (int) (255 * a)));
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!modalActive() && BattlepassClient.openKey != null && BattlepassClient.openKey.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta));
        return true;
    }
}
