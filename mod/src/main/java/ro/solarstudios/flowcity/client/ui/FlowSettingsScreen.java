package ro.solarstudios.flowcity.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.gps.MiniMapSettingsScreen;
import ro.solarstudios.flowcity.notify.NotifySettingsScreen;

/**
 * Setari FlowCity: preferintele globale de animatie (mod, viteza, cu previzualizare) si intrari spre
 * celelalte setari ale modului (editor HUD, notificari, minimap, profil).
 */
public final class FlowSettingsScreen extends FScreen {
    private static final int W = 580;
    private static final int H = 330;
    private static final String[] MODES = {"Normale", "Reduse", "Oprite"};
    private static final String[] MODE_SUB = {
        "Tranziții, intrări și efecte de hover complete.",
        "Fără mișcări de intrare; rămân doar schimbările de culoare la hover.",
        "Nicio animație: totul apare și se schimbă instant."};
    private static final float[] SPEEDS = {0.5f, 0.75f, 1f, 1.5f, 2f};

    private final Screen parent;
    private final long born = System.currentTimeMillis();

    public FlowSettingsScreen() {
        this(null);
    }

    public FlowSettingsScreen(Screen parent) {
        super("Setări FlowCity", W, H);
        this.parent = parent;
        Motion.ensure();
    }

    @Override
    public void onClose() {
        FTheme.reset();
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        FTheme.accent = FTheme.ACCENT;
        float open = FTheme.ease((System.currentTimeMillis() - born) / 280f);
        float slide = (1f - open) * 10f;
        g.pose().pushPose();
        g.pose().translate(0, slide, 0);
        Gfx.alpha = Math.max(0.02f, open);
        try {
            shell(g);
            top(g, "Setări FlowCity", "Animații și acces rapid la setările interfeței", mx, my);
            animations(g, 18, 62, 300, mx, my);
            shortcuts(g, 334, 62, W - 334 - 18, mx, my);
        } finally {
            Gfx.alpha = 1f;
            g.pose().popPose();
        }
    }

    private void animations(GuiGraphics g, float x, float y, float w, int mx, int my) {
        card(g, x, y, w, H - y - 18);
        FTheme.caption(g, "ANIMAȚII", x + 16, y + 22, FTheme.FAINT);
        float cx = x + 16;
        for (int i = 0; i < 3; i++) {
            final int m = i;
            cx += chipAt(g, "mo" + i, MODES[i], cx, y + 34, 20, Motion.mode == i, mx, my, () -> {
                Motion.mode = m;
                Motion.save();
            });
        }
        t(g, clip(MODE_SUB[Motion.mode], w - 32, 6.6f, false), x + 16, y + 72, 6.6f, FTheme.MUTED);

        FTheme.caption(g, "VITEZĂ", x + 16, y + 100, FTheme.FAINT);
        cx = x + 16;
        boolean speedOn = Motion.mode != Motion.OFF;
        for (float sp : SPEEDS) {
            final float v = sp;
            String lab = (sp == (int) sp ? String.valueOf((int) sp) : String.valueOf(sp)) + "×";
            boolean sel = Math.abs(Motion.speed - sp) < 0.01f;
            float cw = FUi.chipWidth(lab, 20, false);
            FUi.chip(g, "sp" + sp, lab, cx, y + 112, cw, 20, sel && speedOn, 0, mx, my);
            if (speedOn) hit((int) cx, (int) (y + 112), (int) cw, 20, () -> {
                Motion.speed = v;
                Motion.save();
            });
            cx += cw + 5;
        }

        // previzualizare: o pastila care aluneca si un cerc care pulseaza, cu setarile curente
        FTheme.caption(g, "PREVIZUALIZARE", x + 16, y + 158, FTheme.FAINT);
        float px0 = x + 16;
        float py0 = y + 168;
        float pw0 = w - 32;
        FTheme.panel(g, px0, py0, pw0, 50, 8f, FTheme.BG, FTheme.LINE);
        float ph = Motion.still() ? 0.5f : (float) ((System.currentTimeMillis() * 0.001 * Motion.mul() * 0.8) % 2.0);
        float tri = ph <= 1f ? ph : 2f - ph;
        float e = Motion.still() ? 0.5f : FTheme.ease(tri);
        float bx = px0 + 10 + (pw0 - 20 - 54) * e;
        Gfx.rrect(g, bx, py0 + 12, 54, 26, 13f, FTheme.alpha(FTheme.ACCENT, 70));
        Gfx.rrect(g, bx + 1, py0 + 13, 52, 24, 12f, FTheme.ACCENT);
        Gfx.disc(g, bx + 13, py0 + 25, 5f, 0xFFFFFFFF);

        FUi.message(g, FUi.MSG_INFO, "Se aplică ecranelor FlowCity în designul nou (bancă, profil, setări, notificări, FlowPad).", x + 16, y + 226, w - 32);
    }

    private void shortcuts(GuiGraphics g, float x, float y, float w, int mx, int my) {
        card(g, x, y, w, H - y - 18);
        FTheme.caption(g, "INTERFAȚĂ", x + 16, y + 22, FTheme.FAINT);
        row(g, "hud", "Editor HUD", "Mută și ascunde elementele HUD-ului (F8).", x, y + 34, w, mx, my,
            () -> Minecraft.getInstance().setScreen(new HudEditorScreen()));
        row(g, "ntf", "Notificări", "Sunet, durată, mărime, grupuri.", x, y + 82, w, mx, my,
            () -> Minecraft.getInstance().setScreen(new NotifySettingsScreen(this)));
        row(g, "map", "Minimap", "Mărime, formă, zoom, poziție.", x, y + 130, w, mx, my,
            () -> Minecraft.getInstance().setScreen(new MiniMapSettingsScreen()));
        row(g, "prf", "Profil jucător", "ID, rank, bani, job și facțiune.", x, y + 178, w, mx, my,
            () -> Minecraft.getInstance().setScreen(new ProfileScreen(this)));
        btn(g, "reset", "Resetează animațiile", null, x + 16, y + 226, 150, 24, FUi.SOFT, true, mx, my, () -> {
            Motion.mode = Motion.NORMAL;
            Motion.speed = 1f;
            Motion.save();
        });
    }

    private void row(GuiGraphics g, String id, String title, String sub, float x, float y, float w, int mx, int my, Runnable go) {
        boolean hov = FUi.card(g, "sr-" + id, x + 12, y, w - 24, 40, true, mx, my);
        tx(g, title, x + 26, y + 17, 8.2f, FTheme.TEXT);
        t(g, clip(sub, w - 140, 6.2f, false), x + 26, y + 29, 6.2f, FTheme.MUTED);
        FUi.icon(g, "chev-right", x + w - 30, y + 20, 10, hov ? FTheme.ACCENT : FTheme.FAINT);
        hit((int) (x + 12), (int) y, (int) (w - 24), 40, go);
    }
}
