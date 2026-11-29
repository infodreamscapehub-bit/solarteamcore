package ro.solarstudios.flowcity.battlepass;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Battle Pass (sticla intunecata, straturi translucide): antet cu arta procedurala a sezonului, traseele FREE / PREMIUM
 * derulabile cu 5 stari vizuale, previzualizare recompensa cu raritate, colectie cu cautare si filtre, centru de misiuni,
 * pagina Premium cu plata reala pe server, selector de sezoane cu arhiva si cinematica de Level Up.
 * Nimic nu se acorda din client: butoanele doar cer serverului.
 */
public final class BattlepassScreen extends FScreen {
    private static final int W = 720;
    private static final int H = 430;
    private static final int GOLD = FTheme.GOLD;
    private static final int TAB_TRACK = 0;
    private static final int TAB_COLL = 1;
    private static final int TAB_MISS = 2;
    private static final int TAB_PREM = 3;
    private static final int TAB_SEAS = 4;
    private static final String[] TABS = {"RECOMPENSE", "COLECȚIE", "MISIUNI", "PREMIUM", "SEZOANE"};
    private static final String[] RARITIES = {"", "COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "EXCLUSIVE"};

    private enum CS { LOCKED, PROGRESS, DONE, CLAIMABLE, CLAIMED, PREMIUM_LOCK }

    private final long opened = System.currentTimeMillis();
    private int tab = TAB_TRACK;
    private float scrollT = -1f;
    private float scrollF = -1f;
    private int selLv;
    private String selTrack = "free";
    private int filter;
    private int rarityFilter;
    private float collScroll;
    private float collScrollT;

    public BattlepassScreen() {
        super("Battle Pass", W, H);
    }

    // ------------------------------------------------------------------ ajutoare

    private static String dur(long s) {
        if (s <= 0) return "acum";
        long d = s / 86400;
        long h = (s % 86400) / 3600;
        long m = (s % 3600) / 60;
        if (d > 0) return d + "z " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return Math.max(1, m) + " min";
    }

    private static String fmtKm(long meters) {
        if (meters < 1000) return meters + " m";
        return String.format(Locale.ROOT, "%.1f km", meters / 1000.0);
    }

    private static String progressText(BattlepassClient.Obj o) {
        if ("drive".equals(o.type)) return fmtKm(o.n) + " / " + fmtKm(o.t);
        if ("hours".equals(o.type)) return o.n + " / " + o.t + " min";
        if ("earn".equals(o.type)) return o.n + " / " + o.t + "$";
        return o.n + " / " + o.t;
    }

    private static String timeLeft() {
        int d = BattlepassClient.endsInDays;
        if (d < 0) return "";
        if (d == 0) return "se încheie azi";
        return "mai sunt " + d + (d == 1 ? " zi" : " zile");
    }

    private CS stateOf(BattlepassClient.Reward r, boolean prem) {
        String label = prem ? r.premium : r.free;
        boolean has = label != null && !label.isEmpty();
        boolean claimed = prem ? r.premiumClaimed : r.freeClaimed;
        int cur = BattlepassClient.lv;
        if (r.lv > cur + 1) return CS.LOCKED;
        if (r.lv == cur + 1) return CS.PROGRESS;
        if (!has) return CS.DONE;
        if (claimed) return CS.CLAIMED;
        if (prem && !BattlepassClient.premium) return CS.PREMIUM_LOCK;
        return CS.CLAIMABLE;
    }

    private static String stateLabel(CS s) {
        switch (s) {
            case LOCKED:
                return "BLOCAT";
            case PROGRESS:
                return "ÎN CURS";
            case DONE:
                return "COMPLETAT";
            case CLAIMABLE:
                return "COLECTEAZĂ";
            case CLAIMED:
                return "COLECTAT";
            default:
                return "PREMIUM";
        }
    }

    private static int stateColor(CS s) {
        switch (s) {
            case LOCKED:
                return FTheme.FAINT;
            case PROGRESS:
                return FTheme.SKY;
            case DONE:
                return FTheme.MUTED;
            case CLAIMABLE:
                return GOLD;
            case CLAIMED:
                return FTheme.OK;
            default:
                return FTheme.alpha(GOLD, 190);
        }
    }

    private static String rarityOf(BattlepassClient.Reward r, boolean prem) {
        return prem ? r.premiumRarity : r.freeRarity;
    }

    private static String labelOf(BattlepassClient.Reward r, boolean prem) {
        return prem ? r.premium : r.free;
    }

    private static boolean hasReward(BattlepassClient.Reward r, boolean prem) {
        String l = labelOf(r, prem);
        return l != null && !l.isEmpty();
    }

    private void scissorL(float x, float y, float w, float h) {
        Ui.scissor(Math.round(ox + x * sc), Math.round(oy + y * sc), Math.max(0, Math.round(w * sc)), Math.max(0, Math.round(h * sc)));
    }

    /** Zona de click intersectata cu fereastra vizibila (celulele ppe jumatate iesite nu "fura" click-uri). */
    private void hitClip(float x, float y, float w, float h, float vx, float vy, float vw, float vh, Runnable a) {
        float x0 = Math.max(x, vx);
        float y0 = Math.max(y, vy);
        float x1 = Math.min(x + w, vx + vw);
        float y1 = Math.min(y + h, vy + vh);
        if (x1 - x0 < 2f || y1 - y0 < 2f) return;
        hit((int) x0, (int) y0, (int) (x1 - x0), (int) (y1 - y0), a);
    }

    // ------------------------------------------------------------------ cadru

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 520f);
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        g.pose().pushPose();
        g.pose().translate(W / 2f, H / 2f + (1f - e) * 16f, 0);
        float k = 0.95f + 0.05f * e;
        g.pose().scale(k, k, 1f);
        g.pose().translate(-W / 2f, -H / 2f, 0);
        try {
            body(g, mx, my, e);
        } finally {
            g.pose().popPose();
        }
        // cinematica Level Up deasupra tuturor
        BattlepassFx.levelUp(g, W, H);
        rareOverlay(g);
    }

    private void body(GuiGraphics g, int mx, int my, float open) {
        FTheme.shadow(g, 0, 0, W, H, 16f);
        // sticla: panou + straturi translucide (fara blur real: nu exista in 1.16.5 fara shader)
        FTheme.panel(g, 0, 0, W, H, 16f, 0xF2101419, FTheme.LINE);
        Gfx.rrect(g, 1, 1, W - 2, H * 0.5f, 15f, FTheme.alpha(0xFFFFFF, 10), FTheme.alpha(0xFFFFFF, 0));
        double now = System.currentTimeMillis() / 1000.0;

        header(g, mx, my, now, open);

        if (!BattlepassClient.enabled) {
            FUi.empty(g, "lock", "Battle Pass dezactivat", "Sistemul e oprit pe acest server.", W / 2f, 250f, 320f);
            return;
        }
        tabs(g, mx, my);
        if (!BattlepassClient.visible) {
            FUi.empty(g, "clock", "Sezon în pregătire", "Sezonul nou nu a fost publicat încă. Revino în curând.", W / 2f, 260f, 340f);
            return;
        }
        switch (tab) {
            case TAB_COLL:
                collection(g, mx, my);
                break;
            case TAB_MISS:
                missions(g);
                break;
            case TAB_PREM:
                premiumPage(g, mx, my);
                break;
            case TAB_SEAS:
                seasons(g, mx, my);
                break;
            default:
                track(g, mx, my);
        }
        if (selLv > 0) previewCard(g, mx, my);
        drawModal(g, "Cumpără Premium?", "Plătești " + num(BattlepassClient.premiumCost)
            + "$ din numerar. Premium rămâne activ pe tot sezonul și deblochează traseul de jos la toate nivelurile.",
            "CUMPĂRĂ", "ANULEAZĂ", false, mx, my);
    }

    // ------------------------------------------------------------------ antet

    private void header(GuiGraphics g, int mx, int my, double now, float open) {
        float hx = 10f;
        float hy = 10f;
        float hw = W - 20f;
        float hh = 80f;
        scissorL(hx, hy, hw, hh);
        BattlepassFx.hero(g, BattlepassClient.theme, hx, hy, hw, hh, now, 0f);
        // reflex care trece o data la deschidere
        if (open < 1f) {
            float sx = hx - 60f + open * (hw + 120f);
            Gfx.poly(g, new float[] {sx, hy, sx + 40f, hy, sx - 20f, hy + hh}, FTheme.alpha(0xFFFFFF, (int) (46 * (1f - open))));
            Gfx.poly(g, new float[] {sx + 40f, hy, sx - 20f, hy + hh, sx - 60f, hy + hh}, FTheme.alpha(0xFFFFFF, (int) (46 * (1f - open))));
        }
        Ui.endScissor();
        Gfx.rrect(g, hx, hy + hh - 1f, hw, 1f, 0, FTheme.alpha(0xFFFFFF, 26));

        String sn = BattlepassClient.seasonNo > 0 ? "SEZONUL " + BattlepassClient.seasonNo : "SEZON";
        tx(g, "BATTLE PASS · " + sn, 28, 30, 6.8f, FTheme.alpha(GOLD, 235));
        String name = BattlepassClient.season.isEmpty() ? "Battle Pass" : BattlepassClient.season;
        tx(g, clip(name, 330, 17f, true), 28, 52, 17f, FTheme.TEXT);
        String tl = timeLeft();
        String sub = (tl.isEmpty() ? "" : tl) + (BattlepassClient.descr.isEmpty() ? "" : (tl.isEmpty() ? "" : " · ") + BattlepassClient.descr);
        if (!BattlepassClient.running && BattlepassClient.visible && !BattlepassClient.preview) {
            sub = "sezon încheiat · recompensele deblocate se pot colecta";
        }
        t(g, clip(sub, 340, 7f, true), 28, 69, 7f, FTheme.MUTED);

        // nivel + XP
        int lvl = BattlepassClient.lv;
        boolean full = lvl >= BattlepassClient.max;
        long inLevel = full ? BattlepassClient.per : BattlepassClient.xp % BattlepassClient.per;
        float mcx = W - 56f;
        float mcy = 56f;
        Gfx.disc(g, mcx, mcy, 26f, FTheme.alpha(GOLD, 34));
        Gfx.disc(g, mcx, mcy, 21f, 0xF00E1117);
        Gfx.ring(g, mcx, mcy, 19.2f, 21f, GOLD, GOLD);
        Gfx.arc(g, mcx, mcy, 24.4f, 2.4f, -90f, -90f + 360f * (inLevel / (float) Math.max(1, BattlepassClient.per)), (ax, ay) -> GOLD, 1f);
        tc(g, String.valueOf(lvl), mcx, mcy + 4f, 14f, FTheme.TEXT);
        tc(g, "NIVEL", mcx, mcy - 10f, 5.2f, FTheme.MUTED);
        tr(g, "NIVEL " + lvl + " / " + BattlepassClient.max, W - 96, 44, 8f, FTheme.TEXT);
        FUi.progress(g, W - 280, 52, 184, 6f, inLevel / (float) Math.max(1, BattlepassClient.per), GOLD);
        tr(g, inLevel + " / " + BattlepassClient.per + " XP", W - 96, 72, 6.8f, FTheme.MUTED);

        // butoane de colt
        iconBtn(g, "bp-x", "close", W - 34, 16, 18, false, mx, my, this::onClose);
        float rx = W - 40;
        if (BattlepassClient.isAdmin) {
            rx -= 62;
            btn(g, "bp-admin", "EDITOR", "gear", rx, 16, 58, 16, FUi.SOFT, true, mx, my, BattlepassClient::openAdmin);
            rx -= 6;
        }
        String tier = BattlepassClient.premium ? "PREMIUM" : "FREE";
        float tw = Gfx.width(tier, 6.4f, true) + 10f;
        pill(g, tier, rx - tw, 18, BattlepassClient.premium ? GOLD : FTheme.MUTED);
        if (BattlepassClient.preview) {
            float pw0 = Gfx.width("PREVIZUALIZARE", 6.4f, true) + 10f;
            pill(g, "PREVIZUALIZARE", rx - tw - 6 - pw0, 18, FTheme.SKY);
        } else if (!"PUBLISHED".equals(BattlepassClient.status)) {
            String st = "DRAFT".equals(BattlepassClient.status) ? "DRAFT" : "ARHIVAT";
            float pw0 = Gfx.width(st, 6.4f, true) + 10f;
            pill(g, st, rx - tw - 6 - pw0, 18, FTheme.WARN);
        }
    }

    private void tabs(GuiGraphics g, int mx, int my) {
        float x = 16f;
        float y = 98f;
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            x += chipAt(g, "bp-tab" + i, TABS[i], x, y, 22f, tab == i, mx, my, () -> {
                tab = ti;
                selLv = 0;
            });
        }
        if (BattlepassClient.preview) {
            btn(g, "bp-exit-prev", "IEȘI DIN PREVIZUALIZARE", "close", W - 214, y, 120, 22, FUi.GHOST, true, mx, my, BattlepassClient::refresh);
        }
        int pending = BattlepassClient.claimable;
        boolean en = pending > 0 && !BattlepassClient.preview;
        btn(g, "bp-claimall", pending > 0 ? "COLECTEAZĂ TOT (" + pending + ")" : "COLECTEAZĂ TOT", "check", W - 154, y, 138, 22,
            en ? FUi.PRIMARY : FUi.GHOST, en, mx, my, BattlepassClient::claimPending);
        FTheme.divider(g, 16, 126, W - 32);
    }

    // ------------------------------------------------------------------ traseu

    private void track(GuiGraphics g, int mx, int my) {
        int n = BattlepassClient.rewards.size();
        float vx = 92f;
        float vw = W - vx - 44f;
        float pitch = 88f;
        float cw = 80f;
        float cols = vw / pitch;
        float maxScroll = Math.max(0f, n - cols);
        if (scrollT < 0f) {
            scrollT = Math.max(0f, Math.min(maxScroll, BattlepassClient.lv - 2f));
            scrollF = scrollT;
        }
        scrollT = Math.max(0f, Math.min(maxScroll, scrollT));
        scrollF += (scrollT - scrollF) * 0.2f;
        if (Math.abs(scrollT - scrollF) < 0.003f) scrollF = scrollT;

        // etichetele traseelor
        float ry1 = 168f;
        float ry2 = 268f;
        float rh = 92f;
        trackLabel(g, "FREE", ry1, rh, FTheme.MUTED, false);
        trackLabel(g, "PREMIUM", ry2, rh, GOLD, true);

        scissorL(vx - 4f, 130f, vw + 8f, 250f);
        int first = Math.max(0, (int) Math.floor(scrollF) - 1);
        int lastI = Math.min(n - 1, (int) Math.ceil(scrollF + cols) + 1);
        // linia continua a nodurilor
        float lineY = 148f;
        Gfx.rrect(g, vx - 4f, lineY - 1f, vw + 8f, 2f, 1f, FTheme.LINE);
        float prog = (BattlepassClient.lv - 0.5f - scrollF) * pitch + vx + cw / 2f;
        if (prog > vx - 4f) Gfx.rrect(g, vx - 4f, lineY - 1f, Math.min(vw + 8f, prog - (vx - 4f)), 2f, 1f, FTheme.alpha(GOLD, 200));
        for (int i = first; i <= lastI; i++) {
            BattlepassClient.Reward r = BattlepassClient.rewards.get(i);
            float x = vx + (i - scrollF) * pitch;
            float cx = x + cw / 2f;
            node(g, cx, lineY, r.lv);
            cell(g, mx, my, x, ry1, cw, rh, r, false, vx, vw);
            cell(g, mx, my, x, ry2, cw, rh, r, true, vx, vw);
        }
        Ui.endScissor();
        // margini care se estompeaza
        Gfx.rrect(g, vx - 4f, 130f, 14f, 250f, 0, FTheme.alpha(0xFF101419, 230), FTheme.alpha(0xFF101419, 0));
        iconBtn(g, "bp-l", "chev-left", 66, 240, 20, false, mx, my, () -> scrollT = Math.max(0f, scrollT - Math.max(1f, cols - 1f)));
        iconBtn(g, "bp-r", "chev-right", W - 38, 240, 20, false, mx, my, () -> scrollT = Math.min(maxScroll, scrollT + Math.max(1f, cols - 1f)));

        // legenda starilor + pozitie
        float lx = 20f;
        CS[] all = {CS.LOCKED, CS.PROGRESS, CS.DONE, CS.CLAIMABLE, CS.CLAIMED, CS.PREMIUM_LOCK};
        for (CS s : all) {
            Gfx.disc(g, lx + 3f, 391f, 3f, stateColor(s));
            t(g, stateLabel(s), lx + 10f, 393.4f, 5.6f, FTheme.MUTED);
            lx += Gfx.width(stateLabel(s), 5.6f, false) + 24f;
        }
        String pos = "niveluri " + (int) (scrollF + 1) + "–" + Math.min(n, (int) (scrollF + cols)) + " din " + n + " · rotița mouse-ului sau ← → derulează";
        tr(g, pos, W - 20, 393.4f, 5.6f, FTheme.FAINT);
        if (n == 0) FUi.empty(g, "star", "Nicio recompensă", "Nu sunt recompense configurate.", W / 2f, 250f, 280f);
    }

    private void trackLabel(GuiGraphics g, String s, float y, float h, int c, boolean prem) {
        Gfx.rrect(g, 16f, y, 6f, h, 3f, FTheme.alpha(c, prem ? 230 : 120));
        tx(g, s, 28f, y + h / 2f - 2f, 7f, c);
        t(g, prem ? (BattlepassClient.premium ? "activ" : "blocat") : "gratuit", 28f, y + h / 2f + 8f, 5.8f, FTheme.FAINT);
    }

    private void node(GuiGraphics g, float cx, float cy, int lv) {
        boolean done = lv <= BattlepassClient.lv;
        boolean cur = lv == BattlepassClient.lv + 1;
        boolean spl = BattlepassClient.special.contains(lv);
        int c = spl ? 0xFFFF8A3D : done ? GOLD : cur ? FTheme.SKY : FTheme.LINE;
        float r = spl ? 12f : 9.5f;
        if (spl) Gfx.disc(g, cx, cy, r + 4f, FTheme.alpha(c, 40));
        Gfx.disc(g, cx, cy, r, FTheme.alpha(c, done || cur || spl ? 70 : 255));
        Gfx.disc(g, cx, cy, r - 1.6f, done ? c : 0xFF0F1318);
        if (cur) Gfx.ring(g, cx, cy, r - 1.2f, r + 0.4f, FTheme.SKY, FTheme.SKY);
        if (spl && !done) Gfx.ring(g, cx, cy, r - 1.2f, r + 0.4f, c, c);
        if (done) FUi.icon(g, "check", cx, cy, 9f, 0xFF1A1305);
        else tc(g, String.valueOf(lv), cx, cy + 2.8f, 7.6f, cur ? FTheme.TEXT : FTheme.FAINT);
        if (spl) tc(g, "SPECIAL", cx, cy - 15f, 5.2f, 0xFFFF8A3D);
        else if (done) tc(g, String.valueOf(lv), cx, cy - 14f, 5.8f, FTheme.FAINT);
    }

    private void cell(GuiGraphics g, int mx, int my, float x, float y, float w, float h, BattlepassClient.Reward r, boolean prem,
                      float vx, float vw) {
        CS s = stateOf(r, prem);
        boolean has = hasReward(r, prem);
        String rar = rarityOf(r, prem);
        int rc = BattlepassFx.rarityColor(rar);
        boolean vis = inr(mx, my, Math.max(x, vx), y, Math.min(x + w, vx + vw) - Math.max(x, vx), h);
        boolean hov = has && vis;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 360.0);
        boolean locked = s == CS.LOCKED || s == CS.PREMIUM_LOCK;
        int line = s == CS.CLAIMABLE ? FTheme.alpha(GOLD, (int) (130 + 120 * pulse))
            : s == CS.CLAIMED ? FTheme.alpha(FTheme.OK, 140)
            : s == CS.PROGRESS ? FTheme.alpha(FTheme.SKY, 170)
            : hov ? 0xFF49505D : FTheme.LINE;
        int top = s == CS.CLAIMABLE ? FTheme.alpha(GOLD, 52) : s == CS.CLAIMED ? FTheme.alpha(FTheme.OK, 26) : 0xFF171B22;
        if (s == CS.CLAIMABLE) Gfx.disc(g, x + w / 2f, y + 38f, 46f, FTheme.alpha(GOLD, 38), FTheme.alpha(GOLD, 0), 0, 0);
        Gfx.rrect(g, x, y, w, h, 9f, line);
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 8f, hov ? FTheme.mix(top, 0xFF262D39, 0.5f) : top, 0xFF12161C);
        if (!has) {
            tc(g, s == CS.DONE ? "—" : "", x + w / 2f, y + h / 2f + 3f, 9f, FTheme.FAINT);
            if (s == CS.PROGRESS) progressBar(g, x, y, w, h);
            return;
        }
        // banda de raritate + sclipire pentru raritati mari
        Gfx.rrect(g, x + 8f, y + 1.5f, w - 16f, 2f, 1f, rc);
        if (BattlepassFx.showy(rar) && !locked) {
            Gfx.rrect(g, x + 1f, y + 2f, w - 2f, 26f, 8f, FTheme.alpha(rc, 36), FTheme.alpha(rc, 0));
        }
        Gfx.disc(g, x + w / 2f, y + 36f, 21f, FTheme.alpha(rc, locked ? 14 : 30), FTheme.alpha(rc, 0), 0, 0);
        BattlepassFx.rewardIcon(g, prem ? r.premiumType : r.freeType, prem ? r.premiumMat : r.freeMat, x + w / 2f, y + 36f, 30f, rc);
        if (locked) {
            Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 8f, FTheme.alpha(0xFF0B0D11, 150));
            FUi.icon(g, "lock", x + w / 2f, y + 36f, 13f, s == CS.PREMIUM_LOCK ? FTheme.alpha(GOLD, 230) : FTheme.FAINT);
        }
        if (s == CS.CLAIMED) {
            Gfx.disc(g, x + w - 11f, y + 12f, 7f, FTheme.OK);
            FUi.icon(g, "check", x + w - 11f, y + 12f, 8f, 0xFF04230F);
        }
        tc(g, clip(labelOf(r, prem), w - 8f, 6.6f, true), x + w / 2f, y + 66f, 6.6f, locked ? FTheme.MUTED : FTheme.TEXT);
        tc(g, BattlepassFx.rarityLabel(rar), x + w / 2f, y + 76f, 5.2f, FTheme.alpha(rc, locked ? 150 : 255));
        // pastila de stare
        int sc2 = stateColor(s);
        float pw0 = Gfx.width(stateLabel(s), 5.4f, true) + 12f;
        Gfx.rrect(g, x + (w - pw0) / 2f, y + h - 13f, pw0, 10f, 5f, FTheme.alpha(sc2, s == CS.CLAIMABLE ? 255 : 44));
        tc(g, stateLabel(s), x + w / 2f, y + h - 5.6f, 5.4f, s == CS.CLAIMABLE ? 0xFF1A1305 : sc2);
        if (s == CS.PROGRESS) progressBar(g, x, y, w, h);
        final int lvf = r.lv;
        final String tr = prem ? "premium" : "free";
        hitClip(x, y, w, h, vx, 130f, vw, 250f, () -> {
            selLv = lvf;
            selTrack = tr;
        });
    }

    private void progressBar(GuiGraphics g, float x, float y, float w, float h) {
        long inLevel = BattlepassClient.xp % BattlepassClient.per;
        float f = inLevel / (float) Math.max(1, BattlepassClient.per);
        FUi.progress(g, x + 8f, y + h - 17f, w - 16f, 3f, f, FTheme.SKY);
    }

    // ------------------------------------------------------------------ previzualizare recompensa

    private BattlepassClient.Reward selReward() {
        for (BattlepassClient.Reward r : BattlepassClient.rewards) if (r.lv == selLv) return r;
        return null;
    }

    private void previewCard(GuiGraphics g, int mx, int my) {
        BattlepassClient.Reward r = selReward();
        if (r == null) {
            selLv = 0;
            return;
        }
        boolean prem = "premium".equals(selTrack);
        if (!hasReward(r, prem)) {
            selLv = 0;
            return;
        }
        // fundal care captureaza click-ul (inchide); apoi cardul (nu inchide)
        hit(0, 0, W, H, () -> selLv = 0);
        Gfx.rrect(g, 0, 0, W, H, 16f, FTheme.alpha(0xFF05070B, 190));
        float cw = 340f;
        float ch = 214f;
        float cx0 = (W - cw) / 2f;
        float cy0 = (H - ch) / 2f + 10f;
        hit((int) cx0, (int) cy0, (int) cw, (int) ch, () -> {});
        String rar = rarityOf(r, prem);
        int rc = BattlepassFx.rarityColor(rar);
        FTheme.shadow(g, cx0, cy0, cw, ch, 14f);
        FTheme.panel(g, cx0, cy0, cw, ch, 14f, 0xFA131820, rc);
        Gfx.rrect(g, cx0 + 1f, cy0 + 1f, cw - 2f, 70f, 13f, FTheme.alpha(rc, 46), FTheme.alpha(rc, 0));
        Gfx.disc(g, cx0 + 64f, cy0 + 62f, 52f, FTheme.alpha(rc, 60), FTheme.alpha(rc, 0), 0, 0);
        BattlepassFx.rewardIcon(g, prem ? r.premiumType : r.freeType, prem ? r.premiumMat : r.freeMat, cx0 + 64f, cy0 + 62f, 64f, rc);
        tx(g, BattlepassFx.rarityLabel(rar), cx0 + 120f, cy0 + 34f, 7f, rc);
        tx(g, clip(labelOf(r, prem), cw - 140f, 13f, true), cx0 + 120f, cy0 + 54f, 13f, FTheme.TEXT);
        t(g, (prem ? "Traseu PREMIUM" : "Traseu FREE") + " · nivel " + r.lv, cx0 + 120f, cy0 + 68f, 7f, FTheme.MUTED);
        String descr = prem ? r.premiumDescr : r.freeDescr;
        if (descr == null || descr.isEmpty()) descr = typeText(prem ? r.premiumType : r.freeType);
        t(g, clip(descr, cw - 140f, 7f, true), cx0 + 120f, cy0 + 86f, 7f, FTheme.FAINT);
        FTheme.divider(g, cx0 + 14f, cy0 + 122f, cw - 28f);
        CS s = stateOf(r, prem);
        int sc2 = stateColor(s);
        Gfx.disc(g, cx0 + 22f, cy0 + 142f, 4f, sc2);
        tx(g, stateLabel(s), cx0 + 32f, cy0 + 145f, 7.4f, sc2);
        String why;
        switch (s) {
            case LOCKED:
                why = "Ajungi la nivelul " + r.lv + " ca să o deblochezi.";
                break;
            case PROGRESS:
                why = "Nivelul curent: mai ai " + (BattlepassClient.per - BattlepassClient.xp % BattlepassClient.per) + " XP.";
                break;
            case CLAIMED:
                why = "Ai colectat deja această recompensă.";
                break;
            case PREMIUM_LOCK:
                why = "Necesită Premium (" + num(BattlepassClient.premiumCost) + "$).";
                break;
            case CLAIMABLE:
                why = BattlepassClient.preview ? "Previzualizare: nu se poate colecta." : "Gata de colectat.";
                break;
            default:
                why = "Nivel completat.";
        }
        t(g, clip(why, cw - 40f, 7f, true), cx0 + 18f, cy0 + 162f, 7f, FTheme.MUTED);
        final int lvf = r.lv;
        final String trf = selTrack;
        boolean can = s == CS.CLAIMABLE && !BattlepassClient.preview;
        if (s == CS.PREMIUM_LOCK && BattlepassClient.premiumBuyable && BattlepassClient.running) {
            btn(g, "bp-pv-buy", "VEZI PREMIUM", "star", cx0 + cw - 132f, cy0 + ch - 34f, 118f, 22f, FUi.SOFT, true, mx, my, () -> {
                selLv = 0;
                tab = TAB_PREM;
            });
        } else {
            btn(g, "bp-pv-claim", "COLECTEAZĂ", "check", cx0 + cw - 132f, cy0 + ch - 34f, 118f, 22f,
                can ? FUi.PRIMARY : FUi.GHOST, can, mx, my, () -> {
                    BattlepassClient.claim(lvf, trf);
                    selLv = 0;
                });
        }
        btn(g, "bp-pv-close", "ÎNCHIDE", null, cx0 + 14f, cy0 + ch - 34f, 90f, 22f, FUi.GHOST, true, mx, my, () -> selLv = 0);
    }

    private static String typeText(String type) {
        switch (type == null ? "" : type) {
            case "money":
                return "Bani cash, intră direct în portofel.";
            case "bank":
                return "Sumă virată în contul tău bancar.";
            case "item":
                return "Item primit în inventar.";
            case "fcitem":
                return "Item FlowCity cu serie unică.";
            case "xp":
                return "Experiență vanilla.";
            case "badge":
                return "Insignă / titlu pe profilul tău.";
            case "command":
                return "Premiu special de sezon.";
            default:
                return "Recompensă de sezon.";
        }
    }

    // ------------------------------------------------------------------ colectie

    private boolean matches(BattlepassClient.Reward r, boolean prem) {
        if (!hasReward(r, prem)) return false;
        CS s = stateOf(r, prem);
        switch (filter) {
            case 1:
                if (prem) return false;
                break;
            case 2:
                if (!prem) return false;
                break;
            case 3:
                if (s != CS.CLAIMABLE) return false;
                break;
            case 4:
                if (s != CS.CLAIMED) return false;
                break;
            case 5:
                if (s != CS.LOCKED && s != CS.PREMIUM_LOCK && s != CS.PROGRESS) return false;
                break;
            default:
        }
        String rar = rarityOf(r, prem);
        if (!RARITIES[rarityFilter].isEmpty() && !RARITIES[rarityFilter].equalsIgnoreCase(rar)) return false;
        String q = text("bp-q").trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty()) {
            String hay = (labelOf(r, prem) + " " + BattlepassFx.rarityLabel(rar) + " nivel " + r.lv + (prem ? " premium" : " free")).toLowerCase(Locale.ROOT);
            if (!hay.contains(q)) return false;
        }
        return true;
    }

    @Override
    protected void onInputChanged(String id) {
        collScrollT = 0f;
    }

    private void collection(GuiGraphics g, int mx, int my) {
        input(g, "bp-q", "Caută recompensă, raritate sau nivel…", 16, 134, 214, 20, 24, mx, my);
        float x = 240f;
        String[] f = {"TOATE", "FREE", "PREMIUM", "DE COLECTAT", "COLECTATE", "BLOCATE"};
        for (int i = 0; i < f.length; i++) {
            final int fi = i;
            x += chipAt(g, "bp-f" + i, f[i], x, 134, 20, filter == i, mx, my, () -> {
                filter = fi;
                collScrollT = 0f;
            });
        }
        String rl = rarityFilter == 0 ? "RARITATE: TOATE" : "RARITATE: " + BattlepassFx.rarityLabel(RARITIES[rarityFilter]);
        float rw = FUi.chipWidth(rl, 20f, false);
        FUi.chip(g, "bp-rf", rl, W - 16 - rw, 134, rw, 20, rarityFilter != 0, 0, mx, my);
        hit((int) (W - 16 - rw), 134, (int) rw, 20, () -> rarityFilter = (rarityFilter + 1) % RARITIES.length);

        List<int[]> items = new ArrayList<>();
        for (int i = 0; i < BattlepassClient.rewards.size(); i++) {
            BattlepassClient.Reward r = BattlepassClient.rewards.get(i);
            if (matches(r, false)) items.add(new int[] {i, 0});
            if (matches(r, true)) items.add(new int[] {i, 1});
        }
        float vx = 16f;
        float vy = 164f;
        float vw = W - 32f;
        float vh = H - vy - 14f;
        float tw = 106f;
        float th = 84f;
        int cols = Math.max(1, (int) ((vw + 8f) / (tw + 8f)));
        int rows = (items.size() + cols - 1) / cols;
        float contentH = rows * (th + 8f);
        float maxS = Math.max(0f, contentH - vh);
        collScrollT = Math.max(0f, Math.min(maxS, collScrollT));
        collScroll += (collScrollT - collScroll) * 0.25f;
        if (items.isEmpty()) {
            FUi.empty(g, "search", "Nicio recompensă", "Schimbă filtrele sau căutarea.", W / 2f, 280f, 300f);
            return;
        }
        scissorL(vx, vy, vw, vh);
        for (int k = 0; k < items.size(); k++) {
            int[] it = items.get(k);
            BattlepassClient.Reward r = BattlepassClient.rewards.get(it[0]);
            boolean prem = it[1] == 1;
            float gx = vx + (k % cols) * (tw + 8f);
            float gy = vy + (k / cols) * (th + 8f) - collScroll;
            if (gy + th < vy || gy > vy + vh) continue;
            tile(g, mx, my, gx, gy, tw, th, r, prem, vx, vy, vw, vh);
        }
        Ui.endScissor();
        if (maxS > 0f) FUi.scrollbar(g, W - 10f, vy, vh, contentH, vh, collScroll);
    }

    private void tile(GuiGraphics g, int mx, int my, float x, float y, float w, float h, BattlepassClient.Reward r, boolean prem,
                      float vx, float vy, float vw, float vh) {
        CS s = stateOf(r, prem);
        String rar = rarityOf(r, prem);
        int rc = BattlepassFx.rarityColor(rar);
        boolean hov = inr(mx, my, x, y, w, h) && inr(mx, my, vx, vy, vw, vh);
        boolean locked = s == CS.LOCKED || s == CS.PREMIUM_LOCK;
        Gfx.rrect(g, x, y, w, h, 9f, hov ? 0xFF49505D : s == CS.CLAIMABLE ? FTheme.alpha(GOLD, 200) : FTheme.LINE);
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 8f, FTheme.mix(0xFF171B22, FTheme.alpha(rc, 255), hov ? 0.12f : 0.05f), 0xFF12161C);
        Gfx.rrect(g, x + 8f, y + 1.5f, w - 16f, 2f, 1f, rc);
        BattlepassFx.rewardIcon(g, prem ? r.premiumType : r.freeType, prem ? r.premiumMat : r.freeMat, x + 22f, y + 30f, 28f, rc);
        if (locked) {
            Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 8f, FTheme.alpha(0xFF0B0D11, 120));
            FUi.icon(g, "lock", x + 22f, y + 30f, 11f, FTheme.alpha(0xFFFFFF, 190));
        }
        tx(g, clip(labelOf(r, prem), w - 52f, 7f, true), x + 42f, y + 26f, 7f, locked ? FTheme.MUTED : FTheme.TEXT);
        t(g, "Nivel " + r.lv + (prem ? " · Premium" : " · Free"), x + 42f, y + 37f, 5.6f, FTheme.FAINT);
        tx(g, BattlepassFx.rarityLabel(rar), x + 10f, y + 58f, 5.8f, rc);
        int sc2 = stateColor(s);
        float pw0 = Gfx.width(stateLabel(s), 5.2f, true) + 10f;
        Gfx.rrect(g, x + w - pw0 - 8f, y + h - 17f, pw0, 10f, 5f, FTheme.alpha(sc2, 44));
        tc(g, stateLabel(s), x + w - pw0 / 2f - 8f, y + h - 9.6f, 5.2f, sc2);
        final int lvf = r.lv;
        final String trf = prem ? "premium" : "free";
        hitClip(x, y, w, h, vx, vy, vw, vh, () -> {
            selLv = lvf;
            selTrack = trf;
        });
    }

    // ------------------------------------------------------------------ misiuni

    private void missions(GuiGraphics g) {
        float colW = (W - 32f - 24f) / 3f;
        String[] cats = {"daily", "weekly", "roleplay"};
        String[] names = {"ZILNICE", "SĂPTĂMÂNALE", "ROLEPLAY"};
        long since = (System.currentTimeMillis() - BattlepassClient.stateAt) / 1000L;
        for (int c = 0; c < 3; c++) {
            float x = 16f + c * (colW + 12f);
            card(g, x, 134f, colW, H - 134f - 14f);
            tx(g, names[c], x + 12f, 154f, 7.6f, GOLD);
            String reset;
            if (c == 0) reset = "reset în " + dur(BattlepassClient.dailyReset - since);
            else if (c == 1) reset = "reset în " + dur(BattlepassClient.weeklyReset - since);
            else reset = "legate de joburi";
            tr(g, reset, x + colW - 12f, 154f, 5.8f, FTheme.FAINT);
            FTheme.divider(g, x + 10f, 162f, colW - 20f);
            float y = 172f;
            int shown = 0;
            for (BattlepassClient.Obj o : BattlepassClient.objectives) {
                if (!cats[c].equals(o.cat)) continue;
                if (shown >= 6) break;
                int col = o.done ? FTheme.OK : FTheme.TEXT;
                if (o.done) {
                    Gfx.disc(g, x + 18f, y + 6f, 5.5f, FTheme.OK);
                    FUi.icon(g, "check", x + 18f, y + 6f, 7f, 0xFF04230F);
                } else {
                    Gfx.ring(g, x + 18f, y + 6f, 4.2f, 5.5f, FTheme.alpha(GOLD, 200), FTheme.alpha(GOLD, 200));
                }
                t(g, clip(o.label, colW - 100f, 6.8f, true), x + 30f, y + 8f, 6.8f, col);
                tr(g, "+" + o.xp + " XP", x + colW - 12f, y + 8f, 6.4f, o.done ? FTheme.OK : GOLD);
                FUi.progress(g, x + 30f, y + 14f, colW - 44f - 56f, 3.4f, o.n / (float) Math.max(1, o.t), o.done ? FTheme.OK : GOLD);
                tr(g, progressText(o), x + colW - 12f, y + 18f, 5.4f, FTheme.FAINT);
                y += 38f;
                shown++;
            }
            if (shown == 0) t(g, "Nicio misiune activă.", x + 12f, 182f, 6.8f, FTheme.FAINT);
        }
    }

    // ------------------------------------------------------------------ premium

    private void premiumPage(GuiGraphics g, int mx, int my) {
        float lw = 330f;
        card(g, 16f, 134f, lw, H - 134f - 14f);
        float x = 32f;
        tx(g, "PASS PREMIUM", x, 158f, 9f, GOLD);
        String price = BattlepassClient.premiumCost <= 0 ? "GRATUIT" : num(BattlepassClient.premiumCost) + "$";
        tx(g, price, x, 190f, 22f, FTheme.TEXT);
        t(g, "plată din numerar, o singură dată pe sezon", x, 204f, 6.4f, FTheme.FAINT);
        float y = 224f;
        List<String> ben = BattlepassClient.benefits;
        for (int i = 0; i < ben.size() && i < 8; i++) {
            Gfx.disc(g, x + 5f, y - 2.4f, 5f, FTheme.alpha(GOLD, 50));
            FUi.icon(g, "check", x + 5f, y - 2.4f, 6.4f, GOLD);
            t(g, clip(ben.get(i), lw - 50f, 7f, true), x + 16f, y, 7f, FTheme.TEXT);
            y += 17f;
        }
        float by = H - 14f - 18f - 34f;
        if (BattlepassClient.premium) {
            Gfx.rrect(g, x, by, lw - 32f, 28f, 14f, FTheme.alpha(GOLD, 36));
            tc(g, "PREMIUM ACTIV PE TOT SEZONUL", 16f + lw / 2f, by + 17.6f, 7.2f, GOLD);
        } else if (BattlepassClient.premiumBuyable && BattlepassClient.running) {
            btn(g, "bp-buy", "CUMPĂRĂ PREMIUM · " + price, "star", x, by, lw - 32f, 28f, FUi.PRIMARY, true, mx, my,
                () -> openModal(BattlepassClient::buyPremium));
        } else {
            Gfx.rrect(g, x, by, lw - 32f, 28f, 14f, FTheme.BG2);
            tc(g, "Premium indisponibil acum", 16f + lw / 2f, by + 17.6f, 7f, FTheme.FAINT);
        }

        // dreapta: ce primesti
        float rx = 16f + lw + 12f;
        float rw = W - 16f - rx;
        card(g, rx, 134f, rw, H - 134f - 14f);
        tx(g, "CE PRIMEȘTI", rx + 14f, 158f, 7.6f, GOLD);
        int total = 0;
        int taken = 0;
        List<BattlepassClient.Reward> best = new ArrayList<>();
        for (BattlepassClient.Reward r : BattlepassClient.rewards) {
            if (!hasReward(r, true)) continue;
            total++;
            if (r.premiumClaimed) taken++;
            best.add(r);
        }
        best.sort((a, b) -> Integer.compare(rarIdx(b.premiumRarity), rarIdx(a.premiumRarity)));
        t(g, total + " recompense premium · " + taken + " colectate", rx + 14f, 172f, 6.8f, FTheme.MUTED);
        float ix = rx + 14f;
        for (int i = 0; i < Math.min(5, best.size()); i++) {
            BattlepassClient.Reward r = best.get(i);
            int rc = BattlepassFx.rarityColor(r.premiumRarity);
            float cx = ix + 24f;
            Gfx.rrect(g, ix, 184f, 48f, 62f, 8f, FTheme.alpha(rc, 120));
            Gfx.rrect(g, ix + 1f, 185f, 46f, 60f, 7f, 0xFF161B22);
            BattlepassFx.rewardIcon(g, r.premiumType, r.premiumMat, cx, 208f, 24f, rc);
            tc(g, clip(r.premium, 44f, 5.4f, true), cx, 232f, 5.4f, FTheme.TEXT);
            tc(g, "NIV " + r.lv, cx, 241f, 5f, FTheme.FAINT);
            final int lvf = r.lv;
            hit((int) ix, 184, 48, 62, () -> {
                selLv = lvf;
                selTrack = "premium";
                tab = TAB_TRACK;
            });
            ix += 54f;
        }
        tx(g, "ISTORIC ACHIZIȚII", rx + 14f, 276f, 7.2f, GOLD);
        float py = 292f;
        if (BattlepassClient.purchases.isEmpty()) t(g, "Nicio achiziție în acest sezon.", rx + 14f, py, 6.6f, FTheme.FAINT);
        for (String p : BattlepassClient.purchases) {
            String[] a = p.split("\\|");
            String d = a.length > 0 ? a[0] : "";
            String when = d;
            try {
                when = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(Long.parseLong(d)));
            } catch (NumberFormatException ignored) {
                // pastram textul brut
            }
            String sum = a.length > 1 ? a[1] + "$" : "";
            t(g, when, rx + 14f, py, 6.4f, FTheme.MUTED);
            tr(g, sum, rx + rw - 14f, py, 6.4f, FTheme.TEXT);
            py += 13f;
        }
    }

    private static int rarIdx(String r) {
        for (int i = 0; i < RARITIES.length; i++) if (RARITIES[i].equalsIgnoreCase(r)) return i;
        return 0;
    }

    // ------------------------------------------------------------------ sezoane

    private void seasons(GuiGraphics g, int mx, int my) {
        tx(g, "SEZOANE", 16f, 150f, 8f, GOLD);
        t(g, "sezonul curent si arhiva ta", 80f, 150f, 6.4f, FTheme.FAINT);
        float y = 162f;
        float rowH = 52f;
        if (BattlepassClient.seasonRows.isEmpty()) {
            FUi.empty(g, "clock", "Niciun sezon", "Nu există sezoane înregistrate.", W / 2f, 280f, 300f);
            return;
        }
        double now = System.currentTimeMillis() / 1000.0;
        for (BattlepassClient.SeasonRow s : BattlepassClient.seasonRows) {
            if (y + rowH > H - 10f) break;
            boolean hov = inr(mx, my, 16, y, W - 32, rowH) && s.current;
            Gfx.rrect(g, 16, y, W - 32, rowH, 10f, s.current ? FTheme.alpha(GOLD, 140) : FTheme.LINE);
            Gfx.rrect(g, 17, y + 1, W - 34, rowH - 2, 9f, hov ? 0xFF1C2129 : 0xFF161A21);
            scissorL(24f, y + 8f, 92f, rowH - 16f);
            BattlepassFx.hero(g, s.theme, 24f, y + 8f, 92f, rowH - 16f, now, 0f);
            Ui.endScissor();
            tx(g, "SEZON " + s.no, 128f, y + 20f, 6.4f, s.current ? GOLD : FTheme.MUTED);
            tx(g, clip(s.name, 230f, 10f, true), 128f, y + 34f, 10f, FTheme.TEXT);
            String st = s.current ? ("DRAFT".equals(s.status) ? "DRAFT" : "ACTIV") : "ARHIVAT";
            int stc = s.current ? ("DRAFT".equals(s.status) ? FTheme.WARN : FTheme.OK) : FTheme.MUTED;
            pill(g, st, 128f + Gfx.width(clip(s.name, 230f, 10f, true), 10f, true) + 10f, y + 24f, stc);
            // progres personal
            float bx = 400f;
            tx(g, "NIVEL " + s.myLevel + " / " + s.levels, bx, y + 20f, 7f, FTheme.TEXT);
            FUi.progress(g, bx, y + 26f, 130f, 4f, s.myLevel / (float) Math.max(1, s.levels), s.current ? GOLD : FTheme.MUTED);
            t(g, "Premium: " + (s.myPremium ? "da" : "nu") + " · colectate: " + s.myClaimed, bx, y + 42f, 6f, FTheme.FAINT);
            String end = s.end == null || s.end.isEmpty() ? "" : "până la " + s.end;
            tr(g, end, W - 28f, y + 20f, 6.2f, FTheme.FAINT);
            if (s.current) {
                tr(g, "DESCHIDE ›", W - 28f, y + 38f, 6.8f, GOLD);
                hit(16, (int) y, W - 32, (int) rowH, () -> tab = TAB_TRACK);
            }
            y += rowH + 8f;
        }
    }

    // ------------------------------------------------------------------ animatii peste ecran

    private void rareOverlay(GuiGraphics g) {
        long now = System.currentTimeMillis();
        long rr = now - BattlepassClient.rareAt;
        if (BattlepassClient.rareAt <= 0 || rr >= 2800) return;
        int rc = BattlepassFx.rarityColor(BattlepassClient.rareRarity);
        float a = rr < 250 ? rr / 250f : rr > 2400 ? (2800 - rr) / 400f : 1f;
        float cx = W / 2f;
        float cy = H / 2f;
        float k = Math.min(1f, rr / 900f);
        for (int i = 0; i < 16; i++) {
            double ang = i * Math.PI * 2 / 16 + rr / 900.0;
            float d = 24f + 120f * k * (0.6f + 0.4f * (i % 3) / 2f);
            BattlepassHud.star(g, cx + (float) Math.cos(ang) * d, cy + (float) Math.sin(ang) * d * 0.7f,
                5.4f * (1f - k * 0.5f), 2.4f, (float) (rr * 0.2 + i * 20), FTheme.alpha(i % 2 == 0 ? rc : GOLD, (int) (230 * a * (1f - k * 0.45f))));
        }
        float w = Math.max(220f, Gfx.width(BattlepassClient.rareLabel, 10f, true) + 48f);
        Gfx.rrect(g, cx - w / 2f, cy - 28f, w, 56f, 14f, FTheme.alpha(0xFF0B0D11, (int) (240 * a)));
        Gfx.rrect(g, cx - w / 2f, cy - 28f, w, 56f, 14f, FTheme.alpha(rc, (int) (64 * a)));
        tc(g, "RECOMPENSĂ " + BattlepassFx.rarityLabel(BattlepassClient.rareRarity), cx, cy - 8f, 7f, FTheme.alpha(rc, (int) (255 * a)));
        tc(g, clip(BattlepassClient.rareLabel, w - 24f, 10f, true), cx, cy + 14f, 10f, FTheme.alpha(0xFFFFFFFF, (int) (255 * a)));
    }

    // ------------------------------------------------------------------ intrari

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!modalActive() && BattlepassClient.openKey != null && BattlepassClient.openKey.matches(key, scan) && !focused("bp-q")) {
            onClose();
            return true;
        }
        if (!focused("bp-q")) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT) {
                scrollT -= 1f;
                return true;
            }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) {
                scrollT += 1f;
                return true;
            }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && selLv > 0) {
                selLv = 0;
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (tab == TAB_COLL) collScrollT -= (float) delta * 40f;
        else if (tab == TAB_TRACK) scrollT -= (float) delta * 1.5f;
        return true;
    }
}
