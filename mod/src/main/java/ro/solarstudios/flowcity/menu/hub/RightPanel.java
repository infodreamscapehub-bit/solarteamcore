package ro.solarstudios.flowcity.menu.hub;

import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuConfig;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.StatusParse;
import ro.solarstudios.flowcity.menu.StatusPing;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.MenuContent;
import ro.solarstudios.flowcity.update.UpdateChecker;

/** Panoul din dreapta al paginii HOME: status server, versiune + ultima actualizare, comunitate Discord. */
public final class RightPanel {
    private final Hub hub;
    private Rect discord = new Rect(0, 0, 0, 0);
    private Rect community = new Rect(0, 0, 0, 0);

    public RightPanel(Hub hub) {
        this.hub = hub;
    }

    public static String serverVersion() {
        String v = ContentStore.get().serverVersion;
        if (!v.isEmpty()) return v;
        return StatusPing.version == null || StatusPing.version.isEmpty() ? "-" : StatusParse.version(StatusPing.version, 40);
    }

    public static String lastUpdate() {
        String d = ContentStore.get().lastUpdate;
        if (!d.isEmpty()) return d;
        if (UpdateChecker.updateAvailable()) return "build " + UpdateChecker.latestBuild + " disponibil";
        return "-";
    }

    public void render(GuiGraphics g, Rect r, int mx, int my) {
        if (r.empty()) return;
        float y = r.y;
        float pg = 8f;
        float sh = Math.min(96f, r.h);
        status(g, new Rect(r.x, Math.round(y), r.w, Math.round(sh)));
        y += sh + pg;
        discord = new Rect(0, 0, 0, 0);
        community = new Rect(0, 0, 0, 0);
        if (y + 52f <= r.bottom()) {
            info(g, new Rect(r.x, Math.round(y), r.w, 52));
            y += 52f + pg;
        }
        if (y + 74f <= r.bottom()) discordCard(g, new Rect(r.x, Math.round(y), r.w, 74), mx, my);
    }

    private void status(GuiGraphics g, Rect r) {
        StatusParse.State st = StatusParse.state(StatusPing.known, StatusPing.online);
        int sc = st == StatusParse.State.ONLINE ? MenuUi.GOOD : (st == StatusParse.State.OFFLINE ? MenuUi.BAD : MenuUi.MUTED);
        String stText = st == StatusParse.State.ONLINE ? "ONLINE" : (st == StatusParse.State.OFFLINE ? "OFFLINE" : "SE VERIFICĂ");
        MenuUi.glass(g, r.x, r.y, r.w, r.h, MenuUi.CYAN);
        float p = 12f;
        MenuUi.label(g, "SERVER STATUS", r.x + p, r.y + 17f);
        float sw = Gfx.width(stText, 6.8f, true) + 1f * (stText.length() - 1);
        Gfx.text(g, stText, r.right() - p, r.y + 17.5f, 6.8f, sc, 2, true, 1f);
        Gfx.disc(g, r.right() - p - sw - 7f, r.y + 15.2f, 2.6f, sc);
        boolean on = st == StatusParse.State.ONLINE && StatusPing.players >= 0;
        String num = on ? String.valueOf(StatusPing.players) : "-";
        Gfx.text(g, num, r.x + p, r.y + 46f, 18f, MenuUi.TEXT, 0, true, 0f);
        String of = on && StatusPing.max > 0 ? "/ " + StatusPing.max + "  PLAYERS" : "PLAYERS";
        Gfx.text(g, of, r.x + p + Gfx.width(num, 18f, true) + 6f, r.y + 46f, 6.4f, on ? MenuUi.MUTED : MenuUi.FAINT, 0, true, 0.6f);
        long ping = StatusPing.ping;
        StatusParse.Quality q = StatusParse.quality(on ? ping : -1);
        int pc = q == StatusParse.Quality.GOOD ? MenuUi.GOOD : (q == StatusParse.Quality.OK ? MenuUi.WARN
            : (q == StatusParse.Quality.BAD ? MenuUi.BAD : MenuUi.FAINT));
        Gfx.text(g, q == StatusParse.Quality.NONE ? "- ms" : ping + " ms", r.right() - p, r.y + 46f, 8f, pc, 2, true, 0f);
        float frac = on && StatusPing.max > 0 ? Math.min(1f, StatusPing.players / (float) StatusPing.max) : 0f;
        Gfx.bar(g, r.x + p, r.bottom() - 16f, r.w - 2 * p, 3f, frac, 0x30FFFFFF, MenuUi.CYAN);
        Gfx.text(g, MenuUi.clip(MenuConfig.get().activeIp(), 5.8f, false, r.w - 2 * p), r.x + p, r.bottom() - 5f, 5.8f, MenuUi.FAINT, 0, false, 0f);
    }

    private void info(GuiGraphics g, Rect r) {
        MenuUi.glass(g, r.x, r.y, r.w, r.h, 0);
        float p = 12f;
        float half = (r.w - 2 * p) / 2f;
        MenuUi.label(g, "SERVER VERSION", r.x + p, r.y + 16f);
        Gfx.text(g, MenuUi.clip(serverVersion(), 7.6f, true, half - 4f), r.x + p, r.y + 33f, 7.6f, MenuUi.TEXT, 0, true, 0.2f);
        MenuUi.label(g, "LAST UPDATE", r.x + p + half, r.y + 16f);
        Gfx.text(g, MenuUi.clip(lastUpdate(), 7.6f, true, half - 4f), r.x + p + half, r.y + 33f, 7.6f, MenuUi.TEXT, 0, true, 0.2f);
        MenuContent c = ContentStore.get();
        String src = ContentStore.source();
        Gfx.text(g, "NEWS: " + c.news.size() + " · " + src, r.x + p, r.bottom() - 6f, 5.2f, MenuUi.FAINT, 0, true, 0.8f);
    }

    private void discordCard(GuiGraphics g, Rect r, int mx, int my) {
        MenuUi.glass(g, r.x, r.y, r.w, r.h, 0xFF8B7BFF);
        float p = 12f;
        MenuUi.label(g, "DISCORD COMMUNITY", r.x + p, r.y + 17f);
        Gfx.text(g, MenuUi.clip("Anunțuri, evenimente și suport.", 6.6f, false, r.w - 2 * p), r.x + p, r.y + 30f, 6.6f, MenuUi.MUTED, 0, false, 0f);
        float bw = (r.w - 2 * p - 6f) * 0.55f;
        discord = new Rect(Math.round(r.x + p), Math.round(r.bottom() - 28f), Math.round(bw), 20);
        community = new Rect(Math.round(r.x + p + bw + 6f), Math.round(r.bottom() - 28f), Math.round(r.w - 2 * p - bw - 6f), 20);
        MenuUi.button(g, "JOIN", discord.x, discord.y, discord.w, discord.h, true, discord.contains(mx, my), true, 0xFF8B7BFF);
        MenuUi.button(g, "MAI MULT", community.x, community.y, community.w, community.h, true, community.contains(mx, my), false, MenuUi.CYAN);
    }

    public boolean click(double mx, double my, String discordUrl) {
        if (discord.contains(mx, my)) {
            hub.click();
            hub.openUrl(discordUrl);
            return true;
        }
        if (community.contains(mx, my)) {
            hub.click();
            hub.go(Hub.COMMUNITY);
            return true;
        }
        return false;
    }
}
