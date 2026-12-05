package ro.solarstudios.flowcity.menu.hub;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.OptionsScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuConfig;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuSettings;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.content.ContentStore;

/** SETTINGS: preferinte salvate local (muzica, animatii, volum, scara, performanta, FPS) + sursa continutului. */
public final class SettingsPage extends HubPage {
    private static final int ROW = 32;

    private final float[] anim = new float[5];
    private final Scroller scroll = new Scroller();
    private Rect view = new Rect(0, 0, 0, 0);
    private final Rect[] toggles = new Rect[5];
    private Rect slider = new Rect(0, 0, 0, 0);
    private final Rect[] scales = new Rect[MenuSettings.SCALES.length];
    private Rect reset = new Rect(0, 0, 0, 0);
    private Rect mcOptions = new Rect(0, 0, 0, 0);
    private Rect refresh = new Rect(0, 0, 0, 0);
    private boolean dragSlider;
    private boolean init;
    private long resetArmed;
    private float barX;
    private float barY;
    private float barH;

    public SettingsPage(Hub hub) {
        super(hub);
        for (int i = 0; i < toggles.length; i++) toggles[i] = new Rect(0, 0, 0, 0);
        for (int i = 0; i < scales.length; i++) scales[i] = new Rect(0, 0, 0, 0);
    }

    @Override
    public void onShow() {
        scroll.reset();
        init = false;
    }

    private static boolean val(int i) {
        MenuSettings s = MenuSettings.get();
        switch (i) {
            case 0:
                return s.music;
            case 1:
                return s.bgAnimation;
            case 2:
                return s.performance;
            default:
                return s.fps;
        }
    }

    private void flip(int i) {
        MenuSettings s = MenuSettings.get();
        switch (i) {
            case 0:
                s.music = !s.music;
                break;
            case 1:
                s.bgAnimation = !s.bgAnimation;
                break;
            case 2:
                s.performance = !s.performance;
                break;
            default:
                s.fps = !s.fps;
                break;
        }
        s.save();
        hub.settingsChanged();
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        scroll.update(dt);
        MenuSettings st = MenuSettings.get();
        header(g, a, "SETTINGS", "Preferințe salvate local, pe calculatorul tău.");
        float top = a.y + 52f;
        view = new Rect(a.x, Math.round(top), a.w, Math.round(a.bottom() - top));
        float w = Math.min(view.w - 10f, 470f);
        scroll.size(ROW * 7 + 190f, view.h);
        Ui.clip(g, hub.scale(), view.x, view.y, view.w, view.h);
        float y = view.y - scroll.off;
        String[][] rows = {
            {"Music", "Muzică ambientală în meniu"},
            {"Background Animation", "Mișcare lentă și lumini pe fundal"},
            {"Volume", "Volumul muzicii din meniu"},
            {"UI Scale", "Mărimea elementelor din meniu"},
            {"Performance Mode", "Oprește animațiile; pentru PC-uri mai slabe"},
            {"FPS Counter", "Afișează FPS-ul în colțul meniului"}};
        int[] ti = {0, 1, -1, -1, 2, 3};
        for (int r = 0; r < rows.length; r++) {
            float ry = y + r * (ROW + 4f);
            boolean over = my >= Math.max(ry, view.y) && my <= Math.min(ry + ROW, view.bottom()) && mx >= view.x && mx <= view.x + w;
            Gfx.rrect(g, view.x, ry, w, ROW, 5f, over ? 0x40182A40 : 0x30101C2C);
            Gfx.text(g, rows[r][0], view.x + 12f, ry + 14f, 7.8f, MenuUi.TEXT, 0, true, 0.3f);
            Gfx.text(g, MenuUi.clip(rows[r][1], 6f, false, w * 0.55f), view.x + 12f, ry + 25f, 6f, MenuUi.FAINT, 0, false, 0f);
            float cx = view.x + w - 12f;
            if (ti[r] >= 0) {
                int k = ti[r] == 3 ? 4 : ti[r];
                boolean on = val(ti[r]);
                if (!init) anim[k] = on ? 1f : 0f;
                anim[k] += ((on ? 1f : 0f) - anim[k]) * Math.min(1f, dt * 14f);
                Ui.toggle(g, cx - 28f, ry + (ROW - 14f) / 2f, on, anim[k], over);
                toggles[ti[r]] = new Rect(Math.round(view.x), Math.round(ry), Math.round(w), ROW);
            } else if (r == 2) {
                float sw = Math.min(150f, w * 0.38f);
                float sx = cx - sw - 30f;
                Ui.slider(g, sx, ry + (ROW - 14f) / 2f, sw, st.volume / 100f, dragSlider);
                Gfx.text(g, st.volume + "%", cx, ry + 19f, 6.8f, MenuUi.MUTED, 2, true, 0f);
                slider = new Rect(Math.round(sx - 6f), Math.round(ry), Math.round(sw + 12f), ROW);
            } else {
                float bw = 34f;
                for (int i = scales.length - 1; i >= 0; i--) {
                    float bx = cx - (scales.length - i) * (bw + 3f) + 3f;
                    boolean sel = st.uiScale == MenuSettings.SCALES[i];
                    scales[i] = new Rect(Math.round(bx), Math.round(ry + 8f), Math.round(bw), 16);
                    boolean ov = scales[i].contains(mx, my) && my >= view.y && my <= view.bottom();
                    Gfx.rrect(g, bx, ry + 8f, bw, 16f, 4f, sel ? Ui.withAlpha(MenuUi.CYAN, 0.35f) : (ov ? 0x40FFFFFF : 0x22FFFFFF));
                    Gfx.text(g, MenuSettings.SCALES[i] + "%", bx + bw / 2f, ry + 19f, 5.8f, sel ? 0xFFFFFFFF : MenuUi.MUTED, 1, true, 0f);
                }
            }
        }
        init = true;
        y += rows.length * (ROW + 4f) + 8f;

        // sursa continutului
        float ch = 58f;
        MenuUi.glass(g, view.x, y, w, ch, 0);
        MenuUi.label(g, "CONȚINUT NEWS / CHANGELOG", view.x + 12f, y + 16f);
        String url = ContentStore.isRemote() ? MenuConfig.get().contentUrl : "(doar local / inclus)";
        Gfx.text(g, MenuUi.clip("Sursă: " + ContentStore.source() + "  ·  " + url, 5.8f, false, w - 90f), view.x + 12f, y + 30f, 5.8f, MenuUi.MUTED, 0, false, 0f);
        String stt = ContentStore.state() == ContentStore.State.LOADING ? "se actualizează…" : (ContentStore.state() == ContentStore.State.ERROR
            ? "eroare: " + ContentStore.error() : "actualizat " + Ui.ago(ContentStore.fetchedAt()));
        Gfx.text(g, MenuUi.clip(stt, 5.8f, false, w - 90f), view.x + 12f, y + 42f, 5.8f, ContentStore.state() == ContentStore.State.ERROR ? MenuUi.BAD : MenuUi.FAINT, 0, false, 0f);
        refresh = new Rect(Math.round(view.x + w - 74f), Math.round(y + 18f), 62, 20);
        button(g, "REFRESH", refresh, refresh.contains(mx, my), false, MenuUi.CYAN);
        y += ch + 10f;

        boolean armed = System.currentTimeMillis() - resetArmed < 3000L;
        reset = new Rect(Math.round(view.x), Math.round(y), Math.round((w - 6f) / 2f), 22);
        mcOptions = new Rect(Math.round(view.x + (w - 6f) / 2f + 6f), Math.round(y), Math.round((w - 6f) / 2f), 22);
        button(g, armed ? "CONFIRMĂ RESET" : "RESET SETTINGS", reset, reset.contains(mx, my), armed, MenuUi.ORANGE);
        button(g, "OPȚIUNI MINECRAFT", mcOptions, mcOptions.contains(mx, my), false, MenuUi.CYAN);
        Ui.clipEnd(g);
        barX = view.right() - 4f;
        barY = view.y;
        barH = view.h;
        Ui.scrollbar(g, barX, barY, barH, scroll.off, scroll.max, scroll.view);
    }

