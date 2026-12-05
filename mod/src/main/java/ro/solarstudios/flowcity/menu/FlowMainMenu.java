package ro.solarstudios.flowcity.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.MenuContent;
import ro.solarstudios.flowcity.menu.hub.ChangelogPage;
import ro.solarstudios.flowcity.menu.hub.CommunityPage;
import ro.solarstudios.flowcity.menu.hub.HomePage;
import ro.solarstudios.flowcity.menu.hub.Hub;
import ro.solarstudios.flowcity.menu.hub.HubLayout;
import ro.solarstudios.flowcity.menu.hub.HubPage;
import ro.solarstudios.flowcity.menu.hub.NewsPage;
import ro.solarstudios.flowcity.menu.hub.PlayPage;
import ro.solarstudios.flowcity.menu.hub.RightPanel;
import ro.solarstudios.flowcity.menu.hub.SettingsPage;
import ro.solarstudios.flowcity.menu.hub.Ui;
import ro.solarstudios.flowcity.update.UpdateChecker;

/**
 * Meniul principal FlowCity (hub): bara laterala cu HOME / PLAY / COMMUNITY NEWS / CHANGELOGS / SETTINGS / DISCORD / QUIT,
 * pagini cu tranzitii, panou din dreapta pe HOME, bara de jos. Decizia de conectare ramane in {@link JoinGate}.
 */
public final class FlowMainMenu extends Screen implements Hub {
    private static final ResourceLocation LOGO = new ResourceLocation("flowcitycore", "textures/gui/logo.png");
    private static final String[] NAV = {"HOME", "PLAY", "COMMUNITY NEWS", "CHANGELOGS", "SETTINGS", "DISCORD", "QUIT"};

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
    private final long openedAt = System.currentTimeMillis();
    private long lastFrame = openedAt;

    private final HubPage[] pages = new HubPage[8];
    private final PlayPage play;
    private final NewsPage news;
    private final RightPanel right;
    private int page = HOME;
    private long pageAt = openedAt;
    private int navSel = -1;
    private final float[] hover = new float[HubLayout.NAV];
    private float indY = -1f;
    private HubLayout lay;
    private int layKey;
    private Dlg dlg;
    private int dlgSel;
    private float fps = 60f;

    public FlowMainMenu() {
        super(Component.literal("FlowCity"));
        play = new PlayPage(this);
        news = new NewsPage(this);
        right = new RightPanel(this);
        pages[HOME] = new HomePage(this);
        pages[PLAY] = play;
        pages[NEWS] = news;
        pages[CHANGELOG] = new ChangelogPage(this);
        pages[SETTINGS] = new SettingsPage(this);
        pages[COMMUNITY] = new CommunityPage(this);
    }

    // ------------------------------------------------------------------ Hub

    @Override
    public void go(int p) {
        if (p < 0 || p >= pages.length || pages[p] == null) return;
        if (p != page) {
            page = p;
            pageAt = System.currentTimeMillis();
        }
        pages[page].onShow();
    }

    @Override
    public void openPost(int index) {
        go(NEWS);
        news.open(index);
    }

