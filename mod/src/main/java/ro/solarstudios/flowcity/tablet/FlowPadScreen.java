package ro.solarstudios.flowcity.tablet;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.phone.PhoneState;

/**
 * FLOWPAD OS: sistemul tabletei. Ecran landscape gandit pentru suprafata mare: widget-uri in stanga, grila de aplicatii pe pagini in
 * dreapta, dock plutitor, centru de notificari (stanga-sus), setari rapide (dreapta-sus), multitasking, drag & drop pentru iconite.
 * Aplicatiile interne ruleaza in fereastra tabletei; celelalte deschid ecranele existente ale modului.
 */
public final class FlowPadScreen extends FlowScreen {
    static final int TEXT = FlowPadAppsUi.TEXT;
    static final int MUTED = FlowPadAppsUi.MUTED;
    static final int FAINT = FlowPadAppsUi.FAINT;
    static final int ACC = FlowPadAppsUi.ACC;
    private static final int LINE = 0xFF2B323D;
    private static final int PANEL = 0xF2141922;

    static final String[] WALL_NAMES = {"Seara", "Fiord", "Aurora", "Nisip", "Prune", "Grafit"};
    private static final int[][] WALLS = {
        {0xFF1B2F55, 0xFF0A1220, 0xFF4B78C8}, {0xFF123E52, 0xFF07161E, 0xFF3CB5B0}, {0xFF1E3A36, 0xFF0A1514, 0xFF6BDC9A},
        {0xFF5A4630, 0xFF1D160E, 0xFFE3B778}, {0xFF3F2650, 0xFF140B1B, 0xFFB880E6}, {0xFF2D3138, 0xFF0F1114, 0xFF8791A1}};

    private static final LinkedHashSet<String> RECENTS = new LinkedHashSet<>();

    // geometrie (recalculata la fiecare frame)
    private int bx;
    private int by;
    private int bw;
    private int bh;
    private int sx;
    private int sy;
    private int sw;
    private int sh;

    private final long born = System.currentTimeMillis();
    private boolean closing;
    private long closeAt;
    private String app;
    private long appSince;
    private float fromX;
    private float fromY;
    private boolean switcher;
    private boolean notif;
    private boolean qs;
    private long panelSince;
    private boolean edit;
    private int page;
    private float pageX;
    private int pages = 1;
    private int cols = 4;
    private int rows = 3;
    private int per = 12;
    private float gridX;
    private float gridY;
    private float gridW;
    private float gridH;
    private final List<float[]> iconRects = new ArrayList<>();
    private final List<String> iconIds = new ArrayList<>();
    private final List<float[]> sliders = new ArrayList<>();
    private int dragSlider = -1;
    private float time;

    // apasare / drag pe iconite
    private String pressId;
    private double pressX;
    private double pressY;
    private long pressAt;
    private boolean dragging;
    private double dragX;
    private double dragY;
    private boolean swiping;
    private double swipeStart;
    private float dragDx;
    private long edgeAt;

    final EditBox noteField = field("Scrie o notita...", 160, null);
    final EditBox dayField = field("Notita pentru ziua aleasa", 120, v -> {
        FlowPadPrefs.days.put(FlowPadAppsUi.selDay, v);
        FlowPadPrefs.touch();
    });
    int notesScroll;

    public FlowPadScreen() {
        super("FlowPad", 600, 400);
        FlowPadPrefs.load();
        ro.solarstudios.flowcity.phone.PhoneClient.requestStore();
        ro.solarstudios.flowcity.phone.PhoneClient.requestThreads();
        ro.solarstudios.flowcity.phone.PhoneClient.requestCalls();
        FlowPadAppsUi.selectDay(FlowPadAppsUi.selDay, this);
    }

    @Override
    protected boolean framed() {
        return false;
    }

    @Override
    protected List<EditBox> fields() {
        List<EditBox> l = new ArrayList<>(2);
        if ("notes".equals(app)) l.add(noteField);
        if ("calendar".equals(app)) l.add(dayField);
        return l;
    }

    @Override
    protected void onEnter(EditBox f) {
        if (f == noteField) FlowPadAppsUi.addNote(this);
        else focus(f, false);
    }

    @Override
    public void removed() {
        FlowPadPrefs.save();
        super.removed();
    }

    // ------------------------------------------------------------------ utilitare pentru aplicatii

    void zone(int x, int y, int w, int h, Runnable r) {
        hit(x, y, Math.max(1, w), Math.max(1, h), r);
    }

    void say(String m) {
        toast(m, false);
    }

    void fieldBox(GuiGraphics ms, EditBox f, int x, int y, int w, int h, int mx, int my) {
        Gfx.rrect(ms, x, y, w, h, 6f, 0xFF10141B);
        Gfx.rrect(ms, x + 3, y + h - 2, w - 6, 1.4f, 0.7f, f.isFocused() ? ACC : LINE);
        f.setX(x + 8);
        f.setY(y + (h - 8) / 2);
        f.setWidth(w - 14);
        f.render(ms, mx, my, 0);
    }

    String clip(String s, float size, float maxW) {
        if (Gfx.width(s, size, false) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Gfx.width(t + "...", size, false) > maxW) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    void btn(GuiGraphics ms, String label, int x, int y, int w, int h, int mx, int my, boolean on, int color, Runnable r) {
        boolean hv = on && Ui.in(mx, my, x, y, w, h);
        Gfx.rrect(ms, x, y, w, h, Math.min(h / 2f, 9f), hv ? 0xFF2E3748 : (on ? 0xFF222936 : 0xFF181D26));
        Gfx.text(ms, label, x + w / 2f, y + h / 2f + 2.8f, 7.4f, on ? color : FAINT, 1, true, 0.3f);
        if (on) zone(x, y, w, h, r);
    }

    void toggle(GuiGraphics ms, String label, int x, int y, int w, boolean on, int mx, int my, Runnable r) {
        Gfx.text(ms, label, x, y + 11, 8f, TEXT, 0, false, 0.2f);
        Gfx.rrect(ms, x + w - 30, y + 1, 30, 15, 7.5f, on ? ACC : 0xFF39414E);
        Gfx.disc(ms, x + w - (on ? 8.5f : 21.5f), y + 8.5f, 5.6f, 0xFFFFFFFF);
        zone(x, y, w, 17, r);
    }

    float sliderGet(int id) {
        return id == 0 ? (FlowPadPrefs.brightness - 0.35f) / 0.65f : FlowSounds.volume;
    }

    private void sliderSet(int id, float v) {
        v = Math.max(0f, Math.min(1f, v));
        if (id == 0) FlowPadPrefs.brightness = 0.35f + 0.65f * v;
        else FlowSounds.volume = v;
        FlowPadPrefs.touch();
    }

    void slider(GuiGraphics ms, int id, int x, int y, int w, int mx, int my) {
        float v = sliderGet(id);
        Gfx.rrect(ms, x, y + 4, w, 5, 2.5f, 0xFF39414E);
        Gfx.rrect(ms, x, y + 4, Math.max(5f, w * v), 5, 2.5f, ACC);
        Gfx.disc(ms, x + w * v, y + 6.5f, 6f, 0xFFF4F6FA);
        sliders.add(new float[] {x - 6, y - 3, w + 12, 18, id});
    }

    static String dateStr(boolean upper) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String[] days = {"Duminica", "Luni", "Marti", "Miercuri", "Joi", "Vineri", "Sambata"};
        String[] months = {"ian", "feb", "mar", "apr", "mai", "iun", "iul", "aug", "sep", "oct", "noi", "dec"};
        String s = days[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1] + ", " + cal.get(java.util.Calendar.DAY_OF_MONTH) + " " + months[cal.get(java.util.Calendar.MONTH)];
        return upper ? s.toUpperCase(java.util.Locale.ROOT) : s;
    }

