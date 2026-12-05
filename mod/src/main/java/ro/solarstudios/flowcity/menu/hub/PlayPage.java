package ro.solarstudios.flowcity.menu.hub;

import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.GameInfo;
import ro.solarstudios.flowcity.menu.MenuConfig;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.RulesScreen;
import ro.solarstudios.flowcity.menu.ModpackScreen;
import ro.solarstudios.flowcity.menu.ServersScreen;
import ro.solarstudios.flowcity.menu.StatusParse;
import ro.solarstudios.flowcity.menu.StatusPing;
import ro.solarstudios.flowcity.update.UpdateChecker;

/** PLAY: starea serverului, buton de conectare cu indicator de progres si mesaj clar cand serverul e offline. */
public final class PlayPage extends HubPage {
    private static final long STEP = 1100L;

    private Rect connect = new Rect(0, 0, 0, 0);
    private Rect retry = new Rect(0, 0, 0, 0);
    private Rect anyway = new Rect(0, 0, 0, 0);
    private final Rect[] links = {new Rect(0, 0, 0, 0), new Rect(0, 0, 0, 0), new Rect(0, 0, 0, 0)};
    private long startedAt;
    private Runnable then;
    private long retryAt;

    public PlayPage(Hub hub) {
        super(hub);
    }

    /** Porneste animatia de progres si apoi ruleaza conectarea reala. */
    public void begin(Runnable connectAction) {
        then = connectAction;
        startedAt = System.currentTimeMillis();
    }

    public boolean busy() {
        return then != null;
    }