    private void setVolume(double mx) {
        float f = (float) ((mx - (slider.x + 6)) / Math.max(1, slider.w - 12));
        MenuSettings.get().volume = Math.round(Math.max(0f, Math.min(1f, f)) * 100f);
        hub.settingsChanged();
    }

    @Override
    public boolean click(double mx, double my) {
        if (!view.contains(mx, my)) return false;
        if (scroll.press(mx, my, barX, barY, barH)) return true;
        for (int i = 0; i < toggles.length; i++) {
            if (i == 4) continue;
            if (toggles[i].contains(mx, my) && (i == 0 || i == 1 || i == 2 || i == 3)) {
                hub.click();
                flip(i);
                return true;
            }
        }
        if (slider.contains(mx, my)) {
            dragSlider = true;
            setVolume(mx);
            return true;
        }
        for (int i = 0; i < scales.length; i++) {
            if (scales[i].contains(mx, my)) {
                hub.click();
                MenuSettings.get().uiScale = MenuSettings.SCALES[i];
                MenuSettings.get().save();
                hub.settingsChanged();
                return true;
            }
        }
        if (refresh.contains(mx, my)) {
            hub.click();
            ContentStore.refresh(true);
            return true;
        }
        if (reset.contains(mx, my)) {
            hub.click();
            long now = System.currentTimeMillis();
            if (now - resetArmed < 3000L) {
                MenuSettings.get().reset();
                resetArmed = 0L;
                hub.settingsChanged();
            } else {
                resetArmed = now;
            }
            return true;
        }
        if (mcOptions.contains(mx, my)) {
            hub.click();
            Minecraft mc = Minecraft.getInstance();
            hub.openScreen(new OptionsScreen(hub.self(), mc.options));
            return true;
        }
        return false;
    }

    @Override
    public boolean drag(double mx, double my) {
        if (dragSlider) {
            setVolume(mx);
            return true;
        }
        return scroll.drag(my, barY, barH);
    }

    @Override
    public boolean release(double mx, double my) {
        boolean was = dragSlider;
        dragSlider = false;
        if (was) MenuSettings.get().save();
        return was || scroll.release();
    }

    @Override
    public boolean scroll(double mx, double my, double delta) {
        if (!view.contains(mx, my)) return false;
        scroll.wheel(delta);
        return true;
    }
}
