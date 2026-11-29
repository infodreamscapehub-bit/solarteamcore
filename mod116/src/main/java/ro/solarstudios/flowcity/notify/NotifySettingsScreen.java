package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Setarile de notificari ale jucatorului (salvate pe server per UUID): sunet, animatii, marime, durata, volum, grupuri, partea ecranului. */
public final class NotifySettingsScreen extends FScreen {
    private static final int W = 540;
    private static final int H = 330;
    private static final float[] SCALES = {0.8f, 1f, 1.2f, 1.4f};
    private static final float[] DURS = {0.5f, 1f, 1.5f, 2f};
    private static final float[] VOLS = {0f, 0.25f, 0.5f, 0.75f, 1f};
    private final Screen parent;
    private int scroll;

    public NotifySettingsScreen(Screen parent) {
        super("Setari notificari", W, H);
        this.parent = parent;
    }

    @Override
    protected void init() {
        NotifyClient.requestPrefs();
    }

    @Override
    public void onClose() {
        Minecraft mc = Minecraft.getInstance();
        if (parent != null) mc.setScreen(parent);
        else super.onClose();
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.02f;
    }

    private static String pct(float v) {
        return Math.round(v * 100) + "%";
    }

    private void toggleRow(GuiGraphics g, String id, String label, String sub, float y, boolean on, int mx, int my, Runnable flip) {
        t(g, label, 18, y + 9, 8.2f, FTheme.TEXT);
        t(g, sub, 18, y + 18, 6.2f, FTheme.FAINT);
        FUi.toggle(g, "ns-" + id, 206, y + 2, on, mx, my);
        hit(204, (int) y, 40, 20, () -> {
            flip.run();
            NotifyClient.savePrefs();
        });
    }

    private void chipRow(GuiGraphics g, String id, String label, float y, String[] labels, int sel, int mx, int my, java.util.function.IntConsumer pick) {
        t(g, label, 18, y + 8, 8.2f, FTheme.TEXT);
        float x = 18;
        for (int i = 0; i < labels.length; i++) {
            final int k = i;
            float w = FUi.chipWidth(labels[i], 16, false);
            FUi.chip(g, "ns-" + id + i, labels[i], x, y + 13, w, 16, i == sel, 0, mx, my);
            hit((int) x, (int) y + 13, (int) w, 16, () -> {
                pick.accept(k);
                NotifyClient.savePrefs();
            });
            x += w + 4;
        }
    }

    private static int closest(float[] a, float v) {
        int best = 0;
        for (int i = 0; i < a.length; i++) if (Math.abs(a[i] - v) < Math.abs(a[best] - v)) best = i;
        return best;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "SETĂRI NOTIFICĂRI", "Se salvează automat pe contul tău.", mx, my);
        float y = 62;
        toggleRow(g, "snd", "Sunete", "Tonuri diferite pe categorii", y, NotifyPrefsState.sound, mx, my, () -> NotifyPrefsState.sound = !NotifyPrefsState.sound);
        y += 26;
        toggleRow(g, "anim", "Animații", "Oprit = apariție simplă", y, NotifyPrefsState.anim, mx, my, () -> NotifyPrefsState.anim = !NotifyPrefsState.anim);
        y += 26;
        toggleRow(g, "cmp", "Mod compact", "Notificările mărunte într-o linie", y, NotifyPrefsState.compact, mx, my, () -> NotifyPrefsState.compact = !NotifyPrefsState.compact);
        y += 30;
        chipRow(g, "sc", "Mărime", y, new String[] {"80%", "100%", "120%", "140%"}, closest(SCALES, NotifyPrefsState.scale), mx, my, i -> NotifyPrefsState.scale = SCALES[i]);
        y += 38;
        chipRow(g, "du", "Durată pe ecran", y, new String[] {"0.5x", "1x", "1.5x", "2x"}, closest(DURS, NotifyPrefsState.dur), mx, my, i -> NotifyPrefsState.dur = DURS[i]);
        y += 38;
        chipRow(g, "vo", "Volum general", y, new String[] {"0%", "25%", "50%", "75%", "100%"}, closest(VOLS, NotifyPrefsState.vol), mx, my, i -> NotifyPrefsState.vol = VOLS[i]);
        y += 44;
        btn(g, "ns-test", "PREVIZUALIZARE", "bell", 18, y, 118, 18, FUi.PRIMARY, true, mx, my, NotifySettingsScreen::preview);
        btn(g, "ns-reset", "IMPLICIT", null, 142, y, 84, 18, FUi.GHOST, true, mx, my, () -> {
            NotifyPrefsState.reset();
            NotifyClient.savePrefs();
        });
        t(g, "Alertele critice nu pot fi dezactivate.", 18, y + 34, 6.4f, FTheme.FAINT);