    static String hhmm() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return String.format("%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE));
    }

    static String gameTime(Minecraft mc) {
        if (mc.level == null) return "--:--";
        long t = mc.level.getDayTime() % 24000L;
        return String.format("%02d:%02d", (int) ((t / 1000L + 6) % 24), (int) ((t % 1000L) * 60 / 1000));
    }

    static void paintWall(GuiGraphics ms, int idx, float x, float y, float w, float h, float r) {
        int[] c = WALLS[Math.max(0, Math.min(5, idx))];
        Gfx.rrect(ms, x, y, w, h, r, c[0], c[1]);
        float gx = x + w * 0.78f;
        float gy = y + h * 0.86f;
        for (int i = 0; i < 4; i++) Gfx.disc(ms, gx, gy, h * (0.5f - i * 0.1f), Gfx.fade(c[2], 0.10f));
    }

    // ------------------------------------------------------------------ aplicatii (liste)

    private static final String[] DEFAULT_DOCK = {"phone", "messages", "gps", "bank", "camera"};

    private List<String> dockIds() {
        List<String> d = new ArrayList<>();
        for (String id : FlowPadPrefs.dock) {
            FlowPadApps.App a = FlowPadApps.get(id);
            if (a != null && FlowPadApps.allowed(a) && !d.contains(id) && d.size() < 5) d.add(id);
        }
        if (FlowPadPrefs.dock.isEmpty()) {
            for (String id : DEFAULT_DOCK) d.add(id);
        }
        return d;
    }

    private List<String> gridIds() {
        List<String> dock = dockIds();
        List<String> g = new ArrayList<>();
        for (String id : FlowPadPrefs.order) {
            FlowPadApps.App a = FlowPadApps.get(id);
            if (a != null && FlowPadApps.allowed(a) && !dock.contains(id) && !g.contains(id)) g.add(id);
        }
        for (FlowPadApps.App a : FlowPadApps.visible()) if (!dock.contains(a.id) && !g.contains(a.id)) g.add(a.id);
        return g;
    }

    private void commit(List<String> dock, List<String> grid) {
        FlowPadPrefs.dock.clear();
        FlowPadPrefs.dock.addAll(dock);
        FlowPadPrefs.order.clear();
        FlowPadPrefs.order.addAll(grid);
        FlowPadPrefs.touch();
    }

    void openApp(String id) {
        FlowPadApps.App a = FlowPadApps.get(id);
        if (a == null || !FlowPadApps.allowed(a)) return;
        RECENTS.remove(id);
        RECENTS.add(id);
        while (RECENTS.size() > 12) RECENTS.remove(RECENTS.iterator().next());
        notif = false;
        qs = false;
        switcher = false;
        edit = false;
        if (a.internal) {
            app = id;
            appSince = System.currentTimeMillis();
            focusAll(false);
            FlowSounds.play("notify", 0.4F);
        } else {
            FlowPadApps.launchExternal(a);
        }
    }

    private void focusAll(boolean on) {
        focus(noteField, on);
        focus(dayField, on);
    }

    private void goHome() {
        if (app != null) {
            app = null;
            focusAll(false);
            return;
        }
        if (switcher || notif || qs || edit) {
            switcher = false;
            notif = false;
            qs = false;
            edit = false;
        }
    }

    private void startClose() {
        if (closing) return;
        closing = true;
        closeAt = System.currentTimeMillis();
        FlowSounds.play("notify", 0.3F);
    }

