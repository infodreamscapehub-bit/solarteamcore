package ro.solarstudios.flowcity.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.update.UpdateChecker;

/**
 * Meniul principal FlowCity: logo stanga-sus, meniu vertical cu 4 butoane, panouri in dreapta (SERVER STATUS, COMMUNITY
 * NEWS, PLAYER GREETING), bara de stare jos, rotita discreta spre Optiunile vanilla si Discord. Asezarea vine din
 * {@link MenuLayout} (testata pe 16:9 / 16:10 / 21:9), decizia de conectare din {@link JoinGate}.
 */
public final class FlowMainMenu extends Screen {
    private static final ResourceLocation LOGO = new ResourceLocation("flowcitycore", "textures/gui/logo.png");
    private static final String[] LABELS = {"JOACĂ PE FLOWCITY", "REGULAMENT", "FLOWCITY MODPACK", "ÎNCHIDE JOCUL"};

    /** Fereastra de confirmare (peste meniu). */
    private static final class Dlg {
        final String title;
        final String body;
        final String[] labels;
        final Runnable[] actions;
        final int def;
        final int accent;

        Dlg(String title, String body, String[] labels, Runnable[] actions, int def, int accent) {
            this.title = title;
            this.body = body;
            this.labels = labels;
            this.actions = actions;
            this.def = def;
            this.accent = accent;
        }
    }

    private final MenuConfig cfg = MenuConfig.get();
    private final SceneBackground scene = new SceneBackground();
    private final Set<JoinGate.Decision> ignored = EnumSet.noneOf(JoinGate.Decision.class);
    private final float[] hover = new float[MenuLayout.BUTTONS];
    private final long openedAt = System.currentTimeMillis();
    private long lastFrame = openedAt;
    private MenuLayout lay;
    private int sel = -1;
    private Dlg dlg;
    private int dlgSel;

    private List<NewsSource.Item> localNews = new ArrayList<>();
    private long newsReadAt;
    private long clockSec = -1;
    private String clock = "";

    public FlowMainMenu() {
        super(Component.literal("FlowCity"));
    }