    @Override
    public void click() {
        if (minecraft == null) return;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void openUrl(String url) {
        if (MenuContent.safeUrl(url)) Util.getPlatform().openUri(url.trim());
    }

    @Override
    public void openDiscord() {
        String dc = cfg.discord == null || cfg.discord.trim().isEmpty() ? MenuConfig.DEFAULT_DISCORD : cfg.discord.trim();
        openUrl(dc);
    }

    @Override
    public void openScreen(Screen s) {
        minecraft.setScreen(s);
    }

    @Override
    public Screen self() {
        return this;
    }

    @Override
    public String ip() {
        return cfg.activeIp();
    }

    @Override
    public float scale() {
        return MenuSettings.get().scale();
    }

    @Override
    public void settingsChanged() {
        SceneBackground.animate = MenuSettings.get().animate();
        layKey = 0;
    }

    @Override
    public void confirm(String title, String body, String[] labels, Runnable[] actions, int def, int accent) {
        dlg = new Dlg(title, body, labels, actions, def, accent);
        dlgSel = def;
    }

    @Override
    public void connectNow() {
        connect();
    }

    // ------------------------------------------------------------------ ciclu de viata

    @Override
    protected void init() {
        layKey = 0;
        UpdateChecker.checkAsync(false);
        ContentStore.refresh(false);
        SceneBackground.animate = MenuSettings.get().animate();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        StatusPing.tick(ip());
        UpdateChecker.autoTick(cfg.autoUpdate);
    }

    // ------------------------------------------------------------------ conectare

    private void closeDialog() {
        dlg = null;
    }

    private void askQuit() {
        confirm("ÎNCHIDE JOCUL", "Sigur vrei să închizi Minecraft?", new String[] {"ÎNCHIDE", "ANULEAZĂ"},
            new Runnable[] {() -> minecraft.stop(), this::closeDialog}, 1, MenuUi.ORANGE);
    }

    @Override
    public void join() {
        if (play.busy()) return;
        boolean online = StatusPing.known && StatusPing.online;
        boolean mismatch = online && StatusParse.protocolMismatch(StatusPing.protocol, GameInfo.protocol());
        JoinGate.Decision d = JoinGate.decide(StatusPing.known, StatusPing.online, mismatch, UpdateChecker.updateAvailable(),
            cfg.forceUpdate, ignored);
        switch (d) {
            case REQUIRE_UPDATE:
                confirm("UPDATE OBLIGATORIU", "Există o versiune nouă (build " + UpdateChecker.latestBuild
                    + "). Instalează-o din Update Center ca să poți intra.", new String[] {"UPDATE CENTER", "ANULEAZĂ"},
                    new Runnable[] {this::openUpdate, this::closeDialog}, 0, MenuUi.ORANGE);
                break;
            case OFFER_UPDATE:
                confirm("UPDATE DISPONIBIL", "Există o versiune nouă (build " + UpdateChecker.latestBuild
                    + "). Recomandăm să actualizezi înainte de a intra.", new String[] {"UPDATE CENTER", "INTRĂ ORICUM"},
                    new Runnable[] {this::openUpdate, () -> ignoreAndJoin(JoinGate.Decision.OFFER_UPDATE)}, 0, MenuUi.CYAN);
                break;
            case CONFIRM_OFFLINE:
                confirm("SERVER OFFLINE", "Serverul nu răspunde acum. Poți încerca totuși conectarea.",
                    new String[] {"ÎNCEARCĂ ORICUM", "ANULEAZĂ"},
                    new Runnable[] {() -> ignoreAndJoin(JoinGate.Decision.CONFIRM_OFFLINE), this::closeDialog}, 1, MenuUi.WARN);
                break;
            case CONFIRM_VERSION:
                confirm("VERSIUNE DIFERITĂ", "Serverul raportează " + StatusParse.version(StatusPing.version, 28)
                    + ", jocul tău este " + GameInfo.mcVersion() + ".", new String[] {"CONTINUĂ", "ANULEAZĂ"},
                    new Runnable[] {() -> ignoreAndJoin(JoinGate.Decision.CONFIRM_VERSION), this::closeDialog}, 1, MenuUi.WARN);
                break;
            default:
                closeDialog();
                if (Rules.accepted()) beginConnect();
                else minecraft.setScreen(new RulesScreen(this, () -> {
                    minecraft.setScreen(this);
                    beginConnect();
                }));
                break;
        }
    }

    private void beginConnect() {
        go(PLAY);
        play.begin(this::connect);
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

    private void activateNav(int i) {
        click();
        switch (i) {
            case 5:
                openDiscord();
                break;
            case 6:
                askQuit();
                break;
            default:
                go(i);
                break;
        }
    }

    // ------------------------------------------------------------------ desen

    private HubLayout layout(int lw, int lh, boolean wantRight) {
        int key = (lw * 31 + lh) * 7 + (wantRight ? 1 : 0) + MenuSettings.get().uiScale * 100003;
        if (lay == null || key != layKey) {
            lay = HubLayout.compute(lw, lh, wantRight);
            layKey = key;
        }
        return lay;
    }

    @Override
    public void render(GuiGraphics g, int rawMx, int rawMy, float pt) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (dt > 0f) fps += (Math.min(500f, 1f / dt) - fps) * 0.08f;
        MenuSettings st = MenuSettings.get();
        float s = st.scale();

        scene.mouse(rawMx, rawMy, width, height);
        scene.render(g, width, height);

        int lw = Math.max(1, Math.round(width / s));
        int lh = Math.max(1, Math.round(height / s));
        int mx = Math.round(rawMx / s);
        int my = Math.round(rawMy / s);
        HubPage cur = pages[page];
        HubLayout l = layout(lw, lh, cur.wantsRight());
        boolean modal = dlg != null;
        int hx = modal ? -1 : mx;
        int hy = modal ? -1 : my;

        float in = Math.min(1f, (now - openedAt) / 500f);
        g.pose().pushPose();
        g.pose().scale(s, s, 1f);

        Gfx.alpha = in;
        drawSide(g, l, hx, hy, dt);

        float pt2 = Ui.ease(Math.min(1f, (now - pageAt) / 240f));
        float slide = st.performance ? 0f : (1f - pt2) * 14f;
        Gfx.alpha = in * (st.performance ? 1f : pt2);
        g.pose().pushPose();
        g.pose().translate(slide, 0f, 0f);
        cur.render(g, l.content, hx, hy, dt);
        if (cur.wantsRight() && !l.right.empty()) right.render(g, l.right, hx, hy);
        g.pose().popPose();

        Gfx.alpha = in;
        drawBar(g, l);
        Gfx.alpha = 1f;
        if (dlg != null) drawDialog(g, l, mx, my, lw, lh);
        g.pose().popPose();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private void drawSide(GuiGraphics g, HubLayout l, int mx, int my, float dt) {
        Rect sd = l.side;
        Gfx.rrect(g, sd.x, sd.y, sd.w, sd.h, 0f, 0x9005101C);
        Gfx.rrect(g, sd.right() - 1f, sd.y, 1f, sd.h, 0f, MenuUi.EDGE);

        Rect lg = l.logo;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, Gfx.alpha);
        g.blit(LOGO, lg.x, lg.y, lg.w, lg.h, 0f, 0f, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        float tx = lg.right() + 8f;
        float room = sd.right() - tx - 8f;
        float size = Math.max(9f, lg.h * 0.34f);
        while (size > 8f && Gfx.width("FLOWCITY", size, true) + 1.4f * 7 > room) size -= 1f;
        Gfx.text(g, "FLOWCITY", tx, lg.y + lg.h * 0.50f, size, MenuUi.TEXT, 0, true, 1.4f);
        Gfx.text(g, "ROLEPLAY", tx, lg.y + lg.h * 0.50f + 10f, 5.4f, MenuUi.MUTED, 0, true, 2f);

        // indicator animat pentru pagina activa
        int act = page <= SETTINGS ? page : -1;
        if (act >= 0) {
            float ty = l.nav[act].y;
            if (indY < 0f) indY = ty;
            indY += (ty - indY) * Math.min(1f, dt * 16f);
            Rect r = l.nav[act];
            Gfx.rrect(g, r.x, indY, r.w, r.h, 5f, 0x3038C8E8);
            Gfx.rrect(g, r.x, indY + 4f, 2.5f, r.h - 8f, 0f, MenuUi.CYAN);
        }
        for (int i = 0; i < HubLayout.NAV; i++) {
            Rect r = l.nav[i];
            boolean over = r.contains(mx, my);
            boolean hot = over || navSel == i;
            hover[i] += ((hot ? 1f : 0f) - hover[i]) * Math.min(1f, dt * 14f);
            boolean active = i == act;
            if (!active && hover[i] > 0.02f) Gfx.rrect(g, r.x, r.y, r.w, r.h, 5f, Ui.withAlpha(0xFFFFFFFF, 0.07f * hover[i]));
            int col = active ? MenuUi.CYAN : (i == 6 ? (hot ? MenuUi.ORANGE : 0xFFB07A55) : (hot ? MenuUi.TEXT : MenuUi.MUTED));
            Ui.icon(g, i, r.x + 16f, r.y + r.h / 2f, col);
            Gfx.text(g, NAV[i], r.x + 32f, r.y + r.h / 2f + 2.6f, 6.8f, active ? MenuUi.TEXT : col, 0, true, 1.1f);
            if (i == 3 && UpdateChecker.updateAvailable()) Gfx.disc(g, r.right() - 10f, r.y + r.h / 2f, 2.6f, MenuUi.ORANGE);
        }
    }

    private void drawBar(GuiGraphics g, HubLayout l) {
        Rect b = l.bar;
        Gfx.rrect(g, b.x, b.y, b.w, b.h, 0f, 0xB0050A14);
        Gfx.rrect(g, b.x, b.y, b.w, 1f, 0f, MenuUi.EDGE);
        float base = b.y + b.h / 2f + 2.2f;
        String info = "FLOWCITY NETWORK  ·  MINECRAFT " + GameInfo.mcVersion() + "  ·  CLIENT " + GameInfo.packVersion() + "  ·  © FLOWCITY";
        float room = b.w - l.margin * 2f - (MenuSettings.get().fps ? 54f : 0f);
        Gfx.text(g, MenuUi.clip(info, 5.8f, true, room), l.margin, base, 5.8f, MenuUi.FAINT, 0, true, 1f);
        if (MenuSettings.get().fps) {
            Gfx.text(g, Math.round(fps) + " FPS", b.right() - l.margin, base, 5.8f, MenuUi.MUTED, 2, true, 1f);
        }
    }

    private void drawDialog(GuiGraphics g, HubLayout l, int mx, int my, int lw, int lh) {
        Gfx.rrect(g, 0, 0, lw, lh, 0f, 0xA0030810);
        Rect r = l.dialog;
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

    private HubPage cur() {
        return pages[page];
    }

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
        if (cur().key(key)) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (cur().closeOverlay()) return true;
            if (page != HOME) {
                go(HOME);
                return true;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_TAB) {
            navSel = (navSel + 1) % HubLayout.NAV;
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP) {
            navSel = navSel < 0 ? HubLayout.NAV - 1 : (navSel - 1 + HubLayout.NAV) % HubLayout.NAV;
            return true;
        }
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && navSel >= 0) {
            activateNav(navSel);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private double lx(double v) {
        return v / MenuSettings.get().scale();
    }

    @Override
    public boolean mouseClicked(double rx, double ry, int button) {
        if (button != 0 || lay == null) return super.mouseClicked(rx, ry, button);
        double mx = lx(rx);
        double my = lx(ry);
        if (dlg != null) {
            Rect r = lay.dialog;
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
        for (int i = 0; i < HubLayout.NAV; i++) {
            if (lay.nav[i].contains(mx, my)) {
                navSel = i;
                activateNav(i);
                return true;
            }
        }
        if (cur().click(mx, my)) return true;
        if (cur().wantsRight() && !lay.right.empty() && lay.right.contains(mx, my)) {
            String dc = cfg.discord == null || cfg.discord.trim().isEmpty() ? MenuConfig.DEFAULT_DISCORD : cfg.discord.trim();
            if (right.click(mx, my, dc)) return true;
        }
        return super.mouseClicked(rx, ry, button);
    }

    @Override
    public boolean mouseDragged(double rx, double ry, int button, double dx, double dy) {
        if (dlg == null && cur().drag(lx(rx), lx(ry))) return true;
        return super.mouseDragged(rx, ry, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double rx, double ry, int button) {
        if (dlg == null && cur().release(lx(rx), lx(ry))) return true;
        return super.mouseReleased(rx, ry, button);
    }

    @Override
    public boolean mouseScrolled(double rx, double ry, double delta) {
        if (dlg == null && cur().scroll(lx(rx), lx(ry), delta)) return true;
        return super.mouseScrolled(rx, ry, delta);
    }
}