    // ------------------------------------------------------------------ desen

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        time += 0.05f;
        float open = closing ? 1f - ease((now - closeAt) / 240f) : ease((now - born) / 300f);
        if (closing && now - closeAt >= 240) {
            mc.setScreen(null);
            return;
        }
        sliders.clear();
        iconRects.clear();
        iconIds.clear();
        Ui.rect(ms, 0, 0, width, height, ((int) (open * 150) << 24) | 0x05070B);
        bh = Math.min(height - 14, (int) ((width - 14) / 1.4f));
        bw = (int) (bh * 1.4f);
        bx = (width - bw) / 2;
        by = (height - bh) / 2;
        int bz = Math.max(5, bh / 44);
        sx = bx + bz;
        sy = by + bz;
        sw = bw - bz * 2;
        sh = bh - bz * 2;
        float cx = width / 2f;
        float cy = height / 2f;
        ms.pose().pushPose();
        ms.pose().translate(cx, cy + (1f - open) * 90f, 0);
        float sc = 0.82f + 0.18f * open;
        ms.pose().scale(sc, sc, 1f);
        ms.pose().translate(-cx, -cy, 0);
        Gfx.alpha = open;
        try {
            chassis(ms, bz);
            Ui.scissor(sx, sy, sw, sh);
            if (app == null || now - appSince < 230) home(ms, mx, my, now);
            if (app != null) appWindow(ms, mx, my, now);
            drawSwitcher(ms, mx, my);
            statusBar(ms, mx, my);
            drawPanels(ms, mx, my, now);
            if (FlowPadPrefs.brightness < 0.99f) Ui.rect(ms, sx, sy, sw, sh, ((int) ((1f - FlowPadPrefs.brightness) * 190) << 24));
            Ui.endScissor();
            corners(ms, sx, sy, sw, sh, Math.max(8f, bz * 2.4f));
            // bara home (software) + buton home
            Gfx.rrect(ms, sx + sw / 2f - 34, sy + sh - 6, 68, 3, 1.5f, 0xDDF2F7FF);
            zone(sx + sw / 2 - 42, sy + sh - 12, 84, 12, this::goHome);
        } finally {
            Gfx.alpha = 1f;
            ms.pose().popPose();
        }
    }

    private void chassis(GuiGraphics ms, int bz) {
        float r = Math.max(12f, bz * 3.2f);
        // butoane laterale: pornire (sus) si volum (dreapta)
        Gfx.rrect(ms, bx + bw - 70, by - 2.4f, 26, 3.4f, 1.4f, 0xFF7A808A, 0xFF4A4F58);
        zone(bx + bw - 72, by - 4, 30, 8, this::startClose);
        Gfx.rrect(ms, bx + bw - 1f, by + 30, 3.2f, 18, 1.4f, 0xFF7A808A, 0xFF4A4F58);
        Gfx.rrect(ms, bx + bw - 1f, by + 54, 3.2f, 18, 1.4f, 0xFF7A808A, 0xFF4A4F58);
        zone(bx + bw - 3, by + 30, 7, 18, () -> FlowSounds.volume = Math.min(1f, FlowSounds.volume + 0.25f));
        zone(bx + bw - 3, by + 54, 7, 18, () -> FlowSounds.volume = Math.max(0f, FlowSounds.volume - 0.25f));
        Gfx.rrect(ms, bx + 2, by + 4, bw, bh, r, 0x66000000);
        Gfx.rrect(ms, bx - 1, by - 1, bw + 2, bh + 2, r + 1, 0xFF0A0B0E);
        boolean cased = FlowPadAccessory.caseOn();
        Gfx.rrect(ms, bx, by, bw, bh, r, cased ? 0xFF7656D8 : 0xFF6B7079, cased ? 0xFF2E2060 : 0xFF30343B);
        Gfx.rrect(ms, bx + 1.2f, by + 1.2f, bw - 2.4f, bh - 2.4f, r - 1.2f, cased ? 0xFF5A40AE : 0xFF52575F, cased ? 0xFF241852 : 0xFF262A30);
        Gfx.rrect(ms, bx + r * 0.6f, by + 1.6f, bw - r * 1.2f, 1.1f, 0.55f, 0x4CFFFFFF);
        Gfx.rrect(ms, sx - 2, sy - 2, sw + 4, sh + 4, r * 0.55f, 0xFF050608);
        // camera frontala (centrul ramei de sus)
        Gfx.disc(ms, bx + bw / 2f, by + bz / 2f + 0.5f, 1.6f, 0xFF141A28);
        Gfx.disc(ms, bx + bw / 2f - 0.4f, by + bz / 2f, 0.6f, 0x99FFFFFF);
    }

    private static void corners(GuiGraphics ms, float x, float y, float w, float h, float r) {
        float[][] c = {{x, y, x + r, y + r, 180}, {x + w, y, x + w - r, y + r, 270}, {x + w, y + h, x + w - r, y + h - r, 0}, {x, y + h, x + r, y + h - r, 90}};
        for (float[] k : c) {
            int n = 8;
            float[] pts = new float[(n + 2) * 2];
            pts[0] = k[0];
            pts[1] = k[1];
            for (int i = 0; i <= n; i++) {
                double a = Math.toRadians(k[4] + 90.0 * i / n);
                pts[2 + i * 2] = k[2] + (float) Math.cos(a) * r;
                pts[3 + i * 2] = k[3] + (float) Math.sin(a) * r;
            }
            Gfx.poly(ms, pts, 0xFF050608);
        }
    }

    private void statusBar(GuiGraphics ms, int mx, int my) {
        Gfx.text(ms, hhmm(), sx + 14, sy + 12, 8.2f, TEXT, 0, true, 0.2f);
        Gfx.text(ms, dateStr(false), sx + 14 + Gfx.width(hhmm(), 8.2f, true) + 8, sy + 11.8f, 7f, MUTED, 0, false, 0.2f);
        // semnal / wi-fi / baterie (doar vizual)
        float rx = sx + sw - 14;
        Gfx.rrect(ms, rx - 15, sy + 6, 13.5f, 6.6f, 2.2f, 0x77FFFFFF);
        Gfx.rrect(ms, rx - 14, sy + 7, 11.5f, 4.6f, 1.5f, TEXT);
        Gfx.rrect(ms, rx - 1f, sy + 7.8f, 1.5f, 3f, 0.7f, 0x77FFFFFF);
        for (int i = 0; i < 4; i++) {
            float h = 2f + i * 1.6f;
            Gfx.rrect(ms, rx - 40 + i * 3.6f, sy + 12.4f - h, 2.4f, h, 1.1f, TEXT);
        }
        if (!notif && !qs && !switcher) {
            zone(sx, sy, Math.min(150, sw / 3), 16, () -> openPanel(true));
            zone(sx + sw - 90, sy, 90, 16, () -> openPanel(false));
        }
    }

    private void openPanel(boolean n) {
        notif = n;
        qs = !n;
        panelSince = System.currentTimeMillis();
        switcher = false;
        edit = false;
        FlowSounds.play("notify", 0.3F);
    }

    // ------------------------------------------------------------------ ecranul principal

    private void home(GuiGraphics ms, int mx, int my, long now) {
        paintWall(ms, FlowPadPrefs.wall, sx, sy, sw, sh, 0f);
        boolean wid = FlowPadPrefs.widgets && sw >= 330;
        int wcol = wid ? Math.max(150, (int) (sw * 0.34f)) : 0;
        int dockH = 46;
        int dockY = sy + sh - dockH - 12;
        gridX = sx + (wid ? wcol + 18 : 14);
        gridY = sy + 26;
        gridW = sx + sw - 14 - gridX;
        gridH = dockY - 20 - gridY;
        int isz = FlowPadPrefs.bigIcons ? 44 : 36;
        float cellW = isz + (FlowPadPrefs.bigIcons ? 30 : 28);
        float cellH = isz + 22;
        cols = Math.max(3, (int) (gridW / cellW));
        rows = Math.max(1, (int) (gridH / cellH));
        per = cols * rows;
        List<String> grid = gridIds();
        pages = Math.max(1, (grid.size() + per - 1) / per);
        if (edit && grid.size() % per == 0 && !grid.isEmpty()) pages++;
        page = Math.max(0, Math.min(page, pages - 1));
        pageX += (page - pageX) * 0.22f;
        if (Math.abs(page - pageX) < 0.002f) pageX = page;
        if (wid) widgetsCol(ms, sx + 12, sy + 26, wcol, dockY - 8 - (sy + 26), mx, my);
        float cw = gridW / cols;
        float ch = gridH / rows;
        Ui.scissor((int) gridX - 6, (int) gridY - 4, (int) gridW + 12, (int) gridH + 8);
        for (int p = 0; p < pages; p++) {
            float offX = (p - pageX) * gridW - dragDx;
            if (offX > gridW + 20 || offX < -gridW - 20) continue;
            for (int i = 0; i < per; i++) {
                int idx = p * per + i;
                if (idx >= grid.size()) break;
                String id = grid.get(idx);
                if (dragging && id.equals(pressId)) continue;
                float ix = gridX + offX + (i % cols) * cw + (cw - isz) / 2f;
                float iy = gridY + (i / cols) * ch + 2;
                drawIcon(ms, id, ix, iy, isz, mx, my, true);
                if (p == page && Math.abs(offX) < 1f) {
                    iconRects.add(new float[] {ix - 4, iy - 2, isz + 8, isz + 22});
                    iconIds.add(id);
                }
            }
        }
        Ui.endScissor();
        // indicator pagini
        if (pages > 1) {
            float dx0 = gridX + gridW / 2f - (pages - 1) * 5f;
            for (int i = 0; i < pages; i++) {
                final int pi = i;
                if (i == page) Gfx.rrect(ms, dx0 + i * 10f - 4, dockY - 13, 8, 4, 2f, TEXT);
                else Gfx.disc(ms, dx0 + i * 10f, dockY - 11, 2f, 0x66FFFFFF);
                zone((int) (dx0 + i * 10f - 6), dockY - 18, 12, 14, () -> page = pi);
            }
        }
        if (edit) {
            btn(ms, "GATA", (int) (gridX + gridW - 60), sy + 22, 56, 16, mx, my, true, ACC, () -> edit = false);
            Gfx.text(ms, "Trage iconitele ca sa le muti. Pune-le in dock ca sa le fixezi.", gridX, sy + 33, 6.8f, MUTED, 0, false, 0.2f);
        }
        drawDock(ms, mx, my, dockY, dockH);
        if (dragging) drawIcon(ms, pressId, (float) dragX - isz / 2f, (float) dragY - isz / 2f, isz * 1.12f, mx, my, false);
        // apasare lunga -> mod editare
        if (pressId != null && !edit && !dragging && now - pressAt > 450) {
            edit = true;
            FlowSounds.play("notify", 0.5F);
        }
    }

    private void drawIcon(GuiGraphics ms, String id, float x, float y, float sz, int mx, int my, boolean label) {
        FlowPadApps.App a = FlowPadApps.get(id);
        if (a == null) return;
        float ox = x;
        float oy = y;
        if (edit && !id.equals(pressId)) {
            int h = id.hashCode();
            ox += (float) Math.sin(time * 9f + h) * 0.9f;
            oy += (float) Math.cos(time * 10f + h * 0.7f) * 0.7f;
        }
        boolean hv = !edit && Ui.in(mx, my, (int) x - 4, (int) y - 2, (int) sz + 8, (int) sz + 20);
        float r = sz * 0.24f;
        Gfx.rrect(ms, ox + 0.4f, oy + 1.8f, sz, sz, r, 0x55000000);
        int c1 = hv ? Gfx.mixArgb(a.c1, 0xFFFFFFFF, 0.14f) : a.c1;
        Gfx.rrect(ms, ox, oy, sz, sz, r, c1, a.c2);
        Gfx.rrect(ms, ox + 1.2f, oy + 1f, sz - 2.4f, sz * 0.46f, r - 1.2f, 0x2CFFFFFF, 0x00FFFFFF);
        glyph(ms, id, ox + sz / 2f, oy + sz / 2f, sz / 30f);
        int b = badge(id);
        if (b > 0) {
            Gfx.disc(ms, ox + sz - 1, oy + 1, 5.6f, 0xFFFF3B30);
            Gfx.text(ms, b > 9 ? "9+" : String.valueOf(b), ox + sz - 1, oy + 3.6f, 6f, 0xFFFFFFFF, 1, true, 0f);
        }
        if (label) Gfx.textS(ms, a.name, ox + sz / 2f, oy + sz + 10f, 6.8f, TEXT, 1, false, 0.1f);
    }

    private static int badge(String id) {
        switch (id) {
            case "messages": return PhoneState.unread;
            case "phone": return PhoneState.missed;
            case "notify": return ro.solarstudios.flowcity.notify.NotifyState.unread;
            default: return 0;
        }
    }

    private void drawDock(GuiGraphics ms, int mx, int my, int dockY, int dockH) {
        List<String> dock = dockIds();
        List<String> rec = new ArrayList<>();
        List<String> tmp = new ArrayList<>(RECENTS);
        for (int i = tmp.size() - 1; i >= 0 && rec.size() < 3; i--) if (!dock.contains(tmp.get(i))) rec.add(tmp.get(i));
        int dsz = 32;
        int n = dock.size();
        int dw = n * (dsz + 8) + 12 + (rec.isEmpty() ? 0 : 10 + rec.size() * (dsz + 8));
        float dx = sx + (sw - dw) / 2f;
        Gfx.rrect(ms, dx + 0.5f, dockY + 2f, dw, dockH, 18f, 0x44000000);
        Gfx.rrect(ms, dx, dockY, dw, dockH, 18f, 0x55FFFFFF & 0x66202838 | 0x55000000, 0x44181E2C);
        Gfx.rrect(ms, dx + 6, dockY + 0.8f, dw - 12, 1f, 0.5f, 0x40FFFFFF);
        float ix = dx + 10;
        for (String id : dock) {
            final String fid = id;
            drawIcon(ms, id, ix, dockY + 7, dsz, mx, my, false);
            zone((int) ix - 2, dockY + 4, dsz + 4, dsz + 8, () -> {
                if (!edit) openApp(fid);
            });
            ix += dsz + 8;
        }
        if (!rec.isEmpty()) {
            Gfx.rrect(ms, ix + 1, dockY + 10, 1.4f, dockH - 20, 0.7f, 0x44FFFFFF);
            ix += 10;
            for (String id : rec) {
                final String fid = id;
                drawIcon(ms, id, ix, dockY + 7, dsz, mx, my, false);
                zone((int) ix - 2, dockY + 4, dsz + 4, dsz + 8, () -> openApp(fid));
                ix += dsz + 8;
            }
        }
        // multitasking: doua pagini suprapuse
        float mxx = sx + 16;
        float myy = dockY + 8;
        boolean hv = Ui.in(mx, my, (int) mxx, (int) myy, 30, 30);
        Gfx.rrect(ms, mxx, myy, 30, 30, 10f, hv ? 0x66FFFFFF : 0x40FFFFFF);
        Gfx.rrect(ms, mxx + 9, myy + 6, 13, 13, 3f, 0xCCFFFFFF);
        Gfx.rrect(ms, mxx + 6, myy + 10, 13, 13, 3f, 0xFF3A4252);
        Gfx.rrect(ms, mxx + 7, myy + 11, 11, 11, 2.2f, 0xFFF2F4F8);
        zone((int) mxx, (int) myy, 30, 30, () -> {
            switcher = !switcher;
            notif = false;
            qs = false;
            edit = false;
        });
        dockLeft = dx;
        dockRight = dx + dw;
        dockTop = dockY;
    }

    private float dockLeft;
    private float dockRight;
    private int dockTop;

    private void widgetsCol(GuiGraphics ms, int x, int y, int w, int h, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        int g = 8;
        // ceas
        int h1 = 72;
        card(ms, x, y, w, h1);
        Gfx.text(ms, hhmm(), x + 14, y + 36, 32f, TEXT, 0, true, 0.6f);
        Gfx.text(ms, dateStr(false), x + 15, y + 52, 7.6f, MUTED, 0, false, 0.3f);
        Gfx.text(ms, "Ora din joc " + gameTime(mc), x + 15, y + 64, 6.8f, ACC, 0, false, 0.2f);
        zone(x, y, w, h1, () -> openApp("clock"));
        // vremea
        int y2 = y + h1 + g;
        int h2 = 52;
        card(ms, x, y2, w, h2);
        int cond = FlowPadAppsUi.weatherCond(mc);
        FlowPadAppsUi.weatherGlyph(ms, x + 28, y2 + 25, cond, 0.9f);
        Gfx.text(ms, FlowPadAppsUi.COND[cond], x + 58, y2 + 24, 9f, TEXT, 0, true, 0.2f);
        Gfx.text(ms, "Vremea din oras", x + 58, y2 + 38, 6.6f, MUTED, 0, false, 0.2f);
        zone(x, y2, w, h2, () -> openApp("weather"));
        // azi
        int y3 = y2 + h2 + g;
        int h3 = Math.max(60, y + h - y3);
        card(ms, x, y3, w, h3);
        Gfx.text(ms, "AZI", x + 14, y3 + 16, 7f, FAINT, 0, true, 1.2f);
        int ry = y3 + 24;
        ry = todayRow(ms, x, ry, w, "Sold", PhoneState.storeLoaded ? Ui.money(PhoneState.balance) : "---", 0xFF3376E8, "bank", mx, my);
        ry = todayRow(ms, x, ry, w, "Mesaje", PhoneState.unread + " necitite", 0xFF34C759, "messages", mx, my);
        if (ry + 16 < y3 + h3) ry = todayRow(ms, x, ry, w, "Apeluri", PhoneState.missed + " pierdute", 0xFFFF453A, "phone", mx, my);
        if (ry + 16 < y3 + h3) {
            double d = ro.solarstudios.flowcity.gps.GpsNav.active ? ro.solarstudios.flowcity.gps.GpsNav.distance(mc) : -1;
            todayRow(ms, x, ry, w, "GPS", d >= 0 ? ro.solarstudios.flowcity.gps.GpsNav.fmtDist(d) : "inactiv", 0xFF2CB7CC, "gps", mx, my);
        }
    }

    private int todayRow(GuiGraphics ms, int x, int y, int w, String k, String v, int col, String openId, int mx, int my) {
        boolean hv = Ui.in(mx, my, x + 6, y - 2, w - 12, 18);
        if (hv) Gfx.rrect(ms, x + 6, y - 2, w - 12, 18, 6f, 0x22FFFFFF);
        Gfx.disc(ms, x + 16, y + 6.5f, 3f, col);
        Gfx.text(ms, k, x + 26, y + 9.5f, 7.4f, MUTED, 0, false, 0.2f);
        Gfx.text(ms, clip(v, 7.8f, w - 90), x + w - 12, y + 9.5f, 7.8f, TEXT, 2, true, 0.1f);
        zone(x + 6, y - 2, w - 12, 18, () -> openApp(openId));
        return y + 19;
    }

    private void card(GuiGraphics ms, int x, int y, int w, int h) {
        Gfx.rrect(ms, x, y, w, h, 14f, 0x66141A26, 0x55101521);
        Gfx.rrect(ms, x + 8, y + 0.8f, w - 16, 1f, 0.5f, 0x2AFFFFFF);
    }

    // ------------------------------------------------------------------ glife

    private void glyph(GuiGraphics ms, String id, float cx, float cy, float k) {
        int w = 0xFFFFFFFF;
        switch (id) {
            case "calc":
                for (int i = 0; i < 4; i++) Gfx.rrect(ms, cx - 8f * k + (i % 2) * 9f * k, cy - 2f * k + (i / 2) * 8f * k, 7f * k, 6f * k, 1.6f * k, i == 3 ? 0xFFFF9F0A : w);
                Gfx.rrect(ms, cx - 8f * k, cy - 9f * k, 16f * k, 5.5f * k, 1.6f * k, 0xAAFFFFFF);
                break;
            case "calendar":
                Gfx.rrect(ms, cx - 9f * k, cy - 9f * k, 18f * k, 18f * k, 3f * k, w);
                Gfx.rrect(ms, cx - 9f * k, cy - 9f * k, 18f * k, 5f * k, 2.4f * k, 0xFFE0453C);
                Gfx.text(ms, String.valueOf(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)), cx, cy + 6f * k, 9f * k, 0xFF20242C, 1, true, 0f);
                break;
            case "notes":
                Gfx.rrect(ms, cx - 8f * k, cy - 9f * k, 16f * k, 18f * k, 2.6f * k, w);
                Gfx.rrect(ms, cx - 8f * k, cy - 9f * k, 16f * k, 4f * k, 2f * k, 0xFFE0A52C);
                for (int i = 0; i < 3; i++) Gfx.rrect(ms, cx - 5f * k, cy - 2f * k + i * 4f * k, i == 2 ? 6f * k : 10f * k, 1.2f * k, 0.6f * k, 0xFFB0B6C0);
                break;
            case "clock":
                Gfx.ring(ms, cx, cy, 8f * k, 10f * k, w, w);
                Gfx.line(ms, cx, cy, cx, cy - 6f * k, 1.6f * k, w);
                Gfx.line(ms, cx, cy, cx + 4.5f * k, cy + 2f * k, 1.6f * k, 0xFFFF9F0A);
                break;
            case "weather":
                Gfx.disc(ms, cx - 3f * k, cy - 3f * k, 6f * k, 0xFFFFD84D);
                Gfx.rrect(ms, cx - 9f * k, cy + 0.5f * k, 18f * k, 7f * k, 3.5f * k, w);
                Gfx.disc(ms, cx - 1f * k, cy + 0.5f * k, 4.6f * k, w);
                break;
            case "settings":
                Gfx.ring(ms, cx, cy, 4f * k, 8f * k, w, w);
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(i * 60);
                    Gfx.disc(ms, cx + (float) Math.cos(a) * 8.6f * k, cy + (float) Math.sin(a) * 8.6f * k, 2.2f * k, w);
                }
                break;
            case "camera":
                Gfx.rrect(ms, cx - 9f * k, cy - 5f * k, 18f * k, 13f * k, 3f * k, w);
                Gfx.rrect(ms, cx - 3.5f * k, cy - 8f * k, 7f * k, 4f * k, 1.5f * k, w);
                Gfx.disc(ms, cx, cy + 1.5f * k, 4.6f * k, 0xFF3A4152);
                Gfx.disc(ms, cx, cy + 1.5f * k, 2.6f * k, 0xFF8FA8D8);
                break;
            case "gallery":
                Gfx.rrect(ms, cx - 9f * k, cy - 8f * k, 18f * k, 16f * k, 2.5f * k, w);
                Gfx.poly(ms, new float[] {cx - 7f * k, cy + 6f * k, cx - 1f * k, cy - 2f * k, cx + 4f * k, cy + 6f * k}, 0xFF3FA05A);
                Gfx.disc(ms, cx + 4f * k, cy - 3.5f * k, 2.2f * k, 0xFFF5A623);
                break;
            case "gps":
                Gfx.disc(ms, cx, cy - 2f * k, 6.5f * k, w);
                Gfx.poly(ms, new float[] {cx - 5.2f * k, cy + 1f * k, cx + 5.2f * k, cy + 1f * k, cx, cy + 9.5f * k}, w);
                Gfx.disc(ms, cx, cy - 2f * k, 2.4f * k, 0xFF137A92);
                break;
            case "bank":
                Gfx.poly(ms, new float[] {cx - 9f * k, cy - 3f * k, cx, cy - 9f * k, cx + 9f * k, cy - 3f * k}, w);
                for (int i = 0; i < 3; i++) Gfx.rrect(ms, cx - 7f * k + i * 5.6f * k, cy - 1.6f * k, 3f * k, 8f * k, 0.8f * k, w);
                Gfx.rrect(ms, cx - 9f * k, cy + 7f * k, 18f * k, 2.4f * k, 1f * k, w);
                break;
            case "pay":
            case "wallet":
                Gfx.rrect(ms, cx - 9f * k, cy - 6f * k, 18f * k, 12f * k, 2.6f * k, w);
                Gfx.rrect(ms, cx - 9f * k, cy - 2.5f * k, 18f * k, 2.6f * k, 0f, 0xFF5036BA);
                Gfx.rrect(ms, cx - 6f * k, cy + 2.5f * k, 5f * k, 1.6f * k, 0.8f * k, 0xFFB0B6C0);
                break;
            case "ads":
                Gfx.rrect(ms, cx - 8f * k, cy - 4f * k, 16f * k, 13f * k, 2.6f * k, w);
                Gfx.ring(ms, cx, cy - 4f * k, 3.6f * k, 5f * k, w, w);
                break;
            case "messages":
                Gfx.rrect(ms, cx - 9f * k, cy - 7f * k, 18f * k, 12.5f * k, 5.5f * k, w);
                Gfx.poly(ms, new float[] {cx - 5f * k, cy + 4f * k, cx - 7.5f * k, cy + 9f * k, cx - 0.5f * k, cy + 5f * k}, w);
                break;
            case "phone":
                Gfx.line(ms, cx - 5f * k, cy + 5f * k, cx + 5f * k, cy - 5f * k, 5.4f * k, w);
                Gfx.disc(ms, cx - 6f * k, cy + 6f * k, 3.2f * k, w);
                Gfx.disc(ms, cx + 6f * k, cy - 6f * k, 3.2f * k, w);
                break;
            case "contacts":
                Gfx.disc(ms, cx, cy - 3.5f * k, 4.6f * k, w);
                Gfx.rrect(ms, cx - 8f * k, cy + 2.5f * k, 16f * k, 7f * k, 3.5f * k, w);
                break;
            case "jobs":
                Gfx.rrect(ms, cx - 9f * k, cy - 4f * k, 18f * k, 12f * k, 2.6f * k, w);
                Gfx.ring(ms, cx, cy - 5f * k, 3f * k, 4.4f * k, w, w);
                Gfx.rrect(ms, cx - 9f * k, cy + 0.5f * k, 18f * k, 1.4f * k, 0f, 0xFF3E5A86);
                break;
            case "urgente":
                Gfx.text(ms, "112", cx, cy + 4.4f * k, 12f * k, w, 1, true, 0.2f);
                break;
            case "notify":
                Gfx.disc(ms, cx, cy - 2f * k, 6.4f * k, w);
                Gfx.rrect(ms, cx - 8f * k, cy + 1f * k, 16f * k, 5f * k, 2f * k, w);
                Gfx.disc(ms, cx, cy + 8f * k, 2.2f * k, w);
                break;
            case "social":
                Gfx.disc(ms, cx - 3.5f * k, cy, 6.4f * k, 0xCCFFFFFF);
                Gfx.disc(ms, cx + 3.5f * k, cy, 6.4f * k, 0xAAFFFFFF);
                break;
            case "taxi":
                Gfx.rrect(ms, cx - 9f * k, cy - 1f * k, 18f * k, 6.5f * k, 2.4f * k, w);
                Gfx.rrect(ms, cx - 5.5f * k, cy - 6f * k, 11f * k, 6f * k, 2.4f * k, w);
                Gfx.disc(ms, cx - 5f * k, cy + 6f * k, 2.4f * k, 0xFF20242C);
                Gfx.disc(ms, cx + 5f * k, cy + 6f * k, 2.4f * k, 0xFF20242C);
                Gfx.rrect(ms, cx - 2f * k, cy - 8.4f * k, 4f * k, 2.2f * k, 0.8f * k, 0xFF20242C);
                break;
            case "city":
                Gfx.poly(ms, new float[] {cx - 9f * k, cy - 3f * k, cx, cy - 9f * k, cx + 9f * k, cy - 3f * k}, w);
                for (int i = 0; i < 3; i++) Gfx.rrect(ms, cx - 7f * k + i * 5.4f * k, cy - 2f * k, 3.2f * k, 9f * k, 0.8f * k, w);
                Gfx.rrect(ms, cx - 9f * k, cy + 8f * k, 18f * k, 2.2f * k, 0.8f * k, w);
                break;
            case "update":
                Gfx.ring(ms, cx, cy, 6.5f * k, 8.2f * k, w, w);
                Gfx.line(ms, cx, cy - 4f * k, cx, cy + 3f * k, 1.8f * k, w);
                Gfx.line(ms, cx - 3.4f * k, cy, cx, cy + 3.6f * k, 1.8f * k, w);
                Gfx.line(ms, cx + 3.4f * k, cy, cx, cy + 3.6f * k, 1.8f * k, w);
                break;
            case "spital":
            case "smurd":
            case "dispatch":
                Gfx.rrect(ms, cx - 2.8f * k, cy - 9f * k, 5.6f * k, 18f * k, 1.4f * k, w);
                Gfx.rrect(ms, cx - 9f * k, cy - 2.8f * k, 18f * k, 5.6f * k, 1.4f * k, w);
                break;
            case "radio":
                Gfx.rrect(ms, cx - 7f * k, cy - 4f * k, 14f * k, 12f * k, 2.6f * k, w);
                Gfx.line(ms, cx + 3f * k, cy - 4f * k, cx + 7f * k, cy - 10f * k, 1.6f * k, w);
                Gfx.disc(ms, cx - 1f * k, cy + 2f * k, 3.4f * k, 0xFFB5731A);
                break;
            case "mdt":
                Gfx.poly(ms, new float[] {cx - 8f * k, cy - 8f * k, cx + 8f * k, cy - 8f * k, cx + 8f * k, cy + 1f * k, cx, cy + 9f * k, cx - 8f * k, cy + 1f * k}, w);
                Gfx.disc(ms, cx, cy - 1f * k, 2.6f * k, 0xFF22449A);
                break;
            default:
                FlowPadApps.App a = FlowPadApps.get(id);
                Gfx.text(ms, a == null ? "?" : a.name.substring(0, 1), cx, cy + 4f * k, 12f * k, w, 1, true, 0f);
        }
    }

    // ------------------------------------------------------------------ aplicatie deschisa

    private void appWindow(GuiGraphics ms, int mx, int my, long now) {
        FlowPadApps.App a = FlowPadApps.get(app);
        if (a == null) {
            app = null;
            return;
        }
        float e = ease((now - appSince) / 230f);
        if (e < 1f) {
            float x = sx + (fromX() - sx) * (1f - e);
            float y = sy + (fromY() - sy) * (1f - e);
            float w = 40f + (sw - 40f) * e;
            float h = 40f + (sh - 40f) * e;
            Gfx.rrect(ms, x + (sx + sw / 2f - x) * 0f, y, w, h, 12f * (1f - e) + 2f, a.c1, a.c2);
            return;
        }
        Gfx.rrect(ms, sx, sy, sw, sh, 0f, 0xFF0F131A);
        // antet
        Gfx.rrect(ms, sx, sy + 18, sw, 24, 0f, 0xFF141922);
        Gfx.rrect(ms, sx, sy + 41, sw, 1, 0f, LINE);
        Gfx.rrect(ms, sx + 12, sy + 22, 16, 16, 4.4f, a.c1, a.c2);
        glyph(ms, a.id, sx + 20, sy + 30, 0.5f);
        Gfx.text(ms, a.name, sx + 36, sy + 34, 9.4f, TEXT, 0, true, 0.3f);
        btn(ms, "ACASA", sx + sw - 130, sy + 21, 60, 18, mx, my, true, MUTED, this::goHome);
        btn(ms, "INCHIDE", sx + sw - 66, sy + 21, 58, 18, mx, my, true, 0xFFE8574D, () -> {
            RECENTS.remove(app);
            goHome();
        });
        int x = sx;
        int y = sy + 44;
        int w = sw;
        int h = sh - 44 - 10;
        switch (app) {
            case "calc": FlowPadAppsUi.calc(this, ms, x, y, w, h, mx, my); break;
            case "calendar": FlowPadAppsUi.calendar(this, ms, x, y, w, h, mx, my); break;
            case "notes": FlowPadAppsUi.notes(this, ms, x, y, w, h, mx, my); break;
            case "clock": FlowPadAppsUi.clock(this, ms, x, y, w, h, mx, my); break;
            case "weather": FlowPadAppsUi.weather(this, ms, x, y, w, h, mx, my); break;
            case "settings": FlowPadAppsUi.settings(this, ms, x, y, w, h, mx, my); break;
            default: break;
        }
    }

    private float fromX() {
        return fromX > 0 ? fromX : sx + sw / 2f;
    }

    private float fromY() {
        return fromY > 0 ? fromY : sy + sh / 2f;
    }

    // ------------------------------------------------------------------ multitasking

    private void drawSwitcher(GuiGraphics ms, int mx, int my) {
        if (!switcher) return;
        zone(sx, sy, sw, sh, () -> switcher = false);
        Ui.rect(ms, sx, sy, sw, sh, 0xDD070A10);
        Gfx.text(ms, "APLICATII DESCHISE", sx + sw / 2f, sy + 44, 8f, MUTED, 1, true, 1.6f);
        List<String> ids = new ArrayList<>(RECENTS);
        java.util.Collections.reverse(ids);
        if (ids.isEmpty()) {
            Gfx.text(ms, "Nicio aplicatie deschisa.", sx + sw / 2f, sy + sh / 2f, 8.4f, FAINT, 1, false, 0.2f);
            return;
        }
        int cw = Math.min(150, (sw - 40) / Math.max(1, Math.min(ids.size(), 4)) - 12);
        int ch = Math.min(sh - 130, cw * 3 / 2);
        int shown = Math.min(ids.size(), Math.max(1, (sw - 40) / (cw + 12)));
        float x0 = sx + (sw - shown * (cw + 12) + 12) / 2f;
        for (int i = 0; i < shown; i++) {
            final String id = ids.get(i);
            FlowPadApps.App a = FlowPadApps.get(id);
            if (a == null) continue;
            float x = x0 + i * (cw + 12);
            float y = sy + 62;
            boolean hv = Ui.in(mx, my, (int) x, (int) y, cw, ch);
            Gfx.rrect(ms, x - 1, y - 1, cw + 2, ch + 2, 12f, hv ? ACC : 0xFF2B323D);
            Gfx.rrect(ms, x, y, cw, ch, 11f, 0xFF171C25);
            Gfx.rrect(ms, x + cw / 2f - 17, y + ch / 2f - 24, 34, 34, 8f, a.c1, a.c2);
            glyph(ms, id, x + cw / 2f, y + ch / 2f - 7, 34f / 30f);
            Gfx.text(ms, a.name, x + cw / 2f, y + ch / 2f + 28, 8.4f, TEXT, 1, true, 0.2f);
            Gfx.text(ms, a.internal ? "ruleaza in tableta" : "ecran separat", x + cw / 2f, y + ch / 2f + 39, 6.4f, FAINT, 1, false, 0.2f);
            zone((int) x, (int) y, cw, ch, () -> openApp(id));
            boolean xh = Ui.in(mx, my, (int) x + cw - 20, (int) y + 4, 16, 16);
            Gfx.disc(ms, x + cw - 12, y + 12, 6.5f, xh ? 0xFFE8574D : 0xFF39414E);
            Gfx.text(ms, "x", x + cw - 12, y + 15.4f, 8f, 0xFFFFFFFF, 1, true, 0f);
            zone((int) x + cw - 20, (int) y + 4, 16, 16, () -> {
                RECENTS.remove(id);
                if (id.equals(app)) app = null;
            });
        }
        btn(ms, "INCHIDE TOATE", sx + sw / 2 - 56, sy + sh - 40, 112, 20, mx, my, true, 0xFFE8574D, () -> {
            RECENTS.clear();
            app = null;
            switcher = false;
        });
    }

    // ------------------------------------------------------------------ centru de notificari + setari rapide

    private List<Object[]> notifs() {
        List<Object[]> l = new ArrayList<>();
        if (PhoneState.unread > 0) l.add(new Object[] {"Mesaje", PhoneState.unread + " mesaje necitite", 0xFF34C759, "messages"});
        if (PhoneState.missed > 0) l.add(new Object[] {"Telefon", PhoneState.missed + " apeluri pierdute", 0xFFFF453A, "phone"});
        int nt = ro.solarstudios.flowcity.notify.NotifyState.unread;
        if (nt > 0) l.add(new Object[] {"Notificari", nt + " notificari noi", ACC, "notify"});
        if (ro.solarstudios.flowcity.gps.GpsNav.active) {
            double d = ro.solarstudios.flowcity.gps.GpsNav.distance(Minecraft.getInstance());
            l.add(new Object[] {"Harta", "Navigare: " + ro.solarstudios.flowcity.gps.GpsNav.name + (d >= 0 ? "  " + ro.solarstudios.flowcity.gps.GpsNav.fmtDist(d) : ""), 0xFF2CB7CC, "gps"});
        }
        return l;
    }

    private void drawPanels(GuiGraphics ms, int mx, int my, long now) {
        if (!notif && !qs) return;
        float e = ease((now - panelSince) / 220f);
        zone(sx, sy, sw, sh, () -> {
            notif = false;
            qs = false;
        });
        Ui.rect(ms, sx, sy, sw, sh, ((int) (e * 90) << 24) | 0x05070B);
        int pw2 = Math.max(190, Math.min(260, sw * 2 / 5));
        int ph2 = sh - 30;
        float px2 = notif ? sx + 8 - (1f - e) * (pw2 + 12) : sx + sw - pw2 - 8 + (1f - e) * (pw2 + 12);
        float py2 = sy + 20;
        Gfx.rrect(ms, px2 - 1, py2 - 1, pw2 + 2, ph2 + 2, 16f, 0xFF2B323D);
        Gfx.rrect(ms, px2, py2, pw2, ph2, 15f, PANEL);
        zone((int) px2, (int) py2, pw2, ph2, () -> {});
        if (notif) {
            Gfx.text(ms, "Centru de notificari", px2 + 14, py2 + 22, 9.6f, TEXT, 0, true, 0.2f);
            Gfx.text(ms, dateStr(false), px2 + 14, py2 + 35, 7f, MUTED, 0, false, 0.2f);
            List<Object[]> ns = notifs();
            if (ns.isEmpty()) Gfx.text(ms, "Nimic nou.", px2 + 14, py2 + 62, 8f, FAINT, 0, false, 0.2f);
            for (int i = 0; i < ns.size(); i++) {
                Object[] n = ns.get(i);
                final String id = (String) n[3];
                float ry = py2 + 46 + i * 32;
                boolean hv = Ui.in(mx, my, (int) px2 + 8, (int) ry, pw2 - 16, 28);
                Gfx.rrect(ms, px2 + 8, ry, pw2 - 16, 28, 10f, hv ? 0xFF2E3647 : 0xFF222936);
                Gfx.rrect(ms, px2 + 14, ry + 8, 12, 12, 3.4f, (Integer) n[2]);
                Gfx.text(ms, (String) n[0], px2 + 33, ry + 11.5f, 6.6f, MUTED, 0, true, 0.3f);
                Gfx.text(ms, clip((String) n[1], 7.4f, pw2 - 56), px2 + 33, ry + 22, 7.4f, TEXT, 0, false, 0.1f);
                zone((int) px2 + 8, (int) ry, pw2 - 16, 28, () -> openApp(id));
            }
        } else {
            Gfx.text(ms, "Setari rapide", px2 + 14, py2 + 22, 9.6f, TEXT, 0, true, 0.2f);
            String[][] t = {{"harta", "gps"}, {"camera", "camera"}, {"calculator", "calc"}, {"ceas", "clock"}, {"note", "notes"}, {"setari", "settings"}};
            int tw = (pw2 - 28 - 8) / 2;
            for (int i = 0; i < 6; i++) {
                final String id = t[i][1];
                float tx = px2 + 14 + (i % 2) * (tw + 8);
                float ty = py2 + 36 + (i / 2) * 30;
                FlowPadApps.App a = FlowPadApps.get(id);
                boolean hv = Ui.in(mx, my, (int) tx, (int) ty, tw, 26);
                Gfx.rrect(ms, tx, ty, tw, 26, 13f, hv ? 0xFF2E3647 : 0xFF222936);
                Gfx.rrect(ms, tx + 5, ty + 4, 18, 18, 5f, a.c1, a.c2);
                glyph(ms, id, tx + 14, ty + 13, 0.6f);
                Gfx.text(ms, a.name, tx + 29, ty + 16.4f, 7.2f, TEXT, 0, true, 0.1f);
                zone((int) tx, (int) ty, tw, 26, () -> openApp(id));
            }
            float yy = py2 + 36 + 3 * 30 + 8;
            Gfx.text(ms, "Luminozitate", px2 + 14, yy + 8, 7.4f, MUTED, 0, false, 0.2f);
            slider(ms, 0, (int) px2 + 14, (int) yy + 14, pw2 - 28, mx, my);
            Gfx.text(ms, "Volum", px2 + 14, yy + 46, 7.4f, MUTED, 0, false, 0.2f);
            slider(ms, 1, (int) px2 + 14, (int) yy + 52, pw2 - 28, mx, my);
            toggle(ms, "Widget-uri", (int) px2 + 14, (int) yy + 78, pw2 - 28, FlowPadPrefs.widgets, mx, my, () -> {
                FlowPadPrefs.widgets = !FlowPadPrefs.widgets;
                FlowPadPrefs.touch();
            });
        }
    }

    // ------------------------------------------------------------------ input

    private boolean overlay() {
        return switcher || notif || qs || app != null || closing;
    }

    private boolean inGrid(double mx, double my) {
        return mx >= gridX - 6 && mx <= gridX + gridW + 6 && my >= gridY - 4 && my <= gridY + gridH + 4;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (closing) return true;
        if (button == 0) {
            for (float[] s : sliders) {
                if (mx >= s[0] && mx <= s[0] + s[2] && my >= s[1] && my <= s[1] + s[3]) {
                    dragSlider = (int) s[4];
                    sliderSet(dragSlider, (float) ((mx - (s[0] + 6)) / (s[2] - 12)));
                    return true;
                }
            }
            if (!overlay()) {
                for (int i = 0; i < iconRects.size(); i++) {
                    float[] r = iconRects.get(i);
                    if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                        pressId = iconIds.get(i);
                        pressX = mx;
                        pressY = my;
                        pressAt = System.currentTimeMillis();
                        dragging = false;
                        swiping = false;
                        fromX = r[0] + r[2] / 2f - 20;
                        fromY = r[1] + 2;
                        return true;
                    }
                }
                boolean r = super.mouseClicked(mx, my, button);
                if (!r && inGrid(mx, my)) {
                    swiping = true;
                    swipeStart = mx;
                    dragDx = 0;
                }
                return r || swiping;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragSlider >= 0) {
            for (float[] s : sliders) {
                if ((int) s[4] == dragSlider) sliderSet(dragSlider, (float) ((mx - (s[0] + 6)) / (s[2] - 12)));
            }
            return true;
        }
        if (pressId != null) {
            long now = System.currentTimeMillis();
            double dist = Math.hypot(mx - pressX, my - pressY);
            if (!dragging) {
                if ((edit || now - pressAt >= 450) && dist > 5) {
                    dragging = true;
                    edit = true;
                } else if (!edit && dist > 8 && now - pressAt < 450) {
                    pressId = null;
                    swiping = true;
                    swipeStart = pressX;
                }
            }
            if (dragging) {
                dragX = mx;
                dragY = my;
                if ((mx < gridX + 14 || mx > gridX + gridW - 14) && now - edgeAt > 700) {
                    edgeAt = now;
                    if (mx < gridX + 14 && page > 0) page--;
                    else if (mx > gridX + gridW - 14 && page < pages - 1) page++;
                }
                return true;
            }
        }
        if (swiping) {
            dragDx = (float) (swipeStart - mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragSlider >= 0) {
            dragSlider = -1;
            return true;
        }
        if (swiping) {
            swiping = false;
            if (dragDx > 36 && page < pages - 1) page++;
            else if (dragDx < -36 && page > 0) page--;
            dragDx = 0;
            return true;
        }
        if (pressId != null) {
            String id = pressId;
            pressId = null;
            if (dragging) {
                dragging = false;
                drop(id, mx, my);
            } else if (!edit) {
                openApp(id);
            }
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    /** Muta iconita: peste dock = o fixeaza acolo, peste grila = o muta pe pozitia respectiva. */
    private void drop(String id, double mx, double my) {
        List<String> dock = dockIds();
        List<String> grid = gridIds();
        if (my >= dockTop - 4 && mx >= dockLeft && mx <= dockRight) {
            int n = dock.size();
            int slot = (int) ((mx - dockLeft - 10) / 40f);
            slot = Math.max(0, Math.min(n - 1, slot));
            String old = dock.get(slot);
            int gi = grid.indexOf(id);
            dock.set(slot, id);
            grid.remove(id);
            grid.add(Math.max(0, Math.min(grid.size(), gi < 0 ? grid.size() : gi)), old);
            commit(dock, grid);
            return;
        }
        if (inGrid(mx, my)) {
            float cw = gridW / cols;
            float ch = gridH / rows;
            int c = Math.max(0, Math.min(cols - 1, (int) ((mx - gridX) / cw)));
            int r = Math.max(0, Math.min(rows - 1, (int) ((my - gridY) / ch)));
            int idx = page * per + r * cols + c;
            grid.remove(id);
            grid.add(Math.max(0, Math.min(grid.size(), idx)), id);
            commit(dock, grid);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if ("notes".equals(app)) {
            notesScroll -= (int) Math.signum(delta);
            return true;
        }
        if (app == null && !overlay()) {
            if (delta < 0 && page < pages - 1) page++;
            else if (delta > 0 && page > 0) page--;
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        for (EditBox f : fields()) if (f.isFocused()) return super.keyPressed(key, scan, mods);
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (switcher || notif || qs || edit || app != null) goHome();
            else startClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            switcher = !switcher;
            notif = false;
            qs = false;
            return true;
        }
        if ("calc".equals(app)) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                FlowPadAppsUi.calcPress("=");
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                FlowPadAppsUi.calcPress("<");
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        for (EditBox f : fields()) if (f.isFocused()) return super.charTyped(c, mods);
        if ("calc".equals(app) && FlowPadAppsUi.calcChar(c)) return true;
        return super.charTyped(c, mods);
    }

    @Override
    public void onClose() {
        startClose();
    }
}