    @Override
    protected void init() {
        lay = MenuLayout.compute(width, height);
        UpdateChecker.checkAsync(false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private String ip() {
        return cfg.activeIp();
    }

    @Override
    public void tick() {
        StatusPing.tick(ip());
        UpdateChecker.autoTick(cfg.autoUpdate);
    }

    // ------------------------------------------------------------------ actiuni

    private void activate(int i) {
        click();
        switch (i) {
            case 0:
                join();
                break;
            case 1:
                minecraft.setScreen(new RulesScreen(this, null));
                break;
            case 2:
                minecraft.setScreen(new ModpackScreen(this));
                break;
            default:
                askQuit();
                break;
        }
    }

    private void askQuit() {
        dlg = new Dlg("ÎNCHIDE JOCUL", "Sigur vrei să închizi Minecraft?", new String[] {"ÎNCHIDE", "ANULEAZĂ"},
            new Runnable[] {() -> minecraft.stop(), this::closeDialog}, 1, MenuUi.ORANGE);
        dlgSel = 1;
    }

    private void closeDialog() {
        dlg = null;
    }

    /** JOACA: verifica update/status/versiune (JoinGate), apoi regulamentul (daca nu e acceptat) si conectarea. */
    private void join() {
        boolean online = StatusPing.known && StatusPing.online;
        boolean mismatch = online && StatusParse.protocolMismatch(StatusPing.protocol, GameInfo.protocol());
        JoinGate.Decision d = JoinGate.decide(StatusPing.known, StatusPing.online, mismatch, UpdateChecker.updateAvailable(),
            cfg.forceUpdate, ignored);
        switch (d) {
            case REQUIRE_UPDATE:
                dlg = new Dlg("UPDATE OBLIGATORIU", "Există o versiune nouă (build " + UpdateChecker.latestBuild
                    + "). Instaleaz-o din Update Center ca să poți intra.", new String[] {"UPDATE CENTER", "ANULEAZĂ"},
                    new Runnable[] {this::openUpdate, this::closeDialog}, 0, MenuUi.ORANGE);
                break;
            case OFFER_UPDATE:
                dlg = new Dlg("UPDATE DISPONIBIL", "Există o versiune nouă (build " + UpdateChecker.latestBuild
                    + "). Recomandăm să actualizezi înainte de a intra.", new String[] {"UPDATE CENTER", "INTRĂ ORICUM"},
                    new Runnable[] {this::openUpdate, () -> ignoreAndJoin(JoinGate.Decision.OFFER_UPDATE)}, 0, MenuUi.CYAN);
                break;
            case CONFIRM_OFFLINE:
                dlg = new Dlg("SERVER OFFLINE", "Serverul nu răspunde acum. Poți încerca totuși conectarea.",
                    new String[] {"ÎNCEARCĂ ORICUM", "ANULEAZĂ"},
                    new Runnable[] {() -> ignoreAndJoin(JoinGate.Decision.CONFIRM_OFFLINE), this::closeDialog}, 1, MenuUi.WARN);
                break;
            case CONFIRM_VERSION:
                dlg = new Dlg("VERSIUNE DIFERITĂ", "Serverul raportează " + StatusParse.version(StatusPing.version, 28)
                    + ", jocul tău este " + GameInfo.mcVersion() + ".", new String[] {"CONTINUĂ", "ANULEAZĂ"},
                    new Runnable[] {() -> ignoreAndJoin(JoinGate.Decision.CONFIRM_VERSION), this::closeDialog}, 1, MenuUi.WARN);
                break;
            default:
                closeDialog();
                if (Rules.accepted()) connect();
                else minecraft.setScreen(new RulesScreen(this, this::connect));
                break;
        }
        dlgSel = dlg == null ? 0 : dlg.def;
    }

    private void ignoreAndJoin(JoinGate.Decision d) {
        ignored.add(d);
        closeDialog();
        join();
    }

    private void openUpdate() {
        closeDialog();
        minecraft.setScreen(new ro.solarstudios.flowcity.update.UpdateScreen(this));
    }

    private void connect() {
        ServerData sd = new ServerData(cfg.activeName(), ip(), false);
        ConnectScreen.startConnecting(this, minecraft, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(sd.ip), sd, false);
    }

    private void openGear() {
        click();
        minecraft.setScreen(new OptionsScreen(this, minecraft.options));
    }

    private void openDiscord() {
        click();
        String dc = cfg.discord == null || cfg.discord.trim().isEmpty() ? MenuConfig.DEFAULT_DISCORD : cfg.discord.trim();
        if (dc.startsWith("https://") || dc.startsWith("http://")) Util.getPlatform().openUri(dc);
    }

    private void click() {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    // ------------------------------------------------------------------ desen

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (lay == null) lay = MenuLayout.compute(width, height);

        scene.mouse(mx, my, width, height);
        scene.render(g, width, height);

        float in = Math.min(1f, (now - openedAt) / 500f);
        Gfx.alpha = in;
        boolean modal = dlg != null;
        int hx = modal ? -1 : mx;
        int hy = modal ? -1 : my;

        drawHeader(g);
        drawButtons(g, hx, hy, dt);
        drawGear(g, hx, hy);
        drawStatus(g);
        drawNews(g, now);
        drawGreeting(g);
        drawBar(g, hx, hy);
        Gfx.alpha = 1f;
        if (dlg != null) drawDialog(g, mx, my);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private void drawHeader(GuiGraphics g) {
        MenuLayout.Rect l = lay.logo;
        RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, LOGO);
        RenderSystem.setShaderColor(1f, 1f, 1f, Gfx.alpha);
        g.blit(LOGO, l.x, l.y, l.w, l.h, 0f, 0f, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        float tx = l.right() + 10f;
        float room = lay.header.right() - tx;
        float size = Math.max(11f, l.h * 0.40f);
        String title = "FLOWCITY";
        while (size > 9f && Gfx.width(title, size, true) + 1.6f * (title.length() - 1) > room) size -= 1f;
        Gfx.text(g, title, tx, l.y + l.h * 0.52f, size, MenuUi.TEXT, 0, true, 1.6f);
        String tag = cfg.tagline == null ? "" : cfg.tagline.toUpperCase(Locale.ROOT);
        Gfx.text(g, MenuUi.clip(tag, 5.8f, false, room), tx, l.y + l.h * 0.52f + 11f, 5.8f, MenuUi.MUTED, 0, false, 1.4f);
        Gfx.rrect(g, tx, l.y + l.h - 3f, 26f, 2f, 0f, MenuUi.CYAN);
        Gfx.rrect(g, tx + 30f, l.y + l.h - 3f, 8f, 2f, 0f, MenuUi.ORANGE);
    }

    private String chip(int i) {
        if (i == 1) return Rules.accepted() ? "ACCEPTAT" : "DE CITIT";
        if (i == 2 && UpdateChecker.updateAvailable()) return "UPDATE";
        return null;
    }

    private int chipColor(int i) {
        if (i == 1) return Rules.accepted() ? MenuUi.GOOD : MenuUi.ORANGE;
        return MenuUi.ORANGE;
    }

    private void drawButtons(GuiGraphics g, int mx, int my, float dt) {
        for (int i = 0; i < MenuLayout.BUTTONS; i++) {
            MenuLayout.Rect b = lay.buttons[i];
            boolean over = b.contains(mx, my);
            boolean hot = over || sel == i;
            hover[i] += ((hot ? 1f : 0f) - hover[i]) * Math.min(1f, dt * 14f);
            boolean primary = i == 0;
            int accent = primary ? MenuUi.ORANGE : MenuUi.CYAN;
            MenuUi.button(g, LABELS[i], b.x, b.y, b.w, b.h, true, hover[i] > 0.5f, primary, accent);
            String c = chip(i);
            if (c != null) {
                float cs = 5.6f;
                float cw = Gfx.width(c, cs, true) + 1f * (c.length() - 1);
                float need = Gfx.width(LABELS[i], 7.6f, true) + 0.8f * LABELS[i].length() + 14f + cw + 22f;
                if (need <= b.w) Gfx.text(g, c, b.right() - 12f, b.y + b.h / 2f + 2f, cs, chipColor(i), 2, true, 1f);
            }
        }
    }

    private void drawGear(GuiGraphics g, int mx, int my) {
        MenuLayout.Rect r = lay.gear;
        boolean over = r.contains(mx, my);
        float cx = r.x + r.w / 2f;
        float cy = r.y + r.h / 2f;
        int col = over ? MenuUi.TEXT : MenuUi.MUTED;
        Gfx.ring(g, cx, cy, 3.2f, 5.0f, col, col);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4.0;
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            Gfx.line(g, cx + ca * 5f, cy + sa * 5f, cx + ca * 7.2f, cy + sa * 7.2f, 1.8f, col);
        }
        if (over) Gfx.text(g, "OPȚIUNI", r.x - 6f, cy + 2f, 5.8f, MenuUi.MUTED, 2, true, 1.2f);
    }

    private void drawStatus(GuiGraphics g) {
        MenuLayout.Rect r = lay.status;
        if (r.empty()) return;
        StatusParse.State st = StatusParse.state(StatusPing.known, StatusPing.online);
        int sc = st == StatusParse.State.ONLINE ? MenuUi.GOOD : (st == StatusParse.State.OFFLINE ? MenuUi.BAD : MenuUi.MUTED);
        String stText = st == StatusParse.State.ONLINE ? "ONLINE" : (st == StatusParse.State.OFFLINE ? "OFFLINE" : "UNKNOWN");
        MenuUi.glass(g, r.x, r.y, r.w, r.h, MenuUi.CYAN);
        float p = 12f;
        MenuUi.label(g, "SERVER STATUS", r.x + p, r.y + 17f);
        float sw = Gfx.width(stText, 6.8f, true) + 1f * (stText.length() - 1);
        Gfx.text(g, stText, r.right() - p, r.y + 17.5f, 6.8f, sc, 2, true, 1f);
        Gfx.disc(g, r.right() - p - sw - 7f, r.y + 15.2f, 2.6f, sc);

        boolean on = st == StatusParse.State.ONLINE && StatusPing.players >= 0;
        String num = on ? String.valueOf(StatusPing.players) : "-";
        Gfx.text(g, num, r.x + p, r.y + 44f, 17f, MenuUi.TEXT, 0, true, 0f);
        if (on && StatusPing.max > 0) {
            Gfx.text(g, "/ " + StatusPing.max + "  PLAYERS", r.x + p + Gfx.width(num, 17f, true) + 6f, r.y + 44f, 6.6f, MenuUi.MUTED, 0, true, 0.6f);
        } else {
            Gfx.text(g, "PLAYERS", r.x + p + Gfx.width(num, 17f, true) + 6f, r.y + 44f, 6.6f, MenuUi.FAINT, 0, true, 0.6f);
        }

        long ping = StatusPing.ping;
        StatusParse.Quality q = StatusParse.quality(on ? ping : -1);
        int pc = q == StatusParse.Quality.GOOD ? MenuUi.GOOD : (q == StatusParse.Quality.OK ? MenuUi.WARN
            : (q == StatusParse.Quality.BAD ? MenuUi.BAD : MenuUi.FAINT));
        Gfx.text(g, q == StatusParse.Quality.NONE ? "- ms" : ping + " ms", r.right() - p, r.y + 44f, 8.4f, pc, 2, true, 0f);
        Gfx.text(g, "PING", r.right() - p, r.y + 30f, 5.6f, MenuUi.FAINT, 2, true, 1.2f);

        String ver = StatusPing.version == null || StatusPing.version.isEmpty() ? "-" : StatusParse.version(StatusPing.version, 40);
        boolean mismatch = on && StatusParse.protocolMismatch(StatusPing.protocol, GameInfo.protocol());
        String vline = "VERSION  " + ver;
        Gfx.text(g, MenuUi.clip(vline, 6.4f, false, r.w - 2 * p), r.x + p, r.y + 62f, 6.4f, mismatch ? MenuUi.WARN : MenuUi.MUTED, 0, false, 0f);
        float frac = on && StatusPing.max > 0 ? Math.min(1f, StatusPing.players / (float) StatusPing.max) : 0f;
        Gfx.bar(g, r.x + p, r.bottom() - 11f, r.w - 2 * p, 3f, frac, 0x30FFFFFF, MenuUi.CYAN);
    }

    private List<NewsSource.Item> news(long now) {
        if (now - newsReadAt > 3000) {
            newsReadAt = now;
            localNews = new ArrayList<>();
            try {
                Path f = FMLPaths.CONFIGDIR.get().resolve("flowcity-news.json");
                if (Files.isRegularFile(f)) localNews = NewsSource.parseJson(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            } catch (java.io.IOException | RuntimeException ignoredEx) {
                // fara stiri locale
            }
        }
        NewsSource.Item motd = StatusPing.online ? NewsSource.fromMotd(StatusPing.motd) : null;
        NewsSource.Item upd = UpdateChecker.updateAvailable() ? NewsSource.fromUpdate(UpdateChecker.latestBuild, UpdateChecker.notes) : null;
        return NewsSource.merge(localNews, motd, upd);
    }

    private void drawNews(GuiGraphics g, long now) {
        MenuLayout.Rect r = lay.news;
        if (r.empty()) return;
        MenuUi.glass(g, r.x, r.y, r.w, r.h, MenuUi.ORANGE);
        float p = 12f;
        MenuUi.label(g, "COMMUNITY NEWS", r.x + p, r.y + 17f);
        List<NewsSource.Item> items = news(now);
        float y = r.y + 34f;
        float limit = r.bottom() - 8f;
        float textW = r.w - 2 * p;
        if (items.isEmpty()) {
            for (String line : MenuUi.wrap("Nicio știre momentan.", 6.8f, textW)) {
                if (y > limit) break;
                Gfx.text(g, line, r.x + p, y, 6.8f, MenuUi.FAINT, 0, false, 0f);
                y += 10f;
            }
            return;
        }
        for (NewsSource.Item it : items) {
            if (y + 10f > limit) break;
            String date = it.date == null ? "" : it.date;
            float dw = date.isEmpty() ? 0f : Gfx.width(date, 5.6f, true) + 6f;
            Gfx.text(g, MenuUi.clip(it.title, 7.4f, true, textW - dw), r.x + p, y, 7.4f, MenuUi.TEXT, 0, true, 0.4f);
            if (!date.isEmpty()) Gfx.text(g, date, r.right() - p, y, 5.6f, MenuUi.FAINT, 2, true, 0.6f);
            y += 11f;
            int lines = 0;
            for (String line : MenuUi.wrap(it.text, 6.6f, textW)) {
                if (y > limit || lines >= 2) break;
                Gfx.text(g, line, r.x + p, y, 6.6f, MenuUi.MUTED, 0, false, 0f);
                y += 9.5f;
                lines++;
            }
            y += 5f;
        }
    }

    private void drawGreeting(GuiGraphics g) {
        MenuLayout.Rect r = lay.greeting;
        if (r.empty()) return;
        long sec = System.currentTimeMillis() / 1000L;
        if (sec != clockSec) {
            clockSec = sec;
            LocalDateTime n = LocalDateTime.now();
            clock = String.format(Locale.ROOT, "%02d:%02d", n.getHour(), n.getMinute());
        }
        MenuUi.glass(g, r.x, r.y, r.w, r.h, 0);
        String name = minecraft.getUser().getName();
        float s = r.h - 16f;
        Gfx.rrect(g, r.x + 10f, r.y + 8f, s, s, 4f, 0x2838C8E8);
        Gfx.text(g, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT), r.x + 10f + s / 2f, r.y + 8f + s / 2f + 4.4f, 12f, MenuUi.CYAN, 1, true, 0f);
        float tx = r.x + 10f + s + 10f;
        float room = r.right() - tx - 46f;
        Gfx.text(g, "WELCOME BACK", tx, r.y + 17f, 5.4f, MenuUi.FAINT, 0, true, 1.2f);
        Gfx.text(g, MenuUi.clip(name, 9f, true, room), tx, r.y + 31f, 9f, MenuUi.TEXT, 0, true, 0f);
        Gfx.text(g, clock, r.right() - 12f, r.y + r.h / 2f + 3.5f, 8f, MenuUi.MUTED, 2, true, 0.6f);
    }

    private MenuLayout.Rect serversRect() {
        MenuLayout.Rect d = discordRect();
        float w = Gfx.width("SERVERE", 6.2f, true) + 7f + 14f;
        return new MenuLayout.Rect(Math.round(d.x - 12f - w), lay.bar.y, Math.round(w), lay.bar.h);
    }

    private void openServers() {
        click();
        minecraft.setScreen(new ServersScreen(this));
    }

    private MenuLayout.Rect discordRect() {
        float w = Gfx.width("DISCORD", 6.2f, true) + 7f + 14f;
        return new MenuLayout.Rect(Math.round(lay.bar.right() - lay.margin - w), lay.bar.y, Math.round(w), lay.bar.h);
    }

    private void drawBar(GuiGraphics g, int mx, int my) {
        MenuLayout.Rect b = lay.bar;
        Gfx.rrect(g, b.x, b.y, b.w, b.h, 0f, 0xB0050A14);
        Gfx.rrect(g, b.x, b.y, b.w, 1f, 0f, MenuUi.EDGE);
        float base = b.y + b.h / 2f + 2.2f;
        MenuLayout.Rect d = discordRect();
        boolean over = d.contains(mx, my);
        MenuLayout.Rect sv = serversRect();
        float room = sv.x - lay.margin - 12f;
        String info = "MINECRAFT " + GameInfo.mcVersion() + "  ·  " + GameInfo.loader().toUpperCase(Locale.ROOT) + "  ·  PACK "
            + GameInfo.packVersion() + "  ·  " + GameInfo.componentCount() + " COMPONENTE";
        Gfx.text(g, MenuUi.clip(info, 6f, true, room), lay.margin, base, 6f, MenuUi.FAINT, 0, true, 1f);
        int dc = over ? 0xFFFFFFFF : MenuUi.CYAN;
        Gfx.disc(g, d.x + 3f, b.y + b.h / 2f, 2.2f, dc);
        Gfx.text(g, "DISCORD", d.x + 10f, base, 6.2f, dc, 0, true, 1f);
        boolean sOver = sv.contains(mx, my);
        int sc = sOver ? 0xFFFFFFFF : MenuUi.ORANGE;
        Gfx.disc(g, sv.x + 3f, b.y + b.h / 2f, 2.2f, sc);
        Gfx.text(g, "SERVERE", sv.x + 10f, base, 6.2f, sc, 0, true, 1f);
    }

    private void drawDialog(GuiGraphics g, int mx, int my) {
        Gfx.rrect(g, 0, 0, width, height, 0f, 0xA0030810);
        MenuLayout.Rect r = lay.dialog;
        MenuUi.glass(g, r.x, r.y, r.w, r.h, dlg.accent);
        float p = 16f;
        Gfx.text(g, MenuUi.clip(dlg.title, 8.6f, true, r.w - 2 * p), r.x + p, r.y + 26f, 8.6f, dlg.accent, 0, true, 1.2f);
        float y = r.y + 44f;
        int n = 0;
        for (String line : MenuUi.wrap(dlg.body, 7.2f, r.w - 2 * p)) {
            if (n++ >= 3) break;
            Gfx.text(g, line, r.x + p, y, 7.2f, MenuUi.MUTED, 0, false, 0f);
            y += 10.5f;
        }
        int bc = dlg.labels.length;
        float gap = 8f;
        float bw = (r.w - 2 * p - gap * (bc - 1)) / bc;
        float by = r.bottom() - 14f - 22f;
        for (int i = 0; i < bc; i++) {
            float bx = r.x + p + i * (bw + gap);
            boolean hot = MenuUi.inside(mx, my, bx, by, bw, 22f) || dlgSel == i;
            MenuUi.button(g, dlg.labels[i], bx, by, bw, 22f, true, hot, i == 0, i == dlg.def ? dlg.accent : MenuUi.CYAN);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (dlg != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                closeDialog();
                return true;
            }
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_TAB) {
                dlgSel = (dlgSel + 1) % dlg.labels.length;
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                click();
                dlg.actions[dlgSel].run();
                return true;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_TAB) {
            sel = (sel + 1) % MenuLayout.BUTTONS;
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP) {
            sel = sel < 0 ? MenuLayout.BUTTONS - 1 : (sel - 1 + MenuLayout.BUTTONS) % MenuLayout.BUTTONS;
            return true;
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && sel >= 0) {
            activate(sel);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (dlg != null) {
            MenuLayout.Rect r = lay.dialog;
            int bc = dlg.labels.length;
            float p = 16f;
            float gap = 8f;
            float bw = (r.w - 2 * p - gap * (bc - 1)) / bc;
            float by = r.bottom() - 14f - 22f;
            for (int i = 0; i < bc; i++) {
                float bx = r.x + p + i * (bw + gap);
                if (MenuUi.inside((float) mx, (float) my, bx, by, bw, 22f)) {
                    click();
                    dlg.actions[i].run();
                    return true;
                }
            }
            return true;
        }
        for (int i = 0; i < MenuLayout.BUTTONS; i++) {
            if (lay.buttons[i].contains(mx, my)) {
                sel = i;
                activate(i);
                return true;
            }
        }
        if (lay.gear.contains(mx, my)) {
            openGear();
            return true;
        }
        if (discordRect().contains(mx, my)) {
            openDiscord();
            return true;
        }
        if (serversRect().contains(mx, my)) {
            openServers();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