    @Override
    public void onShow() {
        then = null;
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        MenuConfig cfg = MenuConfig.get();
        header(g, a, "PLAY", "Conectează-te la serverul FlowCity.");
        StatusParse.State st = StatusParse.state(StatusPing.known, StatusPing.online);
        boolean on = st == StatusParse.State.ONLINE;
        boolean off = st == StatusParse.State.OFFLINE;
        int sc = on ? MenuUi.GOOD : (off ? MenuUi.BAD : MenuUi.MUTED);

        float w = Math.min(a.w, 440f);
        float x = a.x;
        float y = a.y + 52f;
        float h = 124f;
        MenuUi.glass(g, x, y, w, h, on ? MenuUi.CYAN : (off ? MenuUi.BAD : 0));
        float p = 16f;
        Gfx.text(g, MenuUi.clip(cfg.activeName().toUpperCase(java.util.Locale.ROOT), 15f, true, w - 2 * p - 90f), x + p, y + 28f, 15f, MenuUi.TEXT, 0, true, 2f);
        Gfx.text(g, MenuUi.clip(cfg.activeIp(), 6.6f, false, w - 2 * p), x + p, y + 41f, 6.6f, MenuUi.MUTED, 0, false, 0f);
        String stText = on ? "ONLINE" : (off ? "OFFLINE" : "SE VERIFICĂ");
        float sw = Gfx.width(stText, 7f, true) + 1.2f * (stText.length() - 1);
        Gfx.text(g, stText, x + w - p, y + 28f, 7f, sc, 2, true, 1.2f);
        Gfx.disc(g, x + w - p - sw - 8f, y + 25.6f, 2.8f, sc);

        boolean known = on && StatusPing.players >= 0;
        Gfx.text(g, known ? String.valueOf(StatusPing.players) : "-", x + p, y + 78f, 20f, MenuUi.TEXT, 0, true, 0f);
        String of = known && StatusPing.max > 0 ? "/ " + StatusPing.max + "  ONLINE PLAYERS" : "ONLINE PLAYERS";
        Gfx.text(g, of, x + p + Gfx.width(known ? String.valueOf(StatusPing.players) : "-", 20f, true) + 7f, y + 78f, 6.4f, MenuUi.MUTED, 0, true, 0.8f);
        float frac = known && StatusPing.max > 0 ? Math.min(1f, StatusPing.players / (float) StatusPing.max) : 0f;
        Gfx.bar(g, x + p, y + 90f, w - 2 * p, 4f, frac, 0x30FFFFFF, MenuUi.CYAN);
        String ping = on && StatusPing.ping >= 0 ? StatusPing.ping + " ms" : "- ms";
        Gfx.text(g, "PING " + ping, x + p, y + h - 12f, 6.2f, MenuUi.FAINT, 0, true, 0.8f);
        Gfx.text(g, MenuUi.clip("VERSIUNE " + (on ? StatusParse.version(StatusPing.version, 30) : GameInfo.mcVersion()), 6.2f, true, w * 0.55f),
            x + w - p, y + h - 12f, 6.2f, MenuUi.FAINT, 2, true, 0.8f);

        y += h + 14f;
        boolean busy = then != null;
        float bw = Math.min(w, 230f);
        connect = new Rect(Math.round(x), Math.round(y), Math.round(bw), 32);
        if (busy) {
            long el = System.currentTimeMillis() - startedAt;
            float k = Math.min(1f, el / (float) (STEP * 2));
            Gfx.rrect(g, x, y, bw, 32f, 5f, 0xFF16263A);
            Gfx.rrect(g, x, y, Math.max(8f, bw * k), 32f, 5f, 0xFF38C8E8, 0xFF5B4FE0);
            String label = el < STEP ? "SE VERIFICĂ SERVERUL…" : "SE CONECTEAZĂ…";
            Gfx.text(g, label, x + bw / 2f, y + 19.6f, 8f, 0xFFFFFFFF, 1, true, 1.6f);
            if (el >= STEP * 2) {
                Runnable r = then;
                then = null;
                if (r != null) r.run();
            }
        } else {
            cta(g, off ? "ÎNCEARCĂ ORICUM" : "CONNECT", x, y, bw, 32f, connect.contains(mx, my), 0f);
        }
        y += 44f;

        retry = new Rect(0, 0, 0, 0);
        anyway = new Rect(0, 0, 0, 0);
        if (off && !busy) {
            float bh = 58f;
            Gfx.rrect(g, x, y, w, bh, 5f, MenuUi.BAD & 0x00FFFFFF | 0x22000000);
            Gfx.rrect(g, x, y, 2.5f, bh, 0f, MenuUi.BAD);
            Gfx.text(g, "SERVERUL ESTE OFFLINE", x + 12f, y + 17f, 7.6f, MenuUi.BAD, 0, true, 1.4f);
            para(g, "Nu răspunde acum. Poate e repornit sau în mentenanță; verifică Discord sau reîncearcă în câteva clipe.",
                x + 12f, y + 29f, w - 24f, 6.4f, MenuUi.MUTED, 2, 9f);
            y += bh + 8f;
            retry = new Rect(Math.round(x), Math.round(y), Math.round((w - 6f) / 2f), 22);
            anyway = new Rect(Math.round(x + (w - 6f) / 2f + 6f), Math.round(y), Math.round((w - 6f) / 2f), 22);
            button(g, "REVERIFICĂ", retry, retry.contains(mx, my), false, MenuUi.CYAN);
            button(g, "DISCORD", anyway, anyway.contains(mx, my), false, 0xFF8B7BFF);
            y += 34f;
        }

        // legaturi secundare
        String upd = UpdateChecker.updateAvailable() ? "UPDATE •" : "MODPACK";
        String[] names = {"REGULAMENT", upd, "SERVERE"};
        float lw = (w - 12f) / 3f;
        for (int i = 0; i < 3; i++) {
            links[i] = new Rect(Math.round(x + i * (lw + 6f)), Math.round(y), Math.round(lw), 22);
            button(g, names[i], links[i], links[i].contains(mx, my) && !busy, false, i == 1 && UpdateChecker.updateAvailable() ? MenuUi.ORANGE : MenuUi.CYAN);
        }
        y += 34f;
        Gfx.text(g, "Minecraft " + GameInfo.mcVersion() + "  ·  client " + GameInfo.packVersion(), x, y, 5.8f, MenuUi.FAINT, 0, true, 0.8f);
    }

    @Override
    public boolean click(double mx, double my) {
        if (then != null) return true;
        if (connect.contains(mx, my)) {
            hub.click();
            hub.join();
            return true;
        }
        if (retry.contains(mx, my)) {
            hub.click();
            StatusPing.recheck();
            retryAt = System.currentTimeMillis();
            return true;
        }
        if (anyway.contains(mx, my)) {
            hub.click();
            hub.openUrl(discordUrl());
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (!links[i].contains(mx, my)) continue;
            hub.click();
            if (i == 0) hub.openScreen(new RulesScreen(hub.self(), null));
            else if (i == 1) hub.openScreen(new ModpackScreen(hub.self()));
            else hub.openScreen(new ServersScreen(hub.self()));
            return true;
        }
        return false;
    }

    static String discordUrl() {
        String dc = MenuConfig.get().discord;
        return dc == null || dc.trim().isEmpty() ? MenuConfig.DEFAULT_DISCORD : dc.trim();
    }
}