        // grupuri
        float gx = 262;
        float gw = W - gx - 18;
        FTheme.panel(g, gx - 6, 60, gw + 12, H - 72, 10f, FTheme.BG2, FTheme.LINE);
        tx(g, "CATEGORII", gx + 4, 76, 8f, FTheme.TEXT);
        t(g, "VOL", gx + gw - 132, 76, 5.6f, FTheme.FAINT);
        t(g, "PARTE", gx + gw - 86, 76, 5.6f, FTheme.FAINT);
        List<String> ids = new ArrayList<>(NotifyCatalog.GROUPS.keySet());
        int vis = (H - 72 - 36) / 22;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ids.size() - vis)));
        float ry = 84;
        for (int i = scroll; i < Math.min(ids.size(), scroll + vis); i++) {
            groupRow(g, ids.get(i), gx, ry, gw, mx, my);
            ry += 22;
        }
        FUi.scrollbar(g, gx + gw + 2, 84, vis * 22, ids.size() * 22, vis * 22, scroll * 22);
    }

    private void groupRow(GuiGraphics g, String gid, float x, float y, float w, int mx, int my) {
        List<NotifyCatalog.Cat> cats = NotifyCatalog.inGroup(gid);
        boolean locked = !cats.isEmpty();
        boolean side = false;
        for (NotifyCatalog.Cat c : cats) {
            if (!c.mandatory) locked = false;
            if (c.pos.equals("RIGHT") || c.pos.equals("LEFT")) side = true;
        }
        boolean on = !NotifyPrefsState.off.contains(gid);
        t(g, clip(NotifyCatalog.GROUPS.get(gid), w - 190, 7.6f, true), x + 4, y + 12, 7.6f, on || locked ? FTheme.TEXT : FTheme.FAINT);
        // volum pe grup: 100 -> 50 -> 0
        Float gv = NotifyPrefsState.groupVol.get(gid);
        float v = gv == null ? 1f : gv;
        String vl = pct(v);
        float vx = x + w - 136;
        FUi.chip(g, "ns-gv" + gid, vl, vx, y + 2, 38, 15, false, 0, mx, my);
        hit((int) vx, (int) y + 2, 38, 15, () -> {
            float nv = v > 0.75f ? 0.5f : v > 0.25f ? 0f : 1f;
            NotifyPrefsState.groupVol.put(gid, nv);
            NotifyClient.savePrefs();
        });
        if (side) {
            String cur = NotifyPrefsState.side.get(gid);
            boolean left = "LEFT".equals(cur);
            float sx = x + w - 90;
            FUi.chip(g, "ns-sd" + gid, left ? "STÂNGA" : "DREAPTA", sx, y + 2, 50, 15, false, 0, mx, my);
            hit((int) sx, (int) y + 2, 50, 15, () -> {
                NotifyPrefsState.side.put(gid, left ? "RIGHT" : "LEFT");
                NotifyClient.savePrefs();
            });
        }
        float tx = x + w - 38;
        if (locked) {
            FUi.icon(g, "lock", tx + 17, y + 11, 11, FTheme.FAINT);
        } else {
            FUi.toggle(g, "ns-g" + gid, tx, y + 2, on, mx, my);
            hit((int) tx - 2, (int) y, 38, 20, () -> {
                if (on) NotifyPrefsState.off.add(gid);
                else NotifyPrefsState.off.remove(gid);
                NotifyClient.savePrefs();
            });
        }
    }

    /** Cate o notificare de proba pe fiecare pozitie, ca jucatorul sa vada marimea si sunetul alese (nu se salveaza). */
    private static void preview() {
        NotifyManager.show("SUCCESS", -1, "Previzualizare", "Așa arată o notificare normală.", "pv1", 1, 0, "", "", false, "");
        NotifyManager.show("WARNING", -1, "Atenționare", "Așa arată o avertizare importantă.", "pv2", 1, 0, "", "", false, "");
        NotifyManager.show("MONEY", -1, "Tranzacție", "+250 lei în contul tău.", "pv3", 1, 0, "", "", false, "");
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx > ox + 250 * sc) scroll -= (int) Math.signum(delta);
        return true;
    }
}
